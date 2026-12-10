package com.example.ui.library.system

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.JsonCodeBlock
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.library.anatomy.LwflowSlotRow
import com.example.ui.library.buttons.LwflowButton
import com.example.ui.library.designsystem.LwflowSpacing
import com.example.ui.library.icons.LwflowIcon
import com.example.ui.library.icons.LwflowIconSize
import com.example.ui.library.icons.LwflowIcons
import com.example.ui.library.variants.LwflowSize
import com.example.ui.library.variants.LwflowVariant

/**
 * Category 20 — System & Developer
 * Error Fallback Boundary, Network / Offline Status Pill, Retry Handler Bar,
 * Cache Indicator Card, Debug Log Console, Webhook/API Health Row, Background Task Card.
 */

@Composable
fun LwflowNetworkStatusBadge(
  isOnline: Boolean,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = MaterialTheme.shapes.small,
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      LwflowIcon(
        icon = if (isOnline) LwflowIcons.Wifi else LwflowIcons.WifiOff,
        contentDescription = if (isOnline) "Online" else "Offline",
        size = LwflowIconSize.XS,
        tint = if (isOnline) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
      )
      Text(
        text = if (isOnline) "Online" else "Offline",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
      )
    }
  }
}

@Composable
fun LwflowSystemErrorBoundaryCard(
  errorMessage: String?,
  onRetry: () -> Unit,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  if (!errorMessage.isNullOrBlank()) {
    ErrorStateCard(message = errorMessage, onRetry = onRetry, modifier = modifier)
  } else {
    Box(modifier = modifier) { content() }
  }
}

@Composable
fun LwflowCacheStatusCard(
  cachedItemCount: Int,
  lastSyncedLabel: String,
  onClearOrRefresh: () -> Unit,
  modifier: Modifier = Modifier,
) {
  LwflowGlassCard(modifier = modifier.fillMaxWidth()) {
    Box(modifier = Modifier.padding(LwflowSpacing.md)) {
      LwflowSlotRow(
        leading = { LwflowIcon(icon = LwflowIcons.Database, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        trailing = {
          LwflowButton(label = "Sync", onClick = onClearOrRefresh, variant = LwflowVariant.SOFT, size = LwflowSize.XS)
        },
      ) {
        Text("Local Cache ($cachedItemCount records)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        Text("Last updated: $lastSyncedLabel", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
  }
}

@Composable
fun LwflowDebugLogConsole(
  title: String,
  logLines: List<String>,
  onCopied: () -> Unit,
  modifier: Modifier = Modifier,
) {
  JsonCodeBlock(
    title = title,
    code = if (logLines.isEmpty()) "(no events logged)" else logLines.joinToString("\n"),
    onCopied = onCopied,
    modifier = modifier,
  )
}

@Composable
fun LwflowServiceHealthRow(
  serviceName: String,
  endpointSummary: String,
  latencyMs: Long,
  isHealthy: Boolean,
  modifier: Modifier = Modifier,
) {
  LwflowGlassCard(modifier = modifier.fillMaxWidth()) {
    Box(modifier = Modifier.padding(LwflowSpacing.md)) {
      LwflowSlotRow(
        leading = {
          LwflowIcon(
            icon = LwflowIcons.Server,
            contentDescription = null,
            tint = if (isHealthy) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
          )
        },
        trailing = {
          StatusPill(if (isHealthy) "${latencyMs}ms" else "Down", if (isHealthy) PillTone.SUCCESS else PillTone.ERROR)
        },
      ) {
        Text(serviceName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        Text(endpointSummary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
  }
}

@Composable
fun LwflowBackgroundTaskRow(
  taskName: String,
  statusLabel: String,
  isActive: Boolean,
  onStopOrCancel: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  LwflowGlassCard(modifier = modifier.fillMaxWidth(), highlightBorder = isActive) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(LwflowSpacing.md),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(taskName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        Text(statusLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      StatusPill(if (isActive) "Running" else "Queued", if (isActive) PillTone.PRIMARY else PillTone.NEUTRAL)
      if (isActive && onStopOrCancel != null) {
        Spacer(Modifier.width(LwflowSpacing.sm))
        LwflowButton(label = "Stop", onClick = onStopOrCancel, variant = LwflowVariant.DESTRUCTIVE, size = LwflowSize.XS)
      }
    }
  }
}
