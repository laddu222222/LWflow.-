package com.example.domain.model

import org.json.JSONArray
import org.json.JSONObject

enum class WorkflowPortType(
  val wireValue: String,
  val label: String,
) {
  AI_MODEL("ai_model", "AI Model"),
  AI_AGENT("ai_agent", "AI Agent"),
  AI_TOOL("ai_tool", "AI Tool"),
  MCP_TOOL("mcp_tool", "MCP Tool"),
  MEMORY("ai_memory", "Memory"),
  AI_KNOWLEDGE("ai_knowledge", "Knowledge"),
  INPUT("input", "Input"),
  OUTPUT("output", "Output"),
  MAIN("main", "Flow"),
  TRIGGER("trigger", "Trigger");

  companion object {
    fun fromWire(raw: String?): WorkflowPortType {
      val clean = raw?.trim()?.lowercase().orEmpty()
      return when (clean) {
        "ai_model", "ai_language_model", "model" -> AI_MODEL
        "ai_agent", "agent" -> AI_AGENT
        "ai_tool", "tool" -> AI_TOOL
        "mcp_tool", "mcp" -> MCP_TOOL
        "memory", "ai_memory" -> MEMORY
        "ai_knowledge", "knowledge", "rag" -> AI_KNOWLEDGE
        "input" -> INPUT
        "output" -> OUTPUT
        "trigger" -> TRIGGER
        else -> MAIN
      }
    }
  }
}

enum class PortDirection {
  INPUT,
  OUTPUT,
}

data class NodePortSpec(
  val portId: String,
  val label: String,
  val direction: PortDirection,
  val portType: WorkflowPortType,
  val multiple: Boolean = true,
  val required: Boolean = false,
)

enum class WorkflowConnectionType(val wireValue: String, val label: String) {
  SEQUENTIAL("sequential", "Flow"),
  BRANCH("branch", "Branch"),
  ERROR("error", "Error"),
  LOOP("loop", "Loop"),
  AI_MODEL("ai_model", "AI Model"),
  AI_AGENT("ai_agent", "AI Agent"),
  AI_TOOL("ai_tool", "AI Tool"),
  MCP_TOOL("mcp_tool", "MCP Tool"),
  MEMORY("ai_memory", "Memory"),
  AI_KNOWLEDGE("ai_knowledge", "Knowledge");

  val isAiResource: Boolean
    get() =
      this == AI_MODEL ||
        this == AI_AGENT ||
        this == AI_TOOL ||
        this == MCP_TOOL ||
        this == MEMORY ||
        this == AI_KNOWLEDGE

  companion object {
    fun fromWire(raw: String?): WorkflowConnectionType =
      when (raw?.trim()?.lowercase()) {
        "ai_model", "ai_language_model" -> AI_MODEL
        "ai_agent" -> AI_AGENT
        "ai_tool" -> AI_TOOL
        "mcp_tool" -> MCP_TOOL
        "memory", "ai_memory" -> MEMORY
        "ai_knowledge" -> AI_KNOWLEDGE
        "error" -> ERROR
        "loop" -> LOOP
        "branch", "true", "false" -> BRANCH
        else -> SEQUENTIAL
      }
  }
}

enum class AiModelRole(val wireValue: String, val label: String) {
  PRIMARY("primary", "Primary"),
  FALLBACK("fallback", "Fallback"),
  REASONING("reasoning", "Reasoning"),
  FAST("fast", "Fast"),
  VISION("vision", "Vision"),
  EMBEDDING("embedding", "Embedding"),
  STRUCTURED_OUTPUT("structured_output", "Structured JSON");

  companion object {
    fun fromWire(raw: String?): AiModelRole =
      entries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) } ?: PRIMARY
  }
}

data class ModelParameterSupport(
  val temperature: Boolean = true,
  val maxTokens: Boolean = true,
  val topP: Boolean = true,
  val topK: Boolean = false,
  val frequencyPenalty: Boolean = false,
  val presencePenalty: Boolean = false,
  val repetitionPenalty: Boolean = false,
  val stopSequences: Boolean = true,
  val seed: Boolean = false,
  val streaming: Boolean = true,
  val jsonMode: Boolean = true,
)

data class AiModelParameters(
  val temperature: Float? = null,
  val maxTokens: Int? = null,
  val topP: Float? = null,
  val topK: Int? = null,
  val frequencyPenalty: Float? = null,
  val presencePenalty: Float? = null,
  val repetitionPenalty: Float? = null,
  val stopSequences: List<String> = emptyList(),
  val seed: Int? = null,
  val streaming: Boolean? = null,
  val jsonMode: Boolean? = null,
  val providerOptions: Map<String, String> = emptyMap(),
) {
  fun mergeWith(overrides: AiModelParameters?): AiModelParameters {
    if (overrides == null) return this
    return AiModelParameters(
      temperature = overrides.temperature ?: temperature,
      maxTokens = overrides.maxTokens ?: maxTokens,
      topP = overrides.topP ?: topP,
      topK = overrides.topK ?: topK,
      frequencyPenalty = overrides.frequencyPenalty ?: frequencyPenalty,
      presencePenalty = overrides.presencePenalty ?: presencePenalty,
      repetitionPenalty = overrides.repetitionPenalty ?: repetitionPenalty,
      stopSequences = overrides.stopSequences.ifEmpty { stopSequences },
      seed = overrides.seed ?: seed,
      streaming = overrides.streaming ?: streaming,
      jsonMode = overrides.jsonMode ?: jsonMode,
      providerOptions = providerOptions + overrides.providerOptions,
    )
  }

  fun toJson(): JSONObject =
    JSONObject().apply {
      temperature?.let { put("temperature", it.toDouble()) }
      maxTokens?.let { put("maxTokens", it) }
      topP?.let { put("topP", it.toDouble()) }
      topK?.let { put("topK", it) }
      frequencyPenalty?.let { put("frequencyPenalty", it.toDouble()) }
      presencePenalty?.let { put("presencePenalty", it.toDouble()) }
      repetitionPenalty?.let { put("repetitionPenalty", it.toDouble()) }
      if (stopSequences.isNotEmpty()) put("stopSequences", JSONArray(stopSequences))
      seed?.let { put("seed", it) }
      streaming?.let { put("streaming", it) }
      jsonMode?.let { put("jsonMode", it) }
      if (providerOptions.isNotEmpty()) {
        put("providerOptions", JSONObject(SecretSanitizer.stripSecretsFromStringMap(providerOptions)))
      }
    }

  fun toFirestoreMap(): Map<String, Any> =
    buildMap {
      temperature?.let { put("temperature", it.toDouble()) }
      maxTokens?.let { put("maxTokens", it) }
      topP?.let { put("topP", it.toDouble()) }
      topK?.let { put("topK", it) }
      frequencyPenalty?.let { put("frequencyPenalty", it.toDouble()) }
      presencePenalty?.let { put("presencePenalty", it.toDouble()) }
      repetitionPenalty?.let { put("repetitionPenalty", it.toDouble()) }
      if (stopSequences.isNotEmpty()) put("stopSequences", stopSequences.take(8))
      seed?.let { put("seed", it) }
      streaming?.let { put("streaming", it) }
      jsonMode?.let { put("jsonMode", it) }
      if (providerOptions.isNotEmpty()) {
        put("providerOptions", SecretSanitizer.stripSecretsFromStringMap(providerOptions))
      }
    }

  companion object {
    fun fromJson(obj: JSONObject?): AiModelParameters {
      if (obj == null) return AiModelParameters()
      val stopsArr = obj.optJSONArray("stopSequences")
      val stops =
        buildList {
          if (stopsArr != null) {
            for (i in 0 until stopsArr.length()) {
              val s = stopsArr.optString(i).trim()
              if (s.isNotEmpty()) add(s)
            }
          }
        }
      val provObj = obj.optJSONObject("providerOptions")
      val provMap =
        buildMap {
          provObj?.keys()?.forEach { k ->
            if (!SecretSanitizer.isSensitiveKey(k)) {
              put(k, provObj.optString(k))
            }
          }
        }
      return AiModelParameters(
        temperature = if (obj.has("temperature") && !obj.isNull("temperature")) obj.optDouble("temperature").toFloat() else null,
        maxTokens = if (obj.has("maxTokens") && !obj.isNull("maxTokens")) obj.optInt("maxTokens") else null,
        topP = if (obj.has("topP") && !obj.isNull("topP")) obj.optDouble("topP").toFloat() else null,
        topK = if (obj.has("topK") && !obj.isNull("topK")) obj.optInt("topK") else null,
        frequencyPenalty = if (obj.has("frequencyPenalty") && !obj.isNull("frequencyPenalty")) obj.optDouble("frequencyPenalty").toFloat() else null,
        presencePenalty = if (obj.has("presencePenalty") && !obj.isNull("presencePenalty")) obj.optDouble("presencePenalty").toFloat() else null,
        repetitionPenalty = if (obj.has("repetitionPenalty") && !obj.isNull("repetitionPenalty")) obj.optDouble("repetitionPenalty").toFloat() else null,
        stopSequences = stops,
        seed = if (obj.has("seed") && !obj.isNull("seed")) obj.optInt("seed") else null,
        streaming = if (obj.has("streaming") && !obj.isNull("streaming")) obj.optBoolean("streaming") else null,
        jsonMode = if (obj.has("jsonMode") && !obj.isNull("jsonMode")) obj.optBoolean("jsonMode") else null,
        providerOptions = provMap,
      )
    }

    fun fromMap(raw: Map<*, *>?): AiModelParameters {
      if (raw == null) return AiModelParameters()
      val stops =
        (raw["stopSequences"] as? Collection<*>)?.mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotEmpty) }.orEmpty()
      val provMap =
        (raw["providerOptions"] as? Map<*, *>)?.entries
          ?.mapNotNull { (k, v) ->
            val key = k?.toString()?.trim().orEmpty()
            if (key.isEmpty() || SecretSanitizer.isSensitiveKey(key)) null else key to (v?.toString().orEmpty())
          }
          ?.toMap()
          .orEmpty()
      return AiModelParameters(
        temperature = (raw["temperature"] as? Number)?.toFloat(),
        maxTokens = (raw["maxTokens"] as? Number)?.toInt(),
        topP = (raw["topP"] as? Number)?.toFloat(),
        topK = (raw["topK"] as? Number)?.toInt(),
        frequencyPenalty = (raw["frequencyPenalty"] as? Number)?.toFloat(),
        presencePenalty = (raw["presencePenalty"] as? Number)?.toFloat(),
        repetitionPenalty = (raw["repetitionPenalty"] as? Number)?.toFloat(),
        stopSequences = stops,
        seed = (raw["seed"] as? Number)?.toInt(),
        streaming = raw["streaming"] as? Boolean,
        jsonMode = raw["jsonMode"] as? Boolean,
        providerOptions = provMap,
      )
    }
  }
}

data class AiModelConnectionSettings(
  val role: AiModelRole = AiModelRole.PRIMARY,
  val priority: Int = 0,
  val timeoutMs: Int? = null,
  val requiresApproval: Boolean = false,
  val permissionScope: String = "workspace_default",
  val parameterOverrides: AiModelParameters? = null,
  val memoryMode: String = "read_write",
  val memoryNamespace: String = "default",
  val retrievalLimit: Int = 10,
  val retentionDays: Int = 30,
  val customFields: Map<String, String> = emptyMap(),
) {
  fun toJson(): JSONObject =
    JSONObject().apply {
      put("role", role.wireValue)
      put("priority", priority)
      timeoutMs?.let { put("timeoutMs", it) }
      put("requiresApproval", requiresApproval)
      put("permissionScope", permissionScope)
      parameterOverrides?.let { put("parameterOverrides", it.toJson()) }
      put("memoryMode", memoryMode)
      put("memoryNamespace", memoryNamespace)
      put("retrievalLimit", retrievalLimit)
      put("retentionDays", retentionDays)
      if (customFields.isNotEmpty()) {
        put("customFields", JSONObject(SecretSanitizer.stripSecretsFromStringMap(customFields)))
      }
    }

  fun toFirestoreMap(): Map<String, Any> =
    buildMap {
      put("role", role.wireValue)
      put("priority", priority)
      timeoutMs?.let { put("timeoutMs", it) }
      put("requiresApproval", requiresApproval)
      put("permissionScope", permissionScope.take(64))
      parameterOverrides?.let { put("parameterOverrides", it.toFirestoreMap()) }
      put("memoryMode", memoryMode)
      put("memoryNamespace", memoryNamespace.take(64))
      put("retrievalLimit", retrievalLimit)
      put("retentionDays", retentionDays)
      if (customFields.isNotEmpty()) {
        put("customFields", SecretSanitizer.stripSecretsFromStringMap(customFields))
      }
    }

  companion object {
    fun fromJson(obj: JSONObject?): AiModelConnectionSettings {
      if (obj == null) return AiModelConnectionSettings()
      val customObj = obj.optJSONObject("customFields")
      val custom =
        buildMap {
          customObj?.keys()?.forEach { k ->
            if (!SecretSanitizer.isSensitiveKey(k)) put(k, customObj.optString(k))
          }
        }
      return AiModelConnectionSettings(
        role = AiModelRole.fromWire(obj.optString("role")),
        priority = obj.optInt("priority", 0),
        timeoutMs = if (obj.has("timeoutMs") && !obj.isNull("timeoutMs")) obj.optInt("timeoutMs") else null,
        requiresApproval = obj.optBoolean("requiresApproval", false),
        permissionScope = obj.optString("permissionScope").ifBlank { "workspace_default" },
        parameterOverrides = obj.optJSONObject("parameterOverrides")?.let { AiModelParameters.fromJson(it) },
        memoryMode = obj.optString("memoryMode").ifBlank { "read_write" },
        memoryNamespace = obj.optString("memoryNamespace").ifBlank { "default" },
        retrievalLimit = obj.optInt("retrievalLimit", 10).coerceIn(1, 200),
        retentionDays = obj.optInt("retentionDays", 30).coerceIn(1, 3650),
        customFields = custom,
      )
    }

    fun fromMap(raw: Map<*, *>?): AiModelConnectionSettings {
      if (raw == null) return AiModelConnectionSettings()
      val custom =
        (raw["customFields"] as? Map<*, *>)?.entries
          ?.mapNotNull { (k, v) ->
            val key = k?.toString()?.trim().orEmpty()
            if (key.isEmpty() || SecretSanitizer.isSensitiveKey(key)) null else key to (v?.toString().orEmpty())
          }
          ?.toMap()
          .orEmpty()
      val overridesMap = raw["parameterOverrides"] as? Map<*, *>
      return AiModelConnectionSettings(
        role = AiModelRole.fromWire(raw["role"] as? String),
        priority = (raw["priority"] as? Number)?.toInt() ?: 0,
        timeoutMs = (raw["timeoutMs"] as? Number)?.toInt(),
        requiresApproval = raw["requiresApproval"] as? Boolean ?: false,
        permissionScope = (raw["permissionScope"] as? String).orEmpty().ifBlank { "workspace_default" },
        parameterOverrides = overridesMap?.let { AiModelParameters.fromMap(it) },
        memoryMode = (raw["memoryMode"] as? String).orEmpty().ifBlank { "read_write" },
        memoryNamespace = (raw["memoryNamespace"] as? String).orEmpty().ifBlank { "default" },
        retrievalLimit = ((raw["retrievalLimit"] as? Number)?.toInt() ?: 10).coerceIn(1, 200),
        retentionDays = ((raw["retentionDays"] as? Number)?.toInt() ?: 30).coerceIn(1, 3650),
        customFields = custom,
      )
    }
  }
}

data class AiAgentRoutingPolicy(
  val autoSelectModel: Boolean = false,
  val preferredRole: AiModelRole? = null,
  val fallbackEnabled: Boolean = true,
  val maxFallbackAttempts: Int = 3,
  val maxIterations: Int = 5,
  val maxToolCalls: Int = 8,
  val executionTimeoutMs: Int = 45000,
  val structuredOutput: Boolean = false,
  val requireApproval: Boolean = true,
  val errorBehavior: String = "fail",
) {
  fun toJson(): JSONObject =
    JSONObject().apply {
      put("autoSelectModel", autoSelectModel)
      preferredRole?.let { put("preferredRole", it.wireValue) }
      put("fallbackEnabled", fallbackEnabled)
      put("maxFallbackAttempts", maxFallbackAttempts)
      put("maxIterations", maxIterations)
      put("maxToolCalls", maxToolCalls)
      put("executionTimeoutMs", executionTimeoutMs)
      put("structuredOutput", structuredOutput)
      put("requireApproval", requireApproval)
      put("errorBehavior", errorBehavior)
    }

  companion object {
    fun fromJson(obj: JSONObject?): AiAgentRoutingPolicy {
      if (obj == null) return AiAgentRoutingPolicy()
      val roleRaw = obj.optString("preferredRole").trim()
      return AiAgentRoutingPolicy(
        autoSelectModel = obj.optBoolean("autoSelectModel", false),
        preferredRole = if (roleRaw.isNotEmpty()) AiModelRole.fromWire(roleRaw) else null,
        fallbackEnabled = obj.optBoolean("fallbackEnabled", true),
        maxFallbackAttempts = obj.optInt("maxFallbackAttempts", 3).coerceIn(0, 20),
        maxIterations = obj.optInt("maxIterations", 5).coerceIn(1, 30),
        maxToolCalls = obj.optInt("maxToolCalls", 8).coerceIn(0, 50),
        executionTimeoutMs = obj.optInt("executionTimeoutMs", 45000).coerceIn(1000, 300000),
        structuredOutput = obj.optBoolean("structuredOutput", false),
        requireApproval = obj.optBoolean("requireApproval", true),
        errorBehavior = obj.optString("errorBehavior").ifBlank { "fail" },
      )
    }
  }
}

data class SubAgentConfig(
  val id: String,
  val name: String,
  val description: String = "",
  val role: String = "Specialist",
  val enabled: Boolean = true,
  val priority: Int = 0,
  val systemPrompt: String = "",
  val taskInstruction: String = "",
  val delegationCondition: String = "",
  val aiModelConfigId: String = "",
  val modelRole: AiModelRole = AiModelRole.PRIMARY,
  val temperature: Float? = null,
  val maxTokens: Int? = null,
  val memoryScope: String = "shared",
  val memoryNamespace: String = "default",
  val memoryMode: String = "read_write",
  val retrievalLimit: Int = 10,
  val allowedMcpServerIds: List<String> = emptyList(),
  val allowedToolNames: List<String> = emptyList(),
  val maxIterations: Int = 4,
  val timeoutMs: Int = 30000,
  val outputFormat: String = "text",
  val fallbackBehavior: String = "continue",
) {
  fun toJson(): JSONObject =
    JSONObject().apply {
      put("id", id)
      put("name", name)
      put("description", description)
      put("role", role)
      put("enabled", enabled)
      put("priority", priority)
      put("systemPrompt", systemPrompt)
      put("taskInstruction", taskInstruction)
      put("delegationCondition", delegationCondition)
      put("aiModelConfigId", aiModelConfigId)
      put("modelRole", modelRole.wireValue)
      temperature?.let { put("temperature", it.toDouble()) }
      maxTokens?.let { put("maxTokens", it) }
      put("memoryScope", memoryScope)
      put("memoryNamespace", memoryNamespace)
      put("memoryMode", memoryMode)
      put("retrievalLimit", retrievalLimit)
      put("allowedMcpServerIds", JSONArray(allowedMcpServerIds))
      put("allowedToolNames", JSONArray(allowedToolNames))
      put("maxIterations", maxIterations)
      put("timeoutMs", timeoutMs)
      put("outputFormat", outputFormat)
      put("fallbackBehavior", fallbackBehavior)
    }

  companion object {
    fun fromJson(obj: JSONObject?): SubAgentConfig? {
      if (obj == null) return null
      val id = obj.optString("id").trim()
      val name = obj.optString("name").trim()
      if (id.isEmpty() && name.isEmpty()) return null
      val mcpArr = obj.optJSONArray("allowedMcpServerIds")
      val mcpIds =
        buildList {
          if (mcpArr != null) {
            for (i in 0 until mcpArr.length()) {
              mcpArr.optString(i).trim().takeIf(String::isNotEmpty)?.let(::add)
            }
          }
        }
      val toolArr = obj.optJSONArray("allowedToolNames")
      val toolNames =
        buildList {
          if (toolArr != null) {
            for (i in 0 until toolArr.length()) {
              toolArr.optString(i).trim().takeIf(String::isNotEmpty)?.let(::add)
            }
          }
        }
      return SubAgentConfig(
        id = id.ifBlank { "sub_${System.currentTimeMillis()}" },
        name = name.ifBlank { "Sub Agent" },
        description = obj.optString("description"),
        role = obj.optString("role").ifBlank { "Specialist" },
        enabled = obj.optBoolean("enabled", true),
        priority = obj.optInt("priority", 0),
        systemPrompt = obj.optString("systemPrompt"),
        taskInstruction = obj.optString("taskInstruction"),
        delegationCondition = obj.optString("delegationCondition"),
        aiModelConfigId = obj.optString("aiModelConfigId"),
        modelRole = AiModelRole.fromWire(obj.optString("modelRole")),
        temperature = if (obj.has("temperature") && !obj.isNull("temperature")) obj.optDouble("temperature").toFloat() else null,
        maxTokens = if (obj.has("maxTokens") && !obj.isNull("maxTokens")) obj.optInt("maxTokens") else null,
        memoryScope = obj.optString("memoryScope").ifBlank { "shared" },
        memoryNamespace = obj.optString("memoryNamespace").ifBlank { "default" },
        memoryMode = obj.optString("memoryMode").ifBlank { "read_write" },
        retrievalLimit = obj.optInt("retrievalLimit", 10).coerceIn(1, 200),
        allowedMcpServerIds = mcpIds,
        allowedToolNames = toolNames,
        maxIterations = obj.optInt("maxIterations", 4).coerceIn(1, 20),
        timeoutMs = obj.optInt("timeoutMs", 30000).coerceIn(1000, 120000),
        outputFormat = obj.optString("outputFormat").ifBlank { "text" },
        fallbackBehavior = obj.optString("fallbackBehavior").ifBlank { "continue" },
      )
    }

    fun parseList(arr: JSONArray?): List<SubAgentConfig> {
      if (arr == null) return emptyList()
      return buildList {
        for (i in 0 until arr.length()) {
          fromJson(arr.optJSONObject(i))?.let(::add)
        }
      }.sortedBy { it.priority }
    }

    fun toJsonArray(list: List<SubAgentConfig>): JSONArray =
      JSONArray().apply { list.forEachIndexed { idx, item -> put(item.copy(priority = idx).toJson()) } }
  }
}

data class AiErrorClassification(
  val retryable: Boolean,
  val httpStatusCode: Int? = null,
  val category: String,
  val sanitizedMessage: String,
)

data class AgentModelDiagnostic(
  val nodeId: String,
  val connectionId: String? = null,
  val providerName: String,
  val modelName: String,
  val role: AiModelRole,
  val durationMs: Long,
  val fallbackUsed: Boolean,
  val fallbackTrail: List<String> = emptyList(),
  val toolTrace: List<String> = emptyList(),
  val sanitizedError: String? = null,
  val timestampEpochMs: Long = System.currentTimeMillis(),
)

object SecretSanitizer {
  private val exactSecretKeys =
    setOf(
      "apikey",
      "api_key",
      "secret",
      "token",
      "access_token",
      "refresh_token",
      "password",
      "passwd",
      "authorization",
      "auth_header",
      "rawsecret",
      "rawapikey",
      "raw_token",
      "encryptedkey",
      "private_key",
      "client_secret",
    )

  private val sensitiveKeySuffixes =
    listOf(
      "_api_key",
      "api_key",
      "secret_key",
      "access_key",
      "private_key",
      "auth_key",
      "bearer_key",
      "client_key",
      "encryption_key",
      "signing_key",
      "master_key",
      "admin_key",
    )

  fun isSensitiveKey(rawKey: String): Boolean {
    val norm =
      rawKey
        .trim()
        .replace(Regex("([a-z0-9])([A-Z])"), "$1_$2")
        .lowercase()
        .replace("-", "_")
    if (norm in exactSecretKeys) return true
    if (norm == "key" || norm == "credential" || norm == "credentials") return true
    if (
      norm in
        setOf(
          "credential_id",
          "credentialid",
          "masked_key_hint",
          "maskedkeyhint",
          "has_key",
          "haskey",
          "max_tokens",
          "prompt_tokens",
          "completion_tokens",
          "total_tokens",
          "token_limit",
        )
    ) {
      return false
    }
    return norm.contains("secret") ||
      norm.contains("password") ||
      norm.contains("private_key") ||
      norm.endsWith("_token") ||
      norm.endsWith("token") ||
      sensitiveKeySuffixes.any { norm.endsWith(it) }
  }

  fun stripSecretsFromStringMap(input: Map<String, String>): Map<String, String> =
    input.filterKeys { !isSensitiveKey(it) }

  fun stripSecretsFromAnyMap(input: Map<String, Any?>): Map<String, Any> =
    buildMap {
      input.forEach { (k, v) ->
        if (!isSensitiveKey(k) && v != null) {
          when (v) {
            is Map<*, *> -> {
              @Suppress("UNCHECKED_CAST")
              val nested = stripSecretsFromAnyMap(v as Map<String, Any?>)
              if (nested.isNotEmpty()) put(k, nested)
            }
            else -> put(k, v)
          }
        }
      }
    }

  fun stripSecretsFromJsonObject(obj: JSONObject): JSONObject {
    val clean = JSONObject()
    val keys = obj.keys()
    while (keys.hasNext()) {
      val key = keys.next()
      if (isSensitiveKey(key)) continue
      val value = obj.opt(key)
      when (value) {
        is JSONObject -> clean.put(key, stripSecretsFromJsonObject(value))
        is JSONArray -> {
          val cleanArr = JSONArray()
          for (i in 0 until value.length()) {
            val elem = value.opt(i)
            cleanArr.put(if (elem is JSONObject) stripSecretsFromJsonObject(elem) else elem)
          }
          clean.put(key, cleanArr)
        }
        else -> if (value != null && value != JSONObject.NULL) clean.put(key, value)
      }
    }
    return clean
  }

  private val inlineSecretPatterns =
    listOf(
      Regex("(?i)(bearer\\s+|authorization:\\s*bearer\\s+)([a-zA-Z0-9_\\-\\./+=]{6,})"),
      Regex("(?i)(api[_-]?key|access[_-]?token|refresh[_-]?token|client[_-]?secret|password|secret)[=:\\s]+(['\"]?)([a-zA-Z0-9_\\-\\./+=]{6,})\\2"),
      Regex("\\b(sk-[a-zA-Z0-9_\\-]{8,}|xox[baprs]-[a-zA-Z0-9\\-]{8,}|ghp_[a-zA-Z0-9]{8,}|AIza[0-9A-Za-z_\\-]{16,}|hf_[a-zA-Z0-9]{8,})\\b"),
    )

  fun sanitizeText(text: String?): String {
    var clean = text.orEmpty()
    if (clean.isEmpty()) return clean
    clean = inlineSecretPatterns[0].replace(clean) { m -> "${m.groupValues[1]}[REDACTED]" }
    clean = inlineSecretPatterns[1].replace(clean) { m -> "${m.groupValues[1]}=[REDACTED]" }
    clean = inlineSecretPatterns[2].replace(clean, "[REDACTED]")
    return clean
  }
}
