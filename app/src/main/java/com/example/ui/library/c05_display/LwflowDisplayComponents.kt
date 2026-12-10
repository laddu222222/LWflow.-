package com.example.ui.library.display

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.library.anatomy.LwflowSeparator
import com.example.ui.library.anatomy.LwflowSlotRow
import com.example.ui.library.designsystem.LwflowSpacing
import com.example.ui.library.icons.LwflowIcon
import com.example.ui.library.icons.LwflowIconSize
import com.example.ui.library.icons.LwflowIcons
import com.example.ui.library.variants.LwflowVariant
import com.example.ui.library.variants.resolveLwflowVariantStyle
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonViolet

/**
 * Category 05 — Display & Data
 * Avatars, Badges, Chips, Tags, Tooltips, Progress Indicators, Data Tables, Lists,
 * Timelines, Accordions, Carousels, Activity Feeds. (Also wraps MetricTile, StatusPill, LoadingSkeletonCard, EmptyStateCard.)
 */

@Composable
fun LwflowAvatar(
  name: String,
  imageUrl: String? = null,
  size: Dp = 40.dp,
  badgeOnline: Boolean? = null,
  modifier: Modifier = Modifier,
) {
  val initials =
    name.trim()
      .split(Regex("\\s+"))
      .filter { it.isNotBlank() }
      .take(2)
      .joinToString("") { it.first().uppercase() }
      .ifBlank { "LW" }

  Box(modifier = modifier.size(size)) {
    Box(
      modifier =
        Modifier
          .size(size)
          .clip(CircleShape)
          .background(Brush.linearGradient(listOf(NeonViolet, ElectricBlue))),
      contentAlignment = Alignment.Center,
    ) {
      if (!imageUrl.isNullOrBlank()) {
        AsyncImage(
          model = imageUrl,
          contentDescription = "$name avatar",
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(size).clip(CircleShape),
        )
      } else {
        Text(
          text = initials,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = Color.White,
        )
      }
    }
    if (badgeOnline != null) {
      Box(
        modifier =
          Modifier
            .size(11.dp)
            .align(Alignment.BottomEnd)
            .clip(CircleShape)
            .background(if (badgeOnline) Color(0xFF10B981) else Color(0xFF64748B)),
      )
    }
  }
}

@Composable
fun LwflowBadge(
  text: String,
  tone: PillTone = PillTone.PRIMARY,
  modifier: Modifier = Modifier,
) = StatusPill(label = text, tone = tone, modifier = modifier)

@Composable
fun LwflowTag(
  label: String,
  onClick: (() -> Unit)? = null,
  selected: Boolean = false,
  leadingIcon: ImageVector? = null,
  modifier: Modifier = Modifier,
) {
  FilterChip(
    selected = selected,
    onClick = onClick ?: {},
    enabled = onClick != null,
    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
    leadingIcon =
      leadingIcon?.let { ic ->
        { LwflowIcon(icon = ic, contentDescription = null, size = LwflowIconSize.XS) }
      },
    modifier = modifier,
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LwflowTooltip(
  tooltipText: String,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val state = rememberTooltipState()
  TooltipBox(
    positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
    tooltip = { PlainTooltip { Text(tooltipText) } },
    state = state,
    modifier = modifier,
    content = content,
  )
}

@Composable
fun LwflowProgressIndicator(
  progress: Float? = null,
  label: String? = null,
  circular: Boolean = false,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(LwflowSpacing.xs)) {
    if (!label.isNullOrBlank()) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium)
        if (progress != null) {
          Text("${(progress.coerceIn(0f, 1f) * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
        }
      }
    }
    if (circular) {
      if (progress != null) {
        CircularProgressIndicator(progress = { progress.coerceIn(0f, 1f) })
      } else {
        CircularProgressIndicator()
      }
    } else {
      if (progress != null) {
        LinearProgressIndicator(
          progress = { progress.coerceIn(0f, 1f) },
          modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
        )
      } else {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape))
      }
    }
  }
}

@Composable
fun LwflowDataTable(
  headers: List<String>,
  rows: List<List<String>>,
  modifier: Modifier = Modifier,
  onRowClick: ((Int) -> Unit)? = null,
) {
  val style = resolveLwflowVariantStyle(LwflowVariant.GLASS)
  Surface(
    modifier = modifier.fillMaxWidth(),
    color = style.containerColor,
    border = style.border,
    shape = MaterialTheme.shapes.medium,
  ) {
    Column(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(LwflowSpacing.sm)) {
      Row(
        modifier = Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)).padding(vertical = 8.dp, horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        headers.forEach { h ->
          Text(
            text = h,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.width(120.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      rows.forEachIndexed { rIdx, row ->
        LwflowSeparator()
        Row(
          modifier =
            Modifier
              .clickable(enabled = onRowClick != null) { onRowClick?.invoke(rIdx) }
              .padding(vertical = 10.dp, horizontal = 10.dp),
          horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          headers.indices.forEach { cIdx ->
            Text(
              text = row.getOrNull(cIdx).orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              modifier = Modifier.width(120.dp),
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
fun LwflowListItem(
  title: String,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  leadingIcon: ImageVector? = null,
  trailingBadge: String? = null,
  onClick: (() -> Unit)? = null,
) {
  Surface(
    modifier = modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    onClick = onClick ?: {},
    enabled = onClick != null,
  ) {
    Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
      LwflowSlotRow(
        leading =
          leadingIcon?.let { ic ->
            { LwflowIcon(icon = ic, contentDescription = null, size = LwflowIconSize.MD, tint = MaterialTheme.colorScheme.primary) }
          },
        trailing =
          trailingBadge?.let { badge ->
            { LwflowBadge(badge, PillTone.PRIMARY) }
          },
      ) {
        Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        if (!subtitle.isNullOrBlank()) {
          Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
    }
  }
}

data class LwflowTimelineEntry(
  val title: String,
  val timestamp: String,
  val description: String = "",
  val tone: PillTone = PillTone.PRIMARY,
)

@Composable
fun LwflowTimeline(
  entries: List<LwflowTimelineEntry>,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(LwflowSpacing.md)) {
    entries.forEachIndexed { idx, entry ->
      val dotColor =
        when (entry.tone) {
          PillTone.SUCCESS -> Color(0xFF10B981)
          PillTone.ERROR -> MaterialTheme.colorScheme.error
          PillTone.WARNING -> Color(0xFFF59E0B)
          else -> MaterialTheme.colorScheme.primary
        }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(LwflowSpacing.md)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(dotColor))
          if (idx < entries.lastIndex) {
            Box(modifier = Modifier.width(2.dp).height(34.dp).background(MaterialTheme.colorScheme.outlineVariant))
          }
        }
        Column(modifier = Modifier.weight(1f)) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(entry.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(entry.timestamp, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          if (entry.description.isNotBlank()) {
            Text(entry.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
      }
    }
  }
}

@Composable
fun LwflowAccordion(
  title: String,
  modifier: Modifier = Modifier,
  initiallyExpanded: Boolean = false,
  subtitle: String? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  var expanded by remember { mutableStateOf(initiallyExpanded) }
  LwflowGlassCard(
    modifier = modifier.fillMaxWidth(),
    highlightBorder = expanded,
    onClick = { expanded = !expanded },
  ) {
    Column(modifier = Modifier.padding(LwflowSpacing.md)) {
      Row(
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 40.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
          if (!subtitle.isNullOrBlank()) {
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
        LwflowIcon(
          icon = if (expanded) LwflowIcons.ChevronUp else LwflowIcons.ChevronDown,
          contentDescription = if (expanded) "Collapse $title" else "Expand $title",
        )
      }
      AnimatedVisibility(visible = expanded) {
        Column(modifier = Modifier.padding(top = LwflowSpacing.sm), content = content)
      }
    }
  }
}

@Composable
fun <T> LwflowCarousel(
  items: List<T>,
  modifier: Modifier = Modifier,
  itemContent: @Composable (T) -> Unit,
) {
  LazyRow(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(LwflowSpacing.md),
  ) {
    items(items) { item ->
      Box(modifier = Modifier.width(240.dp)) { itemContent(item) }
    }
  }
}

@Composable
fun LwflowActivityFeed(
  entries: List<LwflowTimelineEntry>,
  modifier: Modifier = Modifier,
) {
  LwflowGlassCard(modifier = modifier.fillMaxWidth()) {
    Column(modifier = Modifier.padding(LwflowSpacing.lg)) {
      LwflowTimeline(entries = entries)
    }
  }
}
