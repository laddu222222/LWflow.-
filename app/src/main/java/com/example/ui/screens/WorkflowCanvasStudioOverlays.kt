package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.engine.AiErrorDiagnosis
import com.example.domain.engine.WorkflowExplanation
import com.example.domain.engine.WorkflowOptimizationReport
import com.example.domain.model.AiModelConfig
import com.example.domain.model.SecretSanitizer
import com.example.domain.model.WorkflowNode
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.JsonCodeBlock
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.CanvasNodeRuntimeStatus
import com.example.ui.viewmodel.NodeExecutionDebugSnapshot
import com.example.ui.viewmodel.PendingAiWorkflowEdit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

fun computeFocalZoomTransform(
  currentZoom: Float,
  zoomChange: Float,
  currentPan: Offset,
  panDelta: Offset,
  centroid: Offset,
  minZoom: Float = 0.45f,
  maxZoom: Float = 2.0f,
): Pair<Float, Offset> {
  val safeCurrent = currentZoom.coerceIn(minZoom, maxZoom)
  val nextZoom = (safeCurrent * zoomChange).coerceIn(minZoom, maxZoom)
  val zoomRatio = nextZoom / safeCurrent
  val worldOriginUnderCentroidX = centroid.x - currentPan.x
  val worldOriginUnderCentroidY = centroid.y - currentPan.y
  val nextPanX = centroid.x + panDelta.x - worldOriginUnderCentroidX * zoomRatio
  val nextPanY = centroid.y + panDelta.y - worldOriginUnderCentroidY * zoomRatio
  return nextZoom to Offset(nextPanX, nextPanY)
}

fun computeMinimapPanOffset(
  tapNormalized: Offset,
  worldMaxX: Float,
  worldMaxY: Float,
  viewportWidthPx: Float,
  viewportHeightPx: Float,
  densityPxPerDp: Float,
  zoomScale: Float,
): Offset {
  val normX = tapNormalized.x.coerceIn(0f, 1f)
  val normY = tapNormalized.y.coerceIn(0f, 1f)
  val targetWorldX = normX * worldMaxX * densityPxPerDp
  val targetWorldY = normY * worldMaxY * densityPxPerDp
  val panX = viewportWidthPx / 2f - targetWorldX * zoomScale
  val panY = viewportHeightPx / 2f - targetWorldY * zoomScale
  return Offset(panX, panY)
}

fun computeMarqueeSelectedNodeIds(
  nodes: List<WorkflowNode>,
  dragStartPx: Offset,
  dragEndPx: Offset,
  panOffset: Offset,
  zoomScale: Float,
  densityPxPerDp: Float,
  cardWidthDp: Float = 192f,
  cardHeightDp: Float = 104f,
): Set<String> {
  val minX = min(dragStartPx.x, dragEndPx.x)
  val maxX = max(dragStartPx.x, dragEndPx.x)
  val minY = min(dragStartPx.y, dragEndPx.y)
  val maxY = max(dragStartPx.y, dragEndPx.y)
  return nodes
    .filter { node ->
      val left = node.posX * densityPxPerDp * zoomScale + panOffset.x
      val top = node.posY * densityPxPerDp * zoomScale + panOffset.y
      val right = left + cardWidthDp * densityPxPerDp * zoomScale
      val bottom = top + cardHeightDp * densityPxPerDp * zoomScale
      right >= minX && left <= maxX && bottom >= minY && top <= maxY
    }
    .map { it.id }
    .toSet()
}

fun formatCanvasTimestamp(epochMs: Long?): String {
  if (epochMs == null || epochMs <= 0L) return "—"
  val fmt = SimpleDateFormat("HH:mm:ss", Locale.US)
  return fmt.format(Date(epochMs))
}

@Composable
fun CanvasRuntimeBadge(
  snapshot: NodeExecutionDebugSnapshot?,
  nodeEnabled: Boolean,
  modifier: Modifier = Modifier,
) {
  val status =
    when {
      !nodeEnabled -> CanvasNodeRuntimeStatus.DISABLED
      snapshot != null -> snapshot.status
      else -> return
    }
  if (status == CanvasNodeRuntimeStatus.IDLE) return
  val tone =
    when (status) {
      CanvasNodeRuntimeStatus.SUCCEEDED -> PillTone.SUCCESS
      CanvasNodeRuntimeStatus.FAILED -> PillTone.ERROR
      CanvasNodeRuntimeStatus.RUNNING, CanvasNodeRuntimeStatus.WAITING -> PillTone.PRIMARY
      CanvasNodeRuntimeStatus.APPROVAL_REQUIRED,
      CanvasNodeRuntimeStatus.DISABLED,
      CanvasNodeRuntimeStatus.SKIPPED,
      CanvasNodeRuntimeStatus.CANCELLED -> PillTone.WARNING
      CanvasNodeRuntimeStatus.IDLE -> PillTone.NEUTRAL
    }
  val label =
    if (status == CanvasNodeRuntimeStatus.SUCCEEDED && (snapshot?.durationMs ?: 0L) > 0L) {
      "${status.label} ${snapshot?.durationMs}ms"
    } else {
      status.label
    }
  StatusPill(label = label, tone = tone, modifier = modifier)
}

@Composable
fun InteractiveCanvasMinimap(
  nodes: List<WorkflowNode>,
  selectedNodeIds: Set<String>,
  selectedNodeId: String?,
  panOffset: Offset,
  zoomScale: Float,
  viewportWidthPx: Float,
  viewportHeightPx: Float,
  densityPxPerDp: Float,
  onNavigatePanOffset: (Offset) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (nodes.isEmpty()) return
  val worldMaxX = (nodes.maxOfOrNull { it.posX + 210f } ?: 640f).coerceAtLeast(480f)
  val worldMaxY = (nodes.maxOfOrNull { it.posY + 130f } ?: 360f).coerceAtLeast(320f)
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    shadowElevation = 4.dp,
    modifier = modifier.size(width = 132.dp, height = 84.dp).testTag("canvas_interactive_minimap"),
  ) {
    val primaryC = MaterialTheme.colorScheme.primary
    val secondaryC = MaterialTheme.colorScheme.secondary
    val viewportC = MaterialTheme.colorScheme.tertiary
    Canvas(
      modifier =
        Modifier.fillMaxSize()
          .padding(8.dp)
          .pointerInput(worldMaxX, worldMaxY, viewportWidthPx, viewportHeightPx, zoomScale) {
            detectTapGestures { offset ->
              val norm = Offset(offset.x / size.width.coerceAtLeast(1), offset.y / size.height.coerceAtLeast(1))
              onNavigatePanOffset(
                computeMinimapPanOffset(
                  tapNormalized = norm,
                  worldMaxX = worldMaxX,
                  worldMaxY = worldMaxY,
                  viewportWidthPx = viewportWidthPx,
                  viewportHeightPx = viewportHeightPx,
                  densityPxPerDp = densityPxPerDp,
                  zoomScale = zoomScale,
                )
              )
            }
          }
          .pointerInput(worldMaxX, worldMaxY, viewportWidthPx, viewportHeightPx, zoomScale) {
            detectDragGestures { change, _ ->
              change.consume()
              val norm =
                Offset(
                  change.position.x / size.width.coerceAtLeast(1),
                  change.position.y / size.height.coerceAtLeast(1),
                )
              onNavigatePanOffset(
                computeMinimapPanOffset(
                  tapNormalized = norm,
                  worldMaxX = worldMaxX,
                  worldMaxY = worldMaxY,
                  viewportWidthPx = viewportWidthPx,
                  viewportHeightPx = viewportHeightPx,
                  densityPxPerDp = densityPxPerDp,
                  zoomScale = zoomScale,
                )
              )
            }
          },
    ) {
      val sx = size.width / worldMaxX
      val sy = size.height / worldMaxY
      nodes.forEach { n ->
        val isSel = n.id in selectedNodeIds || n.id == selectedNodeId
        drawRect(
          color = if (isSel) secondaryC else primaryC.copy(alpha = 0.72f),
          topLeft = Offset((n.posX * sx).coerceIn(0f, size.width - 4f), (n.posY * sy).coerceIn(0f, size.height - 4f)),
          size = Size((160f * sx).coerceAtLeast(6f), (58f * sy).coerceAtLeast(4f)),
        )
      }
      if (viewportWidthPx > 0f && viewportHeightPx > 0f && densityPxPerDp > 0f) {
        val visibleWorldLeftDp = (-panOffset.x / zoomScale) / densityPxPerDp
        val visibleWorldTopDp = (-panOffset.y / zoomScale) / densityPxPerDp
        val visibleWorldWDp = (viewportWidthPx / zoomScale) / densityPxPerDp
        val visibleWorldHDp = (viewportHeightPx / zoomScale) / densityPxPerDp
        drawRect(
          color = viewportC,
          topLeft = Offset((visibleWorldLeftDp * sx).coerceIn(0f, size.width), (visibleWorldTopDp * sy).coerceIn(0f, size.height)),
          size = Size((visibleWorldWDp * sx).coerceIn(8f, size.width), (visibleWorldHDp * sy).coerceIn(8f, size.height)),
          style = Stroke(width = 1.6f),
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BuildWithAiStudioSheet(
  workflowName: String,
  aiModels: List<AiModelConfig>,
  isBusy: Boolean,
  explanation: WorkflowExplanation?,
  optimization: WorkflowOptimizationReport?,
  onDismiss: () -> Unit,
  onRunAiEdit: (instruction: String, modelName: String, previewDiffFirst: Boolean, onDone: (Boolean, String) -> Unit) -> Unit,
  onExplainWorkflow: () -> Unit,
  onClearExplanation: () -> Unit,
  onOptimizeWorkflow: () -> Unit,
  onClearOptimization: () -> Unit,
) {
  var selectedTab by remember { mutableIntStateOf(0) }
  var instruction by remember { mutableStateOf("") }
  var requireDiffPreview by remember { mutableStateOf(true) }
  var selectedModelName by remember {
    mutableStateOf(aiModels.firstOrNull { it.isDefault }?.modelName ?: aiModels.firstOrNull()?.modelName ?: "Auto (Workspace Default)")
  }
  var statusError by remember { mutableStateOf<String?>(null) }

  val quickTemplates =
    remember {
      listOf(
        "Add Slack alert on failure" to "Add an Error Handler connected to a Slack alert node if any step fails.",
        "Add AI Triage Agent + Fallback" to "Add an AI Agent node with a primary AI Model and fallback AI Model plus Memory.",
        "Add Approval Gate" to "Insert a Human Approval node before any side-effect HTTP or integration node.",
        "Transform + Webhook Pipeline" to "Normalize incoming trigger payload with a Data Transform node then POST to an HTTP webhook.",
      )
    }

  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = { if (!isBusy) onDismiss() },
    sheetState = sheetState,
    contentWindowInsets = { androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0) },
  ) {
    com.example.ui.components.ImeFirstBackHandler()
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .navigationBarsPadding()
          .imePadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Column {
            Text("Build with AI Studio", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(workflowName.ifBlank { "Active Workflow" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
        IconButton(onClick = { if (!isBusy) onDismiss() }) {
          Icon(Icons.Default.Close, contentDescription = "Close AI Studio")
        }
      }

      TabRow(selectedTabIndex = selectedTab) {
        Tab(
          selected = selectedTab == 0,
          onClick = { selectedTab = 0 },
          text = { Text("Build & Edit") },
          modifier = Modifier.testTag("ai_studio_tab_build"),
        )
        Tab(
          selected = selectedTab == 1,
          onClick = { selectedTab = 1 },
          text = { Text("Explain") },
          modifier = Modifier.testTag("ai_studio_tab_explain"),
        )
        Tab(
          selected = selectedTab == 2,
          onClick = { selectedTab = 2 },
          text = { Text("Optimize") },
          modifier = Modifier.testTag("ai_studio_tab_optimize"),
        )
      }

      when (selectedTab) {
        0 -> {
          Text("Model Selection", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
          val modelOptions =
            remember(aiModels) {
              listOf("Auto (Workspace Default)") + aiModels.map { it.modelName }.distinct()
            }
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(modelOptions) { modelOpt ->
              FilterChip(
                selected = selectedModelName == modelOpt,
                onClick = { selectedModelName = modelOpt },
                label = { Text(modelOpt, maxLines = 1, overflow = TextOverflow.Ellipsis) },
              )
            }
          }

          Text("Quick Workflow Templates", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            quickTemplates.forEach { (chipLabel, promptText) ->
              FilterChip(
                selected = instruction == promptText,
                onClick = { instruction = promptText },
                label = { Text(chipLabel) },
              )
            }
          }

          OutlinedTextField(
            value = instruction,
            onValueChange = { instruction = it },
            label = { Text("Describe nodes, AI agents, branches, or fixes") },
            placeholder = { Text("e.g. Connect a fallback AI model and Slack error notification") },
            minLines = 3,
            maxLines = 6,
            modifier = Modifier.fillMaxWidth().testTag("ai_studio_prompt_input"),
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Plan & Diff Approval Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
              Text("Preview added, modified, and removed nodes before applying to canvas.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
              checked = requireDiffPreview,
              onCheckedChange = { requireDiffPreview = it },
              modifier = Modifier.testTag("ai_studio_diff_mode_switch"),
            )
          }

          statusError?.takeIf { it.isNotBlank() }?.let { message ->
            ErrorStateCard(message = message)
          }

          Button(
            onClick = {
              statusError = null
              val chosen = if (selectedModelName.startsWith("Auto")) "" else selectedModelName
              onRunAiEdit(instruction, chosen, requireDiffPreview) { ok, msg ->
                if (ok) onDismiss() else statusError = msg
              }
            },
            enabled = instruction.trim().isNotEmpty() && !isBusy,
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("ai_studio_generate_button"),
          ) {
            if (isBusy) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
              Spacer(Modifier.width(8.dp))
              Text("Generating Plan...")
            } else {
              Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(if (requireDiffPreview) "Preview AI Workflow Plan" else "Generate & Apply")
            }
          }
        }

        1 -> {
          Button(
            onClick = onExplainWorkflow,
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("ai_studio_explain_button"),
          ) {
            Icon(Icons.Default.Psychology, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Explain Current Workflow")
          }
          if (explanation != null) {
            LwflowGlassCard(modifier = Modifier.fillMaxWidth().testTag("ai_explanation_card")) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  StatusPill(
                    label = if (explanation.isAiGenerated) "AI: ${explanation.modelUsed}" else "Graph Analysis",
                    tone = PillTone.PRIMARY,
                  )
                  TextButton(onClick = onClearExplanation) { Text("Clear") }
                }
                Text(explanation.summary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                if (explanation.stepByStep.isNotEmpty()) {
                  Text("Execution Flow", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                  explanation.stepByStep.forEachIndexed { i, step ->
                    Text("${i + 1}. $step", style = MaterialTheme.typography.bodySmall)
                  }
                }
                if (explanation.risks.isNotEmpty()) {
                  Text("Observed Risks", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                  explanation.risks.forEach { risk ->
                    Text("• $risk", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                  }
                }
              }
            }
          }
        }

        else -> {
          Button(
            onClick = onOptimizeWorkflow,
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("ai_studio_optimize_button"),
          ) {
            Icon(Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Analyze & Optimize Workflow")
          }
          if (optimization != null) {
            LwflowGlassCard(modifier = Modifier.fillMaxWidth().testTag("ai_optimization_card")) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  StatusPill(
                    label = if (optimization.isAiGenerated) "AI: ${optimization.modelUsed}" else "Static Optimizer",
                    tone = PillTone.VIOLET,
                  )
                  TextButton(onClick = onClearOptimization) { Text("Clear") }
                }
                Text(optimization.summary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                optimization.suggestions.forEach { sug ->
                  Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                      Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(label = sug.priority.uppercase(), tone = if (sug.priority.equals("high", true)) PillTone.WARNING else PillTone.NEUTRAL)
                        Text(sug.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                      }
                      Text(sug.rationale, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                  }
                }
              }
            }
          }
        }
      }

      Spacer(Modifier.height(16.dp))
    }
  }
}

@Composable
fun AiWorkflowDiffApprovalDialog(
  pending: PendingAiWorkflowEdit,
  onApprove: () -> Unit,
  onDiscard: () -> Unit,
) {
  val diff = pending.result.diff
  AlertDialog(
    onDismissRequest = onDiscard,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text("Approve AI Workflow Plan", fontWeight = FontWeight.Bold)
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(pending.result.summary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        Text("Model: ${pending.result.modelUsed}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
          StatusPill(label = "+${diff.addedNodes.size} Added", tone = PillTone.SUCCESS)
          StatusPill(label = "~${diff.modifiedNodes.size} Modified", tone = PillTone.PRIMARY)
          StatusPill(label = "-${diff.removedNodes.size} Removed", tone = if (diff.removedNodes.isNotEmpty()) PillTone.ERROR else PillTone.NEUTRAL)
          StatusPill(label = "+${diff.addedConnectionCount}/-${diff.removedConnectionCount} Edges", tone = PillTone.NEUTRAL)
        }

        if (diff.addedNodes.isNotEmpty()) {
          Text("Nodes to Add:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
          diff.addedNodes.forEach { n ->
            Text("• + ${n.label} (${n.type.label})", style = MaterialTheme.typography.bodySmall)
          }
        }
        if (diff.modifiedNodes.isNotEmpty()) {
          Text("Nodes to Update:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
          diff.modifiedNodes.forEach { n ->
            Text("• ~ ${n.label}", style = MaterialTheme.typography.bodySmall)
          }
        }
        if (diff.removedNodes.isNotEmpty()) {
          Text("Nodes to Remove:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
          diff.removedNodes.forEach { n ->
            Text("• - ${n.label} (${n.type.label})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
          }
        }
        if (!pending.result.validation.passed) {
          ErrorStateCard(
            message = pending.result.validation.issues.firstOrNull()?.message ?: "Proposed plan has validation warnings",
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onApprove,
        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ai_diff_approve_button"),
      ) {
        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("Approve & Apply")
      }
    },
    dismissButton = {
      OutlinedButton(
        onClick = onDiscard,
        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ai_diff_discard_button"),
      ) {
        Text("Discard")
      }
    },
  )
}

@Composable
fun AiNodeDiagnosisPatchDialog(
  diagnosis: AiErrorDiagnosis,
  onApplyPatch: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Default.Build, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text("AI Node Error Diagnosis", fontWeight = FontWeight.Bold)
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        StatusPill(label = diagnosis.errorCategory, tone = PillTone.WARNING)
        Text(diagnosis.plainLanguageSummary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        Text("Root Cause: ${diagnosis.likelyRootCause}", style = MaterialTheme.typography.bodySmall)
        Text("Recommended Fix: ${diagnosis.recommendedFix}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        if (diagnosis.proposedNodePatchSummary.isNotBlank()) {
          Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {
            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text("Proposed Node Patch", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
              Text(diagnosis.proposedNodePatchSummary, style = MaterialTheme.typography.bodySmall)
              diagnosis.suggestedEndpoint?.takeIf { it.isNotBlank() }?.let {
                Text("Endpoint: $it", style = MaterialTheme.typography.labelSmall)
              }
              diagnosis.suggestedConfigSummary?.takeIf { it.isNotBlank() }?.let {
                Text("Config: $it", style = MaterialTheme.typography.labelSmall)
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onApplyPatch,
        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ai_diagnosis_apply_patch_button"),
      ) {
        Text("Apply Fix Patch")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    },
  )
}

@Composable
fun WorkflowImportExportDialog(
  initialTab: Int,
  exportedJson: String,
  onImportJson: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var tab by remember(initialTab) { mutableIntStateOf(initialTab) }
  var importText by remember { mutableStateOf("") }
  val clipboard = LocalClipboardManager.current

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Workflow JSON Import / Export", fontWeight = FontWeight.Bold) },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        TabRow(selectedTabIndex = tab) {
          Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Export") })
          Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Import") })
        }
        if (tab == 0) {
          StatusPill(label = "Schema v2 • Secrets Redacted", tone = PillTone.SUCCESS)
          JsonCodeBlock(
            title = "EXPORTED WORKFLOW JSON",
            code = exportedJson,
            onCopied = {},
          )
          OutlinedButton(
            onClick = { clipboard.setText(AnnotatedString(exportedJson)) },
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("export_copy_json_button"),
          ) {
            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Copy Redacted JSON")
          }
        } else {
          Text("Paste an exported LWflow workflow JSON document. It will be validated, migrated to schema v2, stripped of secrets, and imported as a Draft.", style = MaterialTheme.typography.bodySmall)
          OutlinedTextField(
            value = importText,
            onValueChange = { importText = it },
            label = { Text("Workflow JSON") },
            minLines = 5,
            maxLines = 10,
            modifier = Modifier.fillMaxWidth().testTag("import_workflow_json_input"),
          )
        }
      }
    },
    confirmButton = {
      if (tab == 1) {
        Button(
          onClick = {
            onImportJson(importText)
            onDismiss()
          },
          enabled = importText.trim().isNotEmpty(),
          modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("import_workflow_confirm_button"),
        ) {
          Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Import Draft")
        }
      } else {
        Button(onClick = onDismiss, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
          Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Done")
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NodeExecutionDebugCard(
  node: WorkflowNode,
  snapshot: NodeExecutionDebugSnapshot?,
  isDiagnosingWithAi: Boolean,
  onRetryFailedNode: () -> Unit,
  onDiagnoseWithAi: () -> Unit,
  modifier: Modifier = Modifier,
) {
  LwflowGlassCard(modifier = modifier.fillMaxWidth().testTag("inspector_execution_debug_card")) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Execution Debug Snapshot", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        CanvasRuntimeBadge(snapshot = snapshot, nodeEnabled = node.enabled)
      }

      if (snapshot == null) {
        Text(
          "Run a workflow test or single-node test to inspect step timestamps, model/provider trace, and redacted I/O payloads.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          StatusPill(label = "Start: ${formatCanvasTimestamp(snapshot.startedAtEpochMs)}", tone = PillTone.NEUTRAL)
          StatusPill(label = "End: ${formatCanvasTimestamp(snapshot.finishedAtEpochMs)}", tone = PillTone.NEUTRAL)
          StatusPill(label = "Duration: ${snapshot.durationMs}ms", tone = PillTone.NEUTRAL)
          if (snapshot.retryCount > 0) {
            StatusPill(label = "Retries: ${snapshot.retryCount}", tone = PillTone.WARNING)
          }
          snapshot.modelUsed?.takeIf { it.isNotBlank() }?.let {
            StatusPill(label = "Model: $it", tone = PillTone.VIOLET)
          }
          snapshot.providerUsed?.takeIf { it.isNotBlank() }?.let {
            StatusPill(label = "Provider: $it", tone = PillTone.PRIMARY)
          }
          snapshot.approvalStatus?.takeIf { it.isNotBlank() }?.let {
            StatusPill(label = "Approval: $it", tone = PillTone.WARNING)
          }
        }

        if (snapshot.inputPreview.isNotBlank() && snapshot.inputPreview != "{}") {
          JsonCodeBlock(
            title = "REDACTED INPUT PAYLOAD",
            code = SecretSanitizer.sanitizeText(snapshot.inputPreview),
            onCopied = {},
          )
        }
        if (snapshot.outputPreview.isNotBlank()) {
          JsonCodeBlock(
            title = "REDACTED OUTPUT PAYLOAD",
            code = SecretSanitizer.sanitizeText(snapshot.outputPreview),
            onCopied = {},
          )
        }
        if (snapshot.toolTrace.isNotEmpty()) {
          Text("Tool & Agent Trace", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
          snapshot.toolTrace.forEach { entry ->
            Text("• ${SecretSanitizer.sanitizeText(entry)}", style = MaterialTheme.typography.bodySmall)
          }
        }
        if (!snapshot.errorMessage.isNullOrBlank()) {
          ErrorStateCard(message = SecretSanitizer.sanitizeText(snapshot.errorMessage))
        }

        if (snapshot.status == CanvasNodeRuntimeStatus.FAILED || !snapshot.errorMessage.isNullOrBlank() || node.lastTestError.isNotBlank()) {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(
              onClick = onRetryFailedNode,
              modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("inspector_retry_failed_node_button"),
            ) {
              Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Retry Node")
            }
            Button(
              onClick = onDiagnoseWithAi,
              enabled = !isDiagnosingWithAi,
              colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
              modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("inspector_diagnose_ai_button"),
            ) {
              if (isDiagnosingWithAi) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onSecondary)
                Spacer(Modifier.width(6.dp))
                Text("Diagnosing...")
              } else {
                Icon(Icons.Default.WarningAmber, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Diagnose with AI")
              }
            }
          }
        }
      }
    }
  }
}
