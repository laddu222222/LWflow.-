package com.example.domain.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

enum class ThemePreference {
  SYSTEM,
  LIGHT,
  DARK,
}

enum class WorkflowStatus(val wireValue: String, val label: String) {
  DRAFT("draft", "Draft"),
  ACTIVE("active", "Active"),
  INACTIVE("inactive", "Inactive"),
  ARCHIVED("archived", "Archived");

  companion object {
    fun fromWire(raw: String?): WorkflowStatus =
      entries.firstOrNull { it.wireValue == raw?.lowercase() } ?: DRAFT
  }
}

enum class WorkflowNodeType(val wireValue: String, val label: String, val isTrigger: Boolean = false) {
  TRIGGER_MANUAL("trigger_manual", "Manual Trigger", isTrigger = true),
  TRIGGER_WEBHOOK("trigger_webhook", "Webhook Trigger", isTrigger = true),
  TRIGGER_SCHEDULE("trigger_schedule", "Schedule Trigger", isTrigger = true),
  TRIGGER_APP_EVENT("trigger_app_event", "App Event Trigger", isTrigger = true),
  TRIGGER_POLLING("trigger_polling", "Polling Trigger", isTrigger = true),
  ACTION_HTTP("action_http", "HTTP Request"),
  ACTION_APP("action_app", "App Action"),
  LOGIC_IF("logic_if", "IF Condition"),
  LOGIC_SWITCH("logic_switch", "Switch"),
  LOGIC_MERGE("logic_merge", "Merge"),
  LOGIC_LOOP("logic_loop", "Loop"),
  LOGIC_WAIT("logic_wait", "Wait"),
  DATA_FILTER("data_filter", "Filter"),
  DATA_TRANSFORM("data_transform", "Transform JSON"),
  AI_MODEL("ai_model", "AI Model"),
  AI_AGENT("ai_agent", "AI Agent"),
  MEMORY("ai_memory", "Memory"),
  MCP_TOOL("mcp_tool", "MCP Tool"),
  CUSTOM_CODE("custom_code", "Custom Code"),
  SUB_WORKFLOW("sub_workflow", "Sub-Workflow"),
  ERROR_HANDLER("error_handler", "Error Handler");

  val isAiResourceNode: Boolean
    get() = this == AI_MODEL || this == MEMORY || this == MCP_TOOL

  companion object {
    fun fromWire(raw: String?): WorkflowNodeType {
      val norm = raw?.trim()?.lowercase().orEmpty()
      return when (norm) {
        "memory", "ai_memory" -> MEMORY
        else -> entries.firstOrNull { it.wireValue == norm } ?: ACTION_HTTP
      }
    }
  }
}

enum class ConnectionStatus(val wireValue: String, val label: String) {
  CONNECTED("connected", "Connected"),
  EXPIRING("expiring", "Expiring Soon"),
  EXPIRED("expired", "Expired"),
  REVOKED("revoked", "Revoked"),
  DISCONNECTED("disconnected", "Disconnected");

  companion object {
    fun fromWire(raw: String?): ConnectionStatus =
      entries.firstOrNull { it.wireValue == raw?.lowercase() } ?: DISCONNECTED
  }
}

enum class McpTransport(val wireValue: String, val label: String) {
  STREAMABLE_HTTP("streamable_http", "Streamable HTTP"),
  SSE("sse", "Remote SSE");

  companion object {
    fun fromWire(raw: String?): McpTransport =
      entries.firstOrNull { it.wireValue == raw?.lowercase() } ?: STREAMABLE_HTTP
  }
}

enum class McpAuthMode(val wireValue: String, val label: String) {
  NONE("none", "None"),
  BEARER("bearer", "Bearer Token"),
  API_KEY("api_key", "API Key Header"),
  OAUTH("oauth", "OAuth 2.0");

  companion object {
    fun fromWire(raw: String?): McpAuthMode =
      entries.firstOrNull { it.wireValue == raw?.lowercase() } ?: BEARER
  }
}

enum class McpServerStatus(val wireValue: String, val label: String) {
  CONNECTED("connected", "Connected"),
  ERROR("error", "Error"),
  UNTESTED("untested", "Untested");

  companion object {
    fun fromWire(raw: String?): McpServerStatus =
      entries.firstOrNull { it.wireValue == raw?.lowercase() } ?: UNTESTED
  }
}

enum class CustomConnectorType(val wireValue: String, val label: String) {
  REST_API("rest_api", "REST API"),
  GRAPHQL("graphql", "GraphQL"),
  INCOMING_WEBHOOK("incoming_webhook", "Incoming Webhook"),
  OUTGOING_WEBHOOK("outgoing_webhook", "Outgoing Webhook"),
  CUSTOM_NODE("custom_node", "Custom Node Manifest");

  companion object {
    fun fromWire(raw: String?): CustomConnectorType =
      entries.firstOrNull { it.wireValue == raw?.lowercase() } ?: REST_API
  }
}

enum class HttpMethodType(val wireValue: String) {
  GET("GET"),
  POST("POST"),
  PUT("PUT"),
  PATCH("PATCH"),
  DELETE("DELETE");

  companion object {
    fun fromWire(raw: String?): HttpMethodType =
      entries.firstOrNull { it.wireValue == raw?.uppercase() } ?: GET
  }
}

enum class AiProviderType(val wireValue: String, val label: String, val defaultModel: String, val runsOnDeviceClient: Boolean) {
  GEMINI("gemini", "Google Gemini (Firebase AI Logic)", "gemini-3.8-flash", true),
  OPENAI("openai", "OpenAI (Backend / Custom Endpoint)", "gpt-4.1-mini", false),
  ANTHROPIC("anthropic", "Anthropic Claude (Backend)", "claude-sonnet-4", false),
  GROQ("groq", "Groq Inference (Backend)", "llama-3.3-70b", false),
  OLLAMA("ollama", "Ollama Self-Hosted", "llama3.2", false);

  companion object {
    fun fromWire(raw: String?): AiProviderType =
      entries.firstOrNull { it.wireValue == raw?.lowercase() } ?: GEMINI
  }
}

enum class ExecutionStatus(val wireValue: String, val label: String) {
  RUNNING("running", "Running"),
  SUCCEEDED("succeeded", "Succeeded"),
  FAILED("failed", "Failed"),
  CANCELLED("cancelled", "Cancelled"),
  WAITING("waiting", "Waiting");

  companion object {
    fun fromWire(raw: String?): ExecutionStatus =
      entries.firstOrNull { it.wireValue == raw?.lowercase() } ?: SUCCEEDED
  }
}

enum class ExecutionMode(val wireValue: String, val label: String) {
  LIVE("live", "Live Run"),
  TEST_PREVIEW("test_preview", "Test Preview"),
  AGENT_RUN("agent_run", "AI Agent Run");

  companion object {
    fun fromWire(raw: String?): ExecutionMode =
      entries.firstOrNull { it.wireValue == raw?.lowercase() } ?: TEST_PREVIEW
  }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val email: String? = null,
  val photoUrl: String? = null,
  val role: String = "owner",
  val activeWorkspaceId: String = "ws_default",
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Workspace(
  @DocumentId val id: String = "",
  val workspaceId: String = "",
  val name: String = "Default Workspace",
  val slug: String = "default-workspace",
  val role: String = "owner",
  val environmentLabel: String = "production",
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
)

data class WorkflowNode(
  val id: String,
  val type: WorkflowNodeType,
  val label: String,
  val integrationId: String = "",
  val configSummary: String = "",
  val endpointOrExpression: String = "",
  val payloadTemplate: String = "{}",
  val posX: Float = 80f,
  val posY: Float = 80f,
  val validationError: String? = null,
  val timeoutMs: Int = 30000,
  val retryCount: Int = 0,
  val continueOnError: Boolean = false,
  val lastTestOutput: String = "",
  val lastTestError: String = "",
  val enabled: Boolean = true,
  val configJson: String = "{}",
  val inputPorts: List<String> = emptyList(),
  val outputPorts: List<String> = emptyList(),
  val extraFields: Map<String, Any?> = emptyMap(),
) {
  fun parsedConfigObject(): org.json.JSONObject =
    runCatching {
      val clean = configJson.trim()
      if (clean.isBlank() || clean == "{}") org.json.JSONObject() else org.json.JSONObject(clean)
    }.getOrElse {
      runCatching { org.json.JSONObject() }.getOrNull() ?: throw it
    }

  fun parsedModelParameters(): AiModelParameters =
    AiModelParameters.fromJson(parsedConfigObject().optJSONObject("parameters") ?: parsedConfigObject())

  fun parsedAgentRoutingPolicy(): AiAgentRoutingPolicy =
    AiAgentRoutingPolicy.fromJson(parsedConfigObject().optJSONObject("routingPolicy") ?: parsedConfigObject())

  fun parsedSubAgents(): List<SubAgentConfig> =
    SubAgentConfig.parseList(parsedConfigObject().optJSONArray("subAgents"))

  fun toFirestoreMap(): Map<String, Any> =
    buildMap {
      SecretSanitizer.stripSecretsFromAnyMap(extraFields).forEach { (k, v) -> put(k, v) }
      put("id", id)
      put("type", type.wireValue)
      put("label", label.take(80))
      put("integrationId", integrationId.take(64))
      put("configSummary", configSummary.take(600))
      put("endpointOrExpression", endpointOrExpression.take(300))
      put("payloadTemplate", payloadTemplate.take(2000))
      put("posX", posX.toDouble())
      put("posY", posY.toDouble())
      put("timeoutMs", timeoutMs)
      put("retryCount", retryCount)
      put("continueOnError", continueOnError)
      put("enabled", enabled)
      val cleanConfig = SecretSanitizer.stripSecretsFromJsonObject(parsedConfigObject()).toString()
      if (cleanConfig != "{}") put("configJson", cleanConfig.take(16000))
      if (inputPorts.isNotEmpty()) put("inputPorts", inputPorts.take(16))
      if (outputPorts.isNotEmpty()) put("outputPorts", outputPorts.take(16))
    }

  companion object {
    private val knownKeys =
      setOf(
        "id",
        "type",
        "label",
        "integrationId",
        "configSummary",
        "endpointOrExpression",
        "payloadTemplate",
        "posX",
        "posY",
        "timeoutMs",
        "retryCount",
        "continueOnError",
        "enabled",
        "configJson",
        "inputPorts",
        "outputPorts",
      )

    fun fromFirestoreMap(raw: Map<*, *>): WorkflowNode {
      val extras =
        raw.entries
          .mapNotNull { (k, v) ->
            val key = k?.toString()?.trim().orEmpty()
            if (key.isEmpty() || key in knownKeys || SecretSanitizer.isSensitiveKey(key) || v == null) null
            else key to v
          }
          .toMap()
      val inPorts = (raw["inputPorts"] as? Collection<*>)?.mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotEmpty) }.orEmpty()
      val outPorts = (raw["outputPorts"] as? Collection<*>)?.mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotEmpty) }.orEmpty()
      val rawConfig =
        when (val cfg = raw["configJson"] ?: raw["config"]) {
          is String -> cfg.trim().ifBlank { "{}" }
          is Map<*, *> -> org.json.JSONObject(SecretSanitizer.stripSecretsFromAnyMap(cfg.entries.associate { (k, v) -> k.toString() to v })).toString()
          else -> "{}"
        }
      return WorkflowNode(
        id = (raw["id"] as? String).orEmpty().ifBlank { "node_${System.nanoTime()}" },
        type = WorkflowNodeType.fromWire(raw["type"] as? String),
        label = (raw["label"] as? String).orEmpty().ifBlank { "Untitled Node" },
        integrationId = (raw["integrationId"] as? String).orEmpty(),
        configSummary = (raw["configSummary"] as? String).orEmpty(),
        endpointOrExpression = (raw["endpointOrExpression"] as? String).orEmpty(),
        payloadTemplate = (raw["payloadTemplate"] as? String).orEmpty().ifBlank { "{}" },
        posX = (raw["posX"] as? Number)?.toFloat() ?: 80f,
        posY = (raw["posY"] as? Number)?.toFloat() ?: 80f,
        timeoutMs = (raw["timeoutMs"] as? Number)?.toInt() ?: 30000,
        retryCount = (raw["retryCount"] as? Number)?.toInt() ?: 0,
        continueOnError = (raw["continueOnError"] as? Boolean) ?: false,
        enabled = (raw["enabled"] as? Boolean) ?: true,
        configJson = rawConfig,
        inputPorts = inPorts,
        outputPorts = outPorts,
        extraFields = extras,
      )
    }
  }
}

data class WorkflowConnection(
  val id: String,
  val sourceId: String,
  val targetId: String,
  val branchLabel: String = "main",
  val workflowId: String = "",
  val sourcePortId: String = "",
  val targetPortId: String = "main",
  val connectionType: String = "",
  val displayOrder: Int = 0,
  val enabled: Boolean = true,
  val settings: AiModelConnectionSettings = AiModelConnectionSettings(),
  val createdAtEpochMs: Long = 0L,
  val updatedAtEpochMs: Long = 0L,
  val extraFields: Map<String, Any?> = emptyMap(),
) {
  val effectiveSourcePort: String
    get() = sourcePortId.trim().ifBlank { branchLabel.trim().ifBlank { "main" } }

  val effectiveTargetPort: String
    get() = targetPortId.trim().ifBlank { "main" }

  fun parsedConnectionType(): WorkflowConnectionType =
    if (connectionType.isNotBlank()) {
      WorkflowConnectionType.fromWire(connectionType)
    } else {
      when (effectiveSourcePort.lowercase()) {
        "ai_model", "ai_language_model" -> WorkflowConnectionType.AI_MODEL
        "ai_agent" -> WorkflowConnectionType.AI_AGENT
        "ai_tool" -> WorkflowConnectionType.AI_TOOL
        "mcp_tool" -> WorkflowConnectionType.MCP_TOOL
        "ai_memory", "memory" -> WorkflowConnectionType.MEMORY
        "ai_knowledge" -> WorkflowConnectionType.AI_KNOWLEDGE
        "error" -> WorkflowConnectionType.ERROR
        "loop" -> WorkflowConnectionType.LOOP
        "true", "false" -> WorkflowConnectionType.BRANCH
        else ->
          when (effectiveTargetPort.lowercase()) {
            "ai_model" -> WorkflowConnectionType.AI_MODEL
            "ai_tool" -> WorkflowConnectionType.AI_TOOL
            "mcp_tool" -> WorkflowConnectionType.MCP_TOOL
            "ai_memory" -> WorkflowConnectionType.MEMORY
            "ai_knowledge" -> WorkflowConnectionType.AI_KNOWLEDGE
            else -> WorkflowConnectionType.SEQUENTIAL
          }
      }
    }

  fun toFirestoreMap(): Map<String, Any> =
    buildMap {
      SecretSanitizer.stripSecretsFromAnyMap(extraFields).forEach { (k, v) -> put(k, v) }
      put("id", id)
      if (workflowId.isNotBlank()) put("workflowId", workflowId)
      put("sourceId", sourceId)
      put("sourceNodeId", sourceId)
      put("targetId", targetId)
      put("targetNodeId", targetId)
      put("branchLabel", branchLabel.ifBlank { effectiveSourcePort }.take(32))
      put("sourcePortId", effectiveSourcePort.take(40))
      put("targetPortId", effectiveTargetPort.take(40))
      put("connectionType", parsedConnectionType().wireValue)
      put("displayOrder", displayOrder)
      put("enabled", enabled)
      put("settings", settings.toFirestoreMap())
      if (createdAtEpochMs > 0L) put("createdAtEpochMs", createdAtEpochMs)
      if (updatedAtEpochMs > 0L) put("updatedAtEpochMs", updatedAtEpochMs)
    }

  fun toJson(): org.json.JSONObject =
    org.json.JSONObject().apply {
      SecretSanitizer.stripSecretsFromAnyMap(extraFields).forEach { (k, v) -> put(k, v) }
      put("id", id)
      if (workflowId.isNotBlank()) put("workflowId", workflowId)
      put("sourceId", sourceId)
      put("sourceNodeId", sourceId)
      put("targetId", targetId)
      put("targetNodeId", targetId)
      put("branchLabel", branchLabel.ifBlank { effectiveSourcePort })
      put("sourcePortId", effectiveSourcePort)
      put("targetPortId", effectiveTargetPort)
      put("connectionType", parsedConnectionType().wireValue)
      put("displayOrder", displayOrder)
      put("enabled", enabled)
      put("settings", settings.toJson())
      if (createdAtEpochMs > 0L) put("createdAtEpochMs", createdAtEpochMs)
      if (updatedAtEpochMs > 0L) put("updatedAtEpochMs", updatedAtEpochMs)
    }

  companion object {
    private val knownKeys =
      setOf(
        "id",
        "workflowId",
        "sourceId",
        "sourceNodeId",
        "targetId",
        "targetNodeId",
        "branchLabel",
        "sourcePortId",
        "targetPortId",
        "connectionType",
        "displayOrder",
        "enabled",
        "settings",
        "createdAtEpochMs",
        "updatedAtEpochMs",
      )

    fun fromFirestoreMap(raw: Map<*, *>): WorkflowConnection {
      val src = (raw["sourceId"] as? String).orEmpty().ifBlank { (raw["sourceNodeId"] as? String).orEmpty() }
      val dst = (raw["targetId"] as? String).orEmpty().ifBlank { (raw["targetNodeId"] as? String).orEmpty() }
      val branch = (raw["branchLabel"] as? String).orEmpty()
      val srcPort = (raw["sourcePortId"] as? String).orEmpty().ifBlank { branch.ifBlank { "main" } }
      val dstPort = (raw["targetPortId"] as? String).orEmpty().ifBlank { "main" }
      val connType = (raw["connectionType"] as? String).orEmpty()
      val settingsMap = raw["settings"] as? Map<*, *>
      val extras =
        raw.entries
          .mapNotNull { (k, v) ->
            val key = k?.toString()?.trim().orEmpty()
            if (key.isEmpty() || key in knownKeys || SecretSanitizer.isSensitiveKey(key) || v == null) null
            else key to v
          }
          .toMap()
      return WorkflowConnection(
        id = (raw["id"] as? String).orEmpty().ifBlank { "edge_${System.nanoTime()}" },
        sourceId = src,
        targetId = dst,
        branchLabel = branch.ifBlank { srcPort },
        workflowId = (raw["workflowId"] as? String).orEmpty(),
        sourcePortId = srcPort,
        targetPortId = dstPort,
        connectionType = connType,
        displayOrder = (raw["displayOrder"] as? Number)?.toInt() ?: 0,
        enabled = (raw["enabled"] as? Boolean) ?: true,
        settings = AiModelConnectionSettings.fromMap(settingsMap),
        createdAtEpochMs = (raw["createdAtEpochMs"] as? Number)?.toLong() ?: 0L,
        updatedAtEpochMs = (raw["updatedAtEpochMs"] as? Number)?.toLong() ?: 0L,
        extraFields = extras,
      )
    }

    fun fromJson(obj: org.json.JSONObject, fallbackIndex: Int = 0): WorkflowConnection {
      val src = obj.optString("sourceId").ifBlank { obj.optString("sourceNodeId") }
      val dst = obj.optString("targetId").ifBlank { obj.optString("targetNodeId") }
      val branch = obj.optString("branchLabel")
      val srcPort = obj.optString("sourcePortId").ifBlank { branch.ifBlank { "main" } }
      val dstPort = obj.optString("targetPortId").ifBlank { "main" }
      val connType = obj.optString("connectionType")
      val settingsObj = obj.optJSONObject("settings")
      val extras =
        buildMap<String, Any?> {
          val keys = obj.keys()
          while (keys.hasNext()) {
            val k = keys.next()
            if (k !in knownKeys && !SecretSanitizer.isSensitiveKey(k)) {
              val v = obj.opt(k)
              if (v != null && v != org.json.JSONObject.NULL) put(k, v)
            }
          }
        }
      return WorkflowConnection(
        id = obj.optString("id").ifBlank { "edge_${fallbackIndex + 1}" },
        sourceId = src,
        targetId = dst,
        branchLabel = branch.ifBlank { srcPort },
        workflowId = obj.optString("workflowId"),
        sourcePortId = srcPort,
        targetPortId = dstPort,
        connectionType = connType,
        displayOrder = obj.optInt("displayOrder", fallbackIndex),
        enabled = obj.optBoolean("enabled", true),
        settings = AiModelConnectionSettings.fromJson(settingsObj),
        createdAtEpochMs = obj.optLong("createdAtEpochMs", 0L),
        updatedAtEpochMs = obj.optLong("updatedAtEpochMs", 0L),
        extraFields = extras,
      )
    }
  }
}

@Keep
@IgnoreExtraProperties
data class WorkflowDocument(
  @DocumentId val id: String = "",
  val workflowId: String = "",
  val workspaceId: String = "ws_default",
  val name: String = "",
  val description: String? = null,
  val status: String = WorkflowStatus.DRAFT.wireValue,
  val version: Int = 1,
  val triggerType: String = WorkflowNodeType.TRIGGER_MANUAL.wireValue,
  val nodeCount: Int = 0,
  val nodes: List<Map<String, Any>> = emptyList(),
  val connections: List<Map<String, Any>> = emptyList(),
  val lastExecutionStatus: String? = null,
  val lastRunAt: Timestamp? = null,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  fun parsedStatus(): WorkflowStatus = WorkflowStatus.fromWire(status)
  fun parsedNodes(): List<WorkflowNode> = nodes.map { WorkflowNode.fromFirestoreMap(it) }
  fun parsedConnections(): List<WorkflowConnection> = connections.map { WorkflowConnection.fromFirestoreMap(it) }

  fun toJson(): org.json.JSONObject =
    org.json.JSONObject().apply {
      put("workflowId", workflowId)
      put("workspaceId", workspaceId)
      put("name", name)
      put("description", description.orEmpty())
      put("status", status)
      put("version", version)
      put("triggerType", triggerType)
      put("nodeCount", nodeCount)
      put(
        "nodes",
        org.json.JSONArray().apply {
          parsedNodes().forEach { n ->
            put(
              org.json.JSONObject().apply {
                SecretSanitizer.stripSecretsFromAnyMap(n.extraFields).forEach { (k, v) -> put(k, v) }
                put("id", n.id)
                put("type", n.type.wireValue)
                put("label", n.label)
                put("integrationId", n.integrationId)
                put("configSummary", n.configSummary)
                put("endpointOrExpression", n.endpointOrExpression)
                put("payloadTemplate", n.payloadTemplate)
                put("posX", n.posX.toDouble())
                put("posY", n.posY.toDouble())
                put("timeoutMs", n.timeoutMs)
                put("retryCount", n.retryCount)
                put("continueOnError", n.continueOnError)
                put("enabled", n.enabled)
                val cleanConfig = SecretSanitizer.stripSecretsFromJsonObject(n.parsedConfigObject())
                if (cleanConfig.length() > 0) put("configJson", cleanConfig.toString())
                if (n.inputPorts.isNotEmpty()) put("inputPorts", org.json.JSONArray(n.inputPorts))
                if (n.outputPorts.isNotEmpty()) put("outputPorts", org.json.JSONArray(n.outputPorts))
              }
            )
          }
        },
      )
      put(
        "connections",
        org.json.JSONArray().apply {
          parsedConnections().forEach { e ->
            put(e.toJson())
          }
        },
      )
      lastExecutionStatus?.let { put("lastExecutionStatus", it) }
      createdAt?.let { put("createdAtEpochMs", it.toDate().time) }
      updatedAt?.let { put("updatedAtEpochMs", it.toDate().time) }
    }

  companion object {
    fun fromJson(obj: org.json.JSONObject): WorkflowDocument {
      val nodesArr = obj.optJSONArray("nodes") ?: org.json.JSONArray()
      val parsedNodes = buildList {
        for (i in 0 until nodesArr.length()) {
          val n = nodesArr.optJSONObject(i) ?: continue
          val knownNodeKeys =
            setOf(
              "id", "type", "label", "integrationId", "configSummary",
              "endpointOrExpression", "payloadTemplate", "posX", "posY",
              "timeoutMs", "retryCount", "continueOnError", "enabled",
              "configJson", "config", "inputPorts", "outputPorts",
            )
          val extraNodeFields =
            buildMap<String, Any?> {
              val keys = n.keys()
              while (keys.hasNext()) {
                val k = keys.next()
                if (k !in knownNodeKeys && !SecretSanitizer.isSensitiveKey(k)) {
                  val v = n.opt(k)
                  if (v != null && v != org.json.JSONObject.NULL) put(k, v)
                }
              }
            }
          val cfgObj = n.optJSONObject("configJson") ?: n.optJSONObject("config")
          val rawCfg =
            cfgObj?.let { SecretSanitizer.stripSecretsFromJsonObject(it).toString() }
              ?: n.optString("configJson").trim().let {
                if (it.startsWith("{")) {
                  runCatching { SecretSanitizer.stripSecretsFromJsonObject(org.json.JSONObject(it)).toString() }.getOrDefault("{}")
                } else {
                  "{}"
                }
              }
          val inPortsArr = n.optJSONArray("inputPorts")
          val outPortsArr = n.optJSONArray("outputPorts")
          val inPorts = buildList {
            if (inPortsArr != null) for (j in 0 until inPortsArr.length()) add(inPortsArr.optString(j))
          }.filter { it.isNotBlank() }
          val outPorts = buildList {
            if (outPortsArr != null) for (j in 0 until outPortsArr.length()) add(outPortsArr.optString(j))
          }.filter { it.isNotBlank() }
          add(
            WorkflowNode(
              id = n.optString("id").ifBlank { "node_${i + 1}" },
              type = WorkflowNodeType.fromWire(n.optString("type")),
              label = n.optString("label").ifBlank { "Step ${i + 1}" },
              integrationId = n.optString("integrationId"),
              configSummary = n.optString("configSummary"),
              endpointOrExpression = n.optString("endpointOrExpression"),
              payloadTemplate = n.optString("payloadTemplate").ifBlank { "{}" },
              posX = n.optDouble("posX", 80.0).toFloat(),
              posY = n.optDouble("posY", 80.0 + i * 140.0).toFloat(),
              timeoutMs = n.optInt("timeoutMs", 30000),
              retryCount = n.optInt("retryCount", 0),
              continueOnError = n.optBoolean("continueOnError", false),
              enabled = n.optBoolean("enabled", true),
              configJson = rawCfg.ifBlank { "{}" },
              inputPorts = inPorts,
              outputPorts = outPorts,
              extraFields = extraNodeFields,
            ).toFirestoreMap()
          )
        }
      }
      val edgesArr = obj.optJSONArray("connections") ?: org.json.JSONArray()
      val parsedEdges = buildList {
        for (i in 0 until edgesArr.length()) {
          val e = edgesArr.optJSONObject(i) ?: continue
          add(WorkflowConnection.fromJson(e, fallbackIndex = i).toFirestoreMap())
        }
      }
      return WorkflowDocument(
        id = obj.optString("workflowId"),
        workflowId = obj.optString("workflowId"),
        workspaceId = obj.optString("workspaceId").ifBlank { "ws_default" },
        name = obj.optString("name"),
        description = obj.optString("description").takeIf { it.isNotBlank() },
        status = obj.optString("status").ifBlank { WorkflowStatus.DRAFT.wireValue },
        version = obj.optInt("version", 1),
        triggerType = obj.optString("triggerType").ifBlank { WorkflowNodeType.TRIGGER_MANUAL.wireValue },
        nodeCount = obj.optInt("nodeCount", parsedNodes.size),
        nodes = parsedNodes,
        connections = parsedEdges,
        lastExecutionStatus = obj.optString("lastExecutionStatus").takeIf { it.isNotBlank() && it != "null" },
      )
    }
  }
}

data class WorkflowValidationIssue(
  val nodeId: String?,
  val message: String,
  val isBlocking: Boolean = true,
)

data class WorkflowValidationResult(
  val issues: List<WorkflowValidationIssue>,
) {
  val passed: Boolean get() = issues.none { it.isBlocking }
}

@Keep
@IgnoreExtraProperties
data class ConnectedAccount(
  @DocumentId val id: String = "",
  val connectionId: String = "",
  val workspaceId: String = "ws_default",
  val integrationId: String = "",
  val integrationName: String = "",
  val authType: String = "bearer",
  val accountLabel: String = "",
  val status: String = ConnectionStatus.CONNECTED.wireValue,
  val scopes: List<String> = emptyList(),
  val maskedSecretHint: String = "",
  val hasLocalSecret: Boolean = false,
  val lastCheckedAt: Timestamp? = null,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  fun parsedStatus(): ConnectionStatus = ConnectionStatus.fromWire(status)
  val providerKey: String get() = integrationId.ifBlank { connectionId }
}

data class McpToolSummary(
  val name: String,
  val description: String,
  val inputSchemaSummary: String = "{}",
) {
  fun toFirestoreMap(): Map<String, Any> =
    mapOf(
      "name" to name.take(100),
      "description" to description.take(240),
      "inputSchemaSummary" to inputSchemaSummary.take(400),
    )

  companion object {
    fun fromFirestoreMap(raw: Map<*, *>): McpToolSummary =
      McpToolSummary(
        name = (raw["name"] as? String).orEmpty(),
        description = (raw["description"] as? String).orEmpty(),
        inputSchemaSummary = (raw["inputSchemaSummary"] as? String).orEmpty().ifBlank { "{}" },
      )
  }
}

@Keep
@IgnoreExtraProperties
data class McpServerConnection(
  @DocumentId val id: String = "",
  val serverId: String = "",
  val workspaceId: String = "ws_default",
  val name: String = "",
  val endpointUrl: String = "",
  val transport: String = McpTransport.STREAMABLE_HTTP.wireValue,
  val authMode: String = McpAuthMode.BEARER.wireValue,
  val requiresApproval: Boolean = true,
  val status: String = McpServerStatus.UNTESTED.wireValue,
  val discoveredTools: List<Map<String, Any>> = emptyList(),
  val resourcesCount: Int = 0,
  val promptsCount: Int = 0,
  val lastError: String? = null,
  val lastSyncedAt: Timestamp? = null,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  fun parsedStatus(): McpServerStatus = McpServerStatus.fromWire(status)
  fun parsedTools(): List<McpToolSummary> = discoveredTools.map { McpToolSummary.fromFirestoreMap(it) }
}

@Keep
@IgnoreExtraProperties
data class CustomIntegration(
  @DocumentId val id: String = "",
  val customId: String = "",
  val workspaceId: String = "ws_default",
  val name: String = "",
  val description: String = "",
  val connectorType: String = CustomConnectorType.REST_API.wireValue,
  val baseUrl: String = "",
  val httpMethod: String = HttpMethodType.GET.wireValue,
  val authType: String = "none",
  val headersSummary: String = "Accept: application/json",
  val samplePayload: String = "{}",
  val published: Boolean = false,
  val version: Int = 1,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AiAgentConfig(
  @DocumentId val id: String = "",
  val agentId: String = "",
  val workspaceId: String = "ws_default",
  val name: String = "",
  val provider: String = AiProviderType.GEMINI.wireValue,
  val modelId: String = "gemini-3.8-flash",
  val systemPrompt: String = "",
  val allowedTools: List<String> = emptyList(),
  val requireApproval: Boolean = true,
  val temperature: Double = 0.3,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
)

data class ExecutionNodeResult(
  val nodeId: String,
  val nodeLabel: String,
  val nodeType: String,
  val status: String,
  val durationMs: Long,
  val outputPreview: String,
  val errorMessage: String? = null,
) {
  fun toFirestoreMap(): Map<String, Any> =
    buildMap {
      put("nodeId", nodeId.take(64))
      put("nodeLabel", nodeLabel.take(80))
      put("nodeType", nodeType.take(40))
      put("status", status.take(24))
      put("durationMs", durationMs)
      put("outputPreview", outputPreview.take(400))
      errorMessage?.take(240)?.let { put("errorMessage", it) }
    }

  companion object {
    fun fromFirestoreMap(raw: Map<*, *>): ExecutionNodeResult =
      ExecutionNodeResult(
        nodeId = (raw["nodeId"] as? String).orEmpty(),
        nodeLabel = (raw["nodeLabel"] as? String).orEmpty(),
        nodeType = (raw["nodeType"] as? String).orEmpty(),
        status = (raw["status"] as? String).orEmpty().ifBlank { "succeeded" },
        durationMs = (raw["durationMs"] as? Number)?.toLong() ?: 0L,
        outputPreview = (raw["outputPreview"] as? String).orEmpty(),
        errorMessage = raw["errorMessage"] as? String,
      )
  }
}

@Keep
@IgnoreExtraProperties
data class WorkflowExecution(
  @DocumentId val id: String = "",
  val executionId: String = "",
  val workspaceId: String = "ws_default",
  val workflowId: String = "",
  val workflowName: String = "",
  val triggerType: String = "manual",
  val status: String = ExecutionStatus.SUCCEEDED.wireValue,
  val mode: String = ExecutionMode.TEST_PREVIEW.wireValue,
  val durationMs: Long = 0L,
  val errorSummary: String? = null,
  val nodeResults: List<Map<String, Any>> = emptyList(),
  val startedAt: Timestamp? = null,
  val finishedAt: Timestamp? = null,
  val createdAt: Timestamp? = null,
) {
  fun parsedStatus(): ExecutionStatus = ExecutionStatus.fromWire(status)
  fun parsedMode(): ExecutionMode = ExecutionMode.fromWire(mode)
  fun parsedNodeResults(): List<ExecutionNodeResult> =
    nodeResults.map { ExecutionNodeResult.fromFirestoreMap(it) }
}

data class HttpExecutionPreview(
  val url: String,
  val method: String,
  val statusCode: Int,
  val durationMs: Long,
  val responseHeaders: String,
  val responseBody: String,
  val succeeded: Boolean,
  val errorMessage: String? = null,
)

data class WorkspaceNotification(
  val id: String,
  val title: String,
  val message: String,
  val severity: String,
  val targetRoute: String?,
  val createdAtEpochMs: Long,
  val unread: Boolean,
)

data class DashboardMetrics(
  val totalWorkflows: Int = 0,
  val activeWorkflows: Int = 0,
  val executionsToday: Int = 0,
  val succeededExecutions: Int = 0,
  val failedExecutions: Int = 0,
  val connectedApps: Int = 0,
  val mcpServersCount: Int = 0,
)
