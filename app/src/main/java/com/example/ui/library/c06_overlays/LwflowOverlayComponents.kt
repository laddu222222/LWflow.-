package com.example.ui.library.overlays

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import com.example.ui.library.anatomy.LwflowDragHandle
import com.example.ui.library.buttons.LwflowButton
import com.example.ui.library.designsystem.LwflowSpacing
import com.example.ui.library.icons.LwflowIcon
import com.example.ui.library.icons.LwflowIconSize
import com.example.ui.library.icons.LwflowIcons
import com.example.ui.library.inputs.LwflowSearchInput
import com.example.ui.library.variants.LwflowVariant
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSecondaryDark

/**
 * Category 06 — Overlays & Feedback
 * Modal Dialog, Confirmation Dialog, Popover, Bottom Sheet, Banner, Toast Card, and Command Palette.
 */

@Composable
fun LwflowModalDialog(
  visible: Boolean,
  title: String,
  onDismiss: () -> Unit,
  confirmLabel: String = "Confirm",
  onConfirm: () -> Unit,
  dismissLabel: String = "Cancel",
  destructive: Boolean = false,
  content: @Composable ColumnScope.() -> Unit,
) {
  if (!visible) return
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title, fontWeight = FontWeight.Bold) },
    text = { Column(verticalArrangement = Arrangement.spacedBy(LwflowSpacing.sm), content = content) },
    confirmButton = {
      LwflowButton(
        label = confirmLabel,
        onClick = onConfirm,
        variant = if (destructive) LwflowVariant.DESTRUCTIVE else LwflowVariant.PRIMARY,
      )
    },
    dismissButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
        Text(dismissLabel)
      }
    },
  )
}

@Composable
fun LwflowConfirmDialog(
  visible: Boolean,
  title: String,
  message: String,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
  destructive: Boolean = false,
  confirmLabel: String = "Proceed",
) {
  LwflowModalDialog(
    visible = visible,
    title = title,
    onDismiss = onDismiss,
    confirmLabel = confirmLabel,
    onConfirm = onConfirm,
    destructive = destructive,
  ) {
    Text(message, style = MaterialTheme.typography.bodyMedium)
  }
}

@Composable
fun LwflowPopover(
  expanded: Boolean,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit,
) {
  if (!expanded) return
  Popup(onDismissRequest = onDismiss) {
    Surface(
      modifier = modifier.padding(LwflowSpacing.sm),
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      tonalElevation = 8.dp,
      shadowElevation = 12.dp,
    ) {
      Column(modifier = Modifier.padding(LwflowSpacing.md), content = content)
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LwflowBottomSheet(
  visible: Boolean,
  title: String,
  onDismiss: () -> Unit,
  content: @Composable ColumnScope.() -> Unit,
) {
  if (!visible) return
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    dragHandle = { LwflowDragHandle() },
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = LwflowSpacing.lg, vertical = LwflowSpacing.sm),
      verticalArrangement = Arrangement.spacedBy(LwflowSpacing.md),
    ) {
      Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      content()
    }
  }
}

enum class LwflowBannerTone {
  INFO,
  SUCCESS,
  WARNING,
  ERROR,
}

@Composable
fun LwflowBanner(
  message: String,
  tone: LwflowBannerTone = LwflowBannerTone.INFO,
  modifier: Modifier = Modifier,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
) {
  val (icon, tint, bg) =
    when (tone) {
      LwflowBannerTone.INFO -> Triple(LwflowIcons.Info, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
      LwflowBannerTone.SUCCESS -> Triple(LwflowIcons.CheckCircle, EmeraldSecondaryDark, EmeraldSecondaryDark.copy(alpha = 0.14f))
      LwflowBannerTone.WARNING -> Triple(LwflowIcons.AlertTriangle, AmberWarning, AmberWarning.copy(alpha = 0.16f))
      LwflowBannerTone.ERROR -> Triple(LwflowIcons.AlertCircle, MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.errorContainer)
    }
  Surface(
    modifier = modifier.fillMaxWidth(),
    color = bg,
    shape = MaterialTheme.shapes.medium,
    border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      LwflowIcon(icon = icon, contentDescription = null, size = LwflowIconSize.MD, tint = tint)
      Spacer(Modifier.width(LwflowSpacing.sm))
      Text(message, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
      if (!actionLabel.isNullOrBlank() && onAction != null) {
        TextButton(onClick = onAction, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
          Text(actionLabel, color = tint, fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Immutable
data class LwflowCommandItem(
  val id: String,
  val title: String,
  val category: String,
  val icon: ImageVector,
  val shortcutHint: String = "",
  val onTrigger: () -> Unit,
)

@Composable
fun LwflowCommandPalette(
  visible: Boolean,
  commands: List<LwflowCommandItem>,
  onDismiss: () -> Unit,
) {
  if (!visible) return
  var query by remember { mutableStateOf("") }
  val filtered =
    remember(query, commands) {
      val q = query.trim().lowercase()
      if (q.isEmpty()) commands
      else commands.filter { it.title.lowercase().contains(q) || it.category.lowercase().contains(q) }
    }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Command Palette", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(LwflowSpacing.sm)) {
        LwflowSearchInput(
          query = query,
          onQueryChange = { query = it },
          placeholder = "Jump to screen or action...",
        )
        LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          items(filtered, key = { it.id }) { item ->
            Surface(
              shape = MaterialTheme.shapes.small,
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              modifier =
                Modifier
                  .fillMaxWidth()
                  .defaultMinSize(minHeight = 48.dp)
                  .clickable {
                    onDismiss()
                    item.onTrigger()
                  },
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                LwflowIcon(icon = item.icon, contentDescription = null, size = LwflowIconSize.MD, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(LwflowSpacing.sm))
                Column(modifier = Modifier.weight(1f)) {
                  Text(item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                  Text(item.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (item.shortcutHint.isNotBlank()) {
                  Box(modifier = Modifier.padding(start = 6.dp)) {
                    Text(item.shortcutHint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                  }
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
        Text("Close")
      }
    },
  )
}
