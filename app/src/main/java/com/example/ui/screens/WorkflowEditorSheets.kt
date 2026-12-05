package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.AutomationRepository
import com.example.domain.engine.AiWorkflowGenerator
import com.example.domain.engine.NodeConfigurationEngine
import com.example.domain.engine.WorkflowGraphValidator
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiModelConnectionSettings
import com.example.domain.model.AiModelRole
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.McpServerConnection
import com.example.domain.model.NodeCatalogItem
import com.example.domain.model.NodeCategoryCatalog
import com.example.domain.model.NodeImplementationStatus
import com.example.domain.model.PortDirection
import com.example.domain.model.SecretSanitizer
import com.example.domain.model.WorkflowConnection
import com.example.domain.model.WorkflowDocument
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.JsonCodeBlock
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.NodeExecutionDebugSnapshot
import com.example.ui.viewmodel.CanvasNodeRuntimeStatus
import org.json.JSONObject

private enum class NodePaletteFilter(val label: String) {
  ALL("All (40)"),
  FAVORITES("Favorites"),
  RECENT("Recent"),
  RUNNABLE("Runnable"),
  PLANNED("Planned"),
  TRIGGERS("Triggers"),
  AI_MCP("AI & MCP"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddWorkflowNodeSheet(
  onDismiss: () -> Unit,
  onAddNode: (WorkflowNodeType) -> Unit,
  onAddCatalogItem: ((NodeCatalogItem) -> Unit)? = null,
  recentCatalogIds: List<String> = emptyList(),
  favoriteCatalogIds: Set<String> = emptySet(),
  onToggleFavorite: (String) -> Unit = {},
  selectedNodeLabel: String? = null,
  onAddCatalogItemWithOptions: ((NodeCatalogItem, connectFromSelected: Boolean) -> Unit)? = null,
) {
  ModalBottomSheet(onDismissRequest = onDismiss) {
    NodeLibraryPanelContent(
      onAddNode = onAddNode,
      onAddCatalogItem = onAddCatalogItem,
      recentCatalogIds = recentCatalogIds,
      favoriteCatalogIds = favoriteCatalogIds,
      onToggleFavorite = onToggleFavorite,
      selectedNodeLabel = selectedNodeLabel,
      onAddCatalogItemWithOptions = onAddCatalogItemWithOptions,
      modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp),
    )
  }
}

@Composable
fun NodeLibraryPanelContent(
  onAddNode: (WorkflowNodeType) -> Unit,
  onAddCatalogItem: ((NodeCatalogItem) -> Unit)? = null,
  recentCatalogIds: List<String> = emptyList(),
  favoriteCatalogIds: Set<String> = emptySet(),
  onToggleFavorite: (String) -> Unit = {},
  selectedNodeLabel: String? = null,
  onAddCatalogItemWithOptions: ((NodeCatalogItem, connectFromSelected: Boolean) -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  var searchQuery by remember { mutableStateOf("") }
  var filter by remember { mutableStateOf(NodePaletteFilter.ALL) }
  var selectedCategoryNumber by remember { mutableStateOf<Int?>(null) }
  var connectFromSelected by remember(selectedNodeLabel) { mutableStateOf(selectedNodeLabel != null) }

  val filteredItems =
    remember(searchQuery, filter, selectedCategoryNumber, recentCatalogIds, favoriteCatalogIds) {
      val q = searchQuery.trim().lowercase()
      val base =
        NodeCategoryCatalog.items.filter { item ->
          val matchesCategory = selectedCategoryNumber == null || item.categoryNumber == selectedCategoryNumber
          val matchesFilter =
            when (filter) {
              NodePaletteFilter.ALL -> true
              NodePaletteFilter.FAVORITES -> item.id in favoriteCatalogIds
              NodePaletteFilter.RECENT -> item.id in recentCatalogIds
              NodePaletteFilter.RUNNABLE -> item.status == NodeImplementationStatus.IMPLEMENTED
              NodePaletteFilter.PLANNED -> item.status == NodeImplementationStatus.PLANNED
              NodePaletteFilter.TRIGGERS -> item.nodeType.isTrigger
              NodePaletteFilter.AI_MCP ->
                item.nodeType == WorkflowNodeType.AI_MODEL ||
                  item.nodeType == WorkflowNodeType.AI_AGENT ||
                  item.nodeType == WorkflowNodeType.MEMORY ||
                  item.nodeType == WorkflowNodeType.MCP_TOOL
            }
          val matchesSearch =
            q.isEmpty() ||
              item.name.lowercase().contains(q) ||
              item.categoryTitle.lowercase().contains(q) ||
              item.description.lowercase().contains(q)
          matchesCategory && matchesFilter && matchesSearch
        }
      if (filter == NodePaletteFilter.RECENT) {
        val orderMap = recentCatalogIds.withIndex().associate { it.value to it.index }
        base.sortedBy { orderMap[it.id] ?: Int.MAX_VALUE }
      } else {
        base
      }
    }

  LazyColumn(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      Text(
        text = "Node Library",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = "Browse 40 automation categories. Runnable nodes execute live; star items to pin favorites.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(Modifier.height(8.dp))
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        label = { Text("Search 40 node categories...") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("node_palette_search_input"),
      )
      if (!selectedNodeLabel.isNullOrBlank() && onAddCatalogItemWithOptions != null) {
        Spacer(Modifier.height(6.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Connect from '$selectedNodeLabel'",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Switch(
            checked = connectFromSelected,
            onCheckedChange = { connectFromSelected = it },
            modifier = Modifier.testTag("palette_connect_selected_switch"),
          )
        }
      }
    }

    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(NodePaletteFilter.entries) { f ->
          FilterChip(
            selected = filter == f && selectedCategoryNumber == null,
            onClick = {
              filter = f
              selectedCategoryNumber = null
            },
            label = { Text(f.label) },
            modifier = Modifier.testTag("palette_filter_${f.name.lowercase()}"),
          )
        }
      }
    }

    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(NodeCategoryCatalog.categories) { cat ->
          FilterChip(
            selected = selectedCategoryNumber == cat.number,
            onClick = {
              selectedCategoryNumber = if (selectedCategoryNumber == cat.number) null else cat.number
            },
            label = { Text("${cat.number}. ${cat.title}", maxLines = 1) },
          )
        }
      }
    }

    if (filteredItems.isEmpty()) {
      item {
        Text(
          text = "No matching nodes in this view.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(vertical = 8.dp),
        )
      }
    }

    items(filteredItems, key = { it.id }) { item ->
      val isFav = item.id in favoriteCatalogIds
      val ports =
        remember(item.nodeType) {
          WorkflowGraphValidator.portsForNode(
            WorkflowNode(id = "_preview_${item.id}", type = item.nodeType, label = item.name)
          )
        }
      val inLabels = ports.filter { it.direction == PortDirection.INPUT }.joinToString(", ") { it.label }
      val outLabels = ports.filter { it.direction == PortDirection.OUTPUT }.joinToString(", ") { it.label }
      LwflowGlassCard(
        onClick = {
          when {
            onAddCatalogItemWithOptions != null -> onAddCatalogItemWithOptions(item, connectFromSelected)
            onAddCatalogItem != null -> onAddCatalogItem(item)
            else -> onAddNode(item.nodeType)
          }
        },
        modifier = Modifier.fillMaxWidth().testTag("palette_node_${item.id}"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          N8nNodeTypeBadge(nodeType = item.nodeType)
          Spacer(Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = item.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              StatusPill(
                label = item.status.label,
                tone =
                  if (item.status == NodeImplementationStatus.IMPLEMENTED) PillTone.SUCCESS
                  else PillTone.WARNING,
              )
            }
            Text(
              text = "${item.categoryNumber}. ${item.categoryTitle}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = item.description,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "In: ${inLabels.ifBlank { "Trigger" }} • Out: ${outLabels.ifBlank { "None" }}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          IconButton(
            onClick = { onToggleFavorite(item.id) },
            modifier = Modifier.size(48.dp).testTag("palette_favorite_${item.id}"),
          ) {
            Icon(
              imageVector = if (isFav) Icons.Default.Star else Icons.Default.StarBorder,
              contentDescription = if (isFav) "Remove favorite" else "Pin favorite",
              tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
    item { Spacer(Modifier.height(24.dp)) }
  }
}

private val inspectorTabEntries =
  listOf(
    "setup" to "Parameters",
    "options" to "Settings",
    "test" to "Input",
    "results" to "Output",
    "help" to "Docs",
  )

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NodeInspectorSheet(
  node: WorkflowNode,
  allNodes: List<WorkflowNode>,
  connections: List<WorkflowConnection>,
  testingNodeId: String? = null,
  onDismiss: () -> Unit,
  onSaveNode: (WorkflowNode) -> Unit,
  onDeleteNode: (String) -> Unit,
  onDuplicateNode: (String) -> Unit = {},
  onAddConnection: (sourceId: String, targetId: String, branchLabel: String) -> Unit,
  onRemoveConnection: (String) -> Unit,
  onTestSingleNode: (WorkflowNode, String, (AutomationRepository.SingleNodeTestResult) -> Unit) -> Unit = { _, _, _ -> },
  onSuggestNodeField: (WorkflowNode, String, String, (AiWorkflowGenerator.AiFieldSuggestion) -> Unit) -> Unit = { _, _, _, _ -> },
  aiModels: List<AiModelConfig> = emptyList(),
  mcpServers: List<McpServerConnection> = emptyList(),
  selectedMcpToolIds: Set<String> = emptySet(),
  onOpenNode: (WorkflowNode) -> Unit = {},
  onAddTypedConnection: (sourceId: String, sourcePortId: String, targetId: String, targetPortId: String, settings: AiModelConnectionSettings) -> Unit = { s, _, t, _, _ ->
    onAddConnection(s, t, "main")
  },
  onUpdateConnection: (String, (WorkflowConnection) -> WorkflowConnection) -> Unit = { _, _ -> },
  onToggleConnectionEnabled: (String) -> Unit = {},
  onReorderConnection: (String, Int) -> Unit = { _, _ -> },
  onCreateConnectedResourceNode: (consumerNodeId: String, resourceType: WorkflowNodeType, aiModelConfig: AiModelConfig?, role: AiModelRole, mcpServer: McpServerConnection?) -> Unit = { _, _, _, _, _ -> },
  debugSnapshot: NodeExecutionDebugSnapshot? = null,
  testingAiModelId: String? = null,
  onTestAiModelConnection: ((String) -> Unit)? = null,
  onRetryFailedNode: (String) -> Unit = {},
  onDiagnoseNodeWithAi: (WorkflowNode) -> Unit = {},
  isDiagnosingWithAi: Boolean = false,
  ownerWorkflowId: String = "",
  connectedAccounts: List<ConnectedAccount> = emptyList(),
  availableWorkflows: List<WorkflowDocument> = emptyList(),
) {
  val sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
    NodeInspectorContent(
      node = node,
      allNodes = allNodes,
      connections = connections,
      testingNodeId = testingNodeId,
      onDismiss = onDismiss,
      onSaveNode = onSaveNode,
      onDeleteNode = onDeleteNode,
      onDuplicateNode = onDuplicateNode,
      onAddConnection = onAddConnection,
      onRemoveConnection = onRemoveConnection,
      onTestSingleNode = onTestSingleNode,
      onSuggestNodeField = onSuggestNodeField,
      aiModels = aiModels,
      mcpServers = mcpServers,
      selectedMcpToolIds = selectedMcpToolIds,
      onOpenNode = onOpenNode,
      onAddTypedConnection = onAddTypedConnection,
      onUpdateConnection = onUpdateConnection,
      onToggleConnectionEnabled = onToggleConnectionEnabled,
      onReorderConnection = onReorderConnection,
      onCreateConnectedResourceNode = onCreateConnectedResourceNode,
      debugSnapshot = debugSnapshot,
      testingAiModelId = testingAiModelId,
      onTestAiModelConnection = onTestAiModelConnection,
      onRetryFailedNode = onRetryFailedNode,
      onDiagnoseNodeWithAi = onDiagnoseNodeWithAi,
      isDiagnosingWithAi = isDiagnosingWithAi,
      ownerWorkflowId = ownerWorkflowId,
      connectedAccounts = connectedAccounts,
      availableWorkflows = availableWorkflows,
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NodeInspectorContent(
  node: WorkflowNode,
  allNodes: List<WorkflowNode>,
  connections: List<WorkflowConnection>,
  testingNodeId: String? = null,
  onDismiss: () -> Unit,
  onSaveNode: (WorkflowNode) -> Unit,
  onDeleteNode: (String) -> Unit,
  onDuplicateNode: (String) -> Unit = {},
  onAddConnection: (sourceId: String, targetId: String, branchLabel: String) -> Unit,
  onRemoveConnection: (String) -> Unit,
  onTestSingleNode: (WorkflowNode, String, (AutomationRepository.SingleNodeTestResult) -> Unit) -> Unit = { _, _, _ -> },
  onSuggestNodeField: (WorkflowNode, String, String, (AiWorkflowGenerator.AiFieldSuggestion) -> Unit) -> Unit = { _, _, _, _ -> },
  aiModels: List<AiModelConfig> = emptyList(),
  mcpServers: List<McpServerConnection> = emptyList(),
  selectedMcpToolIds: Set<String> = emptySet(),
  onOpenNode: (WorkflowNode) -> Unit = {},
  onAddTypedConnection: (sourceId: String, sourcePortId: String, targetId: String, targetPortId: String, settings: AiModelConnectionSettings) -> Unit = { s, _, t, _, _ ->
    onAddConnection(s, t, "main")
  },
  onUpdateConnection: (String, (WorkflowConnection) -> WorkflowConnection) -> Unit = { _, _ -> },
  onToggleConnectionEnabled: (String) -> Unit = {},
  onReorderConnection: (String, Int) -> Unit = { _, _ -> },
  onCreateConnectedResourceNode: (consumerNodeId: String, resourceType: WorkflowNodeType, aiModelConfig: AiModelConfig?, role: AiModelRole, mcpServer: McpServerConnection?) -> Unit = { _, _, _, _, _ -> },
  debugSnapshot: NodeExecutionDebugSnapshot? = null,
  testingAiModelId: String? = null,
  onTestAiModelConnection: ((String) -> Unit)? = null,
  onRetryFailedNode: (String) -> Unit = {},
  onDiagnoseNodeWithAi: (WorkflowNode) -> Unit = {},
  isDiagnosingWithAi: Boolean = false,
  ownerWorkflowId: String = "",
  connectedAccounts: List<ConnectedAccount> = emptyList(),
  availableWorkflows: List<WorkflowDocument> = emptyList(),
  modifier: Modifier = Modifier,
) {
  val initialSnapshot = remember(node.id) { NodeConfigurationEngine.readSnapshot(node) }
  var selectedTab by remember(node.id) { mutableIntStateOf(0) }
  var label by remember(node.id) { mutableStateOf(node.label) }
  var paramValues by remember(node.id) { mutableStateOf(initialSnapshot.values.toMap()) }
  var runtimeSettings by remember(node.id) { mutableStateOf(initialSnapshot.settings) }
  var routingPolicy by remember(node.id) { mutableStateOf(node.parsedAgentRoutingPolicy()) }
  var modelParams by remember(node.id) { mutableStateOf(node.parsedModelParameters()) }
  var selectedAiModelConfigId by remember(node.id) { mutableStateOf(node.parsedConfigObject().optString("aiModelConfigId")) }
  var editingEdgeForOverrides by remember(node.id) { mutableStateOf<WorkflowConnection?>(null) }
  var sampleTestInput by remember(node.id) { mutableStateOf("{\n  \"event\": \"test_preview\",\n  \"status\": \"ok\"\n}") }

  var showTargetPicker by remember { mutableStateOf(false) }
  var showDeleteConfirm by remember { mutableStateOf(false) }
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

  // Inline AI Field Assistant preview (NEVER overwrites original field unless user taps Accept)
  var loadingAiField by remember { mutableStateOf<String?>(null) }
  var pendingSuggestion by remember { mutableStateOf<AiWorkflowGenerator.AiFieldSuggestion?>(null) }
  var editableSuggestionValue by remember { mutableStateOf("") }
  var originalSuggestionValue by remember { mutableStateOf("") }
  var localTestResult by remember(node.id) { mutableStateOf<AutomationRepository.SingleNodeTestResult?>(null) }

  fun buildDraftNode(): WorkflowNode {
    val applied =
      NodeConfigurationEngine.applyToNode(
        baseNode = node,
        values = paramValues,
        settings = runtimeSettings,
        labelOverride = label,
        preserveExistingConfigKeys = true,
      )
    val cfgObj = SecretSanitizer.stripSecretsFromJsonObject(applied.parsedConfigObject())
    if (ownerWorkflowId.isNotBlank() && node.type == WorkflowNodeType.SUB_WORKFLOW) {
      cfgObj.put("ownerWorkflowId", ownerWorkflowId)
    }
    when (node.type) {
      WorkflowNodeType.AI_AGENT -> cfgObj.put("routingPolicy", routingPolicy.toJson())
      WorkflowNodeType.AI_MODEL -> {
        if (selectedAiModelConfigId.isNotBlank()) cfgObj.put("aiModelConfigId", selectedAiModelConfigId)
        cfgObj.put("parameters", modelParams.toJson())
      }
      else -> Unit
    }
    return applied.copy(
      configJson = SecretSanitizer.stripSecretsFromJsonObject(cfgObj).toString(),
    )
  }

  val liveDraftNode =
    remember(node, label, paramValues, runtimeSettings, ownerWorkflowId, routingPolicy, modelParams, selectedAiModelConfigId) {
      buildDraftNode()
    }
  val liveValidationErrors =
    remember(liveDraftNode, initialSnapshot.schema, initialSnapshot.effectiveStatus, initialSnapshot.catalogItem) {
      NodeConfigurationEngine.validateNode(
        node = liveDraftNode,
        snapshot =
          initialSnapshot.copy(
            values = paramValues,
            settings = runtimeSettings,
          ),
      )
    }

  fun triggerFieldSuggestion(fieldKey: String, currentVal: String) {
    loadingAiField = fieldKey
    originalSuggestionValue = currentVal
    onSuggestNodeField(buildDraftNode(), fieldKey, currentVal) { suggestion ->
      loadingAiField = null
      pendingSuggestion = suggestion
      editableSuggestionValue = suggestion.suggestedValue
    }
  }

  val incomingEdges = connections.filter { it.targetId == node.id }
  val visibleExistingOutgoing = connections.filter { it.sourceId == node.id && it.id !in stagedRemovedEdgeIds }
  val totalOutgoingCount = visibleExistingOutgoing.size + stagedAddedConnections.size
  val availableTargets =
    allNodes.filter { candidate ->
      candidate.id != node.id &&
        WorkflowGraphValidator.arePortsCompatible(node, "main", candidate, "main").compatible &&
        visibleExistingOutgoing.none { it.targetId == candidate.id } &&
        stagedAddedConnections.none { it.first == candidate.id }
    }
  val branchOptions =
    when (node.type) {
      WorkflowNodeType.LOGIC_IF, WorkflowNodeType.DATA_FILTER -> listOf("true", "false", "main", "error")
      else -> listOf("main", "error", "true", "false")
    }

  Column(
    modifier =
      modifier.fillMaxWidth()
        .navigationBarsPadding()
        .imePadding()
        .padding(horizontal = 20.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
      // n8n-style Node Modal Header (Icon Badge + Title + Execute step + Actions)
      val isRunningThis = testingNodeId == node.id
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          N8nNodeTypeBadge(nodeType = node.type, enabled = runtimeSettings.enabled)
          Spacer(Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = label.ifBlank { "Inspect Node" },
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${node.type.label} • ${node.type.n8nArchetype().badgeLabel}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            StatusPill(
              label =
                when {
                  isRunningThis -> "Running"
                  liveValidationErrors.any { it.isBlocking } -> "Needs attention"
                  !runtimeSettings.enabled -> "Disabled"
                  debugSnapshot != null -> debugSnapshot.status.label
                  else -> "Ready"
                },
              tone =
                when {
                  isRunningThis -> PillTone.PRIMARY
                  liveValidationErrors.any { it.isBlocking } -> PillTone.ERROR
                  !runtimeSettings.enabled -> PillTone.WARNING
                  debugSnapshot?.status == CanvasNodeRuntimeStatus.SUCCEEDED -> PillTone.SUCCESS
                  debugSnapshot?.status == CanvasNodeRuntimeStatus.FAILED -> PillTone.ERROR
                  else -> PillTone.NEUTRAL
                },
            )
          }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
          Button(
            onClick = {
              onTestSingleNode(buildDraftNode(), sampleTestInput) { res ->
                localTestResult = res
                selectedTab = 3
              }
            },
            enabled = !isRunningThis && liveValidationErrors.none { it.isBlocking },
            colors =
              ButtonDefaults.buttonColors(
                containerColor = androidx.compose.ui.graphics.Color(0xFFFF6D5A),
                contentColor = androidx.compose.ui.graphics.Color.White,
              ),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier.defaultMinSize(minHeight = 36.dp).testTag("inspector_header_execute_button"),
          ) {
            if (isRunningThis) {
              CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = androidx.compose.ui.graphics.Color.White)
            } else {
              Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
              Spacer(Modifier.width(3.dp))
              Text("Execute step", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            }
          }
          IconButton(
            onClick = {
              onDuplicateNode(node.id)
              onDismiss()
            },
            modifier = Modifier.testTag("inspector_duplicate_button"),
          ) {
            Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate node")
          }
          IconButton(
            onClick = { showDeleteConfirm = true },
            modifier = Modifier.testTag("inspector_delete_icon_button"),
          ) {
            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete node", tint = MaterialTheme.colorScheme.error)
          }
          IconButton(onClick = onDismiss, modifier = Modifier.testTag("inspector_close_button")) {
            Icon(Icons.Default.Close, contentDescription = "Close inspector")
          }
        }
      }

      // n8n Inspector Tabs: Parameters | Settings | Input | Output | Docs
      ScrollableTabRow(
        selectedTabIndex = selectedTab,
        edgePadding = 0.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        inspectorTabEntries.forEachIndexed { idx, (tagSuffix, title) ->
          Tab(
            selected = selectedTab == idx,
            onClick = { selectedTab = idx },
            text = { Text(title, fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium) },
            modifier = Modifier.testTag("inspector_tab_$tagSuffix"),
          )
        }
      }

      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {

      // Inline AI Field Suggestion Preview Card (Accept / Edit / Reject)
      AnimatedVisibility(visible = pendingSuggestion != null) {
        pendingSuggestion?.let { suggestion ->
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("AI Suggestion • ${suggestion.fieldName}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = { pendingSuggestion = null }) {
                  Icon(Icons.Default.Close, contentDescription = "Dismiss AI suggestion")
                }
              }
              Text(suggestion.rationale, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
              Text("Original", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
              Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().testTag("ai_field_original_preview"),
              ) {
                Text(
                  originalSuggestionValue.ifBlank { "No prompt text yet." },
                  modifier = Modifier.padding(10.dp),
                  style = MaterialTheme.typography.bodySmall,
                )
              }
              OutlinedTextField(
                value = editableSuggestionValue,
                onValueChange = { editableSuggestionValue = it },
                label = { Text("Preview & Edit Before Accepting") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth().testTag("ai_field_preview_input"),
              )
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                  onClick = {
                    val accepted = editableSuggestionValue
                    val matchedParam =
                      NodeConfigurationEngine.visibleParameters(initialSnapshot.schema, paramValues)
                        .firstOrNull { it.aiAssistField.equals(suggestion.fieldName, ignoreCase = true) }
                        ?: initialSnapshot.schema.parameters.firstOrNull {
                          it.aiAssistField.equals(suggestion.fieldName, ignoreCase = true)
                        }
                    if (matchedParam != null) {
                      paramValues = paramValues + (matchedParam.key to accepted)
                    }
                    pendingSuggestion = null
                  },
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ai_field_accept_button"),
                ) {
                  Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Accept")
                }
                OutlinedButton(
                  onClick = {
                    pendingSuggestion = null
                    editableSuggestionValue = ""
                    originalSuggestionValue = ""
                  },
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ai_field_reject_button"),
                ) {
                  Text("Cancel")
                }
              }
            }
          }
        }
      }

      when (selectedTab) {
        0 -> {
          // ---- TAB 1: PARAMETERS (Universal n8n Node Configuration Renderer) ----
          OutlinedTextField(
            value = label,
            onValueChange = { label = it },
            label = { Text("Node Name") },
            singleLine = true,
            isError = label.isBlank(),
            supportingText = if (label.isBlank()) ({ Text("Node Name cannot be blank.", color = MaterialTheme.colorScheme.error) }) else null,
            modifier = Modifier.fillMaxWidth().testTag("inspector_label_input"),
          )

          UniversalNodeParametersSection(
            schema = initialSnapshot.schema,
            effectiveStatus = initialSnapshot.effectiveStatus,
            nodeLabel = label.ifBlank { node.label },
            ownerWorkflowId = ownerWorkflowId,
            values = paramValues,
            validationErrors = liveValidationErrors,
            connectedAccounts = connectedAccounts,
            mcpServers = mcpServers,
            availableWorkflows = availableWorkflows,
            loadingAiField = loadingAiField,
            onValueChange = { key, nextVal -> paramValues = paramValues + (key to nextVal) },
            onTriggerAiSuggest = { aiField, cur -> triggerFieldSuggestion(aiField, cur) },
            aiModelBindingContent = {
              if (node.type == WorkflowNodeType.AI_MODEL) {
                AiModelNodeInspectorSection(
                  modelNode = liveDraftNode,
                  allNodes = allNodes,
                  connections = connections,
                  aiModels = aiModels,
                  selectedConfigId = selectedAiModelConfigId,
                  parameters = modelParams,
                  onSelectAiModelConfig = { cfg ->
                    selectedAiModelConfigId = cfg.id
                    paramValues =
                      paramValues +
                        mapOf(
                          "modelName" to cfg.modelName,
                          "integrationId" to cfg.providerId,
                        )
                  },
                  onParametersChange = { modelParams = it },
                  onOpenAgentNode = { agent ->
                    onSaveNode(buildDraftNode())
                    onOpenNode(agent)
                  },
                  testingAiModelId = testingAiModelId,
                  onTestAiModelConnection = onTestAiModelConnection,
                )
              }
            },
            aiAgentBindingContent = {
              if (node.type == WorkflowNodeType.AI_AGENT) {
                AiAgentInspectorSetupSection(
                  agentNode = liveDraftNode,
                  allNodes = allNodes,
                  connections = connections,
                  aiModels = aiModels,
                  mcpServers = mcpServers,
                  selectedMcpToolIds = selectedMcpToolIds,
                  routingPolicy = routingPolicy,
                  onRoutingPolicyChange = { routingPolicy = it },
                  onAddTypedConnection = onAddTypedConnection,
                  onUpdateConnection = onUpdateConnection,
                  onToggleConnectionEnabled = onToggleConnectionEnabled,
                  onReorderConnection = onReorderConnection,
                  onRemoveConnection = onRemoveConnection,
                  onCreateConnectedResourceNode = onCreateConnectedResourceNode,
                  onOpenNode = { target ->
                    onSaveNode(buildDraftNode())
                    onOpenNode(target)
                  },
                  onEditConnectionOverrides = { edge -> editingEdgeForOverrides = edge },
                )
              }
            },
            aiAgentSubAgentsContent = {
              val childEdges = connections.filter {
                it.targetId == node.id && it.enabled &&
                  WorkflowGraphValidator.canonicalPortId(it.effectiveTargetPort) == "ai_agent" &&
                  allNodes.firstOrNull { candidate -> candidate.id == it.sourceId }?.type == WorkflowNodeType.AI_AGENT
              }
              val childIds = childEdges.map { it.sourceId }.toSet()
              val childNodes = childEdges.mapNotNull { edge -> allNodes.firstOrNull { it.id == edge.sourceId }?.let { edge to it } }
              childNodes.forEach { (edge, child) ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(Modifier.weight(1f)) {
                    Text(child.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text("Independent agent • ${child.parsedConfigObject().optString("agentRole").ifBlank { "Role not set" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                  IconButton(onClick = { onRemoveConnection(edge.id) }) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Remove sub-agent")
                  }
                  IconButton(onClick = { onSaveNode(buildDraftNode()); onOpenNode(child) }) {
                    Icon(Icons.Default.Edit, contentDescription = "Configure sub-agent")
                  }
                }
              }
              val compatibleAgents = allNodes.filter { candidate ->
                candidate.type == WorkflowNodeType.AI_AGENT && candidate.id !in childIds &&
                  WorkflowGraphValidator.canAddConnection(
                    nodes = allNodes,
                    existingConnections = connections,
                    sourceId = candidate.id,
                    sourcePortId = "ai_agent",
                    targetId = node.id,
                    targetPortId = "ai_agent",
                  ).isSuccess
              }
              if (compatibleAgents.isNotEmpty()) {
                var selectedSubAgent by remember(node.id) { mutableStateOf(compatibleAgents.first().id) }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  var expanded by remember(node.id) { mutableStateOf(false) }
                  Box(Modifier.weight(1f)) {
                    OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                      Text(compatibleAgents.firstOrNull { it.id == selectedSubAgent }?.label ?: "Select AI Agent")
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                      compatibleAgents.forEach { option ->
                        DropdownMenuItem(text = { Text(option.label) }, onClick = { selectedSubAgent = option.id; expanded = false })
                      }
                    }
                  }
                  Button(onClick = {
                    onAddTypedConnection(selectedSubAgent, "ai_agent", node.id, "ai_agent", AiModelConnectionSettings())
                  }) { Text("Connect") }
                }
              }
              OutlinedButton(
                onClick = { onCreateConnectedResourceNode(node.id, WorkflowNodeType.AI_AGENT, null, AiModelRole.FALLBACK, null) },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Create Sub AI Agent")
              }
              if (childNodes.isEmpty()) Text("No sub-agents connected yet. Each connected agent keeps its own model, instructions, memory, and tools.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            },
          )

          // Incoming & Outgoing Connections
          Text("Incoming Connections (${incomingEdges.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
          if (incomingEdges.isEmpty()) {
            Text(
              text = if (node.type.isTrigger) "Root trigger node (no upstream nodes required)." else "No incoming connection yet.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            incomingEdges.forEach { edge ->
              val srcName = allNodes.firstOrNull { it.id == edge.sourceId }?.label ?: edge.sourceId
              Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text("$srcName -> this (${edge.branchLabel})", style = MaterialTheme.typography.bodySmall)
                }
              }
            }
          }

          Text("Outgoing Connections ($totalOutgoingCount)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
          visibleExistingOutgoing.forEach { edge ->
            val targetName = allNodes.firstOrNull { it.id == edge.targetId }?.label ?: edge.targetId
            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {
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
            Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f), shape = MaterialTheme.shapes.small) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("-> $targetName ($branch • pending)", style = MaterialTheme.typography.bodySmall)
                IconButton(onClick = { stagedAddedConnections = stagedAddedConnections.filterNot { it.first == targetId } }) {
                  Icon(Icons.Default.DeleteOutline, contentDescription = "Remove pending connection")
                }
              }
            }
          }

          if (allNodes.any { it.id != node.id }) {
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
              if (availableTargets.isEmpty()) {
                Text(
                  "No unconnected nodes have a compatible input for this node's default output. Add a compatible node or connect it from the canvas.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.testTag("inspector_no_compatible_connection_targets"),
                )
              }
            }
          }
        }

        1 -> {
          // ---- TAB 2: SETTINGS (Dynamic Schema-Driven n8n Node Settings Tab) ----
          UniversalNodeSettingsTab(
            schema = initialSnapshot.schema,
            settings = runtimeSettings,
            onSettingsChange = { runtimeSettings = it },
          )
        }

        2 -> {
          // ---- TAB 3: INPUT ----
          val isRunningThis = testingNodeId == node.id
          Text("Incoming Data", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          when {
            debugSnapshot != null && debugSnapshot.inputPreview.isNotBlank() ->
              JsonCodeBlock(title = "LATEST EXECUTION INPUT", code = debugSnapshot.inputPreview, onCopied = {})
            incomingEdges.isEmpty() && node.type.isTrigger ->
              Text("This trigger is the workflow entry point and has no upstream input node.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            incomingEdges.isEmpty() ->
              Text("No incoming connections are configured.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            else ->
              incomingEdges.forEach { edge ->
                val source = allNodes.firstOrNull { it.id == edge.sourceId }
                LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
                  Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(source?.label ?: edge.sourceId, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    when {
                      !source?.lastTestError.isNullOrBlank() -> ErrorStateCard(message = source?.lastTestError.orEmpty())
                      !source?.lastTestOutput.isNullOrBlank() -> JsonCodeBlock(title = "LAST CAPTURED UPSTREAM OUTPUT", code = source?.lastTestOutput.orEmpty(), onCopied = {})
                      else -> Text("No execution data captured from this upstream node yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                  }
                }
              }
          }
          Text("Test Input", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          Text(
            text = "Run this node with sample JSON and its current draft parameters. The result appears in Output.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = sampleTestInput,
            onValueChange = { sampleTestInput = it },
            label = { Text("Sample Upstream Input ({{ \$json.input }})") },
            minLines = 3,
            maxLines = 6,
            modifier = Modifier.fillMaxWidth().testTag("inspector_test_input"),
          )
          Button(
            onClick = {
              onTestSingleNode(buildDraftNode(), sampleTestInput) { res ->
                localTestResult = res
                selectedTab = 3
              }
            },
            enabled = !isRunningThis,
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("inspector_run_node_test_button"),
          ) {
            if (isRunningThis) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
              Spacer(Modifier.width(8.dp))
              Text("Running Node Test...")
            } else {
              Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Run Node Test")
            }
          }
        }

        3 -> {
          // ---- TAB 4: RESULTS & DEBUG ----
          val displayError = localTestResult?.errorMessage?.takeIf { it.isNotBlank() } ?: node.lastTestError.takeIf { it.isNotBlank() }
          val displayOutput = localTestResult?.outputPreview?.takeIf { it.isNotBlank() } ?: node.lastTestOutput.takeIf { it.isNotBlank() }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Latest Node Test Results", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            localTestResult?.let { res ->
              StatusPill(
                label = if (res.succeeded) "Passed • ${res.durationMs}ms" else "Failed",
                tone = if (res.succeeded) PillTone.SUCCESS else PillTone.ERROR,
              )
            }
          }
          NodeExecutionDebugCard(
            node = node,
            snapshot = debugSnapshot,
            isDiagnosingWithAi = isDiagnosingWithAi,
            onRetryFailedNode = { onRetryFailedNode(node.id) },
            onDiagnoseWithAi = { onDiagnoseNodeWithAi(buildDraftNode()) },
          )
          if (displayError != null) {
            ErrorStateCard(message = displayError)
          }
          if (displayOutput != null) {
            JsonCodeBlock(title = "NODE OUTPUT PREVIEW", code = displayOutput, onCopied = {})
          } else if (displayError == null && debugSnapshot == null) {
            Text(
            text = "No test output captured yet for this node. Use Execute step or provide input on the Input tab.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        else -> {
          // ---- TAB 5: DOCS & PARAMETER SCHEMA REFERENCE ----
          val guide = remember(node.type) { NodeCategoryCatalog.helpGuideFor(node.type) }
          LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("${initialSnapshot.schema.displayName} Docs", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                StatusPill(
                  label = initialSnapshot.effectiveStatus.label,
                  tone =
                    if (initialSnapshot.effectiveStatus == NodeImplementationStatus.IMPLEMENTED) PillTone.SUCCESS
                    else PillTone.WARNING,
                )
              }
              initialSnapshot.catalogItem?.let { cat ->
                Text(
                  text = "${cat.categoryNumber}. ${cat.categoryTitle} • ${cat.name}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              Text("Purpose: ${guide.purpose}", style = MaterialTheme.typography.bodySmall)
              Text("Inputs: ${guide.inputs}", style = MaterialTheme.typography.bodySmall)
              Text("Outputs: ${guide.outputs}", style = MaterialTheme.typography.bodySmall)
              Text("Example Config: ${guide.exampleConfig}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
              Text("Common Errors: ${guide.commonErrors}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
          }

          LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = "Parameter Schema (${initialSnapshot.schema.parameters.size} fields)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              initialSnapshot.schema.parameters.forEach { p ->
                val badges = buildList {
                  add(if (p.required) "Required" else "Optional")
                  if (p.isAdvanced) add("Advanced")
                  if (p.supportsExpressions) add("Expressions")
                }.joinToString(" • ")
                Text(
                  text = "• ${p.label} [$badges]",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      // Shared Footer: Connect, Reset & Apply Changes
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
          onClick = {
            val resetSnap = NodeConfigurationEngine.readSnapshot(node)
            label = node.label
            paramValues = resetSnap.values.toMap()
            runtimeSettings = resetSnap.settings
            routingPolicy = node.parsedAgentRoutingPolicy()
            modelParams = node.parsedModelParameters()
            selectedAiModelConfigId = node.parsedConfigObject().optString("aiModelConfigId")
            stagedRemovedEdgeIds = emptySet()
            stagedAddedConnections = emptyList()
          },
          modifier = Modifier.weight(0.85f).defaultMinSize(minHeight = 48.dp).testTag("inspector_reset_button"),
        ) {
          Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
          Text("Reset")
        }
        OutlinedButton(
          onClick = {
            selectedTab = 0
            showTargetPicker = true
          },
          enabled = availableTargets.isNotEmpty(),
          modifier = Modifier.weight(1.05f).defaultMinSize(minHeight = 48.dp).testTag("inspector_connect_node_button"),
        ) {
          Icon(Icons.Default.AddLink, contentDescription = "Connect to another node", modifier = Modifier.size(16.dp))
          Text("Connect")
        }
        Button(
          onClick = {
            onSaveNode(buildDraftNode())
            stagedRemovedEdgeIds.forEach(onRemoveConnection)
            stagedAddedConnections.forEach { (targetId, branch) ->
              onAddConnection(node.id, targetId, branch)
            }
            onDismiss()
          },
          enabled = liveValidationErrors.none { it.isBlocking },
          modifier = Modifier.weight(1.35f).defaultMinSize(minHeight = 48.dp).testTag("inspector_apply_button"),
        ) {
          Text("Apply Changes")
        }
      }
      Spacer(Modifier.height(20.dp))
    }
  }

  if (showDeleteConfirm) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      title = { Text("Delete Node?") },
      text = { Text("Remove '${label.ifBlank { node.label }}' and its connected edges from this workflow?") },
      confirmButton = {
        Button(
          onClick = {
            showDeleteConfirm = false
            onDeleteNode(node.id)
            onDismiss()
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("confirm_delete_node_button"),
        ) { Text("Delete") }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
      },
    )
  }

  editingEdgeForOverrides?.let { edge ->
    val srcNode = allNodes.firstOrNull { it.id == edge.sourceId }
    val dstNode = allNodes.firstOrNull { it.id == edge.targetId }
    val srcCfgId = srcNode?.parsedConfigObject()?.optString("aiModelConfigId").orEmpty()
    val matchedCfg =
      aiModels.firstOrNull { srcCfgId.isNotBlank() && it.id == srcCfgId }
        ?: aiModels.firstOrNull {
          val ref = srcNode?.endpointOrExpression.orEmpty()
          ref.isNotBlank() && (it.id == ref || it.modelName.equals(ref, ignoreCase = true))
        }
    ConnectionOverridesDialog(
      connection = edge,
      sourceNode = srcNode,
      targetNode = dstNode,
      support = matchedCfg?.supportedParameters() ?: com.example.domain.model.ModelParameterSupport(),
      onDismiss = { editingEdgeForOverrides = null },
      onSave = { updated ->
        onUpdateConnection(updated.id) { updated }
      },
    )
  }
}
