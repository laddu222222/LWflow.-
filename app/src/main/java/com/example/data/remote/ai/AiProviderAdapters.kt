package com.example.data.remote.ai

import com.example.domain.model.AiConnectionMode
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiProtocol
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class AiChatTurn(
  val isUser: Boolean,
  val text: String,
)

data class AiConnectionTestResult(
  val ok: Boolean,
  val httpStatusCode: Int,
  val responseTimeMs: Long,
  val testedAtEpochMs: Long,
  val errorMessage: String? = null,
)

data class AiGenerationResponse(
  val text: String,
  val modelUsed: String,
  val latencyMs: Long,
)

interface AiProviderAdapter {
  suspend fun testConnection(
    config: AiModelConfig,
    endpointBaseUrl: String,
    apiKey: String,
  ): AiConnectionTestResult

  suspend fun generateText(
    config: AiModelConfig,
    endpointBaseUrl: String,
    apiKey: String,
    systemPrompt: String,
    messages: List<AiChatTurn>,
    temperature: Float = 0.7f,
    maxTokens: Int = 2048,
    expectJson: Boolean = false,
  ): Result<AiGenerationResponse>
}

class AiAdapterRouter(
  private val httpClient: OkHttpClient = defaultOkHttpClient(),
) {
  private val openAiAdapter = OpenAiCompatibleAdapter(httpClient)
  private val anthropicAdapter = AnthropicMessagesAdapter(httpClient)
  private val geminiAdapter = GoogleGeminiRestAdapter(httpClient)
  private val huggingFaceAdapter = HuggingFaceAdapter(httpClient)

  suspend fun testConnection(
    config: AiModelConfig,
    apiKey: String,
  ): AiConnectionTestResult {
    val cleanKey = apiKey.trim()
    if (cleanKey.isEmpty()) {
      return AiConnectionTestResult(
        ok = false,
        httpStatusCode = 0,
        responseTimeMs = 0L,
        testedAtEpochMs = System.currentTimeMillis(),
        errorMessage = "API Key is required.",
      )
    }

    val resolution = resolveEndpointAndProtocol(config)
    val (endpointBaseUrl, protocol) =
      resolution.getOrElse { err ->
        return AiConnectionTestResult(
          ok = false,
          httpStatusCode = 0,
          responseTimeMs = 0L,
          testedAtEpochMs = System.currentTimeMillis(),
          errorMessage = AiProviderRegistry.sanitizeErrorForUi(err.message ?: "Invalid configuration", listOf(cleanKey)),
        )
      }

    return adapterFor(protocol).testConnection(config, endpointBaseUrl, cleanKey)
  }

  suspend fun generateText(
    config: AiModelConfig,
    apiKey: String,
    systemPrompt: String,
    messages: List<AiChatTurn>,
    temperature: Float = 0.7f,
    maxTokens: Int = 2048,
    expectJson: Boolean = false,
  ): Result<AiGenerationResponse> {
    val cleanKey = apiKey.trim()
    if (cleanKey.isEmpty()) {
      return Result.failure(IllegalStateException("Missing API Key for '${config.modelName}'."))
    }
    val (endpointBaseUrl, protocol) =
      resolveEndpointAndProtocol(config).getOrElse { err ->
        return Result.failure(
          IllegalStateException(
            AiProviderRegistry.sanitizeErrorForUi(err.message ?: "Invalid model configuration", listOf(cleanKey))
          )
        )
      }
    return adapterFor(protocol).generateText(
      config = config,
      endpointBaseUrl = endpointBaseUrl,
      apiKey = cleanKey,
      systemPrompt = systemPrompt,
      messages = messages,
      temperature = temperature,
      maxTokens = maxTokens,
      expectJson = expectJson,
    )
  }

  private fun adapterFor(protocol: AiProtocol): AiProviderAdapter =
    when (protocol) {
      AiProtocol.OPENAI_COMPATIBLE -> openAiAdapter
      AiProtocol.ANTHROPIC_MESSAGES -> anthropicAdapter
      AiProtocol.GOOGLE_GEMINI -> geminiAdapter
      AiProtocol.HUGGING_FACE -> huggingFaceAdapter
    }

  private fun resolveEndpointAndProtocol(config: AiModelConfig): Result<Pair<String, AiProtocol>> =
    when (config.mode) {
      AiConnectionMode.CUSTOM -> {
        AiProviderRegistry.validateCustomEndpointUrl(config.baseUrl).map { validUrl ->
          validUrl to AiProviderRegistry.detectProtocolFromUrl(validUrl)
        }
      }
      AiConnectionMode.DIRECT_API -> {
        AiProviderRegistry.resolveDirectApiProvider(config.modelName).map { spec ->
          spec.baseUrl to spec.protocol
        }
      }
    }

  companion object {
    fun defaultOkHttpClient(): OkHttpClient =
      OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()
  }
}

internal class OpenAiCompatibleAdapter(
  private val httpClient: OkHttpClient,
) : AiProviderAdapter {
  private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

  override suspend fun testConnection(
    config: AiModelConfig,
    endpointBaseUrl: String,
    apiKey: String,
  ): AiConnectionTestResult =
    withContext(Dispatchers.IO) {
      val startedAt = System.currentTimeMillis()
      val secrets = listOf(apiKey)
      try {
        withTimeout(20_000L) {
          val encodedModel = URLEncoder.encode(config.modelName.trim(), Charsets.UTF_8.name())
          val modelCheckReq =
            Request.Builder()
              .url("$endpointBaseUrl/models/$encodedModel")
              .get()
              .header("Accept", "application/json")
              .header("Authorization", "Bearer $apiKey")
              .build()

          httpClient.newCall(modelCheckReq).execute().use { resp ->
            val rawBody = resp.body?.string().orEmpty()
            val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
            if (resp.isSuccessful && isValidModelMetadataJson(rawBody)) {
              return@withTimeout AiConnectionTestResult(
                ok = true,
                httpStatusCode = resp.code,
                responseTimeMs = elapsed,
                testedAtEpochMs = System.currentTimeMillis(),
              )
            }
            if (resp.code == 401 || resp.code == 403) {
              return@withTimeout AiConnectionTestResult(
                ok = false,
                httpStatusCode = resp.code,
                responseTimeMs = elapsed,
                testedAtEpochMs = System.currentTimeMillis(),
                errorMessage = extractHttpErrorMessage(resp.code, rawBody, secrets),
              )
            }
            // Some OpenAI-compatible gateways do not expose GET /models/{id}; validate inference directly.
            if (resp.code != 404 && resp.code != 405 && resp.code != 501 && config.mode == AiConnectionMode.DIRECT_API) {
              return@withTimeout AiConnectionTestResult(
                ok = false,
                httpStatusCode = resp.code,
                responseTimeMs = elapsed,
                testedAtEpochMs = System.currentTimeMillis(),
                errorMessage = extractHttpErrorMessage(resp.code, rawBody, secrets),
              )
            }
          }

          val pingResult =
            executeChatCompletion(
              endpointBaseUrl = endpointBaseUrl,
              modelName = config.modelName.trim(),
              apiKey = apiKey,
              systemPrompt = "",
              messages = listOf(AiChatTurn(isUser = true, text = "Reply with OK.")),
              temperature = 0f,
              maxTokens = 1,
              expectJson = false,
            )
          val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
          if (pingResult.isSuccess) {
            AiConnectionTestResult(
              ok = true,
              httpStatusCode = 200,
              responseTimeMs = elapsed,
              testedAtEpochMs = System.currentTimeMillis(),
            )
          } else {
            val err = pingResult.exceptionOrNull()
            val statusCode = (err as? HttpStatusException)?.statusCode ?: 0
            AiConnectionTestResult(
              ok = false,
              httpStatusCode = statusCode,
              responseTimeMs = elapsed,
              testedAtEpochMs = System.currentTimeMillis(),
              errorMessage = AiProviderRegistry.sanitizeErrorForUi(err?.message ?: "Connection validation failed", secrets),
            )
          }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
        AiConnectionTestResult(
          ok = false,
          httpStatusCode = 0,
          responseTimeMs = elapsed,
          testedAtEpochMs = System.currentTimeMillis(),
          errorMessage = AiProviderRegistry.sanitizeErrorForUi(e.localizedMessage ?: "Network error while testing connection", secrets),
        )
      }
    }

  override suspend fun generateText(
    config: AiModelConfig,
    endpointBaseUrl: String,
    apiKey: String,
    systemPrompt: String,
    messages: List<AiChatTurn>,
    temperature: Float,
    maxTokens: Int,
    expectJson: Boolean,
  ): Result<AiGenerationResponse> =
    withContext(Dispatchers.IO) {
      val startedAt = System.currentTimeMillis()
      val secrets = listOf(apiKey)
      var useJsonFormat = expectJson
      var lastError: Throwable? = null

      try {
        withTimeout(65_000L) {
          for (attempt in 1..3) {
            val result =
              executeChatCompletion(
                endpointBaseUrl = endpointBaseUrl,
                modelName = config.modelName.trim(),
                apiKey = apiKey,
                systemPrompt = systemPrompt,
                messages = messages,
                temperature = temperature,
                maxTokens = maxTokens,
                expectJson = useJsonFormat,
              )
            if (result.isSuccess) {
              val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
              return@withTimeout Result.success(
                AiGenerationResponse(
                  text = result.getOrThrow(),
                  modelUsed = config.modelName.trim(),
                  latencyMs = elapsed,
                )
              )
            }
            val err = result.exceptionOrNull()
            lastError = err
            if (useJsonFormat && err is HttpStatusException && err.statusCode == 400 && err.message.orEmpty().contains("response_format", ignoreCase = true)) {
              useJsonFormat = false
              continue
            }
            val retryable =
              (err is HttpStatusException && err.statusCode in setOf(429, 502, 503, 504)) ||
                err is IOException
            if (!retryable || attempt == 3) {
              return@withTimeout Result.failure(
                IllegalStateException(
                  AiProviderRegistry.sanitizeErrorForUi(err?.message ?: "Model request failed", secrets)
                )
              )
            }
            delay(500L * attempt)
          }
          Result.failure(
            IllegalStateException(
              AiProviderRegistry.sanitizeErrorForUi(lastError?.message ?: "Model request failed", secrets)
            )
          )
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Result.failure(
          IllegalStateException(
            AiProviderRegistry.sanitizeErrorForUi(e.localizedMessage ?: "AI request failed", secrets)
          )
        )
      }
    }

  private fun executeChatCompletion(
    endpointBaseUrl: String,
    modelName: String,
    apiKey: String,
    systemPrompt: String,
    messages: List<AiChatTurn>,
    temperature: Float,
    maxTokens: Int,
    expectJson: Boolean,
  ): Result<String> {
    val secrets = listOf(apiKey)
    val msgArray = JSONArray()
    if (systemPrompt.isNotBlank()) {
      msgArray.put(JSONObject().put("role", "system").put("content", systemPrompt))
    }
    messages.forEach { turn ->
      msgArray.put(
        JSONObject()
          .put("role", if (turn.isUser) "user" else "assistant")
          .put("content", turn.text)
      )
    }
    val payload =
      JSONObject()
        .put("model", modelName)
        .put("messages", msgArray)
    val lowerModel = modelName.lowercase()
    val isReasoningModel =
      lowerModel.startsWith("o1") || lowerModel.startsWith("o3") || lowerModel.startsWith("o4")
    if (isReasoningModel) {
      payload.put("max_completion_tokens", maxTokens)
    } else {
      payload.put("max_tokens", maxTokens)
      payload.put("temperature", temperature.coerceIn(0f, 2f).toDouble())
    }
    if (expectJson) {
      payload.put("response_format", JSONObject().put("type", "json_object"))
    }

    val request =
      Request.Builder()
        .url("$endpointBaseUrl/chat/completions")
        .post(payload.toString().toRequestBody(jsonMediaType))
        .header("Accept", "application/json")
        .header("Content-Type", "application/json")
        .header("Authorization", "Bearer $apiKey")
        .build()

    return try {
      httpClient.newCall(request).execute().use { resp ->
        val rawBody = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          return Result.failure(
            HttpStatusException(resp.code, extractHttpErrorMessage(resp.code, rawBody, secrets))
          )
        }
        // The endpoint returned HTML (a web page) instead of JSON — the user likely
        // pointed at a provider website instead of its API endpoint.
        if (isLikelyHtmlResponse(rawBody)) {
          return Result.failure(
            IllegalStateException(
              "Endpoint returned a web page instead of JSON. This looks like a provider website, " +
              "not an API endpoint. For Google Gemini, use https://generativelanguage.googleapis.com/v1beta " +
              "as the Base URL."
            )
          )
        }
        val parsed = parseOpenAiText(rawBody)
        if (parsed.isEmpty()) {
          Result.failure(IllegalStateException("Endpoint returned HTTP ${resp.code} without valid message choices."))
        } else {
          Result.success(parsed)
        }
      }
    } catch (e: IOException) {
      Result.failure(e)
    } catch (e: Exception) {
      Result.failure(
        IllegalStateException(AiProviderRegistry.sanitizeErrorForUi(e.localizedMessage ?: "Invalid response JSON", secrets))
      )
    }
  }

  private fun isValidModelMetadataJson(rawBody: String): Boolean =
    runCatching {
      val obj = JSONObject(rawBody)
      obj.has("id") || obj.has("data") || obj.has("object")
    }.getOrDefault(false)

  /**
   * Returns true when [rawBody] looks like an HTML web page rather than a JSON API response.
   * Used to surface a clearer error when a user points the app at a provider's website
   * instead of its API endpoint.
   */
  private fun isLikelyHtmlResponse(rawBody: String): Boolean {
    val trimmed = rawBody.trim()
    return trimmed.startsWith("<!DOCTYPE") ||
      trimmed.startsWith("<html") ||
      trimmed.startsWith("<HTML") ||
      trimmed.startsWith("<!doctype")
  }

  private fun parseOpenAiText(rawBody: String): String =
    runCatching {
      val root = JSONObject(rawBody)
      val choices = root.optJSONArray("choices") ?: return ""
      if (choices.length() == 0) return ""
      val msg = choices.optJSONObject(0)?.optJSONObject("message") ?: return ""
      val contentAny = msg.opt("content")
      when (contentAny) {
        is String -> contentAny.trim()
        is JSONArray ->
          buildString {
            for (i in 0 until contentAny.length()) {
              val part = contentAny.optJSONObject(i) ?: continue
              append(part.optString("text"))
            }
          }.trim()
        else -> ""
      }
    }.getOrDefault("")
}

internal class AnthropicMessagesAdapter(
  private val httpClient: OkHttpClient,
) : AiProviderAdapter {
  private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

  override suspend fun testConnection(
    config: AiModelConfig,
    endpointBaseUrl: String,
    apiKey: String,
  ): AiConnectionTestResult =
    withContext(Dispatchers.IO) {
      val startedAt = System.currentTimeMillis()
      val secrets = listOf(apiKey)
      try {
        withTimeout(20_000L) {
          val encodedModel = URLEncoder.encode(config.modelName.trim(), Charsets.UTF_8.name())
          val modelReq =
            Request.Builder()
              .url("$endpointBaseUrl/models/$encodedModel")
              .get()
              .header("Accept", "application/json")
              .header("x-api-key", apiKey)
              .header("anthropic-version", ANTHROPIC_VERSION)
              .build()

          httpClient.newCall(modelReq).execute().use { resp ->
            val rawBody = resp.body?.string().orEmpty()
            val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
            if (resp.isSuccessful && runCatching { JSONObject(rawBody).has("id") }.getOrDefault(false)) {
              return@withTimeout AiConnectionTestResult(
                ok = true,
                httpStatusCode = resp.code,
                responseTimeMs = elapsed,
                testedAtEpochMs = System.currentTimeMillis(),
              )
            }
            if (resp.code == 401 || resp.code == 403 || resp.code == 404) {
              return@withTimeout AiConnectionTestResult(
                ok = false,
                httpStatusCode = resp.code,
                responseTimeMs = elapsed,
                testedAtEpochMs = System.currentTimeMillis(),
                errorMessage = extractHttpErrorMessage(resp.code, rawBody, secrets),
              )
            }
          }

          val ping =
            executeMessagesCall(
              endpointBaseUrl = endpointBaseUrl,
              modelName = config.modelName.trim(),
              apiKey = apiKey,
              systemPrompt = "",
              messages = listOf(AiChatTurn(isUser = true, text = "Reply with OK.")),
              temperature = 0f,
              maxTokens = 1,
            )
          val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
          if (ping.isSuccess) {
            AiConnectionTestResult(
              ok = true,
              httpStatusCode = 200,
              responseTimeMs = elapsed,
              testedAtEpochMs = System.currentTimeMillis(),
            )
          } else {
            val err = ping.exceptionOrNull()
            AiConnectionTestResult(
              ok = false,
              httpStatusCode = (err as? HttpStatusException)?.statusCode ?: 0,
              responseTimeMs = elapsed,
              testedAtEpochMs = System.currentTimeMillis(),
              errorMessage = AiProviderRegistry.sanitizeErrorForUi(err?.message ?: "Anthropic connection failed", secrets),
            )
          }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
        AiConnectionTestResult(
          ok = false,
          httpStatusCode = 0,
          responseTimeMs = elapsed,
          testedAtEpochMs = System.currentTimeMillis(),
          errorMessage = AiProviderRegistry.sanitizeErrorForUi(e.localizedMessage ?: "Network error", secrets),
        )
      }
    }

  override suspend fun generateText(
    config: AiModelConfig,
    endpointBaseUrl: String,
    apiKey: String,
    systemPrompt: String,
    messages: List<AiChatTurn>,
    temperature: Float,
    maxTokens: Int,
    expectJson: Boolean,
  ): Result<AiGenerationResponse> =
    withContext(Dispatchers.IO) {
      val startedAt = System.currentTimeMillis()
      val secrets = listOf(apiKey)
      var lastError: Throwable? = null
      try {
        withTimeout(65_000L) {
          for (attempt in 1..3) {
            val res =
              executeMessagesCall(
                endpointBaseUrl = endpointBaseUrl,
                modelName = config.modelName.trim(),
                apiKey = apiKey,
                systemPrompt = systemPrompt,
                messages = messages,
                temperature = temperature,
                maxTokens = maxTokens,
              )
            if (res.isSuccess) {
              val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
              return@withTimeout Result.success(
                AiGenerationResponse(
                  text = res.getOrThrow(),
                  modelUsed = config.modelName.trim(),
                  latencyMs = elapsed,
                )
              )
            }
            val err = res.exceptionOrNull()
            lastError = err
            val retryable =
              (err is HttpStatusException && err.statusCode in setOf(429, 502, 503, 504, 529)) ||
                err is IOException
            if (!retryable || attempt == 3) {
              return@withTimeout Result.failure(
                IllegalStateException(
                  AiProviderRegistry.sanitizeErrorForUi(err?.message ?: "Anthropic request failed", secrets)
                )
              )
            }
            delay(500L * attempt)
          }
          Result.failure(
            IllegalStateException(
              AiProviderRegistry.sanitizeErrorForUi(lastError?.message ?: "Anthropic request failed", secrets)
            )
          )
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Result.failure(
          IllegalStateException(
            AiProviderRegistry.sanitizeErrorForUi(e.localizedMessage ?: "Anthropic request failed", secrets)
          )
        )
      }
    }

  private fun executeMessagesCall(
    endpointBaseUrl: String,
    modelName: String,
    apiKey: String,
    systemPrompt: String,
    messages: List<AiChatTurn>,
    temperature: Float,
    maxTokens: Int,
  ): Result<String> {
    val secrets = listOf(apiKey)
    val msgArr = JSONArray()
    messages.forEach { turn ->
      msgArr.put(
        JSONObject()
          .put("role", if (turn.isUser) "user" else "assistant")
          .put("content", turn.text)
      )
    }
    val payload =
      JSONObject()
        .put("model", modelName)
        .put("max_tokens", maxTokens.coerceAtLeast(1))
        .put("temperature", temperature.coerceIn(0f, 1f).toDouble())
        .put("messages", msgArr)
    if (systemPrompt.isNotBlank()) {
      payload.put("system", systemPrompt)
    }

    val req =
      Request.Builder()
        .url("$endpointBaseUrl/messages")
        .post(payload.toString().toRequestBody(jsonMediaType))
        .header("Accept", "application/json")
        .header("Content-Type", "application/json")
        .header("x-api-key", apiKey)
        .header("anthropic-version", ANTHROPIC_VERSION)
        .build()

    return try {
      httpClient.newCall(req).execute().use { resp ->
        val rawBody = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          return Result.failure(
            HttpStatusException(resp.code, extractHttpErrorMessage(resp.code, rawBody, secrets))
          )
        }
        val text = parseAnthropicText(rawBody)
        if (text.isEmpty()) {
          Result.failure(IllegalStateException("Anthropic returned HTTP ${resp.code} with empty content."))
        } else {
          Result.success(text)
        }
      }
    } catch (e: IOException) {
      Result.failure(e)
    } catch (e: Exception) {
      Result.failure(
        IllegalStateException(AiProviderRegistry.sanitizeErrorForUi(e.localizedMessage ?: "Invalid Anthropic response", secrets))
      )
    }
  }

  private fun parseAnthropicText(rawBody: String): String =
    runCatching {
      val contentArr = JSONObject(rawBody).optJSONArray("content") ?: return ""
      buildString {
        for (i in 0 until contentArr.length()) {
          val block = contentArr.optJSONObject(i) ?: continue
          if (block.optString("type") == "text") {
            append(block.optString("text"))
          }
        }
      }.trim()
    }.getOrDefault("")

  companion object {
    private const val ANTHROPIC_VERSION = "2023-06-01"
  }
}

internal class GoogleGeminiRestAdapter(
  private val httpClient: OkHttpClient,
) : AiProviderAdapter {
  private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

  override suspend fun testConnection(
    config: AiModelConfig,
    endpointBaseUrl: String,
    apiKey: String,
  ): AiConnectionTestResult =
    withContext(Dispatchers.IO) {
      val startedAt = System.currentTimeMillis()
      val secrets = listOf(apiKey)
      try {
        withTimeout(20_000L) {
          val encodedModel = URLEncoder.encode(config.modelName.trim(), Charsets.UTF_8.name())
          val request =
            Request.Builder()
              .url("$endpointBaseUrl/models/$encodedModel")
              .get()
              .header("Accept", "application/json")
              .header("x-goog-api-key", apiKey)
              .build()

          httpClient.newCall(request).execute().use { resp ->
            val rawBody = resp.body?.string().orEmpty()
            val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
            if (resp.isSuccessful && runCatching { JSONObject(rawBody).has("name") }.getOrDefault(false)) {
              AiConnectionTestResult(
                ok = true,
                httpStatusCode = resp.code,
                responseTimeMs = elapsed,
                testedAtEpochMs = System.currentTimeMillis(),
              )
            } else {
              AiConnectionTestResult(
                ok = false,
                httpStatusCode = resp.code,
                responseTimeMs = elapsed,
                testedAtEpochMs = System.currentTimeMillis(),
                errorMessage = extractHttpErrorMessage(resp.code, rawBody, secrets),
              )
            }
          }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
        AiConnectionTestResult(
          ok = false,
          httpStatusCode = 0,
          responseTimeMs = elapsed,
          testedAtEpochMs = System.currentTimeMillis(),
          errorMessage = AiProviderRegistry.sanitizeErrorForUi(e.localizedMessage ?: "Network error", secrets),
        )
      }
    }

  override suspend fun generateText(
    config: AiModelConfig,
    endpointBaseUrl: String,
    apiKey: String,
    systemPrompt: String,
    messages: List<AiChatTurn>,
    temperature: Float,
    maxTokens: Int,
    expectJson: Boolean,
  ): Result<AiGenerationResponse> =
    withContext(Dispatchers.IO) {
      val startedAt = System.currentTimeMillis()
      val secrets = listOf(apiKey)
      var lastError: Throwable? = null
      try {
        withTimeout(65_000L) {
          for (attempt in 1..3) {
            val res =
              executeGenerateContent(
                endpointBaseUrl = endpointBaseUrl,
                modelName = config.modelName.trim(),
                apiKey = apiKey,
                systemPrompt = systemPrompt,
                messages = messages,
                temperature = temperature,
                maxTokens = maxTokens,
                expectJson = expectJson,
              )
            if (res.isSuccess) {
              val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
              return@withTimeout Result.success(
                AiGenerationResponse(
                  text = res.getOrThrow(),
                  modelUsed = config.modelName.trim(),
                  latencyMs = elapsed,
                )
              )
            }
            val err = res.exceptionOrNull()
            lastError = err
            val retryable =
              (err is HttpStatusException && err.statusCode in setOf(429, 502, 503, 504)) ||
                err is IOException
            if (!retryable || attempt == 3) {
              return@withTimeout Result.failure(
                IllegalStateException(
                  AiProviderRegistry.sanitizeErrorForUi(err?.message ?: "Gemini request failed", secrets)
                )
              )
            }
            delay(500L * attempt)
          }
          Result.failure(
            IllegalStateException(
              AiProviderRegistry.sanitizeErrorForUi(lastError?.message ?: "Gemini request failed", secrets)
            )
          )
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Result.failure(
          IllegalStateException(
            AiProviderRegistry.sanitizeErrorForUi(e.localizedMessage ?: "Gemini request failed", secrets)
          )
        )
      }
    }

  private fun executeGenerateContent(
    endpointBaseUrl: String,
    modelName: String,
    apiKey: String,
    systemPrompt: String,
    messages: List<AiChatTurn>,
    temperature: Float,
    maxTokens: Int,
    expectJson: Boolean,
  ): Result<String> {
    val secrets = listOf(apiKey)
    val contents = JSONArray()
    messages.forEach { turn ->
      contents.put(
        JSONObject()
          .put("role", if (turn.isUser) "user" else "model")
          .put("parts", JSONArray().put(JSONObject().put("text", turn.text)))
      )
    }
    val genConfig =
      JSONObject()
        .put("temperature", temperature.coerceIn(0f, 2f).toDouble())
        .put("maxOutputTokens", maxTokens.coerceAtLeast(1))
    if (expectJson) {
      genConfig.put("responseMimeType", "application/json")
    }
    val payload =
      JSONObject()
        .put("contents", contents)
        .put("generationConfig", genConfig)
    if (systemPrompt.isNotBlank()) {
      payload.put(
        "systemInstruction",
        JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))),
      )
    }
    val encodedModel = URLEncoder.encode(modelName, Charsets.UTF_8.name())
    val req =
      Request.Builder()
        .url("$endpointBaseUrl/models/$encodedModel:generateContent")
        .post(payload.toString().toRequestBody(jsonMediaType))
        .header("Accept", "application/json")
        .header("Content-Type", "application/json")
        .header("x-goog-api-key", apiKey)
        .build()

    return try {
      httpClient.newCall(req).execute().use { resp ->
        val rawBody = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          return Result.failure(
            HttpStatusException(resp.code, extractHttpErrorMessage(resp.code, rawBody, secrets))
          )
        }
        val text = parseGeminiText(rawBody)
        if (text.isEmpty()) {
          Result.failure(IllegalStateException("Gemini returned HTTP ${resp.code} with no text candidates."))
        } else {
          Result.success(text)
        }
      }
    } catch (e: IOException) {
      Result.failure(e)
    } catch (e: Exception) {
      Result.failure(
        IllegalStateException(AiProviderRegistry.sanitizeErrorForUi(e.localizedMessage ?: "Invalid Gemini response", secrets))
      )
    }
  }

  private fun parseGeminiText(rawBody: String): String =
    runCatching {
      val root = JSONObject(rawBody)
      val candidates = root.optJSONArray("candidates") ?: return ""
      if (candidates.length() == 0) return ""
      val parts = candidates.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts") ?: return ""
      buildString {
        for (i in 0 until parts.length()) {
          append(parts.optJSONObject(i)?.optString("text").orEmpty())
        }
      }.trim()
    }.getOrDefault("")
}

internal class HuggingFaceAdapter(
  private val httpClient: OkHttpClient,
) : AiProviderAdapter {
  private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

  override suspend fun testConnection(
    config: AiModelConfig,
    endpointBaseUrl: String,
    apiKey: String,
  ): AiConnectionTestResult =
    withContext(Dispatchers.IO) {
      val startedAt = System.currentTimeMillis()
      val secrets = listOf(apiKey)
      try {
        withTimeout(30_000L) {
          val encodedModel = URLEncoder.encode(config.modelName.trim(), Charsets.UTF_8.name())
          val url = if (endpointBaseUrl.contains("/models/")) {
            endpointBaseUrl
          } else {
            "$endpointBaseUrl/models/$encodedModel"
          }
          val payload =
            JSONObject()
              .put("inputs", "Reply with OK.")
              .put(
                "parameters",
                JSONObject().put("max_new_tokens", 10).put("temperature", 0.0)
              )
          val request =
            Request.Builder()
              .url(url)
              .post(payload.toString().toRequestBody(jsonMediaType))
              .header("Accept", "application/json")
              .header("Content-Type", "application/json")
              .header("Authorization", "Bearer $apiKey")
              .build()

          httpClient.newCall(request).execute().use { resp ->
            val rawBody = resp.body?.string().orEmpty()
            val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
            if (resp.isSuccessful && parseHfText(rawBody).isNotEmpty()) {
              return@withTimeout AiConnectionTestResult(
                ok = true,
                httpStatusCode = resp.code,
                responseTimeMs = elapsed,
                testedAtEpochMs = System.currentTimeMillis(),
              )
            }
            if (resp.code == 401 || resp.code == 403) {
              return@withTimeout AiConnectionTestResult(
                ok = false,
                httpStatusCode = resp.code,
                responseTimeMs = elapsed,
                testedAtEpochMs = System.currentTimeMillis(),
                errorMessage = extractHttpErrorMessage(resp.code, rawBody, secrets),
              )
            }
            return@withTimeout AiConnectionTestResult(
              ok = false,
              httpStatusCode = resp.code,
              responseTimeMs = elapsed,
              testedAtEpochMs = System.currentTimeMillis(),
              errorMessage = AiProviderRegistry.sanitizeErrorForUi(
                "Hugging Face returned HTTP ${resp.code}: ${parseHfError(rawBody).ifBlank { rawBody.take(200) }}",
                secrets,
              ),
            )
          }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
        AiConnectionTestResult(
          ok = false,
          httpStatusCode = 0,
          responseTimeMs = elapsed,
          testedAtEpochMs = System.currentTimeMillis(),
          errorMessage = AiProviderRegistry.sanitizeErrorForUi(
            e.localizedMessage ?: "Hugging Face connection failed",
            secrets,
          ),
        )
      }
    }

  override suspend fun generateText(
    config: AiModelConfig,
    endpointBaseUrl: String,
    apiKey: String,
    systemPrompt: String,
    messages: List<AiChatTurn>,
    temperature: Float,
    maxTokens: Int,
    expectJson: Boolean,
  ): Result<AiGenerationResponse> =
    withContext(Dispatchers.IO) {
      val startedAt = System.currentTimeMillis()
      val secrets = listOf(apiKey)
      var lastError: Throwable? = null
      try {
        withTimeout(65_000L) {
          for (attempt in 1..3) {
            val res =
              executeHfInference(
                endpointBaseUrl = endpointBaseUrl,
                modelName = config.modelName.trim(),
                apiKey = apiKey,
                systemPrompt = systemPrompt,
                messages = messages,
                temperature = temperature,
                maxTokens = maxTokens,
                expectJson = expectJson,
              )
            if (res.isSuccess) {
              val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
              return@withTimeout Result.success(
                AiGenerationResponse(
                  text = res.getOrThrow(),
                  modelUsed = config.modelName.trim(),
                  latencyMs = elapsed,
                )
              )
            }
            val err = res.exceptionOrNull()
            lastError = err
            val retryable =
              (err is HttpStatusException && err.statusCode in setOf(429, 502, 503, 504)) ||
                err is IOException
            if (!retryable || attempt == 3) {
              return@withTimeout Result.failure(
                IllegalStateException(
                  AiProviderRegistry.sanitizeErrorForUi(err?.message ?: "Hugging Face request failed", secrets)
                )
              )
            }
            delay(500L * attempt)
          }
          Result.failure(
            IllegalStateException(
              AiProviderRegistry.sanitizeErrorForUi(lastError?.message ?: "Hugging Face request failed", secrets)
            )
          )
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Result.failure(
          IllegalStateException(
            AiProviderRegistry.sanitizeErrorForUi(e.localizedMessage ?: "Hugging Face request failed", secrets)
          )
        )
      }
    }

  private fun executeHfInference(
    endpointBaseUrl: String,
    modelName: String,
    apiKey: String,
    systemPrompt: String,
    messages: List<AiChatTurn>,
    temperature: Float,
    maxTokens: Int,
    expectJson: Boolean,
  ): Result<String> {
    val secrets = listOf(apiKey)
    val url = if (endpointBaseUrl.contains("/models/")) {
      endpointBaseUrl
    } else {
      "$endpointBaseUrl/models/${URLEncoder.encode(modelName, Charsets.UTF_8.name())}"
    }

    val promptBuilder = StringBuilder()
    if (systemPrompt.isNotBlank()) {
      promptBuilder.append(systemPrompt).append("\n\n")
    }
    messages.forEach { turn ->
      val role = if (turn.isUser) "User" else "Assistant"
      promptBuilder.append("$role: ${turn.text}\n")
    }
    promptBuilder.append("Assistant: ")
    val prompt = promptBuilder.toString()

    val parameters = JSONObject()
      .put("max_new_tokens", maxTokens.coerceAtLeast(1))
      .put("temperature", temperature.coerceIn(0.0f, 2.0f).toDouble())
      .put("return_full_text", false)
    if (expectJson) {
      parameters.put("response_format", JSONObject().put("type", "json_object"))
    }

    val payload =
      JSONObject()
        .put("inputs", prompt)
        .put("parameters", parameters)

    val request =
      Request.Builder()
        .url(url)
        .post(payload.toString().toRequestBody(jsonMediaType))
        .header("Accept", "application/json")
        .header("Content-Type", "application/json")
        .header("Authorization", "Bearer $apiKey")
        .build()

    return try {
      httpClient.newCall(request).execute().use { resp ->
        val rawBody = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          return Result.failure(
            HttpStatusException(resp.code, extractHttpErrorMessage(resp.code, rawBody, secrets))
          )
        }
        val text = parseHfText(rawBody)
        if (text.isEmpty()) {
          return Result.failure(
            IllegalStateException(
              "Hugging Face returned HTTP ${resp.code} with no generated text."
            )
          )
        } else {
          Result.success(text)
        }
      }
    } catch (e: IOException) {
      Result.failure(e)
    } catch (e: Exception) {
      Result.failure(
        IllegalStateException(
          AiProviderRegistry.sanitizeErrorForUi(e.localizedMessage ?: "Invalid Hugging Face response", secrets)
        )
      )
    }
  }

  private fun parseHfText(rawBody: String): String =
    runCatching {
      val trimmed = rawBody.trim()
      if (trimmed.startsWith("[")) {
        val arr = JSONArray(trimmed)
        if (arr.length() > 0) {
          arr.optJSONObject(0)?.optString("generated_text")?.trim().orEmpty()
        } else {
          ""
        }
      } else {
        val obj = JSONObject(trimmed)
        obj.optString("generated_text").trim()
      }
    }.getOrDefault("")

  private fun parseHfError(rawBody: String): String =
    runCatching {
      val obj = JSONObject(rawBody)
      obj.optString("error").takeIf { it.isNotBlank() }.orEmpty()
    }.getOrDefault("")
}

private class HttpStatusException(
  val statusCode: Int,
  override val message: String,
) : Exception(message)

internal fun extractHttpErrorMessage(
  statusCode: Int,
  rawBody: String,
  knownSecrets: Collection<String>,
): String {
  val apiMessage =
    runCatching {
      val obj = JSONObject(rawBody)
      obj.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
        ?: obj.optString("message").takeIf { it.isNotBlank() }
        ?: obj.optString("detail").takeIf { it.isNotBlank() }
    }.getOrNull()

  val baseMsg =
    when {
      apiMessage != null -> "HTTP $statusCode: $apiMessage"
      statusCode == 401 || statusCode == 403 -> "HTTP $statusCode: Authentication failed. Verify your API key."
      statusCode == 404 -> "HTTP $statusCode: Model or endpoint not found."
      statusCode == 429 -> "HTTP $statusCode: Rate limit or quota exceeded."
      statusCode >= 500 -> "HTTP $statusCode: Provider server error."
      else -> "HTTP $statusCode: Request failed."
    }
  return AiProviderRegistry.sanitizeErrorForUi(baseMsg, knownSecrets)
}
