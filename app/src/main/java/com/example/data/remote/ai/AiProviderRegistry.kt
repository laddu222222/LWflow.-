package com.example.data.remote.ai

import com.example.data.security.AndroidKeystoreVault
import com.example.domain.model.AiProtocol
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

data class DirectProviderSpec(
  val providerName: String,
  val baseUrl: String,
  val protocol: AiProtocol,
)

data class AiCatalogProvider(
  val id: String,
  val name: String,
  val shortDescription: String,
  val isPopular: Boolean,
  val defaultBaseUrl: String,
  val defaultModelName: String,
  val suggestedModels: List<String>,
  val protocol: AiProtocol,
  val requiresApiKey: Boolean = true,
  val allowCustomBaseUrl: Boolean = false,
  val apiKeyLabel: String = "API Key",
  val apiKeyHint: String = "Paste your API key",
  val authSetupNote: String = "",
  val defaultHeaders: Map<String, String> = emptyMap(),
)

class UnsupportedDirectApiModelException(message: String) : IllegalArgumentException(message)

class InvalidEndpointUrlException(message: String) : IllegalArgumentException(message)

object AiProviderRegistry {
  val allProviders: List<AiCatalogProvider> =
    listOf(
      AiCatalogProvider(
        id = "gemini",
        name = "Google Gemini",
        shortDescription = "Gemini 2.5 Flash & Pro via Google AI API",
        isPopular = true,
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
        defaultModelName = "gemini-2.5-flash",
        suggestedModels = listOf("gemini-2.5-flash", "gemini-2.5-pro", "gemini-2.0-flash"),
        protocol = AiProtocol.GOOGLE_GEMINI,
        apiKeyLabel = "Gemini API Key",
        apiKeyHint = "AIza...",
        authSetupNote = "Authenticates via x-goog-api-key against Google Gemini REST v1beta.",
      ),
      AiCatalogProvider(
        id = "openai",
        name = "OpenAI",
        shortDescription = "GPT-4o, o3-mini & reasoning models",
        isPopular = true,
        defaultBaseUrl = "https://api.openai.com/v1",
        defaultModelName = "gpt-4o-mini",
        suggestedModels = listOf("gpt-4o-mini", "gpt-4o", "o3-mini"),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        apiKeyLabel = "OpenAI API Key",
        apiKeyHint = "sk-...",
      ),
      AiCatalogProvider(
        id = "anthropic",
        name = "Anthropic Claude",
        shortDescription = "Claude Sonnet & Haiku via Messages API",
        isPopular = true,
        defaultBaseUrl = "https://api.anthropic.com/v1",
        defaultModelName = "claude-3-5-sonnet-latest",
        suggestedModels = listOf("claude-3-5-sonnet-latest", "claude-3-7-sonnet-latest", "claude-3-5-haiku-latest"),
        protocol = AiProtocol.ANTHROPIC_MESSAGES,
        apiKeyLabel = "Anthropic API Key",
        apiKeyHint = "sk-ant-...",
      ),
      AiCatalogProvider(
        id = "github_copilot",
        name = "GitHub Copilot",
        shortDescription = "GitHub Models & Copilot inference token",
        isPopular = true,
        defaultBaseUrl = "https://models.inference.ai.azure.com",
        defaultModelName = "gpt-4o",
        suggestedModels = listOf("gpt-4o", "gpt-4o-mini", "o3-mini"),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        allowCustomBaseUrl = true,
        apiKeyLabel = "GitHub Token (PAT / Copilot)",
        apiKeyHint = "github_pat_... or ghp_...",
        authSetupNote = "Connect with a GitHub token that has Models/Copilot inference access, or override the Base URL for an enterprise Copilot gateway.",
      ),
      AiCatalogProvider(
        id = "groq",
        name = "Groq",
        shortDescription = "Ultra-fast LPU inference for Llama & Mixtral",
        isPopular = true,
        defaultBaseUrl = "https://api.groq.com/openai/v1",
        defaultModelName = "llama-3.3-70b-versatile",
        suggestedModels = listOf("llama-3.3-70b-versatile", "llama-3.1-8b-instant", "mixtral-8x7b-32768"),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        apiKeyLabel = "Groq API Key",
        apiKeyHint = "gsk_...",
      ),
      AiCatalogProvider(
        id = "openrouter",
        name = "OpenRouter",
        shortDescription = "Unified routing across 100+ cloud models",
        isPopular = true,
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        defaultModelName = "openai/gpt-4o-mini",
        suggestedModels = listOf("openai/gpt-4o-mini", "anthropic/claude-3.5-sonnet", "google/gemini-2.5-flash"),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        apiKeyLabel = "OpenRouter API Key",
        apiKeyHint = "sk-or-v1-...",
        defaultHeaders = mapOf("HTTP-Referer" to "https://lwflow.app", "X-Title" to "LWflow"),
      ),
      AiCatalogProvider(
        id = "huggingface",
        name = "Hugging Face",
        shortDescription = "Open weights via HF Inference Router",
        isPopular = true,
        defaultBaseUrl = "https://router.huggingface.co/v1",
        defaultModelName = "Qwen/Qwen2.5-72B-Instruct",
        suggestedModels = listOf("Qwen/Qwen2.5-72B-Instruct", "meta-llama/Llama-3.3-70B-Instruct", "deepseek-ai/DeepSeek-R1"),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        apiKeyLabel = "Hugging Face Token",
        apiKeyHint = "hf_...",
      ),
      AiCatalogProvider(
        id = "nvidia",
        name = "NVIDIA",
        shortDescription = "NVIDIA NIM endpoints for Llama & Nemotron",
        isPopular = true,
        defaultBaseUrl = "https://integrate.api.nvidia.com/v1",
        defaultModelName = "meta/llama-3.1-70b-instruct",
        suggestedModels = listOf("meta/llama-3.1-70b-instruct", "nvidia/llama-3.1-nemotron-70b-instruct", "deepseek-ai/deepseek-r1"),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        apiKeyLabel = "NVIDIA NIM Key",
        apiKeyHint = "nvapi-...",
      ),
      AiCatalogProvider(
        id = "mistral",
        name = "Mistral",
        shortDescription = "Mistral Large, Small & Codestral models",
        isPopular = true,
        defaultBaseUrl = "https://api.mistral.ai/v1",
        defaultModelName = "mistral-small-latest",
        suggestedModels = listOf("mistral-small-latest", "mistral-large-latest", "codestral-latest"),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        apiKeyLabel = "Mistral API Key",
        apiKeyHint = "Paste your Mistral key",
      ),
      AiCatalogProvider(
        id = "cohere",
        name = "Cohere",
        shortDescription = "Command A & Command R+ enterprise chat",
        isPopular = true,
        defaultBaseUrl = "https://api.cohere.com/v2",
        defaultModelName = "command-a-03-2025",
        suggestedModels = listOf("command-a-03-2025", "command-r-plus-08-2024", "command-r-08-2024"),
        protocol = AiProtocol.COHERE_CHAT,
        apiKeyLabel = "Cohere API Key",
        apiKeyHint = "Paste your Cohere key",
      ),
      AiCatalogProvider(
        id = "ollama",
        name = "Ollama",
        shortDescription = "Local or self-hosted models via Ollama",
        isPopular = true,
        defaultBaseUrl = "http://10.0.2.2:11434/v1",
        defaultModelName = "llama3.2",
        suggestedModels = listOf("llama3.2", "qwen2.5:7b", "deepseek-r1:8b"),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        requiresApiKey = false,
        allowCustomBaseUrl = true,
        apiKeyLabel = "API Key (Optional)",
        apiKeyHint = "Leave blank for local Ollama",
        authSetupNote = "Emulator localhost maps to http://10.0.2.2:11434/v1. Use your LAN IP or HTTPS tunnel URL on a physical device.",
      ),
      AiCatalogProvider(
        id = "deepseek",
        name = "DeepSeek",
        shortDescription = "DeepSeek-V3 chat & DeepSeek-R1 reasoning",
        isPopular = true,
        defaultBaseUrl = "https://api.deepseek.com/v1",
        defaultModelName = "deepseek-chat",
        suggestedModels = listOf("deepseek-chat", "deepseek-reasoner"),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        apiKeyLabel = "DeepSeek API Key",
        apiKeyHint = "sk-...",
      ),
      AiCatalogProvider(
        id = "xai",
        name = "xAI Grok",
        shortDescription = "Grok 3 & Grok 3 Mini inference API",
        isPopular = true,
        defaultBaseUrl = "https://api.x.ai/v1",
        defaultModelName = "grok-3-mini",
        suggestedModels = listOf("grok-3-mini", "grok-3", "grok-2-latest"),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        apiKeyLabel = "xAI API Key",
        apiKeyHint = "xai-...",
      ),
      AiCatalogProvider(
        id = "perplexity",
        name = "Perplexity",
        shortDescription = "Sonar search-grounded real-time models",
        isPopular = true,
        defaultBaseUrl = "https://api.perplexity.ai",
        defaultModelName = "sonar",
        suggestedModels = listOf("sonar", "sonar-pro", "sonar-reasoning"),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        apiKeyLabel = "Perplexity API Key",
        apiKeyHint = "pplx-...",
      ),
      // Extended providers shown in "All AI Providers"
      AiCatalogProvider(
        id = "together",
        name = "Together AI",
        shortDescription = "Fast serverless inference for open models",
        isPopular = false,
        defaultBaseUrl = "https://api.together.xyz/v1",
        defaultModelName = "meta-llama/Llama-3.3-70B-Instruct-Turbo",
        suggestedModels = listOf("meta-llama/Llama-3.3-70B-Instruct-Turbo", "Qwen/Qwen2.5-72B-Instruct-Turbo"),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        apiKeyHint = "Paste your Together API key",
      ),
      AiCatalogProvider(
        id = "fireworks",
        name = "Fireworks AI",
        shortDescription = "Low-latency production open-weight models",
        isPopular = false,
        defaultBaseUrl = "https://api.fireworks.ai/inference/v1",
        defaultModelName = "accounts/fireworks/models/llama-v3p3-70b-instruct",
        suggestedModels = listOf("accounts/fireworks/models/llama-v3p3-70b-instruct", "accounts/fireworks/models/deepseek-v3"),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        apiKeyHint = "fw_...",
      ),
      AiCatalogProvider(
        id = "cerebras",
        name = "Cerebras",
        shortDescription = "Wafer-scale high-speed Llama & Qwen inference",
        isPopular = false,
        defaultBaseUrl = "https://api.cerebras.ai/v1",
        defaultModelName = "llama-3.3-70b",
        suggestedModels = listOf("llama-3.3-70b", "llama3.1-8b"),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        apiKeyHint = "csk-...",
      ),
      AiCatalogProvider(
        id = "sambanova",
        name = "SambaNova",
        shortDescription = "SambaNova Cloud Llama & DeepSeek endpoints",
        isPopular = false,
        defaultBaseUrl = "https://api.sambanova.ai/v1",
        defaultModelName = "Meta-Llama-3.3-70B-Instruct",
        suggestedModels = listOf("Meta-Llama-3.3-70B-Instruct", "DeepSeek-R1-Distill-Llama-70B"),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
      ),
      AiCatalogProvider(
        id = "siliconflow",
        name = "SiliconFlow",
        shortDescription = "High-throughput Qwen & DeepSeek hosting",
        isPopular = false,
        defaultBaseUrl = "https://api.siliconflow.cn/v1",
        defaultModelName = "Qwen/Qwen2.5-72B-Instruct",
        suggestedModels = listOf("Qwen/Qwen2.5-72B-Instruct", "deepseek-ai/DeepSeek-V3"),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
      ),
      AiCatalogProvider(
        id = "moonshot",
        name = "Moonshot AI",
        shortDescription = "Kimi long-context chat models",
        isPopular = false,
        defaultBaseUrl = "https://api.moonshot.cn/v1",
        defaultModelName = "moonshot-v1-8k",
        suggestedModels = listOf("moonshot-v1-8k", "moonshot-v1-32k"),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
      ),
      AiCatalogProvider(
        id = "dashscope",
        name = "Alibaba Qwen",
        shortDescription = "Qwen Plus & Max via DashScope OpenAI mode",
        isPopular = false,
        defaultBaseUrl = "https://dashscope-intl.aliyuncs.com/compatible-mode/v1",
        defaultModelName = "qwen-plus",
        suggestedModels = listOf("qwen-plus", "qwen-turbo", "qwen-max"),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
      ),
      AiCatalogProvider(
        id = "novita",
        name = "Novita AI",
        shortDescription = "Serverless LLM API for Llama & DeepSeek",
        isPopular = false,
        defaultBaseUrl = "https://api.novita.ai/v3/openai",
        defaultModelName = "meta-llama/llama-3.3-70b-instruct",
        suggestedModels = listOf("meta-llama/llama-3.3-70b-instruct", "deepseek/deepseek_v3"),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
      ),
    )

  val popularProviders: List<AiCatalogProvider>
    get() = allProviders.filter { it.isPopular }

  fun findProviderById(providerId: String?): AiCatalogProvider? {
    val clean = providerId?.trim()?.lowercase().orEmpty()
    if (clean.isEmpty()) return null
    return allProviders.firstOrNull { it.id.equals(clean, ignoreCase = true) }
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

  private fun isLoopbackHost(host: String): Boolean =
    host.equals("localhost", ignoreCase = true) ||
      host == "127.0.0.1" ||
      host == "10.0.2.2" ||
      host == "::1"

  private fun isLocalOrPrivateHost(host: String): Boolean {
    if (isLoopbackHost(host)) return true
    if (host.startsWith("192.168.") || host.startsWith("10.")) return true
    if (host.startsWith("172.")) {
      val second = host.split('.').getOrNull(1)?.toIntOrNull()
      if (second != null && second in 16..31) return true
    }
    return host.endsWith(".local", ignoreCase = true)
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
            providerName = "Anthropic Claude",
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

      lower.startsWith("command-") ->
        Result.success(
          DirectProviderSpec(
            providerName = "Cohere",
            baseUrl = "https://api.cohere.com/v2",
            protocol = AiProtocol.COHERE_CHAT,
          )
        )

      lower.startsWith("deepseek-") ->
        Result.success(
          DirectProviderSpec(
            providerName = "DeepSeek",
            baseUrl = "https://api.deepseek.com/v1",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
          )
        )

      lower.startsWith("grok-") ->
        Result.success(
          DirectProviderSpec(
            providerName = "xAI Grok",
            baseUrl = "https://api.x.ai/v1",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
          )
        )

      lower.startsWith("mistral-") || lower.startsWith("codestral-") ->
        Result.success(
          DirectProviderSpec(
            providerName = "Mistral",
            baseUrl = "https://api.mistral.ai/v1",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
          )
        )

      lower == "sonar" || lower.startsWith("sonar-") ->
        Result.success(
          DirectProviderSpec(
            providerName = "Perplexity",
            baseUrl = "https://api.perplexity.ai",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
          )
        )

      else ->
        Result.failure(
          UnsupportedDirectApiModelException(
            "Select a provider from Connect or enter a model prefix supported by a built-in provider, or use Add Manually."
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
          Regex("\\b(sk-ant-[A-Za-z0-9_\\-]{8,}|sk-[A-Za-z0-9_\\-]{8,}|AIza[0-9A-Za-z_\\-]{12,}|gsk_[A-Za-z0-9_\\-]{8,}|hf_[A-Za-z0-9_\\-]{8,}|nvapi-[A-Za-z0-9_\\-]{8,}|pplx-[A-Za-z0-9_\\-]{8,}|xai-[A-Za-z0-9_\\-]{8,}|ghp_[A-Za-z0-9_\\-]{8,}|github_pat_[A-Za-z0-9_\\-]{8,})\\b"),
          "[REDACTED]",
        )
        .replace(
          Regex("(?i)(x-api-key|x-goog-api-key|authorization|api_key|key)\\s*[:=]\\s*[^\\s,;\"']+"),
          "$1=[REDACTED]",
        )
    return sanitized.trim().ifBlank { "Request failed" }
  }
}
