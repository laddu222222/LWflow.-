package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.example.domain.model.AiModelConfig
import com.example.domain.model.NodeCatalogItem
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import com.example.domain.model.WorkflowStatus
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.StatusPill
import com.example.ui.components.accentColor
import com.example.ui.components.icon
import com.example.ui.components.isDarkSurfaceTheme
import com.example.ui.components.pillTone
import com.example.ui.viewmodel.WorkflowEditorState
import kotlin.math.roundToInt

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
  modifier: Modifier = Modifier,
) {
  var showAddNodeSheet by remember { mutableStateOf(false) }
  var inspectedNode by remember { mutableStateOf<WorkflowNode?>(null) }
  var showDiscardDialog by remember { mutableStateOf(false) }
  var showAiEditDialog by remember { mutableStateOf(false) }
  var canvasMode by remember { mutableStateOf(false) }

  var panOffset by remember { mutableStateOf(Offset.Zero) }
  var zoomScale by remember { mutableFloatStateOf(1f) }
  var activeDragNodeId by remember { mutableStateOf<String?>(null) }
  var activeDragDeltaPx by remember { mutableStateOf(Offset.Zero) }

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
            onClick = { canvasMode = false },
            label = { Text("Structured") },
            leadingIcon = { Icon(Icons.AutoMirrored.Filled.ViewList, contentDescription = null, modifier = Modifier.size(16.dp)) },
          )
          FilterChip(
            selected = canvasMode,
            onClick = { canvasMode = true },
            label = { Text("Canvas") },
            leadingIcon = { Icon(Icons.Default.AccountTree, contentDescription = null, modifier = Modifier.size(16.dp)) },
          )
          if (canvasMode) {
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
        val density = LocalDensity.current
        val cardWidthDp = 180.dp
        val portOffsetYDp = 36.dp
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

            val cardWidthPx = cardWidthDp.toPx()
            val portOffsetYPx = portOffsetYDp.toPx()
            val byId = editorState.nodes.associateBy { it.id }
            editorState.connections.forEach { edge ->
              val src = byId[edge.sourceId] ?: return@forEach
              val dst = byId[edge.targetId] ?: return@forEach
              val srcDrag = if (src.id == activeDragNodeId) activeDragDeltaPx else Offset.Zero
              val dstDrag = if (dst.id == activeDragNodeId) activeDragDeltaPx else Offset.Zero
              val p1 =
                Offset(
                  (src.posX.dp.toPx() + cardWidthPx) * zoomScale + panOffset.x + srcDrag.x,
                  (src.posY.dp.toPx() + portOffsetYPx) * zoomScale + panOffset.y + srcDrag.y,
                )
              val p2 =
                Offset(
                  dst.posX.dp.toPx() * zoomScale + panOffset.x + dstDrag.x,
                  (dst.posY.dp.toPx() + portOffsetYPx) * zoomScale + panOffset.y + dstDrag.y,
                )
              val midX = (p1.x + p2.x) / 2f
              val path =
                Path().apply {
                  moveTo(p1.x, p1.y)
                  cubicTo(midX, p1.y, midX, p2.y, p2.x, p2.y)
                }
              val edgeColor = if (edge.branchLabel.equals("error", ignoreCase = true)) errorLineColor else lineColor
              drawPath(path, color = edgeColor, style = Stroke(width = 3f * zoomScale, cap = StrokeCap.Round))
              drawCircle(color = edgeColor, radius = 4.5f * zoomScale, center = p1)
              drawCircle(color = edgeColor, radius = 4.5f * zoomScale, center = p2)
            }
          }

          editorState.nodes.forEach { node ->
            val selected = node.id == editorState.selectedNodeId
            val dragDelta = if (node.id == activeDragNodeId) activeDragDeltaPx else Offset.Zero
            val screenX = with(density) { node.posX.dp.toPx() } * zoomScale + panOffset.x + dragDelta.x
            val screenY = with(density) { node.posY.dp.toPx() } * zoomScale + panOffset.y + dragDelta.y
            Card(
              onClick = {
                onSelectNode(node.id)
                inspectedNode = node
              },
              modifier =
                Modifier.offset {
                    IntOffset(screenX.roundToInt(), screenY.roundToInt())
                  }
                  .graphicsLayer {
                    transformOrigin = TransformOrigin(0f, 0f)
                    scaleX = zoomScale
                    scaleY = zoomScale
                  }
                  .width(cardWidthDp)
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
                  },
              border =
                BorderStroke(
                  width = if (selected) 2.dp else 1.dp,
                  color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                ),
            ) {
              Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(node.type.icon(), contentDescription = null, tint = node.type.accentColor(), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                  Text(node.label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  Text(node.type.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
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
                val maxX = (editorState.nodes.maxOfOrNull { it.posX + 180f } ?: 600f).coerceAtLeast(400f)
                val maxY = (editorState.nodes.maxOfOrNull { it.posY + 90f } ?: 320f).coerceAtLeast(240f)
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
          modifier = Modifier.fillMaxSize(),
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
            val outgoingCount = editorState.connections.count { it.sourceId == node.id }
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
                StatusPill(label = "$outgoingCount out")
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
      )
    }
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
          if (!editError.isNullOrBlank()) {
            Text(editError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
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
