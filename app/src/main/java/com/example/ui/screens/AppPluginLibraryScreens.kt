package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.catalog.IntegrationCatalog
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.IntegrationCategory
import com.example.domain.model.IntegrationDefinition
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.isDarkSurfaceTheme
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassPanelTranslucentDark
import com.example.ui.theme.NeonViolet

private enum class InstalledStatusFilter {
  ALL,
  CONNECTED,
  NOT_CONNECTED,
}

/**
 * Screen 5 — Installed Plugins
 * Shows installed plugins with non-category status filter pills (All, Connected, Not Connected),
 * Manage / Connect controls, More Actions button, and zero category UI.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstalledPluginsScreen(
  installedPluginIds: Set<String>,
  connections: List<ConnectedAccount>,
  onBack: () -> Unit,
  onOpenDetails: (IntegrationDefinition) -> Unit,
  onOpenConnect: (IntegrationDefinition) -> Unit,
  onOpenOptions: (IntegrationDefinition) -> Unit,
  onBrowseStore: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)
  var showSearch by rememberSaveable { mutableStateOf(false) }
  var query by rememberSaveable { mutableStateOf("") }
  var filter by rememberSaveable { mutableStateOf(InstalledStatusFilter.ALL) }

  val connectionsByPlugin = remember(connections) { connections.groupBy { it.integrationId } }
  val allInstalled =
    remember(installedPluginIds, connectionsByPlugin) {
      IntegrationCatalog.integrations.filter { def ->
        def.id in installedPluginIds || connectionsByPlugin[def.id].orEmpty().isNotEmpty()
      }
    }

  val connectedCount = remember(allInstalled, connectionsByPlugin) {
    allInstalled.count { connectionsByPlugin[it.id].orEmpty().isNotEmpty() }
  }
  val notConnectedCount = (allInstalled.size - connectedCount).coerceAtLeast(0)

  val visiblePlugins =
    remember(allInstalled, connectionsByPlugin, query, filter) {
      val q = query.trim().lowercase()
      allInstalled.filter { def ->
        val isConn = connectionsByPlugin[def.id].orEmpty().isNotEmpty()
        val statusMatch =
          when (filter) {
            InstalledStatusFilter.ALL -> true
            InstalledStatusFilter.CONNECTED -> isConn
            InstalledStatusFilter.NOT_CONNECTED -> !isConn
          }
        val queryMatch =
          q.isEmpty() ||
            def.name.lowercase().contains(q) ||
            def.summary.lowercase().contains(q) ||
            def.actions.any { it.lowercase().contains(q) }
        statusMatch && queryMatch
      }
    }

  val isDark = isDarkSurfaceTheme()

  Column(modifier = modifier.fillMaxSize().statusBarsPadding()) {
    TopAppBar(
      colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
      title = { Text("Installed Plugins", fontWeight = FontWeight.Bold) },
      navigationIcon = {
        IconButton(onClick = onBack, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
      },
      actions = {
        IconButton(
          onClick = {
            showSearch = !showSearch
            if (!showSearch) query = ""
          },
          modifier = Modifier.defaultMinSize(48.dp, 48.dp).testTag("installed_plugins_search_toggle"),
        ) {
          Icon(
            imageVector = if (showSearch) Icons.Default.Close else Icons.Default.Search,
            contentDescription = if (showSearch) "Close search" else "Search installed plugins",
          )
        }
      },
    )

    Column(
      modifier = Modifier.fillMaxSize(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      AnimatedVisibility(visible = showSearch) {
        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          placeholder = { Text("Search installed plugins...") },
          leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = if (isDark) GlassPanelTranslucentDark else Color.Transparent,
              unfocusedContainerColor = if (isDark) GlassPanelTranslucentDark else Color.Transparent,
            ),
          modifier = Modifier.widthIn(max = 840.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        )
      }

      // Non-category status filters with accurate counts
      LazyRow(
        modifier = Modifier.widthIn(max = 840.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        item {
          StatusFilterPill(
            label = "All (${allInstalled.size})",
            selected = filter == InstalledStatusFilter.ALL,
            onClick = { filter = InstalledStatusFilter.ALL },
            modifier = Modifier.testTag("installed_filter_all"),
          )
        }
        item {
          StatusFilterPill(
            label = "Connected ($connectedCount)",
            selected = filter == InstalledStatusFilter.CONNECTED,
            onClick = { filter = InstalledStatusFilter.CONNECTED },
            modifier = Modifier.testTag("installed_filter_connected"),
          )
        }
        item {
          StatusFilterPill(
            label = "Not Connected ($notConnectedCount)",
            selected = filter == InstalledStatusFilter.NOT_CONNECTED,
            onClick = { filter = InstalledStatusFilter.NOT_CONNECTED },
            modifier = Modifier.testTag("installed_filter_not_connected"),
          )
        }
      }

      LazyColumn(
        modifier = Modifier.widthIn(max = 840.dp).fillMaxSize().imePadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (allInstalled.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Default.Extension,
              title = "No plugins installed yet",
              message = "Install plugins from the App Plugin Store to read app data, rewrite content, and run approved actions directly in AI Chat using @mentions.",
              actionLabel = "Browse Plugin Store",
              onAction = onBrowseStore,
            )
          }
        } else if (visiblePlugins.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Default.Search,
              title = "No matching installed plugins",
              message = "Adjust your search or status filter.",
              actionLabel = "Show All",
              onAction = {
                query = ""
                filter = InstalledStatusFilter.ALL
              },
            )
          }
        } else {
          items(visiblePlugins, key = { it.id }) { def ->
            val linked = connectionsByPlugin[def.id].orEmpty()
            val isConnected = linked.isNotEmpty()
            PluginGlassCard(
              modifier = Modifier.fillMaxWidth().testTag("installed_plugin_card_${def.id}"),
              isHighlighted = isConnected,
              onClick = { onOpenDetails(def) },
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                PluginIconTile(definition = def, size = 44.dp, cornerRadius = 12.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                  Text(
                    text = def.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  PluginConnectionStatusDot(
                    isConnected = isConnected,
                    isInstalled = true,
                    labelOverride =
                      if (isConnected) "Connected • ${linked.first().accountLabel}" else "Installed",
                  )
                }

                if (isConnected) {
                  PluginGlassOutlinedButton(
                    onClick = { onOpenOptions(def) },
                    minHeight = 38.dp,
                    cornerRadius = 12.dp,
                    modifier = Modifier.testTag("installed_manage_${def.id}"),
                  ) {
                    Text("Manage", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                  }
                } else {
                  PluginPrimaryGradientButton(
                    onClick = { onOpenConnect(def) },
                    minHeight = 38.dp,
                    cornerRadius = 12.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.widthIn(min = 84.dp).testTag("installed_connect_${def.id}"),
                  ) {
                    Text("Connect", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                  }
                }

                IconButton(
                  onClick = { onOpenOptions(def) },
                  modifier = Modifier.defaultMinSize(40.dp, 40.dp).testTag("installed_more_${def.id}"),
                ) {
                  Icon(Icons.Default.MoreVert, contentDescription = "More options for ${def.name}")
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StatusFilterPill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isDark = isDarkSurfaceTheme()
  val shape = RoundedCornerShape(20.dp)
  val bg =
    when {
      selected -> Brush.horizontalGradient(listOf(NeonViolet, ElectricBlue))
      isDark -> Brush.horizontalGradient(listOf(GlassPanelTranslucentDark, GlassPanelTranslucentDark))
      else -> Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surfaceVariant))
    }
  Surface(
    onClick = onClick,
    shape = shape,
    color = Color.Transparent,
    border =
      if (selected) null
      else BorderStroke(1.dp, if (isDark) Color(0x407C5CFF) else MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier.defaultMinSize(minHeight = 38.dp),
  ) {
    Box(
      modifier = Modifier.background(bg, shape).padding(horizontal = 16.dp, vertical = 9.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
    }
  }
}

data class RegisteredPluginAction(
  val actionId: String,
  val actionName: String,
  val definition: IntegrationDefinition,
)

/**
 * Screen 6 — Actions Library
 * Continuous vertical list of all registered plugin actions with zero category/subcategory UI.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionsLibraryScreen(
  installedPluginIds: Set<String>,
  connections: List<ConnectedAccount>,
  onBack: () -> Unit,
  onAddAction: (RegisteredPluginAction) -> Unit,
  onOpenPluginDetails: (IntegrationDefinition) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)
  var showSearch by rememberSaveable { mutableStateOf(false) }
  var query by rememberSaveable { mutableStateOf("") }
  var selectedCategory by rememberSaveable { mutableStateOf("All") }
  val categoryFilters = listOf("All", "Social", "Productivity", "Tools")

  val connectionsByPlugin = remember(connections) { connections.groupBy { it.integrationId } }
  val allActions =
    remember {
      IntegrationCatalog.integrations.flatMap { def ->
        def.actions.mapIndexed { idx, actionTitle ->
          RegisteredPluginAction(
            actionId = "${def.id}_action_${idx + 1}",
            actionName = actionTitle,
            definition = def,
          )
        }
      }
    }

  val filteredActions =
    remember(allActions, query, selectedCategory) {
      val q = query.trim().lowercase()
      allActions.filter { item ->
        val categoryMatch = when (selectedCategory) {
          "Social" -> item.definition.category == IntegrationCategory.SOCIAL_MEDIA || item.definition.category == IntegrationCategory.COMMUNICATION
          "Productivity" -> item.definition.category == IntegrationCategory.PRODUCTIVITY || item.definition.category == IntegrationCategory.CLOUD_STORAGE
          "Tools" -> item.definition.category == IntegrationCategory.DEVOPS || item.definition.category == IntegrationCategory.CUSTOM_INTEGRATIONS
          else -> true
        }
        val queryMatch = q.isEmpty() ||
          item.actionName.lowercase().contains(q) ||
          item.definition.name.lowercase().contains(q) ||
          item.definition.summary.lowercase().contains(q)
        categoryMatch && queryMatch
      }
    }

  val isDark = isDarkSurfaceTheme()

  Column(modifier = modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
    TopAppBar(
      colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
      title = { Text("Actions Library", fontWeight = FontWeight.Bold) },
      navigationIcon = {
        IconButton(onClick = onBack, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
      },
      actions = {
        IconButton(
          onClick = {
            showSearch = !showSearch
            if (!showSearch) query = ""
          },
          modifier = Modifier.defaultMinSize(48.dp, 48.dp).testTag("actions_library_search_toggle"),
        ) {
          Icon(
            imageVector = if (showSearch) Icons.Default.Close else Icons.Default.Search,
            contentDescription = if (showSearch) "Close search" else "Search actions",
          )
        }
      },
    )

    Column(
      modifier = Modifier.fillMaxSize(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      AnimatedVisibility(visible = showSearch) {
        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          placeholder = { Text("Search actions or plugins...") },
          leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = if (isDark) GlassPanelTranslucentDark else Color.Transparent,
              unfocusedContainerColor = if (isDark) GlassPanelTranslucentDark else Color.Transparent,
            ),
          modifier = Modifier.widthIn(max = 840.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        )
      }

      // Filter pills matching Screen 6 (All, Social, Productivity, Tools)
      LazyRow(
        modifier = Modifier.widthIn(max = 840.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(categoryFilters) { cat ->
          val selected = selectedCategory == cat
          Surface(
            onClick = { selectedCategory = cat },
            shape = RoundedCornerShape(20.dp),
            color = if (selected) NeonViolet else (if (isDark) GlassPanelTranslucentDark else Color.Transparent),
            border = if (selected) null else BorderStroke(1.dp, Color(0x447C5CFF)),
            modifier = Modifier.defaultMinSize(minHeight = 36.dp),
          ) {
            Box(modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
              Text(
                text = cat,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      LazyColumn(
        modifier = Modifier.widthIn(max = 840.dp).fillMaxSize().imePadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (filteredActions.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Default.Search,
              title = "No matching actions",
              message = "Try searching another action or plugin name.",
              actionLabel = "Clear Search",
              onAction = { query = "" },
            )
          }
        } else {
          items(filteredActions, key = { it.actionId }) { entry ->
            val isConnected = connectionsByPlugin[entry.definition.id].orEmpty().isNotEmpty()
            val isInstalled = entry.definition.id in installedPluginIds || isConnected
            val prerequisiteText =
              when {
                isConnected -> "${entry.definition.name} • Connected"
                isInstalled -> "${entry.definition.name} • Connection required"
                else -> "${entry.definition.name} • Install & connect required"
              }
            PluginGlassCard(
              modifier = Modifier.fillMaxWidth().testTag("action_row_${entry.actionId}"),
              isHighlighted = isConnected,
              onClick = { onOpenPluginDetails(entry.definition) },
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                PluginIconTile(definition = entry.definition, size = 42.dp, cornerRadius = 12.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = entry.actionName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = prerequisiteText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isConnected) Color(0xFF4ADE80) else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                PluginPrimaryGradientButton(
                  onClick = { onAddAction(entry) },
                  minHeight = 36.dp,
                  cornerRadius = 12.dp,
                  contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                  modifier = Modifier.widthIn(min = 66.dp).testTag("add_action_${entry.actionId}"),
                ) {
                  Text("Add", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }
              }
            }
          }
        }
      }
    }
  }
}
