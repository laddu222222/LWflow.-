package com.example.ui.library.workflow

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.components.accentColor
import com.example.ui.components.icon
import com.example.ui.library.anatomy.LwflowSlotRow
import com.example.ui.library.buttons.LwflowButton
import com.example.ui.library.designsystem.LwflowSpacing
import com.example.ui.library.icons.LwflowIcon
import com.example.ui.library.icons.LwflowIconSize
import com.example.ui.library.icons.LwflowIcons
import com.example.ui.library.variants.LwflowSize
import com.example.ui.library.variants.LwflowVariant
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet

/**
 * Category 08 — Workflow Components
 * Reusable Workflow Node Card (Trigger, Action, AI Agent, Condition, Loop, Merge, Split),
 * Port Pill, Bezier Edge Preview, Zoom Toolbar, Mini-Map, Execution Control Bar, and Node Inspector Card.
 */

@Composable
fun LwflowWorkflowNodeCard(
  node: WorkflowNode,
  isSelected: Boolean = false,
  statusLabel: String? = null,
  statusTone: PillTone = PillTone.NEUTRAL,
  onClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val accent = node.type.accentColor()
  LwflowGlassCard(
    modifier = modifier.fillMaxWidth(),
    highlightBorder = isSelected,
    onClick = onClick,
  ) {
    Column(modifier = Modifier.padding(LwflowSpacing.md), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      LwflowSlotRow(
        leading = {
          Box(
            modifier =
              Modifier
                .size(36.dp)
                .clip(MaterialTheme.shapes.small)
                .background(accent.copy(alpha = 0.18f))
                .border(1.dp, accent.copy(alpha = 0.45f), MaterialTheme.shapes.small),
            contentAlignment = Alignment.Center,
          ) {
            LwflowIcon(icon = node.type.icon(), contentDescription = node.type.label, size = LwflowIconSize.MD, tint = accent)
          }
        },
        trailing = {
          if (!statusLabel.isNullOrBlank()) {
            StatusPill(statusLabel, statusTone)
          }
        },
      ) {
        Text(node.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(node.type.label, style = MaterialTheme.typography.labelSmall, color = accent)
      }
      if (node.configSummary.isNotBlank()) {
        Text(
          node.configSummary,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        if (!node.type.isTrigger) LwflowWorkflowPortChip(label = "in:main", isOutput = false)
        else Spacer(Modifier.width(1.dp))
        LwflowWorkflowPortChip(label = "out:main", isOutput = true)
      }
    }
  }
}

@Composable
fun LwflowWorkflowPortChip(
  label: String,
  isOutput: Boolean,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier =
      modifier
        .clip(MaterialTheme.shapes.extraSmall)
        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
        .padding(horizontal = 6.dp, vertical = 3.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    if (!isOutput) {
      Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(NeonCyan))
    }
    Text(label, style = MaterialTheme.typography.labelSmall)
    if (isOutput) {
      Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(NeonViolet))
    }
  }
}

@Composable
fun LwflowConnectionCurvePreview(
  accent: Color = NeonCyan,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier.fillMaxWidth().height(36.dp)) {
    val start = Offset(16f, size.height * 0.5f)
    val end = Offset(size.width - 16f, size.height * 0.5f)
    val path =
      Path().apply {
        moveTo(start.x, start.y)
        cubicTo(size.width * 0.4f, size.height * 0.1f, size.width * 0.6f, size.height * 0.9f, end.x, end.y)
      }
    drawPath(path, color = accent, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
    drawCircle(NeonViolet, radius = 5.dp.toPx(), center = start)
    drawCircle(accent, radius = 5.dp.toPx(), center = end)
  }
}

@Composable
fun LwflowCanvasZoomBar(
  zoomPercent: Int,
  onZoomOut: () -> Unit,
  onResetZoom: () -> Unit,
  onZoomIn: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      IconButton(onClick = onZoomOut, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
        LwflowIcon(icon = LwflowIcons.ZoomOut, contentDescription = "Zoom out")
      }
      Text(
        text = "${zoomPercent}%",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.clickable(onClick = onResetZoom).padding(horizontal = 8.dp),
      )
      IconButton(onClick = onZoomIn, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
        LwflowIcon(icon = LwflowIcons.ZoomIn, contentDescription = "Zoom in")
      }
    }
  }
}

@Composable
fun LwflowWorkflowMiniMap(
  nodes: List<WorkflowNode>,
  selectedNodeId: String?,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.size(width = 140.dp, height = 84.dp),
    shape = MaterialTheme.shapes.small,
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Canvas(modifier = Modifier.padding(8.dp)) {
      if (nodes.isEmpty()) return@Canvas
      val maxX = nodes.maxOf { it.posX }.coerceAtLeast(300f)
      val maxY = nodes.maxOf { it.posY }.coerceAtLeast(300f)
      nodes.forEach { n ->
        val nx = (n.posX / maxX).coerceIn(0.05f, 0.92f) * size.width
        val ny = (n.posY / maxY).coerceIn(0.08f, 0.9f) * size.height
        drawCircle(
          color = if (n.id == selectedNodeId) NeonCyan else NeonViolet,
          radius = if (n.id == selectedNodeId) 4.dp.toPx() else 2.5.dp.toPx(),
          center = Offset(nx, ny),
        )
      }
    }
  }
}

@Composable
fun LwflowWorkflowExecutionBar(
  isRunning: Boolean,
  isPaused: Boolean,
  onRunOrResume: () -> Unit,
  onPause: () -> Unit,
  onStop: () -> Unit,
  modifier: Modifier = Modifier,
) {
  LwflowGlassCard(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(LwflowSpacing.sm),
      horizontalArrangement = Arrangement.spacedBy(LwflowSpacing.sm),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      LwflowButton(
        label = if (isPaused) "Resume" else if (isRunning) "Running" else "Run",
        onClick = onRunOrResume,
        enabled = !isRunning || isPaused,
        isLoading = isRunning && !isPaused,
        leadingIcon = LwflowIcons.Play,
        size = LwflowSize.SM,
        modifier = Modifier.weight(1f),
      )
      LwflowButton(
        label = "Pause",
        onClick = onPause,
        enabled = isRunning && !isPaused,
        variant = LwflowVariant.OUTLINE,
        leadingIcon = LwflowIcons.Pause,
        size = LwflowSize.SM,
      )
      LwflowButton(
        label = "Stop",
        onClick = onStop,
        enabled = isRunning || isPaused,
        variant = LwflowVariant.DESTRUCTIVE,
        leadingIcon = LwflowIcons.Square,
        size = LwflowSize.SM,
      )
    }
  }
}
