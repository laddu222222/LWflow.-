package com.example.ui.library.anatomy

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.library.designsystem.LwflowOpacity
import com.example.ui.library.designsystem.LwflowSpacing

/**
 * Category 21 — Standardized Component Anatomy Parts.
 * Every complex LWflow component can compose using explicit structural slots:
 * root -> wrapper -> container -> (header / leading / prefix / body / content / suffix / trailing / footer),
 * plus overlay, backdrop, handle, indicator, separator, placeholder, fallback, and helperText.
 */
enum class LwflowAnatomyPart(val roleName: String, val description: String) {
  ROOT("root", "Outermost layout node carrying modifiers and testTag"),
  WRAPPER("wrapper", "Outer alignment/max-width or inset wrapper"),
  CONTAINER("container", "Surface holding border, background, radius, and elevation"),
  HEADER("header", "Top band holding title, subtitle, leading icon, and trailing actions"),
  BODY("body", "Primary middle slot containing main content"),
  FOOTER("footer", "Bottom slot holding primary/secondary action triggers or metadata"),
  LEADING("leading", "Start-aligned icon, avatar, or status indicator"),
  TRAILING("trailing", "End-aligned action, chevron, badge, or toggle"),
  PREFIX("prefix", "Inline leading adornment inside inputs or labels"),
  SUFFIX("suffix", "Inline trailing adornment inside inputs or labels"),
  TRIGGER("trigger", "Interactive element activating a menu, sheet, dialog, or expansion"),
  CONTENT("content", "Inner semantic slot rendered within the container"),
  OVERLAY("overlay", "Foreground floating layer (popover, tooltip, modal card)"),
  BACKDROP("backdrop", "Dimmed scrim behind modal overlays"),
  SLOT("slot", "Generic replaceable extension slot"),
  PORTAL("portal", "Detached overlay surface rendered via Dialog/Popup/Sheet window"),
  HANDLE("handle", "Drag handle bar for bottom sheets or resizable split panes"),
  INDICATOR("indicator", "Live status dot, progress bar, or active tab pill"),
  SEPARATOR("separator", "Horizontal or vertical visual divider between groups"),
  PLACEHOLDER("placeholder", "Skeleton/ghost geometry or empty hint text"),
  FALLBACK("fallback", "Graceful recovery surface shown when primary data or asset fails"),
  HELPER_TEXT("helperText", "Contextual guidance or validation message below an input/control"),
}

@Composable
fun LwflowDragHandle(modifier: Modifier = Modifier) {
  Box(
    modifier =
      modifier
        .padding(vertical = LwflowSpacing.sm)
        .size(width = 36.dp, height = 4.dp)
        .clip(RoundedCornerShape(50))
        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)),
  )
}

@Composable
fun LwflowBackdrop(
  onDismiss: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  Box(
    modifier =
      modifier
        .background(Color.Black.copy(alpha = LwflowOpacity.scrim)),
    contentAlignment = Alignment.Center,
    content = content,
  )
}

@Composable
fun LwflowSeparator(
  modifier: Modifier = Modifier,
  color: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
) {
  HorizontalDivider(modifier = modifier, thickness = 1.dp, color = color)
}

@Composable
fun LwflowHelperText(
  helperText: String? = null,
  errorText: String? = null,
  modifier: Modifier = Modifier,
) {
  val text = errorText?.takeIf { it.isNotBlank() } ?: helperText?.takeIf { it.isNotBlank() } ?: return
  val isError = !errorText.isNullOrBlank()
  Text(
    text = text,
    style = MaterialTheme.typography.bodySmall,
    color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = modifier.padding(top = LwflowSpacing.xs),
  )
}

/**
 * Reusable Leading + Content + Trailing anatomy row used across list items, headers, and triggers.
 */
@Composable
fun LwflowSlotRow(
  modifier: Modifier = Modifier,
  leading: (@Composable () -> Unit)? = null,
  trailing: (@Composable RowScope.() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(LwflowSpacing.md),
  ) {
    if (leading != null) {
      leading()
    }
    Column(modifier = Modifier.weight(1f), content = content)
    if (trailing != null) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LwflowSpacing.xs),
        content = trailing,
      )
    }
  }
}

/**
 * Standard header + body + separator + footer anatomy scaffold for cards, panels, and overlays.
 */
@Composable
fun LwflowAnatomyFrame(
  modifier: Modifier = Modifier,
  header: (@Composable () -> Unit)? = null,
  footer: (@Composable () -> Unit)? = null,
  showSeparators: Boolean = false,
  body: @Composable ColumnScope.() -> Unit,
) {
  Column(modifier = modifier.fillMaxWidth()) {
    if (header != null) {
      header()
      if (showSeparators) {
        Spacer(Modifier.height(LwflowSpacing.sm))
        LwflowSeparator()
        Spacer(Modifier.height(LwflowSpacing.sm))
      } else {
        Spacer(Modifier.height(LwflowSpacing.md))
      }
    }
    Column(modifier = Modifier.fillMaxWidth(), content = body)
    if (footer != null) {
      if (showSeparators) {
        Spacer(Modifier.height(LwflowSpacing.sm))
        LwflowSeparator()
        Spacer(Modifier.height(LwflowSpacing.sm))
      } else {
        Spacer(Modifier.height(LwflowSpacing.md))
      }
      footer()
    }
  }
}
