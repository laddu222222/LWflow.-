package com.example.data.remote.ai

import com.example.data.security.AndroidKeystoreVault
import com.example.domain.model.AiAuthScheme
import com.example.domain.model.AiCapability
import com.example.domain.model.AiProtocol
import com.example.domain.model.AiProviderCategory
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

data class DirectProviderSpec(
  val providerId: String,
  val providerName: String,
  val baseUrl: String,
  val protocol: AiProtocol,
  val authScheme: AiAuthScheme = AiProtocol.defaultAuthSchemeFor(protocol),
)

data class AiCatalogModel(
  val id: String,
  val displayName: String = id,
  val capabilities: Set<AiCapability>,
  val isFromLiveDiscovery: Boolean = false,
)

data class AiCatalogProvider(
  val id: String,
  val name: String,
  val companyGroup: String = name,
  val category: AiProviderCategory,
  val shortDescription: String,
  val isPopular: Boolean,
  val defaultBaseUrl: String,
  val defaultModelName: String,
  val verifiedModels: List<AiCatalogModel>,
  val protocol: AiProtocol,
  val authScheme: AiAuthScheme = AiProtocol.defaultAuthSchemeFor(protocol),
  val supportsDynamicDiscovery: Boolean = false,
  val modelsEndpointPath: String = "/models",
  val requiresApiKey: Boolean = true,
  val allowCustomBaseUrl: Boolean = false,
  val apiKeyLabel: String = "API Key",
  val apiKeyHint: String = "Paste your API key",
  val authSetupNote: String = "",
  val defaultHeaders: Map<String, String> = emptyMap(),
) {
  val suggestedModels: List<String>
    get() = verifiedModels.map { it.id }

  val capabilities: Set<AiCapability>
    get() = verifiedModels.flatMap { it.capabilities }.toSet().ifEmpty { setOf(AiCapability.CHAT) }
}

class UnsupportedDirectApiModelException(message: String) : IllegalArgumentException(message)

class InvalidEndpointUrlException(message: String) : IllegalArgumentException(message)

object AiProviderRegistry {
  val categories: List<AiProviderCategory> = AiProviderCategory.entries

  private fun m(
    id: String,
    vararg caps: AiCapability,
    label: String = id,
  ) = AiCatalogModel(id = id, displayName = label, capabilities = caps.toSet())

  val allProviders: List<AiCatalogProvider> =
    listOf(
      // ==================== 1. GENERAL AI & CHAT (12) ====================
      AiCatalogProvider(
        id = "gemini",
        name = "Google Gemini",
        companyGroup = "Google",
        category = AiProviderCategory.GENERAL_CHAT,
        shortDescription = "Gemini 2.5 Pro/Flash, Imagen & Veo via Google API",
        isPopular = true,
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
        defaultModelName = "gemini-2.5-flash",
        verifiedModels =
          listOf(
            m("gemini-2.5-flash", AiCapability.CHAT, AiCapability.CODING, AiCapability.VISION),
            m("gemini-2.5-pro", AiCapability.CHAT, AiCapability.CODING, AiCapability.VISION),
            m("gemini-2.5-flash-lite", AiCapability.CHAT, AiCapability.VISION),
            m("gemini-2.0-flash", AiCapability.CHAT, AiCapability.VISION),
            m("imagen-3.0-generate-002", AiCapability.IMAGE),
            m("veo-2.0-generate-001", AiCapability.VIDEO),
            m("text-embedding-004", AiCapability.EMBEDDING),
          ),
        protocol = AiProtocol.GOOGLE_GEMINI,
        authScheme = AiAuthScheme.X_GOOG_API_KEY,
        supportsDynamicDiscovery = true,
        modelsEndpointPath = "/models?pageSize=100",
        apiKeyLabel = "Gemini API Key",
        apiKeyHint = "AIza...",
        authSetupNote = "Authenticates via x-goog-api-key against Google Gemini REST v1beta with dynamic model discovery.",
      ),
      AiCatalogProvider(
        id = "google_ai_studio",
        name = "Google AI Studio",
        companyGroup = "Google",
        category = AiProviderCategory.GENERAL_CHAT,
        shortDescription = "Google AI Studio Developer API for Gemini & Gemma 3",
        isPopular = false,
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
        defaultModelName = "gemini-2.5-flash",
        verifiedModels =
          listOf(
            m("gemini-2.5-flash", AiCapability.CHAT, AiCapability.CODING, AiCapability.VISION),
            m("gemini-2.5-pro", AiCapability.CHAT, AiCapability.CODING, AiCapability.VISION),
            m("gemma-3-27b-it", AiCapability.CHAT, AiCapability.CODING),
            m("gemma-3-12b-it", AiCapability.CHAT),
            m("gemini-2.0-flash-preview-image-generation", AiCapability.IMAGE),
            m("veo-2.0-generate-001", AiCapability.VIDEO),
            m("text-embedding-004", AiCapability.EMBEDDING),
          ),
        protocol = AiProtocol.GOOGLE_AI_STUDIO,
        authScheme = AiAuthScheme.X_GOOG_API_KEY,
        supportsDynamicDiscovery = true,
        modelsEndpointPath = "/models?pageSize=100",
        apiKeyLabel = "Google AI Studio API Key",
        apiKeyHint = "AIza...",
        authSetupNote = "Separate Google AI Studio Developer API profile supporting Gemini, Gemma 3 open weights, and live model discovery.",
      ),
      AiCatalogProvider(
        id = "openai",
        name = "OpenAI",
        companyGroup = "OpenAI",
        category = AiProviderCategory.GENERAL_CHAT,
        shortDescription = "GPT-4.1, GPT-4o, o3/o4 reasoning, GPT Image & Embeddings",
        isPopular = true,
        defaultBaseUrl = "https://api.openai.com/v1",
        defaultModelName = "gpt-4o-mini",
        verifiedModels =
          listOf(
            m("gpt-4o-mini", AiCapability.CHAT, AiCapability.CODING, AiCapability.VISION),
            m("gpt-4o", AiCapability.CHAT, AiCapability.CODING, AiCapability.VISION),
            m("gpt-4.1", AiCapability.CHAT, AiCapability.CODING, AiCapability.VISION),
            m("gpt-4.1-mini", AiCapability.CHAT, AiCapability.CODING, AiCapability.VISION),
            m("o3-mini", AiCapability.CHAT, AiCapability.CODING),
            m("o4-mini", AiCapability.CHAT, AiCapability.CODING, AiCapability.VISION),
            m("gpt-image-1", AiCapability.IMAGE),
            m("gpt-4o-mini-tts", AiCapability.AUDIO),
            m("gpt-4o-transcribe", AiCapability.AUDIO),
            m("text-embedding-3-large", AiCapability.EMBEDDING),
            m("text-embedding-3-small", AiCapability.EMBEDDING),
          ),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        authScheme = AiAuthScheme.BEARER,
        supportsDynamicDiscovery = true,
        apiKeyLabel = "OpenAI API Key",
        apiKeyHint = "sk-...",
      ),
      AiCatalogProvider(
        id = "anthropic",
        name = "Anthropic Claude",
        companyGroup = "Anthropic",
        category = AiProviderCategory.GENERAL_CHAT,
        shortDescription = "Claude Sonnet 4, Opus 4 & Haiku via Messages API",
        isPopular = true,
        defaultBaseUrl = "https://api.anthropic.com/v1",
        defaultModelName = "claude-sonnet-4-20250514",
        verifiedModels =
          listOf(
            m("claude-sonnet-4-20250514", AiCapability.CHAT, AiCapability.CODING, AiCapability.VISION),
            m("claude-opus-4-20250514", AiCapability.CHAT, AiCapability.CODING, AiCapability.VISION),
            m("claude-3-7-sonnet-20250219", AiCapability.CHAT, AiCapability.CODING, AiCapability.VISION),
            m("claude-3-5-haiku-20241022", AiCapability.CHAT, AiCapability.CODING),
          ),
        protocol = AiProtocol.ANTHROPIC_MESSAGES,
        authScheme = AiAuthScheme.X_API_KEY,
        supportsDynamicDiscovery = true,
        apiKeyLabel = "Anthropic API Key",
        apiKeyHint = "sk-ant-...",
        authSetupNote = "Authenticates via x-api-key and anthropic-version 2023-06-01.",
      ),
      AiCatalogProvider(
        id = "groq",
        name = "Groq",
        companyGroup = "Groq",
        category = AiProviderCategory.GENERAL_CHAT,
        shortDescription = "Ultra-fast LPU inference for Llama 4, QwQ & Whisper",
        isPopular = true,
        defaultBaseUrl = "https://api.groq.com/openai/v1",
        defaultModelName = "llama-3.3-70b-versatile",
        verifiedModels =
          listOf(
            m("llama-3.3-70b-versatile", AiCapability.CHAT, AiCapability.CODING),
            m("llama-3.1-8b-instant", AiCapability.CHAT),
            m("meta-llama/llama-4-scout-17b-16e-instruct", AiCapability.CHAT, AiCapability.VISION),
            m("qwen-qwq-32b", AiCapability.CHAT, AiCapability.CODING),
            m("whisper-large-v3-turbo", AiCapability.AUDIO),
          ),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        supportsDynamicDiscovery = true,
        apiKeyLabel = "Groq API Key",
        apiKeyHint = "gsk_...",
      ),
      AiCatalogProvider(
        id = "openrouter",
        name = "OpenRouter",
        companyGroup = "OpenRouter",
        category = AiProviderCategory.GENERAL_CHAT,
        shortDescription = "Unified routing across verified frontier & open models",
        isPopular = true,
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        defaultModelName = "openai/gpt-4o-mini",
        verifiedModels =
          listOf(
            m("openai/gpt-4o-mini", AiCapability.CHAT, AiCapability.VISION),
            m("anthropic/claude-sonnet-4", AiCapability.CHAT, AiCapability.CODING, AiCapability.VISION),
            m("google/gemini-2.5-flash", AiCapability.CHAT, AiCapability.CODING, AiCapability.VISION),
            m("deepseek/deepseek-chat-v3-0324", AiCapability.CHAT, AiCapability.CODING),
          ),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        supportsDynamicDiscovery = true,
        apiKeyLabel = "OpenRouter API Key",
        apiKeyHint = "sk-or-v1-...",
        defaultHeaders = mapOf("HTTP-Referer" to "https://lwflow.app", "X-Title" to "LWflow"),
      ),
      AiCatalogProvider(
        id = "mistral",
        name = "Mistral",
        companyGroup = "Mistral AI",
        category = AiProviderCategory.GENERAL_CHAT,
        shortDescription = "Mistral Large, Codestral, Pixtral & Mistral Embed",
        isPopular = true,
        defaultBaseUrl = "https://api.mistral.ai/v1",
        defaultModelName = "mistral-small-latest",
        verifiedModels =
          listOf(
            m("mistral-small-latest", AiCapability.CHAT, AiCapability.VISION),
            m("mistral-large-latest", AiCapability.CHAT, AiCapability.CODING),
            m("codestral-latest", AiCapability.CODING, AiCapability.CHAT),
            m("pixtral-large-latest", AiCapability.VISION, AiCapability.CHAT),
            m("mistral-embed", AiCapability.EMBEDDING),
          ),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        supportsDynamicDiscovery = true,
        apiKeyLabel = "Mistral API Key",
        apiKeyHint = "Paste your Mistral key",
      ),
      AiCatalogProvider(
        id = "ollama",
        name = "Ollama",
        companyGroup = "Ollama",
        category = AiProviderCategory.GENERAL_CHAT,
        shortDescription = "Local or self-hosted models via Ollama",
        isPopular = true,
        defaultBaseUrl = "http://10.0.2.2:11434/v1",
        defaultModelName = "llama3.2",
        verifiedModels =
          listOf(
            m("llama3.2", AiCapability.CHAT),
            m("qwen2.5:7b", AiCapability.CHAT),
            m("qwen2.5-coder:7b", AiCapability.CODING, AiCapability.CHAT),
            m("deepseek-r1:8b", AiCapability.CHAT, AiCapability.CODING),
            m("nomic-embed-text", AiCapability.EMBEDDING),
          ),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        authScheme = AiAuthScheme.NONE,
        supportsDynamicDiscovery = true,
        requiresApiKey = false,
        allowCustomBaseUrl = true,
        apiKeyLabel = "API Key (Optional)",
        apiKeyHint = "Leave blank for local Ollama",
        authSetupNote = "Emulator localhost maps to http://10.0.2.2:11434/v1. Supports live /v1/models discovery.",
      ),
      AiCatalogProvider(
        id = "xai",
        name = "xAI Grok",
        companyGroup = "xAI",
        category = AiProviderCategory.GENERAL_CHAT,
        shortDescription = "Grok 3, Grok 3 Mini & Aurora image generation",
        isPopular = true,
        defaultBaseUrl = "https://api.x.ai/v1",
        defaultModelName = "grok-3-mini",
        verifiedModels =
          listOf(
            m("grok-3-mini", AiCapability.CHAT, AiCapability.CODING),
            m("grok-3", AiCapability.CHAT, AiCapability.CODING),
            m("grok-2-vision-1212", AiCapability.VISION, AiCapability.CHAT),
            m("grok-2-image-1212", AiCapability.IMAGE),
          ),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        supportsDynamicDiscovery = true,
        apiKeyLabel = "xAI API Key",
        apiKeyHint = "xai-...",
      ),
      AiCatalogProvider(
        id = "perplexity",
        name = "Perplexity",
        companyGroup = "Perplexity",
        category = AiProviderCategory.GENERAL_CHAT,
        shortDescription = "Sonar real-time search & deep research models",
        isPopular = true,
        defaultBaseUrl = "https://api.perplexity.ai",
        defaultModelName = "sonar",
        verifiedModels =
          listOf(
            m("sonar", AiCapability.CHAT),
            m("sonar-pro", AiCapability.CHAT),
            m("sonar-reasoning", AiCapability.CHAT, AiCapability.CODING),
            m("sonar-reasoning-pro", AiCapability.CHAT, AiCapability.CODING),
            m("sonar-deep-research", AiCapability.CHAT),
          ),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        supportsDynamicDiscovery = false,
        apiKeyLabel = "Perplexity API Key",
        apiKeyHint = "pplx-...",
      ),
      AiCatalogProvider(
        id = "together",
        name = "Together AI",
        companyGroup = "Together AI",
        category = AiProviderCategory.GENERAL_CHAT,
        shortDescription = "Serverless open chat, coding & FLUX image models",
        isPopular = false,
        defaultBaseUrl = "https://api.together.xyz/v1",
        defaultModelName = "meta-llama/Llama-3.3-70B-Instruct-Turbo",
        verifiedModels =
          listOf(
            m("meta-llama/Llama-3.3-70B-Instruct-Turbo", AiCapability.CHAT, AiCapability.CODING),
            m("Qwen/Qwen2.5-72B-Instruct-Turbo", AiCapability.CHAT, AiCapability.CODING),
            m("deepseek-ai/DeepSeek-V3", AiCapability.CHAT, AiCapability.CODING),
            m("black-forest-labs/FLUX.1-schnell-Free", AiCapability.IMAGE),
          ),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        supportsDynamicDiscovery = true,
        apiKeyHint = "Paste your Together API key",
      ),
      AiCatalogProvider(
        id = "fireworks",
        name = "Fireworks AI",
        companyGroup = "Fireworks AI",
        category = AiProviderCategory.GENERAL_CHAT,
        shortDescription = "Low-latency production Llama, Qwen & DeepSeek hosting",
        isPopular = false,
        defaultBaseUrl = "https://api.fireworks.ai/inference/v1",
        defaultModelName = "accounts/fireworks/models/llama-v3p3-70b-instruct",
        verifiedModels =
          listOf(
            m("accounts/fireworks/models/llama-v3p3-70b-instruct", AiCapability.CHAT, AiCapability.CODING),
            m("accounts/fireworks/models/deepseek-v3", AiCapability.CHAT, AiCapability.CODING),
            m("accounts/fireworks/models/qwen3-235b-a22b", AiCapability.CHAT, AiCapability.CODING),
          ),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        supportsDynamicDiscovery = true,
        apiKeyHint = "fw_...",
      ),

      // ==================== 2. AI CODING (6) ====================
      AiCatalogProvider(
        id = "github_copilot",
        name = "GitHub Copilot",
        companyGroup = "GitHub",
        category = AiProviderCategory.AI_CODING,
        shortDescription = "GitHub Models & Copilot enterprise coding inference",
        isPopular = true,
        defaultBaseUrl = "https://models.inference.ai.azure.com",
        defaultModelName = "gpt-4o",
        verifiedModels =
          listOf(
            m("gpt-4o", AiCapability.CODING, AiCapability.CHAT, AiCapability.VISION),
            m("gpt-4o-mini", AiCapability.CODING, AiCapability.CHAT),
            m("o3-mini", AiCapability.CODING, AiCapability.CHAT),
            m("Meta-Llama-3.1-405B-Instruct", AiCapability.CODING, AiCapability.CHAT),
          ),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        supportsDynamicDiscovery = true,
        allowCustomBaseUrl = true,
        apiKeyLabel = "GitHub Token (PAT / Copilot)",
        apiKeyHint = "github_pat_... or ghp_...",
        authSetupNote = "Use a GitHub token with Models access or set a custom enterprise Copilot endpoint.",
      ),
      AiCatalogProvider(
        id = "deepseek",
        name = "DeepSeek",
        companyGroup = "DeepSeek",
        category = AiProviderCategory.AI_CODING,
        shortDescription = "DeepSeek-V3 chat & DeepSeek-R1 coding reasoner",
        isPopular = true,
        defaultBaseUrl = "https://api.deepseek.com/v1",
        defaultModelName = "deepseek-chat",
        verifiedModels =
          listOf(
            m("deepseek-chat", AiCapability.CODING, AiCapability.CHAT),
            m("deepseek-reasoner", AiCapability.CODING, AiCapability.CHAT),
          ),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        supportsDynamicDiscovery = true,
        apiKeyLabel = "DeepSeek API Key",
        apiKeyHint = "sk-...",
      ),
      AiCatalogProvider(
        id = "dashscope",
        name = "Alibaba Qwen",
        companyGroup = "Alibaba Cloud",
        category = AiProviderCategory.AI_CODING,
        shortDescription = "Qwen Coder Plus, Qwen Max & QwQ via DashScope",
        isPopular = false,
        defaultBaseUrl = "https://dashscope-intl.aliyuncs.com/compatible-mode/v1",
        defaultModelName = "qwen-coder-plus",
        verifiedModels =
          listOf(
            m("qwen-coder-plus", AiCapability.CODING, AiCapability.CHAT),
            m("qwen-plus", AiCapability.CHAT, AiCapability.CODING),
            m("qwen-max", AiCapability.CHAT, AiCapability.CODING),
            m("qwq-plus", AiCapability.CODING, AiCapability.CHAT),
          ),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        supportsDynamicDiscovery = true,
        apiKeyHint = "sk-...",
      ),
      AiCatalogProvider(
        id = "moonshot",
        name = "Moonshot AI",
        companyGroup = "Moonshot AI",
        category = AiProviderCategory.AI_CODING,
        shortDescription = "Kimi K2 agentic coding & long-context models",
        isPopular = false,
        defaultBaseUrl = "https://api.moonshot.ai/v1",
        defaultModelName = "kimi-k2-0711-preview",
        verifiedModels =
          listOf(
            m("kimi-k2-0711-preview", AiCapability.CODING, AiCapability.CHAT),
            m("moonshot-v1-8k", AiCapability.CHAT),
            m("moonshot-v1-32k", AiCapability.CHAT, AiCapability.CODING),
            m("moonshot-v1-128k", AiCapability.CHAT, AiCapability.CODING),
          ),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        supportsDynamicDiscovery = true,
        allowCustomBaseUrl = true,
        apiKeyHint = "sk-...",
      ),
      AiCatalogProvider(
        id = "zhipu",
        name = "Zhipu AI (GLM)",
        companyGroup = "Zhipu AI",
        category = AiProviderCategory.AI_CODING,
        shortDescription = "CodeGeeX-4 & GLM-4 Plus coding & embedding models",
        isPopular = false,
        defaultBaseUrl = "https://open.bigmodel.cn/api/paas/v4",
        defaultModelName = "glm-4-plus",
        verifiedModels =
          listOf(
            m("glm-4-plus", AiCapability.CODING, AiCapability.CHAT),
            m("codegeex-4", AiCapability.CODING),
            m("glm-4-air", AiCapability.CHAT),
            m("embedding-3", AiCapability.EMBEDDING),
          ),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        supportsDynamicDiscovery = false,
        apiKeyLabel = "Zhipu API Key",
      ),
      AiCatalogProvider(
        id = "minimax",
        name = "MiniMax",
        companyGroup = "MiniMax",
        category = AiProviderCategory.AI_CODING,
        shortDescription = "MiniMax-Text-01 high-context coding & reasoning",
        isPopular = false,
        defaultBaseUrl = "https://api.minimaxi.chat/v1",
        defaultModelName = "MiniMax-Text-01",
        verifiedModels =
          listOf(
            m("MiniMax-Text-01", AiCapability.CODING, AiCapability.CHAT),
            m("abab6.5s-chat", AiCapability.CHAT),
          ),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        supportsDynamicDiscovery = false,
        apiKeyLabel = "MiniMax API Key",
      ),

      // ==================== 3. IMAGE GENERATION (5) ====================
      AiCatalogProvider(
        id = "bfl",
        name = "Black Forest Labs",
        companyGroup = "Black Forest Labs",
        category = AiProviderCategory.IMAGE_GENERATION,
        shortDescription = "FLUX.1.1 Pro, Ultra, Dev & Kontext image models",
        isPopular = false,
        defaultBaseUrl = "https://api.bfl.ai/v1",
        defaultModelName = "flux-pro-1.1",
        verifiedModels =
          listOf(
            m("flux-pro-1.1", AiCapability.IMAGE),
            m("flux-pro-1.1-ultra", AiCapability.IMAGE),
            m("flux-kontext-pro", AiCapability.IMAGE),
            m("flux-dev", AiCapability.IMAGE),
          ),
        protocol = AiProtocol.BFL_FLUX,
        authScheme = AiAuthScheme.X_KEY,
        supportsDynamicDiscovery = false,
        apiKeyLabel = "BFL API Key",
        authSetupNote = "Authenticates via x-key header against Black Forest Labs async image endpoints.",
      ),
      AiCatalogProvider(
        id = "stability",
        name = "Stability AI",
        companyGroup = "Stability AI",
        category = AiProviderCategory.IMAGE_GENERATION,
        shortDescription = "Stable Image Ultra, Core & SD3.5 via v2beta REST",
        isPopular = false,
        defaultBaseUrl = "https://api.stability.ai/v2beta",
        defaultModelName = "stable-image-core",
        verifiedModels =
          listOf(
            m("stable-image-ultra", AiCapability.IMAGE),
            m("stable-image-core", AiCapability.IMAGE),
            m("sd3.5-large", AiCapability.IMAGE),
            m("sd3.5-medium", AiCapability.IMAGE),
          ),
        protocol = AiProtocol.STABILITY_AI,
        authScheme = AiAuthScheme.BEARER,
        supportsDynamicDiscovery = false,
        apiKeyLabel = "Stability API Key",
        apiKeyHint = "sk-...",
      ),
      AiCatalogProvider(
        id = "ideogram",
        name = "Ideogram",
        companyGroup = "Ideogram",
        category = AiProviderCategory.IMAGE_GENERATION,
        shortDescription = "Ideogram 3.0 & 2.0 typography-accurate image API",
        isPopular = false,
        defaultBaseUrl = "https://api.ideogram.ai/v1",
        defaultModelName = "V_3",
        verifiedModels =
          listOf(
            m("V_3", AiCapability.IMAGE, label = "Ideogram 3.0 (V_3)"),
            m("V_2", AiCapability.IMAGE, label = "Ideogram 2.0 (V_2)"),
            m("V_2_TURBO", AiCapability.IMAGE, label = "Ideogram 2.0 Turbo"),
          ),
        protocol = AiProtocol.IDEOGRAM,
        authScheme = AiAuthScheme.API_KEY_HEADER,
        supportsDynamicDiscovery = false,
        apiKeyLabel = "Ideogram API Key",
        authSetupNote = "Authenticates via Api-Key header.",
      ),
      AiCatalogProvider(
        id = "recraft",
        name = "Recraft",
        companyGroup = "Recraft",
        category = AiProviderCategory.IMAGE_GENERATION,
        shortDescription = "Recraft V3 vector/raster design & brand asset API",
        isPopular = false,
        defaultBaseUrl = "https://external.api.recraft.ai/v1",
        defaultModelName = "recraftv3",
        verifiedModels =
          listOf(
            m("recraftv3", AiCapability.IMAGE),
            m("recraftv2", AiCapability.IMAGE),
          ),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        authScheme = AiAuthScheme.BEARER,
        supportsDynamicDiscovery = false,
        apiKeyLabel = "Recraft API Token",
      ),
      AiCatalogProvider(
        id = "fal",
        name = "fal.ai",
        companyGroup = "fal.ai",
        category = AiProviderCategory.IMAGE_GENERATION,
        shortDescription = "Fast serverless FLUX image & Kling video endpoints",
        isPopular = false,
        defaultBaseUrl = "https://fal.run",
        defaultModelName = "fal-ai/flux/schnell",
        verifiedModels =
          listOf(
            m("fal-ai/flux/schnell", AiCapability.IMAGE),
            m("fal-ai/flux-pro/v1.1", AiCapability.IMAGE),
            m("fal-ai/recraft-v3", AiCapability.IMAGE),
            m("fal-ai/kling-video/v1.6/pro/text-to-video", AiCapability.VIDEO),
          ),
        protocol = AiProtocol.FAL_AI,
        authScheme = AiAuthScheme.KEY_PREFIX,
        supportsDynamicDiscovery = false,
        apiKeyLabel = "fal.ai API Key",
        authSetupNote = "Authenticates via Authorization: Key <token>.",
      ),

      // ==================== 4. VIDEO GENERATION (4) ====================
      AiCatalogProvider(
        id = "runway",
        name = "Runway",
        companyGroup = "Runway",
        category = AiProviderCategory.VIDEO_GENERATION,
        shortDescription = "Gen-4 Turbo & Gen-3 Alpha video synthesis API",
        isPopular = false,
        defaultBaseUrl = "https://api.dev.runwayml.com/v1",
        defaultModelName = "gen4_turbo",
        verifiedModels =
          listOf(
            m("gen4_turbo", AiCapability.VIDEO),
            m("gen3a_turbo", AiCapability.VIDEO),
          ),
        protocol = AiProtocol.RUNWAY,
        authScheme = AiAuthScheme.BEARER,
        supportsDynamicDiscovery = false,
        apiKeyLabel = "Runway API Secret",
        apiKeyHint = "key_...",
        defaultHeaders = mapOf("X-Runway-Version" to "2024-11-06"),
      ),
      AiCatalogProvider(
        id = "luma",
        name = "Luma AI",
        companyGroup = "Luma Labs",
        category = AiProviderCategory.VIDEO_GENERATION,
        shortDescription = "Dream Machine Ray 2 & Photon image/video API",
        isPopular = false,
        defaultBaseUrl = "https://api.lumalabs.ai/dream-machine/v1",
        defaultModelName = "ray-2",
        verifiedModels =
          listOf(
            m("ray-2", AiCapability.VIDEO),
            m("ray-flash-2", AiCapability.VIDEO),
            m("photon-1", AiCapability.IMAGE),
          ),
        protocol = AiProtocol.LUMA,
        authScheme = AiAuthScheme.BEARER,
        supportsDynamicDiscovery = false,
        apiKeyLabel = "Luma API Key",
        apiKeyHint = "luma-...",
      ),
      AiCatalogProvider(
        id = "kling",
        name = "Kling AI",
        companyGroup = "Kling AI",
        category = AiProviderCategory.VIDEO_GENERATION,
        shortDescription = "Kling v2 & v1.6 cinematic text/image-to-video API",
        isPopular = false,
        defaultBaseUrl = "https://api.klingai.com/v1",
        defaultModelName = "kling-v2-master",
        verifiedModels =
          listOf(
            m("kling-v2-master", AiCapability.VIDEO),
            m("kling-v1-6", AiCapability.VIDEO),
            m("kling-v1-5", AiCapability.IMAGE, AiCapability.VIDEO),
          ),
        protocol = AiProtocol.KLING,
        authScheme = AiAuthScheme.BEARER,
        supportsDynamicDiscovery = false,
        apiKeyLabel = "Kling API Token",
      ),
      AiCatalogProvider(
        id = "replicate",
        name = "Replicate",
        companyGroup = "Replicate",
        category = AiProviderCategory.VIDEO_GENERATION,
        shortDescription = "Hosted Veo, Wan, FLUX & open models via Predictions API",
        isPopular = false,
        defaultBaseUrl = "https://api.replicate.com/v1",
        defaultModelName = "google/veo-2",
        verifiedModels =
          listOf(
            m("google/veo-2", AiCapability.VIDEO),
            m("minimax/video-01", AiCapability.VIDEO),
            m("black-forest-labs/flux-1.1-pro", AiCapability.IMAGE),
            m("meta/meta-llama-3-70b-instruct", AiCapability.CHAT),
          ),
        protocol = AiProtocol.REPLICATE,
        authScheme = AiAuthScheme.BEARER,
        supportsDynamicDiscovery = true,
        apiKeyLabel = "Replicate API Token",
        apiKeyHint = "r8_...",
      ),

      // ==================== 5. AUDIO & VOICE (4) ====================
      AiCatalogProvider(
        id = "elevenlabs",
        name = "ElevenLabs",
        companyGroup = "ElevenLabs",
        category = AiProviderCategory.AUDIO_VOICE,
        shortDescription = "Neural TTS, Flash v2.5 & Scribe speech-to-text",
        isPopular = false,
        defaultBaseUrl = "https://api.elevenlabs.io/v1",
        defaultModelName = "eleven_multilingual_v2",
        verifiedModels =
          listOf(
            m("eleven_multilingual_v2", AiCapability.AUDIO),
            m("eleven_flash_v2_5", AiCapability.AUDIO),
            m("eleven_turbo_v2_5", AiCapability.AUDIO),
            m("scribe_v1", AiCapability.AUDIO),
          ),
        protocol = AiProtocol.ELEVENLABS,
        authScheme = AiAuthScheme.XI_API_KEY,
        supportsDynamicDiscovery = true,
        apiKeyLabel = "ElevenLabs API Key",
        apiKeyHint = "xi_...",
        authSetupNote = "Authenticates via xi-api-key header with dynamic /v1/models discovery.",
      ),
      AiCatalogProvider(
        id = "deepgram",
        name = "Deepgram",
        companyGroup = "Deepgram",
        category = AiProviderCategory.AUDIO_VOICE,
        shortDescription = "Nova-3 transcription & Aura-2 real-time voice synthesis",
        isPopular = false,
        defaultBaseUrl = "https://api.deepgram.com/v1",
        defaultModelName = "nova-3",
        verifiedModels =
          listOf(
            m("nova-3", AiCapability.AUDIO),
            m("nova-2", AiCapability.AUDIO),
            m("aura-2-thalia-en", AiCapability.AUDIO),
            m("aura-asteria-en", AiCapability.AUDIO),
          ),
        protocol = AiProtocol.DEEPGRAM,
        authScheme = AiAuthScheme.TOKEN,
        supportsDynamicDiscovery = true,
        apiKeyLabel = "Deepgram API Key",
        authSetupNote = "Authenticates via Authorization: Token <key>.",
      ),
      AiCatalogProvider(
        id = "assemblyai",
        name = "AssemblyAI",
        companyGroup = "AssemblyAI",
        category = AiProviderCategory.AUDIO_VOICE,
        shortDescription = "Universal & Slam-1 audio transcription intelligence",
        isPopular = false,
        defaultBaseUrl = "https://api.assemblyai.com/v2",
        defaultModelName = "universal",
        verifiedModels =
          listOf(
            m("universal", AiCapability.AUDIO),
            m("slam-1", AiCapability.AUDIO),
            m("nano", AiCapability.AUDIO),
          ),
        protocol = AiProtocol.ASSEMBLYAI,
        authScheme = AiAuthScheme.RAW_AUTHORIZATION,
        supportsDynamicDiscovery = false,
        apiKeyLabel = "AssemblyAI API Key",
      ),
      AiCatalogProvider(
        id = "cartesia",
        name = "Cartesia",
        companyGroup = "Cartesia",
        category = AiProviderCategory.AUDIO_VOICE,
        shortDescription = "Sonic 2 ultra-low-latency voice & Ink Whisper STT",
        isPopular = false,
        defaultBaseUrl = "https://api.cartesia.ai",
        defaultModelName = "sonic-2",
        verifiedModels =
          listOf(
            m("sonic-2", AiCapability.AUDIO),
            m("sonic-turbo", AiCapability.AUDIO),
            m("ink-whisper", AiCapability.AUDIO),
          ),
        protocol = AiProtocol.CARTESIA,
        authScheme = AiAuthScheme.X_API_KEY,
        supportsDynamicDiscovery = true,
        modelsEndpointPath = "/voices",
        apiKeyLabel = "Cartesia API Key",
        defaultHeaders = mapOf("Cartesia-Version" to "2024-11-13"),
      ),

      // ==================== 6. EMBEDDINGS & RERANKING (3) ====================
      AiCatalogProvider(
        id = "cohere",
        name = "Cohere",
        companyGroup = "Cohere",
        category = AiProviderCategory.EMBEDDINGS_RERANK,
        shortDescription = "Command A chat, Embed v4 & Rerank v3.5 enterprise API",
        isPopular = true,
        defaultBaseUrl = "https://api.cohere.com/v2",
        defaultModelName = "command-a-03-2025",
        verifiedModels =
          listOf(
            m("command-a-03-2025", AiCapability.CHAT, AiCapability.CODING),
            m("command-r-plus-08-2024", AiCapability.CHAT, AiCapability.CODING),
            m("embed-v4.0", AiCapability.EMBEDDING),
            m("embed-english-v3.0", AiCapability.EMBEDDING),
            m("rerank-v3.5", AiCapability.RERANK),
          ),
        protocol = AiProtocol.COHERE_CHAT,
        authScheme = AiAuthScheme.BEARER,
        supportsDynamicDiscovery = true,
        modelsEndpointPath = "/models",
        apiKeyLabel = "Cohere API Key",
        apiKeyHint = "Paste your Cohere key",
      ),
      AiCatalogProvider(
        id = "voyage",
        name = "Voyage AI",
        companyGroup = "Voyage AI",
        category = AiProviderCategory.EMBEDDINGS_RERANK,
        shortDescription = "Voyage 3.5 / Code 3 semantic embeddings & Rerank 2",
        isPopular = false,
        defaultBaseUrl = "https://api.voyageai.com/v1",
        defaultModelName = "voyage-3.5",
        verifiedModels =
          listOf(
            m("voyage-3.5", AiCapability.EMBEDDING),
            m("voyage-3-large", AiCapability.EMBEDDING),
            m("voyage-code-3", AiCapability.EMBEDDING, AiCapability.CODING),
            m("rerank-2", AiCapability.RERANK),
          ),
        protocol = AiProtocol.VOYAGE_AI,
        authScheme = AiAuthScheme.BEARER,
        supportsDynamicDiscovery = false,
        apiKeyLabel = "Voyage API Key",
        apiKeyHint = "pa-...",
      ),
      AiCatalogProvider(
        id = "jina",
        name = "Jina AI",
        companyGroup = "Jina AI",
        category = AiProviderCategory.EMBEDDINGS_RERANK,
        shortDescription = "Multilingual Embeddings v3, CLIP v2 & Reranker v2",
        isPopular = false,
        defaultBaseUrl = "https://api.jina.ai/v1",
        defaultModelName = "jina-embeddings-v3",
        verifiedModels =
          listOf(
            m("jina-embeddings-v3", AiCapability.EMBEDDING),
            m("jina-clip-v2", AiCapability.EMBEDDING, AiCapability.VISION),
            m("jina-reranker-v2-base-multilingual", AiCapability.RERANK),
          ),
        protocol = AiProtocol.JINA_AI,
        authScheme = AiAuthScheme.BEARER,
        supportsDynamicDiscovery = false,
        apiKeyLabel = "Jina API Key",
        apiKeyHint = "jina_...",
      ),

      // ==================== 7. SPECIALIZED AI (6) ====================
      AiCatalogProvider(
        id = "huggingface",
        name = "Hugging Face",
        companyGroup = "Hugging Face",
        category = AiProviderCategory.SPECIALIZED_AI,
        shortDescription = "Open weights via HF Inference Providers Router",
        isPopular = true,
        defaultBaseUrl = "https://router.huggingface.co/v1",
        defaultModelName = "Qwen/Qwen2.5-72B-Instruct",
        verifiedModels =
          listOf(
            m("Qwen/Qwen2.5-72B-Instruct", AiCapability.CHAT, AiCapability.CODING),
            m("meta-llama/Llama-3.3-70B-Instruct", AiCapability.CHAT, AiCapability.CODING),
            m("deepseek-ai/DeepSeek-R1", AiCapability.CHAT, AiCapability.CODING),
          ),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        supportsDynamicDiscovery = true,
        apiKeyLabel = "Hugging Face Token",
        apiKeyHint = "hf_...",
      ),
      AiCatalogProvider(
        id = "nvidia",
        name = "NVIDIA",
        companyGroup = "NVIDIA",
        category = AiProviderCategory.SPECIALIZED_AI,
        shortDescription = "NVIDIA NIM endpoints for Nemotron, Llama & DeepSeek",
        isPopular = true,
        defaultBaseUrl = "https://integrate.api.nvidia.com/v1",
        defaultModelName = "meta/llama-3.1-70b-instruct",
        verifiedModels =
          listOf(
            m("meta/llama-3.1-70b-instruct", AiCapability.CHAT, AiCapability.CODING),
            m("nvidia/llama-3.1-nemotron-70b-instruct", AiCapability.CHAT),
            m("deepseek-ai/deepseek-r1", AiCapability.CHAT, AiCapability.CODING),
          ),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        supportsDynamicDiscovery = true,
        apiKeyLabel = "NVIDIA NIM Key",
        apiKeyHint = "nvapi-...",
      ),
      AiCatalogProvider(
        id = "cerebras",
        name = "Cerebras",
        companyGroup = "Cerebras",
        category = AiProviderCategory.SPECIALIZED_AI,
        shortDescription = "Wafer-scale high-speed Llama & Qwen inference",
        isPopular = false,
        defaultBaseUrl = "https://api.cerebras.ai/v1",
        defaultModelName = "llama-3.3-70b",
        verifiedModels =
          listOf(
            m("llama-3.3-70b", AiCapability.CHAT, AiCapability.CODING),
            m("llama3.1-8b", AiCapability.CHAT),
            m("qwen-3-32b", AiCapability.CHAT, AiCapability.CODING),
          ),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        supportsDynamicDiscovery = true,
        apiKeyHint = "csk-...",
      ),
      AiCatalogProvider(
        id = "sambanova",
        name = "SambaNova",
        companyGroup = "SambaNova",
        category = AiProviderCategory.SPECIALIZED_AI,
        shortDescription = "RDU-accelerated Llama & DeepSeek R1 enterprise endpoints",
        isPopular = false,
        defaultBaseUrl = "https://api.sambanova.ai/v1",
        defaultModelName = "Meta-Llama-3.3-70B-Instruct",
        verifiedModels =
          listOf(
            m("Meta-Llama-3.3-70B-Instruct", AiCapability.CHAT, AiCapability.CODING),
            m("DeepSeek-R1-Distill-Llama-70B", AiCapability.CHAT, AiCapability.CODING),
          ),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        supportsDynamicDiscovery = true,
      ),
      AiCatalogProvider(
        id = "siliconflow",
        name = "SiliconFlow",
        companyGroup = "SiliconFlow",
        category = AiProviderCategory.SPECIALIZED_AI,
        shortDescription = "High-throughput Qwen, DeepSeek & BGE embeddings",
        isPopular = false,
        defaultBaseUrl = "https://api.siliconflow.cn/v1",
        defaultModelName = "Qwen/Qwen2.5-72B-Instruct",
        verifiedModels =
          listOf(
            m("Qwen/Qwen2.5-72B-Instruct", AiCapability.CHAT, AiCapability.CODING),
            m("deepseek-ai/DeepSeek-V3", AiCapability.CHAT, AiCapability.CODING),
            m("BAAI/bge-m3", AiCapability.EMBEDDING),
          ),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        supportsDynamicDiscovery = true,
      ),
      AiCatalogProvider(
        id = "novita",
        name = "Novita AI",
        companyGroup = "Novita AI",
        category = AiProviderCategory.SPECIALIZED_AI,
        shortDescription = "Serverless GPU inference for Llama & DeepSeek",
        isPopular = false,
        defaultBaseUrl = "https://api.novita.ai/v3/openai",
        defaultModelName = "meta-llama/llama-3.3-70b-instruct",
        verifiedModels =
          listOf(
            m("meta-llama/llama-3.3-70b-instruct", AiCapability.CHAT, AiCapability.CODING),
            m("deepseek/deepseek-v3-0324", AiCapability.CHAT, AiCapability.CODING),
          ),
        protocol = AiProtocol.OPENAI_COMPATIBLE,
        supportsDynamicDiscovery = true,
      ),
    )

  val popularProviders: List<AiCatalogProvider>
    get() = allProviders.filter { it.isPopular }

  val googleProviders: List<AiCatalogProvider>
    get() = allProviders.filter { it.companyGroup.equals("Google", ignoreCase = true) }

  fun providersByCategory(category: AiProviderCategory): List<AiCatalogProvider> =
    allProviders.filter { it.category == category }

  fun findProviderById(providerId: String?): AiCatalogProvider? {
    val clean = providerId?.trim()?.lowercase().orEmpty()
    if (clean.isEmpty()) return null
    return allProviders.firstOrNull { it.id.equals(clean, ignoreCase = true) }
  }

  fun detectModelCapabilities(
    providerId: String?,
    modelId: String,
    apiSupportedMethods: Collection<String> = emptyList(),
  ): Set<AiCapability> {
    val cleanModel = modelId.trim()
    val provider = findProviderById(providerId)
    val curatedMatch = provider?.verifiedModels?.firstOrNull { it.id.equals(cleanModel, ignoreCase = true) }
    if (curatedMatch != null) return curatedMatch.capabilities

    val methodsLower = apiSupportedMethods.map { it.lowercase() }
    val detected = linkedSetOf<AiCapability>()
    val lower = cleanModel.lowercase()

    when {
      "embedcontent" in methodsLower || "batchembedcontents" in methodsLower ||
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
      lower.contains("imagen") || lower.contains("gpt-image") || lower.contains("image-generation") ||
        lower.contains("flux") || lower.contains("recraft") || lower.contains("sd3") ||
        lower.contains("stable-image") || lower.startsWith("v_") || lower.contains("photon-") ||
        lower.contains("grok-2-image") -> {
        detected += AiCapability.IMAGE
      }
      lower.contains("tts") || lower.contains("whisper") || lower.contains("transcribe") ||
        lower.startsWith("eleven_") || lower.startsWith("scribe_") || lower.startsWith("nova-") ||
        lower.startsWith("aura-") || lower.startsWith("sonic-") || lower in setOf("universal", "slam-1", "nano") -> {
        detected += AiCapability.AUDIO
      }
      else -> {
        if (lower.contains("coder") || lower.contains("codestral") || lower.contains("codegeex") ||
          lower.contains("deepseek") || lower.contains("claude-") || lower.contains("gpt-4") ||
          lower.startsWith("o3") || lower.startsWith("o4") || lower.contains("gemini-2.5") ||
          lower.contains("qwen") || lower.contains("kimi") || lower.contains("glm-4-plus")
        ) {
          detected += AiCapability.CODING
        }
        if (lower.contains("vision") || lower.contains("pixtral") || lower.contains("4o") ||
          lower.contains("4.1") || lower.contains("o4") || lower.contains("gemini") ||
          lower.contains("claude-") || lower.contains("scout") || lower.contains("maverick")
        ) {
          detected += AiCapability.VISION
        }
        detected += AiCapability.CHAT
      }
    }
    return detected.ifEmpty { provider?.capabilities ?: setOf(AiCapability.CHAT) }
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
        lower.startsWith("text-embedding-3") ||
        lower.startsWith("chatgpt-") ->
        Result.success(
          DirectProviderSpec(
            providerId = "openai",
            providerName = "OpenAI",
            baseUrl = "https://api.openai.com/v1",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
          )
        )

      lower.startsWith("claude-") ->
        Result.success(
          DirectProviderSpec(
            providerId = "anthropic",
            providerName = "Anthropic Claude",
            baseUrl = "https://api.anthropic.com/v1",
            protocol = AiProtocol.ANTHROPIC_MESSAGES,
          )
        )

      lower.startsWith("gemini-") ||
        lower.startsWith("gemma-") ||
        lower.startsWith("imagen-") ||
        lower.startsWith("veo-") ||
        lower.startsWith("text-embedding-004") ->
        Result.success(
          DirectProviderSpec(
            providerId = if (lower.startsWith("gemma-")) "google_ai_studio" else "gemini",
            providerName = if (lower.startsWith("gemma-")) "Google AI Studio" else "Google Gemini",
            baseUrl = "https://generativelanguage.googleapis.com/v1beta",
            protocol = if (lower.startsWith("gemma-")) AiProtocol.GOOGLE_AI_STUDIO else AiProtocol.GOOGLE_GEMINI,
          )
        )

      lower.startsWith("command-") || lower.startsWith("embed-") || lower.startsWith("rerank-v") ->
        Result.success(
          DirectProviderSpec(
            providerId = "cohere",
            providerName = "Cohere",
            baseUrl = "https://api.cohere.com/v2",
            protocol = AiProtocol.COHERE_CHAT,
          )
        )

      lower.startsWith("deepseek-") ->
        Result.success(
          DirectProviderSpec(
            providerId = "deepseek",
            providerName = "DeepSeek",
            baseUrl = "https://api.deepseek.com/v1",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
          )
        )

      lower.startsWith("grok-") ->
        Result.success(
          DirectProviderSpec(
            providerId = "xai",
            providerName = "xAI Grok",
            baseUrl = "https://api.x.ai/v1",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
          )
        )

      lower.startsWith("mistral-") || lower.startsWith("codestral-") || lower.startsWith("pixtral-") ->
        Result.success(
          DirectProviderSpec(
            providerId = "mistral",
            providerName = "Mistral",
            baseUrl = "https://api.mistral.ai/v1",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
          )
        )

      lower == "sonar" || lower.startsWith("sonar-") ->
        Result.success(
          DirectProviderSpec(
            providerId = "perplexity",
            providerName = "Perplexity",
            baseUrl = "https://api.perplexity.ai",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
          )
        )

      lower.startsWith("voyage-") || lower.startsWith("rerank-2") ->
        Result.success(
          DirectProviderSpec(
            providerId = "voyage",
            providerName = "Voyage AI",
            baseUrl = "https://api.voyageai.com/v1",
            protocol = AiProtocol.VOYAGE_AI,
          )
        )

      lower.startsWith("jina-") ->
        Result.success(
          DirectProviderSpec(
            providerId = "jina",
            providerName = "Jina AI",
            baseUrl = "https://api.jina.ai/v1",
            protocol = AiProtocol.JINA_AI,
          )
        )

      lower.startsWith("eleven_") || lower.startsWith("scribe_") ->
        Result.success(
          DirectProviderSpec(
            providerId = "elevenlabs",
            providerName = "ElevenLabs",
            baseUrl = "https://api.elevenlabs.io/v1",
            protocol = AiProtocol.ELEVENLABS,
          )
        )

      lower.startsWith("flux-") ->
        Result.success(
          DirectProviderSpec(
            providerId = "bfl",
            providerName = "Black Forest Labs",
            baseUrl = "https://api.bfl.ai/v1",
            protocol = AiProtocol.BFL_FLUX,
          )
        )

      else ->
        Result.failure(
          UnsupportedDirectApiModelException(
            "Select a provider from Connect or enter a supported model prefix, or use Add Manually."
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
          Regex("\\b(sk-ant-[A-Za-z0-9_\\-]{8,}|sk-or-v1-[A-Za-z0-9_\\-]{8,}|sk-[A-Za-z0-9_\\-]{8,}|AIza[0-9A-Za-z_\\-]{12,}|gsk_[A-Za-z0-9_\\-]{8,}|hf_[A-Za-z0-9_\\-]{8,}|nvapi-[A-Za-z0-9_\\-]{8,}|pplx-[A-Za-z0-9_\\-]{8,}|xai-[A-Za-z0-9_\\-]{8,}|ghp_[A-Za-z0-9_\\-]{8,}|github_pat_[A-Za-z0-9_\\-]{8,}|r8_[A-Za-z0-9_\\-]{8,}|jina_[A-Za-z0-9_\\-]{8,}|pa-[A-Za-z0-9_\\-]{8,}|xi_[A-Za-z0-9_\\-]{8,}|fw_[A-Za-z0-9_\\-]{8,}|csk-[A-Za-z0-9_\\-]{8,})\\b"),
          "[REDACTED]",
        )
        .replace(
          Regex("(?i)(x-api-key|x-goog-api-key|xi-api-key|x-key|api-key|authorization|api_key|key)\\s*[:=]\\s*[^\\s,;\"']+"),
          "$1=[REDACTED]",
        )
    return sanitized.trim().ifBlank { "Request failed" }
  }
}
