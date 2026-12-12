package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LayersClear
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.remote.AutomationRepository
import com.example.data.remote.ai.AiCatalogModel
import com.example.domain.engine.AiErrorDiagnosis
import com.example.domain.engine.AiWorkflowGenerator
import com.example.domain.engine.WorkflowGraphValidator
import com.example.domain.model.AiAuthScheme
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiModelConnectionSettings
import com.example.domain.model.AiModelRole
import com.example.domain.model.AiProtocol
import com.example.domain.model.AiWorkflowVersion
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.McpServerConnection
import com.example.domain.model.NodeCatalogItem
import com.example.domain.model.NodePortSpec
import com.example.domain.model.PortDirection
import com.example.domain.model.WorkflowConnection
import com.example.domain.model.WorkflowConnectionType
import com.example.domain.model.WorkflowDocument
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import com.example.domain.model.WorkflowPortType
import com.example.domain.model.WorkflowStatus
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.components.accentColor
import com.example.ui.components.icon
import com.example.ui.components.isDarkSurfaceTheme
import com.example.ui.components.pillTone
import com.example.ui.viewmodel.CanvasNodeRuntimeStatus
import com.example.ui.viewmodel.DirectApiConnectionUiState
import com.example.ui.viewmodel.WorkflowEditorState
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private data class ActiveWireDrag(
  val sourceNodeId: String,
  val sourcePortId: String,
  val currentScreenPos: Offset,
)

private fun portHandleColor(port: NodePortSpec, primaryColor: Color, errorColor: Color): Color =
  when {
    port.portId == "error" -> errorColor
    port.portType == WorkflowPortType.AI_MODEL -> Color(0xFFA855F7)
    port.portType == WorkflowPortType.AI_TOOL -> Color(0xFFF59E0B)
    port.portType == WorkflowPortType.MCP_TOOL -> Color(0xFF06B6D4)
    port.portType == WorkflowPortType.MEMORY -> Color(0xFF10B981)
    port.portType == WorkflowPortType.AI_KNOWLEDGE -> Color(0xFFEC4899)
    port.portType == WorkflowPortType.AI_AGENT -> Color(0xFF8B5CF6)
    else -> primaryColor
  }

private fun connectionLineColor(
  edge: WorkflowConnection,
  sourceStatus: CanvasNodeRuntimeStatus?,
  primaryColor: Color,
  errorColor: Color,
): Color =
  when (edge.parsedConnectionType()) {
    WorkflowConnectionType.AI_MODEL -> Color(0xFFA855F7)
    WorkflowConnectionType.AI_TOOL -> Color(0xFFF59E0B)
    WorkflowConnectionType.MCP_TOOL -> Color(0xFF06B6D4)
    WorkflowConnectionType.MEMORY -> Color(0xFF10B981)
    WorkflowConnectionType.AI_KNOWLEDGE -> Color(0xFFEC4899)
    WorkflowConnectionType.AI_AGENT -> Color(0xFF8B5CF6)
    WorkflowConnectionType.ERROR -> errorColor
    else ->
      when (sourceStatus) {
        CanvasNodeRuntimeStatus.SUCCEEDED -> Color(0xFF22C55E)
        CanvasNodeRuntimeStatus.RUNNING -> Color(0xFF06B6D4)
        CanvasNodeRuntimeStatus.FAILED -> errorColor
        else -> primaryColor
      }
  }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun WorkflowEditorScreen(
  editorState: WorkflowEditorState,
  onBack: () -> Unit,
  onUpdateMetadata: (name: String, description: String) -> Unit,
  onSelectNode: (String?) -> Unit,
  onAddNode: (WorkflowNodeType) -> Unit,
  onAddCatalogNode: ((NodeCatalogItem) -> Unit)? = null,
  onUpdateNode: (WorkflowNode) -> Unit,
  onDeleteNode: (String) -> Unit,
  onDuplicateNode: (String) -> Unit = {},
  onAutoLayout: () -> Unit = {},
  onAddConnection: (sourceId: String, targetId: String, branchLabel: String) -> Unit,
  onRemoveConnection: (String) -> Unit,
  onUndo: () -> Unit,
  onRedo: () -> Unit,
  onValidate: () -> Unit,
  onSaveDraft: () -> Unit,
  onToggleActivate: () -> Unit,
  onRunTestPreview: () -> Unit,
  onMoveNode: (nodeId: String, posX: Float, posY: Float) -> Unit = { _, _, _ -> },
  testingNodeId: String? = null,
  onTestSingleNode: (WorkflowNode, String, (AutomationRepository.SingleNodeTestResult) -> Unit) -> Unit = { _, _, _ -> },
  onSuggestNodeField: (WorkflowNode, String, String, (AiWorkflowGenerator.AiFieldSuggestion) -> Unit) -> Unit = { _, _, _, _ -> },
  isEditingWithAi: Boolean = false,
  onAiEditWorkflow: ((String, (Boolean, String) -> Unit) -> Unit)? = null,
  aiModels: List<AiModelConfig> = emptyList(),
  mcpServers: List<McpServerConnection> = emptyList(),
  selectedMcpToolIds: Set<String> = emptySet(),
  onSelectEdge: (String?) -> Unit = {},
  onAddTypedConnection: (sourceId: String, sourcePortId: String, targetId: String, targetPortId: String, settings: AiModelConnectionSettings) -> Result<WorkflowConnection> = { s, _, t, _, _ ->
    onAddConnection(s, t, "main")
    Result.success(WorkflowConnection(id = "edge_compat", sourceId = s, targetId = t))
  },
  onUpdateConnection: (String, (WorkflowConnection) -> WorkflowConnection) -> Unit = { _, _ -> },
  onToggleConnectionEnabled: (String) -> Unit = {},
  onReorderConnection: (String, Int) -> Unit = { _, _ -> },
  onReconnectConnection: (String, String, String, String, String) -> Result<WorkflowConnection> = { _, _, _, _, _ ->
    Result.failure(IllegalStateException("Unsupported"))
  },
  onCreateConnectedResourceNode: (consumerNodeId: String, resourceType: WorkflowNodeType, aiModelConfig: AiModelConfig?, role: AiModelRole, mcpServer: McpServerConnection?) -> Unit = { _, _, _, _, _ -> },
  initialCanvasMode: Boolean = false,
  onAddCatalogItemWithOptions: ((NodeCatalogItem, connectFromSelected: Boolean) -> Unit)? = null,
  onToggleFavoriteCatalog: (String) -> Unit = {},
  onToggleMultiSelectNode: (String) -> Unit = {},
  onSetSelectedNodeIds: (Set<String>) -> Unit = {},
  onToggleSnapToGrid: () -> Unit = {},
  onToggleAutosave: () -> Unit = {},
  onCopySelectedNodes: () -> Unit = {},
  onPasteClipboardNodes: () -> Unit = {},
  onDuplicateSelectedNodes: () -> Unit = {},
  onDeleteSelectedNodes: () -> Unit = {},
  onGroupSelectedNodes: () -> Unit = {},
  onUngroupSelectedNodes: () -> Unit = {},
  onDuplicateWorkflow: () -> Unit = {},
  onRunInBackground: () -> Unit = {},
  onPauseTestPreview: () -> Unit = {},
  onCancelTestPreview: () -> Unit = {},
  editorVersions: List<AiWorkflowVersion> = emptyList(),
  onRestoreVersion: (AiWorkflowVersion) -> Unit = {},
  onRetryFailedNode: (String) -> Unit = {},
  onDiagnoseNodeWithAi: (WorkflowNode) -> Unit = {},
  isDiagnosingWithAi: Boolean = false,
  activeNodeDiagnosis: AiErrorDiagnosis? = null,
  onApplyAiDiagnosisPatch: (AiErrorDiagnosis) -> Unit = {},
  onDismissNodeDiagnosis: () -> Unit = {},
  onPreviewOrApplyAiEdit: ((String, String, Boolean, (Boolean, String) -> Unit) -> Unit)? = null,
  onApprovePendingAiEdit: () -> Unit = {},
  onDiscardPendingAiEdit: () -> Unit = {},
  onExplainWorkflowWithAi: () -> Unit = {},
  onClearWorkflowExplanation: () -> Unit = {},
  onOptimizeWorkflowWithAi: () -> Unit = {},
  onClearOptimizationReport: () -> Unit = {},
  onExportWorkflowJson: () -> String = { "{}" },
  onImportWorkflowJson: (String) -> Unit = {},
  testingAiModelId: String? = null,
  onTestAiModelConnection: ((String) -> Unit)? = null,
  ownerWorkflowId: String = editorState.workflowId.orEmpty(),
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
  var showAddNodeSheet by remember { mutableStateOf(false) }
  var inspectedNode by remember { mutableStateOf<WorkflowNode?>(null) }
  var inspectedEdgeForOverrides by remember { mutableStateOf<WorkflowConnection?>(null) }
  var showDiscardDialog by remember { mutableStateOf(false) }
  var showAiStudioSheet by remember { mutableStateOf(false) }
  var showOverflowMenu by remember { mutableStateOf(false) }
  var showVersionHistoryDialog by remember { mutableStateOf(false) }
  var importExportTab by remember { mutableStateOf<Int?>(null) }
  var contextMenuNodeId by remember { mutableStateOf<String?>(null) }

  var canvasMode by remember { mutableStateOf(initialCanvasMode) }
  var isTabletNodeLibraryExpanded by remember { mutableStateOf(false) }
  var marqueeSelectMode by remember { mutableStateOf(false) }
  var marqueeStartPx by remember { mutableStateOf<Offset?>(null) }
  var marqueeEndPx by remember { mutableStateOf<Offset?>(null) }

  var panOffset by remember { mutableStateOf(Offset.Zero) }
  var zoomScale by remember { mutableFloatStateOf(1f) }
  var canvasViewportSize by remember { mutableStateOf(IntSize.Zero) }
  var activeDragNodeId by remember { mutableStateOf<String?>(null) }
  var activeDragDeltaPx by remember { mutableStateOf(Offset.Zero) }
  var activeWireDrag by remember { mutableStateOf<ActiveWireDrag?>(null) }
  var pendingSourcePortTap by remember { mutableStateOf<Pair<String, String>?>(null) }
  var reconnectingEdgeId by remember { mutableStateOf<String?>(null) }
  var dropFeedbackMessage by remember { mutableStateOf<String?>(null) }

  val selectedPrimaryNode =
    remember(editorState.nodes, editorState.selectedNodeId) {
      editorState.nodes.firstOrNull { it.id == editorState.selectedNodeId }
    }

  fun attemptBack() {
    if (editorState.isDirty) showDiscardDialog = true else onBack()
  }

  BackHandler {
    when {
      contextMenuNodeId != null -> contextMenuNodeId = null
      showOverflowMenu -> showOverflowMenu = false
      importExportTab != null -> importExportTab = null
      showVersionHistoryDialog -> showVersionHistoryDialog = false
      inspectedEdgeForOverrides != null -> inspectedEdgeForOverrides = null
      inspectedNode != null -> inspectedNode = null
      showAiStudioSheet -> showAiStudioSheet = false
      showAddNodeSheet -> showAddNodeSheet = false
      isTabletNodeLibraryExpanded -> isTabletNodeLibraryExpanded = false
      else -> attemptBack()
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        title = {
          Column {
            Text(
              text = editorState.name.ifBlank { "Untitled Workflow" },
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
              StatusPill(label = editorState.status.label, tone = editorState.status.pillTone())
              val saveStatus =
                when {
                  editorState.isSaving -> "Saving..."
                  editorState.isDirty -> "Unsaved edits"
                  editorState.lastSavedEpochMs != null -> "Saved ${formatCanvasTimestamp(editorState.lastSavedEpochMs)}"
                  else -> "Ready"
                }
              Text(
                text = "v${editorState.version} • $saveStatus",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("editor_save_status_text"),
              )
            }
          }
        },
        navigationIcon = {
          IconButton(onClick = ::attemptBack, modifier = Modifier.testTag("editor_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          IconButton(onClick = onUndo, enabled = editorState.undoStack.isNotEmpty(), modifier = Modifier.testTag("editor_undo_button")) {
            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo")
          }
          IconButton(onClick = onRedo, enabled = editorState.redoStack.isNotEmpty(), modifier = Modifier.testTag("editor_redo_button")) {
            Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo")
          }
          IconButton(onClick = onValidate, modifier = Modifier.testTag("editor_validate_button")) {
            Icon(Icons.Default.CheckCircleOutline, contentDescription = "Validate workflow")
          }
          Box {
            IconButton(onClick = { showOverflowMenu = true }, modifier = Modifier.testTag("editor_overflow_menu_button")) {
              Icon(Icons.Default.MoreVert, contentDescription = "More editor actions")
            }
            DropdownMenu(expanded = showOverflowMenu, onDismissRequest = { showOverflowMenu = false }) {
              DropdownMenuItem(
                text = { Text("Version History (${editorVersions.size})") },
                leadingIcon = { Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp)) },
                onClick = {
                  showOverflowMenu = false
                  showVersionHistoryDialog = true
                },
              )
              DropdownMenuItem(
                text = { Text("Run in Background") },
                leadingIcon = { Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp)) },
                onClick = {
                  showOverflowMenu = false
                  onRunInBackground()
                },
              )
              DropdownMenuItem(
                text = { Text("Duplicate Workflow") },
                onClick = {
                  showOverflowMenu = false
                  onDuplicateWorkflow()
                },
              )
              DropdownMenuItem(
                text = { Text("Export JSON") },
                onClick = {
                  showOverflowMenu = false
                  importExportTab = 0
                },
              )
              DropdownMenuItem(
                text = { Text("Import JSON Draft") },
                onClick = {
                  showOverflowMenu = false
                  importExportTab = 1
                },
              )
              DropdownMenuItem(
                text = { Text("Explain Workflow with AI") },
                onClick = {
                  showOverflowMenu = false
                  onExplainWorkflowWithAi()
                  showAiStudioSheet = true
                },
              )
              DropdownMenuItem(
                text = { Text("Optimize Workflow with AI") },
                onClick = {
                  showOverflowMenu = false
                  onOptimizeWorkflowWithAi()
                  showAiStudioSheet = true
                },
              )
              DropdownMenuItem(
                text = { Text("Autosave: ${if (editorState.autosaveEnabled) "On" else "Off"}") },
                onClick = {
                  showOverflowMenu = false
                  onToggleAutosave()
                },
              )
              DropdownMenuItem(
                text = { Text("Snap to Grid: ${if (editorState.snapToGrid) "On" else "Off"}") },
                onClick = {
                  showOverflowMenu = false
                  onToggleSnapToGrid()
                },
              )
            }
          }
        },
      )
    },
    bottomBar = {
      val barBg =
        if (isDarkSurfaceTheme()) Color(0xEB0B1228)
        else MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
      Surface(
        color = barBg,
        tonalElevation = 6.dp,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .navigationBarsPadding()
              .imePadding()
              .padding(horizontal = 12.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedButton(
            onClick = { showAddNodeSheet = true },
            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("editor_add_node_button"),
          ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Node")
          }
          OutlinedButton(
            onClick = onSaveDraft,
            enabled = !editorState.isSaving && editorState.name.trim().isNotEmpty(),
            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("editor_save_button"),
          ) {
            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (editorState.isSaving) "Saving" else "Save")
          }
          Button(
            onClick = onRunTestPreview,
            enabled = !editorState.isTesting,
            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("editor_test_run_button"),
          ) {
            if (editorState.isTesting) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
              Spacer(Modifier.width(6.dp))
              Text("Running...")
            } else if (editorState.isTestPaused) {
              Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("Resume (${editorState.pausedOutputs.size})")
            } else {
              Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("Test Run")
            }
          }
          if (editorState.isTesting) {
            OutlinedButton(
              onClick = onPauseTestPreview,
              modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("editor_pause_test_button"),
            ) {
              Icon(Icons.Default.Pause, contentDescription = "Pause execution", modifier = Modifier.size(18.dp))
            }
            OutlinedButton(
              onClick = onCancelTestPreview,
              colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
              modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("editor_stop_test_button"),
            ) {
              Icon(Icons.Default.Stop, contentDescription = "Stop execution", modifier = Modifier.size(18.dp))
            }
          } else if (editorState.isTestPaused) {
            OutlinedButton(
              onClick = onCancelTestPreview,
              colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
              modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("editor_stop_test_button"),
            ) {
              Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("Stop")
            }
          }
        }
      }
    },
  ) { innerPadding ->
    Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          FilterChip(
            selected = !canvasMode,
            onClick = { canvasMode = false },
            label = { Text("Structured") },
            leadingIcon = { Icon(Icons.AutoMirrored.Filled.ViewList, contentDescription = null, modifier = Modifier.size(16.dp)) },
            modifier = Modifier.testTag("editor_mode_structured_chip"),
          )
          FilterChip(
            selected = canvasMode,
            onClick = { canvasMode = true },
            label = { Text("Canvas") },
            leadingIcon = { Icon(Icons.Default.AccountTree, contentDescription = null, modifier = Modifier.size(16.dp)) },
            modifier = Modifier.testTag("editor_mode_canvas_chip"),
          )
          if (canvasMode) {
            FilterChip(
              selected = marqueeSelectMode,
              onClick = { marqueeSelectMode = !marqueeSelectMode },
              label = { Text(if (marqueeSelectMode) "Marquee On" else "Select") },
              leadingIcon = { Icon(Icons.Default.CheckBox, contentDescription = null, modifier = Modifier.size(16.dp)) },
              modifier = Modifier.testTag("canvas_select_mode_chip"),
            )
            FilterChip(
              selected = editorState.snapToGrid,
              onClick = onToggleSnapToGrid,
              label = { Text("Snap") },
              leadingIcon = { Icon(Icons.Default.GridOn, contentDescription = null, modifier = Modifier.size(16.dp)) },
              modifier = Modifier.testTag("canvas_snap_grid_chip"),
            )
            FilterChip(
              selected = false,
              onClick = {
                onAutoLayout()
                zoomScale = 1f
                panOffset = Offset.Zero
              },
              label = { Text("Auto-Layout") },
              leadingIcon = { Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp)) },
              modifier = Modifier.testTag("canvas_auto_layout_button"),
            )
          }
          if (onPreviewOrApplyAiEdit != null || onAiEditWorkflow != null) {
            FilterChip(
              selected = showAiStudioSheet,
              enabled = !isEditingWithAi,
              onClick = { showAiStudioSheet = true },
              label = { Text(if (isEditingWithAi) "AI Building..." else "Build with AI") },
              leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
              modifier = Modifier.testTag("editor_ai_edit_button"),
            )
          }
        }
        TextButton(
          onClick = onToggleActivate,
          enabled = !editorState.isSaving && !editorState.isTesting && editorState.name.trim().isNotEmpty(),
          modifier = Modifier.defaultMinSize(minHeight = 48.dp),
        ) {
          Text(if (editorState.status == WorkflowStatus.ACTIVE) "Deactivate" else "Activate")
        }
      }

      if (dropFeedbackMessage != null || pendingSourcePortTap != null || reconnectingEdgeId != null) {
        Surface(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
          color =
            if (dropFeedbackMessage != null) MaterialTheme.colorScheme.errorContainer
            else MaterialTheme.colorScheme.primaryContainer,
          shape = MaterialTheme.shapes.small,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text =
                dropFeedbackMessage
                  ?: if (reconnectingEdgeId != null) "Tap a compatible target port to reconnect edge."
                  else "Tap any compatible input port to connect (${pendingSourcePortTap?.second}).",
              style = MaterialTheme.typography.bodySmall,
              modifier = Modifier.weight(1f),
            )
            IconButton(
              onClick = {
                dropFeedbackMessage = null
                pendingSourcePortTap = null
                reconnectingEdgeId = null
              },
              modifier = Modifier.size(32.dp),
            ) {
              Icon(Icons.Default.Close, contentDescription = "Dismiss hint", modifier = Modifier.size(16.dp))
            }
          }
        }
      }

      editorState.validationResult?.let { validation ->
        if (validation.issues.isNotEmpty()) {
          Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            color =
              if (validation.passed) MaterialTheme.colorScheme.tertiaryContainer
              else MaterialTheme.colorScheme.errorContainer,
            shape = MaterialTheme.shapes.small,
          ) {
            Column(modifier = Modifier.padding(10.dp)) {
              validation.issues.take(3).forEach { issue ->
                Text(
                  text = "• ${issue.message}",
                  style = MaterialTheme.typography.bodySmall,
                  color =
                    if (validation.passed) MaterialTheme.colorScheme.onTertiaryContainer
                    else MaterialTheme.colorScheme.onErrorContainer,
                )
              }
            }
          }
        }
      }

      if (canvasMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
          val isExpandedTablet = maxWidth >= 840.dp
          Row(modifier = Modifier.fillMaxSize()) {
            // Left Docked Node Library on Tablet/Expanded screens (collapsed by default)
            if (isExpandedTablet) {
              if (isTabletNodeLibraryExpanded) {
                Surface(
                  tonalElevation = 2.dp,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                  modifier = Modifier.width(260.dp).fillMaxHeight().testTag("tablet_docked_node_library"),
                ) {
                  NodeLibraryPanelContent(
                    onAddNode = onAddNode,
                    onAddCatalogItem = onAddCatalogNode,
                    recentCatalogIds = editorState.recentCatalogIds,
                    favoriteCatalogIds = editorState.favoriteCatalogIds,
                    onToggleFavorite = onToggleFavoriteCatalog,
                    selectedNodeLabel = selectedPrimaryNode?.label,
                    selectedNodeType = selectedPrimaryNode?.type,
                    onAddCatalogItemWithOptions = onAddCatalogItemWithOptions,
                    onClose = { isTabletNodeLibraryExpanded = false },
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                  )
                }
              } else {
                Surface(
                  onClick = { isTabletNodeLibraryExpanded = true },
                  tonalElevation = 2.dp,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                  modifier = Modifier.width(48.dp).fillMaxHeight().testTag("tablet_docked_node_library_toggle"),
                ) {
                  Column(
                    modifier = Modifier.fillMaxSize().padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Default.ChevronRight,
                      contentDescription = "Expand Node Library",
                    )
                    Icon(
                      imageVector = Icons.Default.Add,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }

            // Center Interactive Visual Canvas
            val density = LocalDensity.current
            val byId = remember(editorState.nodes) { editorState.nodes.associateBy { it.id } }

            fun screenPosForPort(node: WorkflowNode, portId: String, direction: PortDirection): Offset {
              val allPorts = WorkflowGraphValidator.portsForNode(node)
              val dirPorts = allPorts.filter { it.direction == direction }
              val canonical = WorkflowGraphValidator.canonicalPortId(portId)
              val matchedPort =
                dirPorts.firstOrNull { it.portId == canonical }
                  ?: dirPorts.firstOrNull()
                  ?: NodePortSpec(canonical, canonical, direction, WorkflowPortType.MAIN)
              val (localX, localY) = n8nPortLocalOffsetDp(node, matchedPort, allPorts)
              val drag =
                if (node.id == activeDragNodeId || (activeDragNodeId != null && activeDragNodeId in editorState.selectedNodeIds && node.id in editorState.selectedNodeIds)) {
                  activeDragDeltaPx
                } else {
                  Offset.Zero
                }
              return with(density) {
                Offset(
                  (node.posX.dp.toPx() + localX.dp.toPx()) * zoomScale + panOffset.x + drag.x,
                  (node.posY.dp.toPx() + localY.dp.toPx()) * zoomScale + panOffset.y + drag.y,
                )
              }
            }

            val hoveredInputTarget: Pair<WorkflowNode, NodePortSpec>? =
              activeWireDrag?.let { drag ->
                val snapRadiusPx = with(density) { 40.dp.toPx() } * zoomScale
                editorState.nodes
                  .filter { it.id != drag.sourceNodeId }
                  .flatMap { dst ->
                    WorkflowGraphValidator.portsForNode(dst)
                      .filter { it.direction == PortDirection.INPUT }
                      .map { port -> dst to port }
                  }
                  .map { (dst, port) ->
                    val pt = screenPosForPort(dst, port.portId, PortDirection.INPUT)
                    Triple(dst, port, hypot(pt.x - drag.currentScreenPos.x, pt.y - drag.currentScreenPos.y))
                  }
                  .filter { it.third <= snapRadiusPx }
                  .minByOrNull { it.third }
                  ?.let { it.first to it.second }
              }

            val edgeMidpoints = remember(editorState.connections, editorState.nodes, panOffset, zoomScale, activeDragNodeId, activeDragDeltaPx) {
              val groupedCounts = editorState.connections.groupBy { "${it.sourceId}::${it.targetId}" }
              editorState.connections.mapNotNull { edge ->
                val src = byId[edge.sourceId] ?: return@mapNotNull null
                val dst = byId[edge.targetId] ?: return@mapNotNull null
                val group = groupedCounts["${edge.sourceId}::${edge.targetId}"].orEmpty()
                val gIdx = group.indexOfFirst { it.id == edge.id }.coerceAtLeast(0)
                val stagger = (gIdx - (group.size - 1) / 2f) * with(density) { 26.dp.toPx() } * zoomScale
                val p1 = screenPosForPort(src, edge.effectiveSourcePort, PortDirection.OUTPUT)
                val p2 = screenPosForPort(dst, edge.effectiveTargetPort, PortDirection.INPUT)
                val mid = Offset((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f + stagger * 0.65f)
                Triple(edge, mid, Triple(p1, p2, stagger))
              }
            }

            val nodeGroups = remember(editorState.nodes) {
              editorState.nodes
                .mapNotNull { node ->
                  val gid = node.extraFields["groupId"]?.toString()
                  if (!gid.isNullOrBlank()) node to gid else null
                }
                .groupBy({ it.second }, { it.first })
            }

            Box(
              modifier =
                Modifier.weight(1f)
                  .fillMaxHeight()
                  .clipToBounds()
                  .onSizeChanged { canvasViewportSize = it }
                  .pointerInput(marqueeSelectMode, editorState.nodes, panOffset, zoomScale) {
                    if (marqueeSelectMode) {
                      detectDragGestures(
                        onDragStart = { start ->
                          marqueeStartPx = start
                          marqueeEndPx = start
                        },
                        onDrag = { change, _ ->
                          change.consume()
                          marqueeEndPx = change.position
                        },
                        onDragEnd = {
                          val s = marqueeStartPx
                          val e = marqueeEndPx
                          if (s != null && e != null) {
                            val selected =
                              computeMarqueeSelectedNodeIds(
                                nodes = editorState.nodes,
                                dragStartPx = s,
                                dragEndPx = e,
                                panOffset = panOffset,
                                zoomScale = zoomScale,
                                densityPxPerDp = density.density,
                              )
                            onSetSelectedNodeIds(selected)
                          }
                          marqueeStartPx = null
                          marqueeEndPx = null
                        },
                        onDragCancel = {
                          marqueeStartPx = null
                          marqueeEndPx = null
                        },
                      )
                    } else {
                      detectTransformGestures { centroid, pan, zoom, _ ->
                        val (nextZ, nextPan) =
                          computeFocalZoomTransform(
                            currentZoom = zoomScale,
                            zoomChange = zoom,
                            currentPan = panOffset,
                            panDelta = pan,
                            centroid = centroid,
                          )
                        zoomScale = nextZ
                        panOffset = nextPan
                      }
                    }
                  },
            ) {
              val lineColor = MaterialTheme.colorScheme.primary
              val errorLineColor = MaterialTheme.colorScheme.error
              val groupFill = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.22f)
              val groupStroke = MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
              val marqueeFill = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)

              Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 48.dp.toPx() * zoomScale
                if (step > 8f) {
                  var x = ((panOffset.x % step) + step) % step
                  while (x < size.width) {
                    drawLine(lineColor.copy(alpha = 0.08f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += step
                  }
                  var y = ((panOffset.y % step) + step) % step
                  while (y < size.height) {
                    drawLine(lineColor.copy(alpha = 0.08f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += step
                  }
                }

                // Visual Group Containers behind grouped nodes
                nodeGroups.values.forEach { grouped ->
                  if (grouped.isNotEmpty()) {
                    val minLeft = grouped.minOf { it.posX - 18f }
                    val minTop = grouped.minOf { it.posY - 28f }
                    val maxRight =
                      grouped.maxOf { gNode ->
                        val gp = WorkflowGraphValidator.portsForNode(gNode)
                        val gm = n8nNodeMetrics(gNode, gp.filter { it.direction == PortDirection.INPUT }, gp.filter { it.direction == PortDirection.OUTPUT })
                        gNode.posX + gm.widthDp + 18f
                      }
                    val maxBottom =
                      grouped.maxOf { gNode ->
                        val gp = WorkflowGraphValidator.portsForNode(gNode)
                        val gm = n8nNodeMetrics(gNode, gp.filter { it.direction == PortDirection.INPUT }, gp.filter { it.direction == PortDirection.OUTPUT })
                        gNode.posY + gm.totalHeightDp + 18f
                      }
                    val leftPx = minLeft.dp.toPx() * zoomScale + panOffset.x
                    val topPx = minTop.dp.toPx() * zoomScale + panOffset.y
                    val widthPx = (maxRight - minLeft).dp.toPx() * zoomScale
                    val heightPx = (maxBottom - minTop).dp.toPx() * zoomScale
                    drawRoundRect(
                      color = groupFill,
                      topLeft = Offset(leftPx, topPx),
                      size = Size(widthPx, heightPx),
                      cornerRadius = CornerRadius(18f * zoomScale, 18f * zoomScale),
                    )
                    drawRoundRect(
                      color = groupStroke,
                      topLeft = Offset(leftPx, topPx),
                      size = Size(widthPx, heightPx),
                      cornerRadius = CornerRadius(18f * zoomScale, 18f * zoomScale),
                      style = Stroke(width = 1.6f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))),
                    )
                  }
                }

                edgeMidpoints.forEach { (edge, _, coords) ->
                  val (p1, p2, stagger) = coords
                  val isAiSubEdge = edge.parsedConnectionType().isAiResource
                  val path =
                    Path().apply {
                      moveTo(p1.x, p1.y)
                      if (isAiSubEdge) {
                        val midY = (p1.y + p2.y) / 2f
                        cubicTo(p1.x + stagger * 0.35f, midY, p2.x + stagger * 0.35f, midY, p2.x, p2.y)
                      } else {
                        val curveOffset = max(48f * zoomScale, kotlin.math.abs(p2.x - p1.x) * 0.45f)
                        cubicTo(p1.x + curveOffset, p1.y + stagger, p2.x - curveOffset, p2.y + stagger, p2.x, p2.y)
                      }
                    }
                  val srcStatus = editorState.nodeRuntimeStates[edge.sourceId]?.status
                  val baseColor = connectionLineColor(edge, srcStatus, lineColor, errorLineColor)
                  val isSel = edge.id == editorState.selectedEdgeId
                  val srcActive = srcStatus == CanvasNodeRuntimeStatus.RUNNING
                  val strokeColor = if (edge.enabled) baseColor else baseColor.copy(alpha = 0.35f)
                  val dash =
                    when {
                      !edge.enabled -> PathEffect.dashPathEffect(floatArrayOf(12f * zoomScale, 10f * zoomScale))
                      isAiSubEdge -> PathEffect.dashPathEffect(floatArrayOf(7f * zoomScale, 6f * zoomScale))
                      else -> null
                    }
                  drawPath(
                    path = path,
                    color = strokeColor,
                    style = Stroke(width = (if (isSel || srcActive) 4.4f else 2.8f) * zoomScale, cap = StrokeCap.Round, pathEffect = dash),
                  )
                  drawCircle(color = strokeColor, radius = 4f * zoomScale, center = p1)
                  drawCircle(color = strokeColor, radius = 4f * zoomScale, center = p2)
                }

                // Live drag-to-connect Bezier wire preview
                activeWireDrag?.let { drag ->
                  val srcNode = byId[drag.sourceNodeId]
                  if (srcNode != null) {
                    val p1 = screenPosForPort(srcNode, drag.sourcePortId, PortDirection.OUTPUT)
                    val p2 = drag.currentScreenPos
                    val isVerticalResourceDrag = drag.sourcePortId in setOf("ai_model", "ai_memory", "mcp_tool", "ai_tool") && srcNode.type.n8nArchetype() == N8nNodeArchetype.AI_SUB_NODE
                    val compat =
                      hoveredInputTarget?.let { (dst, port) ->
                        WorkflowGraphValidator.arePortsCompatible(srcNode, drag.sourcePortId, dst, port.portId).compatible
                      }
                    val wireColor =
                      when (compat) {
                        true -> Color(0xFF22C55E)
                        false -> errorLineColor
                        null -> lineColor
                      }
                    val previewPath =
                      Path().apply {
                        moveTo(p1.x, p1.y)
                        if (isVerticalResourceDrag) {
                          val midY = (p1.y + p2.y) / 2f
                          cubicTo(p1.x, midY, p2.x, midY, p2.x, p2.y)
                        } else {
                          val curveOffset = max(48f * zoomScale, kotlin.math.abs(p2.x - p1.x) * 0.45f)
                          cubicTo(p1.x + curveOffset, p1.y, p2.x - curveOffset, p2.y, p2.x, p2.y)
                        }
                      }
                    drawPath(
                      path = previewPath,
                      color = wireColor,
                      style = Stroke(width = 3.8f * zoomScale, cap = StrokeCap.Round),
                    )
                  }
                }

                // Active Marquee Selection Rect
                val mStart = marqueeStartPx
                val mEnd = marqueeEndPx
                if (mStart != null && mEnd != null) {
                  val left = min(mStart.x, mEnd.x)
                  val top = min(mStart.y, mEnd.y)
                  val width = max(1f, max(mStart.x, mEnd.x) - left)
                  val height = max(1f, max(mStart.y, mEnd.y) - top)
                  drawRect(color = marqueeFill, topLeft = Offset(left, top), size = Size(width, height))
                  drawRect(color = lineColor, topLeft = Offset(left, top), size = Size(width, height), style = Stroke(width = 2f))
                }
              }

              // Clickable Edge Midpoint Badges
              edgeMidpoints.forEach { (edge, mid, _) ->
                val isSel = edge.id == editorState.selectedEdgeId
                val srcStatus = editorState.nodeRuntimeStates[edge.sourceId]?.status
                val edgeTint = connectionLineColor(edge, srcStatus, lineColor, errorLineColor)
                val badgeText =
                  when {
                    !edge.enabled -> "Off"
                    edge.parsedConnectionType() == WorkflowConnectionType.AI_MODEL ->
                      "#${edge.displayOrder + 1} ${edge.settings.role.label.take(4)}"
                    edge.parsedConnectionType() == WorkflowConnectionType.MCP_TOOL -> "MCP"
                    edge.parsedConnectionType() == WorkflowConnectionType.AI_TOOL -> "Tool"
                    edge.parsedConnectionType() == WorkflowConnectionType.MEMORY -> "Mem"
                    edge.branchLabel !in setOf("main", "") -> edge.branchLabel
                    else -> "•"
                  }
                if (badgeText != "•" || isSel) {
                  Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isSel) edgeTint else MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, edgeTint),
                    modifier =
                      Modifier.offset { IntOffset((mid.x - 24f).roundToInt(), (mid.y - 12f).roundToInt()) }
                        .clickable { onSelectEdge(if (isSel) null else edge.id) }
                        .testTag("canvas_edge_badge_${edge.id}"),
                  ) {
                    Text(
                      text = badgeText,
                      style = MaterialTheme.typography.labelSmall,
                      color = if (isSel) Color.White else edgeTint,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                  }
                }
              }

              // n8n-style Canvas Nodes + Diamond/Socket Handles + Runtime Indicators + Context Menu
              editorState.nodes.forEach { node ->
                val isMultiSelected = node.id in editorState.selectedNodeIds || node.id == editorState.selectedNodeId
                val dragDelta =
                  if (node.id == activeDragNodeId || (activeDragNodeId != null && activeDragNodeId in editorState.selectedNodeIds && node.id in editorState.selectedNodeIds)) {
                    activeDragDeltaPx
                  } else {
                    Offset.Zero
                  }
                val connectedOut =
                  editorState.connections
                    .filter { it.sourceId == node.id && it.enabled }
                    .map { WorkflowGraphValidator.canonicalPortId(it.effectiveSourcePort) }
                    .toSet()
                val connectedIn =
                  editorState.connections
                    .filter { it.targetId == node.id && it.enabled }
                    .map { WorkflowGraphValidator.canonicalPortId(it.effectiveTargetPort) }
                    .toSet()

                N8nCanvasNodeItem(
                  node = node,
                  isSelected = isMultiSelected,
                  isExpandedTablet = isExpandedTablet,
                  zoomScale = zoomScale,
                  panOffset = panOffset,
                  dragDeltaPx = dragDelta,
                  runtimeSnap = editorState.nodeRuntimeStates[node.id],
                  connectedOutPorts = connectedOut,
                  connectedInPorts = connectedIn,
                  hoveredInputTarget = hoveredInputTarget,
                  activeWireSource = activeWireDrag?.let { it.sourceNodeId to it.sourcePortId },
                  allNodesById = byId,
                  contextMenuExpanded = contextMenuNodeId == node.id,
                  lineColor = lineColor,
                  errorLineColor = errorLineColor,
                  portColorResolver = { port -> portHandleColor(port, lineColor, errorLineColor) },
                  onSelectOrInspect = {
                    if (marqueeSelectMode) {
                      onToggleMultiSelectNode(node.id)
                    } else {
                      onSelectNode(node.id)
                      if (!isExpandedTablet) {
                        inspectedNode = node
                      }
                    }
                  },
                  onOpenContextMenu = {
                    onSelectNode(node.id)
                    contextMenuNodeId = node.id
                  },
                  onDismissContextMenu = { contextMenuNodeId = null },
                  onDragStart = {
                    activeDragNodeId = node.id
                    activeDragDeltaPx = Offset.Zero
                  },
                  onDragDelta = { delta -> activeDragDeltaPx += delta },
                  onDragEnd = { _, _ ->
                    val deltaDpX = with(density) { (activeDragDeltaPx.x / zoomScale).toDp().value }
                    val deltaDpY = with(density) { (activeDragDeltaPx.y / zoomScale).toDp().value }
                    onMoveNode(node.id, node.posX + deltaDpX, node.posY + deltaDpY)
                    activeDragNodeId = null
                    activeDragDeltaPx = Offset.Zero
                  },
                  onDragCancel = {
                    activeDragNodeId = null
                    activeDragDeltaPx = Offset.Zero
                  },
                  onInspectNode = { inspectedNode = node },
                  onTestSingleNode = { onTestSingleNode(node, "{}") {} },
                  onDuplicateNode = { onDuplicateNode(node.id) },
                  onCopyNode = {
                    onSelectNode(node.id)
                    onCopySelectedNodes()
                  },
                  onToggleEnabled = { onUpdateNode(node.copy(enabled = !node.enabled)) },
                  onAddAndConnectNode = {
                    onSelectNode(node.id)
                    showAddNodeSheet = true
                  },
                  onDeleteNode = { onDeleteNode(node.id) },
                  onTapInputPort = { portId ->
                    val tapSrc = pendingSourcePortTap
                    val reconId = reconnectingEdgeId
                    if (reconId != null) {
                      val oldEdge = editorState.connections.firstOrNull { it.id == reconId }
                      if (oldEdge != null) {
                        val res = onReconnectConnection(reconId, oldEdge.sourceId, oldEdge.effectiveSourcePort, node.id, portId)
                        dropFeedbackMessage = res.exceptionOrNull()?.message
                        reconnectingEdgeId = null
                      }
                    } else if (tapSrc != null) {
                      val res = onAddTypedConnection(tapSrc.first, tapSrc.second, node.id, portId, AiModelConnectionSettings())
                      dropFeedbackMessage = res.exceptionOrNull()?.message
                      pendingSourcePortTap = null
                    }
                  },
                  onTapOutputPort = { portId ->
                    dropFeedbackMessage = null
                    pendingSourcePortTap = node.id to portId
                  },
                  onStartWireDrag = { portId ->
                    dropFeedbackMessage = null
                    val startPt = screenPosForPort(node, portId, PortDirection.OUTPUT)
                    activeWireDrag = ActiveWireDrag(node.id, portId, startPt)
                  },
                  onMoveWireDrag = { dragAmount ->
                    activeWireDrag =
                      activeWireDrag?.let { cur ->
                        cur.copy(currentScreenPos = cur.currentScreenPos + dragAmount)
                      }
                  },
                  onEndWireDrag = {
                    val drag = activeWireDrag
                    val target = hoveredInputTarget
                    activeWireDrag = null
                    if (drag != null && target != null) {
                      val res =
                        onAddTypedConnection(
                          drag.sourceNodeId,
                          drag.sourcePortId,
                          target.first.id,
                          target.second.portId,
                          AiModelConnectionSettings(),
                        )
                      dropFeedbackMessage = res.exceptionOrNull()?.message
                    }
                  },
                  onCancelWireDrag = { activeWireDrag = null },
                )
              }

              // Interactive Clickable/Draggable Minimap
              InteractiveCanvasMinimap(
                nodes = editorState.nodes,
                selectedNodeIds = editorState.selectedNodeIds,
                selectedNodeId = editorState.selectedNodeId,
                panOffset = panOffset,
                zoomScale = zoomScale,
                viewportWidthPx = canvasViewportSize.width.toFloat(),
                viewportHeightPx = canvasViewportSize.height.toFloat(),
                densityPxPerDp = density.density,
                onNavigatePanOffset = { panOffset = it },
                modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
              )

              // Floating Batch Selection Action Bar
              if (editorState.selectedNodeIds.size > 1 || editorState.clipboardNodes.isNotEmpty()) {
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                  shadowElevation = 4.dp,
                  modifier = Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = 68.dp).testTag("canvas_batch_action_bar"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                  ) {
                    if (editorState.selectedNodeIds.size > 1) {
                      Text(
                        "${editorState.selectedNodeIds.size} sel",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp),
                      )
                    }
                    IconButton(onClick = onCopySelectedNodes, modifier = Modifier.testTag("batch_copy_button")) {
                      Icon(Icons.Default.ContentCopy, contentDescription = "Copy selected nodes")
                    }
                    if (editorState.clipboardNodes.isNotEmpty()) {
                      IconButton(onClick = onPasteClipboardNodes, modifier = Modifier.testTag("batch_paste_button")) {
                        Icon(Icons.Default.ContentPaste, contentDescription = "Paste nodes")
                      }
                    }
                    if (editorState.selectedNodeIds.isNotEmpty()) {
                      IconButton(onClick = onDuplicateSelectedNodes, modifier = Modifier.testTag("batch_duplicate_button")) {
                        Icon(Icons.Default.FolderCopy, contentDescription = "Duplicate selected nodes")
                      }
                      if (editorState.selectedNodeIds.size >= 2) {
                        IconButton(onClick = onGroupSelectedNodes, modifier = Modifier.testTag("batch_group_button")) {
                          Icon(Icons.Default.CheckBox, contentDescription = "Group selected nodes")
                        }
                      }
                      IconButton(onClick = onUngroupSelectedNodes, modifier = Modifier.testTag("batch_ungroup_button")) {
                        Icon(Icons.Default.LayersClear, contentDescription = "Ungroup selected nodes")
                      }
                      IconButton(onClick = onDeleteSelectedNodes, modifier = Modifier.testTag("batch_delete_button")) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete selected nodes", tint = MaterialTheme.colorScheme.error)
                      }
                    }
                  }
                }
              }

              // Selected Edge Floating Action Bar
              editorState.selectedEdgeId?.let { selEdgeId ->
                editorState.connections.firstOrNull { it.id == selEdgeId }?.let { edge ->
                  Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                    tonalElevation = 6.dp,
                    modifier = Modifier.align(Alignment.BottomStart).padding(16.dp).testTag("canvas_edge_action_bar"),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp).horizontalScroll(rememberScrollState()),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      TextButton(onClick = { onToggleConnectionEnabled(edge.id) }) {
                        Text(if (edge.enabled) "Disable" else "Enable")
                      }
                      if (edge.parsedConnectionType().isAiResource) {
                        IconButton(onClick = { onReorderConnection(edge.id, -1) }) {
                          Icon(Icons.Default.ArrowUpward, contentDescription = "Higher priority")
                        }
                        IconButton(onClick = { onReorderConnection(edge.id, 1) }) {
                          Icon(Icons.Default.ArrowDownward, contentDescription = "Lower priority")
                        }
                      }
                      IconButton(onClick = { inspectedEdgeForOverrides = edge }) {
                        Icon(Icons.Default.Tune, contentDescription = "Edge overrides")
                      }
                      IconButton(onClick = { reconnectingEdgeId = edge.id }) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = "Reconnect edge")
                      }
                      IconButton(onClick = { onRemoveConnection(edge.id) }) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete edge", tint = MaterialTheme.colorScheme.error)
                      }
                    }
                  }
                }
              }

              // Zoom + Reset + Center + Fit Viewport HUD
              Row(
                modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { zoomScale = (zoomScale - 0.15f).coerceIn(0.45f, 2.0f) }) {
                      Icon(Icons.Default.ZoomOut, contentDescription = "Zoom out")
                    }
                    TextButton(
                      onClick = { zoomScale = 1f },
                      modifier = Modifier.testTag("canvas_zoom_reset_button"),
                    ) {
                      Text("${(zoomScale * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall)
                    }
                    IconButton(onClick = { zoomScale = (zoomScale + 0.15f).coerceIn(0.45f, 2.0f) }) {
                      Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in")
                    }
                  }
                }

                OutlinedButton(
                  onClick = {
                    val targetNode = selectedPrimaryNode ?: editorState.nodes.firstOrNull()
                    if (targetNode != null && canvasViewportSize.width > 0) {
                      val centerX = with(density) { (targetNode.posX + 96f).dp.toPx() }
                      val centerY = with(density) { (targetNode.posY + 48f).dp.toPx() }
                      panOffset =
                        Offset(
                          canvasViewportSize.width / 2f - centerX * zoomScale,
                          canvasViewportSize.height / 2f - centerY * zoomScale,
                        )
                    } else {
                      panOffset = Offset.Zero
                    }
                  },
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("canvas_center_button"),
                ) {
                  Icon(Icons.Default.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Center")
                }

                OutlinedButton(
                  onClick = {
                    val minX = editorState.nodes.minOfOrNull { it.posX } ?: 80f
                    val minY = editorState.nodes.minOfOrNull { it.posY } ?: 120f
                    zoomScale = 1f
                    panOffset =
                      with(density) {
                        Offset(-(minX - 24f).dp.toPx(), -(minY - 24f).dp.toPx())
                      }
                  },
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("canvas_fit_button"),
                ) {
                  Icon(Icons.Default.FitScreen, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Fit")
                }
              }
            }

            // Right Docked Inspector & Execution Debugger on Tablet/Expanded screens
            val dockedNode = inspectedNode?.let { cur -> editorState.nodes.firstOrNull { it.id == cur.id } } ?: selectedPrimaryNode
            if (isExpandedTablet && dockedNode != null) {
              Surface(
                tonalElevation = 2.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.width(340.dp).fillMaxHeight().testTag("tablet_docked_inspector"),
              ) {
                NodeInspectorContent(
                  node = dockedNode,
                  allNodes = editorState.nodes,
                  connections = editorState.connections,
                  testingNodeId = testingNodeId,
                  onDismiss = { inspectedNode = null },
                  onSaveNode = onUpdateNode,
                  onDeleteNode = onDeleteNode,
                  onDuplicateNode = onDuplicateNode,
                  onAddConnection = onAddConnection,
                  onRemoveConnection = onRemoveConnection,
                  onTestSingleNode = onTestSingleNode,
                  onSuggestNodeField = onSuggestNodeField,
                  aiModels = aiModels,
                  mcpServers = mcpServers,
                  selectedMcpToolIds = selectedMcpToolIds,
                  onOpenNode = { target ->
                    onSelectNode(target.id)
                    inspectedNode = target
                  },
                  onAddTypedConnection = { sId, sPort, tId, tPort, settings ->
                    onAddTypedConnection(sId, sPort, tId, tPort, settings)
                  },
                  onUpdateConnection = onUpdateConnection,
                  onToggleConnectionEnabled = onToggleConnectionEnabled,
                  onReorderConnection = onReorderConnection,
                  onCreateConnectedResourceNode = onCreateConnectedResourceNode,
                  debugSnapshot = editorState.nodeRuntimeStates[dockedNode.id],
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
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize().testTag("editor_node_list"),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          item {
            val nameEmpty = editorState.name.trim().isEmpty()
            OutlinedTextField(
              value = editorState.name,
              onValueChange = { onUpdateMetadata(it, editorState.description) },
              label = { Text("Workflow Name") },
              isError = nameEmpty,
              supportingText = if (nameEmpty) ({ Text("Workflow name is required before saving") }) else null,
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("editor_name_input"),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
              value = editorState.description,
              onValueChange = { onUpdateMetadata(editorState.name, it) },
              label = { Text("Description (optional)") },
              maxLines = 2,
              modifier = Modifier.fillMaxWidth(),
            )
          }

          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Pipeline Nodes (${editorState.nodes.size}) • Tap to inspect",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              TextButton(
                onClick = onAutoLayout,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
              ) {
                Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Auto-Layout")
              }
            }
          }

          items(editorState.nodes, key = { it.id }) { node ->
            val selected = node.id == editorState.selectedNodeId
            val outgoingCount = editorState.connections.count { it.sourceId == node.id && it.enabled }
            val attachedModelsCount =
              if (node.type == WorkflowNodeType.AI_AGENT) {
                editorState.connections.count {
                  it.targetId == node.id &&
                    it.parsedConnectionType() == WorkflowConnectionType.AI_MODEL &&
                    it.enabled
                }
              } else {
                0
              }
            val pillLabel =
              when {
                !node.enabled -> "Disabled"
                node.type == WorkflowNodeType.AI_AGENT -> "$attachedModelsCount models • $outgoingCount out"
                else -> "$outgoingCount out"
              }
            val runtimeSnap = editorState.nodeRuntimeStates[node.id]
            LwflowGlassCard(
              onClick = {
                onSelectNode(node.id)
                inspectedNode = node
              },
              highlightBorder = selected,
              modifier = Modifier.fillMaxWidth().testTag("editor_node_card_${node.id}"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                N8nNodeTypeBadge(nodeType = node.type, enabled = node.enabled)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(node.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    StatusPill(label = node.type.n8nArchetype().badgeLabel, tone = PillTone.PRIMARY)
                  }
                  Text(
                    text = "${node.type.label}${if (node.endpointOrExpression.isNotBlank()) " • ${node.endpointOrExpression}" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                  if (runtimeSnap != null && node.enabled) {
                    CanvasRuntimeBadge(snapshot = runtimeSnap, nodeEnabled = node.enabled)
                  }
                  StatusPill(
                    label = pillLabel,
                    tone = if (!node.enabled) PillTone.WARNING else PillTone.NEUTRAL,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showAddNodeSheet) {
    AddWorkflowNodeSheet(
      onDismiss = { showAddNodeSheet = false },
      onAddNode = { type ->
        onAddNode(type)
        showAddNodeSheet = false
      },
      onAddCatalogItem = { item ->
        if (onAddCatalogNode != null) {
          onAddCatalogNode(item)
        } else {
          onAddNode(item.nodeType)
        }
        showAddNodeSheet = false
      },
      recentCatalogIds = editorState.recentCatalogIds,
      favoriteCatalogIds = editorState.favoriteCatalogIds,
      onToggleFavorite = onToggleFavoriteCatalog,
      selectedNodeLabel = selectedPrimaryNode?.label,
      selectedNodeType = selectedPrimaryNode?.type,
      onAddCatalogItemWithOptions =
        if (onAddCatalogItemWithOptions != null) {
          { item, connect ->
            onAddCatalogItemWithOptions(item, connect)
            showAddNodeSheet = false
          }
        } else {
          null
        },
    )
  }

  inspectedNode?.let { current ->
    val liveNode = editorState.nodes.firstOrNull { it.id == current.id }
    if (liveNode != null) {
      NodeInspectorSheet(
        node = liveNode,
        allNodes = editorState.nodes,
        connections = editorState.connections,
        testingNodeId = testingNodeId,
        onDismiss = { inspectedNode = null },
        onSaveNode = onUpdateNode,
        onDeleteNode = onDeleteNode,
        onDuplicateNode = onDuplicateNode,
        onAddConnection = onAddConnection,
        onRemoveConnection = onRemoveConnection,
        onTestSingleNode = onTestSingleNode,
        onSuggestNodeField = onSuggestNodeField,
        aiModels = aiModels,
        mcpServers = mcpServers,
        selectedMcpToolIds = selectedMcpToolIds,
        onOpenNode = { target ->
          onSelectNode(target.id)
          inspectedNode = target
        },
        onAddTypedConnection = { sId, sPort, tId, tPort, settings ->
          onAddTypedConnection(sId, sPort, tId, tPort, settings)
        },
        onUpdateConnection = onUpdateConnection,
        onToggleConnectionEnabled = onToggleConnectionEnabled,
        onReorderConnection = onReorderConnection,
        onCreateConnectedResourceNode = onCreateConnectedResourceNode,
        debugSnapshot = editorState.nodeRuntimeStates[liveNode.id],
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

  inspectedEdgeForOverrides?.let { edge ->
    val srcNode = editorState.nodes.firstOrNull { it.id == edge.sourceId }
    val dstNode = editorState.nodes.firstOrNull { it.id == edge.targetId }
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
      onDismiss = { inspectedEdgeForOverrides = null },
      onSave = { updated -> onUpdateConnection(updated.id) { updated } },
    )
  }

  if (showAiStudioSheet) {
    BuildWithAiStudioSheet(
      workflowName = editorState.name,
      aiModels = aiModels,
      isBusy = isEditingWithAi,
      explanation = editorState.lastWorkflowExplanation,
      optimization = editorState.lastOptimizationReport,
      onDismiss = { showAiStudioSheet = false },
      onRunAiEdit = { instruction, modelChoice, previewDiffFirst, onDone ->
        if (onPreviewOrApplyAiEdit != null) {
          onPreviewOrApplyAiEdit(instruction, modelChoice, previewDiffFirst, onDone)
        } else {
          onAiEditWorkflow?.invoke(instruction, onDone)
        }
      },
      onExplainWorkflow = onExplainWorkflowWithAi,
      onClearExplanation = onClearWorkflowExplanation,
      onOptimizeWorkflow = onOptimizeWorkflowWithAi,
      onClearOptimization = onClearOptimizationReport,
    )
  }

  editorState.pendingAiEdit?.let { pending ->
    AiWorkflowDiffApprovalDialog(
      pending = pending,
      onApprove = onApprovePendingAiEdit,
      onDiscard = onDiscardPendingAiEdit,
    )
  }

  activeNodeDiagnosis?.let { diag ->
    AiNodeDiagnosisPatchDialog(
      diagnosis = diag,
      onApplyPatch = { onApplyAiDiagnosisPatch(diag) },
      onDismiss = onDismissNodeDiagnosis,
    )
  }

  importExportTab?.let { tabIndex ->
    WorkflowImportExportDialog(
      initialTab = tabIndex,
      exportedJson = onExportWorkflowJson(),
      onImportJson = onImportWorkflowJson,
      onDismiss = { importExportTab = null },
    )
  }

  if (showVersionHistoryDialog) {
    AlertDialog(
      onDismissRequest = { showVersionHistoryDialog = false },
      title = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Text("Workflow Version History", fontWeight = FontWeight.Bold)
        }
      },
      text = {
        if (editorVersions.isEmpty()) {
          Text(
            text = "No saved snapshots yet. Every manual or automatic save creates a restorable version snapshot.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxWidth().height(320.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(editorVersions, key = { it.versionId }) { ver ->
              LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                      text = "v${ver.version} • ${ver.workflowName}",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.SemiBold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "${ver.promptUsed.ifBlank { "Snapshot" }} • ${formatCanvasTimestamp(ver.createdAtEpochMs)}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  Spacer(Modifier.width(8.dp))
                  OutlinedButton(
                    onClick = {
                      onRestoreVersion(ver)
                      showVersionHistoryDialog = false
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("restore_version_${ver.version}"),
                  ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Restore")
                  }
                }
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showVersionHistoryDialog = false }) { Text("Close") }
      },
    )
  }

  if (showDiscardDialog) {
    AlertDialog(
      onDismissRequest = { showDiscardDialog = false },
      title = { Text("Unsaved Changes") },
      text = { Text("Discard unsaved edits to '${editorState.name}'?") },
      confirmButton = {
        Button(
          onClick = {
            showDiscardDialog = false
            onBack()
          }
        ) { Text("Discard") }
      },
      dismissButton = {
        TextButton(onClick = { showDiscardDialog = false }) { Text("Keep Editing") }
      },
    )
  }
}
