package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.example.data.remote.AutomationRepository
import com.example.data.remote.ai.AiCatalogModel
import com.example.domain.engine.AiWorkflowGenerator
import com.example.domain.engine.NodeConfigurationEngine
import com.example.domain.engine.WorkflowGraphValidator
import com.example.domain.model.AiAuthScheme
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiModelConnectionSettings
import com.example.domain.model.AiModelRole
import com.example.domain.model.AiProtocol
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.McpServerConnection
import com.example.domain.model.NodeCatalogItem
import com.example.domain.model.NodeCategoryCatalog
import com.example.domain.model.NodeImplementationStatus
import com.example.domain.model.PortDirection
import com.example.domain.model.SecretSanitizer
import com.example.domain.model.SubAgentConfig
import com.example.domain.model.WorkflowConnection
import com.example.domain.model.WorkflowDocument
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.JsonCodeBlock
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.DirectApiConnectionUiState
import com.example.ui.viewmodel.NodeExecutionDebugSnapshot
import org.json.JSONObject

private enum class NodePaletteFilter(val label: String) {
  ALL("All"),
  FAVORITES("Favorites"),
  RECENT("Recent"),
  RUNNABLE("Runnable"),
  PLANNED("Planned"),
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
  selectedNodeType: WorkflowNodeType? = null,
  onAddCatalogItemWithOptions: ((NodeCatalogItem, connectFromSelected: Boolean) -> Unit)? = null,
) {
  // Expand directly and disable drag handle so scrolling inside the Node Library list
  // never collapses or dismisses the modal sheet accidentally.
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    dragHandle = null,
    contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    modifier = Modifier.statusBarsPadding(),
  ) {
    com.example.ui.components.ImeFirstBackHandler()
    NodeLibraryPanelContent(
      onAddNode = onAddNode,
      onAddCatalogItem = onAddCatalogItem,
      recentCatalogIds = recentCatalogIds,
      favoriteCatalogIds = favoriteCatalogIds,
      onToggleFavorite = onToggleFavorite,
      selectedNodeLabel = selectedNodeLabel,
      selectedNodeType = selectedNodeType,
      onAddCatalogItemWithOptions = onAddCatalogItemWithOptions,
      onClose = onDismiss,
      modifier =
        Modifier.fillMaxWidth()
          .fillMaxHeight(0.88f)
          .navigationBarsPadding()
          .imePadding()
          .padding(horizontal = 16.dp, vertical = 12.dp),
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
  selectedNodeType: WorkflowNodeType? = null,
  onAddCatalogItemWithOptions: ((NodeCatalogItem, connectFromSelected: Boolean) -> Unit)? = null,
  onClose: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  var searchQuery by remember { mutableStateOf("") }
  var showSearch by remember { mutableStateOf(false) }
  var filter by remember { mutableStateOf(NodePaletteFilter.ALL) }
  val isSelectedAiNode =
    selectedNodeType == WorkflowNodeType.AI_MODEL || selectedNodeType == WorkflowNodeType.AI_AGENT
  var connectFromSelected by
    remember(selectedNodeLabel, selectedNodeType) {
      mutableStateOf(selectedNodeLabel != null && !isSelectedAiNode)
    }

  val allCatalogNodes =
    remember {
      NodeCategoryCatalog.items
        .filter { com.example.domain.engine.PluginCapabilityRegistry.isVisibleInWorkflowPalette(it.nodeType) }
        .distinctBy { it.name.trim().lowercase() }
    }

  val filterCounts =
    remember(allCatalogNodes, recentCatalogIds, favoriteCatalogIds) {
      mapOf(
        NodePaletteFilter.ALL to allCatalogNodes.size,
        NodePaletteFilter.FAVORITES to allCatalogNodes.count { it.id in favoriteCatalogIds },
        NodePaletteFilter.RECENT to allCatalogNodes.count { it.id in recentCatalogIds },
        NodePaletteFilter.RUNNABLE to allCatalogNodes.count { it.status == NodeImplementationStatus.IMPLEMENTED },
        NodePaletteFilter.PLANNED to allCatalogNodes.count { it.status == NodeImplementationStatus.PLANNED },
      )
    }

  val filteredItems =
    remember(allCatalogNodes, searchQuery, filter, recentCatalogIds, favoriteCatalogIds) {
      val q = searchQuery.trim().lowercase()
      val base =
        allCatalogNodes.filter { item ->
          val matchesFilter =
            when (filter) {
              NodePaletteFilter.ALL -> true
              NodePaletteFilter.FAVORITES -> item.id in favoriteCatalogIds
              NodePaletteFilter.RECENT -> item.id in recentCatalogIds
              NodePaletteFilter.RUNNABLE -> item.status == NodeImplementationStatus.IMPLEMENTED
              NodePaletteFilter.PLANNED -> item.status == NodeImplementationStatus.PLANNED
            }
          val matchesSearch =
            q.isEmpty() ||
              item.name.lowercase().contains(q) ||
              item.nodeType.label.lowercase().contains(q) ||
              item.description.lowercase().contains(q)
          matchesFilter && matchesSearch
        }
      if (filter == NodePaletteFilter.RECENT) {
        val orderMap = recentCatalogIds.withIndex().associate { it.value to it.index }
        base.sortedBy { orderMap[it.id] ?: Int.MAX_VALUE }
      } else {
        base
      }
    }

  // Consume leftover vertical scroll/fling deltas so downward scrolling never bubbles up
  // to dismiss a parent bottom sheet or pan an underlying canvas.
  val consumeOverscrollConnection =
    remember {
      object : NestedScrollConnection {
        override fun onPostScroll(
          consumed: Offset,
          available: Offset,
          source: NestedScrollSource,
        ): Offset = Offset(0f, available.y)

        override suspend fun onPostFling(
          consumed: Velocity,
          available: Velocity,
        ): Velocity = Velocity(0f, available.y)
      }
    }

  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Compact Header: Title + Node count + Search toggle + Explicit Close
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Node Library",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.weight(1f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      StatusPill(label = "${filteredItems.size}", tone = PillTone.PRIMARY)
      IconButton(
        onClick = { showSearch = !showSearch },
        modifier = Modifier.size(48.dp).testTag("node_palette_search_toggle"),
      ) {
        Icon(
          imageVector = Icons.Default.Search,
          contentDescription = if (showSearch) "Hide search" else "Show search",
          tint = if (showSearch) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (onClose != null) {
        IconButton(
          onClick = onClose,
          modifier = Modifier.size(48.dp).testTag("node_palette_close_button"),
        ) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Close Node Library",
          )
        }
      }
    }

    AnimatedVisibility(visible = showSearch) {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("Search nodes...") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(
              onClick = { searchQuery = "" },
              modifier = Modifier.size(48.dp).testTag("node_palette_clear_search"),
            ) {
              Icon(Icons.Default.Close, contentDescription = "Clear search")
            }
          }
        },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("node_palette_search_input"),
      )
    }

    if (!selectedNodeLabel.isNullOrBlank() && onAddCatalogItemWithOptions != null) {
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

    // Single-row horizontal scrollable filter bar (All, Favorites, Recent, Runnable, Planned)
    LazyRow(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(NodePaletteFilter.entries, key = { it.name }) { f ->
        val count = filterCounts[f] ?: 0
        FilterChip(
          selected = filter == f,
          onClick = { filter = f },
          label = { Text("${f.label} ($count)", maxLines = 1) },
          modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("palette_filter_${f.name.lowercase()}"),
        )
      }
    }

    // Flat unified scrollable node list
    LazyColumn(
      modifier =
        Modifier.fillMaxWidth()
          .weight(1f)
          .nestedScroll(consumeOverscrollConnection)
          .testTag("node_palette_list"),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      contentPadding = PaddingValues(top = 2.dp, bottom = 20.dp),
    ) {
      if (filteredItems.isEmpty()) {
        item(key = "empty_state") {
          LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "No matching nodes found.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (searchQuery.isNotBlank() || filter != NodePaletteFilter.ALL) {
                TextButton(
                  onClick = {
                    searchQuery = ""
                    filter = NodePaletteFilter.ALL
                  },
                ) {
                  Text("Show All Nodes")
                }
              }
            }
          }
        }
      } else {
        items(filteredItems, key = { it.id }) { item ->
          val isFav = item.id in favoriteCatalogIds
          LwflowGlassCard(
            onClick = {
              when {
                onAddCatalogItemWithOptions != null -> onAddCatalogItemWithOptions(item, connectFromSelected)
                onAddCatalogItem != null -> onAddCatalogItem(item)
                else -> onAddNode(item.nodeType)
              }
            },
            modifier =
              Modifier.fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp)
                .testTag("palette_node_${item.id}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              N8nNodeTypeBadge(nodeType = item.nodeType)
              Spacer(Modifier.width(12.dp))
              Text(
                text = item.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (item.status == NodeImplementationStatus.PLANNED) {
                Spacer(Modifier.width(8.dp))
                StatusPill(label = "Planned", tone = PillTone.WARNING)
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
      }
    }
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
  directApiState: DirectApiConnectionUiState = DirectApiConnectionUiState(),
  onConnectAndFetchDirectModels: (
    rawApiKey: String,
    rawBaseUrl: String,
    formatOverride: AiProtocol?,
    authOverride: AiAuthScheme?,
    customHeaders: Map<String, String>,
    useStoredKeyIfBlank: Boolean,
  ) -> Unit = { _, _, _, _, _, _ -> },
  onSelectDirectCatalogModel: (AiCatalogModel, onSelected: (AiModelConfig?) -> Unit) -> Unit = { _, _ -> },
  onSaveAndTestCustomModel: (
    modelName: String,
    rawApiKey: String,
    rawBaseUrl: String,
    apiFormat: AiProtocol?,
    onSaved: (AiModelConfig?) -> Unit,
  ) -> Unit = { _, _, _, _, _ -> },
) {
  val sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    dragHandle = null,
    contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    modifier = Modifier.statusBarsPadding(),
  ) {
    com.example.ui.components.ImeFirstBackHandler()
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
      directApiState = directApiState,
      onConnectAndFetchDirectModels = onConnectAndFetchDirectModels,
      onSelectDirectCatalogModel = onSelectDirectCatalogModel,
      onSaveAndTestCustomModel = onSaveAndTestCustomModel,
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
  directApiState: DirectApiConnectionUiState = DirectApiConnectionUiState(),
  onConnectAndFetchDirectModels: (
    rawApiKey: String,
    rawBaseUrl: String,
    formatOverride: AiProtocol?,
    authOverride: AiAuthScheme?,
    customHeaders: Map<String, String>,
    useStoredKeyIfBlank: Boolean,
  ) -> Unit = { _, _, _, _, _, _ -> },
  onSelectDirectCatalogModel: (AiCatalogModel, onSelected: (AiModelConfig?) -> Unit) -> Unit = { _, _ -> },
  onSaveAndTestCustomModel: (
    modelName: String,
    rawApiKey: String,
    rawBaseUrl: String,
    apiFormat: AiProtocol?,
    onSaved: (AiModelConfig?) -> Unit,
  ) -> Unit = { _, _, _, _, _ -> },
  modifier: Modifier = Modifier,
) {
  val initialSnapshot = remember(node.id) { NodeConfigurationEngine.readSnapshot(node) }
  var selectedTab by remember(node.id) { mutableIntStateOf(0) }
  var label by remember(node.id) { mutableStateOf(node.label) }
  var paramValues by remember(node.id) { mutableStateOf(initialSnapshot.values.toMap()) }
  var runtimeSettings by remember(node.id) { mutableStateOf(initialSnapshot.settings) }
  var routingPolicy by remember(node.id) { mutableStateOf(node.parsedAgentRoutingPolicy()) }
  var subAgents by remember(node.id) { mutableStateOf(node.parsedSubAgents()) }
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

  // Inline AI Prompt Enhance preview (NEVER overwrites original prompt unless user taps Apply)
  var loadingAiField by remember { mutableStateOf<String?>(null) }
  var pendingSuggestion by remember { mutableStateOf<AiWorkflowGenerator.AiFieldSuggestion?>(null) }
  var pendingOriginalValue by remember { mutableStateOf("") }
  var pendingCustomApply by remember { mutableStateOf<((String) -> Unit)?>(null) }
  var editableSuggestionValue by remember { mutableStateOf("") }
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
      WorkflowNodeType.AI_AGENT -> {
        cfgObj.put("routingPolicy", routingPolicy.toJson())
        cfgObj.put("subAgents", SubAgentConfig.toJsonArray(subAgents))
      }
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
    remember(node, label, paramValues, runtimeSettings, ownerWorkflowId, routingPolicy, subAgents, modelParams, selectedAiModelConfigId) {
      buildDraftNode()
    }
  val activeSchema =
    remember(node, initialSnapshot.catalogItem, paramValues["providerKey"]) {
      NodeConfigurationEngine.schemaFor(
        node = node,
        liveValues = paramValues,
        catalogItem = initialSnapshot.catalogItem,
      )
    }
  val liveValidationErrors =
    remember(liveDraftNode, activeSchema, initialSnapshot.effectiveStatus, initialSnapshot.catalogItem, paramValues, runtimeSettings) {
      NodeConfigurationEngine.validateNode(
        node = liveDraftNode,
        snapshot =
          initialSnapshot.copy(
            schema = activeSchema,
            values = paramValues,
            settings = runtimeSettings,
          ),
      )
    }

  fun triggerFieldSuggestion(
    fieldKey: String,
    currentVal: String,
    customApply: ((String) -> Unit)? = null,
  ) {
    loadingAiField = fieldKey
    onSuggestNodeField(buildDraftNode(), fieldKey, currentVal) { suggestion ->
      loadingAiField = null
      pendingOriginalValue = currentVal
      pendingCustomApply = customApply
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
        visibleExistingOutgoing.none { it.targetId == candidate.id } &&
        stagedAddedConnections.none { it.first == candidate.id }
    }
  val branchOptions =
    when (node.type) {
      WorkflowNodeType.LOGIC_IF, WorkflowNodeType.DATA_FILTER -> listOf("true", "false", "main", "error")
      else -> listOf("main", "error", "true", "false")
    }

  val nodeStatusLabel: String
  val nodeStatusTone: PillTone
  when {
    !runtimeSettings.enabled -> {
      nodeStatusLabel = "Disabled"
      nodeStatusTone = PillTone.NEUTRAL
    }
    liveValidationErrors.isNotEmpty() -> {
      nodeStatusLabel = "${liveValidationErrors.size} issue"
      nodeStatusTone = PillTone.ERROR
    }
    initialSnapshot.effectiveStatus == NodeImplementationStatus.PLANNED -> {
      nodeStatusLabel = "Planned"
      nodeStatusTone = PillTone.WARNING
    }
    else -> {
      nodeStatusLabel = "Ready"
      nodeStatusTone = PillTone.SUCCESS
    }
  }

  Column(
    modifier =
      modifier.fillMaxWidth()
        .navigationBarsPadding()
        .imePadding()
        .padding(horizontal = 18.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Universal Node Header: Icon + Name + Status + Execute Step + Duplicate + Delete + Close
    val isRunningThis = testingNodeId == node.id
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        N8nNodeTypeBadge(nodeType = node.type, enabled = runtimeSettings.enabled)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = label.ifBlank { "Inspect Node" },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            StatusPill(label = nodeStatusLabel, tone = nodeStatusTone)
            Text(
              text = node.type.label,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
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
          enabled = !isRunningThis,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = androidx.compose.ui.graphics.Color(0xFFFF6D5A),
              contentColor = androidx.compose.ui.graphics.Color.White,
            ),
          contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp),
          modifier = Modifier.defaultMinSize(minHeight = 40.dp).testTag("inspector_header_execute_button"),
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
          modifier = Modifier.size(48.dp).testTag("inspector_duplicate_button"),
        ) {
          Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate node")
        }
        IconButton(
          onClick = { showDeleteConfirm = true },
          modifier = Modifier.size(48.dp).testTag("inspector_delete_icon_button"),
        ) {
          Icon(Icons.Default.DeleteOutline, contentDescription = "Delete node", tint = MaterialTheme.colorScheme.error)
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.size(48.dp).testTag("inspector_close_button"),
        ) {
          Icon(Icons.Default.Close, contentDescription = "Close inspector")
        }
      }
    }

    // Horizontal Scrollable Inspector Navigation Bar: Parameters | Settings | Input | Output | Docs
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
          modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("inspector_tab_$tagSuffix"),
        )
      }
    }

    val consumeInspectorOverscroll =
      remember {
        object : NestedScrollConnection {
          override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource,
          ): Offset = Offset(0f, available.y)

          override suspend fun onPostFling(
            consumed: Velocity,
            available: Velocity,
          ): Velocity = Velocity(0f, available.y)
        }
      }

    Column(
      modifier =
        Modifier.fillMaxWidth()
          .weight(1f, fill = false)
          .nestedScroll(consumeInspectorOverscroll)
          .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Inline AI Prompt Enhance Preview Card (Original vs Enhanced + Apply / Cancel)
      AnimatedVisibility(visible = pendingSuggestion != null) {
        pendingSuggestion?.let { suggestion ->
          val previewIsErrorNotice = !suggestion.isAiGenerated && suggestion.suggestedValue == pendingOriginalValue
          Card(
            modifier = Modifier.fillMaxWidth().testTag("ai_field_preview_card"),
            colors =
              CardDefaults.cardColors(
                containerColor =
                  if (previewIsErrorNotice) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                  else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
              ),
            border =
              BorderStroke(
                1.dp,
                if (previewIsErrorNotice) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
              ),
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = if (previewIsErrorNotice) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(Modifier.width(6.dp))
                  Text(
                    text =
                      if (previewIsErrorNotice) "AI Prompt Enhance Unavailable"
                      else "AI Prompt Enhance • ${suggestion.fieldName}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                  )
                }
                IconButton(onClick = { pendingSuggestion = null; pendingCustomApply = null }) {
                  Icon(Icons.Default.Close, contentDescription = "Close AI enhancement")
                }
              }
              Text(
                text = suggestion.rationale,
                style = MaterialTheme.typography.bodySmall,
                color =
                  if (previewIsErrorNotice) MaterialTheme.colorScheme.onErrorContainer
                  else MaterialTheme.colorScheme.onPrimaryContainer,
              )
              if (previewIsErrorNotice) {
                OutlinedButton(
                  onClick = {
                    pendingSuggestion = null
                    pendingCustomApply = null
                  },
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ai_field_reject_button"),
                ) {
                  Text("Dismiss")
                }
              } else {
                if (pendingOriginalValue.isNotBlank()) {
                  Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                    shape = MaterialTheme.shapes.small,
                  ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                      Text("Original Prompt", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      Text(pendingOriginalValue, style = MaterialTheme.typography.bodySmall, maxLines = 4, overflow = TextOverflow.Ellipsis)
                    }
                  }
                }
                OutlinedTextField(
                  value = editableSuggestionValue,
                  onValueChange = { editableSuggestionValue = it },
                  label = { Text("Enhanced Prompt Preview (edit before applying)") },
                  minLines = 2,
                  maxLines = 6,
                  modifier = Modifier.fillMaxWidth().testTag("ai_field_preview_input"),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Button(
                    onClick = {
                      val accepted = editableSuggestionValue
                      val customTarget = pendingCustomApply
                      if (customTarget != null) {
                        customTarget(accepted)
                      } else {
                        val matchedParam =
                          NodeConfigurationEngine.visibleParameters(initialSnapshot.schema, paramValues)
                            .firstOrNull { it.aiAssistField.equals(suggestion.fieldName, ignoreCase = true) }
                            ?: initialSnapshot.schema.parameters.firstOrNull {
                              it.aiAssistField.equals(suggestion.fieldName, ignoreCase = true)
                            }
                        if (matchedParam != null) {
                          paramValues = paramValues + (matchedParam.key to accepted)
                        }
                      }
                      pendingSuggestion = null
                      pendingCustomApply = null
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ai_field_accept_button"),
                  ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Apply")
                  }
                  OutlinedButton(
                    onClick = {
                      pendingSuggestion = null
                      pendingCustomApply = null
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
      }

      // Connect to Another Node panel (toggled from bottom Connect action or inline)
      AnimatedVisibility(visible = showTargetPicker) {
        LwflowGlassCard(modifier = Modifier.fillMaxWidth(), highlightBorder = true) {
          Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Connect to Another Node", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              IconButton(onClick = { showTargetPicker = false }) {
                Icon(Icons.Default.Close, contentDescription = "Close target picker")
              }
            }
            if (availableTargets.isEmpty()) {
              Text(
                text = "All other nodes on this canvas are already connected.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(branchOptions) { branch ->
                  FilterChip(
                    selected = selectedBranch == branch,
                    onClick = { selectedBranch = branch },
                    label = { Text("Branch: $branch") },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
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
        }
      }

      when (selectedTab) {
        0 -> {
          // ---- TAB 1: PARAMETERS ----
          FieldLabelHeader(label = "Node Display Name", required = true)
          OutlinedTextField(
            value = label,
            onValueChange = { label = it },
            label = { Text("Node Name *") },
            singleLine = true,
            isError = label.isBlank(),
            supportingText = if (label.isBlank()) ({ Text("Node Name cannot be blank.", color = MaterialTheme.colorScheme.error) }) else null,
            modifier = Modifier.fillMaxWidth().testTag("inspector_label_input"),
          )

          UniversalNodeParametersSection(
            schema = activeSchema,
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
                  schema = initialSnapshot.schema,
                  values = paramValues,
                  validationErrors = liveValidationErrors,
                  ownerWorkflowId = ownerWorkflowId,
                  connectedAccounts = connectedAccounts,
                  availableWorkflows = availableWorkflows,
                  allNodes = allNodes,
                  connections = connections,
                  aiModels = aiModels,
                  mcpServers = mcpServers,
                  selectedConfigId = selectedAiModelConfigId,
                  parameters = modelParams,
                  loadingAiField = loadingAiField,
                  directApiState = directApiState,
                  onValueChange = { key, nextVal -> paramValues = paramValues + (key to nextVal) },
                  onTriggerAiSuggest = { aiField, cur -> triggerFieldSuggestion(aiField, cur) },
                  onSelectAiModelConfig = { cfg ->
                    selectedAiModelConfigId = cfg.id
                    paramValues =
                      paramValues +
                        mapOf(
                          "connectionMethod" to if (cfg.mode == com.example.domain.model.AiConnectionMode.DIRECT_API) "direct_api" else "model",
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
                  onTestNodeStep = {
                    onTestSingleNode(buildDraftNode(), sampleTestInput) { res ->
                      localTestResult = res
                    }
                  },
                  lastNodeTestResult = localTestResult,
                  onConnectAndFetchDirectModels = onConnectAndFetchDirectModels,
                  onSelectDirectCatalogModel = onSelectDirectCatalogModel,
                  onSaveAndTestCustomModel = onSaveAndTestCustomModel,
                )
              }
            },
            aiAgentBindingContent = {
              if (node.type == WorkflowNodeType.AI_AGENT) {
                AiAgentInspectorSetupSection(
                  agentNode = liveDraftNode,
                  schema = initialSnapshot.schema,
                  values = paramValues,
                  validationErrors = liveValidationErrors,
                  ownerWorkflowId = ownerWorkflowId,
                  connectedAccounts = connectedAccounts,
                  availableWorkflows = availableWorkflows,
                  loadingAiField = loadingAiField,
                  allNodes = allNodes,
                  connections = connections,
                  aiModels = aiModels,
                  mcpServers = mcpServers,
                  selectedMcpToolIds = selectedMcpToolIds,
                  routingPolicy = routingPolicy,
                  subAgents = subAgents,
                  onValueChange = { key, nextVal -> paramValues = paramValues + (key to nextVal) },
                  onTriggerAiSuggest = { aiField, cur -> triggerFieldSuggestion(aiField, cur) },
                  onTriggerCustomAiEnhance = { fieldKey, curVal, onApply ->
                    triggerFieldSuggestion(fieldKey, curVal, onApply)
                  },
                  onRoutingPolicyChange = { routingPolicy = it },
                  onSubAgentsChange = { subAgents = it },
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
          )

          // Incoming & Outgoing Flow Connections Summary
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
        }

        1 -> {
          // ---- TAB 2: SETTINGS ----
          UniversalNodeSettingsTab(
            schema = initialSnapshot.schema,
            settings = runtimeSettings,
            onSettingsChange = { runtimeSettings = it },
          )
        }

        2 -> {
          // ---- TAB 3: INPUT ----
          val isRunningThis = testingNodeId == node.id
          Text("Input & Single-Node Test", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          Text(
            text = "Provide upstream sample JSON input and execute this step independently.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          debugSnapshot?.inputPreview?.takeIf { it.isNotBlank() }?.let { prevIn ->
            JsonCodeBlock(title = "LATEST RUNTIME INPUT", code = prevIn, onCopied = {})
          }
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
              Text("Execute Step")
            }
          }
        }

        3 -> {
          // ---- TAB 4: OUTPUT ----
          val displayError = localTestResult?.errorMessage?.takeIf { it.isNotBlank() } ?: node.lastTestError.takeIf { it.isNotBlank() }
          val displayOutput = localTestResult?.outputPreview?.takeIf { it.isNotBlank() } ?: node.lastTestOutput.takeIf { it.isNotBlank() }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Output & Debug Results", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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
              text = "No test output captured yet for this node. Open Input or tap Execute step.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        else -> {
          // ---- TAB 5: DOCS ----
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
                if (!cat.name.equals(initialSnapshot.schema.displayName, ignoreCase = true)) {
                  Text(
                    text = cat.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }
              if (initialSnapshot.schema.connectionMethods.isNotEmpty()) {
                Text(
                  text = "Connection Methods: ${initialSnapshot.schema.connectionMethods.joinToString(", ")}",
                  style = MaterialTheme.typography.bodySmall,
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
                  add(if (p.required) "Required *" else "Optional")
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
      Spacer(Modifier.height(8.dp))
    }

    // Common Universal Bottom Action Bar: Connect | Reset | Apply
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Row(
      modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      OutlinedButton(
        onClick = { showTargetPicker = !showTargetPicker },
        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("inspector_connect_button"),
      ) {
        Icon(Icons.Default.AddLink, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("Connect")
      }
      OutlinedButton(
        onClick = {
          val resetSnap = NodeConfigurationEngine.readSnapshot(node)
          label = node.label
          paramValues = resetSnap.values.toMap()
          runtimeSettings = resetSnap.settings
          routingPolicy = node.parsedAgentRoutingPolicy()
          subAgents = node.parsedSubAgents()
          modelParams = node.parsedModelParameters()
          selectedAiModelConfigId = node.parsedConfigObject().optString("aiModelConfigId")
          stagedRemovedEdgeIds = emptySet()
          stagedAddedConnections = emptyList()
        },
        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("inspector_reset_button"),
      ) {
        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("Reset")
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
        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("inspector_apply_button"),
      ) {
        Text("Apply")
      }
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
