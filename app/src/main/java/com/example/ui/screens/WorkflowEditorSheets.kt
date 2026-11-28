package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.HttpMethodType
import com.example.domain.model.WorkflowConnection
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import com.example.ui.components.accentColor
import com.example.ui.components.icon

private data class NodePaletteGroup(
  val title: String,
  val types: List<WorkflowNodeType>,
)

private val nodePaletteGroups =
  listOf(
    NodePaletteGroup(
      "Triggers",
      listOf(
        WorkflowNodeType.TRIGGER_MANUAL,
        WorkflowNodeType.TRIGGER_WEBHOOK,
        WorkflowNodeType.TRIGGER_SCHEDULE,
        WorkflowNodeType.TRIGGER_APP_EVENT,
        WorkflowNodeType.TRIGGER_POLLING,
      ),
    ),
    NodePaletteGroup(
      "Actions & Integrations",
      listOf(
        WorkflowNodeType.ACTION_HTTP,
        WorkflowNodeType.ACTION_APP,
        WorkflowNodeType.CUSTOM_CODE,
        WorkflowNodeType.SUB_WORKFLOW,
        WorkflowNodeType.ERROR_HANDLER,
      ),
    ),
    NodePaletteGroup(
      "Logic & Data Routing",
      listOf(
        WorkflowNodeType.LOGIC_IF,
        WorkflowNodeType.LOGIC_SWITCH,
        WorkflowNodeType.LOGIC_MERGE,
        WorkflowNodeType.LOGIC_LOOP,
        WorkflowNodeType.LOGIC_WAIT,
        WorkflowNodeType.DATA_FILTER,
        WorkflowNodeType.DATA_TRANSFORM,
      ),
    ),
    NodePaletteGroup(
      "AI & MCP Intelligence",
      listOf(
        WorkflowNodeType.AI_MODEL,
        WorkflowNodeType.AI_AGENT,
        WorkflowNodeType.MCP_TOOL,
      ),
    ),
  )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddWorkflowNodeSheet(
  onDismiss: () -> Unit,
  onAddNode: (WorkflowNodeType) -> Unit,
) {
  ModalBottomSheet(onDismissRequest = onDismiss) {
    LazyColumn(
      modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      item {
        Text(
          text = "Add Workflow Node",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "Select a trigger, logic block, HTTP action, AI step, or MCP tool.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      nodePaletteGroups.forEach { group ->
        item {
          Spacer(Modifier.height(6.dp))
          Text(
            text = group.title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        items(group.types) { type ->
          Card(
            onClick = { onAddNode(type) },
            modifier = Modifier.fillMaxWidth().testTag("palette_node_${type.wireValue}"),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                color = type.accentColor().copy(alpha = 0.14f),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.size(38.dp),
              ) {
                Icon(
                  imageVector = type.icon(),
                  contentDescription = null,
                  tint = type.accentColor(),
                  modifier = Modifier.padding(8.dp),
                )
              }
              Spacer(Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(type.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                  text =
                    when {
                      type.isTrigger -> "Starts workflow execution"
                      type == WorkflowNodeType.ACTION_HTTP -> "Executes HTTPS request during Test Preview"
                      type == WorkflowNodeType.AI_MODEL || type == WorkflowNodeType.AI_AGENT -> "Runs Gemini via Firebase AI Logic"
                      else -> "Routes or transforms workflow step payload"
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
      item { Spacer(Modifier.height(24.dp)) }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NodeInspectorSheet(
  node: WorkflowNode,
  allNodes: List<WorkflowNode>,
  connections: List<WorkflowConnection>,
  onDismiss: () -> Unit,
  onSaveNode: (WorkflowNode) -> Unit,
  onDeleteNode: (String) -> Unit,
  onAddConnection: (sourceId: String, targetId: String, branchLabel: String) -> Unit,
  onRemoveConnection: (String) -> Unit,
) {
  var label by remember(node.id) { mutableStateOf(node.label) }
  var integrationId by remember(node.id) { mutableStateOf(node.integrationId) }
  var endpointOrExpr by remember(node.id) { mutableStateOf(node.endpointOrExpression) }
  var configSummary by remember(node.id) { mutableStateOf(node.configSummary) }
  var payloadTemplate by remember(node.id) { mutableStateOf(node.payloadTemplate) }
  var showTargetPicker by remember { mutableStateOf(false) }
  var stagedRemovedEdgeIds by remember(node.id) { mutableStateOf(setOf<String>()) }
  var stagedAddedConnections by remember(node.id) { mutableStateOf(listOf<Pair<String, String>>()) }
  var selectedBranch by remember(node.id) {
    mutableStateOf(
      when (node.type) {
        WorkflowNodeType.LOGIC_IF, WorkflowNodeType.DATA_FILTER -> "true"
        WorkflowNodeType.ERROR_HANDLER -> "error"
        else -> "main"
      }
    )
  }

  val visibleExistingOutgoing = connections.filter { it.sourceId == node.id && it.id !in stagedRemovedEdgeIds }
  val totalOutgoingCount = visibleExistingOutgoing.size + stagedAddedConnections.size
  val availableTargets = allNodes.filter { candidate ->
    candidate.id != node.id &&
      visibleExistingOutgoing.none { it.targetId == candidate.id } &&
      stagedAddedConnections.none { it.first == candidate.id }
  }
  val branchOptions =
    when (node.type) {
      WorkflowNodeType.LOGIC_IF, WorkflowNodeType.DATA_FILTER -> listOf("true", "false", "main", "error")
      else -> listOf("main", "error", "true", "false")
    }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .imePadding()
          .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(node.type.icon(), contentDescription = null, tint = node.type.accentColor())
        Spacer(Modifier.width(8.dp))
        Column {
          Text("Inspect Node", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
          Text(node.type.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
      }

      OutlinedTextField(
        value = label,
        onValueChange = { label = it },
        label = { Text("Node Label") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("inspector_label_input"),
      )

      if (node.type == WorkflowNodeType.ACTION_HTTP) {
        val currentMethod =
          HttpMethodType.entries.firstOrNull {
            configSummary.trim().uppercase().startsWith(it.wireValue)
          } ?: if (payloadTemplate.trim().let { it.isNotEmpty() && it != "{}" }) HttpMethodType.POST else HttpMethodType.GET
        Text("HTTP Method", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(HttpMethodType.entries) { method ->
            FilterChip(
              selected = currentMethod == method,
              onClick = {
                val stripped =
                  configSummary.trim().replace(Regex("^(GET|POST|PUT|PATCH|DELETE)\\s*", RegexOption.IGNORE_CASE), "")
                configSummary = if (stripped.isBlank()) method.wireValue else "${method.wireValue} $stripped"
              },
              label = { Text(method.wireValue) },
            )
          }
        }
      }

      OutlinedTextField(
        value = endpointOrExpr,
        onValueChange = { endpointOrExpr = it },
        label = {
          Text(
            when (node.type) {
              WorkflowNodeType.ACTION_HTTP -> "HTTPS URL (supports {{ \$json.* }})"
              WorkflowNodeType.TRIGGER_SCHEDULE -> "Cron Expression (e.g. 0 * * * *)"
              WorkflowNodeType.LOGIC_IF, WorkflowNodeType.DATA_FILTER -> "Condition Expression"
              WorkflowNodeType.TRIGGER_WEBHOOK -> "Webhook Path (e.g. /hooks/orders)"
              else -> "Endpoint / Expression / Tool Name"
            }
          )
        },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("inspector_endpoint_input"),
      )

      OutlinedTextField(
        value = configSummary,
        onValueChange = { configSummary = it },
        label = {
          Text(
            if (node.type == WorkflowNodeType.AI_MODEL || node.type == WorkflowNodeType.AI_AGENT)
              "Prompt / Instruction"
            else
              "Configuration Summary"
          )
        },
        minLines = 2,
        maxLines = 4,
        modifier = Modifier.fillMaxWidth(),
      )

      OutlinedTextField(
        value = integrationId,
        onValueChange = { integrationId = it },
        label = { Text("Linked Integration / Server ID (optional)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      OutlinedTextField(
        value = payloadTemplate,
        onValueChange = { payloadTemplate = it },
        label = { Text("JSON Payload Template") },
        minLines = 3,
        maxLines = 6,
        modifier = Modifier.fillMaxWidth(),
      )

      Text("Outgoing Connections ($totalOutgoingCount)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
      visibleExistingOutgoing.forEach { edge ->
        val targetName = allNodes.firstOrNull { it.id == edge.targetId }?.label ?: edge.targetId
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant,
          shape = MaterialTheme.shapes.small,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("-> $targetName (${edge.branchLabel})", style = MaterialTheme.typography.bodySmall)
            IconButton(onClick = { stagedRemovedEdgeIds = stagedRemovedEdgeIds + edge.id }) {
              Icon(Icons.Default.DeleteOutline, contentDescription = "Remove connection")
            }
          }
        }
      }
      stagedAddedConnections.forEach { (targetId, branch) ->
        val targetName = allNodes.firstOrNull { it.id == targetId }?.label ?: targetId
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
          shape = MaterialTheme.shapes.small,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("-> $targetName ($branch • pending)", style = MaterialTheme.typography.bodySmall)
            IconButton(
              onClick = {
                stagedAddedConnections = stagedAddedConnections.filterNot { it.first == targetId }
              }
            ) {
              Icon(Icons.Default.DeleteOutline, contentDescription = "Remove pending connection")
            }
          }
        }
      }

      if (availableTargets.isNotEmpty()) {
        OutlinedButton(
          onClick = { showTargetPicker = !showTargetPicker },
          modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
        ) {
          Icon(Icons.Default.AddLink, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(if (showTargetPicker) "Hide Target Nodes" else "Connect to Another Node")
        }
        if (showTargetPicker) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(branchOptions) { branch ->
              FilterChip(
                selected = selectedBranch == branch,
                onClick = { selectedBranch = branch },
                label = { Text("Branch: $branch") },
              )
            }
          }
          availableTargets.forEach { target ->
            OutlinedButton(
              onClick = {
                stagedAddedConnections = stagedAddedConnections + (target.id to selectedBranch)
                showTargetPicker = false
              },
              modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
            ) {
              Text("Link -> ${target.label} ($selectedBranch)")
            }
          }
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
          onClick = {
            onDeleteNode(node.id)
            onDismiss()
          },
          colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.defaultMinSize(minHeight = 48.dp),
        ) {
          Text("Delete")
        }
        Button(
          onClick = {
            onSaveNode(
              node.copy(
                label = label.trim().ifBlank { node.type.label },
                integrationId = integrationId.trim(),
                endpointOrExpression = endpointOrExpr.trim(),
                configSummary = configSummary.trim(),
                payloadTemplate = payloadTemplate.ifBlank { "{}" },
              )
            )
            stagedRemovedEdgeIds.forEach(onRemoveConnection)
            stagedAddedConnections.forEach { (targetId, branch) ->
              onAddConnection(node.id, targetId, branch)
            }
            onDismiss()
          },
          modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("inspector_apply_button"),
        ) {
          Text("Apply Changes")
        }
      }
      Spacer(Modifier.height(20.dp))
    }
  }
}
