package com.example.domain.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class AiConnectionMode(val wireValue: String, val label: String) {
  CUSTOM("custom", "Manual"),
  DIRECT_API("direct_api", "Provider");

  companion object {
    fun fromWire(raw: String?): AiConnectionMode? =
      entries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) }
  }
}

enum class AiModelConnectionStatus(val wireValue: String, val label: String) {
  NOT_TESTED("not_tested", "Not Connected"),
  TESTING("testing", "Testing"),
  CONNECTED("connected", "Connected"),
  FAILED("failed", "Failed"),
  DISCONNECTED("disconnected", "Disconnected");

  companion object {
    fun fromWire(raw: String?): AiModelConnectionStatus =
      entries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) } ?: NOT_TESTED
  }
}

enum class AiProviderCategory(val wireValue: String, val displayLabel: String) {
  GENERAL_CHAT("general_chat", "General AI & Chat"),
  AI_CODING("ai_coding", "AI Coding"),
  IMAGE_GENERATION("image_generation", "Image Generation"),
  VIDEO_GENERATION("video_generation", "Video Generation"),
  AUDIO_VOICE("audio_voice", "Audio & Voice"),
  EMBEDDINGS_RERANK("embeddings_rerank", "Embeddings & Reranking"),
  SPECIALIZED_AI("specialized_ai", "Specialized AI");

  companion object {
    fun fromWire(raw: String?): AiProviderCategory? =
      entries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) }
  }
}

enum class AiCapability(val wireValue: String, val label: String) {
  CHAT("chat", "Chat"),
  CODING("coding", "Coding"),
  VISION("vision", "Vision"),
  IMAGE("image", "Image"),
  VIDEO("video", "Video"),
  AUDIO("audio", "Audio"),
  EMBEDDING("embedding", "Embedding"),
  RERANK("rerank", "Rerank");

  companion object {
    fun fromWire(raw: String?): AiCapability? =
      entries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) }
  }
}

enum class AiAuthScheme(val wireValue: String, val displayLabel: String) {
  BEARER("bearer", "Bearer Token"),
  X_API_KEY("x_api_key", "x-api-key Header"),
  X_GOOG_API_KEY("x_goog_api_key", "x-goog-api-key Header"),
  XI_API_KEY("xi_api_key", "xi-api-key Header"),
  TOKEN("token", "Token Header"),
  RAW_AUTHORIZATION("raw_authorization", "Authorization Raw Key"),
  KEY_PREFIX("key_prefix", "Key Auth Header"),
  X_KEY("x_key", "x-key Header"),
  API_KEY_HEADER("api_key_header", "Api-Key Header"),
  NONE("none", "No Auth (Local)");

  companion object {
    fun fromWire(raw: String?): AiAuthScheme? =
      entries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) }

    fun manualSchemes(): List<AiAuthScheme> =
      listOf(BEARER, X_API_KEY, X_GOOG_API_KEY, API_KEY_HEADER, NONE)
  }
}

enum class AiProtocol(val wireValue: String, val displayLabel: String) {
  OPENAI_COMPATIBLE("openai_compatible", "OpenAI-Compatible API"),
  ANTHROPIC_MESSAGES("anthropic_messages", "Anthropic-Compatible API"),
  GOOGLE_GEMINI("google_gemini", "Google Gemini API"),
  GOOGLE_AI_STUDIO("google_ai_studio", "Google AI Studio API"),
  COHERE_CHAT("cohere_chat", "Cohere v2 API"),
  VOYAGE_AI("voyage_ai", "Voyage Embeddings API"),
  JINA_AI("jina_ai", "Jina AI API"),
  BFL_FLUX("bfl_flux", "Black Forest Labs API"),
  STABILITY_AI("stability_ai", "Stability AI v2beta API"),
  IDEOGRAM("ideogram", "Ideogram Image API"),
  FAL_AI("fal_ai", "fal.ai API"),
  RUNWAY("runway", "Runway Video API"),
  LUMA("luma", "Luma Dream Machine API"),
  KLING("kling", "Kling Video API"),
  REPLICATE("replicate", "Replicate Predictions API"),
  ELEVENLABS("elevenlabs", "ElevenLabs Audio API"),
  DEEPGRAM("deepgram", "Deepgram Speech API"),
  ASSEMBLYAI("assemblyai", "AssemblyAI Audio API"),
  CARTESIA("cartesia", "Cartesia Sonic API"),
  CUSTOM_REST("custom_rest", "Custom REST API");

  companion object {
    fun fromWire(raw: String?): AiProtocol =
      entries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) } ?: OPENAI_COMPATIBLE

    fun manualFormats(): List<AiProtocol> =
      listOf(OPENAI_COMPATIBLE, ANTHROPIC_MESSAGES, CUSTOM_REST)

    fun defaultAuthSchemeFor(protocol: AiProtocol): AiAuthScheme =
      when (protocol) {
        ANTHROPIC_MESSAGES, CARTESIA -> AiAuthScheme.X_API_KEY
        GOOGLE_GEMINI, GOOGLE_AI_STUDIO -> AiAuthScheme.X_GOOG_API_KEY
        ELEVENLABS -> AiAuthScheme.XI_API_KEY
        DEEPGRAM -> AiAuthScheme.TOKEN
        ASSEMBLYAI -> AiAuthScheme.RAW_AUTHORIZATION
        FAL_AI -> AiAuthScheme.KEY_PREFIX
        BFL_FLUX -> AiAuthScheme.X_KEY
        IDEOGRAM -> AiAuthScheme.API_KEY_HEADER
        else -> AiAuthScheme.BEARER
      }
  }
}

data class AiModelConfig(
  val id: String = "aim_${UUID.randomUUID().toString().replace("-", "").take(12)}",
  val mode: AiConnectionMode,
  val providerId: String = "",
  val modelName: String,
  val displayName: String = "",
  val baseUrl: String = "",
  val resolvedProviderName: String = "",
  val resolvedProtocol: AiProtocol = AiProtocol.OPENAI_COMPATIBLE,
  val authScheme: AiAuthScheme = AiProtocol.defaultAuthSchemeFor(resolvedProtocol),
  val capabilities: Set<AiCapability> = setOf(AiCapability.CHAT),
  val supportedMethods: List<String> = emptyList(),
  val customHeaders: Map<String, String> = emptyMap(),
  val maskedKeyHint: String = "",
  val hasKey: Boolean = false,
  val isActive: Boolean = false,
  val isDefault: Boolean = false,
  val status: AiModelConnectionStatus = AiModelConnectionStatus.NOT_TESTED,
  val lastResponseTimeMs: Long? = null,
  val lastTestedEpochMs: Long = 0L,
  val lastErrorMessage: String? = null,
) {
  val requiresApiKey: Boolean
    get() = authScheme != AiAuthScheme.NONE && !providerId.equals("ollama", ignoreCase = true)

  val isVerifiedConnected: Boolean
    get() = status == AiModelConnectionStatus.CONNECTED && (hasKey || !requiresApiKey)

  val isUsableForInference: Boolean
    get() = isVerifiedConnected && isActive

  val isChatCapable: Boolean
    get() = AiCapability.CHAT in capabilities || AiCapability.CODING in capabilities

  val effectiveDisplayName: String
    get() = displayName.trim().ifBlank { modelName }

  fun supports(capability: AiCapability): Boolean = capability in capabilities

  fun supportedParameters(): ModelParameterSupport {
    val lower = modelName.trim().lowercase()
    val isOpenAiReasoning =
      resolvedProtocol == AiProtocol.OPENAI_COMPATIBLE &&
        (lower.startsWith("o1") || lower.startsWith("o3") || lower.startsWith("o4"))
    return when {
      isOpenAiReasoning ->
        ModelParameterSupport(
          temperature = false,
          maxTokens = true,
          topP = false,
          topK = false,
          frequencyPenalty = false,
          presencePenalty = false,
          repetitionPenalty = false,
          stopSequences = true,
          seed = false,
          streaming = false,
          jsonMode = true,
        )
      resolvedProtocol == AiProtocol.GOOGLE_GEMINI || resolvedProtocol == AiProtocol.GOOGLE_AI_STUDIO ->
        ModelParameterSupport(
          temperature = true,
          maxTokens = true,
          topP = true,
          topK = true,
          frequencyPenalty = false,
          presencePenalty = false,
          repetitionPenalty = false,
          stopSequences = true,
          seed = true,
          streaming = true,
          jsonMode = true,
        )
      resolvedProtocol == AiProtocol.ANTHROPIC_MESSAGES ->
        ModelParameterSupport(
          temperature = true,
          maxTokens = true,
          topP = true,
          topK = true,
          frequencyPenalty = false,
          presencePenalty = false,
          repetitionPenalty = false,
          stopSequences = true,
          seed = false,
          streaming = true,
          jsonMode = false,
        )
      resolvedProtocol == AiProtocol.OPENAI_COMPATIBLE ->
        ModelParameterSupport(
          temperature = true,
          maxTokens = true,
          topP = true,
          topK = false,
          frequencyPenalty = true,
          presencePenalty = true,
          repetitionPenalty = providerId.equals("ollama", ignoreCase = true) ||
            baseUrl.contains("together", ignoreCase = true) ||
            baseUrl.contains("huggingface", ignoreCase = true) ||
            baseUrl.contains("openrouter", ignoreCase = true),
          stopSequences = true,
          seed = true,
          streaming = true,
          jsonMode = true,
        )
      resolvedProtocol == AiProtocol.COHERE_CHAT ->
        ModelParameterSupport(
          temperature = true,
          maxTokens = true,
          topP = true,
          topK = true,
          frequencyPenalty = true,
          presencePenalty = true,
          repetitionPenalty = true,
          stopSequences = true,
          seed = true,
          streaming = true,
          jsonMode = true,
        )
      else -> ModelParameterSupport()
    }
  }

  fun secretAlias(): String = "ai_model_$id"

  fun duplicateSignature(): String {
    val normProvider = providerId.trim().lowercase()
    val normModel = modelName.trim().lowercase()
    val normUrl = baseUrl.trim().trimEnd('/').lowercase()
    return "${mode.wireValue}|$normProvider|$normModel|$normUrl"
  }

  fun toJson(): JSONObject {
    val headersJson = JSONObject()
    customHeaders.forEach { (k, v) ->
      if (k.isNotBlank()) headersJson.put(k, v)
    }
    val capsArray = JSONArray()
    capabilities.forEach { cap -> capsArray.put(cap.wireValue) }
    val methodsArray = JSONArray()
    supportedMethods.forEach { m -> if (m.isNotBlank()) methodsArray.put(m) }
    return JSONObject()
      .put("id", id)
      .put("mode", mode.wireValue)
      .put("providerId", providerId)
      .put("modelName", modelName)
      .put("displayName", displayName)
      .put("baseUrl", baseUrl)
      .put("resolvedProviderName", resolvedProviderName)
      .put("resolvedProtocol", resolvedProtocol.wireValue)
      .put("authScheme", authScheme.wireValue)
      .put("capabilities", capsArray)
      .put("supportedMethods", methodsArray)
      .put("customHeaders", headersJson)
      .put("maskedKeyHint", maskedKeyHint)
      .put("hasKey", hasKey)
      .put("isActive", isActive)
      .put("isDefault", isDefault)
      .put("status", status.wireValue)
      .put("lastResponseTimeMs", lastResponseTimeMs ?: JSONObject.NULL)
      .put("lastTestedEpochMs", lastTestedEpochMs)
      .put("lastErrorMessage", lastErrorMessage ?: JSONObject.NULL)
  }

  companion object {
    fun fromJson(obj: JSONObject): AiModelConfig? {
      val mode = AiConnectionMode.fromWire(obj.optString("mode")) ?: return null
      val id = obj.optString("id").trim()
      val modelName = obj.optString("modelName").trim()
      if (id.isBlank() || modelName.isBlank()) return null
      val providerId = obj.optString("providerId").trim()
      val protocol = AiProtocol.fromWire(obj.optString("resolvedProtocol"))
      val rawStatus = AiModelConnectionStatus.fromWire(obj.optString("status"))
      val safeStatus =
        if (rawStatus == AiModelConnectionStatus.TESTING) AiModelConnectionStatus.NOT_TESTED else rawStatus
      val responseTime =
        if (obj.has("lastResponseTimeMs") && !obj.isNull("lastResponseTimeMs")) {
          obj.optLong("lastResponseTimeMs", -1L).takeIf { it >= 0L }
        } else {
          null
        }
      val errorMsg =
        if (obj.has("lastErrorMessage") && !obj.isNull("lastErrorMessage")) {
          obj.optString("lastErrorMessage").trim().takeIf { it.isNotEmpty() }
        } else {
          null
        }
      val headersObj = obj.optJSONObject("customHeaders")
      val parsedHeaders =
        buildMap {
          headersObj?.keys()?.forEach { key ->
            val cleanKey = key.trim()
            if (cleanKey.isNotEmpty()) {
              put(cleanKey, headersObj.optString(key))
            }
          }
        }
      val parsedCapabilities =
        buildSet {
          val arr = obj.optJSONArray("capabilities")
          if (arr != null) {
            for (i in 0 until arr.length()) {
              AiCapability.fromWire(arr.optString(i))?.let(::add)
            }
          }
        }.ifEmpty { setOf(AiCapability.CHAT) }
      val parsedMethods =
        buildList {
          val arr = obj.optJSONArray("supportedMethods")
          if (arr != null) {
            for (i in 0 until arr.length()) {
              val method = if (arr.isNull(i)) "" else arr.optString(i).trim()
              if (method.isNotEmpty()) add(method)
            }
          }
        }
      val authScheme =
        AiAuthScheme.fromWire(obj.optString("authScheme"))
          ?: if (providerId.equals("ollama", ignoreCase = true)) AiAuthScheme.NONE
          else AiProtocol.defaultAuthSchemeFor(protocol)
      val hasKey = obj.optBoolean("hasKey", false)
      val requiresKey = authScheme != AiAuthScheme.NONE && !providerId.equals("ollama", ignoreCase = true)
      val verifiedConnected = safeStatus == AiModelConnectionStatus.CONNECTED && (hasKey || !requiresKey)
      return AiModelConfig(
        id = id,
        mode = mode,
        providerId = providerId,
        modelName = modelName,
        displayName = obj.optString("displayName").trim(),
        baseUrl = obj.optString("baseUrl").trim(),
        resolvedProviderName = obj.optString("resolvedProviderName").trim(),
        resolvedProtocol = protocol,
        authScheme = authScheme,
        capabilities = parsedCapabilities,
        supportedMethods = parsedMethods,
        customHeaders = parsedHeaders,
        maskedKeyHint = obj.optString("maskedKeyHint").trim(),
        hasKey = hasKey,
        isActive = verifiedConnected && obj.optBoolean("isActive", false),
        isDefault = verifiedConnected && obj.optBoolean("isDefault", false),
        status = safeStatus,
        lastResponseTimeMs = responseTime,
        lastTestedEpochMs = obj.optLong("lastTestedEpochMs", 0L),
        lastErrorMessage = errorMsg,
      )
    }

    fun parseList(raw: String): List<AiModelConfig> {
      if (raw.isBlank() || raw == "[]") return emptyList()
      return runCatching {
        val arr = JSONArray(raw)
        buildList {
          for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            fromJson(obj)?.let(::add)
          }
        }
      }.getOrDefault(emptyList())
    }

    fun serializeList(list: List<AiModelConfig>): String =
      JSONArray(list.map { it.toJson() }).toString()

    fun resolveDefaultModel(
      models: List<AiModelConfig>,
      requiredCapability: AiCapability? = null,
    ): AiModelConfig? {
      val candidates =
        if (requiredCapability == null) models.filter { it.isUsableForInference }
        else models.filter { it.isUsableForInference && it.supports(requiredCapability) }
      return candidates.firstOrNull { it.isDefault } ?: candidates.firstOrNull()
    }
  }
}
