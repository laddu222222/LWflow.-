package com.example.ui.library.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.LwflowGlassCard
import com.example.ui.library.designsystem.LwflowSpacing
import com.example.ui.library.icons.LwflowIcon
import com.example.ui.library.icons.LwflowIconSize
import com.example.ui.library.icons.LwflowIcons
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSecondaryDark
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Category 12 — Charts & Visualization
 * Bar, Line, Area, Pie/Donut, Scatter, Radar, Funnel, Gauge, and Heatmap charts built natively
 * with Jetpack Compose Canvas, plus Legend, Filter Bar, Tooltip selection, and CSV export support.
 */

@Immutable
data class LwflowChartPoint(
  val label: String,
  val value: Float,
  val secondaryValue: Float = value * 0.6f,
  val color: Color = NeonViolet,
)

object LwflowChartColors {
  val palette = listOf(NeonViolet, ElectricBlue, NeonCyan, EmeraldSecondaryDark, Color(0xFFF59E0B), Color(0xFFEC4899))
}

@Composable
fun LwflowChartContainer(
  title: String,
  modifier: Modifier = Modifier,
  filterOptions: List<String> = emptyList(),
  selectedFilterIndex: Int = 0,
  onSelectFilter: ((Int) -> Unit)? = null,
  onExportCsv: (() -> Unit)? = null,
  content: @Composable () -> Unit,
) {
  LwflowGlassCard(modifier = modifier.fillMaxWidth()) {
    Column(modifier = Modifier.padding(LwflowSpacing.lg), verticalArrangement = Arrangement.spacedBy(LwflowSpacing.sm)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        if (onExportCsv != null) {
          TextButton(onClick = onExportCsv, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
            LwflowIcon(icon = LwflowIcons.Download, contentDescription = null, size = LwflowIconSize.SM)
            Spacer(Modifier.width(4.dp))
            Text("CSV")
          }
        }
      }
      if (filterOptions.isNotEmpty() && onSelectFilter != null) {
        Row(horizontalArrangement = Arrangement.spacedBy(LwflowSpacing.sm)) {
          filterOptions.forEachIndexed { idx, opt ->
            FilterChip(selected = idx == selectedFilterIndex, onClick = { onSelectFilter(idx) }, label = { Text(opt) })
          }
        }
      }
      content()
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LwflowChartLegend(
  points: List<LwflowChartPoint>,
  modifier: Modifier = Modifier,
) {
  FlowRow(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(LwflowSpacing.md),
    verticalArrangement = Arrangement.spacedBy(LwflowSpacing.xs),
  ) {
    points.forEachIndexed { idx, p ->
      val swatch = p.color
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(if (swatch == NeonViolet && idx > 0) LwflowChartColors.palette[idx % LwflowChartColors.palette.size] else swatch))
        Text("${p.label}: ${p.value.toInt()}", style = MaterialTheme.typography.labelSmall)
      }
    }
  }
}

@Composable
fun LwflowBarChart(
  points: List<LwflowChartPoint>,
  modifier: Modifier = Modifier,
  heightDp: Int = 150,
) {
  if (points.isEmpty()) return
  var selectedIndex by remember { mutableIntStateOf(-1) }
  val maxVal = points.maxOf { it.value }.coerceAtLeast(1f)
  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(LwflowSpacing.xs)) {
    if (selectedIndex in points.indices) {
      val pt = points[selectedIndex]
      Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)) {
        Text(
          "${pt.label}: ${pt.value.toInt()}",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
      }
    }
    Canvas(modifier = Modifier.fillMaxWidth().height(heightDp.dp)) {
      val slotWidth = size.width / points.size
      val barWidth = (slotWidth * 0.58f).coerceAtLeast(8f)
      points.forEachIndexed { idx, pt ->
        val ratio = (pt.value / maxVal).coerceIn(0f, 1f)
        val barH = size.height * ratio
        val x = idx * slotWidth + (slotWidth - barWidth) / 2f
        val y = size.height - barH
        drawRoundRect(
          brush = Brush.verticalGradient(listOf(NeonCyan, NeonViolet)),
          topLeft = Offset(x, y),
          size = Size(barWidth, barH),
          cornerRadius = CornerRadius(6f, 6f),
        )
      }
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
      points.forEachIndexed { idx, pt ->
        Text(
          text = pt.label,
          style = MaterialTheme.typography.labelSmall,
          modifier = Modifier.clickable { selectedIndex = idx },
        )
      }
    }
  }
}

@Composable
fun LwflowLineAreaChart(
  points: List<LwflowChartPoint>,
  fillArea: Boolean = true,
  modifier: Modifier = Modifier,
  heightDp: Int = 150,
) {
  if (points.size < 2) return
  val maxVal = points.maxOf { it.value }.coerceAtLeast(1f)
  Canvas(modifier = modifier.fillMaxWidth().height(heightDp.dp)) {
    val stepX = size.width / (points.size - 1)
    val path = Path()
    val areaPath = Path()
    points.forEachIndexed { idx, pt ->
      val x = idx * stepX
      val y = size.height - ((pt.value / maxVal).coerceIn(0f, 1f) * (size.height - 16f)) - 8f
      if (idx == 0) {
        path.moveTo(x, y)
        areaPath.moveTo(x, size.height)
        areaPath.lineTo(x, y)
      } else {
        path.lineTo(x, y)
        areaPath.lineTo(x, y)
      }
      drawCircle(color = NeonCyan, radius = 5.dp.toPx(), center = Offset(x, y))
    }
    if (fillArea) {
      areaPath.lineTo(size.width, size.height)
      areaPath.close()
      drawPath(
        path = areaPath,
        brush = Brush.verticalGradient(listOf(NeonViolet.copy(alpha = 0.35f), Color.Transparent)),
      )
    }
    drawPath(path = path, color = NeonViolet, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
  }
}

@Composable
fun LwflowPieOrDonutChart(
  points: List<LwflowChartPoint>,
  donut: Boolean = true,
  modifier: Modifier = Modifier,
) {
  val total = points.sumOf { it.value.toDouble() }.toFloat().coerceAtLeast(1f)
  Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(LwflowSpacing.sm)) {
    Canvas(modifier = Modifier.size(140.dp)) {
      var startAngle = -90f
      points.forEachIndexed { idx, pt ->
        val sweep = (pt.value / total) * 360f
        val color = LwflowChartColors.palette[idx % LwflowChartColors.palette.size]
        if (donut) {
          drawArc(
            color = color,
            startAngle = startAngle,
            sweepAngle = sweep,
            useCenter = false,
            style = Stroke(width = 24.dp.toPx()),
          )
        } else {
          drawArc(color = color, startAngle = startAngle, sweepAngle = sweep, useCenter = true)
        }
        startAngle += sweep
      }
    }
    LwflowChartLegend(points = points)
  }
}

@Composable
fun LwflowScatterChart(
  points: List<LwflowChartPoint>,
  modifier: Modifier = Modifier,
) {
  if (points.isEmpty()) return
  val maxV = points.maxOf { maxOf(it.value, it.secondaryValue) }.coerceAtLeast(1f)
  Canvas(modifier = modifier.fillMaxWidth().height(130.dp)) {
    points.forEachIndexed { idx, pt ->
      val x = ((idx + 1f) / (points.size + 1f)) * size.width
      val y = size.height - ((pt.value / maxV).coerceIn(0f, 1f) * (size.height - 20f)) - 10f
      val r = (6f + (pt.secondaryValue / maxV) * 8f).dp.toPx()
      drawCircle(color = LwflowChartColors.palette[idx % LwflowChartColors.palette.size].copy(alpha = 0.85f), radius = r, center = Offset(x, y))
    }
  }
}

@Composable
fun LwflowRadarChart(
  points: List<LwflowChartPoint>,
  modifier: Modifier = Modifier,
) {
  if (points.size < 3) return
  val maxV = points.maxOf { it.value }.coerceAtLeast(1f)
  Canvas(modifier = modifier.fillMaxWidth().height(160.dp)) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val radius = (minOf(size.width, size.height) / 2f) * 0.8f
    val count = points.size
    val outlinePath = Path()
    points.forEachIndexed { idx, pt ->
      val angle = -PI / 2.0 + (2.0 * PI * idx / count)
      val r = radius * (pt.value / maxV).coerceIn(0.15f, 1f)
      val x = cx + (cos(angle) * r).toFloat()
      val y = cy + (sin(angle) * r).toFloat()
      if (idx == 0) outlinePath.moveTo(x, y) else outlinePath.lineTo(x, y)
      drawLine(Color.White.copy(alpha = 0.16f), Offset(cx, cy), Offset(cx + (cos(angle) * radius).toFloat(), cy + (sin(angle) * radius).toFloat()))
    }
    outlinePath.close()
    drawPath(outlinePath, color = NeonViolet.copy(alpha = 0.35f))
    drawPath(outlinePath, color = NeonCyan, style = Stroke(width = 2.dp.toPx()))
  }
}

@Composable
fun LwflowFunnelChart(
  stages: List<LwflowChartPoint>,
  modifier: Modifier = Modifier,
) {
  val maxV = stages.maxOfOrNull { it.value }?.coerceAtLeast(1f) ?: 1f
  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
    stages.forEachIndexed { idx, st ->
      val fraction = (st.value / maxV).coerceIn(0.25f, 1f)
      Surface(
        modifier = Modifier.fillMaxWidth(fraction).height(34.dp),
        color = LwflowChartColors.palette[idx % LwflowChartColors.palette.size].copy(alpha = 0.85f),
        shape = MaterialTheme.shapes.small,
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text("${st.label}: ${st.value.toInt()}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color.White)
        }
      }
    }
  }
}

@Composable
fun LwflowGaugeChart(
  value: Float,
  maxValue: Float = 100f,
  label: String,
  modifier: Modifier = Modifier,
) {
  val fraction = (value / maxValue.coerceAtLeast(1f)).coerceIn(0f, 1f)
  Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(130.dp)) {
      Canvas(modifier = Modifier.size(120.dp)) {
        drawArc(
          color = Color.White.copy(alpha = 0.14f),
          startAngle = 150f,
          sweepAngle = 240f,
          useCenter = false,
          style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round),
        )
        drawArc(
          brush = Brush.horizontalGradient(listOf(NeonViolet, NeonCyan)),
          startAngle = 150f,
          sweepAngle = 240f * fraction,
          useCenter = false,
          style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round),
        )
      }
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("${(fraction * 100).toInt()}%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
  }
}

@Composable
fun LwflowHeatmap(
  matrix: List<List<Float>>,
  modifier: Modifier = Modifier,
) {
  val maxV = matrix.flatten().maxOrNull()?.coerceAtLeast(1f) ?: 1f
  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
    matrix.forEach { row ->
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        row.forEach { cell ->
          val alpha = (cell / maxV).coerceIn(0.12f, 1f)
          Box(
            modifier =
              Modifier
                .weight(1f)
                .height(22.dp)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(NeonViolet.copy(alpha = alpha)),
          )
        }
      }
    }
  }
}
