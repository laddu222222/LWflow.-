package com.example.ui.library.layout

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.library.anatomy.LwflowAnatomyFrame
import com.example.ui.library.anatomy.LwflowSlotRow
import com.example.ui.library.designsystem.LwflowSpacing
import com.example.ui.library.icons.LwflowIcon
import com.example.ui.library.icons.LwflowIconSize
import com.example.ui.library.states.LwflowComponentState
import com.example.ui.library.states.lwflowStateRing
import com.example.ui.library.variants.LwflowVariant
import com.example.ui.library.variants.resolveLwflowVariantStyle

/**
 * Category 01 — Layout Components
 * Containers, sections, cards, panels, stacks, rows, columns, grids, dividers,
 * split layouts, responsive containers, and interactive resizable panels.
 */

@Composable
fun LwflowContainer(
  modifier: Modifier = Modifier,
  maxWidth: Dp = 920.dp,
  padding: PaddingValues = PaddingValues(LwflowSpacing.lg),
  content: @Composable BoxScope.() -> Unit,
) {
  Box(
    modifier = modifier.fillMaxWidth(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Box(
      modifier = Modifier.widthIn(max = maxWidth).fillMaxWidth().padding(padding),
      content = content,
    )
  }
}

@Composable
fun LwflowCard(
  modifier: Modifier = Modifier,
  variant: LwflowVariant = LwflowVariant.GLASS,
  state: LwflowComponentState = LwflowComponentState.DEFAULT,
  onClick: (() -> Unit)? = null,
  header: (@Composable () -> Unit)? = null,
  footer: (@Composable () -> Unit)? = null,
  contentPadding: PaddingValues = PaddingValues(LwflowSpacing.lg),
  content: @Composable ColumnScope.() -> Unit,
) {
  val style = resolveLwflowVariantStyle(variant, enabled = state != LwflowComponentState.DISABLED)
  val shape = MaterialTheme.shapes.large
  val cardMod =
    modifier
      .fillMaxWidth()
      .lwflowStateRing(state, shape)

  val inner: @Composable ColumnScope.() -> Unit = {
    Column(modifier = Modifier.fillMaxWidth().padding(contentPadding)) {
      LwflowAnatomyFrame(header = header, footer = footer, body = content)
    }
  }

  if (onClick != null && state != LwflowComponentState.DISABLED && state != LwflowComponentState.READ_ONLY) {
    Card(
      onClick = onClick,
      modifier = cardMod,
      shape = shape,
      colors = CardDefaults.cardColors(containerColor = style.containerColor, contentColor = style.contentColor),
      border = style.border,
      elevation = CardDefaults.cardElevation(defaultElevation = style.elevation),
      content = inner,
    )
  } else {
    Card(
      modifier = cardMod,
      shape = shape,
      colors = CardDefaults.cardColors(containerColor = style.containerColor, contentColor = style.contentColor),
      border = style.border,
      elevation = CardDefaults.cardElevation(defaultElevation = style.elevation),
      content = inner,
    )
  }
}

@Composable
fun LwflowSection(
  title: String,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  icon: ImageVector? = null,
  trailing: (@Composable RowScope.() -> Unit)? = null,
  variant: LwflowVariant = LwflowVariant.GLASS,
  content: @Composable ColumnScope.() -> Unit,
) {
  LwflowCard(
    modifier = modifier,
    variant = variant,
    header = {
      LwflowSlotRow(
        leading = icon?.let { ic ->
          {
            LwflowIcon(
              icon = ic,
              contentDescription = null,
              size = LwflowIconSize.MD,
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        },
        trailing = trailing,
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    },
    content = content,
  )
}

@Composable
fun LwflowPanel(
  modifier: Modifier = Modifier,
  variant: LwflowVariant = LwflowVariant.FROSTED_GLASS,
  padding: Dp = LwflowSpacing.md,
  content: @Composable ColumnScope.() -> Unit,
) {
  val style = resolveLwflowVariantStyle(variant)
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.medium,
    color = style.containerColor,
    contentColor = style.contentColor,
    border = style.border,
    tonalElevation = style.elevation,
  ) {
    Column(modifier = Modifier.padding(padding), content = content)
  }
}

@Composable
fun LwflowStack(
  modifier: Modifier = Modifier,
  alignment: Alignment = Alignment.Center,
  content: @Composable BoxScope.() -> Unit,
) {
  Box(modifier = modifier, contentAlignment = alignment, content = content)
}

@Composable
fun LwflowRow(
  modifier: Modifier = Modifier,
  spacing: Dp = LwflowSpacing.sm,
  verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
  horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(spacing),
  content: @Composable RowScope.() -> Unit,
) {
  Row(
    modifier = modifier,
    verticalAlignment = verticalAlignment,
    horizontalArrangement = horizontalArrangement,
    content = content,
  )
}

@Composable
fun LwflowColumn(
  modifier: Modifier = Modifier,
  spacing: Dp = LwflowSpacing.sm,
  horizontalAlignment: Alignment.Horizontal = Alignment.Start,
  content: @Composable ColumnScope.() -> Unit,
) {
  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(spacing),
    horizontalAlignment = horizontalAlignment,
    content = content,
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LwflowGrid(
  columns: Int = 2,
  modifier: Modifier = Modifier,
  horizontalSpacing: Dp = LwflowSpacing.md,
  verticalSpacing: Dp = LwflowSpacing.md,
  items: List<@Composable () -> Unit>,
) {
  val safeColumns = columns.coerceAtLeast(1)
  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(verticalSpacing)) {
    items.chunked(safeColumns).forEach { rowItems ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
      ) {
        rowItems.forEach { cell ->
          Box(modifier = Modifier.weight(1f)) { cell() }
        }
        repeat(safeColumns - rowItems.size) {
          Spacer(Modifier.weight(1f))
        }
      }
    }
  }
}

@Composable
fun LwflowDivider(
  label: String? = null,
  vertical: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
  when {
    vertical -> VerticalDivider(modifier = modifier.fillMaxHeight(), thickness = 1.dp, color = color)
    label.isNullOrBlank() -> HorizontalDivider(modifier = modifier.fillMaxWidth(), thickness = 1.dp, color = color)
    else ->
      Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LwflowSpacing.sm),
      ) {
        HorizontalDivider(modifier = Modifier.weight(1f), thickness = 1.dp, color = color)
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(modifier = Modifier.weight(1f), thickness = 1.dp, color = color)
      }
  }
}

/**
 * Responsive Split Layout: stacks vertically on Compact widths (<600dp) and displays side-by-side on Medium/Expanded widths.
 */
@Composable
fun LwflowSplitLayout(
  primary: @Composable () -> Unit,
  secondary: @Composable () -> Unit,
  modifier: Modifier = Modifier,
  primaryWeight: Float = 0.45f,
  breakpoint: Dp = 600.dp,
  spacing: Dp = LwflowSpacing.md,
) {
  BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
    if (maxWidth >= breakpoint) {
      val clamped = primaryWeight.coerceIn(0.25f, 0.75f)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing),
      ) {
        Box(modifier = Modifier.weight(clamped)) { primary() }
        Box(modifier = Modifier.weight(1f - clamped)) { secondary() }
      }
    } else {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing),
      ) {
        primary()
        secondary()
      }
    }
  }
}

/**
 * Interactive Resizable Split Panel with draggable handle and clamped ratio.
 */
@Composable
fun LwflowResizablePanel(
  leadingPane: @Composable BoxScope.() -> Unit,
  trailingPane: @Composable BoxScope.() -> Unit,
  modifier: Modifier = Modifier,
  initialRatio: Float = 0.5f,
  minRatio: Float = 0.25f,
  maxRatio: Float = 0.75f,
  height: Dp = 220.dp,
) {
  var ratio by remember { mutableFloatStateOf(initialRatio.coerceIn(minRatio, maxRatio)) }
  BoxWithConstraints(
    modifier = modifier.fillMaxWidth().height(height).clip(MaterialTheme.shapes.medium),
  ) {
    val totalPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
    Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
      Box(modifier = Modifier.weight(ratio).fillMaxHeight(), content = leadingPane)
      Box(
        modifier =
          Modifier
            .width(18.dp)
            .fillMaxHeight()
            .pointerInput(totalPx) {
              detectDragGestures { change, dragAmount ->
                change.consume()
                val deltaRatio = dragAmount.x / totalPx
                ratio = (ratio + deltaRatio).coerceIn(minRatio, maxRatio)
              }
            },
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier =
            Modifier
              .size(width = 4.dp, height = 44.dp)
              .clip(RoundedCornerShape(50))
              .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)),
        )
      }
      Box(modifier = Modifier.weight(1f - ratio).fillMaxHeight(), content = trailingPane)
    }
  }
}
