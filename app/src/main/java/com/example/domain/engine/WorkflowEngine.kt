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

    val nodeIds = nodes.map { it.id }.toSet()
    connections.forEach { edge ->
      if (edge.sourceId == edge.targetId) {
        issues += WorkflowValidationIssue(edge.sourceId, "Self-loop connection detected on node.", isBlocking = true)
      }
      if (edge.sourceId !in nodeIds || edge.targetId !in nodeIds) {
        issues += WorkflowValidationIssue(null, "Broken connection references a deleted node.", isBlocking = true)
      }
    }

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

    // Node-specific configuration checks
    nodes.forEach { node ->
      if (node.label.isBlank()) {
        issues += WorkflowValidationIssue(node.id, "Node label cannot be blank.", isBlocking = true)
      }
      when (node.type) {
        WorkflowNodeType.ACTION_HTTP -> {
          val url = node.endpointOrExpression.trim()
          if (
            url.isNotEmpty() &&
              !url.startsWith("https://") &&
              !url.startsWith("http://localhost") &&
              !url.startsWith("http://127.0.0.1") &&
              !url.startsWith("http://10.0.2.2")
          ) {
            issues +=
              WorkflowValidationIssue(
                node.id,
                "'${node.label}' should use HTTPS for production endpoints.",
                isBlocking = true,
              )
          }
        }
        WorkflowNodeType.TRIGGER_SCHEDULE -> {
          if (node.endpointOrExpression.isBlank()) {
            issues +=
              WorkflowValidationIssue(
                node.id,
                "'${node.label}' needs a cron expression or interval (e.g. 0 * * * *).",
                isBlocking = false,
              )
          }
        }
        WorkflowNodeType.AI_MODEL,
        WorkflowNodeType.AI_AGENT -> {
          if (node.configSummary.isBlank() && node.payloadTemplate.isBlank()) {
            issues +=
              WorkflowValidationIssue(
                node.id,
                "'${node.label}' needs a prompt or instruction.",
                isBlocking = false,
              )
          }
        }
        else -> Unit
      }
    }

    // Simple cycle detection (DFS)
    val adjacency = connections.groupBy { it.sourceId }.mapValues { entry -> entry.value.map { it.targetId } }
    val visiting = mutableSetOf<String>()
    val visited = mutableSetOf<String>()
    fun hasCycle(current: String): Boolean {
      if (current in visiting) return true
      if (current in visited) return false
      visiting += current
      for (next in adjacency[current].orEmpty()) {
        if (hasCycle(next)) return true
      }
      visiting -= current
      visited += current
      return false
    }
    if (nodes.any { hasCycle(it.id) }) {
      issues += WorkflowValidationIssue(null, "Workflow graph contains a cycle; use a Loop node instead of cyclic edges.", isBlocking = true)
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
    for (edge in connections) {
      if (edge.sourceId in byId && edge.targetId in byId && edge.sourceId != edge.targetId) {
        outgoing.getOrPut(edge.sourceId) { mutableListOf() }.add(edge.targetId)
        inDegree[edge.targetId] = (inDegree[edge.targetId] ?: 0) + 1
      }
    }
    val queue = ArrayDeque(nodes.filter { (inDegree[it.id] ?: 0) == 0 }.sortedBy { if (it.type.isTrigger) 0 else 1 }.map { it.id })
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
    val ordered = topologicalOrder(nodes, connections)
    val layerById = mutableMapOf<String, Int>()
    val incomingByTarget = connections.groupBy { it.targetId }.mapValues { entry -> entry.value.map { it.sourceId } }
    for (node in ordered) {
      val parents = incomingByTarget[node.id].orEmpty()
      val layer = if (parents.isEmpty()) 0 else (parents.maxOfOrNull { layerById[it] ?: 0 } ?: 0) + 1
      layerById[node.id] = layer
    }
    val rowCounterByLayer = mutableMapOf<Int, Int>()
    return nodes.map { node ->
      val layer = layerById[node.id] ?: 0
      val row = rowCounterByLayer[layer] ?: 0
      rowCounterByLayer[layer] = row + 1
      node.copy(
        posX = 72f + layer * 230f,
        posY = 96f + row * 165f,
      )
    }
  }

  /**
   * Evaluates Human / Auto / Conditional approval policies cleanly before external side effects.
   */
  fun evaluateApprovalDecision(
    node: WorkflowNode,
    policy: ApprovalPolicyConfig,
    runtimeValues: Map<String, String> = emptyMap(),
  ): ApprovalCheckOutcome {
    val isSideEffectNode =
      node.type == WorkflowNodeType.ACTION_APP ||
        node.type == WorkflowNodeType.MCP_TOOL ||
        node.type == WorkflowNodeType.AI_AGENT ||
        (node.type == WorkflowNodeType.ACTION_HTTP &&
          !node.configSummary.trim().uppercase().startsWith("GET") &&
          node.payloadTemplate.trim().let { it.isNotEmpty() && it != "{}" })

    if (!isSideEffectNode) return ApprovalCheckOutcome.AutoApproved

    return when (policy.mode) {
      ApprovalMode.HUMAN ->
        ApprovalCheckOutcome.RequiresHumanApproval(
          "Human Approval policy requires review before executing '${node.label}'."
        )
      ApprovalMode.AUTO -> {
        val method = node.configSummary.trim().uppercase()
        val isReadOnlyHttp = node.type == WorkflowNodeType.ACTION_HTTP && method.startsWith("GET")
        val isTrustedHttps = node.endpointOrExpression.trim().startsWith("https://")
        when {
          isReadOnlyHttp && policy.autoApproveReadOnly -> ApprovalCheckOutcome.AutoApproved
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
              "risk" to if (node.type == WorkflowNodeType.ACTION_HTTP && node.configSummary.trim().uppercase().startsWith("GET")) "low" else "medium",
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

  private val jsonTokenRegex = Regex("""\{\{\s*\${'$'}json\.([a-zA-Z0-9_-]+)\s*\}\}""")

  fun resolveExpressions(template: String, values: Map<String, String>): String {
    if (template.isEmpty() || values.isEmpty()) return template
    return jsonTokenRegex.replace(template) { match ->
      val key = match.groupValues[1]
      values[key] ?: match.value
    }
  }

  fun evaluateCondition(expression: String, values: Map<String, String>): Boolean {
    val resolved = resolveExpressions(expression, values).trim()
    if (resolved.isEmpty()) return true
    if (resolved.equals("false", ignoreCase = true) || resolved == "0") return false
    if (resolved.equals("true", ignoreCase = true)) return true
    val neqIdx = resolved.indexOf("!=")
    if (neqIdx > 0) {
      val lhs = resolved.substring(0, neqIdx).trim().trim('"', '\'')
      val rhs = resolved.substring(neqIdx + 2).trim().trim('"', '\'')
      return lhs != rhs
    }
    val eqIdx = resolved.indexOf("==")
    if (eqIdx > 0) {
      val lhs = resolved.substring(0, eqIdx).trim().trim('"', '\'')
      val rhs = resolved.substring(eqIdx + 2).trim().trim('"', '\'')
      return lhs == rhs
    }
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
