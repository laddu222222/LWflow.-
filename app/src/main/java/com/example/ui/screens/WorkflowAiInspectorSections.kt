package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.engine.WorkflowGraphValidator
import com.example.domain.model.AiAgentRoutingPolicy
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiModelConnectionSettings
import com.example.domain.model.AiModelParameters
import com.example.domain.model.AiModelRole
import com.example.domain.model.McpServerConnection
import com.example.domain.model.McpServerStatus
import com.example.domain.model.ModelParameterSupport
import com.example.domain.model.WorkflowConnection
import com.example.domain.model.WorkflowConnectionType
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiAgentInspectorSetupSection(
  agentNode: WorkflowNode,
  allNodes: List<WorkflowNode>,
  connections: List<WorkflowConnection>,
  aiModels: List<AiModelConfig>,
  mcpServers: List<McpServerConnection>,
  selectedMcpToolIds: Set<String>,
  routingPolicy: AiAgentRoutingPolicy,
  onRoutingPolicyChange: (AiAgentRoutingPolicy) -> Unit,
  onAddTypedConnection: (sourceId: String, sourcePortId: String, targetId: String, targetPortId: String, settings: AiModelConnectionSettings) -> Unit,
  onUpdateConnection: (String, (WorkflowConnection) -> WorkflowConnection) -> Unit,
  onToggleConnectionEnabled: (String) -> Unit,
  onReorderConnection: (String, Int) -> Unit,
  onRemoveConnection: (String) -> Unit,
  onCreateConnectedResourceNode: (consumerNodeId: String, resourceType: WorkflowNodeType, aiModelConfig: AiModelConfig?, role: AiModelRole, mcpServer: McpServerConnection?) -> Unit,
  onOpenNode: (WorkflowNode) -> Unit,
  onEditConnectionOverrides: (WorkflowConnection) -> Unit,
) {
  var showAddExistingModel by remember { mutableStateOf(false) }
  var showCreateNewModelNode by remember { mutableStateOf(false) }
  var showAddToolOrMcp by remember { mutableStateOf(false) }
  var showMemoryPicker by remember { mutableStateOf(false) }
  var showKnowledgeUnavailable by remember { mutableStateOf(false) }
  var showAdvanced by remember { mutableStateOf(false) }

  val byId = remember(allNodes) { allNodes.associateBy { it.id } }

  val modelConnections =
    remember(connections, agentNode.id) {
      connections
        .filter {
          it.targetId == agentNode.id &&
            (it.parsedConnectionType() == WorkflowConnectionType.AI_MODEL ||
              WorkflowGraphValidator.canonicalPortId(it.effectiveTargetPort) == "ai_model")
        }
        .sortedWith(compareBy<WorkflowConnection> { it.displayOrder }.thenBy { it.settings.priority })
    }

  val toolConnections =
    remember(connections, agentNode.id) {
      connections
        .filter {
          it.targetId == agentNode.id &&
            (it.parsedConnectionType() in setOf(WorkflowConnectionType.AI_TOOL, WorkflowConnectionType.MCP_TOOL) ||
              WorkflowGraphValidator.canonicalPortId(it.effectiveTargetPort) in setOf("ai_tool", "mcp_tool"))
        }
        .sortedWith(compareBy<WorkflowConnection> { it.displayOrder }.thenBy { it.settings.priority })
    }

  val memoryConnections =
    remember(connections, agentNode.id) {
      connections
        .filter {
          it.targetId == agentNode.id &&
            (it.parsedConnectionType() == WorkflowConnectionType.MEMORY ||
              WorkflowGraphValidator.canonicalPortId(it.effectiveTargetPort) == "ai_memory")
        }
        .sortedBy { it.displayOrder }
    }

  val existingUnlinkedModelNodes =
    allNodes.filter { candidate ->
      candidate.id != agentNode.id &&
        candidate.type == WorkflowNodeType.AI_MODEL &&
        modelConnections.none { it.sourceId == candidate.id }
    }

  val existingUnlinkedToolNodes =
    allNodes.filter { candidate ->
      candidate.id != agentNode.id &&
        candidate.type in setOf(
          WorkflowNodeType.MCP_TOOL,
          WorkflowNodeType.ACTION_HTTP,
          WorkflowNodeType.ACTION_APP,
          WorkflowNodeType.CUSTOM_CODE,
          WorkflowNodeType.DATA_TRANSFORM,
          WorkflowNodeType.SUB_WORKFLOW,
        ) &&
        toolConnections.none { it.sourceId == candidate.id }
    }

  val existingUnlinkedMemoryNodes =
    allNodes.filter { candidate ->
      candidate.id != agentNode.id &&
        candidate.type == WorkflowNodeType.MEMORY &&
        memoryConnections.none { it.sourceId == candidate.id }
    }

  // One horizontal resource launcher keeps the AI Agent's attach actions together.
  Text("Create & Connect", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
  Text(
    "Attach compatible resources to this agent. Swipe horizontally to see every resource type on narrow screens.",
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
  )
  LazyRow(
    modifier = Modifier.fillMaxWidth().testTag("agent_create_connect_row"),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    items(
      listOf("AI Model", "Tool", "Memory", "MCP Tool", "Knowledge", "Others"),
    ) { resource ->
      val selected =
        when (resource) {
          "AI Model" -> showAddExistingModel || showCreateNewModelNode
          "Tool", "MCP Tool", "Others" -> showAddToolOrMcp
          "Memory" -> showMemoryPicker
          else -> showKnowledgeUnavailable
        }
      Surface(
        onClick = {
          when (resource) {
            "AI Model" -> showCreateNewModelNode = !showCreateNewModelNode
            "Tool", "MCP Tool", "Others" -> showAddToolOrMcp = !showAddToolOrMcp
            "Memory" -> showMemoryPicker = !showMemoryPicker
            "Knowledge" -> showKnowledgeUnavailable = !showKnowledgeUnavailable
          }
        },
        shape = MaterialTheme.shapes.medium,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.width(112.dp).height(68.dp).testTag("agent_resource_shortcut_${resource.lowercase().replace(' ', '_')}"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
          Text(resource, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
    }
  }

  AnimatedVisibility(visible = showKnowledgeUnavailable) {
    Surface(
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
      shape = MaterialTheme.shapes.small,
      modifier = Modifier.fillMaxWidth().testTag("agent_knowledge_unavailable"),
    ) {
      Text(
        "Knowledge has an input port, but this app has no compatible Knowledge node or retrieval backend yet.",
        modifier = Modifier.padding(12.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }

  AnimatedVisibility(visible = showMemoryPicker) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      existingUnlinkedMemoryNodes.forEach { memNode ->
        OutlinedButton(
          onClick = {
            onAddTypedConnection(memNode.id, "ai_memory", agentNode.id, "ai_memory", AiModelConnectionSettings())
            showMemoryPicker = false
          },
          modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
        ) { Text("Connect ${memNode.label}") }
      }
      OutlinedButton(
        onClick = {
          onCreateConnectedResourceNode(agentNode.id, WorkflowNodeType.MEMORY, null, AiModelRole.PRIMARY, null)
          showMemoryPicker = false
        },
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
      ) { Text("Create & Connect Memory Node") }
    }
  }

  ExpandableInspectorSection(
    title = "Model",
    description = "Set the primary model and any supported fallback or specialized model connections.",
    initiallyExpanded = true,
    testTag = "agent_model_section",
  ) {
  // ---- Connected AI Models (one primary, optional fallbacks) ----
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = "Connected AI Models (${modelConnections.size})",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = "Choose one primary model. Additional connected models can act as fallbacks.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }

  if (modelConnections.isEmpty()) {
    Surface(
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
      shape = MaterialTheme.shapes.small,
    ) {
      Text(
        text = "No AI Model nodes wired to this agent yet. Connect an existing model node or create one below.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(12.dp),
      )
    }
  } else {
    modelConnections.forEachIndexed { idx, edge ->
      val modelNode = byId[edge.sourceId]
      val nodeCfg = modelNode?.parsedConfigObject()
      val cfgId = nodeCfg?.optString("aiModelConfigId").orEmpty()
      val linkedConfig =
        aiModels.firstOrNull { cfgId.isNotEmpty() && it.id == cfgId }
          ?: aiModels.firstOrNull {
            val ref = modelNode?.endpointOrExpression.orEmpty()
            ref.isNotEmpty() && (it.id == ref || it.modelName.equals(ref, ignoreCase = true))
          }

      LwflowGlassCard(
        modifier = Modifier.fillMaxWidth().testTag("agent_model_binding_${edge.id}"),
        highlightBorder = edge.enabled && idx == 0,
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                StatusPill(
                  label = "#${idx + 1}",
                  tone = if (idx == 0 && edge.enabled) PillTone.SUCCESS else PillTone.NEUTRAL,
                )
                Text(
                  text = modelNode?.label ?: edge.sourceId,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Text(
                text =
                  buildString {
                    append(linkedConfig?.resolvedProviderName ?: modelNode?.configSummary?.ifBlank { "AI Model" } ?: "AI Model")
                    val mName = linkedConfig?.modelName ?: modelNode?.endpointOrExpression.orEmpty()
                    if (mName.isNotBlank()) append(" • $mName")
                  },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Switch(
              checked = edge.enabled,
              onCheckedChange = { onToggleConnectionEnabled(edge.id) },
              modifier = Modifier.testTag("agent_model_toggle_${edge.id}"),
            )
          }

          // Role Chips
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(AiModelRole.entries) { role ->
              FilterChip(
                selected = edge.settings.role == role,
                onClick = {
                  if (role == AiModelRole.PRIMARY) {
                    modelConnections
                      .filter { it.id != edge.id && it.settings.role == AiModelRole.PRIMARY }
                      .forEach { previousPrimary ->
                        onUpdateConnection(previousPrimary.id) { current ->
                          current.copy(settings = current.settings.copy(role = AiModelRole.FALLBACK))
                        }
                      }
                  }
                  onUpdateConnection(edge.id) { cur ->
                    cur.copy(settings = cur.settings.copy(role = role))
                  }
                },
                label = { Text(role.label, maxLines = 1) },
              )
            }
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            IconButton(
              onClick = { onReorderConnection(edge.id, -1) },
              enabled = idx > 0,
              modifier = Modifier.size(48.dp).testTag("agent_model_up_${edge.id}"),
            ) {
              Icon(Icons.Default.ArrowUpward, contentDescription = "Move model up")
            }
            IconButton(
              onClick = { onReorderConnection(edge.id, 1) },
              enabled = idx < modelConnections.lastIndex,
              modifier = Modifier.size(48.dp).testTag("agent_model_down_${edge.id}"),
            ) {
              Icon(Icons.Default.ArrowDownward, contentDescription = "Move model down")
            }
            OutlinedButton(
              onClick = { onEditConnectionOverrides(edge) },
              modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("agent_model_overrides_${edge.id}"),
            ) {
              Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(if (edge.settings.parameterOverrides != null) "Overrides *" else "Overrides")
            }
            if (modelNode != null) {
              OutlinedButton(
                onClick = { onOpenNode(modelNode) },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("agent_model_open_${edge.id}"),
              ) {
                Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Open")
              }
            }
            IconButton(
              onClick = { onRemoveConnection(edge.id) },
              modifier = Modifier.size(48.dp).testTag("agent_model_disconnect_${edge.id}"),
            ) {
              Icon(Icons.Default.LinkOff, contentDescription = "Disconnect model", tint = MaterialTheme.colorScheme.error)
            }
          }
        }
      }
    }
  }

  FlowRow(
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    if (existingUnlinkedModelNodes.isNotEmpty()) {
      OutlinedButton(
        onClick = { showAddExistingModel = !showAddExistingModel },
        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("agent_link_existing_model_button"),
      ) {
        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("Link Existing Model Node")
      }
    }
    OutlinedButton(
      onClick = { showCreateNewModelNode = !showCreateNewModelNode },
      modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("agent_create_model_node_button"),
    ) {
      Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
      Spacer(Modifier.width(4.dp))
      Text("Create & Connect Model Node")
    }
  }

  AnimatedVisibility(visible = showAddExistingModel && existingUnlinkedModelNodes.isNotEmpty()) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      existingUnlinkedModelNodes.forEach { mNode ->
        OutlinedButton(
          onClick = {
            val nextRole = if (modelConnections.isEmpty()) AiModelRole.PRIMARY else AiModelRole.FALLBACK
            onAddTypedConnection(
              mNode.id,
              "ai_model",
              agentNode.id,
              "ai_model",
              AiModelConnectionSettings(role = nextRole),
            )
            showAddExistingModel = false
          },
          modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("agent_pick_model_${mNode.id}"),
        ) {
          Text("Connect ${mNode.label} (${mNode.endpointOrExpression.ifBlank { "AI Model" }})")
        }
      }
    }
  }

  AnimatedVisibility(visible = showCreateNewModelNode) {
    val usable = remember(aiModels) { aiModels.filter { it.isUsableForInference }.ifEmpty { aiModels } }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Text("Select a Provider Model for the New Node:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
      if (usable.isEmpty()) {
        OutlinedButton(
          onClick = {
            val role = if (modelConnections.isEmpty()) AiModelRole.PRIMARY else AiModelRole.FALLBACK
            onCreateConnectedResourceNode(agentNode.id, WorkflowNodeType.AI_MODEL, null, role, null)
            showCreateNewModelNode = false
          },
          modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
        ) {
          Text("Create Blank AI Model Node & Connect")
        }
      } else {
        usable.forEach { cfg ->
          OutlinedButton(
            onClick = {
              val role = if (modelConnections.isEmpty()) AiModelRole.PRIMARY else AiModelRole.FALLBACK
              onCreateConnectedResourceNode(agentNode.id, WorkflowNodeType.AI_MODEL, cfg, role, null)
              showCreateNewModelNode = false
            },
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("agent_create_from_cfg_${cfg.id}"),
          ) {
            Text("+ ${cfg.effectiveDisplayName} (${cfg.resolvedProviderName})")
          }
        }
      }
    }
  }
  }

  ExpandableInspectorSection(
    title = "Tools",
    description = "Connect flow nodes or MCP tools and review their permission scopes.",
    initiallyExpanded = false,
    testTag = "agent_tools_section",
  ) {
  // ---- Connected Tools & MCP Tools ----
  Text(
    text = "Connected Tools & MCP Tools (${toolConnections.size})",
    style = MaterialTheme.typography.titleSmall,
    fontWeight = FontWeight.Bold,
  )
  toolConnections.forEach { edge ->
    val srcNode = byId[edge.sourceId]
    val isMcp = srcNode?.type == WorkflowNodeType.MCP_TOOL || edge.parsedConnectionType() == WorkflowConnectionType.MCP_TOOL
    LwflowGlassCard(modifier = Modifier.fillMaxWidth().testTag("agent_tool_binding_${edge.id}")) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            StatusPill(
              label = if (isMcp) "MCP" else "Tool",
              tone = if (edge.enabled) PillTone.PRIMARY else PillTone.NEUTRAL,
            )
            Text(srcNode?.label ?: edge.sourceId, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
          Text(
            text = "Scope: ${edge.settings.permissionScope} • ${if (edge.settings.requiresApproval) "Approval Required" else "Auto-allowed"}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(checked = edge.enabled, onCheckedChange = { onToggleConnectionEnabled(edge.id) })
        IconButton(onClick = { onEditConnectionOverrides(edge) }, modifier = Modifier.size(48.dp)) {
          Icon(Icons.Default.Tune, contentDescription = "Tool connection settings")
        }
        IconButton(onClick = { onRemoveConnection(edge.id) }, modifier = Modifier.size(48.dp)) {
          Icon(Icons.Default.LinkOff, contentDescription = "Disconnect tool", tint = MaterialTheme.colorScheme.error)
        }
      }
    }
  }

  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    OutlinedButton(
      onClick = { showAddToolOrMcp = !showAddToolOrMcp },
      modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("agent_add_tool_button"),
    ) {
      Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
      Spacer(Modifier.width(4.dp))
      Text(if (showAddToolOrMcp) "Hide Tool Sources" else "Attach Tool / MCP")
    }
  }

  AnimatedVisibility(visible = showAddToolOrMcp) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      existingUnlinkedToolNodes.forEach { tNode ->
        OutlinedButton(
          onClick = {
            val isMcp = tNode.type == WorkflowNodeType.MCP_TOOL
            onAddTypedConnection(
              tNode.id,
              if (isMcp) "mcp_tool" else "ai_tool",
              agentNode.id,
              if (isMcp) "mcp_tool" else "ai_tool",
              AiModelConnectionSettings(requiresApproval = true),
            )
            showAddToolOrMcp = false
          },
          modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
        ) {
          Text("Link ${tNode.label} (${tNode.type.label})")
        }
      }
      val connectedMcp = mcpServers.filter { it.parsedStatus() == McpServerStatus.CONNECTED }
      connectedMcp.forEach { srv ->
        val enabledCount =
          srv.parsedTools().count { selectedMcpToolIds.isEmpty() || "${srv.serverId}::${it.name}" in selectedMcpToolIds }
        OutlinedButton(
          onClick = {
            onCreateConnectedResourceNode(agentNode.id, WorkflowNodeType.MCP_TOOL, null, AiModelRole.PRIMARY, srv)
            showAddToolOrMcp = false
          },
          modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("agent_attach_mcp_${srv.serverId}"),
        ) {
          Text("+ Create MCP Node: ${srv.name} ($enabledCount tools ready)")
        }
      }
    }
  }
  }

  ExpandableInspectorSection(
    title = "Memory",
    description = "Connect memory stores used by this agent during execution.",
    initiallyExpanded = false,
    testTag = "agent_memory_section",
  ) {
  // ---- Connected Memory Nodes ----
  Text(
    text = "Connected Memory (${memoryConnections.size})",
    style = MaterialTheme.typography.titleSmall,
    fontWeight = FontWeight.Bold,
  )
  memoryConnections.forEach { edge ->
    val memNode = byId[edge.sourceId]
    LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(memNode?.label ?: edge.sourceId, style = MaterialTheme.typography.titleSmall)
          Text(
            text = "Namespace: ${edge.settings.memoryNamespace} • Mode: ${edge.settings.memoryMode} • Limit: ${edge.settings.retrievalLimit}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(checked = edge.enabled, onCheckedChange = { onToggleConnectionEnabled(edge.id) })
        if (memNode != null) {
          IconButton(onClick = { onOpenNode(memNode) }, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Default.OpenInNew, contentDescription = "Open memory node")
          }
        }
        IconButton(onClick = { onRemoveConnection(edge.id) }, modifier = Modifier.size(48.dp)) {
          Icon(Icons.Default.DeleteOutline, contentDescription = "Disconnect memory", tint = MaterialTheme.colorScheme.error)
        }
      }
    }
  }
  FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
    existingUnlinkedMemoryNodes.forEach { memNode ->
      OutlinedButton(
        onClick = {
          onAddTypedConnection(memNode.id, "ai_memory", agentNode.id, "ai_memory", AiModelConnectionSettings())
        },
        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
      ) {
        Text("Link ${memNode.label}")
      }
    }
    OutlinedButton(
      onClick = {
        onCreateConnectedResourceNode(agentNode.id, WorkflowNodeType.MEMORY, null, AiModelRole.PRIMARY, null)
      },
      modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("agent_create_memory_node_button"),
    ) {
      Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
      Spacer(Modifier.width(4.dp))
      Text("Create & Connect Memory Node")
    }
  }
  }

  ExpandableInspectorSection(
    title = "Execution",
    description = "Configure model routing, safety limits, structured output, and human approval.",
    initiallyExpanded = false,
    testTag = "agent_execution_section",
  ) {
  // ---- Collapsible Advanced Routing & Guardrails ----
  OutlinedButton(
    onClick = { showAdvanced = !showAdvanced },
    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("agent_advanced_toggle"),
  ) {
    Icon(if (showAdvanced) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
    Spacer(Modifier.width(6.dp))
    Text(if (showAdvanced) "Hide Advanced Routing & Guardrails" else "Advanced Routing, Fallback & Safety Limits")
  }

  AnimatedVisibility(visible = showAdvanced) {
    LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Fallback on Retryable Errors", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text("Switches to next enabled model on timeout, rate-limit, or 5xx errors.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Switch(
            checked = routingPolicy.fallbackEnabled,
            onCheckedChange = { onRoutingPolicyChange(routingPolicy.copy(fallbackEnabled = it)) },
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Opt-in Auto-Select Best Model", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text("Prioritizes role/capability matches (Vision, JSON, Fast) over manual order.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Switch(
            checked = routingPolicy.autoSelectModel,
            onCheckedChange = { onRoutingPolicyChange(routingPolicy.copy(autoSelectModel = it)) },
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Structured JSON Output", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text("Instructs compatible models to emit strict JSON.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Switch(
            checked = routingPolicy.structuredOutput,
            onCheckedChange = { onRoutingPolicyChange(routingPolicy.copy(structuredOutput = it)) },
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Require Human Approval Gate", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text("Pauses in WAITING_APPROVAL before side-effect tool execution.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Switch(
            checked = routingPolicy.requireApproval,
            onCheckedChange = { onRoutingPolicyChange(routingPolicy.copy(requireApproval = it)) },
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = routingPolicy.maxIterations.toString(),
            onValueChange = { v ->
              onRoutingPolicyChange(routingPolicy.copy(maxIterations = v.filter(Char::isDigit).toIntOrNull()?.coerceIn(1, 30) ?: 5))
            },
            label = { Text("Max Iterations") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = routingPolicy.maxToolCalls.toString(),
            onValueChange = { v ->
              onRoutingPolicyChange(routingPolicy.copy(maxToolCalls = v.filter(Char::isDigit).toIntOrNull()?.coerceIn(0, 50) ?: 8))
            },
            label = { Text("Max Tool Calls") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiModelNodeInspectorSection(
  modelNode: WorkflowNode,
  allNodes: List<WorkflowNode>,
  connections: List<WorkflowConnection>,
  aiModels: List<AiModelConfig>,
  selectedConfigId: String,
  parameters: AiModelParameters,
  onSelectAiModelConfig: (AiModelConfig) -> Unit,
  onParametersChange: (AiModelParameters) -> Unit,
  onOpenAgentNode: (WorkflowNode) -> Unit,
  testingAiModelId: String? = null,
  onTestAiModelConnection: ((String) -> Unit)? = null,
) {
  val byId = remember(allNodes) { allNodes.associateBy { it.id } }
  val selectedConfig =
    aiModels.firstOrNull { selectedConfigId.isNotBlank() && it.id == selectedConfigId }
      ?: aiModels.firstOrNull {
        modelNode.endpointOrExpression.isNotBlank() &&
          (it.id == modelNode.endpointOrExpression || it.modelName.equals(modelNode.endpointOrExpression, ignoreCase = true))
      }

  val paramSupport: ModelParameterSupport =
    selectedConfig?.supportedParameters() ?: ModelParameterSupport()

  val consumerAgentEdges =
    remember(connections, modelNode.id) {
      connections.filter {
        it.sourceId == modelNode.id &&
          (it.parsedConnectionType() == WorkflowConnectionType.AI_MODEL ||
            WorkflowGraphValidator.canonicalPortId(it.effectiveSourcePort) == "ai_model")
      }
    }

  Text("Provider & Keystore Model Binding", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
  if (aiModels.isEmpty()) {
    Text(
      text = "No AI Provider Models added yet. Add a provider API key in the AI -> AI Models screen.",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  } else {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      items(aiModels, key = { it.id }) { cfg ->
        FilterChip(
          selected = selectedConfig?.id == cfg.id,
          onClick = { onSelectAiModelConfig(cfg) },
          label = { Text("${cfg.effectiveDisplayName} (${cfg.resolvedProviderName})") },
          modifier = Modifier.testTag("model_node_pick_cfg_${cfg.id}"),
        )
      }
    }
  }

  if (selectedConfig != null) {
    LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
      Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
          Text(
            text =
              if (selectedConfig.hasKey) "Keystore Credential: ${selectedConfig.maskedKeyHint.ifBlank { "Stored" }}"
              else if (!selectedConfig.requiresApiKey) "No API Key Required (Local Endpoint)"
              else "Missing Credential — Reconnect in AI Models",
            style = MaterialTheme.typography.labelMedium,
          )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          selectedConfig.capabilities.forEach { cap ->
            StatusPill(label = cap.label, tone = PillTone.VIOLET)
          }
        }
        if (onTestAiModelConnection != null) {
          val isTestingThis = testingAiModelId == selectedConfig.id
          OutlinedButton(
            onClick = { onTestAiModelConnection(selectedConfig.id) },
            enabled = testingAiModelId == null,
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("model_node_test_connection_button"),
          ) {
            Text(
              if (isTestingThis) "Testing Provider Connection..."
              else "Test Provider Connection (${selectedConfig.resolvedProviderName})",
            )
          }
        }
      }
    }
  }

  ModelParametersEditorBlock(
    title = "Model Generation Parameters (Node Defaults)",
    support = paramSupport,
    params = parameters,
    onChange = onParametersChange,
  )

  Text("Connected Consumer Agents (${consumerAgentEdges.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
  if (consumerAgentEdges.isEmpty()) {
    Text(
      text = "Connect this AI Model's purple 'AI Model' port to any number of AI Agent nodes on the Canvas.",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  } else {
    consumerAgentEdges.forEach { edge ->
      val agent = byId[edge.targetId]
      Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(agent?.label ?: edge.targetId, style = MaterialTheme.typography.titleSmall)
            Text(
              text = "Role: ${edge.settings.role.label} • Order #${edge.displayOrder + 1}${if (!edge.enabled) " (Disabled)" else ""}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (agent != null) {
            TextButton(onClick = { onOpenAgentNode(agent) }) {
              Text("Open Agent")
            }
          }
        }
      }
    }
  }
}

@Composable
fun ModelParametersEditorBlock(
  title: String,
  support: ModelParameterSupport,
  params: AiModelParameters,
  onChange: (AiModelParameters) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
  Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    if (support.temperature) {
      OutlinedTextField(
        value = params.temperature?.toString() ?: "",
        onValueChange = { onChange(params.copy(temperature = it.toFloatOrNull()?.coerceIn(0f, 2f))) },
        label = { Text("Temperature (Optional)") },
        placeholder = { Text("0.3") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
    }
    if (support.maxTokens) {
      OutlinedTextField(
        value = params.maxTokens?.toString() ?: "",
        onValueChange = { onChange(params.copy(maxTokens = it.filter(Char::isDigit).toIntOrNull())) },
        label = { Text("Max Tokens (Optional)") },
        placeholder = { Text("1400") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
    }
    if (support.topP) {
      OutlinedTextField(
        value = params.topP?.toString() ?: "",
        onValueChange = { onChange(params.copy(topP = it.toFloatOrNull()?.coerceIn(0f, 1f))) },
        label = { Text("Top P (Optional)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
    }
    if (support.topK) {
      OutlinedTextField(
        value = params.topK?.toString() ?: "",
        onValueChange = { onChange(params.copy(topK = it.filter(Char::isDigit).toIntOrNull())) },
        label = { Text("Top K (Optional)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
    }
    if (support.frequencyPenalty) {
        OutlinedTextField(
          value = params.frequencyPenalty?.toString() ?: "",
          onValueChange = { onChange(params.copy(frequencyPenalty = it.toFloatOrNull()?.coerceIn(-2f, 2f))) },
          label = { Text("Frequency Penalty (Optional)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
    }
    if (support.presencePenalty) {
        OutlinedTextField(
          value = params.presencePenalty?.toString() ?: "",
          onValueChange = { onChange(params.copy(presencePenalty = it.toFloatOrNull()?.coerceIn(-2f, 2f))) },
          label = { Text("Presence Penalty (Optional)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
    }
    if (support.stopSequences) {
      OutlinedTextField(
        value = params.stopSequences.joinToString("\n"),
        onValueChange = { raw -> onChange(params.copy(stopSequences = raw.lines().map { it.trim() }.filter { it.isNotEmpty() })) },
        label = { Text("Stop Sequences (Optional)") },
        placeholder = { Text("One stop sequence per line") },
        minLines = 2,
        maxLines = 4,
        modifier = Modifier.fillMaxWidth().testTag("model_param_stop_sequences"),
      )
    }
    if (support.seed) {
      OutlinedTextField(
        value = params.seed?.toString().orEmpty(),
        onValueChange = { onChange(params.copy(seed = it.filter(Char::isDigit).toIntOrNull())) },
        label = { Text("Seed (Optional)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("model_param_seed"),
      )
    }
    if (support.streaming) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Streaming (Optional)", style = MaterialTheme.typography.bodySmall)
        Switch(checked = params.streaming == true, onCheckedChange = { onChange(params.copy(streaming = it)) })
      }
    }
  if (support.jsonMode) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text("JSON Response Mode (Optional)", style = MaterialTheme.typography.bodySmall)
      Switch(
        checked = params.jsonMode == true,
        onCheckedChange = { onChange(params.copy(jsonMode = it)) },
      )
    }
  }
  }
}

@Composable
fun ConnectionOverridesDialog(
  connection: WorkflowConnection,
  sourceNode: WorkflowNode?,
  targetNode: WorkflowNode?,
  support: ModelParameterSupport = ModelParameterSupport(),
  onDismiss: () -> Unit,
  onSave: (WorkflowConnection) -> Unit,
) {
  var enabled by remember(connection.id) { mutableStateOf(connection.enabled) }
  var role by remember(connection.id) { mutableStateOf(connection.settings.role) }
  var timeoutText by remember(connection.id) { mutableStateOf(connection.settings.timeoutMs?.toString().orEmpty()) }
  var requiresApproval by remember(connection.id) { mutableStateOf(connection.settings.requiresApproval) }
  var permissionScope by remember(connection.id) { mutableStateOf(connection.settings.permissionScope) }
  var params by remember(connection.id) { mutableStateOf(connection.settings.parameterOverrides ?: AiModelParameters()) }

  val isModelEdge = connection.parsedConnectionType() == WorkflowConnectionType.AI_MODEL

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text("${sourceNode?.label ?: connection.sourceId} -> ${targetNode?.label ?: connection.targetId}")
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Connection Enabled", style = MaterialTheme.typography.titleSmall)
          Switch(checked = enabled, onCheckedChange = { enabled = it })
        }

        if (isModelEdge) {
          Text("Model Role", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(AiModelRole.entries) { r ->
              FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r.label) })
            }
          }
          ModelParametersEditorBlock(
            title = "Per-Connection Parameter Overrides (does not mutate shared node)",
            support = support,
            params = params,
            onChange = { params = it },
          )
        } else {
          OutlinedTextField(
            value = permissionScope,
            onValueChange = { permissionScope = it },
            label = { Text("Permission Scope (e.g. workspace_default, read_only, denied)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Require Human Approval", style = MaterialTheme.typography.bodySmall)
            Switch(checked = requiresApproval, onCheckedChange = { requiresApproval = it })
          }
        }

        OutlinedTextField(
          value = timeoutText,
          onValueChange = { timeoutText = it.filter(Char::isDigit) },
          label = { Text("Connection Timeout Override (ms)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val hasAnyOverride =
            params.temperature != null ||
              params.maxTokens != null ||
              params.topP != null ||
              params.topK != null ||
              params.frequencyPenalty != null ||
              params.presencePenalty != null ||
              params.stopSequences.isNotEmpty() ||
              params.seed != null ||
              params.streaming != null ||
              params.jsonMode != null
          onSave(
            connection.copy(
              enabled = enabled,
              settings =
                connection.settings.copy(
                  role = role,
                  timeoutMs = timeoutText.toIntOrNull()?.coerceIn(1000, 300000),
                  requiresApproval = requiresApproval,
                  permissionScope = permissionScope.trim().ifBlank { "workspace_default" },
                  parameterOverrides = if (isModelEdge && hasAnyOverride) params else null,
                ),
            )
          )
          onDismiss()
        },
        modifier = Modifier.testTag("edge_overrides_save_button"),
      ) {
        Text("Save Edge")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
