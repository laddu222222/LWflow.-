package com.example.domain.engine

import com.example.domain.model.ApprovalMode
import com.example.domain.model.ApprovalPolicyConfig
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.DashboardMetrics
import com.example.domain.model.ExecutionStatus
import com.example.domain.model.McpServerConnection
import com.example.domain.model.WorkflowConnection
import com.example.domain.model.WorkflowDocument
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import com.example.domain.model.WorkflowStatus
import com.example.domain.model.WorkflowValidationIssue
import com.example.domain.model.WorkflowValidationResult
import com.example.domain.model.WorkflowExecution
import java.util.Calendar

sealed interface ApprovalCheckOutcome {
  data object AutoApproved : ApprovalCheckOutcome
  data class RequiresHumanApproval(val reason: String) : ApprovalCheckOutcome
}

object WorkflowEngine {
  fun validateWorkflow(
    nodes: List<WorkflowNode>,
    connections: List<WorkflowConnection>,
    strictRequiredFields: Boolean = false,
  ): WorkflowValidationResult {
    val issues = mutableListOf<WorkflowValidationIssue>()

    if (nodes.isEmpty()) {
      issues += WorkflowValidationIssue(null, "Add at least one trigger node to begin building.", isBlocking = true)
      return WorkflowValidationResult(issues)
    }

    val triggers = nodes.filter { it.type.isTrigger }
    if (triggers.isEmpty()) {
      issues += WorkflowValidationIssue(null, "Workflow needs at least one Trigger node.", isBlocking = true)
    }

    issues += WorkflowGraphValidator.validateGraph(nodes, connections)

    // Reachability / orphan check when graph has more than 1 node
    if (nodes.size > 1) {
      val connectedIds = connections.flatMap { listOf(it.sourceId, it.targetId) }.toSet()
      nodes.filter { it.id !in connectedIds }.forEach { orphan ->
        issues +=
          WorkflowValidationIssue(
            orphan.id,
            "'${orphan.label}' is not connected to any other node.",
            isBlocking = false,
          )
      }
    }

    // Universal schema validation across all 21 node types + 40 catalog nodes
    nodes.forEach { node ->
      val snapshot = NodeConfigurationEngine.readSnapshot(node)
      val schemaErrors = NodeConfigurationEngine.validateNode(node, snapshot)
      schemaErrors.forEach { err ->
        val rawValue = snapshot.values[err.key].orEmpty().trim()
        val isAiModelWithConfigId =
          node.type == WorkflowNodeType.AI_MODEL &&
            err.key == "modelName" &&
            runCatching { node.parsedConfigObject().optString("aiModelConfigId") }.getOrDefault("").isNotBlank()
        if (isAiModelWithConfigId) return@forEach

        val isEmptyRequiredDraft =
          err.key !in setOf("label", "_catalogStatus") &&
            rawValue.isEmpty() &&
            !strictRequiredFields
        val isBlocking = if (isEmptyRequiredDraft) false else err.isBlocking
        issues +=
          WorkflowValidationIssue(
            nodeId = node.id,
            message =
              if (err.key == "_catalogStatus") err.message
              else "'${node.label}': ${err.message}",
            isBlocking = isBlocking,
          )
      }
    }

    return WorkflowValidationResult(issues)
  }

  fun topologicalOrder(
    nodes: List<WorkflowNode>,
    connections: List<WorkflowConnection>,
  ): List<WorkflowNode> {
    if (nodes.isEmpty()) return emptyList()
    val byId = nodes.associateBy { it.id }
    val inDegree = nodes.associate { it.id to 0 }.toMutableMap()
    val outgoing = mutableMapOf<String, MutableList<String>>()
    val flowEdges = connections.filter { !it.parsedConnectionType().isAiResource && it.enabled }
    for (edge in flowEdges) {
      if (edge.sourceId in byId && edge.targetId in byId && edge.sourceId != edge.targetId) {
        outgoing.getOrPut(edge.sourceId) { mutableListOf() }.add(edge.targetId)
        inDegree[edge.targetId] = (inDegree[edge.targetId] ?: 0) + 1
      }
    }
    val queue =
      ArrayDeque(
        nodes
          .filter { (inDegree[it.id] ?: 0) == 0 }
          .sortedBy {
            when {
              it.type.isTrigger -> 0
              it.type.isAiResourceNode -> 2
              else -> 1
            }
          }
          .map { it.id }
      )
    val ordered = mutableListOf<WorkflowNode>()
    val seen = mutableSetOf<String>()
    while (queue.isNotEmpty()) {
      val id = queue.removeFirst()
      if (!seen.add(id)) continue
      byId[id]?.let { ordered += it }
      for (next in outgoing[id].orEmpty()) {
        val nextDeg = (inDegree[next] ?: 1) - 1
        inDegree[next] = nextDeg
        if (nextDeg <= 0) {
          queue.addLast(next)
        }
      }
    }
    nodes.filter { it.id !in seen }.forEach { ordered += it }
    return ordered
  }

  /**
   * Computes tidy layered node coordinates (left-to-right topological columns) for Canvas Auto-Layout.
   */
  fun autoLayoutNodes(
    nodes: List<WorkflowNode>,
    connections: List<WorkflowConnection>,
  ): List<WorkflowNode> {
    if (nodes.isEmpty()) return emptyList()
    val flowEdges = connections.filter { !it.parsedConnectionType().isAiResource }
    val resourceEdges = connections.filter { it.parsedConnectionType().isAiResource }
    val ordered = topologicalOrder(nodes, flowEdges)
    val layerById = mutableMapOf<String, Int>()
    val incomingFlowByTarget = flowEdges.groupBy { it.targetId }.mapValues { entry -> entry.value.map { it.sourceId } }
    val outgoingResourceBySource = resourceEdges.groupBy { it.sourceId }.mapValues { entry -> entry.value.map { it.targetId } }

    for (node in ordered) {
      val flowParents = incomingFlowByTarget[node.id].orEmpty()
      if (flowParents.isNotEmpty()) {
        layerById[node.id] = (flowParents.maxOfOrNull { layerById[it] ?: 0 } ?: 0) + 1
      } else if (!node.type.isAiResourceNode) {
        layerById[node.id] = 0
      }
    }
    // Position unlayered AI resource sub-nodes directly below their consumer Agent (n8n style)
    val subNodesByConsumer = mutableMapOf<String, MutableList<WorkflowNode>>()
    val unattachedSubNodes = mutableListOf<WorkflowNode>()
    nodes.filter { it.id !in layerById }.forEach { resNode ->
      val consumerId = outgoingResourceBySource[resNode.id].orEmpty().firstOrNull { it in layerById }
      if (consumerId != null) {
        subNodesByConsumer.getOrPut(consumerId) { mutableListOf() } += resNode
      } else {
        unattachedSubNodes += resNode
        layerById[resNode.id] = 0
      }
    }

    val flowOrdered =
      ordered
        .filter { it.id in layerById }
        .sortedWith(compareBy<WorkflowNode>({ layerById[it.id] ?: Int.MAX_VALUE }, { if (it.type.isTrigger) 0 else 1 }))

    val rowCounterByLayer = mutableMapOf<Int, Int>()
    val basePositions = mutableMapOf<String, Pair<Float, Float>>()
    for (node in flowOrdered) {
      val layer = layerById[node.id] ?: continue
      val row = rowCounterByLayer[layer] ?: 0
      rowCounterByLayer[layer] = row + 1
      basePositions[node.id] = (72f + layer * 240f) to (96f + row * 175f)
    }

    subNodesByConsumer.forEach { (consumerId, subList) ->
      val (agentX, agentY) = basePositions[consumerId] ?: (312f to 96f)
      val subSpacingX = 160f
      val startX = agentX - ((subList.size - 1) * subSpacingX) / 2f + 24f
      subList.forEachIndexed { idx, subNode ->
        basePositions[subNode.id] = (startX + idx * subSpacingX).coerceAtLeast(36f) to (agentY + 150f)
      }
    }

    val sequencedResult = mutableListOf<WorkflowNode>()
    val emittedIds = mutableSetOf<String>()
    for (node in flowOrdered) {
      if (emittedIds.add(node.id)) {
        val pos = basePositions[node.id] ?: (72f to 96f)
        sequencedResult += node.copy(posX = pos.first, posY = pos.second)
      }
      subNodesByConsumer[node.id].orEmpty().forEach { subNode ->
        if (emittedIds.add(subNode.id)) {
          val pos = basePositions[subNode.id] ?: (72f to 246f)
          sequencedResult += subNode.copy(posX = pos.first, posY = pos.second)
        }
      }
    }
    nodes.forEach { node ->
      if (emittedIds.add(node.id)) {
        val pos = basePositions[node.id] ?: (72f to 96f)
        sequencedResult += node.copy(posX = pos.first, posY = pos.second)
      }
    }
    return sequencedResult
  }

  /**
   * Evaluates Human / Auto / Conditional approval policies cleanly before external side effects.
   */
  fun evaluateApprovalDecision(
    node: WorkflowNode,
    policy: ApprovalPolicyConfig,
    runtimeValues: Map<String, String> = emptyMap(),
  ): ApprovalCheckOutcome {
    val snapshot = NodeConfigurationEngine.readSnapshot(node)
    val httpMethod = snapshot.values["method"].orEmpty().trim().uppercase()
    val httpBody = snapshot.values["body"].orEmpty().trim()
    val httpUrl = snapshot.values["url"].orEmpty().ifBlank { node.endpointOrExpression }.trim()
    val isExplicitApprovalGate =
      node.type == WorkflowNodeType.ERROR_HANDLER && snapshot.values["handlerMode"] == "approval_gate"

    val isReadOnlyApp =
      node.type == WorkflowNodeType.ACTION_APP &&
        node.parsedConfigObject().optBoolean("isReadOnly", false) &&
        !node.parsedConfigObject().optBoolean("requiresExplicitApproval", false)

    val isSideEffectNode =
      isExplicitApprovalGate ||
        (node.type == WorkflowNodeType.ACTION_APP && !isReadOnlyApp) ||
        node.type == WorkflowNodeType.MCP_TOOL ||
        node.type == WorkflowNodeType.AI_AGENT ||
        (node.type == WorkflowNodeType.ACTION_HTTP &&
          httpMethod != "GET" &&
          httpMethod != "HEAD" &&
          httpBody.let { it.isNotEmpty() && it != "{}" })

    if (!isSideEffectNode) return ApprovalCheckOutcome.AutoApproved

    return when (policy.mode) {
      ApprovalMode.HUMAN ->
        ApprovalCheckOutcome.RequiresHumanApproval(
          "Human Approval policy requires review before executing '${node.label}'."
        )
      ApprovalMode.AUTO -> {
        val isReadOnlyHttp = node.type == WorkflowNodeType.ACTION_HTTP && (httpMethod == "GET" || httpMethod == "HEAD")
        val isTrustedHttps = httpUrl.startsWith("https://")
        when {
          (isReadOnlyHttp || isReadOnlyApp) && policy.autoApproveReadOnly -> ApprovalCheckOutcome.AutoApproved
          !policy.pauseOnMutations && (!isTrustedHttps || policy.autoApproveTrustedHttps) ->
            ApprovalCheckOutcome.AutoApproved
          node.type == WorkflowNodeType.ACTION_HTTP && policy.autoApproveTrustedHttps && isTrustedHttps ->
            ApprovalCheckOutcome.AutoApproved
          else ->
            ApprovalCheckOutcome.RequiresHumanApproval(
              "Auto Approval escalated mutating step '${node.label}' (${node.type.label}) for safety review."
            )
        }
      }
      ApprovalMode.CONDITIONAL -> {
        val values =
          runtimeValues +
            mapOf(
              "nodeType" to node.type.wireValue,
              "label" to node.label,
              "risk" to
                when {
                  isExplicitApprovalGate -> snapshot.values["riskLevel"].orEmpty().ifBlank { "medium" }
                  isReadOnlyApp -> "low"
                  node.type == WorkflowNodeType.ACTION_HTTP && (httpMethod == "GET" || httpMethod == "HEAD") -> "low"
                  else -> "medium"
                },
            )
        if (evaluateCondition(policy.conditionalExpression, values)) {
          ApprovalCheckOutcome.AutoApproved
        } else {
          ApprovalCheckOutcome.RequiresHumanApproval(
            "Conditional rule '${policy.conditionalExpression}' was not satisfied for '${node.label}'."
          )
        }
      }
    }
  }

  private val jsonTokenRegex = Regex("""\{\{\s*\${'$'}json\.([a-zA-Z0-9_.-]+)\s*\}\}""")
  private val nowTokenRegex = Regex("""\{\{\s*\${'$'}now\s*\}\}""")
  private val inputTokenRegex = Regex("""\{\{\s*\${'$'}input\s*\}\}""")

  private fun traverseJsonPath(rawJson: String?, parts: List<String>): String? {
    val clean = rawJson?.trim().orEmpty()
    if (clean.isEmpty() || parts.isEmpty()) return null
    var current: Any? =
      when {
        clean.startsWith("{") -> runCatching { org.json.JSONObject(clean) }.getOrNull()
        clean.startsWith("[") -> runCatching { org.json.JSONArray(clean) }.getOrNull()
        else -> null
      } ?: return null

    for (part in parts) {
      current =
        when (current) {
          is org.json.JSONObject -> if (current.has(part)) current.opt(part) else return null
          is org.json.JSONArray -> {
            val idx = part.toIntOrNull() ?: return null
            if (idx in 0 until current.length()) current.opt(idx) else return null
          }
          else -> return null
        }
    }
    return when (current) {
      null, org.json.JSONObject.NULL -> null
      else -> current.toString()
    }
  }

  private fun resolveJsonDotPath(path: String, values: Map<String, String>): String? {
    values[path]?.let { return it }
    if (!path.contains('.')) {
      return traverseJsonPath(values["input"], listOf(path))
    }
    val parts = path.split('.').filter { it.isNotBlank() }
    if (parts.isEmpty()) return null
    val head = parts.first()
    val tail = parts.drop(1)
    values[head]?.let { headRaw ->
      traverseJsonPath(headRaw, tail)?.let { return it }
    }
    values["input"]?.let { inputRaw ->
      traverseJsonPath(inputRaw, parts)?.let { return it }
    }
    return null
  }

  fun currentUtcIsoTimestamp(): String =
    java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply {
      timeZone = java.util.TimeZone.getTimeZone("UTC")
    }.format(java.util.Date())

  fun resolveExpressions(template: String, values: Map<String, String>): String {
    if (template.isEmpty()) return template
    var result =
      nowTokenRegex.replace(template) {
        values["now"] ?: currentUtcIsoTimestamp()
      }
    result =
      inputTokenRegex.replace(result) { match ->
        values["input"] ?: match.value
      }
    if (values.isEmpty()) return result
    return jsonTokenRegex.replace(result) { match ->
      val path = match.groupValues[1]
      resolveJsonDotPath(path, values) ?: match.value
    }
  }

  fun evaluateCondition(expression: String, values: Map<String, String>): Boolean {
    val resolved = resolveExpressions(expression, values).trim()
    if (resolved.isEmpty()) return true
    if (resolved.equals("false", ignoreCase = true) || resolved == "0") return false
    if (resolved.equals("true", ignoreCase = true)) return true

    fun splitAndCompare(op: String, block: (String, String) -> Boolean): Boolean? {
      val idx = resolved.indexOf(op)
      if (idx <= 0) return null
      val lhs = resolved.substring(0, idx).trim().trim('"', '\'')
      val rhs = resolved.substring(idx + op.length).trim().trim('"', '\'')
      return block(lhs, rhs)
    }

    splitAndCompare("!=") { l, r -> l != r }?.let { return it }
    splitAndCompare("==") { l, r -> l == r }?.let { return it }
    splitAndCompare(">=") { l, r ->
      val ln = l.toDoubleOrNull()
      val rn = r.toDoubleOrNull()
      if (ln != null && rn != null) ln >= rn else l >= r
    }?.let { return it }
    splitAndCompare("<=") { l, r ->
      val ln = l.toDoubleOrNull()
      val rn = r.toDoubleOrNull()
      if (ln != null && rn != null) ln <= rn else l <= r
    }?.let { return it }
    splitAndCompare(">") { l, r ->
      val ln = l.toDoubleOrNull()
      val rn = r.toDoubleOrNull()
      if (ln != null && rn != null) ln > rn else l > r
    }?.let { return it }
    splitAndCompare("<") { l, r ->
      val ln = l.toDoubleOrNull()
      val rn = r.toDoubleOrNull()
      if (ln != null && rn != null) ln < rn else l < r
    }?.let { return it }

    val containsIdx = resolved.indexOf("contains", ignoreCase = true)
    if (containsIdx > 0) {
      val lhs = resolved.substring(0, containsIdx).trim().trim('"', '\'')
      val rhs = resolved.substring(containsIdx + "contains".length).trim().trim('"', '\'')
      return lhs.contains(rhs, ignoreCase = true)
    }
    return true
  }

  fun computeMetrics(
    workflows: List<WorkflowDocument>,
    executions: List<WorkflowExecution>,
    connections: List<ConnectedAccount>,
    mcpServers: List<McpServerConnection>,
    nowEpochMs: Long = System.currentTimeMillis(),
  ): DashboardMetrics {
    val startOfDaySec =
      Calendar.getInstance().apply {
        timeInMillis = nowEpochMs
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }.timeInMillis / 1000L

    val activeWorkflows = workflows.count { it.parsedStatus() == WorkflowStatus.ACTIVE }
    val todayRuns = executions.filter { (it.startedAt?.seconds ?: 0L) >= startOfDaySec }
    val succeeded = executions.count { it.parsedStatus() == ExecutionStatus.SUCCEEDED }
    val failed = executions.count { it.parsedStatus() == ExecutionStatus.FAILED }
    val activeConnections = connections.count { it.status == "connected" || it.status == "expiring" }

    return DashboardMetrics(
      totalWorkflows = workflows.size,
      activeWorkflows = activeWorkflows,
      executionsToday = todayRuns.size,
      succeededExecutions = succeeded,
      failedExecutions = failed,
      connectedApps = activeConnections,
      mcpServersCount = mcpServers.size,
    )
  }
}
