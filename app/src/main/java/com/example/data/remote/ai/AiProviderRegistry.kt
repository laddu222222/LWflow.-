package com.example.data.remote.ai

import com.example.data.security.AndroidKeystoreVault
import com.example.domain.model.AiProtocol
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

data class DirectProviderSpec(
  val providerName: String,
  val baseUrl: String,
  val protocol: AiProtocol,
)

class UnsupportedDirectApiModelException(message: String) : IllegalArgumentException(message)

class InvalidEndpointUrlException(message: String) : IllegalArgumentException(message)

object AiProviderRegistry {
  fun validateCustomEndpointUrl(rawUrl: String): Result<String> {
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
          InvalidEndpointUrlException("Enter a valid HTTPS Base URL (for example, https://api.example.com/v1).")
        )
    if (!parsed.isHttps) {
      return Result.failure(
        InvalidEndpointUrlException("Insecure URL rejected. Custom Base URL must start with https://.")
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
    val host = parsed.host.trim()
    if (host.isEmpty() || !host.contains('.') && host != "localhost") {
      return Result.failure(
        InvalidEndpointUrlException("Base URL must include a valid domain host.")
      )
    }
    var normalized = parsed.toString().trimEnd('/')
    if (normalized.endsWith("/chat/completions", ignoreCase = true)) {
      normalized = normalized.dropLast("/chat/completions".length).trimEnd('/')
    } else if (normalized.endsWith("/models", ignoreCase = true)) {
      normalized = normalized.dropLast("/models".length).trimEnd('/')
    }
    return Result.success(normalized)
  }

  /**
   * Detects the AI protocol from a custom Base URL's host. Used so Custom-mode connections
   * are not forced into the OpenAI-compatible protocol when the URL targets a different
   * provider (for example, Google Gemini).
   */
  fun detectProtocolFromUrl(baseUrl: String): AiProtocol {
    val host = baseUrl.toHttpUrlOrNull()?.host ?: ""
    return when {
      host.contains("generativelanguage.googleapis.com") -> AiProtocol.GOOGLE_GEMINI
      host.contains("api.openai.com") -> AiProtocol.OPENAI_COMPATIBLE
      host.contains("api.anthropic.com") -> AiProtocol.ANTHROPIC_MESSAGES
      host.contains("api-inference.huggingface.co") -> AiProtocol.HUGGING_FACE
      else -> AiProtocol.OPENAI_COMPATIBLE
    }
  }

  /**
   * Returns true if [baseUrl] points to a provider's web UI rather than an API endpoint.
   * These hosts do not serve JSON API responses and should be rejected with guidance
   * toward the correct API endpoint.
   */
  fun isKnownWebUiUrl(baseUrl: String): Boolean {
    val host = baseUrl.toHttpUrlOrNull()?.host ?: ""
    return host.contains("aistudio.google.com") ||
      host.contains("studio.google.com") ||
      host.contains("platform.openai.com") ||
      host.contains("console.anthropic.com")
  }

  /**
   * Resolves a Direct API model name strictly against documented, supported provider APIs.
   * Never silently falls back to an incompatible endpoint or protocol.
   */
  fun resolveDirectApiProvider(modelName: String): Result<DirectProviderSpec> {
    val clean = modelName.trim()
    if (clean.isEmpty()) {
      return Result.failure(IllegalArgumentException("Model Name is required."))
    }
    if (clean.any { it.isWhitespace() }) {
      return Result.failure(IllegalArgumentException("Model Name must not contain whitespace."))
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
        lower.startsWith("chatgpt-") ->
        Result.success(
          DirectProviderSpec(
            providerName = "OpenAI",
            baseUrl = "https://api.openai.com/v1",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
          )
        )

      lower.startsWith("claude-") ->
        Result.success(
          DirectProviderSpec(
            providerName = "Anthropic",
            baseUrl = "https://api.anthropic.com/v1",
            protocol = AiProtocol.ANTHROPIC_MESSAGES,
          )
        )

      lower.startsWith("gemini-") ->
        Result.success(
          DirectProviderSpec(
            providerName = "Google Gemini",
            baseUrl = "https://generativelanguage.googleapis.com/v1beta",
            protocol = AiProtocol.GOOGLE_GEMINI,
          )
        )

      else ->
        Result.failure(
          UnsupportedDirectApiModelException(
            "Unsupported Direct API model '$clean'. Supported Direct API models: OpenAI (gpt-*, o1*, o3*, o4*), Anthropic (claude-*), or Google Gemini (gemini-*). Use the Custom tab for other providers or custom endpoints."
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
          Regex("\\b(sk-ant-[A-Za-z0-9_\\-]{8,}|sk-[A-Za-z0-9_\\-]{8,}|AIza[0-9A-Za-z_\\-]{12,})\\b"),
          "[REDACTED]",
        )
        .replace(
          Regex("(?i)(x-api-key|x-goog-api-key|authorization|api_key|key)\\s*[:=]\\s*[^\\s,;\"']+"),
          "$1=[REDACTED]",
        )
    return sanitized.trim().ifBlank { "Request failed" }
  }
}
