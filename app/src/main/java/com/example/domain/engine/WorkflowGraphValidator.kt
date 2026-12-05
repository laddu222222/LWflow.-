package com.example.domain.engine

import com.example.domain.model.AiAgentRoutingPolicy
import com.example.domain.model.AiModelConnectionSettings
import com.example.domain.model.AiModelRole
import com.example.domain.model.NodePortSpec
import com.example.domain.model.PortDirection
import com.example.domain.model.SecretSanitizer
import com.example.domain.model.WorkflowConnection
import com.example.domain.model.WorkflowConnectionType
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import com.example.domain.model.WorkflowPortType
import com.example.domain.model.WorkflowValidationIssue
import org.json.JSONObject

data class GraphPortCompatibilityResult(
  val compatible: Boolean,
  val resolvedSourcePortId: String,
  val resolvedTargetPortId: String,
  val inferredConnectionType: WorkflowConnectionType,
  val reason: String? = null,
)

object WorkflowGraphValidator {

  fun portsForNode(node: WorkflowNode): List<NodePortSpec> {
    if (node.type.isTrigger) {
      return listOf(
        NodePortSpec(
          portId = "main",
          label = "Trigger Flow",
          direction = PortDirection.OUTPUT,
          portType = WorkflowPortType.MAIN,
          multiple = true,
        )
      )
    }

    return when (node.type) {
      WorkflowNodeType.AI_MODEL ->
        listOf(
          NodePortSpec("main", "Flow (Optional)", PortDirection.INPUT, WorkflowPortType.MAIN, multiple = true),
          NodePortSpec("ai_model", "AI Model", PortDirection.OUTPUT, WorkflowPortType.AI_MODEL, multiple = true),
          NodePortSpec("main", "Flow", PortDirection.OUTPUT, WorkflowPortType.MAIN, multiple = true),
          NodePortSpec("error", "Error", PortDirection.OUTPUT, WorkflowPortType.MAIN, multiple = true),
        )

      WorkflowNodeType.AI_AGENT ->
        listOf(
          NodePortSpec("main", "Flow", PortDirection.INPUT, WorkflowPortType.MAIN, multiple = true),
          NodePortSpec("ai_model", "Models", PortDirection.INPUT, WorkflowPortType.AI_MODEL, multiple = true),
          NodePortSpec("ai_tool", "Tools", PortDirection.INPUT, WorkflowPortType.AI_TOOL, multiple = true),
          NodePortSpec("mcp_tool", "MCP Tools", PortDirection.INPUT, WorkflowPortType.MCP_TOOL, multiple = true),
          NodePortSpec("ai_memory", "Memory", PortDirection.INPUT, WorkflowPortType.MEMORY, multiple = true),
          NodePortSpec("ai_knowledge", "Knowledge", PortDirection.INPUT, WorkflowPortType.AI_KNOWLEDGE, multiple = true),
          NodePortSpec("ai_agent", "Sub Agents", PortDirection.INPUT, WorkflowPortType.AI_AGENT, multiple = true),
          NodePortSpec("main", "Flow", PortDirection.OUTPUT, WorkflowPortType.MAIN, multiple = true),
          NodePortSpec("ai_agent", "Agent", PortDirection.OUTPUT, WorkflowPortType.AI_AGENT, multiple = true),
          NodePortSpec("error", "Error", PortDirection.OUTPUT, WorkflowPortType.MAIN, multiple = true),
        )

      WorkflowNodeType.MEMORY ->
        listOf(
          NodePortSpec("ai_memory", "Memory", PortDirection.OUTPUT, WorkflowPortType.MEMORY, multiple = true),
          NodePortSpec("main", "Flow", PortDirection.OUTPUT, WorkflowPortType.MAIN, multiple = true),
        )

      WorkflowNodeType.MCP_TOOL ->
        listOf(
          NodePortSpec("main", "Flow", PortDirection.INPUT, WorkflowPortType.MAIN, multiple = true),
          NodePortSpec("mcp_tool", "MCP Tool", PortDirection.OUTPUT, WorkflowPortType.MCP_TOOL, multiple = true),
          NodePortSpec("main", "Flow", PortDirection.OUTPUT, WorkflowPortType.MAIN, multiple = true),
          NodePortSpec("error", "Error", PortDirection.OUTPUT, WorkflowPortType.MAIN, multiple = true),
        )

      WorkflowNodeType.ACTION_APP,
      WorkflowNodeType.ACTION_HTTP,
      WorkflowNodeType.CUSTOM_CODE,
      WorkflowNodeType.SUB_WORKFLOW,
      WorkflowNodeType.DATA_TRANSFORM ->
        listOf(
          NodePortSpec("main", "Flow", PortDirection.INPUT, WorkflowPortType.MAIN, multiple = true),
          NodePortSpec("main", "Flow", PortDirection.OUTPUT, WorkflowPortType.MAIN, multiple = true),
          NodePortSpec("ai_tool", "As Agent Tool", PortDirection.OUTPUT, WorkflowPortType.AI_TOOL, multiple = true),
          NodePortSpec("error", "Error", PortDirection.OUTPUT, WorkflowPortType.MAIN, multiple = true),
        )

      WorkflowNodeType.LOGIC_IF ->
        listOf(
          NodePortSpec("main", "Flow", PortDirection.INPUT, WorkflowPortType.MAIN, multiple = true),
          NodePortSpec("true", "True", PortDirection.OUTPUT, WorkflowPortType.MAIN, multiple = true),
          NodePortSpec("false", "False", PortDirection.OUTPUT, WorkflowPortType.MAIN, multiple = true),
          NodePortSpec("error", "Error", PortDirection.OUTPUT, WorkflowPortType.MAIN, multiple = true),
        )

      WorkflowNodeType.LOGIC_LOOP ->
        listOf(
          NodePortSpec("main", "Flow", PortDirection.INPUT, WorkflowPortType.MAIN, multiple = true),
          NodePortSpec("loop", "Loop Return", PortDirection.INPUT, WorkflowPortType.MAIN, multiple = true),
          NodePortSpec("main", "Done", PortDirection.OUTPUT, WorkflowPortType.MAIN, multiple = true),
          NodePortSpec("loop", "Each Item", PortDirection.OUTPUT, WorkflowPortType.MAIN, multiple = true),
          NodePortSpec("error", "Error", PortDirection.OUTPUT, WorkflowPortType.MAIN, multiple = true),
        )

      else ->
        listOf(
          NodePortSpec("main", "Flow", PortDirection.INPUT, WorkflowPortType.MAIN, multiple = true),
          NodePortSpec("main", "Flow", PortDirection.OUTPUT, WorkflowPortType.MAIN, multiple = true),
          NodePortSpec("error", "Error", PortDirection.OUTPUT, WorkflowPortType.MAIN, multiple = true),
        )
    }
  }

  fun canonicalPortId(rawPortId: String?): String {
    val clean = rawPortId?.trim()?.lowercase().orEmpty()
    return when (clean) {
      "", "flow", "output", "input", "default", "next", "success", "onsuccess" -> "main"
      "model", "ai_language_model", "language_model", "ai_model" -> "ai_model"
      "agent", "ai_agent" -> "ai_agent"
      "tool", "ai_tool" -> "ai_tool"
      "mcp", "mcp_tool" -> "mcp_tool"
      "memory", "ai_memory" -> "ai_memory"
      "knowledge", "rag", "ai_knowledge" -> "ai_knowledge"
      "error", "onerror", "on_error", "catch" -> "error"
      "true", "false", "loop", "branch" -> clean
      else -> clean
    }
  }

  fun inferDefaultPorts(
    sourceNode: WorkflowNode,
    targetNode: WorkflowNode,
    requestedSourcePort: String?,
    requestedTargetPort: String?,
  ): Pair<String, String> {
    val reqSrc = canonicalPortId(requestedSourcePort)
    val reqDst = canonicalPortId(requestedTargetPort)
    val outPorts = portsForNode(sourceNode).filter { it.direction == PortDirection.OUTPUT }
    val inPorts = portsForNode(targetNode).filter { it.direction == PortDirection.INPUT }

    // Legacy AI resource edge migration when both sides defaulted to "main"
    if (reqSrc == "main" && reqDst == "main" && targetNode.type == WorkflowNodeType.AI_AGENT) {
      when (sourceNode.type) {
        WorkflowNodeType.AI_MODEL -> return "ai_model" to "ai_model"
        WorkflowNodeType.MEMORY -> return "ai_memory" to "ai_memory"
        WorkflowNodeType.MCP_TOOL -> return "mcp_tool" to "mcp_tool"
        else -> Unit
      }
    }

    val resolvedSrc =
      if (outPorts.any { it.portId == reqSrc }) reqSrc
      else when {
        reqDst == "ai_model" && outPorts.any { it.portType == WorkflowPortType.AI_MODEL } -> "ai_model"
        reqDst == "ai_memory" && outPorts.any { it.portType == WorkflowPortType.MEMORY } -> "ai_memory"
        reqDst == "mcp_tool" && outPorts.any { it.portType == WorkflowPortType.MCP_TOOL } -> "mcp_tool"
        reqDst == "ai_tool" && outPorts.any { it.portType == WorkflowPortType.AI_TOOL } -> "ai_tool"
        else -> reqSrc
      }

    val resolvedDst =
      if (inPorts.any { it.portId == reqDst }) reqDst
      else when (resolvedSrc) {
        "ai_model" -> if (inPorts.any { it.portId == "ai_model" }) "ai_model" else reqDst
        "ai_memory" -> if (inPorts.any { it.portId == "ai_memory" }) "ai_memory" else reqDst
        "mcp_tool" ->
          when {
            inPorts.any { it.portId == "mcp_tool" } -> "mcp_tool"
            inPorts.any { it.portId == "ai_tool" } -> "ai_tool"
            else -> reqDst
          }
        "ai_tool" -> if (inPorts.any { it.portId == "ai_tool" }) "ai_tool" else reqDst
        else -> reqDst
      }

    return resolvedSrc to resolvedDst
  }

  fun arePortsCompatible(
    sourceNode: WorkflowNode,
    sourcePortId: String?,
    targetNode: WorkflowNode,
    targetPortId: String?,
  ): GraphPortCompatibilityResult {
    if (sourceNode.id == targetNode.id) {
      return GraphPortCompatibilityResult(
        compatible = false,
        resolvedSourcePortId = canonicalPortId(sourcePortId),
        resolvedTargetPortId = canonicalPortId(targetPortId),
        inferredConnectionType = WorkflowConnectionType.SEQUENTIAL,
        reason = "Cannot connect '${sourceNode.label}' to itself.",
      )
    }

    val (resolvedSrc, resolvedDst) = inferDefaultPorts(sourceNode, targetNode, sourcePortId, targetPortId)
    val srcSpec = portsForNode(sourceNode).firstOrNull { it.direction == PortDirection.OUTPUT && it.portId == resolvedSrc }
    val dstSpec = portsForNode(targetNode).firstOrNull { it.direction == PortDirection.INPUT && it.portId == resolvedDst }

    if (srcSpec == null) {
      return GraphPortCompatibilityResult(
        compatible = false,
        resolvedSourcePortId = resolvedSrc,
        resolvedTargetPortId = resolvedDst,
        inferredConnectionType = WorkflowConnectionType.SEQUENTIAL,
        reason = "'${sourceNode.label}' (${sourceNode.type.label}) does not have output port '$resolvedSrc'.",
      )
    }
    if (dstSpec == null) {
      val hint =
        if (targetNode.type.isTrigger) "Trigger nodes cannot receive incoming connections."
        else "'${targetNode.label}' (${targetNode.type.label}) does not have input port '$resolvedDst'."
      return GraphPortCompatibilityResult(
        compatible = false,
        resolvedSourcePortId = resolvedSrc,
        resolvedTargetPortId = resolvedDst,
        inferredConnectionType = WorkflowConnectionType.SEQUENTIAL,
        reason = hint,
      )
    }

    val typesCompatible =
      when {
        srcSpec.portType == dstSpec.portType -> true
        srcSpec.portType == WorkflowPortType.MCP_TOOL && dstSpec.portType == WorkflowPortType.AI_TOOL -> true
        srcSpec.portType == WorkflowPortType.AI_AGENT && dstSpec.portType == WorkflowPortType.MAIN -> true
        srcSpec.portType == WorkflowPortType.AI_AGENT && dstSpec.portType == WorkflowPortType.AI_AGENT -> true
        srcSpec.portType == WorkflowPortType.TRIGGER && dstSpec.portType == WorkflowPortType.MAIN -> true
        else -> false
      }

    if (!typesCompatible) {
      return GraphPortCompatibilityResult(
        compatible = false,
        resolvedSourcePortId = resolvedSrc,
        resolvedTargetPortId = resolvedDst,
        inferredConnectionType = WorkflowConnectionType.SEQUENTIAL,
        reason = "Incompatible port types: ${srcSpec.portType.label} output cannot connect to ${dstSpec.portType.label} input.",
      )
    }

    val connType =
      when (dstSpec.portType) {
        WorkflowPortType.AI_MODEL -> WorkflowConnectionType.AI_MODEL
        WorkflowPortType.AI_TOOL -> WorkflowConnectionType.AI_TOOL
        WorkflowPortType.MCP_TOOL -> WorkflowConnectionType.MCP_TOOL
        WorkflowPortType.MEMORY -> WorkflowConnectionType.MEMORY
        WorkflowPortType.AI_KNOWLEDGE -> WorkflowConnectionType.AI_KNOWLEDGE
        WorkflowPortType.AI_AGENT -> WorkflowConnectionType.AI_AGENT
        else ->
          when (resolvedSrc) {
            "error" -> WorkflowConnectionType.ERROR
            "loop" -> WorkflowConnectionType.LOOP
            "true", "false" -> WorkflowConnectionType.BRANCH
            else -> WorkflowConnectionType.SEQUENTIAL
          }
      }

    return GraphPortCompatibilityResult(
      compatible = true,
      resolvedSourcePortId = resolvedSrc,
      resolvedTargetPortId = resolvedDst,
      inferredConnectionType = connType,
    )
  }

  fun inferConnectionType(
    sourceNode: WorkflowNode,
    targetNode: WorkflowNode,
    sourcePortId: String?,
    targetPortId: String?,
  ): WorkflowConnectionType {
    return arePortsCompatible(sourceNode, sourcePortId, targetNode, targetPortId).inferredConnectionType
  }

  fun normalizeConnection(
    connection: WorkflowConnection,
    nodesById: Map<String, WorkflowNode>,
    workflowId: String,
    fallbackOrder: Int,
  ): WorkflowConnection {
    val srcNode = nodesById[connection.sourceId]
    val dstNode = nodesById[connection.targetId]
    val (srcPort, dstPort) =
      if (srcNode != null && dstNode != null) {
        inferDefaultPorts(srcNode, dstNode, connection.effectiveSourcePort, connection.effectiveTargetPort)
      } else {
        canonicalPortId(connection.effectiveSourcePort) to canonicalPortId(connection.effectiveTargetPort)
      }

    val connType =
      if (srcNode != null && dstNode != null) {
        val compat = arePortsCompatible(srcNode, srcPort, dstNode, dstPort)
        if (compat.compatible) compat.inferredConnectionType.wireValue
        else connection.parsedConnectionType().wireValue
      } else {
        connection.parsedConnectionType().wireValue
      }

    val effectiveOrder = if (connection.displayOrder > 0 || fallbackOrder == 0) connection.displayOrder else fallbackOrder
    val branch =
      when {
        srcPort in setOf("true", "false", "error", "loop") -> srcPort
        else -> connection.branchLabel.ifBlank { srcPort }
      }

    val normalizedSettings =
      connection.settings.copy(
        priority = effectiveOrder,
        role =
          if (connType == WorkflowConnectionType.AI_MODEL.wireValue && effectiveOrder > 0 && connection.settings.role == AiModelRole.PRIMARY) {
            AiModelRole.FALLBACK
          } else {
            connection.settings.role
          },
      )

    return connection.copy(
      workflowId = connection.workflowId.ifBlank { workflowId },
      sourcePortId = srcPort,
      targetPortId = dstPort,
      branchLabel = branch,
      connectionType = connType,
      displayOrder = effectiveOrder,
      settings = normalizedSettings,
      extraFields = SecretSanitizer.stripSecretsFromAnyMap(connection.extraFields),
    )
  }

  fun duplicateSignature(connection: WorkflowConnection): String =
    "${connection.sourceId}::${canonicalPortId(connection.effectiveSourcePort)}->${connection.targetId}::${canonicalPortId(connection.effectiveTargetPort)}"

  fun canAddConnection(
    nodes: List<WorkflowNode>,
    existingConnections: List<WorkflowConnection>,
    sourceId: String,
    sourcePortId: String?,
    targetId: String,
    targetPortId: String?,
    ignoreConnectionId: String? = null,
  ): Result<GraphPortCompatibilityResult> {
    val byId = nodes.associateBy { it.id }
    val srcNode = byId[sourceId] ?: return Result.failure(IllegalArgumentException("Source node not found."))
    val dstNode = byId[targetId] ?: return Result.failure(IllegalArgumentException("Target node not found."))
    val compat = arePortsCompatible(srcNode, sourcePortId, dstNode, targetPortId)
    if (!compat.compatible) {
      return Result.failure(IllegalArgumentException(compat.reason ?: "Incompatible ports."))
    }

    val sig = "${sourceId}::${compat.resolvedSourcePortId}->${targetId}::${compat.resolvedTargetPortId}"
    val hasDuplicate =
      existingConnections.any {
        it.id != ignoreConnectionId && duplicateSignature(it) == sig
      }
    if (hasDuplicate) {
      return Result.failure(
        IllegalArgumentException(
          "Duplicate connection between '${srcNode.label}' (${compat.resolvedSourcePortId}) and '${dstNode.label}' (${compat.resolvedTargetPortId})."
        )
      )
    }

    // Check single-connection port cardinality if any port marks multiple=false
    val dstSpec = portsForNode(dstNode).firstOrNull { it.direction == PortDirection.INPUT && it.portId == compat.resolvedTargetPortId }
    if (dstSpec != null && !dstSpec.multiple) {
      val alreadyBound =
        existingConnections.any {
          it.id != ignoreConnectionId &&
            it.targetId == targetId &&
            canonicalPortId(it.effectiveTargetPort) == compat.resolvedTargetPortId
        }
      if (alreadyBound) {
        return Result.failure(IllegalArgumentException("Port '${dstSpec.label}' on '${dstNode.label}' accepts only one connection."))
      }
    }

    // Reject control-flow or resource cycles introduced by this edge unless loop port
    if (compat.resolvedSourcePortId != "loop" && compat.resolvedTargetPortId != "loop") {
      val probeEdge =
        WorkflowConnection(
          id = "__probe__",
          sourceId = sourceId,
          targetId = targetId,
          sourcePortId = compat.resolvedSourcePortId,
          targetPortId = compat.resolvedTargetPortId,
          connectionType = compat.inferredConnectionType.wireValue,
        )
      val nextEdges = existingConnections.filterNot { it.id == ignoreConnectionId } + probeEdge
      if (createsCycle(nodes, nextEdges)) {
        return Result.failure(
          IllegalArgumentException("This connection creates a cycle. Use a Loop node for iteration.")
        )
      }
    }

    return Result.success(compat)
  }

  fun removeNodeSafely(
    nodeId: String,
    nodes: List<WorkflowNode>,
    connections: List<WorkflowConnection>,
  ): Pair<List<WorkflowNode>, List<WorkflowConnection>> {
    val nextNodes = nodes.filterNot { it.id == nodeId }
    val surviving = connections.filterNot { it.sourceId == nodeId || it.targetId == nodeId }
    val reindexed = reindexDisplayOrder(surviving)
    return nextNodes to reindexed
  }

  fun reindexDisplayOrder(connections: List<WorkflowConnection>): List<WorkflowConnection> {
    val counters = mutableMapOf<String, Int>()
    return connections.map { edge ->
      val key = "${edge.targetId}::${canonicalPortId(edge.effectiveTargetPort)}"
      val nextOrder = counters[key] ?: 0
      counters[key] = nextOrder + 1
      if (edge.displayOrder == nextOrder && edge.settings.priority == nextOrder) {
        edge
      } else {
        edge.copy(
          displayOrder = nextOrder,
          settings = edge.settings.copy(priority = nextOrder),
        )
      }
    }
  }

  fun migrateLegacyWorkflow(
    workflowId: String,
    nodes: List<WorkflowNode>,
    connections: List<WorkflowConnection>,
  ): Pair<List<WorkflowNode>, List<WorkflowConnection>> {
    val cleanNodes =
      nodes.map { node ->
        val cleanExtra = SecretSanitizer.stripSecretsFromAnyMap(node.extraFields)
        val cleanCfg = SecretSanitizer.stripSecretsFromJsonObject(node.parsedConfigObject()).toString()
        val defaultInPorts = portsForNode(node).filter { it.direction == PortDirection.INPUT }.map { it.portId }
        val defaultOutPorts = portsForNode(node).filter { it.direction == PortDirection.OUTPUT }.map { it.portId }
        node.copy(
          configJson = cleanCfg.ifBlank { "{}" },
          inputPorts = node.inputPorts.ifEmpty { defaultInPorts },
          outputPorts = node.outputPorts.ifEmpty { defaultOutPorts },
          extraFields = cleanExtra,
        )
      }
    val nodesById = cleanNodes.associateBy { it.id }

    // Deduplicate and normalize existing connections
    val normalized = mutableListOf<WorkflowConnection>()
    val seenSigs = mutableSetOf<String>()
    connections.forEachIndexed { idx, edge ->
      val norm = normalizeConnection(edge, nodesById, workflowId, idx)
      val sig = duplicateSignature(norm)
      if (norm.sourceId != norm.targetId && norm.sourceId in nodesById && norm.targetId in nodesById && seenSigs.add(sig)) {
        normalized += norm
      }
    }

    // Auto-bridge legacy AI_AGENT nodes referencing an AI_MODEL node on canvas via endpointOrExpression or configJson.modelNodeId
    cleanNodes
      .filter { it.type == WorkflowNodeType.AI_AGENT }
      .forEach { agent ->
        val hasModelEdge =
          normalized.any {
            it.targetId == agent.id && it.parsedConnectionType() == WorkflowConnectionType.AI_MODEL
          }
        if (!hasModelEdge) {
          val cfg = agent.parsedConfigObject()
          val ref =
            cfg.optString("modelNodeId").ifBlank { agent.endpointOrExpression.trim() }
          if (ref.isNotBlank()) {
            val matchedModelNode =
              cleanNodes.firstOrNull {
                it.type == WorkflowNodeType.AI_MODEL &&
                  (it.id == ref ||
                    it.endpointOrExpression.equals(ref, ignoreCase = true) ||
                    it.parsedConfigObject().optString("aiModelConfigId") == ref)
              }
            if (matchedModelNode != null) {
              val sig = "${matchedModelNode.id}::ai_model->${agent.id}::ai_model"
              if (seenSigs.add(sig)) {
                normalized +=
                  WorkflowConnection(
                    id = "edge_migrated_${matchedModelNode.id}_${agent.id}",
                    sourceId = matchedModelNode.id,
                    targetId = agent.id,
                    branchLabel = "ai_model",
                    workflowId = workflowId,
                    sourcePortId = "ai_model",
                    targetPortId = "ai_model",
                    connectionType = WorkflowConnectionType.AI_MODEL.wireValue,
                    displayOrder = 0,
                    enabled = true,
                    settings = AiModelConnectionSettings(role = AiModelRole.PRIMARY, priority = 0),
                  )
              }
            }
          }
        }
      }

    return cleanNodes to reindexDisplayOrder(normalized)
  }

  fun validateGraph(
    nodes: List<WorkflowNode>,
    connections: List<WorkflowConnection>,
  ): List<WorkflowValidationIssue> {
    val issues = mutableListOf<WorkflowValidationIssue>()
    val byId = nodes.associateBy { it.id }
    val seenSigs = mutableSetOf<String>()

    connections.forEach { edge ->
      if (edge.sourceId == edge.targetId) {
        issues += WorkflowValidationIssue(edge.sourceId, "Self-loop connection detected on node.", isBlocking = true)
        return@forEach
      }
      val src = byId[edge.sourceId]
      val dst = byId[edge.targetId]
      if (src == null || dst == null) {
        issues += WorkflowValidationIssue(null, "Broken connection '${edge.id}' references a deleted node.", isBlocking = true)
        return@forEach
      }

      val compat = arePortsCompatible(src, edge.effectiveSourcePort, dst, edge.effectiveTargetPort)
      if (!compat.compatible) {
        issues += WorkflowValidationIssue(dst.id, compat.reason ?: "Incompatible connection.", isBlocking = true)
      }

      val sig = "${edge.sourceId}::${compat.resolvedSourcePortId}->${edge.targetId}::${compat.resolvedTargetPortId}"
      if (!seenSigs.add(sig)) {
        issues +=
          WorkflowValidationIssue(
            dst.id,
            "Duplicate connection between '${src.label}' and '${dst.label}' on port '${compat.resolvedTargetPortId}'.",
            isBlocking = true,
          )
      }
    }

    if (createsCycle(nodes, connections)) {
      issues +=
        WorkflowValidationIssue(
          null,
          "Workflow graph contains a cycle; use a Loop node instead of cyclic edges.",
          isBlocking = true,
        )
    }

    // Warn when an AI_AGENT has wired models but all of them are disabled
    nodes.filter { it.type == WorkflowNodeType.AI_AGENT && it.enabled }.forEach { agent ->
      val modelEdges =
        connections.filter {
          it.targetId == agent.id && it.parsedConnectionType() == WorkflowConnectionType.AI_MODEL
        }
      val primaryEdges = modelEdges.filter { it.enabled && byId[it.sourceId]?.enabled != false && it.settings.role == AiModelRole.PRIMARY }
      if (primaryEdges.size > 1) {
        issues +=
          WorkflowValidationIssue(
            agent.id,
            "AI Agent '${agent.label}' can have only one enabled Primary model. Change the others to fallback or a specialized role.",
            isBlocking = true,
          )
      }
      if (modelEdges.isNotEmpty() && modelEdges.none { it.enabled && (byId[it.sourceId]?.enabled != false) }) {
        issues +=
          WorkflowValidationIssue(
            agent.id,
            "All connected AI Models for '${agent.label}' are disabled.",
            isBlocking = true,
          )
      }
    }

    return issues
  }

  private fun createsCycle(
    nodes: List<WorkflowNode>,
    connections: List<WorkflowConnection>,
  ): Boolean {
    val adjacency =
      connections
        .filter { canonicalPortId(it.effectiveSourcePort) != "loop" && canonicalPortId(it.effectiveTargetPort) != "loop" }
        .groupBy { it.sourceId }
        .mapValues { entry -> entry.value.map { it.targetId } }
    val visiting = mutableSetOf<String>()
    val visited = mutableSetOf<String>()

    fun dfs(nodeId: String): Boolean {
      if (nodeId in visiting) return true
      if (nodeId in visited) return false
      visiting += nodeId
      for (next in adjacency[nodeId].orEmpty()) {
        if (dfs(next)) return true
      }
      visiting -= nodeId
      visited += nodeId
      return false
    }

    return nodes.any { dfs(it.id) }
  }
}
