package com.example.ui.library.plugin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.example.domain.model.IntegrationCategory
import com.example.domain.model.IntegrationDefinition
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.library.anatomy.LwflowSlotRow
import com.example.ui.library.buttons.LwflowButton
import com.example.ui.library.designsystem.LwflowSpacing
import com.example.ui.library.icons.LwflowIcon
import com.example.ui.library.icons.LwflowIconSize
import com.example.ui.library.icons.LwflowIcons
import com.example.ui.library.inputs.LwflowToggleRow
import com.example.ui.library.variants.LwflowSize
import com.example.ui.library.variants.LwflowVariant
import com.example.ui.screens.PluginIconTile

/**
 * Category 09 — Plugin Components
 * Plugin Card, Category Filter Bar, Install/Connect Actions, MCP Server Row, and Permission Scope Manager.
 */

@Composable
fun LwflowPluginCard(
  plugin: IntegrationDefinition,
  isInstalled: Boolean,
  isConnected: Boolean,
  onPrimaryAction: () -> Unit,
  onOpenDetails: () -> Unit,
  modifier: Modifier = Modifier,
) {
  LwflowGlassCard(modifier = modifier.fillMaxWidth(), highlightBorder = isConnected, onClick = onOpenDetails) {
    Column(modifier = Modifier.padding(LwflowSpacing.md), verticalArrangement = Arrangement.spacedBy(LwflowSpacing.sm)) {
      LwflowSlotRow(
        leading = { PluginIconTile(definition = plugin) },
        trailing = {
          StatusPill(
            label =
              when {
                isConnected -> "Connected"
                isInstalled -> "Installed"
                else -> "Store"
              },
            tone =
              when {
                isConnected -> PillTone.SUCCESS
                isInstalled -> PillTone.PRIMARY
                else -> PillTone.NEUTRAL
              },
          )
        },
      ) {
        Text(plugin.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(plugin.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
      }
      Row(horizontalArrangement = Arrangement.spacedBy(LwflowSpacing.sm)) {
        LwflowButton(
          label =
            when {
              isConnected -> "Test"
              isInstalled -> "Connect"
              else -> "Install"
            },
          onClick = onPrimaryAction,
          variant = if (isConnected) LwflowVariant.SOFT else LwflowVariant.PRIMARY,
          size = LwflowSize.SM,
        )
        LwflowButton(label = "Details", onClick = onOpenDetails, variant = LwflowVariant.OUTLINE, size = LwflowSize.SM)
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LwflowPluginCategoryFilter(
  selectedCategory: IntegrationCategory?,
  onSelectCategory: (IntegrationCategory?) -> Unit,
  modifier: Modifier = Modifier,
) {
  FlowRow(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(LwflowSpacing.xs),
    verticalArrangement = Arrangement.spacedBy(LwflowSpacing.xs),
  ) {
    FilterChip(selected = selectedCategory == null, onClick = { onSelectCategory(null) }, label = { Text("All") })
    IntegrationCategory.entries.forEach { cat ->
      FilterChip(selected = selectedCategory == cat, onClick = { onSelectCategory(cat) }, label = { Text(cat.title) })
    }
  }
}

@Composable
fun LwflowPluginPermissionRow(
  scopeName: String,
  scopeDescription: String,
  granted: Boolean,
  onToggle: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  LwflowGlassCard(modifier = modifier.fillMaxWidth()) {
    Column(modifier = Modifier.padding(horizontal = LwflowSpacing.md, vertical = LwflowSpacing.xs)) {
      LwflowToggleRow(
        title = scopeName,
        subtitle = scopeDescription,
        checked = granted,
        onCheckedChange = onToggle,
      )
    }
  }
}

@Composable
fun LwflowMcpServerCard(
  serverName: String,
  endpointUrl: String,
  toolCount: Int,
  isHealthy: Boolean,
  onSync: () -> Unit,
  modifier: Modifier = Modifier,
) {
  LwflowGlassCard(modifier = modifier.fillMaxWidth(), highlightBorder = isHealthy) {
    Column(modifier = Modifier.padding(LwflowSpacing.md), verticalArrangement = Arrangement.spacedBy(LwflowSpacing.sm)) {
      LwflowSlotRow(
        leading = { LwflowIcon(icon = LwflowIcons.Server, contentDescription = null, size = LwflowIconSize.MD, tint = MaterialTheme.colorScheme.primary) },
        trailing = { StatusPill(if (isHealthy) "$toolCount tools" else "Offline", if (isHealthy) PillTone.SUCCESS else PillTone.WARNING) },
      ) {
        Text(serverName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(endpointUrl, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
      LwflowButton(label = "Sync Tools", onClick = onSync, variant = LwflowVariant.SOFT, size = LwflowSize.SM, leadingIcon = LwflowIcons.RefreshCw)
    }
  }
}
