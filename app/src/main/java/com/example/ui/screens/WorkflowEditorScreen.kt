package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.AccountTree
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import com.example.domain.model.WorkflowStatus
import com.example.ui.components.StatusPill
import com.example.ui.components.accentColor
import com.example.ui.components.icon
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
  onUpdateNode: (WorkflowNode) -> Unit,
  onDeleteNode: (String) -> Unit,
  onAddConnection: (sourceId: String, targetId: String, branchLabel: String) -> Unit,
  onRemoveConnection: (String) -> Unit,
  onUndo: () -> Unit,
  onRedo: () -> Unit,
  onValidate: () -> Unit,
  onSaveDraft: () -> Unit,
  onToggleActivate: () -> Unit,
  onRunTestPreview: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showAddNodeSheet by remember { mutableStateOf(false) }
  var inspectedNode by remember { mutableStateOf<WorkflowNode?>(null) }
  var showDiscardDialog by remember { mutableStateOf(false) }
  var canvasMode by remember { mutableStateOf(false) }

  var panOffset by remember { mutableStateOf(Offset.Zero) }
  var zoomScale by remember { mutableFloatStateOf(1f) }

  fun attemptBack() {
    if (editorState.isDirty) showDiscardDialog = true else onBack()
  }

  BackHandler { attemptBack() }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      TopAppBar(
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
      Surface(tonalElevation = 3.dp, shadowElevation = 4.dp) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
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
            enabled = !editorState.isSaving,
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
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
        }
        TextButton(onClick = onToggleActivate, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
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
        Box(
          modifier =
            Modifier.fillMaxSize()
              .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                  zoomScale = (zoomScale * zoom).coerceIn(0.6f, 1.8f)
                  panOffset += pan
                }
              },
        ) {
          val lineColor = MaterialTheme.colorScheme.primary
          Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 48.dp.toPx() * zoomScale
            if (step > 8f) {
              var x = (panOffset.x % step)
              while (x < size.width) {
                drawLine(lineColor.copy(alpha = 0.08f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += step
              }
              var y = (panOffset.y % step)
              while (y < size.height) {
                drawLine(lineColor.copy(alpha = 0.08f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += step
              }
            }

            val byId = editorState.nodes.associateBy { it.id }
            editorState.connections.forEach { edge ->
              val src = byId[edge.sourceId] ?: return@forEach
              val dst = byId[edge.targetId] ?: return@forEach
              val p1 = Offset((src.posX + 90f) * zoomScale + panOffset.x, (src.posY + 40f) * zoomScale + panOffset.y)
              val p2 = Offset(dst.posX * zoomScale + panOffset.x, (dst.posY + 40f) * zoomScale + panOffset.y)
              val midX = (p1.x + p2.x) / 2f
              val path =
                Path().apply {
                  moveTo(p1.x, p1.y)
                  cubicTo(midX, p1.y, midX, p2.y, p2.x, p2.y)
                }
              drawPath(path, color = lineColor, style = Stroke(width = 3f * zoomScale, cap = StrokeCap.Round))
            }
          }

          editorState.nodes.forEach { node ->
            val selected = node.id == editorState.selectedNodeId
            Card(
              onClick = {
                onSelectNode(node.id)
                inspectedNode = node
              },
              modifier =
                Modifier.offset {
                    IntOffset(
                      (node.posX * zoomScale + panOffset.x).roundToInt(),
                      (node.posY * zoomScale + panOffset.y).roundToInt(),
                    )
                  }
                  .width(180.dp),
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

          OutlinedButton(
            onClick = {
              panOffset = Offset.Zero
              zoomScale = 1f
            },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).defaultMinSize(minHeight = 48.dp),
          ) {
            Icon(Icons.Default.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Fit")
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          item {
            OutlinedTextField(
              value = editorState.name,
              onValueChange = { onUpdateMetadata(it, editorState.description) },
              label = { Text("Workflow Name") },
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
            Text(
              text = "Pipeline Nodes (${editorState.nodes.size}) • Tap node to inspect or link",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
          }

          items(editorState.nodes, key = { it.id }) { node ->
            val selected = node.id == editorState.selectedNodeId
            val outgoingCount = editorState.connections.count { it.sourceId == node.id }
            Card(
              onClick = {
                onSelectNode(node.id)
                inspectedNode = node
              },
              modifier = Modifier.fillMaxWidth().testTag("editor_node_card_${node.id}"),
              colors =
                CardDefaults.cardColors(
                  containerColor =
                    if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                    else MaterialTheme.colorScheme.surface
                ),
              border =
                BorderStroke(
                  width = if (selected) 2.dp else 1.dp,
                  color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                ),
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
    )
  }

  inspectedNode?.let { current ->
    NodeInspectorSheet(
      node = editorState.nodes.firstOrNull { it.id == current.id } ?: current,
      allNodes = editorState.nodes,
      connections = editorState.connections,
      onDismiss = { inspectedNode = null },
      onSaveNode = onUpdateNode,
      onDeleteNode = onDeleteNode,
      onAddConnection = onAddConnection,
      onRemoveConnection = onRemoveConnection,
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
