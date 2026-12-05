package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.remote.AutomationRepository
import com.example.domain.engine.AiWorkflowGenerator
import com.example.domain.engine.WorkflowGraphValidator
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiModelConnectionSettings
import com.example.domain.model.AiModelRole
import com.example.domain.model.McpServerConnection
import com.example.domain.model.NodeCatalogItem
import com.example.domain.model.NodePortSpec
import com.example.domain.model.PortDirection
import com.example.domain.model.WorkflowConnection
import com.example.domain.model.WorkflowConnectionType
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
import com.example.ui.viewmodel.WorkflowEditorState
import kotlin.math.hypot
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

private fun connectionLineColor(edge: WorkflowConnection, primaryColor: Color, errorColor: Color): Color =
  when (edge.parsedConnectionType()) {
    WorkflowConnectionType.AI_MODEL -> Color(0xFFA855F7)
    WorkflowConnectionType.AI_TOOL -> Color(0xFFF59E0B)
    WorkflowConnectionType.MCP_TOOL -> Color(0xFF06B6D4)
    WorkflowConnectionType.MEMORY -> Color(0xFF10B981)
    WorkflowConnectionType.AI_KNOWLEDGE -> Color(0xFFEC4899)
    WorkflowConnectionType.AI_AGENT -> Color(0xFF8B5CF6)
    WorkflowConnectionType.ERROR -> errorColor
    else -> primaryColor
  }

private val agentDockPortIds = listOf("ai_model", "ai_memory", "ai_tool")

private fun agentDockPortOffsetDp(portId: String, cardWidthDp: Float, rowCount: Int): Pair<Float, Float> {
  val index = agentDockPortIds.indexOf(portId).coerceAtLeast(0)
  val innerWidth = (cardWidthDp - 32f).coerceAtLeast(1f)
  val x = 16f + innerWidth * (index + 0.5f) / agentDockPortIds.size
  val y = 76f + rowCount * 20f
  return x to y
}

private fun localPortOffsetDp(portIndex: Int, direction: PortDirection, cardWidthDp: Float): Pair<Float, Float> {
  val x = if (direction == PortDirection.INPUT) 0f else cardWidthDp
  val y = 30f + portIndex * 22f
  return x to y
}

@OptIn(ExperimentalMaterial3Api::class)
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
  onDeleteNodes: (Set<String>) -> Unit = {},
  onDuplicateNodes: (Set<String>) -> Unit = {},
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
  onQuickAddAgentAttachment: (consumerNodeId: String, resourceType: WorkflowNodeType, role: AiModelRole) -> String? = { _, _, _ -> null },
  modifier: Modifier = Modifier,
) {
  var showAddNodeSheet by remember { mutableStateOf(false) }
  var inspectedNode by remember { mutableStateOf<WorkflowNode?>(null) }
  var inspectedEdgeForOverrides by remember { mutableStateOf<WorkflowConnection?>(null) }
  var showDiscardDialog by remember { mutableStateOf(false) }
  var showAiEditDialog by remember { mutableStateOf(false) }
  var canvasMode by remember { mutableStateOf(false) }
  var multiSelectMode by remember { mutableStateOf(false) }
  var multiSelectedNodeIds by remember { mutableStateOf<Set<String>>(emptySet()) }
  var pendingQuickAddedNodeId by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(editorState.nodes, pendingQuickAddedNodeId) {
    val createdId = pendingQuickAddedNodeId
    val createdNode = createdId?.let { id -> editorState.nodes.firstOrNull { it.id == id } }
    if (createdNode != null) {
      onSelectNode(createdNode.id)
      inspectedNode = createdNode
      pendingQuickAddedNodeId = null
    }
  }

  LaunchedEffect(editorState.nodes) {
    val liveIds = editorState.nodes.map { it.id }.toSet()
    multiSelectedNodeIds = multiSelectedNodeIds intersect liveIds
  }

  var panOffset by remember { mutableStateOf(Offset.Zero) }
  var zoomScale by remember { mutableFloatStateOf(1f) }
  var activeDragNodeId by remember { mutableStateOf<String?>(null) }
  var activeDragDeltaPx by remember { mutableStateOf(Offset.Zero) }
  var activeWireDrag by remember { mutableStateOf<ActiveWireDrag?>(null) }
  var pendingSourcePortTap by remember { mutableStateOf<Pair<String, String>?>(null) }
  var reconnectingEdgeId by remember { mutableStateOf<String?>(null) }
  var dropFeedbackMessage by remember { mutableStateOf<String?>(null) }

  fun attemptBack() {
    if (editorState.isDirty) showDiscardDialog = true else onBack()
  }

  BackHandler { attemptBack() }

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
              Text(
                text = "v${editorState.version}${if (editorState.isDirty) " • Unsaved" else ""}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
          IconButton(onClick = onUndo, enabled = editorState.undoStack.isNotEmpty()) {
            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo")
          }
          IconButton(onClick = onRedo, enabled = editorState.redoStack.isNotEmpty()) {
            Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo")
          }
          IconButton(onClick = onValidate, modifier = Modifier.testTag("editor_validate_button")) {
            Icon(Icons.Default.CheckCircleOutline, contentDescription = "Validate workflow")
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
            } else {
              Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("Test Run")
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
            onClick = {
              canvasMode = false
              multiSelectMode = false
              multiSelectedNodeIds = emptySet()
            },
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
              selected = multiSelectMode,
              onClick = {
                multiSelectMode = !multiSelectMode
                multiSelectedNodeIds = emptySet()
              },
              label = { Text(if (multiSelectMode) "Selecting ${multiSelectedNodeIds.size}" else "Multi-select") },
              modifier = Modifier.testTag("canvas_multi_select_button"),
            )
            if (multiSelectedNodeIds.isNotEmpty()) {
              OutlinedButton(
                onClick = {
                  onDuplicateNodes(multiSelectedNodeIds)
                  multiSelectedNodeIds = emptySet()
                  multiSelectMode = false
                },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.testTag("canvas_duplicate_selection_button"),
              ) {
                Text("Duplicate ${multiSelectedNodeIds.size}")
              }
              OutlinedButton(
                onClick = {
                  onDeleteNodes(multiSelectedNodeIds)
                  multiSelectedNodeIds = emptySet()
                  multiSelectMode = false
                },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.testTag("canvas_delete_selection_button"),
              ) {
                Text("Delete ${multiSelectedNodeIds.size}")
              }
            }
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
          if (onAiEditWorkflow != null) {
            FilterChip(
              selected = false,
              enabled = !isEditingWithAi,
              onClick = { showAiEditDialog = true },
              label = { Text(if (isEditingWithAi) "AI Editing..." else "AI Edit") },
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
          val hasBlockingIssues = validation.issues.any { it.isBlocking }
          val bannerColor =
            when {
              hasBlockingIssues -> MaterialTheme.colorScheme.errorContainer
              else -> MaterialTheme.colorScheme.secondaryContainer
            }
          val bannerContentColor =
            when {
              hasBlockingIssues -> MaterialTheme.colorScheme.onErrorContainer
              else -> MaterialTheme.colorScheme.onSecondaryContainer
            }
          Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            color = bannerColor,
            contentColor = bannerContentColor,
            shape = MaterialTheme.shapes.small,
          ) {
            Column(modifier = Modifier.padding(10.dp)) {
              Text(
                text = if (hasBlockingIssues) "Cannot run yet" else "Needs attention",
                style = MaterialTheme.typography.labelLarge,
                color = bannerContentColor,
              )
              validation.issues.take(3).forEach { issue ->
                Text(
                  text = "• ${issue.message}",
                  style = MaterialTheme.typography.bodySmall,
                  color = bannerContentColor,
                )
              }
            }
          }
        }
      }

      if (canvasMode) {
        val density = LocalDensity.current
        val cardWidthDp = 192.dp
        val cardWidthFloat = 192f
        val byId = remember(editorState.nodes) { editorState.nodes.associateBy { it.id } }

        // Precompute screen positions of all node input ports for drag-snap target matching
        fun screenPosForPort(node: WorkflowNode, portId: String, direction: PortDirection): Offset {
          val canonicalId = WorkflowGraphValidator.canonicalPortId(portId)
          val ports = WorkflowGraphValidator.portsForNode(node).filter { it.direction == direction }
          val agentResourcePort = node.type == WorkflowNodeType.AI_AGENT && direction == PortDirection.INPUT &&
            canonicalId in agentDockPortIds
          val (localX, localY) =
            if (agentResourcePort) {
              val visibleInputs = ports.filterNot { it.portId in agentDockPortIds }
              val outputCount =
                WorkflowGraphValidator.portsForNode(node).count { it.direction == PortDirection.OUTPUT }
              val rowCount = maxOf(visibleInputs.size, outputCount).coerceAtLeast(1)
              agentDockPortOffsetDp(canonicalId, cardWidthFloat, rowCount)
            } else {
              val visiblePorts =
                if (node.type == WorkflowNodeType.AI_AGENT && direction == PortDirection.INPUT) {
                  ports.filterNot { it.portId in agentDockPortIds }
                } else {
                  ports
                }
              val idx = visiblePorts.indexOfFirst { it.portId == canonicalId }.coerceAtLeast(0)
              localPortOffsetDp(idx, direction, cardWidthFloat)
            }
          val drag = if (node.id == activeDragNodeId) activeDragDeltaPx else Offset.Zero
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

        Box(
          modifier =
            Modifier.fillMaxSize()
              .clipToBounds()
              .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                  zoomScale = (zoomScale * zoom).coerceIn(0.55f, 1.8f)
                  panOffset += pan
                }
              },
        ) {
          val lineColor = MaterialTheme.colorScheme.primary
          val errorLineColor = MaterialTheme.colorScheme.error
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

            edgeMidpoints.forEach { (edge, _, coords) ->
              val (p1, p2, stagger) = coords
              val midX = (p1.x + p2.x) / 2f
              val path =
                Path().apply {
                  moveTo(p1.x, p1.y)
                  cubicTo(midX, p1.y + stagger, midX, p2.y + stagger, p2.x, p2.y)
                }
              val baseColor = connectionLineColor(edge, lineColor, errorLineColor)
              val isSel = edge.id == editorState.selectedEdgeId
              val strokeColor = if (edge.enabled) baseColor else baseColor.copy(alpha = 0.35f)
              val dash =
                if (!edge.enabled) PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                else null
              drawPath(
                path = path,
                color = strokeColor,
                style = Stroke(width = (if (isSel) 5f else 3.2f) * zoomScale, cap = StrokeCap.Round, pathEffect = dash),
              )
              drawCircle(color = strokeColor, radius = 4.5f * zoomScale, center = p1)
              drawCircle(color = strokeColor, radius = 4.5f * zoomScale, center = p2)
            }

            // Live drag-to-connect Bezier wire preview
            activeWireDrag?.let { drag ->
              val srcNode = byId[drag.sourceNodeId]
              if (srcNode != null) {
                val p1 = screenPosForPort(srcNode, drag.sourcePortId, PortDirection.OUTPUT)
                val p2 = drag.currentScreenPos
                val midX = (p1.x + p2.x) / 2f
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
                    cubicTo(midX, p1.y, midX, p2.y, p2.x, p2.y)
                  }
                drawPath(
                  path = previewPath,
                  color = wireColor,
                  style = Stroke(width = 4f * zoomScale, cap = StrokeCap.Round),
                )
              }
            }
          }

          // Clickable Edge Midpoint Badges for selection, order visibility & dense legibility
          edgeMidpoints.forEach { (edge, mid, _) ->
            val isSel = edge.id == editorState.selectedEdgeId
            val edgeTint = connectionLineColor(edge, lineColor, errorLineColor)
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

          // Canvas Nodes + Multi-Port Handles
          editorState.nodes.forEach { node ->
            val selected = node.id == editorState.selectedNodeId || node.id in multiSelectedNodeIds
            val dragDelta = if (node.id == activeDragNodeId) activeDragDeltaPx else Offset.Zero
            val screenX = with(density) { node.posX.dp.toPx() } * zoomScale + panOffset.x + dragDelta.x
            val screenY = with(density) { node.posY.dp.toPx() } * zoomScale + panOffset.y + dragDelta.y
            val ports = remember(node.id, node.type) { WorkflowGraphValidator.portsForNode(node) }
            val inPorts = remember(ports) { ports.filter { it.direction == PortDirection.INPUT } }
            val agentDockPorts =
              remember(inPorts, node.type) {
                if (node.type == WorkflowNodeType.AI_AGENT) {
                  agentDockPortIds.mapNotNull { portId -> inPorts.firstOrNull { it.portId == portId } }
                } else {
                  emptyList()
                }
              }
            val leftInPorts =
              remember(inPorts, node.type) {
                if (node.type == WorkflowNodeType.AI_AGENT) inPorts.filterNot { it.portId in agentDockPortIds } else inPorts
              }
            val outPorts = remember(ports) { ports.filter { it.direction == PortDirection.OUTPUT } }
            val portRowsCount = maxOf(leftInPorts.size, outPorts.size).coerceAtLeast(1)

            Box(
              modifier =
                Modifier.offset { IntOffset(screenX.roundToInt(), screenY.roundToInt()) }
                  .graphicsLayer {
                    transformOrigin = TransformOrigin(0f, 0f)
                    scaleX = zoomScale
                    scaleY = zoomScale
                  }
                  .width(cardWidthDp),
            ) {
              Card(
                onClick = {
                  if (multiSelectMode) {
                    multiSelectedNodeIds = if (node.id in multiSelectedNodeIds) multiSelectedNodeIds - node.id else multiSelectedNodeIds + node.id
                    inspectedNode = null
                  } else {
                    multiSelectedNodeIds = emptySet()
                    onSelectNode(node.id)
                    inspectedNode = node
                  }
                },
                modifier =
                  Modifier.fillMaxWidth()
                    .padding(horizontal = 6.dp)
                    .pointerInput(node.id, zoomScale, node.posX, node.posY) {
                      detectDragGestures(
                        onDragStart = {
                          activeDragNodeId = node.id
                          activeDragDeltaPx = Offset.Zero
                        },
                        onDrag = { change, dragAmount ->
                          change.consume()
                          activeDragDeltaPx += dragAmount * zoomScale
                        },
                        onDragEnd = {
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
                      )
                    }
                    .testTag("canvas_node_${node.id}"),
                border =
                  BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color =
                      if (!node.enabled) MaterialTheme.colorScheme.outlineVariant
                      else if (selected) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.outline,
                  ),
              ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                      node.type.icon(),
                      contentDescription = null,
                      tint = if (node.enabled) node.type.accentColor() else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        node.label + if (!node.enabled) " (Off)" else "",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        node.type.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                  Spacer(Modifier.height(4.dp))
                  for (r in 0 until portRowsCount) {
                    val inP = leftInPorts.getOrNull(r)
                    val outP = outPorts.getOrNull(r)
                    Row(
                      modifier = Modifier.fillMaxWidth().height(20.dp),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = inP?.label.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = inP?.let { portHandleColor(it, lineColor, errorLineColor) } ?: Color.Transparent,
                        maxLines = 1,
                      )
                      Text(
                        text = outP?.label.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = outP?.let { portHandleColor(it, lineColor, errorLineColor) } ?: Color.Transparent,
                        maxLines = 1,
                      )
                    }
                  }
                  if (node.type == WorkflowNodeType.AI_AGENT && agentDockPorts.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(2.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      agentDockPorts.forEach { port ->
                        val dockLabel =
                          when (port.portId) {
                            "ai_model" -> "Chat Model"
                            "ai_memory" -> "Memory"
                            else -> "Tool"
                          }
                        val isHovered =
                          hoveredInputTarget?.let { it.first.id == node.id && it.second.portId == port.portId } == true
                        val isHoveredCompat =
                          isHovered && activeWireDrag?.let { drag ->
                            byId[drag.sourceNodeId]?.let { srcNode ->
                              WorkflowGraphValidator.arePortsCompatible(srcNode, drag.sourcePortId, node, port.portId).compatible
                            }
                          } == true
                        val dotColor =
                          when {
                            isHovered && isHoveredCompat -> Color(0xFF22C55E)
                            isHovered -> errorLineColor
                            else -> portHandleColor(port, lineColor, errorLineColor)
                          }
                        Column(
                          modifier = Modifier.weight(1f),
                          horizontalAlignment = Alignment.CenterHorizontally,
                          verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                          Text(
                            dockLabel,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                          Box(modifier = Modifier.fillMaxWidth().height(24.dp)) {
                            Box(
                              modifier =
                                Modifier.align(Alignment.Center)
                                  .size(12.dp)
                                  .background(dotColor, CircleShape)
                                  .border(1.5.dp, Color.White, CircleShape)
                                  .clickable {
                                    val tapSrc = pendingSourcePortTap
                                    val reconId = reconnectingEdgeId
                                    if (reconId != null) {
                                      val oldEdge = editorState.connections.firstOrNull { it.id == reconId }
                                      if (oldEdge != null) {
                                        val res =
                                          onReconnectConnection(
                                            reconId,
                                            oldEdge.sourceId,
                                            oldEdge.effectiveSourcePort,
                                            node.id,
                                            port.portId,
                                          )
                                        dropFeedbackMessage = res.exceptionOrNull()?.message
                                        reconnectingEdgeId = null
                                      }
                                    } else if (tapSrc != null) {
                                      val res =
                                        onAddTypedConnection(
                                          tapSrc.first,
                                          tapSrc.second,
                                          node.id,
                                          port.portId,
                                          AiModelConnectionSettings(),
                                        )
                                      dropFeedbackMessage = res.exceptionOrNull()?.message
                                      pendingSourcePortTap = null
                                    }
                                  }
                                  .testTag("port_in_${node.id}_${port.portId}"),
                            )
                            IconButton(
                              onClick = {
                                val type =
                                  when (port.portId) {
                                    "ai_model" -> WorkflowNodeType.AI_MODEL
                                    "ai_memory" -> WorkflowNodeType.MEMORY
                                    else -> WorkflowNodeType.ACTION_HTTP
                                  }
                                val createdId =
                                  onQuickAddAgentAttachment(node.id, type, AiModelRole.PRIMARY)
                                if (createdId != null) pendingQuickAddedNodeId = createdId
                              },
                              modifier =
                                Modifier.align(Alignment.CenterEnd)
                                  .size(24.dp)
                                  .testTag("agent_quick_add_${node.id}_${port.portId}"),
                            ) {
                              Icon(Icons.Default.Add, contentDescription = "Add $dockLabel", modifier = Modifier.size(14.dp))
                            }
                          }
                        }
                      }
                    }
                  }
                }
              }

              // Interactive Input Port Handles (Left Edge)
              leftInPorts.forEachIndexed { idx, port ->
                val (_, yDp) = localPortOffsetDp(idx, PortDirection.INPUT, cardWidthFloat)
                val pColor = portHandleColor(port, lineColor, errorLineColor)
                val isHovered = hoveredInputTarget?.let { it.first.id == node.id && it.second.portId == port.portId } == true
                val isHoveredCompat =
                  isHovered && activeWireDrag?.let { drag ->
                    byId[drag.sourceNodeId]?.let { srcNode ->
                      WorkflowGraphValidator.arePortsCompatible(srcNode, drag.sourcePortId, node, port.portId).compatible
                    }
                  } == true
                val dotColor =
                  when {
                    isHovered && isHoveredCompat -> Color(0xFF22C55E)
                    isHovered -> errorLineColor
                    else -> pColor
                  }
                Box(
                  modifier =
                    Modifier.offset(x = 0.dp, y = (yDp - 8f).dp)
                      .size(16.dp)
                      .background(dotColor, CircleShape)
                      .border(2.dp, Color.White, CircleShape)
                      .clickable {
                        val tapSrc = pendingSourcePortTap
                        val reconId = reconnectingEdgeId
                        if (reconId != null) {
                          val oldEdge = editorState.connections.firstOrNull { it.id == reconId }
                          if (oldEdge != null) {
                            val res = onReconnectConnection(reconId, oldEdge.sourceId, oldEdge.effectiveSourcePort, node.id, port.portId)
                            dropFeedbackMessage = res.exceptionOrNull()?.message
                            reconnectingEdgeId = null
                          }
                        } else if (tapSrc != null) {
                          val res = onAddTypedConnection(tapSrc.first, tapSrc.second, node.id, port.portId, AiModelConnectionSettings())
                          dropFeedbackMessage = res.exceptionOrNull()?.message
                          pendingSourcePortTap = null
                        }
                      }
                      .testTag("port_in_${node.id}_${port.portId}"),
                )
              }

              // Interactive Output Port Handles (Right Edge — Drag or Tap to Wire)
              outPorts.forEachIndexed { idx, port ->
                val (xDp, yDp) = localPortOffsetDp(idx, PortDirection.OUTPUT, cardWidthFloat)
                val pColor = portHandleColor(port, lineColor, errorLineColor)
                Box(
                  modifier =
                    Modifier.offset(x = (xDp - 16f).dp, y = (yDp - 8f).dp)
                      .size(16.dp)
                      .background(pColor, CircleShape)
                      .border(2.dp, Color.White, CircleShape)
                      .clickable {
                        dropFeedbackMessage = null
                        pendingSourcePortTap = node.id to port.portId
                      }
                      .pointerInput(node.id, port.portId, zoomScale, panOffset) {
                        detectDragGestures(
                          onDragStart = {
                            dropFeedbackMessage = null
                            val startPt = screenPosForPort(node, port.portId, PortDirection.OUTPUT)
                            activeWireDrag = ActiveWireDrag(node.id, port.portId, startPt)
                          },
                          onDrag = { change, dragAmount ->
                            change.consume()
                            activeWireDrag =
                              activeWireDrag?.let { cur ->
                                cur.copy(currentScreenPos = cur.currentScreenPos + dragAmount)
                              }
                          },
                          onDragEnd = {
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
                          onDragCancel = {
                            activeWireDrag = null
                          },
                        )
                      }
                      .testTag("port_out_${node.id}_${port.portId}"),
                )
              }
            }
          }

          // Compact Canvas Minimap
          if (editorState.nodes.isNotEmpty()) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.align(Alignment.TopEnd).padding(12.dp).size(width = 116.dp, height = 74.dp),
            ) {
              val primaryC = MaterialTheme.colorScheme.primary
              val secondaryC = MaterialTheme.colorScheme.secondary
              Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                val maxX = (editorState.nodes.maxOfOrNull { it.posX + 190f } ?: 600f).coerceAtLeast(400f)
                val maxY = (editorState.nodes.maxOfOrNull { it.posY + 110f } ?: 320f).coerceAtLeast(240f)
                val sx = size.width / maxX
                val sy = size.height / maxY
                editorState.nodes.forEach { n ->
                  val isSel = n.id == editorState.selectedNodeId
                  drawRect(
                    color = if (isSel) secondaryC else primaryC.copy(alpha = 0.72f),
                    topLeft = Offset(n.posX * sx, n.posY * sy),
                    size = Size((140f * sx).coerceAtLeast(6f), (52f * sy).coerceAtLeast(4f)),
                  )
                }
              }
            }
          }

          // Selected Edge Floating Action Bar (Enable/Disable, Reorder, Overrides, Reconnect, Delete)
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

          // Zoom + Fit Controls
          Row(
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { zoomScale = (zoomScale - 0.15f).coerceIn(0.55f, 1.8f) }) {
                  Icon(Icons.Default.ZoomOut, contentDescription = "Zoom out")
                }
                Text("${(zoomScale * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall)
                IconButton(onClick = { zoomScale = (zoomScale + 0.15f).coerceIn(0.55f, 1.8f) }) {
                  Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in")
                }
              }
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
              modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
              Icon(Icons.Default.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("Fit")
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
                Surface(
                  color = node.type.accentColor().copy(alpha = 0.14f),
                  shape = MaterialTheme.shapes.small,
                  modifier = Modifier.size(40.dp),
                ) {
                  Icon(node.type.icon(), contentDescription = null, tint = node.type.accentColor(), modifier = Modifier.padding(8.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(node.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                  Text(
                    text = "${node.type.label}${if (node.endpointOrExpression.isNotBlank()) " • ${node.endpointOrExpression}" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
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

  if (showAiEditDialog && onAiEditWorkflow != null) {
    var instruction by remember { mutableStateOf("") }
    var editError by remember { mutableStateOf<String?>(null) }
    AlertDialog(
      onDismissRequest = { if (!isEditingWithAi) showAiEditDialog = false },
      title = { Text("Edit Workflow with AI") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            "Describe what nodes, conditions, transformations, or error guards to add or modify.",
            style = MaterialTheme.typography.bodySmall,
          )
          OutlinedTextField(
            value = instruction,
            onValueChange = { instruction = it },
            label = { Text("Modification instruction") },
            placeholder = { Text("Add a Slack notification after the AI step and attach an Error Handler") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth().testTag("editor_ai_edit_input"),
          )
          editError?.takeIf { it.isNotBlank() }?.let { errText ->
            Text(errText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            editError = null
            onAiEditWorkflow(instruction) { ok, msg ->
              if (ok) showAiEditDialog = false else editError = msg
            }
          },
          enabled = instruction.trim().isNotEmpty() && !isEditingWithAi,
          modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("editor_ai_edit_confirm_button"),
        ) {
          if (isEditingWithAi) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            Spacer(Modifier.width(6.dp))
            Text("Applying...")
          } else {
            Text("Apply AI Edit")
          }
        }
      },
      dismissButton = {
        TextButton(onClick = { showAiEditDialog = false }, enabled = !isEditingWithAi) { Text("Cancel") }
      },
    )
  }
}
