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
  private val cohereAdapter = CohereChatAdapter(httpClient)
  private val customRestAdapter = CustomRestAdapter(httpClient)

  suspend fun testConnection(
    config: AiModelConfig,
    apiKey: String,
  ): AiConnectionTestResult {
    val cleanKey = apiKey.trim()
    if (cleanKey.isEmpty() && config.requiresApiKey) {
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
    if (cleanKey.isEmpty() && config.requiresApiKey) {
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
      AiProtocol.COHERE_CHAT -> cohereAdapter
      AiProtocol.CUSTOM_REST -> customRestAdapter
    }

  private fun resolveEndpointAndProtocol(config: AiModelConfig): Result<Pair<String, AiProtocol>> {
    val catalogProvider = AiProviderRegistry.findProviderById(config.providerId)
    if (catalogProvider != null) {
      val chosenUrl = config.baseUrl.trim().ifBlank { catalogProvider.defaultBaseUrl }
      val allowLocal = catalogProvider.id == "ollama" || catalogProvider.allowCustomBaseUrl
      return AiProviderRegistry.validateCustomEndpointUrl(
        rawUrl = chosenUrl,
        allowLocalHttp = allowLocal,
        stripOpenAiSuffix = catalogProvider.protocol == AiProtocol.OPENAI_COMPATIBLE,
      ).map { validUrl -> validUrl to catalogProvider.protocol }
    }

    return when (config.mode) {
      AiConnectionMode.CUSTOM -> {
        val protocol = config.resolvedProtocol
        AiProviderRegistry.validateCustomEndpointUrl(
          rawUrl = config.baseUrl,
          allowLocalHttp = false,
          stripOpenAiSuffix = protocol == AiProtocol.OPENAI_COMPATIBLE,
        ).map { validUrl -> validUrl to protocol }
      }
      AiConnectionMode.DIRECT_API -> {
        AiProviderRegistry.resolveDirectApiProvider(config.modelName).map { spec ->
          spec.baseUrl to spec.protocol
        }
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

internal fun effectiveHeadersFor(config: AiModelConfig): Map<String, String> {
  val providerDefaults = AiProviderRegistry.findProviderById(config.providerId)?.defaultHeaders.orEmpty()
  return buildMap {
    putAll(providerDefaults)
    putAll(config.customHeaders)
  }
}

internal fun Request.Builder.applyExtraHeaders(
  headers: Map<String, String>,
  skipReservedContentHeaders: Boolean = true,
): Request.Builder {
  headers.forEach { (rawKey, rawValue) ->
    val key = rawKey.trim()
    val value = rawValue.trim()
    if (key.isEmpty()) return@forEach
    if (skipReservedContentHeaders &&
      (key.equals("Content-Type", ignoreCase = true) || key.equals("Accept", ignoreCase = true))
    ) {
      return@forEach
    }
    header(key, value)
  }
  return this
}

internal class OpenAiCompatibleAdapter(
  private val httpClient: OkHttpClient,
) : AiProviderAdapter {
  private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

  /**
   * Validates via an actual model completion response — never marks Connected from GET /models or bare HTTP 200.
   */
  override suspend fun testConnection(
    config: AiModelConfig,
    endpointBaseUrl: String,
    apiKey: String,
  ): AiConnectionTestResult =
    withContext(Dispatchers.IO) {
      val startedAt = System.currentTimeMillis()
      val secrets = listOfNotNull(apiKey.takeIf { it.isNotBlank() })
      try {
        withTimeout(25_000L) {
          val pingResult =
            executeChatCompletion(
              config = config,
              endpointBaseUrl = endpointBaseUrl,
              modelName = config.modelName.trim(),
              apiKey = apiKey,
              systemPrompt = "",
              messages = listOf(AiChatTurn(isUser = true, text = "Reply with OK.")),
              temperature = 0f,
              maxTokens = 32,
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
      val secrets = listOfNotNull(apiKey.takeIf { it.isNotBlank() })
      var useJsonFormat = expectJson
      var lastError: Throwable? = null

      try {
        withTimeout(65_000L) {
          for (attempt in 1..3) {
            val result =
              executeChatCompletion(
                config = config,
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
    config: AiModelConfig,
    endpointBaseUrl: String,
    modelName: String,
    apiKey: String,
    systemPrompt: String,
    messages: List<AiChatTurn>,
    temperature: Float,
    maxTokens: Int,
    expectJson: Boolean,
  ): Result<String> {
    val secrets = listOfNotNull(apiKey.takeIf { it.isNotBlank() })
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

    val builder =
      Request.Builder()
        .url("$endpointBaseUrl/chat/completions")
        .post(payload.toString().toRequestBody(jsonMediaType))
        .header("Accept", "application/json")
        .header("Content-Type", "application/json")
    if (apiKey.isNotBlank()) {
      builder.header("Authorization", "Bearer $apiKey")
    }
    builder.applyExtraHeaders(effectiveHeadersFor(config))

    return try {
      httpClient.newCall(builder.build()).execute().use { resp ->
        val rawBody = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          return Result.failure(
            HttpStatusException(resp.code, extractHttpErrorMessage(resp.code, rawBody, secrets))
          )
        }
        extractEmbeddedJsonError(rawBody, secrets)?.let { embeddedErr ->
          return Result.failure(HttpStatusException(resp.code, embeddedErr))
        }
        val parsed = parseOpenAiText(rawBody)
        if (parsed.isEmpty()) {
          Result.failure(IllegalStateException("Endpoint returned HTTP ${resp.code} without a valid model response."))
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

  private fun parseOpenAiText(rawBody: String): String =
    runCatching {
      val root = JSONObject(rawBody)
      val choices = root.optJSONArray("choices") ?: return ""
      if (choices.length() == 0) return ""
      val first = choices.optJSONObject(0) ?: return ""
      val msg = first.optJSONObject("message")
      if (msg != null) {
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
          else -> msg.optString("reasoning_content").trim()
        }
      } else {
        first.optString("text").trim()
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
        withTimeout(25_000L) {
          val ping =
            executeMessagesCall(
              config = config,
              endpointBaseUrl = endpointBaseUrl,
              modelName = config.modelName.trim(),
              apiKey = apiKey,
              systemPrompt = "",
              messages = listOf(AiChatTurn(isUser = true, text = "Reply with OK.")),
              temperature = 0f,
              maxTokens = 32,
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
                config = config,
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
    config: AiModelConfig,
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
        .applyExtraHeaders(effectiveHeadersFor(config))
        .build()

    return try {
      httpClient.newCall(req).execute().use { resp ->
        val rawBody = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          return Result.failure(
            HttpStatusException(resp.code, extractHttpErrorMessage(resp.code, rawBody, secrets))
          )
        }
        extractEmbeddedJsonError(rawBody, secrets)?.let { embeddedErr ->
          return Result.failure(HttpStatusException(resp.code, embeddedErr))
        }
        val text = parseAnthropicText(rawBody)
        if (text.isEmpty()) {
          Result.failure(IllegalStateException("Anthropic returned HTTP ${resp.code} without a valid model response."))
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

  /**
   * Validates via actual generateContent inference — never marks Connected solely from GET /models metadata.
   */
  override suspend fun testConnection(
    config: AiModelConfig,
    endpointBaseUrl: String,
    apiKey: String,
  ): AiConnectionTestResult =
    withContext(Dispatchers.IO) {
      val startedAt = System.currentTimeMillis()
      val secrets = listOf(apiKey)
      try {
        withTimeout(25_000L) {
          val ping =
            executeGenerateContent(
              config = config,
              endpointBaseUrl = endpointBaseUrl,
              modelName = config.modelName.trim(),
              apiKey = apiKey,
              systemPrompt = "",
              messages = listOf(AiChatTurn(isUser = true, text = "Reply with OK.")),
              temperature = 0f,
              maxTokens = 32,
              expectJson = false,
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
              errorMessage = AiProviderRegistry.sanitizeErrorForUi(err?.message ?: "Gemini connection failed", secrets),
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
              executeGenerateContent(
                config = config,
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
    config: AiModelConfig,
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
        .applyExtraHeaders(effectiveHeadersFor(config))
        .build()

    return try {
      httpClient.newCall(req).execute().use { resp ->
        val rawBody = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          return Result.failure(
            HttpStatusException(resp.code, extractHttpErrorMessage(resp.code, rawBody, secrets))
          )
        }
        extractEmbeddedJsonError(rawBody, secrets)?.let { embeddedErr ->
          return Result.failure(HttpStatusException(resp.code, embeddedErr))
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

internal class CohereChatAdapter(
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
        withTimeout(25_000L) {
          val ping =
            executeCohereChat(
              config = config,
              endpointBaseUrl = endpointBaseUrl,
              modelName = config.modelName.trim(),
              apiKey = apiKey,
              systemPrompt = "",
              messages = listOf(AiChatTurn(isUser = true, text = "Reply with OK.")),
              temperature = 0f,
              maxTokens = 32,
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
              errorMessage = AiProviderRegistry.sanitizeErrorForUi(err?.message ?: "Cohere connection failed", secrets),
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
              executeCohereChat(
                config = config,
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
              (err is HttpStatusException && err.statusCode in setOf(429, 502, 503, 504)) ||
                err is IOException
            if (!retryable || attempt == 3) {
              return@withTimeout Result.failure(
                IllegalStateException(
                  AiProviderRegistry.sanitizeErrorForUi(err?.message ?: "Cohere request failed", secrets)
                )
              )
            }
            delay(500L * attempt)
          }
          Result.failure(
            IllegalStateException(
              AiProviderRegistry.sanitizeErrorForUi(lastError?.message ?: "Cohere request failed", secrets)
            )
          )
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Result.failure(
          IllegalStateException(
            AiProviderRegistry.sanitizeErrorForUi(e.localizedMessage ?: "Cohere request failed", secrets)
          )
        )
      }
    }

  private fun executeCohereChat(
    config: AiModelConfig,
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
    if (systemPrompt.isNotBlank()) {
      msgArr.put(JSONObject().put("role", "system").put("content", systemPrompt))
    }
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
        .put("messages", msgArr)
        .put("temperature", temperature.coerceIn(0f, 1f).toDouble())
        .put("max_tokens", maxTokens.coerceAtLeast(1))

    val req =
      Request.Builder()
        .url("$endpointBaseUrl/chat")
        .post(payload.toString().toRequestBody(jsonMediaType))
        .header("Accept", "application/json")
        .header("Content-Type", "application/json")
        .header("Authorization", "Bearer $apiKey")
        .applyExtraHeaders(effectiveHeadersFor(config))
        .build()

    return try {
      httpClient.newCall(req).execute().use { resp ->
        val rawBody = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          return Result.failure(
            HttpStatusException(resp.code, extractHttpErrorMessage(resp.code, rawBody, secrets))
          )
        }
        extractEmbeddedJsonError(rawBody, secrets)?.let { embeddedErr ->
          return Result.failure(HttpStatusException(resp.code, embeddedErr))
        }
        val text = parseCohereText(rawBody)
        if (text.isEmpty()) {
          Result.failure(IllegalStateException("Cohere returned HTTP ${resp.code} without a valid model response."))
        } else {
          Result.success(text)
        }
      }
    } catch (e: IOException) {
      Result.failure(e)
    } catch (e: Exception) {
      Result.failure(
        IllegalStateException(AiProviderRegistry.sanitizeErrorForUi(e.localizedMessage ?: "Invalid Cohere response", secrets))
      )
    }
  }

  private fun parseCohereText(rawBody: String): String =
    runCatching {
      val root = JSONObject(rawBody)
      val message = root.optJSONObject("message")
      if (message != null) {
        val contentArr = message.optJSONArray("content")
        if (contentArr != null) {
          val joined =
            buildString {
              for (i in 0 until contentArr.length()) {
                val block = contentArr.optJSONObject(i) ?: continue
                append(block.optString("text"))
              }
            }.trim()
          if (joined.isNotEmpty()) return joined
        }
        val directStr = message.optString("text").trim()
        if (directStr.isNotEmpty()) return directStr
      }
      root.optString("text").trim()
    }.getOrDefault("")
}

internal class CustomRestAdapter(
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
      val secrets = listOfNotNull(apiKey.takeIf { it.isNotBlank() })
      try {
        withTimeout(25_000L) {
          val ping =
            executeCustomRestCall(
              config = config,
              endpointUrl = endpointBaseUrl,
              modelName = config.modelName.trim(),
              apiKey = apiKey,
              systemPrompt = "",
              messages = listOf(AiChatTurn(isUser = true, text = "Reply with OK.")),
              temperature = 0f,
              maxTokens = 32,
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
              errorMessage = AiProviderRegistry.sanitizeErrorForUi(err?.message ?: "Custom REST validation failed", secrets),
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
      val secrets = listOfNotNull(apiKey.takeIf { it.isNotBlank() })
      var lastError: Throwable? = null
      try {
        withTimeout(65_000L) {
          for (attempt in 1..3) {
            val res =
              executeCustomRestCall(
                config = config,
                endpointUrl = endpointBaseUrl,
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
              (err is HttpStatusException && err.statusCode in setOf(429, 502, 503, 504)) ||
                err is IOException
            if (!retryable || attempt == 3) {
              return@withTimeout Result.failure(
                IllegalStateException(
                  AiProviderRegistry.sanitizeErrorForUi(err?.message ?: "Custom REST request failed", secrets)
                )
              )
            }
            delay(500L * attempt)
          }
          Result.failure(
            IllegalStateException(
              AiProviderRegistry.sanitizeErrorForUi(lastError?.message ?: "Custom REST request failed", secrets)
            )
          )
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Result.failure(
          IllegalStateException(
            AiProviderRegistry.sanitizeErrorForUi(e.localizedMessage ?: "Custom REST request failed", secrets)
          )
        )
      }
    }

  private fun executeCustomRestCall(
    config: AiModelConfig,
    endpointUrl: String,
    modelName: String,
    apiKey: String,
    systemPrompt: String,
    messages: List<AiChatTurn>,
    temperature: Float,
    maxTokens: Int,
  ): Result<String> {
    val secrets = listOfNotNull(apiKey.takeIf { it.isNotBlank() })
    val msgArr = JSONArray()
    if (systemPrompt.isNotBlank()) {
      msgArr.put(JSONObject().put("role", "system").put("content", systemPrompt))
    }
    messages.forEach { turn ->
      msgArr.put(
        JSONObject()
          .put("role", if (turn.isUser) "user" else "assistant")
          .put("content", turn.text)
      )
    }
    val combinedPrompt =
      buildString {
        if (systemPrompt.isNotBlank()) append(systemPrompt).append("\n\n")
        append(messages.lastOrNull()?.text.orEmpty())
      }.trim()

    val payload =
      JSONObject()
        .put("model", modelName)
        .put("messages", msgArr)
        .put("prompt", combinedPrompt)
        .put("max_tokens", maxTokens.coerceAtLeast(1))
        .put("temperature", temperature.coerceIn(0f, 2f).toDouble())

    val extraHeaders = effectiveHeadersFor(config)
    val builder =
      Request.Builder()
        .url(endpointUrl)
        .post(payload.toString().toRequestBody(jsonMediaType))
        .header("Accept", "application/json")
        .header("Content-Type", "application/json")
    val hasExplicitAuthHeader =
      extraHeaders.keys.any {
        it.equals("Authorization", ignoreCase = true) ||
          it.equals("x-api-key", ignoreCase = true) ||
          it.equals("api-key", ignoreCase = true)
      }
    if (apiKey.isNotBlank() && !hasExplicitAuthHeader) {
      builder.header("Authorization", "Bearer $apiKey")
    }
    builder.applyExtraHeaders(extraHeaders)

    return try {
      httpClient.newCall(builder.build()).execute().use { resp ->
        val rawBody = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          return Result.failure(
            HttpStatusException(resp.code, extractHttpErrorMessage(resp.code, rawBody, secrets))
          )
        }
        extractEmbeddedJsonError(rawBody, secrets)?.let { embeddedErr ->
          return Result.failure(HttpStatusException(resp.code, embeddedErr))
        }
        val text = parseGenericCustomRestText(rawBody)
        if (text.isEmpty()) {
          Result.failure(
            IllegalStateException("Custom REST endpoint returned HTTP ${resp.code} without a recognizable model response.")
          )
        } else {
          Result.success(text)
        }
      }
    } catch (e: IOException) {
      Result.failure(e)
    } catch (e: Exception) {
      Result.failure(
        IllegalStateException(AiProviderRegistry.sanitizeErrorForUi(e.localizedMessage ?: "Invalid Custom REST response", secrets))
      )
    }
  }

  private fun parseGenericCustomRestText(rawBody: String): String =
    runCatching {
      val trimmed = rawBody.trim()
      if (trimmed.isEmpty()) return ""
      val root = JSONObject(trimmed)
      // OpenAI style
      val choices = root.optJSONArray("choices")
      if (choices != null && choices.length() > 0) {
        val first = choices.optJSONObject(0)
        val msgContent = first?.optJSONObject("message")?.optString("content")?.trim().orEmpty()
        if (msgContent.isNotEmpty()) return msgContent
        val textChoice = first?.optString("text")?.trim().orEmpty()
        if (textChoice.isNotEmpty()) return textChoice
      }
      // Anthropic / Cohere content array style
      val contentArr = root.optJSONArray("content")
      if (contentArr != null && contentArr.length() > 0) {
        val joined =
          buildString {
            for (i in 0 until contentArr.length()) {
              append(contentArr.optJSONObject(i)?.optString("text").orEmpty())
            }
          }.trim()
        if (joined.isNotEmpty()) return joined
      }
      // Gemini candidates style
      val candidates = root.optJSONArray("candidates")
      if (candidates != null && candidates.length() > 0) {
        val parts = candidates.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
        if (parts != null) {
          val joined =
            buildString {
              for (i in 0 until parts.length()) {
                append(parts.optJSONObject(i)?.optString("text").orEmpty())
              }
            }.trim()
          if (joined.isNotEmpty()) return joined
        }
      }
      // Common REST response keys
      for (key in listOf("text", "output", "response", "content", "result", "answer", "generated_text")) {
        val v = root.optString(key).trim()
        if (v.isNotEmpty() && !v.startsWith("{") && !v.startsWith("[")) return v
      }
      val nestedMsg = root.optJSONObject("message")?.optString("content")?.trim().orEmpty()
      if (nestedMsg.isNotEmpty()) return nestedMsg
      val nestedData = root.optJSONObject("data")
      if (nestedData != null) {
        for (key in listOf("text", "output", "response", "content", "result")) {
          val v = nestedData.optString(key).trim()
          if (v.isNotEmpty()) return v
        }
      }
      ""
    }.getOrDefault("")
}

private class HttpStatusException(
  val statusCode: Int,
  override val message: String,
) : Exception(message)

internal fun extractEmbeddedJsonError(
  rawBody: String,
  knownSecrets: Collection<String>,
): String? =
  runCatching {
    val obj = JSONObject(rawBody.trim())
    val errVal = obj.opt("error")
    val msg =
      when (errVal) {
        is JSONObject -> errVal.optString("message").takeIf { it.isNotBlank() } ?: errVal.optString("type").takeIf { it.isNotBlank() }
        is String -> errVal.takeIf { it.isNotBlank() }
        else -> null
      }
    msg?.let { AiProviderRegistry.sanitizeErrorForUi("Provider error: $it", knownSecrets) }
  }.getOrNull()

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
