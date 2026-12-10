package com.example.ui.library.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.library.designsystem.LwflowSpacing
import com.example.ui.library.icons.LwflowIcon
import com.example.ui.library.icons.LwflowIconSize
import com.example.ui.library.icons.LwflowIcons
import com.example.ui.library.variants.LwflowVariant
import com.example.ui.library.variants.resolveLwflowVariantStyle

/**
 * Category 02 — Navigation Components
 * TopAppBar, Tabs, Breadcrumbs, Pagination, Stepper, Expandable Menu / Nested Navigation,
 * Sidebar / Navigation Rail wrapper.
 */

@Immutable
data class LwflowNavDestination(
  val id: String,
  val label: String,
  val icon: ImageVector,
  val badgeCount: Int = 0,
  val children: List<LwflowNavDestination> = emptyList(),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LwflowTopBar(
  title: String,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  onBack: (() -> Unit)? = null,
  navigationIcon: ImageVector = LwflowIcons.ArrowLeft,
  navigationContentDescription: String = "Navigate back",
  actions: @Composable RowScope.() -> Unit = {},
) {
  TopAppBar(
    modifier = modifier,
    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
    navigationIcon = {
      if (onBack != null) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.defaultMinSize(48.dp, 48.dp).testTag("lwflow_topbar_back"),
        ) {
          LwflowIcon(icon = navigationIcon, contentDescription = navigationContentDescription, size = LwflowIconSize.LG)
        }
      }
    },
    title = {
      Column {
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
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    },
    actions = actions,
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LwflowTabs(
  tabs: List<String>,
  selectedIndex: Int,
  onSelectTab: (Int) -> Unit,
  modifier: Modifier = Modifier,
  scrollable: Boolean = false,
) {
  if (tabs.isEmpty()) return
  val safeIndex = selectedIndex.coerceIn(0, tabs.lastIndex)
  if (scrollable) {
    PrimaryScrollableTabRow(
      selectedTabIndex = safeIndex,
      modifier = modifier.fillMaxWidth(),
      containerColor = Color.Transparent,
      edgePadding = LwflowSpacing.sm,
    ) {
      tabs.forEachIndexed { idx, label ->
        Tab(
          selected = idx == safeIndex,
          onClick = { onSelectTab(idx) },
          text = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
          modifier = Modifier.defaultMinSize(minHeight = 48.dp),
        )
      }
    }
  } else {
    PrimaryTabRow(
      selectedTabIndex = safeIndex,
      modifier = modifier.fillMaxWidth(),
      containerColor = Color.Transparent,
    ) {
      tabs.forEachIndexed { idx, label ->
        Tab(
          selected = idx == safeIndex,
          onClick = { onSelectTab(idx) },
          text = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
          modifier = Modifier.defaultMinSize(minHeight = 48.dp),
        )
      }
    }
  }
}

@Composable
fun LwflowBreadcrumbs(
  items: List<String>,
  onClickCrumb: (index: Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (items.isEmpty()) return
  Row(
    modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(LwflowSpacing.xs),
  ) {
    items.forEachIndexed { idx, label ->
      val isCurrent = idx == items.lastIndex
      Surface(
        shape = MaterialTheme.shapes.small,
        color = if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent,
        modifier =
          Modifier
            .defaultMinSize(minHeight = 36.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable(enabled = !isCurrent, role = Role.Button) { onClickCrumb(idx) },
      ) {
        Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
          Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      if (!isCurrent) {
        LwflowIcon(
          icon = LwflowIcons.ChevronRight,
          contentDescription = null,
          size = LwflowIconSize.XS,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun LwflowPagination(
  currentPage: Int,
  totalPages: Int,
  onPageChange: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val safeTotal = totalPages.coerceAtLeast(1)
  val safeCurrent = currentPage.coerceIn(1, safeTotal)
  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    IconButton(
      onClick = { if (safeCurrent > 1) onPageChange(safeCurrent - 1) },
      enabled = safeCurrent > 1,
      modifier = Modifier.defaultMinSize(48.dp, 48.dp).testTag("pagination_prev"),
    ) {
      LwflowIcon(icon = LwflowIcons.ArrowLeft, contentDescription = "Previous page")
    }
    Text(
      text = "Page $safeCurrent of $safeTotal",
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = LwflowSpacing.md),
    )
    IconButton(
      onClick = { if (safeCurrent < safeTotal) onPageChange(safeCurrent + 1) },
      enabled = safeCurrent < safeTotal,
      modifier = Modifier.defaultMinSize(48.dp, 48.dp).testTag("pagination_next"),
    ) {
      LwflowIcon(icon = LwflowIcons.ArrowRight, contentDescription = "Next page")
    }
  }
}

@Composable
fun LwflowStepper(
  steps: List<String>,
  activeStepIndex: Int,
  onSelectStep: ((Int) -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  if (steps.isEmpty()) return
  val safeActive = activeStepIndex.coerceIn(0, steps.lastIndex)
  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(LwflowSpacing.xs)) {
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(LwflowSpacing.sm),
    ) {
      steps.forEachIndexed { idx, label ->
        val completed = idx < safeActive
        val active = idx == safeActive
        val bg =
          when {
            completed -> MaterialTheme.colorScheme.secondary
            active -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.surfaceVariant
          }
        val fg =
          when {
            completed -> MaterialTheme.colorScheme.onSecondary
            active -> MaterialTheme.colorScheme.onPrimary
            else -> MaterialTheme.colorScheme.onSurfaceVariant
          }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier =
            Modifier
              .clip(MaterialTheme.shapes.small)
              .clickable(enabled = onSelectStep != null) { onSelectStep?.invoke(idx) }
              .padding(vertical = 4.dp),
        ) {
          Box(
            modifier = Modifier.size(26.dp).clip(CircleShape).background(bg),
            contentAlignment = Alignment.Center,
          ) {
            if (completed) {
              LwflowIcon(icon = LwflowIcons.Check, contentDescription = "Completed", size = LwflowIconSize.XS, tint = fg)
            } else {
              Text("${idx + 1}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = fg)
            }
          }
          Spacer(Modifier.width(6.dp))
          Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (idx < steps.lastIndex) {
          Box(
            modifier =
              Modifier
                .width(18.dp)
                .height(2.dp)
                .background(
                  if (completed) MaterialTheme.colorScheme.secondary
                  else MaterialTheme.colorScheme.outlineVariant
                ),
          )
        }
      }
    }
  }
}

@Composable
fun LwflowExpandableMenu(
  destinations: List<LwflowNavDestination>,
  selectedId: String?,
  onSelectDestination: (LwflowNavDestination) -> Unit,
  modifier: Modifier = Modifier,
) {
  var expandedIds by remember { mutableStateOf(setOf<String>()) }
  val style = resolveLwflowVariantStyle(LwflowVariant.GLASS)
  Surface(
    modifier = modifier.fillMaxWidth(),
    color = style.containerColor,
    border = style.border,
    shape = MaterialTheme.shapes.medium,
  ) {
    Column(modifier = Modifier.padding(LwflowSpacing.sm), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      destinations.forEach { item ->
        val hasChildren = item.children.isNotEmpty()
        val isExpanded = item.id in expandedIds
        val isSelected = item.id == selectedId
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .defaultMinSize(minHeight = 48.dp)
              .clip(MaterialTheme.shapes.small)
              .background(
                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                else Color.Transparent
              )
              .clickable(role = Role.Button) {
                if (hasChildren) {
                  expandedIds = if (isExpanded) expandedIds - item.id else expandedIds + item.id
                } else {
                  onSelectDestination(item)
                }
              }
              .padding(horizontal = 10.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          LwflowIcon(
            icon = item.icon,
            contentDescription = null,
            size = LwflowIconSize.MD,
            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.width(LwflowSpacing.md))
          Text(
            text = item.label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.weight(1f),
          )
          if (hasChildren) {
            LwflowIcon(
              icon = if (isExpanded) LwflowIcons.ChevronDown else LwflowIcons.ChevronRight,
              contentDescription = if (isExpanded) "Collapse ${item.label}" else "Expand ${item.label}",
              size = LwflowIconSize.SM,
            )
          }
        }
        AnimatedVisibility(visible = hasChildren && isExpanded) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(start = 28.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            item.children.forEach { child ->
              val childSelected = child.id == selectedId
              Row(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 44.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(
                      if (childSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                      else Color.Transparent
                    )
                    .clickable(role = Role.Button) { onSelectDestination(child) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                LwflowIcon(icon = child.icon, contentDescription = null, size = LwflowIconSize.SM)
                Spacer(Modifier.width(LwflowSpacing.sm))
                Text(
                  text = child.label,
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = if (childSelected) FontWeight.Bold else FontWeight.Normal,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun LwflowSidebarRail(
  destinations: List<LwflowNavDestination>,
  selectedId: String?,
  onSelect: (LwflowNavDestination) -> Unit,
  modifier: Modifier = Modifier,
) {
  NavigationRail(
    modifier = modifier,
    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
  ) {
    destinations.forEach { dest ->
      NavigationRailItem(
        selected = dest.id == selectedId,
        onClick = { onSelect(dest) },
        icon = { LwflowIcon(icon = dest.icon, contentDescription = dest.label) },
        label = { Text(dest.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
      )
    }
  }
}
