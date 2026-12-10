package com.example.ui.library.browser

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.library.buttons.LwflowButton
import com.example.ui.library.designsystem.LwflowSpacing
import com.example.ui.library.icons.LwflowIcon
import com.example.ui.library.icons.LwflowIconSize
import com.example.ui.library.icons.LwflowIcons
import com.example.ui.library.variants.LwflowSize
import com.example.ui.library.variants.LwflowVariant

/**
 * Category 10 — Browser Components
 * Browser Address Toolbar, Tab Chip Strip, Site Security / Permission Badge,
 * and Browser Automation Consent Card.
 */

@Composable
fun LwflowBrowserToolbar(
  urlText: String,
  onUrlChange: (String) -> Unit,
  onNavigate: () -> Unit,
  onBack: () -> Unit,
  onForward: () -> Unit,
  onReload: () -> Unit,
  isHttps: Boolean = urlText.startsWith("https://", ignoreCase = true),
  modifier: Modifier = Modifier,
) {
  LwflowGlassCard(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      IconButton(onClick = onBack, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
        LwflowIcon(icon = LwflowIcons.ArrowLeft, contentDescription = "Browser back")
      }
      IconButton(onClick = onForward, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
        LwflowIcon(icon = LwflowIcons.ArrowRight, contentDescription = "Browser forward")
      }
      OutlinedTextField(
        value = urlText,
        onValueChange = onUrlChange,
        singleLine = true,
        leadingIcon = {
          LwflowIcon(
            icon = if (isHttps) LwflowIcons.Lock else LwflowIcons.AlertTriangle,
            contentDescription = if (isHttps) "HTTPS Secure" else "Unencrypted site",
            size = LwflowIconSize.SM,
            tint = if (isHttps) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
          )
        },
        modifier = Modifier.weight(1f),
      )
      IconButton(onClick = onReload, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
        LwflowIcon(icon = LwflowIcons.RefreshCw, contentDescription = "Reload page")
      }
      IconButton(onClick = onNavigate, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
        LwflowIcon(icon = LwflowIcons.ExternalLink, contentDescription = "Go to URL")
      }
    }
  }
}

@Composable
fun LwflowBrowserTabChip(
  title: String,
  isSelected: Boolean,
  onSelect: () -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.defaultMinSize(minHeight = 40.dp).clickable(onClick = onSelect),
    shape = MaterialTheme.shapes.small,
    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      LwflowIcon(icon = LwflowIcons.Globe, contentDescription = null, size = LwflowIconSize.XS)
      Spacer(Modifier.width(6.dp))
      Text(title, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
      IconButton(onClick = onClose, modifier = Modifier.defaultMinSize(36.dp, 36.dp)) {
        LwflowIcon(icon = LwflowIcons.X, contentDescription = "Close tab $title", size = LwflowIconSize.XS)
      }
    }
  }
}

@Composable
fun LwflowBrowserAutomationGateCard(
  targetUrl: String,
  isApproved: Boolean,
  onRequestApproval: () -> Unit,
  onRevokeApproval: () -> Unit,
  modifier: Modifier = Modifier,
) {
  LwflowGlassCard(modifier = modifier.fillMaxWidth(), highlightBorder = isApproved) {
    Column(modifier = Modifier.padding(LwflowSpacing.md), verticalArrangement = Arrangement.spacedBy(LwflowSpacing.sm)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("AI Browser Automation", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        StatusPill(if (isApproved) "Allowed" else "Requires Permission", if (isApproved) PillTone.SUCCESS else PillTone.WARNING)
      }
      Text(
        "Target: ${targetUrl.ifBlank { "No page loaded" }}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      LwflowButton(
        label = if (isApproved) "Revoke Tab Permission" else "Grant Session Permission",
        onClick = if (isApproved) onRevokeApproval else onRequestApproval,
        variant = if (isApproved) LwflowVariant.OUTLINE else LwflowVariant.PRIMARY,
        size = LwflowSize.SM,
        leadingIcon = if (isApproved) LwflowIcons.ShieldCheck else LwflowIcons.Lock,
      )
    }
  }
}
