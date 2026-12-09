package com.example.data.remote.ai

import com.example.domain.model.AiAuthScheme
import com.example.domain.model.AiCapability
import com.example.domain.model.AiConnectionMode
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiProtocol
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.URLEncoder
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

import android.util.Base64
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class AiAttachmentPayload(
  val filename: String,
  val mimeType: String,
  val dataBase64: String = "",
  val textContent: String = "",
)

data class AiChatTurn(
  val isUser: Boolean,
  val text: String,
  val attachments: List<AiAttachmentPayload> = emptyList(),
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
  val finishReason: String = "",
  val isTruncated: Boolean = false,
)

data class AiGenerationOptions(
  val topP: Float? = null,
  val topK: Int? = null,
  val frequencyPenalty: Float? = null,
  val presencePenalty: Float? = null,
  val stopSequences: List<String> = emptyList(),
  val seed: Int? = null,
  val streaming: Boolean? = null,
  val timeoutMs: Int? = null,
)

private data class RawTextCompletion(
  val text: String,
  val finishReason: String = "",
  val isTruncated: Boolean = false,
  val blockReason: String = "",
  val thoughtsTokenCount: Int = 0,
  val hasThoughtParts: Boolean = false,
)

private data class RawHttpResult(
  val code: Int,
  val isSuccessful: Boolean,
  val body: String,
)

private const val TEST_CONNECTION_TIMEOUT_MS = 22_000L

private suspend fun OkHttpClient.executeCancellable(
  request: Request,
  timeoutMs: Long? = null,
): RawHttpResult =
  suspendCancellableCoroutine { cont ->
    val client =
      if (timeoutMs != null && timeoutMs > 0L) {
        newBuilder()
          .callTimeout(timeoutMs, TimeUnit.MILLISECONDS)
          .readTimeout(timeoutMs, TimeUnit.MILLISECONDS)
          .build()
      } else {
        this
      }
    val call = client.newCall(request)
    cont.invokeOnCancellation { runCatching { call.cancel() } }
    call.enqueue(
      object : Callback {
        override fun onFailure(call: Call, e: IOException) {
          if (cont.isActive) cont.resumeWithException(e)
        }

        override fun onResponse(call: Call, response: Response) {
          try {
            response.use { resp ->
              val bodyStr = resp.body?.string().orEmpty()
              val result =
                RawHttpResult(
                  code = resp.code,
                  isSuccessful = resp.isSuccessful,
                  body = bodyStr,
                )
              if (cont.isActive) cont.resume(result)
            }
          } catch (t: Throwable) {
            if (cont.isActive) cont.resumeWithException(t)
          }
        }
      }
    )
  }

internal fun formatAdapterErrorForUi(
  err: Throwable?,
  knownSecrets: Collection<String>,
  fallback: String,
): String {
  val raw = err?.message ?: err?.localizedMessage ?: fallback
  val sanitized = AiProviderRegistry.sanitizeErrorForUi(raw, knownSecrets)
  val lower = sanitized.lowercase()
  return when {
    err is TimeoutCancellationException ||
      err is SocketTimeoutException ||
      err is InterruptedIOException ||
      lower == "timeout" ||
      lower == "read timed out" ||
      lower.contains("timed out") ->
      "Connection timed out waiting for model response. Tap Test Connection to retry."
    err is UnknownHostException || lower.contains("unable to resolve host") ->
      "Could not reach API server. Check your internet connection and Base URL."
    err is ConnectException || lower.contains("failed to connect") ->
      "Could not connect to API server. Verify the endpoint URL and try again."
    err is SSLException ->
      "Secure SSL/TLS handshake failed with the API endpoint."
    else -> sanitized
  }
}

data class AiGeneratedImageResult(
  val modelUsed: String,
  val mimeType: String,
  val dataBase64: String,
  val latencyMs: Long,
)

data class AiVideoJobResult(
  val operationName: String,
  val status: String,
  val videoUri: String? = null,
  val errorMessage: String? = null,
  val modelUsed: String = "",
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
    responseJsonSchema: JSONObject? = null,
    options: AiGenerationOptions = AiGenerationOptions(),
  ): Result<AiGenerationResponse>
}

class AiAdapterRouter(
  private val httpClient: OkHttpClient = defaultOkHttpClient(),
  private val maxGooglePages: Int = AiModelDiscoveryClient.DEFAULT_MAX_GOOGLE_PAGES,
) {
  private val openAiAdapter = OpenAiCompatibleAdapter(httpClient)
  private val anthropicAdapter = AnthropicMessagesAdapter(httpClient)
  private val geminiAdapter = GoogleGeminiRestAdapter(httpClient)
  private val cohereAdapter = CohereChatAdapter(httpClient)
  private val customRestAdapter = CustomRestAdapter(httpClient)
  private val specializedAdapter = SpecializedProviderAdapter(httpClient)
  private val discoveryClient = AiModelDiscoveryClient(httpClient, maxGooglePages = maxGooglePages)

  suspend fun fetchAvailableModels(
    apiLabel: String,
    endpointBaseUrl: String,
    protocol: AiProtocol,
    apiKey: String,
    authScheme: AiAuthScheme,
    customHeaders: Map<String, String> = emptyMap(),
  ): AiModelDiscoveryResult =
    discoveryClient.fetchModelsDirect(
      apiLabel = apiLabel,
      endpointBaseUrl = endpointBaseUrl,
      protocol = protocol,
      apiKey = apiKey,
      authScheme = authScheme,
      customHeaders = customHeaders,
    )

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
    responseJsonSchema: JSONObject? = null,
    options: AiGenerationOptions = AiGenerationOptions(),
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
      responseJsonSchema = responseJsonSchema,
      options = options,
    )
  }

  suspend fun generateImage(
    config: AiModelConfig,
    apiKey: String,
    prompt: String,
    aspectRatio: String = "1:1",
    size: String = "1024x1024",
    modelOverride: String? = null,
  ): Result<AiGeneratedImageResult> {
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
    return when (protocol) {
      AiProtocol.GOOGLE_GEMINI,
      AiProtocol.GOOGLE_AI_STUDIO ->
        geminiAdapter.generateImage(
          config = config,
          endpointBaseUrl = endpointBaseUrl,
          apiKey = cleanKey,
          modelName = modelOverride?.trim()?.ifBlank { null } ?: config.modelName.trim(),
          prompt = prompt,
          aspectRatio = aspectRatio,
        )
      AiProtocol.OPENAI_COMPATIBLE ->
        openAiAdapter.generateImage(
          config = config,
          endpointBaseUrl = endpointBaseUrl,
          apiKey = cleanKey,
          modelName = modelOverride?.trim()?.ifBlank { null }
            ?: if (config.supports(AiCapability.IMAGE)) config.modelName.trim() else "gpt-image-1",
          prompt = prompt,
          size = size,
        )
      AiProtocol.BFL_FLUX,
      AiProtocol.STABILITY_AI,
      AiProtocol.IDEOGRAM,
      AiProtocol.FAL_AI ->
        specializedAdapter.generateImage(
          config = config,
          endpointBaseUrl = endpointBaseUrl,
          apiKey = cleanKey,
          modelName = modelOverride?.trim()?.ifBlank { null } ?: config.modelName.trim(),
          prompt = prompt,
          aspectRatio = aspectRatio,
        )
      else ->
        Result.failure(
          IllegalStateException("Provider '${config.resolvedProviderName}' does not expose direct image generation.")
        )
    }
  }

  suspend fun startVideoGeneration(
    config: AiModelConfig,
    apiKey: String,
    prompt: String,
    aspectRatio: String = "16:9",
    durationSeconds: Int = 5,
    modelOverride: String? = null,
  ): Result<AiVideoJobResult> {
    val cleanKey = apiKey.trim()
    if (cleanKey.isEmpty() && config.requiresApiKey) {
      return Result.failure(IllegalStateException("Missing API Key for video generation."))
    }
    val (endpointBaseUrl, protocol) =
      resolveEndpointAndProtocol(config).getOrElse { err ->
        return Result.failure(
          IllegalStateException(
            AiProviderRegistry.sanitizeErrorForUi(err.message ?: "Invalid model configuration", listOf(cleanKey))
          )
        )
      }
    return when (protocol) {
      AiProtocol.GOOGLE_GEMINI,
      AiProtocol.GOOGLE_AI_STUDIO -> {
        val selectedVideoModel =
          modelOverride?.trim()?.ifBlank { null }
            ?: config.modelName.trim().takeIf {
              config.supports(AiCapability.VIDEO) || it.contains("veo", ignoreCase = true)
            }
            ?: return Result.failure(
              IllegalStateException(
                "No video-capable Gemini/Veo model selected. Connect an API key and select a video model from the live model list."
              )
            )
        geminiAdapter.startVideoGeneration(
          config = config,
          endpointBaseUrl = endpointBaseUrl,
          apiKey = cleanKey,
          modelName = selectedVideoModel,
          prompt = prompt,
          aspectRatio = aspectRatio,
          durationSeconds = durationSeconds,
        )
      }
      AiProtocol.RUNWAY,
      AiProtocol.LUMA,
      AiProtocol.KLING,
      AiProtocol.REPLICATE ->
        specializedAdapter.startVideoGeneration(
          config = config,
          endpointBaseUrl = endpointBaseUrl,
          apiKey = cleanKey,
          modelName = modelOverride?.trim()?.ifBlank { null } ?: config.modelName.trim(),
          prompt = prompt,
          aspectRatio = aspectRatio,
          durationSeconds = durationSeconds,
        )
      else ->
        Result.failure(
          IllegalStateException("Direct video generation requires a video-capable provider (Gemini Veo, Runway, Luma, Kling, or Replicate).")
        )
    }
  }

  suspend fun pollVideoGeneration(
    config: AiModelConfig,
    apiKey: String,
    operationName: String,
  ): Result<AiVideoJobResult> {
    val cleanKey = apiKey.trim()
    if (cleanKey.isEmpty() && config.requiresApiKey) {
      return Result.failure(IllegalStateException("Missing API Key."))
    }
    val (endpointBaseUrl, protocol) =
      resolveEndpointAndProtocol(config).getOrElse { err ->
        return Result.failure(
          IllegalStateException(
            AiProviderRegistry.sanitizeErrorForUi(err.message ?: "Invalid model configuration", listOf(cleanKey))
          )
        )
      }
    return when (protocol) {
      AiProtocol.RUNWAY,
      AiProtocol.LUMA,
      AiProtocol.KLING,
      AiProtocol.REPLICATE ->
        specializedAdapter.pollVideoOperation(
          config = config,
          endpointBaseUrl = endpointBaseUrl,
          apiKey = cleanKey,
          operationName = operationName,
        )
      else ->
        geminiAdapter.pollVideoOperation(
          config = config,
          endpointBaseUrl = endpointBaseUrl,
          apiKey = cleanKey,
          operationName = operationName,
        )
    }
  }

  private fun adapterFor(protocol: AiProtocol): AiProviderAdapter =
    when (protocol) {
      AiProtocol.OPENAI_COMPATIBLE -> openAiAdapter
      AiProtocol.ANTHROPIC_MESSAGES -> anthropicAdapter
      AiProtocol.GOOGLE_GEMINI,
      AiProtocol.GOOGLE_AI_STUDIO -> geminiAdapter
      AiProtocol.COHERE_CHAT -> cohereAdapter
      AiProtocol.CUSTOM_REST -> customRestAdapter
      AiProtocol.VOYAGE_AI,
      AiProtocol.JINA_AI,
      AiProtocol.BFL_FLUX,
      AiProtocol.STABILITY_AI,
      AiProtocol.IDEOGRAM,
      AiProtocol.FAL_AI,
      AiProtocol.RUNWAY,
      AiProtocol.LUMA,
      AiProtocol.KLING,
      AiProtocol.REPLICATE,
      AiProtocol.ELEVENLABS,
      AiProtocol.DEEPGRAM,
      AiProtocol.ASSEMBLYAI,
      AiProtocol.CARTESIA -> specializedAdapter
    }

  private fun resolveEndpointAndProtocol(config: AiModelConfig): Result<Pair<String, AiProtocol>> {
    val cleanUrl = config.baseUrl.trim()
    if (cleanUrl.isNotEmpty()) {
      val protocol = config.resolvedProtocol
      val parsedHost = okhttp3.HttpUrl.Builder().let { cleanUrl }
      val allowLocal =
        config.authScheme == AiAuthScheme.NONE ||
          cleanUrl.startsWith("http://127.0.0.1") ||
          cleanUrl.startsWith("http://localhost") ||
          cleanUrl.startsWith("http://10.0.2.2")
      return AiProviderRegistry.validateCustomEndpointUrl(
        rawUrl = cleanUrl,
        allowLocalHttp = allowLocal,
        stripOpenAiSuffix = protocol == AiProtocol.OPENAI_COMPATIBLE,
      ).map { validUrl -> validUrl to protocol }
    }

    return when (config.mode) {
      AiConnectionMode.CUSTOM -> {
        Result.failure(InvalidEndpointUrlException("Base URL is required."))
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

internal fun effectiveHeadersFor(config: AiModelConfig): Map<String, String> = config.customHeaders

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
   * Validates via an actual model response matching the model's capability —
   * never marks Connected from GET /models or bare HTTP 200.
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
        withTimeout(TEST_CONNECTION_TIMEOUT_MS) {
          val pingResult =
            when {
              config.capabilities == setOf(AiCapability.EMBEDDING) ||
                (!config.isChatCapable && config.supports(AiCapability.EMBEDDING)) ->
                executeEmbeddingPing(config, endpointBaseUrl, config.modelName.trim(), apiKey)
              !config.isChatCapable && config.supports(AiCapability.IMAGE) ->
                executeOpenAiImageAccountOrPing(config, endpointBaseUrl, config.modelName.trim(), apiKey)
              else ->
                executeChatCompletion(
                  config = config,
                  endpointBaseUrl = endpointBaseUrl,
                  modelName = config.modelName.trim(),
                  apiKey = apiKey,
                  systemPrompt = "",
                  messages = listOf(AiChatTurn(isUser = true, text = "Reply with OK.")),
                  temperature = 0f,
                  maxTokens = 256,
                  expectJson = false,
                  timeoutMs = TEST_CONNECTION_TIMEOUT_MS,
                )
            }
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
              errorMessage = formatAdapterErrorForUi(err, secrets, "Connection validation failed"),
            )
          }
        }
      } catch (e: TimeoutCancellationException) {
        val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
        AiConnectionTestResult(
          ok = false,
          httpStatusCode = 0,
          responseTimeMs = elapsed,
          testedAtEpochMs = System.currentTimeMillis(),
          errorMessage = formatAdapterErrorForUi(e, secrets, "Connection timed out"),
        )
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
        AiConnectionTestResult(
          ok = false,
          httpStatusCode = 0,
          responseTimeMs = elapsed,
          testedAtEpochMs = System.currentTimeMillis(),
          errorMessage = formatAdapterErrorForUi(e, secrets, "Network error while testing connection"),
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
    responseJsonSchema: JSONObject?,
    options: AiGenerationOptions,
  ): Result<AiGenerationResponse> =
    withContext(Dispatchers.IO) {
      val startedAt = System.currentTimeMillis()
      val secrets = listOfNotNull(apiKey.takeIf { it.isNotBlank() })
      var useJsonFormat = expectJson
      var lastError: Throwable? = null
      val timeoutLimitMs = options.timeoutMs?.toLong()?.coerceIn(1_000L, 180_000L) ?: 65_000L

      try {
        withTimeout(timeoutLimitMs) {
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
                options = options,
                timeoutMs = timeoutLimitMs,
              )
            if (result.isSuccess) {
              val completion = result.getOrThrow()
              val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
              return@withTimeout Result.success(
                AiGenerationResponse(
                  text = completion.text,
                  modelUsed = config.modelName.trim(),
                  latencyMs = elapsed,
                  finishReason = completion.finishReason,
                  isTruncated = completion.isTruncated,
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
                  formatAdapterErrorForUi(err, secrets, "Model request failed")
                )
              )
            }
            delay(500L * attempt)
          }
          Result.failure(
            IllegalStateException(
              formatAdapterErrorForUi(lastError, secrets, "Model request failed")
            )
          )
        }
      } catch (e: TimeoutCancellationException) {
        Result.failure(IllegalStateException(formatAdapterErrorForUi(e, secrets, "AI request timed out")))
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Result.failure(
          IllegalStateException(formatAdapterErrorForUi(e, secrets, "AI request failed"))
        )
      }
    }

  private suspend fun executeChatCompletion(
    config: AiModelConfig,
    endpointBaseUrl: String,
    modelName: String,
    apiKey: String,
    systemPrompt: String,
    messages: List<AiChatTurn>,
    temperature: Float,
    maxTokens: Int,
    expectJson: Boolean,
    options: AiGenerationOptions = AiGenerationOptions(),
    timeoutMs: Long? = null,
  ): Result<RawTextCompletion> {
    val secrets = listOfNotNull(apiKey.takeIf { it.isNotBlank() })
    val msgArray = JSONArray()
    if (systemPrompt.isNotBlank()) {
      msgArray.put(JSONObject().put("role", "system").put("content", systemPrompt))
    }
    messages.forEach { turn ->
      val role = if (turn.isUser) "user" else "assistant"
      if (turn.attachments.isEmpty()) {
        msgArray.put(
          JSONObject()
            .put("role", role)
            .put("content", turn.text)
        )
      } else {
        val parts = JSONArray()
        val combinedText =
          buildString {
            if (turn.text.isNotBlank()) append(turn.text)
            turn.attachments.forEach { att ->
              if (att.textContent.isNotBlank()) {
                if (isNotEmpty()) append("\n\n")
                append("[Attached file: ").append(att.filename).append(" (").append(att.mimeType).append(")]\n")
                append(att.textContent)
              } else if (!att.mimeType.startsWith("image/", ignoreCase = true)) {
                if (isNotEmpty()) append("\n\n")
                append("[Attached media: ").append(att.filename).append(" (").append(att.mimeType).append(")]")
              }
            }
          }.ifBlank { "Analyze the attached image(s)." }
        parts.put(JSONObject().put("type", "text").put("text", combinedText))
        turn.attachments.forEach { att ->
          if (att.mimeType.startsWith("image/", ignoreCase = true) && att.dataBase64.isNotBlank()) {
            parts.put(
              JSONObject()
                .put("type", "image_url")
                .put("image_url", JSONObject().put("url", "data:${att.mimeType};base64,${att.dataBase64}"))
            )
          }
        }
        msgArray.put(JSONObject().put("role", role).put("content", parts))
      }
    }
    val payload =
      JSONObject()
        .put("model", modelName)
        .put("messages", msgArray)
    val lowerModel = modelName.lowercase()
    val paramSupport = config.supportedParameters()
    val isReasoningModel =
      lowerModel.startsWith("o1") || lowerModel.startsWith("o3") || lowerModel.startsWith("o4")
    if (isReasoningModel) {
      payload.put("max_completion_tokens", maxTokens)
    } else {
      payload.put("max_tokens", maxTokens)
      if (paramSupport.temperature) {
        payload.put("temperature", temperature.coerceIn(0f, 2f).toDouble())
      }
      if (paramSupport.topP) {
        options.topP?.let { payload.put("top_p", it.coerceIn(0f, 1f).toDouble()) }
      }
      if (paramSupport.frequencyPenalty) {
        options.frequencyPenalty?.let { payload.put("frequency_penalty", it.coerceIn(-2f, 2f).toDouble()) }
      }
      if (paramSupport.presencePenalty) {
        options.presencePenalty?.let { payload.put("presence_penalty", it.coerceIn(-2f, 2f).toDouble()) }
      }
      if (paramSupport.seed) {
        options.seed?.let { payload.put("seed", it) }
      }
    }
    if (paramSupport.stopSequences && options.stopSequences.isNotEmpty()) {
      payload.put("stop", JSONArray(options.stopSequences.take(4)))
    }
    if (expectJson && paramSupport.jsonMode) {
      payload.put("response_format", JSONObject().put("type", "json_object"))
    }

    val extraHeaders = effectiveHeadersFor(config)
    val builder =
      Request.Builder()
        .url("$endpointBaseUrl/chat/completions")
        .post(payload.toString().toRequestBody(jsonMediaType))
        .header("Accept", "application/json")
        .header("Content-Type", "application/json")
        .applyAuthScheme(config.authScheme, apiKey, extraHeaders)
        .applyExtraHeaders(extraHeaders)

    return try {
      val resp = httpClient.executeCancellable(builder.build(), timeoutMs = timeoutMs)
      val rawBody = resp.body
      if (!resp.isSuccessful) {
        return Result.failure(
          HttpStatusException(resp.code, extractHttpErrorMessage(resp.code, rawBody, secrets))
        )
      }
      extractEmbeddedJsonError(rawBody, secrets)?.let { embeddedErr ->
        return Result.failure(HttpStatusException(resp.code, embeddedErr))
      }
      val completion = parseOpenAiCompletion(rawBody)
      if (completion.text.isEmpty()) {
        Result.failure(IllegalStateException("Endpoint returned HTTP ${resp.code} without a valid model response."))
      } else {
        Result.success(completion)
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: IOException) {
      Result.failure(e)
    } catch (e: Exception) {
      Result.failure(
        IllegalStateException(formatAdapterErrorForUi(e, secrets, "Invalid response JSON"))
      )
    }
  }

  private fun parseOpenAiCompletion(rawBody: String): RawTextCompletion =
    runCatching {
      val root = JSONObject(rawBody)
      val choices = root.optJSONArray("choices") ?: return RawTextCompletion("")
      if (choices.length() == 0) return RawTextCompletion("")
      val first = choices.optJSONObject(0) ?: return RawTextCompletion("")
      val finishReason = first.optString("finish_reason").trim()
      val truncated =
        finishReason.equals("length", ignoreCase = true) ||
          finishReason.equals("max_tokens", ignoreCase = true)
      val msg = first.optJSONObject("message")
      val text =
        if (msg != null) {
          val contentAny = msg.opt("content")
          when (contentAny) {
            is String -> if (contentAny.isNotBlank()) contentAny.trim() else "OK"
            is JSONArray ->
              buildString {
                for (i in 0 until contentAny.length()) {
                  val part = contentAny.optJSONObject(i) ?: continue
                  append(part.optString("text"))
                }
              }.trim().ifBlank { "OK" }
            is JSONObject -> contentAny.toString()
            null -> {
              val reasoning = msg.optString("reasoning_content").trim()
              if (reasoning.isNotBlank()) reasoning else "OK"
            }
            else -> {
              val reasoning = msg.optString("reasoning_content").trim()
              if (reasoning.isNotBlank()) reasoning else "OK"
            }
          }
        } else {
          first.optString("text").trim().ifBlank { "OK" }
        }
      RawTextCompletion(text = text, finishReason = finishReason, isTruncated = truncated)
    }.getOrDefault(RawTextCompletion(""))

  private fun executeEmbeddingPing(
    config: AiModelConfig,
    endpointBaseUrl: String,
    modelName: String,
    apiKey: String,
  ): Result<String> {
    val secrets = listOfNotNull(apiKey.takeIf { it.isNotBlank() })
    val payload =
      JSONObject()
        .put("model", modelName)
        .put("input", "LWflow connection verification")
    val extraHeaders = effectiveHeadersFor(config)
    val req =
      Request.Builder()
        .url("$endpointBaseUrl/embeddings")
        .post(payload.toString().toRequestBody(jsonMediaType))
        .header("Accept", "application/json")
        .header("Content-Type", "application/json")
        .applyAuthScheme(config.authScheme, apiKey, extraHeaders)
        .applyExtraHeaders(extraHeaders)
        .build()
    return try {
      httpClient.newCall(req).execute().use { resp ->
        val raw = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          return Result.failure(HttpStatusException(resp.code, extractHttpErrorMessage(resp.code, raw, secrets)))
        }
        extractEmbeddedJsonError(raw, secrets)?.let { return Result.failure(HttpStatusException(resp.code, it)) }
        val vec = JSONObject(raw).optJSONArray("data")?.optJSONObject(0)?.optJSONArray("embedding")
        if (vec == null || vec.length() == 0) {
          Result.failure(IllegalStateException("Embeddings endpoint returned HTTP ${resp.code} without a vector."))
        } else {
          Result.success("embedding_ok:${vec.length()}")
        }
      }
    } catch (e: IOException) {
      Result.failure(e)
    } catch (e: Exception) {
      Result.failure(IllegalStateException(AiProviderRegistry.sanitizeErrorForUi(e.localizedMessage ?: "Invalid embedding JSON", secrets)))
    }
  }

  private fun executeOpenAiImageAccountOrPing(
    config: AiModelConfig,
    endpointBaseUrl: String,
    modelName: String,
    apiKey: String,
  ): Result<String> {
    val secrets = listOfNotNull(apiKey.takeIf { it.isNotBlank() })
    val extraHeaders = effectiveHeadersFor(config)
    if (config.providerId.equals("recraft", ignoreCase = true)) {
      val req =
        Request.Builder()
          .url("$endpointBaseUrl/users/me")
          .get()
          .header("Accept", "application/json")
          .applyAuthScheme(config.authScheme, apiKey, extraHeaders)
          .applyExtraHeaders(extraHeaders)
          .build()
      return httpClient.newCall(req).execute().use { resp ->
        val raw = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          Result.failure(HttpStatusException(resp.code, extractHttpErrorMessage(resp.code, raw, secrets)))
        } else {
          val obj = runCatching { JSONObject(raw) }.getOrNull()
          if (obj != null && (obj.has("id") || obj.has("credits") || obj.has("email"))) {
            Result.success("recraft_verified")
          } else {
            Result.failure(IllegalStateException("Recraft returned HTTP ${resp.code} without user metadata."))
          }
        }
      }
    }
    val encoded = URLEncoder.encode(modelName, Charsets.UTF_8.name())
    val req =
      Request.Builder()
        .url("$endpointBaseUrl/models/$encoded")
        .get()
        .header("Accept", "application/json")
        .applyAuthScheme(config.authScheme, apiKey, extraHeaders)
        .applyExtraHeaders(extraHeaders)
        .build()
    return httpClient.newCall(req).execute().use { resp ->
      val raw = resp.body?.string().orEmpty()
      if (!resp.isSuccessful) {
        Result.failure(HttpStatusException(resp.code, extractHttpErrorMessage(resp.code, raw, secrets)))
      } else {
        val obj = runCatching { JSONObject(raw) }.getOrNull()
        if (obj != null && obj.optString("id").isNotBlank()) {
          Result.success("image_model_verified")
        } else {
          Result.failure(IllegalStateException("Endpoint returned HTTP ${resp.code} without model verification."))
        }
      }
    }
  }

  suspend fun generateImage(
    config: AiModelConfig,
    endpointBaseUrl: String,
    apiKey: String,
    modelName: String,
    prompt: String,
    size: String,
  ): Result<AiGeneratedImageResult> =
    withContext(Dispatchers.IO) {
      val startedAt = System.currentTimeMillis()
      val secrets = listOfNotNull(apiKey.takeIf { it.isNotBlank() })
      try {
        withTimeout(90_000L) {
          val resolvedModel =
            if (modelName.contains("image", ignoreCase = true) ||
              modelName.contains("recraft", ignoreCase = true) ||
              modelName.contains("flux", ignoreCase = true) ||
              modelName.contains("dall-e", ignoreCase = true)
            ) {
              modelName
            } else {
              "gpt-image-1"
            }
          val payload =
            JSONObject()
              .put("model", resolvedModel)
              .put("prompt", prompt)
              .put("n", 1)
              .put("size", size.ifBlank { "1024x1024" })
          if (resolvedModel.contains("dall-e", ignoreCase = true)) {
            payload.put("response_format", "b64_json")
          }
          val builder =
            Request.Builder()
              .url("$endpointBaseUrl/images/generations")
              .post(payload.toString().toRequestBody(jsonMediaType))
              .header("Accept", "application/json")
              .header("Content-Type", "application/json")
              .applyExtraHeaders(effectiveHeadersFor(config))
          if (apiKey.isNotBlank()) {
            builder.header("Authorization", "Bearer $apiKey")
          }
          httpClient.newCall(builder.build()).execute().use { resp ->
            val rawBody = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
              return@withTimeout Result.failure(
                IllegalStateException(extractHttpErrorMessage(resp.code, rawBody, secrets))
              )
            }
            extractEmbeddedJsonError(rawBody, secrets)?.let { err ->
              return@withTimeout Result.failure(IllegalStateException(err))
            }
            val root = JSONObject(rawBody)
            val first = root.optJSONArray("data")?.optJSONObject(0)
            val b64Direct = first?.optString("b64_json").orEmpty().trim()
            val imageUrl = first?.optString("url").orEmpty().trim()
            val finalB64 =
              when {
                b64Direct.isNotEmpty() -> b64Direct
                imageUrl.startsWith("https://") -> {
                  val imgReq = Request.Builder().url(imageUrl).get().build()
                  httpClient.newCall(imgReq).execute().use { imgResp ->
                    if (!imgResp.isSuccessful) "" else {
                      val bytes = imgResp.body?.bytes()
                      if (bytes != null && bytes.isNotEmpty()) Base64.encodeToString(bytes, Base64.NO_WRAP) else ""
                    }
                  }
                }
                else -> ""
              }
            if (finalB64.isEmpty()) {
              Result.failure(IllegalStateException("Image endpoint returned HTTP ${resp.code} without image data."))
            } else {
              val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
              Result.success(
                AiGeneratedImageResult(
                  modelUsed = resolvedModel,
                  mimeType = "image/png",
                  dataBase64 = finalB64,
                  latencyMs = elapsed,
                )
              )
            }
          }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Result.failure(
          IllegalStateException(AiProviderRegistry.sanitizeErrorForUi(e.localizedMessage ?: "Image generation failed", secrets))
        )
      }
    }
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
        withTimeout(TEST_CONNECTION_TIMEOUT_MS) {
          val ping =
            executeMessagesCall(
              config = config,
              endpointBaseUrl = endpointBaseUrl,
              modelName = config.modelName.trim(),
              apiKey = apiKey,
              systemPrompt = "",
              messages = listOf(AiChatTurn(isUser = true, text = "Reply with OK.")),
              temperature = 0f,
              maxTokens = 256,
              timeoutMs = TEST_CONNECTION_TIMEOUT_MS,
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
              errorMessage = formatAdapterErrorForUi(err, secrets, "Anthropic connection failed"),
            )
          }
        }
      } catch (e: TimeoutCancellationException) {
        val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
        AiConnectionTestResult(
          ok = false,
          httpStatusCode = 0,
          responseTimeMs = elapsed,
          testedAtEpochMs = System.currentTimeMillis(),
          errorMessage = formatAdapterErrorForUi(e, secrets, "Connection timed out"),
        )
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
        AiConnectionTestResult(
          ok = false,
          httpStatusCode = 0,
          responseTimeMs = elapsed,
          testedAtEpochMs = System.currentTimeMillis(),
          errorMessage = formatAdapterErrorForUi(e, secrets, "Network error"),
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
    responseJsonSchema: JSONObject?,
    options: AiGenerationOptions,
  ): Result<AiGenerationResponse> =
    withContext(Dispatchers.IO) {
      val startedAt = System.currentTimeMillis()
      val secrets = listOf(apiKey)
      var lastError: Throwable? = null
      val timeoutLimitMs = options.timeoutMs?.toLong()?.coerceIn(1_000L, 180_000L) ?: 65_000L
      try {
        withTimeout(timeoutLimitMs) {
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
                options = options,
              )
            if (res.isSuccess) {
              val completion = res.getOrThrow()
              val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
              return@withTimeout Result.success(
                AiGenerationResponse(
                  text = completion.text,
                  modelUsed = config.modelName.trim(),
                  latencyMs = elapsed,
                  finishReason = completion.finishReason,
                  isTruncated = completion.isTruncated,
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
      } catch (e: TimeoutCancellationException) {
        Result.failure(IllegalStateException("Anthropic request timed out after ${timeoutLimitMs}ms."))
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

  private suspend fun executeMessagesCall(
    config: AiModelConfig,
    endpointBaseUrl: String,
    modelName: String,
    apiKey: String,
    systemPrompt: String,
    messages: List<AiChatTurn>,
    temperature: Float,
    maxTokens: Int,
    options: AiGenerationOptions = AiGenerationOptions(),
    timeoutMs: Long? = null,
  ): Result<RawTextCompletion> {
    val secrets = listOf(apiKey)
    val msgArr = JSONArray()
    messages.forEach { turn ->
      val role = if (turn.isUser) "user" else "assistant"
      if (turn.attachments.isEmpty()) {
        msgArr.put(
          JSONObject()
            .put("role", role)
            .put("content", turn.text)
        )
      } else {
        val blocks = JSONArray()
        turn.attachments.forEach { att ->
          when {
            att.mimeType.startsWith("image/", ignoreCase = true) && att.dataBase64.isNotBlank() ->
              blocks.put(
                JSONObject()
                  .put("type", "image")
                  .put(
                    "source",
                    JSONObject()
                      .put("type", "base64")
                      .put("media_type", att.mimeType)
                      .put("data", att.dataBase64),
                  )
              )
            att.mimeType.equals("application/pdf", ignoreCase = true) && att.dataBase64.isNotBlank() ->
              blocks.put(
                JSONObject()
                  .put("type", "document")
                  .put(
                    "source",
                    JSONObject()
                      .put("type", "base64")
                      .put("media_type", "application/pdf")
                      .put("data", att.dataBase64),
                  )
              )
            att.textContent.isNotBlank() ->
              blocks.put(
                JSONObject()
                  .put("type", "text")
                  .put("text", "[Attached file: ${att.filename}]\n${att.textContent}")
              )
            else ->
              blocks.put(
                JSONObject()
                  .put("type", "text")
                  .put("text", "[Attached media: ${att.filename} (${att.mimeType})]")
              )
          }
        }
        blocks.put(
          JSONObject()
            .put("type", "text")
            .put("text", turn.text.ifBlank { "Analyze the attached document or image." })
        )
        msgArr.put(JSONObject().put("role", role).put("content", blocks))
      }
    }
    val payload =
      JSONObject()
        .put("model", modelName)
        .put("max_tokens", maxTokens.coerceAtLeast(1))
        .put("temperature", temperature.coerceIn(0f, 1f).toDouble())
        .put("messages", msgArr)
    options.topP?.let { payload.put("top_p", it.coerceIn(0f, 1f).toDouble()) }
    options.topK?.let { if (it > 0) payload.put("top_k", it) }
    if (options.stopSequences.isNotEmpty()) {
      payload.put("stop_sequences", JSONArray(options.stopSequences.take(4)))
    }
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
      val resp = httpClient.executeCancellable(req, timeoutMs = timeoutMs)
      val rawBody = resp.body
      if (!resp.isSuccessful) {
        return Result.failure(
          HttpStatusException(resp.code, extractHttpErrorMessage(resp.code, rawBody, secrets))
        )
      }
      extractEmbeddedJsonError(rawBody, secrets)?.let { embeddedErr ->
        return Result.failure(HttpStatusException(resp.code, embeddedErr))
      }
      val completion = parseAnthropicCompletion(rawBody)
      if (completion.text.isEmpty()) {
        Result.failure(IllegalStateException("Anthropic returned HTTP ${resp.code} without a valid model response."))
      } else {
        Result.success(completion)
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: IOException) {
      Result.failure(e)
    } catch (e: Exception) {
      Result.failure(
        IllegalStateException(formatAdapterErrorForUi(e, secrets, "Invalid Anthropic response"))
      )
    }
  }

  private fun parseAnthropicCompletion(rawBody: String): RawTextCompletion =
    runCatching {
      val root = JSONObject(rawBody)
      val stopReason = root.optString("stop_reason").trim()
      val contentArr = root.optJSONArray("content") ?: return RawTextCompletion("", stopReason, stopReason.equals("max_tokens", ignoreCase = true))
      val text =
        buildString {
          for (i in 0 until contentArr.length()) {
            val block = contentArr.optJSONObject(i) ?: continue
            if (block.optString("type") == "text") {
              append(block.optString("text"))
            }
          }
        }.trim()
      RawTextCompletion(
        text = text,
        finishReason = stopReason,
        isTruncated = stopReason.equals("max_tokens", ignoreCase = true),
      )
    }.getOrDefault(RawTextCompletion(""))

  companion object {
    private const val ANTHROPIC_VERSION = "2023-06-01"
  }
}

internal class GoogleGeminiRestAdapter(
  private val httpClient: OkHttpClient,
) : AiProviderAdapter {
  private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

  /**
   * Validates using an API method supported by the model's metadata and official Gemini docs.
   * Never marks Connected solely from /models discovery and never assumes every model supports generateContent.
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
        withTimeout(TEST_CONNECTION_TIMEOUT_MS) {
          val cleanModelId = normalizeGoogleModelId(config.modelName)
          val methodsLower = config.supportedMethods.map { it.lowercase() }.toSet()

          if (AiModelDiscoveryClient.GOOGLE_NONE_SUPPORTED_MARKER.lowercase() in methodsLower) {
            val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
            return@withTimeout AiConnectionTestResult(
              ok = false,
              httpStatusCode = 0,
              responseTimeMs = elapsed,
              testedAtEpochMs = System.currentTimeMillis(),
              errorMessage = "Model '$cleanModelId' reports no supported generation methods and may be deprecated or unavailable.",
            )
          }

          val ping: Result<*> =
            if (methodsLower.isNotEmpty()) {
              when {
                "generatecontent" in methodsLower || "streamgeneratecontent" in methodsLower ->
                  testGenerateContentHealth(config, endpointBaseUrl, cleanModelId, apiKey)
                "embedcontent" in methodsLower || "batchembedcontents" in methodsLower ->
                  executeEmbedContentPing(config, endpointBaseUrl, cleanModelId, apiKey, TEST_CONNECTION_TIMEOUT_MS)
                "predict" in methodsLower ||
                  "predictlongrunning" in methodsLower ||
                  "bidigeneratecontent" in methodsLower ||
                  "generateanswer" in methodsLower ->
                  executeGoogleModelMetadataVerification(config, endpointBaseUrl, cleanModelId, apiKey, TEST_CONNECTION_TIMEOUT_MS)
                else ->
                  Result.failure(
                    IllegalStateException(
                      "Model '$cleanModelId' does not support generateContent or compatible Gemini inference methods (supported: ${config.supportedMethods.joinToString()})."
                    )
                  )
              }
            } else {
              when {
                config.capabilities == setOf(AiCapability.EMBEDDING) ||
                  (!config.isChatCapable && config.supports(AiCapability.EMBEDDING)) ->
                  executeEmbedContentPing(config, endpointBaseUrl, cleanModelId, apiKey, TEST_CONNECTION_TIMEOUT_MS)
                !config.isChatCapable &&
                  (config.supports(AiCapability.VIDEO) || config.supports(AiCapability.IMAGE) || config.supports(AiCapability.AUDIO)) ->
                  executeGoogleModelMetadataVerification(config, endpointBaseUrl, cleanModelId, apiKey, TEST_CONNECTION_TIMEOUT_MS)
                else ->
                  testGenerateContentHealth(config, endpointBaseUrl, cleanModelId, apiKey)
              }
            }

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
              errorMessage = formatAdapterErrorForUi(err, secrets, "Gemini connection failed"),
            )
          }
        }
      } catch (e: TimeoutCancellationException) {
        val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
        AiConnectionTestResult(
          ok = false,
          httpStatusCode = 0,
          responseTimeMs = elapsed,
          testedAtEpochMs = System.currentTimeMillis(),
          errorMessage = formatAdapterErrorForUi(e, secrets, "Connection test timed out waiting for Gemini API response."),
        )
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
        AiConnectionTestResult(
          ok = false,
          httpStatusCode = 0,
          responseTimeMs = elapsed,
          testedAtEpochMs = System.currentTimeMillis(),
          errorMessage = formatAdapterErrorForUi(e, secrets, "Network error"),
        )
      }
    }

  /**
   * Probes `generateContent` safely across standard and thinking/reasoning Gemini models.
   * First attempts a fast low-thinking probe (`thinkingBudget = 0`, 256 tokens).
   * If a model rejects `thinkingConfig` (HTTP 400) or exhausts tokens reasoning (empty text on MAX_TOKENS),
   * falls back automatically without `thinkingConfig` and a larger token budget (1024 tokens).
   */
  private suspend fun testGenerateContentHealth(
    config: AiModelConfig,
    endpointBaseUrl: String,
    modelName: String,
    apiKey: String,
  ): Result<RawTextCompletion> {
    val probeMessages = listOf(AiChatTurn(isUser = true, text = "Reply with OK."))
    val firstAttempt =
      executeGenerateContent(
        config = config,
        endpointBaseUrl = endpointBaseUrl,
        modelName = modelName,
        apiKey = apiKey,
        systemPrompt = "",
        messages = probeMessages,
        temperature = 0f,
        maxTokens = 256,
        expectJson = false,
        disableThinking = true,
        timeoutMs = TEST_CONNECTION_TIMEOUT_MS,
      )
    if (firstAttempt.isSuccess) return firstAttempt

    val firstErr = firstAttempt.exceptionOrNull()
    val msgLower = firstErr?.message.orEmpty().lowercase()
    val shouldFallbackWithoutThinkingConfig =
      (firstErr is HttpStatusException && firstErr.statusCode == 400 &&
        (msgLower.contains("thinking") || msgLower.contains("budget") || msgLower.contains("unknown name"))) ||
        firstErr is GeminiEmptyOutputException

    if (!shouldFallbackWithoutThinkingConfig) return firstAttempt

    return executeGenerateContent(
      config = config,
      endpointBaseUrl = endpointBaseUrl,
      modelName = modelName,
      apiKey = apiKey,
      systemPrompt = "",
      messages = probeMessages,
      temperature = 1f,
      maxTokens = 1024,
      expectJson = false,
      disableThinking = false,
      timeoutMs = TEST_CONNECTION_TIMEOUT_MS,
    )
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
    responseJsonSchema: JSONObject?,
    options: AiGenerationOptions,
  ): Result<AiGenerationResponse> =
    withContext(Dispatchers.IO) {
      val startedAt = System.currentTimeMillis()
      val secrets = listOf(apiKey)
      val cleanModelId = normalizeGoogleModelId(config.modelName)
      val methodsLower = config.supportedMethods.map { it.lowercase() }.toSet()
      if (methodsLower.isNotEmpty() &&
        "generatecontent" !in methodsLower &&
        "streamgeneratecontent" !in methodsLower
      ) {
        return@withContext Result.failure(
          IllegalStateException(
            "Model '$cleanModelId' does not support generateContent (supported: ${config.supportedMethods.joinToString()})."
          )
        )
      }
      var useJsonMime = expectJson
      var useSchema = expectJson && responseJsonSchema != null
      var effectiveMaxTokens = maxTokens.coerceAtLeast(1)
      var lastError: Throwable? = null
      val timeoutLimitMs = options.timeoutMs?.toLong()?.coerceIn(1_000L, 180_000L) ?: 65_000L
      try {
        withTimeout(timeoutLimitMs) {
          for (attempt in 1..3) {
            val res =
              executeGenerateContent(
                config = config,
                endpointBaseUrl = endpointBaseUrl,
                modelName = cleanModelId,
                apiKey = apiKey,
                systemPrompt = systemPrompt,
                messages = messages,
                temperature = temperature,
                maxTokens = effectiveMaxTokens,
                expectJson = useJsonMime,
                responseJsonSchema = if (useSchema) responseJsonSchema else null,
                options = options,
                disableThinking = false,
                timeoutMs = timeoutLimitMs,
              )
            if (res.isSuccess) {
              val completion = res.getOrThrow()
              val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
              return@withTimeout Result.success(
                AiGenerationResponse(
                  text = completion.text,
                  modelUsed = cleanModelId,
                  latencyMs = elapsed,
                  finishReason = completion.finishReason,
                  isTruncated = completion.isTruncated,
                )
              )
            }
            val err = res.exceptionOrNull()
            lastError = err
            if (err is HttpStatusException && err.statusCode == 400) {
              val msgLower = err.message.orEmpty().lowercase()
              if (useSchema && (msgLower.contains("responseschema") || msgLower.contains("response_schema") || msgLower.contains("schema"))) {
                useSchema = false
                continue
              }
              if (useJsonMime && (msgLower.contains("responsemimetype") || msgLower.contains("response_mime_type"))) {
                useJsonMime = false
                useSchema = false
                continue
              }
            }
            if (err is GeminiEmptyOutputException && err.finishReason.equals("MAX_TOKENS", ignoreCase = true) && attempt < 3) {
              effectiveMaxTokens = (effectiveMaxTokens * 2).coerceAtLeast(2048).coerceAtMost(16_384)
              continue
            }
            val retryable =
              (err is HttpStatusException && err.statusCode in setOf(429, 502, 503, 504)) ||
                err is IOException
            if (!retryable || attempt == 3) {
              return@withTimeout Result.failure(
                IllegalStateException(
                  formatAdapterErrorForUi(err, secrets, "Gemini request failed")
                )
              )
            }
            delay(500L * attempt)
          }
          Result.failure(
            IllegalStateException(
              formatAdapterErrorForUi(lastError, secrets, "Gemini request failed")
            )
          )
        }
      } catch (e: TimeoutCancellationException) {
        Result.failure(IllegalStateException(formatAdapterErrorForUi(e, secrets, "Gemini request timed out")))
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Result.failure(
          IllegalStateException(formatAdapterErrorForUi(e, secrets, "Gemini request failed"))
        )
      }
    }

  private fun normalizeGoogleModelId(raw: String): String {
    val trimmed = raw.trim()
    return if (trimmed.startsWith("models/", ignoreCase = true) || trimmed.contains("/models/", ignoreCase = true)) {
      trimmed.substringAfterLast('/').trim()
    } else {
      trimmed
    }
  }

  private suspend fun executeGenerateContent(
    config: AiModelConfig,
    endpointBaseUrl: String,
    modelName: String,
    apiKey: String,
    systemPrompt: String,
    messages: List<AiChatTurn>,
    temperature: Float,
    maxTokens: Int,
    expectJson: Boolean,
    responseJsonSchema: JSONObject? = null,
    options: AiGenerationOptions = AiGenerationOptions(),
    disableThinking: Boolean = false,
    timeoutMs: Long? = null,
  ): Result<RawTextCompletion> {
    val secrets = listOf(apiKey)
    val contents = JSONArray()
    messages.forEach { turn ->
      val parts = JSONArray()
      if (turn.text.isNotBlank()) {
        parts.put(JSONObject().put("text", turn.text))
      }
      turn.attachments.forEach { att ->
        if (att.textContent.isNotBlank()) {
          parts.put(JSONObject().put("text", "[Attached file: ${att.filename} (${att.mimeType})]\n${att.textContent}"))
        } else if (att.dataBase64.isNotBlank()) {
          parts.put(
            JSONObject().put(
              "inlineData",
              JSONObject()
                .put("mimeType", att.mimeType)
                .put("data", att.dataBase64),
            )
          )
        }
      }
      if (parts.length() == 0) {
        parts.put(JSONObject().put("text", ""))
      }
      contents.put(
        JSONObject()
          .put("role", if (turn.isUser) "user" else "model")
          .put("parts", parts)
      )
    }
    val genConfig =
      JSONObject()
        .put("temperature", temperature.coerceIn(0f, 2f).toDouble())
        .put("maxOutputTokens", maxTokens.coerceAtLeast(1))
    if (disableThinking) {
      genConfig.put("thinkingConfig", JSONObject().put("thinkingBudget", 0))
    }
    options.topP?.let { genConfig.put("topP", it.coerceIn(0f, 1f).toDouble()) }
    options.topK?.let { if (it > 0) genConfig.put("topK", it) }
    if (options.stopSequences.isNotEmpty()) {
      genConfig.put("stopSequences", JSONArray(options.stopSequences.take(5)))
    }
    options.seed?.let { genConfig.put("seed", it) }
    if (expectJson) {
      genConfig.put("responseMimeType", "application/json")
      if (responseJsonSchema != null) {
        genConfig.put("responseSchema", responseJsonSchema)
      }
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
      val resp = httpClient.executeCancellable(req, timeoutMs = timeoutMs)
      val rawBody = resp.body
      if (!resp.isSuccessful) {
        return Result.failure(
          HttpStatusException(resp.code, extractHttpErrorMessage(resp.code, rawBody, secrets))
        )
      }
      extractEmbeddedJsonError(rawBody, secrets)?.let { embeddedErr ->
        return Result.failure(HttpStatusException(resp.code, embeddedErr))
      }
      val completion = parseGeminiCompletion(rawBody)
      if (completion.text.isEmpty()) {
        Result.failure(buildEmptyGeminiError(completion))
      } else {
        Result.success(completion)
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: IOException) {
      Result.failure(e)
    } catch (e: Exception) {
      Result.failure(
        IllegalStateException(formatAdapterErrorForUi(e, secrets, "Invalid Gemini response"))
      )
    }
  }

  private fun buildEmptyGeminiError(completion: RawTextCompletion): GeminiEmptyOutputException {
    val reason = completion.finishReason.trim()
    val block = completion.blockReason.trim()
    val message =
      when {
        block.isNotEmpty() ->
          "Gemini blocked this request (safety reason: $block)."
        reason.equals("SAFETY", ignoreCase = true) ||
          reason.equals("PROHIBITED_CONTENT", ignoreCase = true) ||
          reason.equals("BLOCKLIST", ignoreCase = true) ->
          "Gemini safety filters blocked the model output ($reason)."
        reason.equals("MAX_TOKENS", ignoreCase = true) && (completion.hasThoughtParts || completion.thoughtsTokenCount > 0) ->
          "Model used all output tokens on internal thinking without producing a final reply."
        reason.equals("MAX_TOKENS", ignoreCase = true) ->
          "Model hit the token limit before producing a reply."
        reason.isNotEmpty() ->
          "Model returned no text response (status: $reason)."
        else ->
          "Model returned an empty response with no text candidates."
      }
    return GeminiEmptyOutputException(finishReason = reason, message = message)
  }

  private fun parseGeminiCompletion(rawBody: String): RawTextCompletion =
    runCatching {
      val root = JSONObject(rawBody)
      val blockReason = root.optJSONObject("promptFeedback")?.optString("blockReason")?.trim().orEmpty()
      val thoughtsTokens = root.optJSONObject("usageMetadata")?.optInt("thoughtsTokenCount", 0) ?: 0
      val candidates = root.optJSONArray("candidates")
        ?: return RawTextCompletion("", blockReason = blockReason, thoughtsTokenCount = thoughtsTokens)
      if (candidates.length() == 0) {
        return RawTextCompletion("", blockReason = blockReason, thoughtsTokenCount = thoughtsTokens)
      }
      val firstCandidate = candidates.optJSONObject(0)
        ?: return RawTextCompletion("", blockReason = blockReason, thoughtsTokenCount = thoughtsTokens)
      val finishReason = firstCandidate.optString("finishReason").trim()
      val truncated = finishReason.equals("MAX_TOKENS", ignoreCase = true)
      val parts = firstCandidate.optJSONObject("content")?.optJSONArray("parts")
        ?: return RawTextCompletion(
          text = "",
          finishReason = finishReason,
          isTruncated = truncated,
          blockReason = blockReason,
          thoughtsTokenCount = thoughtsTokens,
        )
      var sawThoughtPart = false
      val visibleBuilder = StringBuilder()
      for (i in 0 until parts.length()) {
        val part = parts.optJSONObject(i) ?: continue
        val partText = part.optString("text")
        if (part.optBoolean("thought", false)) {
          sawThoughtPart = true
        } else if (partText.isNotEmpty()) {
          visibleBuilder.append(partText)
        }
      }
      RawTextCompletion(
        text = visibleBuilder.toString().trim(),
        finishReason = finishReason,
        isTruncated = truncated,
        blockReason = blockReason,
        thoughtsTokenCount = thoughtsTokens,
        hasThoughtParts = sawThoughtPart,
      )
    }.getOrDefault(RawTextCompletion(""))

  private suspend fun executeEmbedContentPing(
    config: AiModelConfig,
    endpointBaseUrl: String,
    modelName: String,
    apiKey: String,
    timeoutMs: Long? = null,
  ): Result<String> {
    val secrets = listOf(apiKey)
    val encodedModel = URLEncoder.encode(modelName, Charsets.UTF_8.name())
    val payload =
      JSONObject()
        .put("content", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", "LWflow test"))))
    val req =
      Request.Builder()
        .url("$endpointBaseUrl/models/$encodedModel:embedContent")
        .post(payload.toString().toRequestBody(jsonMediaType))
        .header("Accept", "application/json")
        .header("Content-Type", "application/json")
        .header("x-goog-api-key", apiKey)
        .applyExtraHeaders(effectiveHeadersFor(config))
        .build()
    return try {
      val resp = httpClient.executeCancellable(req, timeoutMs = timeoutMs)
      val raw = resp.body
      if (!resp.isSuccessful) {
        Result.failure(HttpStatusException(resp.code, extractHttpErrorMessage(resp.code, raw, secrets)))
      } else {
        extractEmbeddedJsonError(raw, secrets)?.let { embeddedErr ->
          return Result.failure(HttpStatusException(resp.code, embeddedErr))
        }
        val values = JSONObject(raw).optJSONObject("embedding")?.optJSONArray("values")
        if (values == null || values.length() == 0) {
          Result.failure(IllegalStateException("Gemini embedding returned empty vector."))
        } else {
          Result.success("embed_ok:${values.length()}")
        }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: IOException) {
      Result.failure(e)
    } catch (e: Exception) {
      Result.failure(
        IllegalStateException(formatAdapterErrorForUi(e, secrets, "Invalid Gemini embedding response"))
      )
    }
  }

  private suspend fun executeGoogleModelMetadataVerification(
    config: AiModelConfig,
    endpointBaseUrl: String,
    modelName: String,
    apiKey: String,
    timeoutMs: Long? = null,
  ): Result<String> {
    val secrets = listOf(apiKey)
    val encodedModel = URLEncoder.encode(modelName, Charsets.UTF_8.name())
    val req =
      Request.Builder()
        .url("$endpointBaseUrl/models/$encodedModel")
        .get()
        .header("Accept", "application/json")
        .header("x-goog-api-key", apiKey)
        .applyExtraHeaders(effectiveHeadersFor(config))
        .build()
    return try {
      val resp = httpClient.executeCancellable(req, timeoutMs = timeoutMs)
      val raw = resp.body
      if (!resp.isSuccessful) {
        Result.failure(HttpStatusException(resp.code, extractHttpErrorMessage(resp.code, raw, secrets)))
      } else {
        extractEmbeddedJsonError(raw, secrets)?.let { embeddedErr ->
          return Result.failure(HttpStatusException(resp.code, embeddedErr))
        }
        val obj = runCatching { JSONObject(raw) }.getOrNull()
        val methods =
          obj?.optJSONArray("supportedGenerationMethods")
            ?: obj?.optJSONArray("supportedActions")
        if (obj != null && obj.optString("name").isNotBlank() && methods != null && methods.length() > 0) {
          Result.success("google_model_verified")
        } else {
          Result.failure(
            IllegalStateException(
              "Model '$modelName' returned HTTP ${resp.code} without active supported generation methods and may be deprecated or unavailable."
            )
          )
        }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: IOException) {
      Result.failure(e)
    } catch (e: Exception) {
      Result.failure(
        IllegalStateException(formatAdapterErrorForUi(e, secrets, "Failed verifying Gemini model metadata"))
      )
    }
  }

  suspend fun generateImage(
    config: AiModelConfig,
    endpointBaseUrl: String,
    apiKey: String,
    modelName: String,
    prompt: String,
    aspectRatio: String,
  ): Result<AiGeneratedImageResult> =
    withContext(Dispatchers.IO) {
      val startedAt = System.currentTimeMillis()
      val secrets = listOf(apiKey)
      try {
        withTimeout(90_000L) {
          val cleanCandidate = normalizeGoogleModelId(modelName)
          val resolvedModel =
            if (cleanCandidate.isNotBlank() &&
              (config.supports(AiCapability.IMAGE) ||
                cleanCandidate.contains("image", ignoreCase = true) ||
                cleanCandidate.contains("imagen", ignoreCase = true))
            ) {
              cleanCandidate
            } else {
              return@withTimeout Result.failure(
                IllegalStateException(
                  "Selected model '${config.effectiveDisplayName}' does not advertise image generation. Connect and select an image-capable model from the live model list."
                )
              )
            }
          val encodedModel = URLEncoder.encode(resolvedModel, Charsets.UTF_8.name())
          val isImagen = resolvedModel.contains("imagen", ignoreCase = true)
          val url =
            if (isImagen) "$endpointBaseUrl/models/$encodedModel:predict"
            else "$endpointBaseUrl/models/$encodedModel:generateContent"
          val payload =
            if (isImagen) {
              JSONObject()
                .put("instances", JSONArray().put(JSONObject().put("prompt", prompt)))
                .put(
                  "parameters",
                  JSONObject()
                    .put("sampleCount", 1)
                    .put("aspectRatio", aspectRatio.ifBlank { "1:1" }),
                )
            } else {
              JSONObject()
                .put(
                  "contents",
                  JSONArray().put(
                    JSONObject()
                      .put("role", "user")
                      .put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                  ),
                )
                .put(
                  "generationConfig",
                  JSONObject().put("responseModalities", JSONArray().put("TEXT").put("IMAGE")),
                )
            }

          val req =
            Request.Builder()
              .url(url)
              .post(payload.toString().toRequestBody(jsonMediaType))
              .header("Accept", "application/json")
              .header("Content-Type", "application/json")
              .header("x-goog-api-key", apiKey)
              .applyExtraHeaders(effectiveHeadersFor(config))
              .build()

          httpClient.newCall(req).execute().use { resp ->
            val rawBody = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
              return@withTimeout Result.failure(
                IllegalStateException(extractHttpErrorMessage(resp.code, rawBody, secrets))
              )
            }
            extractEmbeddedJsonError(rawBody, secrets)?.let { err ->
              return@withTimeout Result.failure(IllegalStateException(err))
            }
            val root = JSONObject(rawBody)
            var foundMime = "image/png"
            var foundB64 = ""
            if (isImagen) {
              val pred = root.optJSONArray("predictions")?.optJSONObject(0)
              foundB64 = pred?.optString("bytesBase64Encoded").orEmpty()
              foundMime = pred?.optString("mimeType").orEmpty().ifBlank { "image/png" }
            } else {
              val parts =
                root.optJSONArray("candidates")
                  ?.optJSONObject(0)
                  ?.optJSONObject("content")
                  ?.optJSONArray("parts")
              if (parts != null) {
                for (i in 0 until parts.length()) {
                  val inline = parts.optJSONObject(i)?.optJSONObject("inlineData") ?: continue
                  val data = inline.optString("data").trim()
                  if (data.isNotEmpty()) {
                    foundB64 = data
                    foundMime = inline.optString("mimeType").ifBlank { "image/png" }
                    break
                  }
                }
              }
            }
            if (foundB64.isEmpty()) {
              Result.failure(IllegalStateException("Gemini returned HTTP ${resp.code} without image bytes."))
            } else {
              val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
              Result.success(
                AiGeneratedImageResult(
                  modelUsed = resolvedModel,
                  mimeType = foundMime,
                  dataBase64 = foundB64,
                  latencyMs = elapsed,
                )
              )
            }
          }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Result.failure(
          IllegalStateException(AiProviderRegistry.sanitizeErrorForUi(e.localizedMessage ?: "Gemini image generation failed", secrets))
        )
      }
    }

  suspend fun startVideoGeneration(
    config: AiModelConfig,
    endpointBaseUrl: String,
    apiKey: String,
    modelName: String,
    prompt: String,
    aspectRatio: String,
    durationSeconds: Int,
  ): Result<AiVideoJobResult> =
    withContext(Dispatchers.IO) {
      val secrets = listOf(apiKey)
      try {
        withTimeout(60_000L) {
          val resolvedModel = normalizeGoogleModelId(modelName)
          if (resolvedModel.isBlank()) {
            return@withTimeout Result.failure(
              IllegalStateException("Select a video-capable model from the live model catalog before starting video generation.")
            )
          }
          val encodedModel = URLEncoder.encode(resolvedModel, Charsets.UTF_8.name())
          val payload =
            JSONObject()
              .put("instances", JSONArray().put(JSONObject().put("prompt", prompt)))
              .put(
                "parameters",
                JSONObject()
                  .put("aspectRatio", aspectRatio.ifBlank { "16:9" })
                  .put("durationSeconds", durationSeconds.coerceIn(4, 8)),
              )
          val req =
            Request.Builder()
              .url("$endpointBaseUrl/models/$encodedModel:predictLongRunning")
              .post(payload.toString().toRequestBody(jsonMediaType))
              .header("Accept", "application/json")
              .header("Content-Type", "application/json")
              .header("x-goog-api-key", apiKey)
              .applyExtraHeaders(effectiveHeadersFor(config))
              .build()
          httpClient.newCall(req).execute().use { resp ->
            val rawBody = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
              return@withTimeout Result.failure(
                IllegalStateException(extractHttpErrorMessage(resp.code, rawBody, secrets))
              )
            }
            val root = JSONObject(rawBody)
            val opName = root.optString("name").trim()
            if (opName.isEmpty()) {
              Result.failure(IllegalStateException("Veo endpoint did not return an operation name."))
            } else {
              Result.success(
                AiVideoJobResult(
                  operationName = opName,
                  status = if (root.optBoolean("done", false)) "DONE" else "PROCESSING",
                  modelUsed = resolvedModel,
                )
              )
            }
          }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Result.failure(
          IllegalStateException(AiProviderRegistry.sanitizeErrorForUi(e.localizedMessage ?: "Video generation failed", secrets))
        )
      }
    }

  suspend fun pollVideoOperation(
    config: AiModelConfig,
    endpointBaseUrl: String,
    apiKey: String,
    operationName: String,
  ): Result<AiVideoJobResult> =
    withContext(Dispatchers.IO) {
      val secrets = listOf(apiKey)
      try {
        withTimeout(30_000L) {
          val normalizedOp = operationName.trim().trimStart('/')
          val req =
            Request.Builder()
              .url("$endpointBaseUrl/$normalizedOp")
              .get()
              .header("Accept", "application/json")
              .header("x-goog-api-key", apiKey)
              .applyExtraHeaders(effectiveHeadersFor(config))
              .build()
          httpClient.newCall(req).execute().use { resp ->
            val rawBody = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
              return@withTimeout Result.failure(
                IllegalStateException(extractHttpErrorMessage(resp.code, rawBody, secrets))
              )
            }
            val root = JSONObject(rawBody)
            val done = root.optBoolean("done", false)
            val opErr = root.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
            if (opErr != null) {
              return@withTimeout Result.success(
                AiVideoJobResult(
                  operationName = normalizedOp,
                  status = "FAILED",
                  errorMessage = AiProviderRegistry.sanitizeErrorForUi(opErr, secrets),
                )
              )
            }
            val videoUri =
              root.optJSONObject("response")
                ?.optJSONObject("generateVideoResponse")
                ?.optJSONArray("generatedSamples")
                ?.optJSONObject(0)
                ?.optJSONObject("video")
                ?.optString("uri")
                ?.takeIf { it.isNotBlank() }
            Result.success(
              AiVideoJobResult(
                operationName = normalizedOp,
                status = if (done) "DONE" else "PROCESSING",
                videoUri = videoUri,
              )
            )
          }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Result.failure(
          IllegalStateException(AiProviderRegistry.sanitizeErrorForUi(e.localizedMessage ?: "Failed polling video operation", secrets))
        )
      }
    }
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
          val ping: Result<*> =
            when {
              !config.isChatCapable && config.supports(AiCapability.EMBEDDING) ->
                executeCohereEmbedPing(config, endpointBaseUrl, config.modelName.trim(), apiKey)
              !config.isChatCapable && config.supports(AiCapability.RERANK) ->
                executeCohereRerankPing(config, endpointBaseUrl, config.modelName.trim(), apiKey)
              else ->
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
            }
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
    responseJsonSchema: JSONObject?,
    options: AiGenerationOptions,
  ): Result<AiGenerationResponse> =
    withContext(Dispatchers.IO) {
      val startedAt = System.currentTimeMillis()
      val secrets = listOf(apiKey)
      var lastError: Throwable? = null
      val timeoutLimitMs = options.timeoutMs?.toLong()?.coerceIn(1_000L, 180_000L) ?: 65_000L
      try {
        withTimeout(timeoutLimitMs) {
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
                options = options,
              )
            if (res.isSuccess) {
              val completion = res.getOrThrow()
              val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
              return@withTimeout Result.success(
                AiGenerationResponse(
                  text = completion.text,
                  modelUsed = config.modelName.trim(),
                  latencyMs = elapsed,
                  finishReason = completion.finishReason,
                  isTruncated = completion.isTruncated,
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
      } catch (e: TimeoutCancellationException) {
        Result.failure(IllegalStateException("Cohere request timed out after ${timeoutLimitMs}ms."))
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
    options: AiGenerationOptions = AiGenerationOptions(),
  ): Result<RawTextCompletion> {
    val secrets = listOf(apiKey)
    val msgArr = JSONArray()
    if (systemPrompt.isNotBlank()) {
      msgArr.put(JSONObject().put("role", "system").put("content", systemPrompt))
    }
    messages.forEach { turn ->
      val combinedText =
        buildString {
          append(turn.text)
          turn.attachments.forEach { att ->
            if (isNotEmpty()) append("\n\n")
            if (att.textContent.isNotBlank()) {
              append("[Attached file: ").append(att.filename).append("]\n").append(att.textContent)
            } else {
              append("[Attached media: ").append(att.filename).append(" (").append(att.mimeType).append(")]")
            }
          }
        }
      msgArr.put(
        JSONObject()
          .put("role", if (turn.isUser) "user" else "assistant")
          .put("content", combinedText)
      )
    }
    val payload =
      JSONObject()
        .put("model", modelName)
        .put("messages", msgArr)
        .put("temperature", temperature.coerceIn(0f, 1f).toDouble())
        .put("max_tokens", maxTokens.coerceAtLeast(1))
    options.topP?.let { payload.put("p", it.coerceIn(0f, 1f).toDouble()) }
    options.topK?.let { if (it > 0) payload.put("k", it) }
    options.frequencyPenalty?.let { payload.put("frequency_penalty", it.coerceIn(0f, 1f).toDouble()) }
    options.presencePenalty?.let { payload.put("presence_penalty", it.coerceIn(0f, 1f).toDouble()) }
    if (options.stopSequences.isNotEmpty()) {
      payload.put("stop_sequences", JSONArray(options.stopSequences.take(5)))
    }
    options.seed?.let { payload.put("seed", it) }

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
        val completion = parseCohereCompletion(rawBody)
        if (completion.text.isEmpty()) {
          Result.failure(IllegalStateException("Cohere returned HTTP ${resp.code} without a valid model response."))
        } else {
          Result.success(completion)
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

  private fun parseCohereCompletion(rawBody: String): RawTextCompletion =
    runCatching {
      val root = JSONObject(rawBody)
      val finishReason = root.optString("finish_reason").trim()
      val truncated =
        finishReason.equals("MAX_TOKENS", ignoreCase = true) ||
          finishReason.equals("length", ignoreCase = true)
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
          if (joined.isNotEmpty()) {
            return RawTextCompletion(joined, finishReason, truncated)
          }
        }
        val directStr = message.optString("text").trim()
        if (directStr.isNotEmpty()) {
          return RawTextCompletion(directStr, finishReason, truncated)
        }
      }
      RawTextCompletion(root.optString("text").trim(), finishReason, truncated)
    }.getOrDefault(RawTextCompletion(""))

  private fun executeCohereEmbedPing(
    config: AiModelConfig,
    endpointBaseUrl: String,
    modelName: String,
    apiKey: String,
  ): Result<String> {
    val secrets = listOf(apiKey)
    val payload =
      JSONObject()
        .put("model", modelName)
        .put("texts", JSONArray().put("LWflow verification"))
        .put("input_type", "search_document")
    val req =
      Request.Builder()
        .url("$endpointBaseUrl/embed")
        .post(payload.toString().toRequestBody(jsonMediaType))
        .header("Accept", "application/json")
        .header("Content-Type", "application/json")
        .header("Authorization", "Bearer $apiKey")
        .applyExtraHeaders(effectiveHeadersFor(config))
        .build()
    return httpClient.newCall(req).execute().use { resp ->
      val raw = resp.body?.string().orEmpty()
      if (!resp.isSuccessful) {
        Result.failure(HttpStatusException(resp.code, extractHttpErrorMessage(resp.code, raw, secrets)))
      } else {
        val root = JSONObject(raw)
        val hasEmb = root.has("embeddings") && (root.optJSONArray("embeddings")?.length() ?: 0 > 0 || root.optJSONObject("embeddings") != null)
        if (!hasEmb) Result.failure(IllegalStateException("Cohere /embed returned empty embeddings."))
        else Result.success("cohere_embed_ok")
      }
    }
  }

  private fun executeCohereRerankPing(
    config: AiModelConfig,
    endpointBaseUrl: String,
    modelName: String,
    apiKey: String,
  ): Result<String> {
    val secrets = listOf(apiKey)
    val payload =
      JSONObject()
        .put("model", modelName)
        .put("query", "LWflow test")
        .put("documents", JSONArray().put("LWflow verification document"))
    val req =
      Request.Builder()
        .url("$endpointBaseUrl/rerank")
        .post(payload.toString().toRequestBody(jsonMediaType))
        .header("Accept", "application/json")
        .header("Content-Type", "application/json")
        .header("Authorization", "Bearer $apiKey")
        .applyExtraHeaders(effectiveHeadersFor(config))
        .build()
    return httpClient.newCall(req).execute().use { resp ->
      val raw = resp.body?.string().orEmpty()
      if (!resp.isSuccessful) {
        Result.failure(HttpStatusException(resp.code, extractHttpErrorMessage(resp.code, raw, secrets)))
      } else {
        val results = JSONObject(raw).optJSONArray("results")
        if (results == null || results.length() == 0) Result.failure(IllegalStateException("Cohere /rerank returned empty results."))
        else Result.success("cohere_rerank_ok")
      }
    }
  }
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
    responseJsonSchema: JSONObject?,
    options: AiGenerationOptions,
  ): Result<AiGenerationResponse> =
    withContext(Dispatchers.IO) {
      val startedAt = System.currentTimeMillis()
      val secrets = listOfNotNull(apiKey.takeIf { it.isNotBlank() })
      var lastError: Throwable? = null
      val timeoutLimitMs = options.timeoutMs?.toLong()?.coerceIn(1_000L, 180_000L) ?: 65_000L
      try {
        withTimeout(timeoutLimitMs) {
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
                options = options,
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
      } catch (e: TimeoutCancellationException) {
        Result.failure(IllegalStateException("Custom REST request timed out after ${timeoutLimitMs}ms."))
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
    options: AiGenerationOptions = AiGenerationOptions(),
  ): Result<String> {
    val secrets = listOfNotNull(apiKey.takeIf { it.isNotBlank() })
    val msgArr = JSONArray()
    if (systemPrompt.isNotBlank()) {
      msgArr.put(JSONObject().put("role", "system").put("content", systemPrompt))
    }
    messages.forEach { turn ->
      val combinedText =
        buildString {
          append(turn.text)
          turn.attachments.forEach { att ->
            if (isNotEmpty()) append("\n\n")
            if (att.textContent.isNotBlank()) {
              append("[Attached file: ").append(att.filename).append("]\n").append(att.textContent)
            } else {
              append("[Attached media: ").append(att.filename).append(" (").append(att.mimeType).append(")]")
            }
          }
        }
      msgArr.put(
        JSONObject()
          .put("role", if (turn.isUser) "user" else "assistant")
          .put("content", combinedText)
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
    options.topP?.let { payload.put("top_p", it.coerceIn(0f, 1f).toDouble()) }
    if (options.stopSequences.isNotEmpty()) {
      payload.put("stop", JSONArray(options.stopSequences.take(4)))
    }
    options.seed?.let { payload.put("seed", it) }

    val extraHeaders = effectiveHeadersFor(config)
    val builder =
      Request.Builder()
        .url(endpointUrl)
        .post(payload.toString().toRequestBody(jsonMediaType))
        .header("Accept", "application/json")
        .header("Content-Type", "application/json")
        .applyAuthScheme(config.authScheme, apiKey, extraHeaders)
        .applyExtraHeaders(extraHeaders)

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

private class GeminiEmptyOutputException(
  val finishReason: String,
  override val message: String,
) : IllegalStateException(message)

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
        null -> null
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
