package com.example.data.remote.ai

import com.example.data.security.AndroidKeystoreVault
import com.example.domain.model.AiAuthScheme
import com.example.domain.model.AiCapability
import com.example.domain.model.AiProtocol
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

data class DirectProviderSpec(
  val providerId: String,
  val providerName: String,
  val baseUrl: String,
  val protocol: AiProtocol,
  val authScheme: AiAuthScheme = AiProtocol.defaultAuthSchemeFor(protocol),
)

data class ResolvedApiConnection(
  val apiLabel: String,
  val baseUrl: String,
  val protocol: AiProtocol,
  val authScheme: AiAuthScheme,
  val defaultHeaders: Map<String, String> = emptyMap(),
)

data class AiCatalogModel(
  val id: String,
  val displayName: String = id,
  val capabilities: Set<AiCapability>,
  val ownedBy: String = "",
  val isFromLiveDiscovery: Boolean = true,
  val supportedMethods: List<String> = emptyList(),
  val canonicalName: String = "",
  val description: String = "",
  val inputTokenLimit: Int? = null,
  val outputTokenLimit: Int? = null,
  val hasExplicitMethodsField: Boolean = false,
)

class UnsupportedDirectApiModelException(message: String) : IllegalArgumentException(message)

class InvalidEndpointUrlException(message: String) : IllegalArgumentException(message)

object AiProviderRegistry {

  /**
   * Resolves the target API endpoint, wire protocol, and authentication scheme
   * strictly from the user's API key and optional custom Base URL — with zero
   * predefined provider or model catalogs.
   */
  fun resolveDirectConnection(
    rawApiKey: String,
    rawBaseUrl: String = "",
    formatOverride: AiProtocol? = null,
    authOverride: AiAuthScheme? = null,
  ): Result<ResolvedApiConnection> {
    val cleanKey = rawApiKey.trim()
    val cleanUrl = rawBaseUrl.trim()

    if (cleanUrl.isNotEmpty()) {
      val provisionalProtocol =
        formatOverride
          ?: inferProtocolFromUrlAndKey(cleanUrl, cleanKey)
      val allowLocal =
        cleanKey.isEmpty() ||
          cleanUrl.toHttpUrlOrNull()?.host?.let(::isLocalOrPrivateHost) == true
      val validUrl =
        validateCustomEndpointUrl(
          rawUrl = cleanUrl,
          allowLocalHttp = allowLocal,
          stripOpenAiSuffix = provisionalProtocol == AiProtocol.OPENAI_COMPATIBLE,
        ).getOrElse { return Result.failure(it) }
      val parsedHost = validUrl.toHttpUrlOrNull()?.host.orEmpty()
      val scheme =
        authOverride
          ?: if (cleanKey.isEmpty() && isLocalOrPrivateHost(parsedHost)) AiAuthScheme.NONE
          else AiProtocol.defaultAuthSchemeFor(provisionalProtocol)
      if (scheme != AiAuthScheme.NONE && cleanKey.isEmpty()) {
        return Result.failure(IllegalArgumentException("API Key is required for $validUrl."))
      }
      val label = deriveEndpointLabel(validUrl, provisionalProtocol)
      val extraHeaders =
        if (parsedHost.contains("openrouter.ai", ignoreCase = true)) {
          mapOf("HTTP-Referer" to "https://lwflow.app", "X-Title" to "LWflow")
        } else {
          emptyMap()
        }
      return Result.success(
        ResolvedApiConnection(
          apiLabel = label,
          baseUrl = validUrl,
          protocol = provisionalProtocol,
          authScheme = scheme,
          defaultHeaders = extraHeaders,
        )
      )
    }

    if (cleanKey.isEmpty()) {
      return Result.failure(
        IllegalArgumentException("Enter an API Key (or provide a local Endpoint URL).")
      )
    }

    val detected =
      detectEndpointFromApiKey(cleanKey)
        ?: return Result.failure(
          IllegalArgumentException(
            "Unable to auto-detect API endpoint from this key format. Expand Endpoint Settings and enter the API Base URL."
          )
        )

    val effectiveProtocol = formatOverride ?: detected.protocol
    val effectiveScheme = authOverride ?: AiProtocol.defaultAuthSchemeFor(effectiveProtocol)
    return Result.success(
      detected.copy(
        protocol = effectiveProtocol,
        authScheme = effectiveScheme,
      )
    )
  }

  private fun detectEndpointFromApiKey(apiKey: String): ResolvedApiConnection? {
    val trimmed = apiKey.trim()
    return when {
      trimmed.startsWith("AQ.") || trimmed.startsWith("AIza") ->
        ResolvedApiConnection(
          apiLabel = "Google Gemini API",
          baseUrl = "https://generativelanguage.googleapis.com/v1beta",
          protocol = AiProtocol.GOOGLE_GEMINI,
          authScheme = AiAuthScheme.X_GOOG_API_KEY,
        )
      trimmed.startsWith("sk-ant-") ->
        ResolvedApiConnection(
          apiLabel = "Anthropic API",
          baseUrl = "https://api.anthropic.com/v1",
          protocol = AiProtocol.ANTHROPIC_MESSAGES,
          authScheme = AiAuthScheme.X_API_KEY,
        )
      trimmed.startsWith("gsk_") ->
        ResolvedApiConnection(
          apiLabel = "Groq API",
          baseUrl = "https://api.groq.com/openai/v1",
          protocol = AiProtocol.OPENAI_COMPATIBLE,
          authScheme = AiAuthScheme.BEARER,
        )
      trimmed.startsWith("sk-or-v1-") || trimmed.startsWith("sk-or-") ->
        ResolvedApiConnection(
          apiLabel = "OpenRouter API",
          baseUrl = "https://openrouter.ai/api/v1",
          protocol = AiProtocol.OPENAI_COMPATIBLE,
          authScheme = AiAuthScheme.BEARER,
          defaultHeaders = mapOf("HTTP-Referer" to "https://lwflow.app", "X-Title" to "LWflow"),
        )
      trimmed.startsWith("xai-") ->
        ResolvedApiConnection(
          apiLabel = "xAI API",
          baseUrl = "https://api.x.ai/v1",
          protocol = AiProtocol.OPENAI_COMPATIBLE,
          authScheme = AiAuthScheme.BEARER,
        )
      trimmed.startsWith("hf_") ->
        ResolvedApiConnection(
          apiLabel = "Hugging Face API",
          baseUrl = "https://router.huggingface.co/v1",
          protocol = AiProtocol.OPENAI_COMPATIBLE,
          authScheme = AiAuthScheme.BEARER,
        )
      trimmed.startsWith("nvapi-") ->
        ResolvedApiConnection(
          apiLabel = "NVIDIA NIM API",
          baseUrl = "https://integrate.api.nvidia.com/v1",
          protocol = AiProtocol.OPENAI_COMPATIBLE,
          authScheme = AiAuthScheme.BEARER,
        )
      trimmed.startsWith("pplx-") ->
        ResolvedApiConnection(
          apiLabel = "Perplexity API",
          baseUrl = "https://api.perplexity.ai",
          protocol = AiProtocol.OPENAI_COMPATIBLE,
          authScheme = AiAuthScheme.BEARER,
        )
      trimmed.startsWith("csk-") ->
        ResolvedApiConnection(
          apiLabel = "Cerebras API",
          baseUrl = "https://api.cerebras.ai/v1",
          protocol = AiProtocol.OPENAI_COMPATIBLE,
          authScheme = AiAuthScheme.BEARER,
        )
      trimmed.startsWith("fw_") ->
        ResolvedApiConnection(
          apiLabel = "Fireworks AI API",
          baseUrl = "https://api.fireworks.ai/inference/v1",
          protocol = AiProtocol.OPENAI_COMPATIBLE,
          authScheme = AiAuthScheme.BEARER,
        )
      trimmed.startsWith("r8_") ->
        ResolvedApiConnection(
          apiLabel = "Replicate API",
          baseUrl = "https://api.replicate.com/v1",
          protocol = AiProtocol.REPLICATE,
          authScheme = AiAuthScheme.BEARER,
        )
      trimmed.startsWith("pa-") ->
        ResolvedApiConnection(
          apiLabel = "Voyage AI API",
          baseUrl = "https://api.voyageai.com/v1",
          protocol = AiProtocol.VOYAGE_AI,
          authScheme = AiAuthScheme.BEARER,
        )
      trimmed.startsWith("jina_") ->
        ResolvedApiConnection(
          apiLabel = "Jina AI API",
          baseUrl = "https://api.jina.ai/v1",
          protocol = AiProtocol.JINA_AI,
          authScheme = AiAuthScheme.BEARER,
        )
      trimmed.startsWith("ds_") ->
        ResolvedApiConnection(
          apiLabel = "DeepSeek API",
          baseUrl = "https://api.deepseek.com/v1",
          protocol = AiProtocol.OPENAI_COMPATIBLE,
          authScheme = AiAuthScheme.BEARER,
        )
      trimmed.startsWith("mst_") ->
        ResolvedApiConnection(
          apiLabel = "Mistral AI API",
          baseUrl = "https://api.mistral.ai/v1",
          protocol = AiProtocol.OPENAI_COMPATIBLE,
          authScheme = AiAuthScheme.BEARER,
        )
      trimmed.startsWith("together_") || trimmed.startsWith("tg_") ->
        ResolvedApiConnection(
          apiLabel = "Together AI API",
          baseUrl = "https://api.together.xyz/v1",
          protocol = AiProtocol.OPENAI_COMPATIBLE,
          authScheme = AiAuthScheme.BEARER,
        )
      trimmed.startsWith("inf_") ->
        ResolvedApiConnection(
          apiLabel = "DeepInfra API",
          baseUrl = "https://api.deepinfra.com/v1/openai",
          protocol = AiProtocol.OPENAI_COMPATIBLE,
          authScheme = AiAuthScheme.BEARER,
        )
      trimmed.startsWith("xi_") || trimmed.startsWith("xi-") ->
        ResolvedApiConnection(
          apiLabel = "ElevenLabs API",
          baseUrl = "https://api.elevenlabs.io/v1",
          protocol = AiProtocol.ELEVENLABS,
          authScheme = AiAuthScheme.XI_API_KEY,
        )
      trimmed.startsWith("sk-") ->
        ResolvedApiConnection(
          apiLabel = "OpenAI API",
          baseUrl = "https://api.openai.com/v1",
          protocol = AiProtocol.OPENAI_COMPATIBLE,
          authScheme = AiAuthScheme.BEARER,
        )
      else -> null
    }
  }

  private fun inferProtocolFromUrlAndKey(
    rawUrl: String,
    apiKey: String,
  ): AiProtocol {
    val parsed = rawUrl.toHttpUrlOrNull()
    val host = parsed?.host?.lowercase().orEmpty()
    val path = parsed?.encodedPath?.lowercase().orEmpty()
    return when {
      host.contains("aiplatform.googleapis.com") || apiKey.startsWith("AQ.") ||
        host.contains("generativelanguage.googleapis.com") || path.contains("v1beta") || apiKey.startsWith("AIza") ->
        AiProtocol.GOOGLE_GEMINI
      host.contains("anthropic.com") || apiKey.startsWith("sk-ant-") ->
        AiProtocol.ANTHROPIC_MESSAGES
      host.contains("cohere.com") || host.contains("cohere.ai") ->
        AiProtocol.COHERE_CHAT
      host.contains("elevenlabs.io") ->
        AiProtocol.ELEVENLABS
      host.contains("deepgram.com") ->
        AiProtocol.DEEPGRAM
      host.contains("replicate.com") || apiKey.startsWith("r8_") ->
        AiProtocol.REPLICATE
      host.contains("voyageai.com") || apiKey.startsWith("pa-") ->
        AiProtocol.VOYAGE_AI
      host.contains("jina.ai") || apiKey.startsWith("jina_") ->
        AiProtocol.JINA_AI
      host.contains("bfl.ai") ->
        AiProtocol.BFL_FLUX
      host.contains("stability.ai") ->
        AiProtocol.STABILITY_AI
      host.contains("ideogram.ai") ->
        AiProtocol.IDEOGRAM
      host.contains("fal.run") || host.contains("fal.ai") ->
        AiProtocol.FAL_AI
      host.contains("runwayml.com") ->
        AiProtocol.RUNWAY
      host.contains("lumalabs.ai") ->
        AiProtocol.LUMA
      host.contains("klingai.com") ->
        AiProtocol.KLING
      host.contains("assemblyai.com") ->
        AiProtocol.ASSEMBLYAI
      host.contains("cartesia.ai") ->
        AiProtocol.CARTESIA
      else -> AiProtocol.OPENAI_COMPATIBLE
    }
  }

  /**
   * Infers the wire protocol for a custom Base URL from its host/path alone — the
   * URL-only path used when no API key has been entered yet.
   */
  fun detectProtocolFromUrl(baseUrl: String): AiProtocol = inferProtocolFromUrlAndKey(baseUrl, apiKey = "")

  fun deriveEndpointLabel(
    baseUrl: String,
    protocol: AiProtocol,
  ): String {
    val host = baseUrl.toHttpUrlOrNull()?.host.orEmpty()
    return when {
      host.contains("aiplatform.googleapis.com", ignoreCase = true) -> "Google Vertex AI"
      host.contains("generativelanguage.googleapis.com", ignoreCase = true) -> "Google Gemini API"
      host.contains("api.openai.com", ignoreCase = true) -> "OpenAI API"
      host.contains("api.anthropic.com", ignoreCase = true) -> "Anthropic API"
      host.contains("groq.com", ignoreCase = true) -> "Groq API"
      host.contains("openrouter.ai", ignoreCase = true) -> "OpenRouter API"
      host.contains("api.deepseek.com", ignoreCase = true) -> "DeepSeek API"
      host.contains("mistral.ai", ignoreCase = true) -> "Mistral API"
      host.contains("api.x.ai", ignoreCase = true) -> "xAI API"
      host.contains("huggingface.co", ignoreCase = true) -> "Hugging Face API"
      host.contains("cohere.com", ignoreCase = true) -> "Cohere API"
      host.isNotBlank() -> "$host (${protocol.displayLabel})"
      else -> protocol.displayLabel
    }
  }

  fun formatModelDisplayName(modelId: String): String {
    val clean = modelId.trim().substringAfterLast('/')
    if (clean.isEmpty()) return modelId
    return clean
      .split('-', '_')
      .filter { it.isNotEmpty() }
      .joinToString(" ") { token ->
        val lower = token.lowercase()
        when {
          lower == "gpt" -> "GPT"
          lower == "tts" -> "TTS"
          lower == "stt" -> "STT"
          lower == "vl" -> "VL"
          lower == "it" -> "IT"
          lower.length <= 2 && lower.any { it.isDigit() } -> lower
          lower.all { it.isDigit() || it == '.' } -> lower
          else -> lower.replaceFirstChar { it.uppercase() }
        }
      }
      .ifBlank { clean }
  }

  fun detectModelCapabilities(
    providerId: String?,
    modelId: String,
    apiSupportedMethods: Collection<String> = emptyList(),
  ): Set<AiCapability> {
    val cleanModel = modelId.trim()
    val methodsLower = apiSupportedMethods.map { it.lowercase() }.toSet()
    val detected = linkedSetOf<AiCapability>()
    val lower = cleanModel.lowercase()

    val supportsGenerateContent =
      "generatecontent" in methodsLower || "streamgeneratecontent" in methodsLower
    val supportsEmbed =
      "embedcontent" in methodsLower || "batchembedcontents" in methodsLower || "embedtext" in methodsLower
    val supportsBidiOnly =
      "bidigeneratecontent" in methodsLower && !supportsGenerateContent

    when {
      supportsEmbed ||
        lower.contains("embed") || lower.startsWith("voyage-") || lower.contains("bge-") || lower.startsWith("nomic-embed") -> {
        detected += AiCapability.EMBEDDING
        if (lower.contains("code")) detected += AiCapability.CODING
        if (lower.contains("clip")) detected += AiCapability.VISION
      }
      "rerank" in methodsLower || lower.contains("rerank") -> {
        detected += AiCapability.RERANK
      }
      "predictlongrunning" in methodsLower ||
        lower.contains("veo") || lower.contains("runway") || lower.contains("gen4") ||
        lower.contains("gen3") || lower.contains("ray-") || lower.contains("kling") ||
        lower.contains("video") -> {
        detected += AiCapability.VIDEO
      }
      "predict" in methodsLower ||
        (!supportsGenerateContent && (lower.contains("imagen") || lower.contains("image-generation"))) ||
        lower.contains("gpt-image") || lower.contains("flux") || lower.contains("recraft") ||
        lower.contains("sd3") || lower.contains("stable-image") || lower.startsWith("v_") ||
        lower.contains("photon-") || lower.contains("grok-2-image") || lower.contains("dall-e") -> {
        detected += AiCapability.IMAGE
      }
      supportsBidiOnly ||
        lower.contains("tts") || lower.contains("whisper") || lower.contains("transcribe") ||
        lower.startsWith("eleven_") || lower.startsWith("scribe_") || lower.startsWith("nova-") ||
        lower.startsWith("aura-") || lower.startsWith("sonic-") || lower in setOf("universal", "slam-1", "nano") -> {
        detected += AiCapability.AUDIO
      }
      "generateanswer" in methodsLower -> {
        detected += AiCapability.CHAT
      }
      else -> {
        if (lower.contains("coder") || lower.contains("codestral") || lower.contains("codegeex") ||
          lower.contains("deepseek") || lower.contains("claude-") || lower.contains("gpt-4") ||
          lower.startsWith("o3") || lower.startsWith("o4") || lower.contains("gemini-2.5") ||
          lower.contains("gemini-3") || lower.contains("qwen") || lower.contains("kimi") ||
          lower.contains("glm-4-plus")
        ) {
          detected += AiCapability.CODING
        }
        if (lower.contains("vision") || lower.contains("pixtral") || lower.contains("4o") ||
          lower.contains("4.1") || lower.contains("o4") || lower.contains("gemini") ||
          lower.contains("claude-") || lower.contains("scout") || lower.contains("maverick")
        ) {
          detected += AiCapability.VISION
        }
        if (lower.contains("-image") || lower.contains("image-generation")) {
          detected += AiCapability.IMAGE
        }
        if ("bidigeneratecontent" in methodsLower || lower.contains("native-audio")) {
          detected += AiCapability.AUDIO
        }
        detected += AiCapability.CHAT
      }
    }
    return detected.ifEmpty { setOf(AiCapability.CHAT) }
  }

  fun validateCustomEndpointUrl(
    rawUrl: String,
    allowLocalHttp: Boolean = false,
    stripOpenAiSuffix: Boolean = true,
  ): Result<String> {
    val trimmed = rawUrl.trim()
    if (trimmed.isEmpty()) {
      return Result.failure(InvalidEndpointUrlException("Base URL is required."))
    }
    if (trimmed.any { it.isWhitespace() }) {
      return Result.failure(InvalidEndpointUrlException("Base URL must not contain spaces or whitespace."))
    }
    val parsed =
      trimmed.toHttpUrlOrNull()
        ?: return Result.failure(
          InvalidEndpointUrlException("Enter a valid URL (for example, https://api.example.com/v1).")
        )
    val host = parsed.host.trim()
    val isLocalLoopbackOrLan = isLocalOrPrivateHost(host)
    if (!parsed.isHttps && !(allowLocalHttp && isLocalLoopbackOrLan) && !isLoopbackHost(host)) {
      return Result.failure(
        InvalidEndpointUrlException("Insecure URL rejected. Remote Base URL must start with https://.")
      )
    }
    if (parsed.username.isNotEmpty() || parsed.password.isNotEmpty()) {
      return Result.failure(
        InvalidEndpointUrlException("Do not embed credentials inside the Base URL.")
      )
    }
    if (parsed.query != null || parsed.fragment != null) {
      return Result.failure(
        InvalidEndpointUrlException("Base URL must not include query parameters or URL fragments.")
      )
    }
    if (host.isEmpty() || (!host.contains('.') && host != "localhost")) {
      return Result.failure(
        InvalidEndpointUrlException("Base URL must include a valid domain host.")
      )
    }
    var normalized = parsed.toString().trimEnd('/')
    if (stripOpenAiSuffix) {
      if (normalized.endsWith("/chat/completions", ignoreCase = true)) {
        normalized = normalized.dropLast("/chat/completions".length).trimEnd('/')
      } else if (normalized.endsWith("/models", ignoreCase = true)) {
        normalized = normalized.dropLast("/models".length).trimEnd('/')
      }
    }
    return Result.success(normalized)
  }

  fun validateCustomHeaders(rawHeaders: Map<String, String>): Result<Map<String, String>> {
    val cleaned = linkedMapOf<String, String>()
    for ((rawKey, rawValue) in rawHeaders) {
      val key = rawKey.trim()
      val value = rawValue.trim()
      if (key.isEmpty() && value.isEmpty()) continue
      if (key.isEmpty()) {
        return Result.failure(IllegalArgumentException("Custom header name cannot be empty when a value is provided."))
      }
      if (key.any { it.isWhitespace() || it == ':' || it == '\r' || it == '\n' }) {
        return Result.failure(IllegalArgumentException("Custom header name '$key' contains invalid characters."))
      }
      if (value.contains('\r') || value.contains('\n')) {
        return Result.failure(IllegalArgumentException("Custom header '$key' contains invalid newline characters."))
      }
      cleaned[key] = value
    }
    return Result.success(cleaned)
  }

  internal fun isLoopbackHost(host: String): Boolean =
    host.equals("localhost", ignoreCase = true) ||
      host == "127.0.0.1" ||
      host == "10.0.2.2" ||
      host == "::1"

  internal fun isLocalOrPrivateHost(host: String): Boolean {
    if (isLoopbackHost(host)) return true
    if (host.startsWith("192.168.") || host.startsWith("10.")) return true
    if (host.startsWith("172.")) {
      val second = host.split('.').getOrNull(1)?.toIntOrNull()
      if (second != null && second in 16..31) return true
    }
    return host.endsWith(".local", ignoreCase = true)
  }

  /**
   * Maps an explicit model ID to its standard API endpoint when invoked programmatically
   * without a manual Base URL override.
   */
  fun resolveDirectApiProvider(modelName: String): Result<DirectProviderSpec> {
    val clean = modelName.trim()
    if (clean.isEmpty()) {
      return Result.failure(IllegalArgumentException("Model ID is required."))
    }
    if (clean.any { it.isWhitespace() }) {
      return Result.failure(IllegalArgumentException("Model ID must not contain whitespace."))
    }
    val lower = clean.lowercase()
    return when {
      lower.startsWith("gpt-") ||
        lower == "o1" ||
        lower.startsWith("o1-") ||
        lower == "o3" ||
        lower.startsWith("o3-") ||
        lower == "o4" ||
        lower.startsWith("o4-") ||
        lower.startsWith("text-embedding-3") ||
        lower.startsWith("chatgpt-") ->
        Result.success(
          DirectProviderSpec(
            providerId = "openai",
            providerName = "OpenAI API",
            baseUrl = "https://api.openai.com/v1",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
          )
        )

      lower.startsWith("claude-") ->
        Result.success(
          DirectProviderSpec(
            providerId = "anthropic",
            providerName = "Anthropic API",
            baseUrl = "https://api.anthropic.com/v1",
            protocol = AiProtocol.ANTHROPIC_MESSAGES,
          )
        )

      lower.startsWith("gemini-") ||
        lower.startsWith("gemma-") ||
        lower.startsWith("imagen-") ||
        lower.startsWith("veo-") ||
        lower.startsWith("text-embedding-") ->
        Result.success(
          DirectProviderSpec(
            providerId = "gemini",
            providerName = "Google Gemini API",
            baseUrl = "https://generativelanguage.googleapis.com/v1beta",
            protocol = AiProtocol.GOOGLE_GEMINI,
          )
        )

      lower.startsWith("command-") || lower.startsWith("embed-") || lower.startsWith("rerank-v") ->
        Result.success(
          DirectProviderSpec(
            providerId = "cohere",
            providerName = "Cohere API",
            baseUrl = "https://api.cohere.com/v2",
            protocol = AiProtocol.COHERE_CHAT,
          )
        )

      lower.startsWith("deepseek-") ->
        Result.success(
          DirectProviderSpec(
            providerId = "deepseek",
            providerName = "DeepSeek API",
            baseUrl = "https://api.deepseek.com/v1",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
          )
        )

      lower.startsWith("grok-") ->
        Result.success(
          DirectProviderSpec(
            providerId = "xai",
            providerName = "xAI API",
            baseUrl = "https://api.x.ai/v1",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
          )
        )

      lower.startsWith("mistral-") || lower.startsWith("codestral-") || lower.startsWith("pixtral-") ->
        Result.success(
          DirectProviderSpec(
            providerId = "mistral",
            providerName = "Mistral API",
            baseUrl = "https://api.mistral.ai/v1",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
          )
        )

      lower == "sonar" || lower.startsWith("sonar-") ->
        Result.success(
          DirectProviderSpec(
            providerId = "perplexity",
            providerName = "Perplexity API",
            baseUrl = "https://api.perplexity.ai",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
          )
        )

      else ->
        Result.failure(
          UnsupportedDirectApiModelException(
            "Enter an API Base URL or connect an API Key first to fetch and select available models."
          )
        )
    }
  }

  fun sanitizeErrorForUi(
    raw: String,
    knownSecrets: Collection<String> = emptyList(),
  ): String {
    var sanitized = AndroidKeystoreVault.redactSecrets(raw, knownSecrets)
    sanitized =
      sanitized
        .replace(
          Regex("\\b(sk-ant-[A-Za-z0-9_\\-]{8,}|sk-or-v1-[A-Za-z0-9_\\-]{8,}|sk-[A-Za-z0-9_\\-]{8,}|AIza[0-9A-Za-z_\\-]{12,}|AQ\\.[0-9A-Za-z_.\\-]{12,}|gsk_[A-Za-z0-9_\\-]{8,}|hf_[A-Za-z0-9_\\-]{8,}|nvapi-[A-Za-z0-9_\\-]{8,}|pplx-[A-Za-z0-9_\\-]{8,}|xai-[A-Za-z0-9_\\-]{8,}|ghp_[A-Za-z0-9_\\-]{8,}|github_pat_[A-Za-z0-9_\\-]{8,}|r8_[A-Za-z0-9_\\-]{8,}|jina_[A-Za-z0-9_\\-]{8,}|pa-[A-Za-z0-9_\\-]{8,}|xi_[A-Za-z0-9_\\-]{8,}|fw_[A-Za-z0-9_\\-]{8,}|csk-[A-Za-z0-9_\\-]{8,})\\b"),
          "[REDACTED]",
        )
        .replace(
          Regex("(?i)(x-api-key|x-goog-api-key|xi-api-key|x-key|api-key|authorization|api_key|key)\\s*[:=]\\s*[^\\s,;\"']+"),
          "$1=[REDACTED]",
        )
    return sanitized.trim().ifBlank { "Request failed" }
  }

  fun supportedParametersFor(
    protocol: AiProtocol,
    modelName: String,
  ): com.example.domain.model.ModelParameterSupport =
    com.example.domain.model.AiModelConfig(
      mode = com.example.domain.model.AiConnectionMode.CUSTOM,
      modelName = modelName,
      resolvedProtocol = protocol,
    ).supportedParameters()

  fun classifyError(
    error: Throwable?,
    knownSecrets: Collection<String> = emptyList(),
  ): com.example.domain.model.AiErrorClassification {
    val rawMsg = error?.message ?: error?.localizedMessage ?: "AI request failed"
    val cleanMsg = sanitizeErrorForUi(rawMsg, knownSecrets)
    val lower = cleanMsg.lowercase()
    val statusCode =
      Regex("""http\s+(\d{3})""", RegexOption.IGNORE_CASE)
        .find(cleanMsg)
        ?.groupValues
        ?.getOrNull(1)
        ?.toIntOrNull()

    return when {
      error is kotlinx.coroutines.TimeoutCancellationException ||
        error is java.net.SocketTimeoutException ||
        lower.contains("timed out") ||
        lower.contains("timeout") ->
        com.example.domain.model.AiErrorClassification(
          retryable = true,
          httpStatusCode = statusCode,
          category = "timeout",
          sanitizedMessage = cleanMsg,
        )
      error is java.io.IOException ->
        com.example.domain.model.AiErrorClassification(
          retryable = true,
          httpStatusCode = statusCode,
          category = "network",
          sanitizedMessage = cleanMsg,
        )
      statusCode in setOf(408, 429, 500, 502, 503, 504, 529) ->
        com.example.domain.model.AiErrorClassification(
          retryable = true,
          httpStatusCode = statusCode,
          category = if (statusCode == 429) "rate_limit" else "upstream_unavailable",
          sanitizedMessage = cleanMsg,
        )
      statusCode in setOf(401, 403) ||
        lower.contains("authentication failed") ||
        lower.contains("invalid api key") ||
        lower.contains("missing api key") ->
        com.example.domain.model.AiErrorClassification(
          retryable = false,
          httpStatusCode = statusCode,
          category = "auth",
          sanitizedMessage = cleanMsg,
        )
      statusCode in setOf(400, 404, 422) ||
        lower.contains("does not support") ||
        lower.contains("not support") ||
        lower.contains("invalid") ||
        lower.contains("capability") ->
        com.example.domain.model.AiErrorClassification(
          retryable = false,
          httpStatusCode = statusCode,
          category = "validation_or_capability",
          sanitizedMessage = cleanMsg,
        )
      else ->
        com.example.domain.model.AiErrorClassification(
          retryable = false,
          httpStatusCode = statusCode,
          category = "execution_error",
          sanitizedMessage = cleanMsg,
        )
    }
  }
}
