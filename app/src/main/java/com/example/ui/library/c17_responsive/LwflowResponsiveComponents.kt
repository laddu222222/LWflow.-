package com.example.ui.library.responsive

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.library.designsystem.LwflowSpacing
import com.example.ui.library.layout.LwflowGrid

/**
 * Category 17 — Responsive & Mobile
 * WindowSizeClass computation, Safe Area & Navigation Bar wrapper, Keyboard-Avoiding Layout,
 * Adaptive Multi-Column Grid, Sticky Header Block, and 48dp Touch Target helper.
 */

enum class LwflowWindowSizeClass(val label: String, val recommendedColumns: Int) {
  COMPACT("Compact (Phone)", 1),
  MEDIUM("Medium (Foldable / Small Tablet)", 2),
  EXPANDED("Expanded (Tablet / Desktop)", 3),
}

fun classifyWidthDp(widthDp: Dp): LwflowWindowSizeClass =
  when {
    widthDp >= 840.dp -> LwflowWindowSizeClass.EXPANDED
    widthDp >= 600.dp -> LwflowWindowSizeClass.MEDIUM
    else -> LwflowWindowSizeClass.COMPACT
  }

fun Modifier.lwflowMinTouchTarget(): Modifier =
  this.defaultMinSize(minWidth = LwflowSpacing.minTouchTarget, minHeight = LwflowSpacing.minTouchTarget)

@Composable
fun LwflowSafeAreaBox(
  applyStatusBarPadding: Boolean = true,
  applyNavBarPadding: Boolean = true,
  avoidKeyboard: Boolean = true,
  maxContentWidth: Dp = 960.dp,
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.(LwflowWindowSizeClass) -> Unit,
) {
  var mod = modifier.fillMaxWidth()
  if (applyStatusBarPadding) mod = mod.statusBarsPadding()
  if (applyNavBarPadding) mod = mod.navigationBarsPadding()
  if (avoidKeyboard) mod = mod.imePadding()

  BoxWithConstraints(modifier = mod, contentAlignment = Alignment.TopCenter) {
    val sizeClass = classifyWidthDp(maxWidth)
    Box(modifier = Modifier.widthIn(max = maxContentWidth).fillMaxWidth()) {
      content(sizeClass)
    }
  }
}

@Composable
fun LwflowAdaptiveGrid(
  items: List<@Composable () -> Unit>,
  modifier: Modifier = Modifier,
  compactColumns: Int = 1,
  mediumColumns: Int = 2,
  expandedColumns: Int = 3,
) {
  BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
    val cols =
      when (classifyWidthDp(maxWidth)) {
        LwflowWindowSizeClass.COMPACT -> compactColumns
        LwflowWindowSizeClass.MEDIUM -> mediumColumns
        LwflowWindowSizeClass.EXPANDED -> expandedColumns
      }
    LwflowGrid(columns = cols, items = items)
  }
}

@Composable
fun LwflowStickySectionHeader(
  title: String,
  trailingText: String? = null,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
    tonalElevation = 4.dp,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = LwflowSpacing.lg, vertical = LwflowSpacing.sm),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
      if (!trailingText.isNullOrBlank()) {
        Text(trailingText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
  }
}

@Composable
fun LwflowKeyboardAvoidingForm(
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit,
) {
  Column(
    modifier = modifier.fillMaxWidth().imePadding(),
    verticalArrangement = Arrangement.spacedBy(LwflowSpacing.md),
    content = content,
  )
}
