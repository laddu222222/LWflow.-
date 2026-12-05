package com.example.domain.engine

import com.example.data.remote.McpToolCallResult
import com.example.data.remote.ai.AiChatTurn
import com.example.data.remote.ai.AiGenerationOptions
import com.example.data.remote.ai.AiGenerationResponse
import com.example.data.remote.ai.AiModelService
import com.example.data.remote.ai.AiProviderRegistry
import com.example.domain.model.AgentModelDiagnostic
import com.example.domain.model.AiAgentRoutingPolicy
import com.example.domain.model.AiCapability
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiModelConnectionStatus
import com.example.domain.model.AiModelParameters
import com.example.domain.model.AiModelRole
import com.example.domain.model.AiProtocol
import com.example.domain.model.ApprovalPolicyConfig
import com.example.domain.model.ExecutionStatus
import com.example.domain.model.HttpExecutionPreview
import com.example.domain.model.McpServerConnection
import com.example.domain.model.McpServerStatus
import com.example.domain.model.McpToolSummary
import com.example.domain.model.WorkflowConnection
import com.example.domain.model.WorkflowConnectionType
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

data class AgentMemoryEntry(
  val text: String,
  val createdAtEpochMs: Long = System.currentTimeMillis(),
)

/**
 * Tenant- and user-isolated conversation memory store for AI_MEMORY nodes.
 */
object AgentMemoryStore {
  private val store = ConcurrentHashMap<String, MutableList<AgentMemoryEntry>>()

  private fun keyFor(workspaceId: String, userId: String, namespace: String): String =
    "${workspaceId.trim()}::${userId.trim()}::${namespace.trim().ifBlank { "default" }}"

  fun readEntries(
    workspaceId: String,
    userId: String,
    namespace: String,
    limit: Int,
    retentionDays: Int,
    nowEpochMs: Long = System.currentTimeMillis(),
  ): List<AgentMemoryEntry> {
    val key = keyFor(workspaceId, userId, namespace)
    val cutoff = nowEpochMs - retentionDays.coerceAtLeast(1) * 86_400_000L
    val list = store[key] ?: return emptyList()
    return synchronized(list) {
      list.removeAll { it.createdAtEpochMs < cutoff }
      list.takeLast(limit.coerceIn(1, 200))
    }
  }

  fun appendEntry(
    workspaceId: String,
    userId: String,
    namespace: String,
    mode: String,
    text: String,
    nowEpochMs: Long = System.currentTimeMillis(),
  ): Boolean {
    if (mode.equals("read_only", ignoreCase = true)) return false
    val clean = text.trim()
    if (clean.isEmpty()) return false
    val key = keyFor(workspaceId, userId, namespace)
    val list = store.getOrPut(key) { mutableListOf() }
    synchronized(list) {
      list += AgentMemoryEntry(text = clean.take(1500), createdAtEpochMs = nowEpochMs)
      if (list.size > 200) {
        val dropCount = list.size - 200
        repeat(dropCount) { list.removeAt(0) }
      }
    }
    return true
  }

  fun clearScope(workspaceId: String, userId: String) {
    val prefix = "${workspaceId.trim()}::${userId.trim()}::"
    store.keys.filter { it.startsWith(prefix) }.forEach { store.remove(it) }
  }

  fun clearAllForTests() {
    store.clear()
  }
}

interface AiAgentModelDelegate {
  fun hasSecret(config: AiModelConfig): Boolean
  fun knownSecretsSnapshot(): List<String>
  suspend fun generate(
    config: AiModelConfig,
    systemPrompt: String,
    messages: List<AiChatTurn>,
    parameters: AiModelParameters,
    expectJson: Boolean,
    requiredCapability: AiCapability,
    timeoutMs: Int,
  ): Result<AiGenerationResponse>
}

interface AiAgentToolDelegate {
  suspend fun callMcpTool(
    server: McpServerConnection,
    toolName: String,
    arguments: Map<String, Any>,
    timeoutMs: Int,
  ): McpToolCallResult

  suspend fun callHttpToolNode(
    node: WorkflowNode,
    resolvedUrl: String,
    method: String,
    body: String,
    timeoutMs: Int,
  ): HttpExecutionPreview
}

class ProductionAiAgentModelDelegate(
  private val aiModelService: AiModelService,
  private val configuredModelsProvider: () -> List<AiModelConfig>,
  private val fallbackPromptRunner: (suspend (String, String, String, Double) -> Result<String>)? = null,
) : AiAgentModelDelegate {
  override fun hasSecret(config: AiModelConfig): Boolean = aiModelService.hasStoredSecret(config)

  override fun knownSecretsSnapshot(): List<String> =
    configuredModelsProvider().mapNotNull { it.maskedKeyHint.takeIf(String::isNotBlank) }

  override suspend fun generate(
    config: AiModelConfig,
    systemPrompt: String,
    messages: List<AiChatTurn>,
    parameters: AiModelParameters,
    expectJson: Boolean,
    requiredCapability: AiCapability,
    timeoutMs: Int,
  ): Result<AiGenerationResponse> {
    val allModels = configuredModelsProvider()
    val candidates = if (allModels.any { it.id == config.id }) allModels else listOf(config) + allModels
    val options =
      AiGenerationOptions(
        topP = parameters.topP,
        topK = parameters.topK,
        frequencyPenalty = parameters.frequencyPenalty,
        presencePenalty = parameters.presencePenalty,
        stopSequences = parameters.stopSequences,
        seed = parameters.seed,
        streaming = parameters.streaming,
        timeoutMs = timeoutMs,
      )
    val temp = parameters.temperature ?: 0.3f
    val maxTok = parameters.maxTokens ?: 1400

    return try {
      withTimeout(timeoutMs.toLong().coerceAtLeast(1000L)) {
        if (config.id.startsWith("__legacy_fallback__") && fallbackPromptRunner != null) {
          val promptText = messages.lastOrNull()?.text.orEmpty()
          fallbackPromptRunner.invoke(config.modelName, systemPrompt, promptText, temp.toDouble()).map { txt ->
            AiGenerationResponse(
              text = txt,
              modelUsed = config.modelName,
              latencyMs = 1L,
            )
          }
        } else {
          aiModelService.generateWithConfiguredModel(
            models = candidates,
            preferredIdOrName = config.id.ifBlank { config.modelName },
            systemPrompt = systemPrompt,
            messages = messages,
            temperature = temp,
            maxTokens = maxTok,
            expectJson = expectJson || (parameters.jsonMode == true),
            strictModelMatch = true,
            options = options,
            requiredCapability = requiredCapability,
          )
        }
      }
    } catch (e: TimeoutCancellationException) {
      Result.failure(e)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }
}

data class ResolvedAgentModelCandidate(
  val connection: WorkflowConnection?,
  val modelNode: WorkflowNode?,
  val config: AiModelConfig,
  val effectiveParameters: AiModelParameters,
  val role: AiModelRole,
  val timeoutMs: Int,
)

data class ResolvedToolBinding(
  val connection: WorkflowConnection,
  val sourceNode: WorkflowNode,
  val toolName: String,
  val description: String,
  val isMcp: Boolean,
  val mcpServer: McpServerConnection? = null,
  val mcpToolSummary: McpToolSummary? = null,
  val requiredArgs: List<String> = emptyList(),
  val permissionScope: String = "workspace_default",
  val requiresApproval: Boolean = false,
  val timeoutMs: Int = 15000,
)

data class AgentExecutionOutcome(
  val status: ExecutionStatus,
  val outputText: String = "",
  val errorMessage: String? = null,
  val requiresApprovalReason: String? = null,
  val approvalSummary: String? = null,
  val diagnostic: AgentModelDiagnostic? = null,
  val durationMs: Long = 0L,
  val skippedDisabledConnections: List<String> = emptyList(),
)

object AiAgentExecutionRuntime {

  fun resolveModelCandidates(
    agentNode: WorkflowNode,
    nodes: List<WorkflowNode>,
    connections: List<WorkflowConnection>,
    configuredModels: List<AiModelConfig>,
    routingPolicy: AiAgentRoutingPolicy,
    requiredCapability: AiCapability = AiCapability.CHAT,
  ): Pair<List<ResolvedAgentModelCandidate>, List<String>> {
    val byId = nodes.associateBy { it.id }
    val skippedDisabled = mutableListOf<String>()

    val modelEdges =
      connections
        .filter {
          it.targetId == agentNode.id &&
            (it.parsedConnectionType() == WorkflowConnectionType.AI_MODEL ||
              WorkflowGraphValidator.canonicalPortId(it.effectiveTargetPort) == "ai_model")
        }
        .sortedWith(compareBy<WorkflowConnection> { it.displayOrder }.thenBy { it.settings.priority }.thenBy { it.id })

    val resolved = mutableListOf<ResolvedAgentModelCandidate>()

    modelEdges.forEach { edge ->
      val modelNode = byId[edge.sourceId]
      if (!edge.enabled) {
        skippedDisabled += (modelNode?.label ?: edge.id)
        return@forEach
      }
      if (modelNode == null) return@forEach
      if (!modelNode.enabled) {
        skippedDisabled += modelNode.label
        return@forEach
      }

      val nodeCfg = modelNode.parsedConfigObject()
      val configId = nodeCfg.optString("aiModelConfigId").trim()
      val refName = modelNode.endpointOrExpression.trim()
      val matchedConfig =
        configuredModels.firstOrNull { configId.isNotEmpty() && it.id == configId }
          ?: configuredModels.firstOrNull { refName.isNotEmpty() && (it.id == refName || it.modelName.equals(refName, ignoreCase = true)) }
          ?: configuredModels.firstOrNull { modelNode.integrationId.isNotBlank() && it.providerId.equals(modelNode.integrationId, ignoreCase = true) }

      val syntheticOrMatched =
        matchedConfig ?: AiModelConfig(
          id = configId.ifBlank { modelNode.id },
          mode = com.example.domain.model.AiConnectionMode.CUSTOM,
          modelName = refName.ifBlank { nodeCfg.optString("modelName").ifBlank { "unconfigured" } },
          resolvedProviderName = modelNode.label,
          resolvedProtocol = AiProtocol.fromWire(nodeCfg.optString("protocol")),
          status = AiModelConnectionStatus.NOT_TESTED,
          isActive = false,
          hasKey = false,
        )

      val baseParams = modelNode.parsedModelParameters()
      val mergedParams = baseParams.mergeWith(edge.settings.parameterOverrides)
      val effectiveTimeout = edge.settings.timeoutMs ?: modelNode.timeoutMs.takeIf { it > 0 } ?: routingPolicy.executionTimeoutMs
      resolved +=
        ResolvedAgentModelCandidate(
          connection = edge,
          modelNode = modelNode,
          config = syntheticOrMatched,
          effectiveParameters = mergedParams,
          role = edge.settings.role,
          timeoutMs = effectiveTimeout,
        )
    }

    // Legacy fallback: only when NO AI_MODEL edges exist at all on the AI_AGENT
    if (modelEdges.isEmpty()) {
      val legacyRef = agentNode.endpointOrExpression.trim()
      val legacyCfg =
        if (legacyRef.isNotEmpty()) {
          configuredModels.firstOrNull { it.id == legacyRef || it.modelName.equals(legacyRef, ignoreCase = true) }
        } else {
          configuredModels.firstOrNull { it.isDefault && it.isUsableForInference }
            ?: configuredModels.firstOrNull { it.isUsableForInference }
        }
      if (legacyCfg != null) {
        resolved +=
          ResolvedAgentModelCandidate(
            connection = null,
            modelNode = null,
            config = legacyCfg,
            effectiveParameters = agentNode.parsedModelParameters(),
            role = AiModelRole.PRIMARY,
            timeoutMs = routingPolicy.executionTimeoutMs,
          )
      }
    }

    // Apply opt-in auto-selection ordering without changing non-auto explicit order
    val ordered =
      if (routingPolicy.autoSelectModel && resolved.size > 1) {
        resolved.withIndex().sortedWith(
          compareByDescending<IndexedValue<ResolvedAgentModelCandidate>> { (_, cand) ->
            var score = 0
            if (requiredCapability != AiCapability.CHAT && cand.config.supports(requiredCapability)) score += 100
            if (routingPolicy.preferredRole != null && cand.role == routingPolicy.preferredRole) score += 60
            if (routingPolicy.structuredOutput &&
              (cand.role == AiModelRole.STRUCTURED_OUTPUT || cand.effectiveParameters.jsonMode == true)
            ) {
              score += 40
            }
            if (cand.role == AiModelRole.PRIMARY) score += 10
            if (cand.config.isUsableForInference) score += 20
            score
          }.thenBy { it.index }
        ).map { it.value }
      } else {
        resolved
      }

    return ordered to skippedDisabled
  }

  fun resolveToolBindings(
    agentNode: WorkflowNode,
    nodes: List<WorkflowNode>,
    connections: List<WorkflowConnection>,
    mcpServers: List<McpServerConnection>,
    selectedMcpToolIds: Set<String>,
  ): Pair<List<ResolvedToolBinding>, List<String>> {
    val byId = nodes.associateBy { it.id }
    val errors = mutableListOf<String>()
    val bindings = mutableListOf<ResolvedToolBinding>()

    val toolEdges =
      connections
        .filter {
          it.targetId == agentNode.id &&
            it.enabled &&
            (it.parsedConnectionType() == WorkflowConnectionType.AI_TOOL ||
              it.parsedConnectionType() == WorkflowConnectionType.MCP_TOOL ||
              WorkflowGraphValidator.canonicalPortId(it.effectiveTargetPort) in setOf("ai_tool", "mcp_tool"))
        }
        .sortedWith(compareBy<WorkflowConnection> { it.displayOrder }.thenBy { it.settings.priority })

    toolEdges.forEach { edge ->
      val srcNode = byId[edge.sourceId] ?: return@forEach
      if (!srcNode.enabled) return@forEach

      val isMcp =
        srcNode.type == WorkflowNodeType.MCP_TOOL ||
          edge.parsedConnectionType() == WorkflowConnectionType.MCP_TOOL ||
          WorkflowGraphValidator.canonicalPortId(edge.effectiveTargetPort) == "mcp_tool"

      val nodeCfg = srcNode.parsedConfigObject()
      val timeout = edge.settings.timeoutMs ?: srcNode.timeoutMs.takeIf { it > 0 } ?: 15000

      if (isMcp) {
        val serverId =
          nodeCfg.optString("mcpServerId").ifBlank { srcNode.integrationId.trim() }
        val requestedToolName =
          edge.settings.customFields["toolName"].orEmpty()
            .ifBlank { nodeCfg.optString("toolName") }
            .ifBlank { srcNode.endpointOrExpression.trim() }

        val server =
          mcpServers.firstOrNull { it.serverId == serverId || it.name.equals(serverId, ignoreCase = true) }
        if (server == null) {
          errors += "MCP Server '${serverId.ifBlank { srcNode.label }}' not found for tool node '${srcNode.label}'."
          return@forEach
        }
        if (server.parsedStatus() != McpServerStatus.CONNECTED) {
          errors += "MCP Server '${server.name}' is ${server.parsedStatus().label}; connect and discover tools before running."
          return@forEach
        }

        val discovered = server.parsedTools()
        val chosenSummary =
          if (requestedToolName.isNotBlank()) {
            discovered.firstOrNull { it.name.equals(requestedToolName, ignoreCase = true) }
          } else {
            discovered.firstOrNull { tool ->
              val key = "${server.serverId}::${tool.name}"
              selectedMcpToolIds.isEmpty() || key in selectedMcpToolIds
            }
          }

        if (chosenSummary == null) {
          errors += "Tool '${requestedToolName.ifBlank { srcNode.label }}' was not discovered on connected MCP server '${server.name}'."
          return@forEach
        }

        if (selectedMcpToolIds.isNotEmpty()) {
          val composite = "${server.serverId}::${chosenSummary.name}"
          if (composite !in selectedMcpToolIds) {
            errors += "MCP tool '${chosenSummary.name}' is not enabled in AI Agent MCP tool permissions."
            return@forEach
          }
        }

        val requiredArgs = parseRequiredArgs(chosenSummary.inputSchemaSummary)
        bindings +=
          ResolvedToolBinding(
            connection = edge,
            sourceNode = srcNode,
            toolName = chosenSummary.name,
            description = chosenSummary.description,
            isMcp = true,
            mcpServer = server,
            mcpToolSummary = chosenSummary,
            requiredArgs = requiredArgs,
            permissionScope = edge.settings.permissionScope,
            requiresApproval = edge.settings.requiresApproval || server.requiresApproval,
            timeoutMs = timeout,
          )
      } else {
        val toolName =
          edge.settings.customFields["toolName"].orEmpty()
            .ifBlank { nodeCfg.optString("toolName") }
            .ifBlank { srcNode.label.lowercase().replace(Regex("[^a-z0-9_]+"), "_").trim('_') }
            .ifBlank { srcNode.id }
        val reqArr = nodeCfg.optJSONArray("requiredArgs")
        val requiredArgs =
          buildList {
            if (reqArr != null) {
              for (i in 0 until reqArr.length()) {
                val r = reqArr.optString(i).trim()
                if (r.isNotEmpty()) add(r)
              }
            }
          }
        bindings +=
          ResolvedToolBinding(
            connection = edge,
            sourceNode = srcNode,
            toolName = toolName,
            description = srcNode.configSummary.ifBlank { srcNode.type.label },
            isMcp = false,
            requiredArgs = requiredArgs,
            permissionScope = edge.settings.permissionScope,
            requiresApproval = edge.settings.requiresApproval || srcNode.type == WorkflowNodeType.ACTION_APP,
            timeoutMs = timeout,
          )
      }
    }

    return bindings to errors
  }

  private fun parseRequiredArgs(inputSchemaSummary: String): List<String> =
    runCatching {
      val clean = inputSchemaSummary.trim()
      if (!clean.startsWith("{")) return@runCatching emptyList()
      val obj = JSONObject(clean)
      val arr = obj.optJSONArray("required") ?: return@runCatching emptyList()
      buildList {
        for (i in 0 until arr.length()) {
          val v = arr.optString(i).trim()
          if (v.isNotEmpty()) add(v)
        }
      }
    }.getOrDefault(emptyList())

  suspend fun executeAgentNode(
    agentNode: WorkflowNode,
    nodes: List<WorkflowNode>,
    connections: List<WorkflowConnection>,
    configuredModels: List<AiModelConfig>,
    mcpServers: List<McpServerConnection>,
    selectedMcpToolIds: Set<String>,
    workspaceId: String,
    userId: String,
    contextValues: Map<String, String>,
    approvalPolicy: ApprovalPolicyConfig,
    approvedNodeIds: Set<String>,
    modelDelegate: AiAgentModelDelegate,
    toolDelegate: AiAgentToolDelegate,
    enforceApprovalGate: Boolean = true,
    requiredCapability: AiCapability = AiCapability.CHAT,
    agentDepth: Int = 0,
  ): AgentExecutionOutcome {
    val startedAt = System.currentTimeMillis()
    val routingPolicy = agentNode.parsedAgentRoutingPolicy()
    val agentCfgObj = agentNode.parsedConfigObject()
    val effectiveCap =
      agentCfgObj.optString("requiredCapability").trim().takeIf { it.isNotEmpty() }?.let { rawCap ->
        AiCapability.entries.firstOrNull { it.name.equals(rawCap, ignoreCase = true) || it.label.equals(rawCap, ignoreCase = true) }
      } ?: requiredCapability

    val (candidates, skippedModels) =
      resolveModelCandidates(
        agentNode = agentNode,
        nodes = nodes,
        connections = connections,
        configuredModels = configuredModels,
        routingPolicy = routingPolicy,
        requiredCapability = effectiveCap,
      )

    if (candidates.isEmpty()) {
      val detail =
        if (skippedModels.isNotEmpty()) {
          "All connected AI Models for '${agentNode.label}' are disabled (${skippedModels.joinToString(", ")})."
        } else {
          "No enabled AI Model connected to '${agentNode.label}'. Connect an AI Model node or configure a default provider."
        }
      return AgentExecutionOutcome(
        status = ExecutionStatus.FAILED,
        errorMessage = detail,
        durationMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L),
        skippedDisabledConnections = skippedModels,
      )
    }

    val (tools, toolSetupErrors) =
      resolveToolBindings(
        agentNode = agentNode,
        nodes = nodes,
        connections = connections,
        mcpServers = mcpServers,
        selectedMcpToolIds = selectedMcpToolIds,
      )
    if (toolSetupErrors.isNotEmpty()) {
      return AgentExecutionOutcome(
        status = ExecutionStatus.FAILED,
        errorMessage = AiProviderRegistry.sanitizeErrorForUi(toolSetupErrors.first(), modelDelegate.knownSecretsSnapshot()),
        durationMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L),
        skippedDisabledConnections = skippedModels,
      )
    }

    val byId = nodes.associateBy { it.id }
    val subAgentEdges = connections.filter {
      it.targetId == agentNode.id && it.enabled &&
        WorkflowGraphValidator.canonicalPortId(it.effectiveTargetPort) == "ai_agent" &&
        byId[it.sourceId]?.type == WorkflowNodeType.AI_AGENT && byId[it.sourceId]?.enabled == true
    }
    val subAgents = subAgentEdges.mapNotNull { edge -> byId[edge.sourceId]?.let { edge to it } }
    if (agentDepth >= MAX_AGENT_DEPTH && subAgents.isNotEmpty()) {
      return AgentExecutionOutcome(
        status = ExecutionStatus.FAILED,
        errorMessage = "AI Agent delegation exceeded the maximum depth of $MAX_AGENT_DEPTH.",
        durationMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L),
      )
    }

    // Approval gate: strictly un-bypassable when enforceApprovalGate is enabled
    if (enforceApprovalGate && agentNode.id !in approvedNodeIds) {
      val needsApproval =
        routingPolicy.requireApproval ||
          tools.any { it.requiresApproval } ||
          subAgents.any { (_, child) -> child.parsedAgentRoutingPolicy().requireApproval } ||
          WorkflowEngine.evaluateApprovalDecision(agentNode, approvalPolicy, contextValues) is ApprovalCheckOutcome.RequiresHumanApproval
      if (needsApproval) {
        val toolLabels = tools.joinToString(", ") { it.toolName }.ifBlank { "AI Agent action" }
        return AgentExecutionOutcome(
          status = ExecutionStatus.WAITING,
          requiresApprovalReason = "Human approval required before executing AI Agent '${agentNode.label}' ($toolLabels).",
          approvalSummary = "Agent: ${agentNode.label} • Tools: $toolLabels",
          durationMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L),
          skippedDisabledConnections = skippedModels,
        )
      }
    }

    // Resolve Memory bindings scoped cleanly by workspaceId + userId
    val memoryEdges =
      connections.filter {
        it.targetId == agentNode.id &&
          it.enabled &&
          (it.parsedConnectionType() == WorkflowConnectionType.MEMORY ||
            WorkflowGraphValidator.canonicalPortId(it.effectiveTargetPort) == "ai_memory") &&
          byId[it.sourceId]?.enabled != false
      }
    val memorySnippets =
      memoryEdges.flatMap { memEdge ->
        val memNodeCfg = byId[memEdge.sourceId]?.parsedConfigObject()
        val ns =
          memEdge.settings.memoryNamespace.takeIf { it != "default" }
            ?: memNodeCfg?.optString("namespace").orEmpty().ifBlank { memEdge.settings.memoryNamespace }
        val limit = memNodeCfg?.optInt("retrievalLimit", memEdge.settings.retrievalLimit) ?: memEdge.settings.retrievalLimit
        val retention = memNodeCfg?.optInt("retentionDays", memEdge.settings.retentionDays) ?: memEdge.settings.retentionDays
        AgentMemoryStore.readEntries(workspaceId, userId, ns, limit, retention).map { "[Memory:$ns] ${it.text}" }
      }

    val rawInstruction =
      agentNode.configSummary.ifBlank { agentNode.payloadTemplate }
        .ifBlank { "Process workflow input and return a concise result." }
    val resolvedUserPrompt = WorkflowEngine.resolveExpressions(rawInstruction, contextValues)

    val systemPrompt =
      buildString {
        append(agentCfgObj.optString("systemPrompt").ifBlank { "You are an LWflow workflow AI Agent." })
        val role = WorkflowEngine.resolveExpressions(agentCfgObj.optString("agentRole"), contextValues).trim()
        val description = WorkflowEngine.resolveExpressions(agentCfgObj.optString("agentDescription"), contextValues).trim()
        val nodeSystemInstructions = WorkflowEngine.resolveExpressions(
          agentCfgObj.optString("systemMessage").ifBlank { contextValues["agentSystemMessage"].orEmpty() },
          contextValues,
        ).trim()
        if (role.isNotBlank()) append("\n\nAgent role: ").append(role)
        if (description.isNotBlank()) append("\nAgent description: ").append(description)
        if (nodeSystemInstructions.isNotBlank()) append("\n\nAdditional system instructions:\n").append(nodeSystemInstructions)
        if (tools.isNotEmpty()) {
          append("\n\nAvailable tools (call via JSON {\"toolCall\":{\"name\":\"...\",\"arguments\":{...}}} if needed):\n")
          tools.forEach { t ->
            append("- ${t.toolName}: ${t.description}")
            if (t.requiredArgs.isNotEmpty()) append(" (required: ${t.requiredArgs.joinToString(", ")})")
            append('\n')
          }
        }
        if (subAgents.isNotEmpty()) {
          append("\n\nAvailable sub-agents (delegate via JSON {\"agentCall\":{\"name\":\"...\",\"task\":\"...\"}}):\n")
          subAgents.forEach { (_, child) ->
            append("- ").append(child.label).append(" [node id: ").append(child.id).append(']')
            child.parsedConfigObject().optString("agentDescription").takeIf { it.isNotBlank() }?.let { append(": ").append(it) }
            child.parsedConfigObject().optString("agentRole").takeIf { it.isNotBlank() }?.let { append(" (role: ").append(it).append(')') }
            append('\n')
          }
        }
        if (memorySnippets.isNotEmpty()) {
          append("\nWorkspace Memory Context:\n")
          memorySnippets.forEach { append(it).append('\n') }
        }
      }

    val conversationTurns = mutableListOf(AiChatTurn(isUser = true, text = resolvedUserPrompt))
    val fallbackTrail = mutableListOf<String>()
    val toolTrace = mutableListOf<String>()
    val knownSecrets = modelDelegate.knownSecretsSnapshot()
    var lastCandidateUsed = candidates.first()
    var finalAnswer = ""
    var totalToolCalls = 0
    var fallbackAttempts = 0
    var pendingSubAgentApproval: AgentExecutionOutcome? = null

    try {
      withTimeout(routingPolicy.executionTimeoutMs.toLong()) {
        for (iteration in 0 until routingPolicy.maxIterations) {
          var iterationResponse: AiGenerationResponse? = null
          var iterationError: String? = null

          var idx = 0
          while (idx < candidates.size) {
            val cand = candidates[idx]
            lastCandidateUsed = cand

            // Validate capability before network call
            if (effectiveCap != AiCapability.CHAT && !cand.config.supports(effectiveCap)) {
              val capMsg = "Model '${cand.config.modelName}' does not support capability ${effectiveCap.label}."
              iterationError = capMsg
              // Non-retryable capability mismatch
              break
            }

            // Validate Keystore secret
            if (cand.config.requiresApiKey && !modelDelegate.hasSecret(cand.config)) {
              iterationError = "Missing API Key in Keystore for model '${cand.config.modelName}'."
              // Non-retryable auth/credential error
              break
            }

            val result =
              modelDelegate.generate(
                config = cand.config,
                systemPrompt = systemPrompt,
                messages = conversationTurns.toList(),
                parameters = cand.effectiveParameters,
                expectJson = routingPolicy.structuredOutput,
                requiredCapability = effectiveCap,
                timeoutMs = cand.timeoutMs,
              )

            if (result.isSuccess) {
              iterationResponse = result.getOrThrow()
              if (idx > 0) {
                fallbackTrail += "${cand.config.modelName}: succeeded after fallback"
              }
              break
            } else {
              val err = result.exceptionOrNull()
              val classified = AiProviderRegistry.classifyError(err, knownSecrets)
              fallbackTrail += "${cand.config.modelName}: [${classified.category}] ${classified.sanitizedMessage}"
              iterationError = classified.sanitizedMessage

              val canFallback =
                routingPolicy.fallbackEnabled &&
                  classified.retryable &&
                  fallbackAttempts < routingPolicy.maxFallbackAttempts &&
                  (idx + 1) < candidates.size
              if (canFallback) {
                fallbackAttempts += 1
                idx += 1
              } else {
                break
              }
            }
          }

          if (iterationResponse == null) {
            throw IllegalStateException(iterationError ?: "AI Agent execution failed.")
          }

          val text = iterationResponse.text
          val requestedAgentCall = parseAgentCallJson(text)
          if (requestedAgentCall != null) {
            if (totalToolCalls >= routingPolicy.maxToolCalls) {
              finalAnswer = text
              break
            }
            val (requestedName, task) = requestedAgentCall
            val childBinding = subAgents.firstOrNull { (_, child) ->
              child.id.equals(requestedName, true) || child.label.equals(requestedName, true)
            } ?: throw IllegalStateException("Agent requested unauthorized or unconnected sub-agent '$requestedName'.")
            totalToolCalls += 1
            val child = childBinding.second
            val childApprovedIds = if (agentNode.id in approvedNodeIds) approvedNodeIds + child.id else approvedNodeIds
            val childOutcome = executeAgentNode(
              agentNode = child.copy(configSummary = task, payloadTemplate = task),
              nodes = nodes,
              connections = connections,
              configuredModels = configuredModels,
              mcpServers = mcpServers,
              selectedMcpToolIds = selectedMcpToolIds,
              workspaceId = workspaceId,
              userId = userId,
              contextValues = contextValues + ("agentTask" to task),
              approvalPolicy = approvalPolicy,
              approvedNodeIds = childApprovedIds,
              modelDelegate = modelDelegate,
              toolDelegate = toolDelegate,
              enforceApprovalGate = enforceApprovalGate,
              requiredCapability = effectiveCap,
              agentDepth = agentDepth + 1,
            )
            if (childOutcome.status == ExecutionStatus.WAITING) {
              pendingSubAgentApproval = childOutcome.copy(
                requiresApprovalReason = "Approval required for sub-agent '${child.label}': ${childOutcome.requiresApprovalReason.orEmpty()}",
                approvalSummary = "Coordinator: ${agentNode.label} • Sub-agent: ${child.label}",
                durationMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L),
              )
              break
            }
            if (childOutcome.status != ExecutionStatus.SUCCEEDED) {
              throw IllegalStateException(childOutcome.errorMessage ?: childOutcome.requiresApprovalReason ?: "Sub-agent '${child.label}' did not complete successfully.")
            }
            val childOutput = childOutcome.outputText.orEmpty()
            toolTrace += "${child.label}: ${childOutput.take(140)}"
            conversationTurns += AiChatTurn(isUser = false, text = text)
            conversationTurns += AiChatTurn(isUser = true, text = "Sub-agent '${child.label}' result: $childOutput")
            finalAnswer = childOutput
            continue
          }
          val requestedToolCall = parseToolCallJson(text)
          if (requestedToolCall == null || totalToolCalls >= routingPolicy.maxToolCalls) {
            finalAnswer = text
            break
          }

          val (toolName, toolArgs) = requestedToolCall
          val binding =
            tools.firstOrNull { it.toolName.equals(toolName, ignoreCase = true) }
              ?: throw IllegalStateException("Agent requested unauthorized or unconnected tool '$toolName'.")

          if (binding.permissionScope.equals("denied", ignoreCase = true)) {
            throw IllegalStateException("Tool '${binding.toolName}' permission scope denies execution.")
          }
          val missingArgs = binding.requiredArgs.filter { req -> !toolArgs.containsKey(req) || toolArgs[req]?.toString().isNullOrBlank() }
          if (missingArgs.isNotEmpty()) {
            throw IllegalArgumentException("Tool '${binding.toolName}' missing required schema arguments: ${missingArgs.joinToString(", ")}.")
          }

          totalToolCalls += 1
          val toolResultText =
            if (binding.isMcp && binding.mcpServer != null) {
              val res =
                withTimeout(binding.timeoutMs.toLong()) {
                  toolDelegate.callMcpTool(binding.mcpServer, binding.toolName, toolArgs, binding.timeoutMs)
                }
              if (!res.ok || res.isError) {
                throw IllegalStateException(AiProviderRegistry.sanitizeErrorForUi(res.errorMessage ?: "MCP tool '${binding.toolName}' failed", knownSecrets))
              }
              res.output.orEmpty().ifBlank { "ok" }
            } else {
              val resolvedUrl = WorkflowEngine.resolveExpressions(binding.sourceNode.endpointOrExpression, contextValues)
              val method =
                listOf("POST", "PUT", "PATCH", "DELETE", "GET")
                  .firstOrNull { binding.sourceNode.configSummary.trim().uppercase().startsWith(it) }
                  ?: "GET"
              if (binding.sourceNode.type == WorkflowNodeType.ACTION_HTTP && resolvedUrl.isNotBlank()) {
                val resp =
                  withTimeout(binding.timeoutMs.toLong()) {
                    toolDelegate.callHttpToolNode(binding.sourceNode, resolvedUrl, method, JSONObject(toolArgs).toString(), binding.timeoutMs)
                  }
                if (!resp.succeeded) {
                  throw IllegalStateException(resp.errorMessage ?: "HTTP tool '${binding.toolName}' returned ${resp.statusCode}")
                }
                resp.responseBody
              } else {
                throw IllegalStateException("Tool '${binding.toolName}' has no supported execution handler.")
              }
            }

          val sanitizedToolOut = AiProviderRegistry.sanitizeErrorForUi(toolResultText, knownSecrets)
          toolTrace += "${binding.toolName}: ${sanitizedToolOut.take(140)}"
          conversationTurns += AiChatTurn(isUser = false, text = text)
          conversationTurns += AiChatTurn(isUser = true, text = "Tool '${binding.toolName}' output: $sanitizedToolOut")
          finalAnswer = sanitizedToolOut
        }
      }

      pendingSubAgentApproval?.let { return it }

      // Persist turn to writable AI_MEMORY nodes under workspaceId::userId isolation
      memoryEdges.forEach { memEdge ->
        val memNodeCfg = byId[memEdge.sourceId]?.parsedConfigObject()
        val ns =
          memEdge.settings.memoryNamespace.takeIf { it != "default" }
            ?: memNodeCfg?.optString("namespace").orEmpty().ifBlank { memEdge.settings.memoryNamespace }
        val mode = memNodeCfg?.optString("memoryMode").orEmpty().ifBlank { memEdge.settings.memoryMode }
        AgentMemoryStore.appendEntry(workspaceId, userId, ns, mode, "Q: $resolvedUserPrompt | A: ${finalAnswer.take(400)}")
      }

      val duration = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
      val cleanOut = AiProviderRegistry.sanitizeErrorForUi(finalAnswer, knownSecrets)
      return AgentExecutionOutcome(
        status = ExecutionStatus.SUCCEEDED,
        outputText = cleanOut,
        durationMs = duration,
        skippedDisabledConnections = skippedModels,
        diagnostic =
          AgentModelDiagnostic(
            nodeId = agentNode.id,
            connectionId = lastCandidateUsed.connection?.id,
            providerName = lastCandidateUsed.config.resolvedProviderName,
            modelName = lastCandidateUsed.config.modelName,
            role = lastCandidateUsed.role,
            durationMs = duration,
            fallbackUsed = fallbackAttempts > 0,
            fallbackTrail = fallbackTrail,
            toolTrace = toolTrace,
          ),
      )
    } catch (e: Exception) {
      val duration = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
      val cleanErr = AiProviderRegistry.sanitizeErrorForUi(e.message ?: "AI Agent execution failed", knownSecrets)
      return AgentExecutionOutcome(
        status = ExecutionStatus.FAILED,
        errorMessage = cleanErr,
        durationMs = duration,
        skippedDisabledConnections = skippedModels,
        diagnostic =
          AgentModelDiagnostic(
            nodeId = agentNode.id,
            connectionId = lastCandidateUsed.connection?.id,
            providerName = lastCandidateUsed.config.resolvedProviderName,
            modelName = lastCandidateUsed.config.modelName,
            role = lastCandidateUsed.role,
            durationMs = duration,
            fallbackUsed = fallbackAttempts > 0,
            fallbackTrail = fallbackTrail,
            toolTrace = toolTrace,
            sanitizedError = cleanErr,
          ),
      )
    }
  }

  suspend fun executeStandaloneModelNode(
    modelNode: WorkflowNode,
    configuredModels: List<AiModelConfig>,
    prompt: String,
    modelDelegate: AiAgentModelDelegate,
    requiredCapability: AiCapability = AiCapability.CHAT,
  ): AgentExecutionOutcome {
    val startedAt = System.currentTimeMillis()
    val cfg = modelNode.parsedConfigObject()
    val cfgId = cfg.optString("aiModelConfigId").trim()
    val refName = modelNode.endpointOrExpression.trim()
    val config =
      configuredModels.firstOrNull { cfgId.isNotEmpty() && it.id == cfgId }
        ?: configuredModels.firstOrNull { refName.isNotEmpty() && (it.id == refName || it.modelName.equals(refName, ignoreCase = true)) }
        ?: configuredModels.firstOrNull { it.isUsableForInference }
        ?: return AgentExecutionOutcome(
          status = ExecutionStatus.FAILED,
          errorMessage = "No connected AI Model found for '${modelNode.label}'. Open AI Models or bind a model in Setup.",
          durationMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L),
        )

    if (requiredCapability != AiCapability.CHAT && !config.supports(requiredCapability)) {
      return AgentExecutionOutcome(
        status = ExecutionStatus.FAILED,
        errorMessage = "Model '${config.modelName}' does not support capability ${requiredCapability.label}.",
        durationMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L),
      )
    }
    if (config.requiresApiKey && !modelDelegate.hasSecret(config)) {
      return AgentExecutionOutcome(
        status = ExecutionStatus.FAILED,
        errorMessage = "API Key for '${config.modelName}' is missing from Keystore.",
        durationMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L),
      )
    }

    val params = modelNode.parsedModelParameters()
    val timeoutMs = modelNode.timeoutMs.coerceIn(1000, 300000)
    val res =
      modelDelegate.generate(
        config = config,
        systemPrompt = cfg.optString("systemPrompt").ifBlank { "You are an LWflow workflow AI Model step." },
        messages = listOf(AiChatTurn(isUser = true, text = prompt.ifBlank { "Generate concise summary." })),
        parameters = params,
        expectJson = params.jsonMode == true,
        requiredCapability = requiredCapability,
        timeoutMs = timeoutMs,
      )

    val duration = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
    val knownSecrets = modelDelegate.knownSecretsSnapshot()
    return if (res.isSuccess) {
      AgentExecutionOutcome(
        status = ExecutionStatus.SUCCEEDED,
        outputText = AiProviderRegistry.sanitizeErrorForUi(res.getOrThrow().text, knownSecrets),
        durationMs = duration,
        diagnostic =
          AgentModelDiagnostic(
            nodeId = modelNode.id,
            providerName = config.resolvedProviderName,
            modelName = config.modelName,
            role = AiModelRole.PRIMARY,
            durationMs = duration,
            fallbackUsed = false,
          ),
      )
    } else {
      val classified = AiProviderRegistry.classifyError(res.exceptionOrNull(), knownSecrets)
      AgentExecutionOutcome(
        status = ExecutionStatus.FAILED,
        errorMessage = classified.sanitizedMessage,
        durationMs = duration,
        diagnostic =
          AgentModelDiagnostic(
            nodeId = modelNode.id,
            providerName = config.resolvedProviderName,
            modelName = config.modelName,
            role = AiModelRole.PRIMARY,
            durationMs = duration,
            fallbackUsed = false,
            sanitizedError = classified.sanitizedMessage,
          ),
      )
    }
  }

  private fun parseToolCallJson(text: String): Pair<String, Map<String, Any>>? {
    val trimmed = text.trim()
    val start = trimmed.indexOf('{')
    val end = trimmed.lastIndexOf('}')
    if (start < 0 || end <= start) return null
    return runCatching {
      val root = JSONObject(trimmed.substring(start, end + 1))
      val callObj = root.optJSONObject("toolCall") ?: return@runCatching null
      val name = callObj.optString("name").trim()
      if (name.isEmpty()) return@runCatching null
      val argsObj = callObj.optJSONObject("arguments") ?: JSONObject()
      val map = linkedMapOf<String, Any>()
      argsObj.keys().forEach { k ->
        val v = argsObj.opt(k)
        if (v != null && v != JSONObject.NULL) {
          map[k] = when (v) {
            is JSONArray -> v.toString()
            is JSONObject -> v.toString()
            else -> v
          }
        }
      }
      name to map
    }.getOrNull()
  }

  private fun parseAgentCallJson(text: String): Pair<String, String>? {
    val trimmed = text.trim()
    val start = trimmed.indexOf('{')
    val end = trimmed.lastIndexOf('}')
    if (start < 0 || end <= start) return null
    return runCatching {
      val call = JSONObject(trimmed.substring(start, end + 1)).optJSONObject("agentCall") ?: return@runCatching null
      val name = call.optString("name").trim()
      val task = call.optString("task").trim()
      if (name.isBlank() || task.isBlank()) null else name to task
    }.getOrNull()
  }

  private const val MAX_AGENT_DEPTH = 5
}
