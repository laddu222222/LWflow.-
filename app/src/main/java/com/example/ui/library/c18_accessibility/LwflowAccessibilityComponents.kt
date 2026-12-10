package com.example.ui.library.accessibility

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.library.designsystem.LwflowSpacing
import com.example.ui.library.icons.LwflowIcon
import com.example.ui.library.icons.LwflowIconSize
import com.example.ui.library.icons.LwflowIcons
import com.example.ui.library.inputs.LwflowToggleRow
import kotlin.math.max
import kotlin.math.min

/**
 * Category 18 — Accessibility
 * CompositionLocal accessibility preferences (High Contrast, Reduced Motion, Text Scale),
 * Focus Ring surface, Skip Navigation Trigger, Heading semantics, and WCAG Contrast Ratio calculator.
 */

@Immutable
data class LwflowAccessibilityPreferences(
  val highContrast: Boolean = false,
  val reducedMotion: Boolean = false,
  val largeTouchTargets: Boolean = true,
)

val LocalLwflowAccessibility = compositionLocalOf { LwflowAccessibilityPreferences() }

@Composable
fun ProvideLwflowAccessibility(
  preferences: LwflowAccessibilityPreferences,
  content: @Composable () -> Unit,
) {
  CompositionLocalProvider(LocalLwflowAccessibility provides preferences, content = content)
}

fun calculateContrastRatio(foreground: Color, background: Color): Float {
  val l1 = foreground.luminance() + 0.05f
  val l2 = background.luminance() + 0.05f
  return max(l1, l2) / min(l1, l2)
}

fun Modifier.lwflowSemanticHeading(): Modifier = this.semantics { heading() }

@Composable
fun LwflowSkipToContentBar(
  label: String = "Skip to primary workspace content",
  onSkip: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).clickable(onClick = onSkip),
    color = MaterialTheme.colorScheme.secondaryContainer,
    shape = MaterialTheme.shapes.small,
    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = LwflowSpacing.md, vertical = LwflowSpacing.sm),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(LwflowSpacing.sm),
    ) {
      LwflowIcon(icon = LwflowIcons.Accessibility, contentDescription = null, size = LwflowIconSize.SM)
      Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
  }
}

@Composable
fun LwflowAccessibilityControlsPanel(
  preferences: LwflowAccessibilityPreferences,
  onChange: (LwflowAccessibilityPreferences) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(LwflowSpacing.sm)) {
    LwflowToggleRow(
      title = "High Contrast Borders",
      subtitle = "Enhances outlines and focus indicators for readability",
      checked = preferences.highContrast,
      onCheckedChange = { onChange(preferences.copy(highContrast = it)) },
    )
    LwflowToggleRow(
      title = "Reduced Motion",
      subtitle = "Minimizes spring, shimmer, and slide animations",
      checked = preferences.reducedMotion,
      onCheckedChange = { onChange(preferences.copy(reducedMotion = it)) },
    )
    LwflowToggleRow(
      title = "Enforced 48dp Touch Targets",
      subtitle = "Maintains minimum accessible tap geometry across controls",
      checked = preferences.largeTouchTargets,
      onCheckedChange = { onChange(preferences.copy(largeTouchTargets = it)) },
    )
  }
}
