package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Dataset
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Support
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Webhook
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.auth.domain.model.AuthSession
import com.example.ui.LwflowRoutes

data class DrawerMenuItem(
  val id: String,
  val title: String,
  val icon: ImageVector,
  val route: String? = null,
  val children: List<DrawerMenuItem> = emptyList(),
)

/**
 * Exact 24 non-duplicate left drawer items per Section 5.3.
 * Never duplicates the 5 bottom navigation tabs (Home, Workflows, AI, Chrome, App Integration Hub).
 */
fun getExactDrawerMenuTree(): List<DrawerMenuItem> =
  listOf(
    DrawerMenuItem(
      id = "workspace_switcher",
      title = "Workspace Switcher",
      icon = Icons.Filled.SwapHoriz,
      route = LwflowRoutes.WORKSPACE,
      children =
        listOf(
          DrawerMenuItem("ws_current", "Active Workspace", Icons.Filled.Work, LwflowRoutes.WORKSPACE),
          DrawerMenuItem("ws_switch", "Switch / Create Workspace", Icons.Filled.SwapHoriz, LwflowRoutes.TEAM_GOVERNANCE),
        ),
    ),
    DrawerMenuItem(
      id = "workspace_mgmt",
      title = "Workspace Management",
      icon = Icons.Filled.Work,
      route = LwflowRoutes.TEAM_GOVERNANCE,
      children =
        listOf(
          DrawerMenuItem("ws_overview", "Workspace Overview", Icons.Filled.Work, LwflowRoutes.TEAM_GOVERNANCE),
          DrawerMenuItem("ws_settings_leaf", "Workspace Settings", Icons.Filled.Settings, LwflowRoutes.WORKSPACE),
        ),
    ),
    DrawerMenuItem("team", "Team Members", Icons.Filled.People, LwflowRoutes.TEAM_GOVERNANCE),
    DrawerMenuItem("roles", "Roles & Permissions", Icons.Filled.Security, LwflowRoutes.TEAM_GOVERNANCE),
    DrawerMenuItem(
      id = "credentials",
      title = "Credentials & Secrets Vault",
      icon = Icons.Filled.Lock,
      route = LwflowRoutes.CREDENTIALS,
      children =
        listOf(
          DrawerMenuItem("cred_vault", "All Stored Credentials", Icons.Filled.Lock, LwflowRoutes.CREDENTIALS),
          DrawerMenuItem("cred_audit", "Encryption & Audit Status", Icons.Filled.Security, LwflowRoutes.CREDENTIALS),
        ),
    ),
    DrawerMenuItem("variables", "Variables & Environments", Icons.Filled.Layers, LwflowRoutes.TEAM_GOVERNANCE),
    DrawerMenuItem("folders", "Folders & Projects", Icons.Filled.Folder, LwflowRoutes.TEAM_GOVERNANCE),
    DrawerMenuItem(
      id = "mcp",
      title = "MCP Server Manager",
      icon = Icons.Filled.Hub,
      route = LwflowRoutes.MCP_HUB,
      children =
        listOf(
          DrawerMenuItem("mcp_servers", "Registered Servers", Icons.Filled.Hub, LwflowRoutes.MCP_HUB),
          DrawerMenuItem("mcp_tools", "Discovered Tools", Icons.Filled.Code, LwflowRoutes.MCP_HUB),
        ),
    ),
    DrawerMenuItem("webhooks", "Webhooks", Icons.Filled.Webhook, LwflowRoutes.DEVELOPER_TOOLS),
    DrawerMenuItem("custom_node", "Custom Node Builder", Icons.Filled.Code, LwflowRoutes.CUSTOM_INTEGRATIONS),
    DrawerMenuItem("api_console", "API Developer Console", Icons.Filled.Api, LwflowRoutes.DEVELOPER_TOOLS),
    DrawerMenuItem("data_sources", "Data Sources", Icons.Filled.Dataset, LwflowRoutes.DEVELOPER_TOOLS),
    DrawerMenuItem(
      id = "executions",
      title = "Execution Logs",
      icon = Icons.Filled.History,
      route = LwflowRoutes.EXECUTIONS,
      children =
        listOf(
          DrawerMenuItem("exec_all", "All Executions", Icons.Filled.History, LwflowRoutes.EXECUTIONS),
          DrawerMenuItem(
            id = "exec_errors",
            title = "Error Diagnostics",
            icon = Icons.Filled.ErrorOutline,
            route = LwflowRoutes.EXECUTIONS,
            children =
              listOf(
                DrawerMenuItem("exec_ai_fix", "AI Fix Suggestions", Icons.Filled.Code, LwflowRoutes.EXECUTIONS),
                DrawerMenuItem("exec_manual_fix", "Manual Troubleshooting", Icons.Filled.Settings, LwflowRoutes.EXECUTIONS),
              ),
          ),
        ),
    ),
    DrawerMenuItem("analytics", "Analytics & Reports", Icons.Filled.Analytics, LwflowRoutes.DEVELOPER_TOOLS),
    DrawerMenuItem("notifications", "Notifications Center", Icons.Filled.Notifications, LwflowRoutes.SUPPORT_INFO),
    DrawerMenuItem("schedules", "Schedules & History", Icons.Filled.Schedule, LwflowRoutes.DEVELOPER_TOOLS),
    DrawerMenuItem("settings", "Settings", Icons.Filled.Settings, LwflowRoutes.WORKSPACE),
    DrawerMenuItem("appearance", "Appearance & Themes", Icons.Filled.Palette, LwflowRoutes.THEME_STUDIO),
    DrawerMenuItem("docs", "Documentation & Help", Icons.AutoMirrored.Filled.Help, LwflowRoutes.SUPPORT_INFO),
    DrawerMenuItem("support", "Support Center", Icons.Filled.Support, LwflowRoutes.SUPPORT_INFO),
    DrawerMenuItem("about", "About LWflow", Icons.Filled.Info, LwflowRoutes.SUPPORT_INFO),
    DrawerMenuItem("profile", "User Profile", Icons.Filled.AccountCircle, LwflowRoutes.WORKSPACE),
    DrawerMenuItem("billing", "Subscription & Billing", Icons.Filled.Payment, LwflowRoutes.SUPPORT_INFO),
    DrawerMenuItem("logout", "Logout", Icons.AutoMirrored.Filled.ExitToApp, null),
  )

@Composable
fun LWflowNavigationDrawer(
  drawerState: DrawerState,
  currentRoute: String?,
  session: AuthSession,
  onNavigate: (String) -> Unit,
  onResetOrSignOut: () -> Unit,
  content: @Composable () -> Unit,
) {
  val menuItems = remember { getExactDrawerMenuTree() }
  val expandedState = remember { mutableStateMapOf<String, Boolean>() }
  val listState: LazyListState = rememberLazyListState()
  var showLogoutDialog by remember { mutableStateOf(false) }

  ModalNavigationDrawer(
    drawerState = drawerState,
    drawerContent = {
      ModalDrawerSheet(
        modifier = Modifier.width(316.dp),
        drawerContainerColor = MaterialTheme.colorScheme.surface,
      ) {
        Column(
          modifier =
            Modifier
              .fillMaxHeight()
              .padding(top = 16.dp, bottom = 12.dp),
        ) {
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            LwflowBrandMark(size = 38.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "LWflow",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "${session.user.displayName} • Workspace Menu",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

          LazyColumn(
            state = listState,
            modifier =
              Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            items(menuItems, key = { it.id }) { item ->
              ExpandableDrawerItem(
                item = item,
                currentRoute = currentRoute,
                expandedMap = expandedState,
                onToggleExpand = { id ->
                  expandedState[id] = !(expandedState[id] ?: false)
                },
                onLeafClick = { clickedItem ->
                  if (clickedItem.id == "logout") {
                    showLogoutDialog = true
                  } else {
                    clickedItem.route?.let(onNavigate)
                  }
                },
                depth = 0,
              )
            }
          }
        }
      }
    },
    content = content,
  )

  if (showLogoutDialog) {
    AlertDialog(
      onDismissRequest = { showLogoutDialog = false },
      title = { Text("Reset Session / Logout?") },
      text = {
        Text(
          "Confirming will reset your active workspace session defaults and return to the Home dashboard."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showLogoutDialog = false
            onResetOrSignOut()
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("logout_confirm_button"),
        ) {
          Text("Confirm Reset")
        }
      },
      dismissButton = {
        TextButton(onClick = { showLogoutDialog = false }) {
          Text("Cancel")
        }
      },
    )
  }
}

@Composable
private fun ExpandableDrawerItem(
  item: DrawerMenuItem,
  currentRoute: String?,
  expandedMap: MutableMap<String, Boolean>,
  onToggleExpand: (String) -> Unit,
  onLeafClick: (DrawerMenuItem) -> Unit,
  depth: Int,
) {
  val hasChildren = item.children.isNotEmpty()
  val isExpanded = expandedMap[item.id] == true
  val isSelected = item.route != null && currentRoute == item.route && depth == 0 && !hasChildren
  val isChildSelected = item.route != null && currentRoute == item.route && depth > 0
  val isDestructive = item.id == "logout"

  Column(modifier = Modifier.fillMaxWidth()) {
    Surface(
      onClick = {
        if (hasChildren) {
          onToggleExpand(item.id)
        } else {
          onLeafClick(item)
        }
      },
      color =
        when {
          isSelected || isChildSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
          else -> Color.Transparent
        },
      shape = MaterialTheme.shapes.small,
      modifier =
        Modifier
          .fillMaxWidth()
          .defaultMinSize(minHeight = 48.dp)
          .padding(start = (depth * 14).dp)
          .testTag("drawer_item_${item.id}"),
    ) {
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = item.icon,
          contentDescription = null,
          tint =
            when {
              isDestructive -> MaterialTheme.colorScheme.error
              isSelected || isChildSelected -> MaterialTheme.colorScheme.primary
              else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
          modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
          text = item.title,
          style = MaterialTheme.typography.bodyMedium,
          color =
            when {
              isDestructive -> MaterialTheme.colorScheme.error
              isSelected || isChildSelected -> MaterialTheme.colorScheme.primary
              else -> MaterialTheme.colorScheme.onSurface
            },
          fontWeight =
            when {
              isDestructive || isSelected || isChildSelected || hasChildren -> FontWeight.SemiBold
              else -> FontWeight.Normal
            },
          modifier = Modifier.weight(1f),
        )
        if (hasChildren) {
          Icon(
            imageVector =
              if (isExpanded) Icons.Filled.KeyboardArrowDown
              else Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = if (isExpanded) "Collapse ${item.title}" else "Expand ${item.title}",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }

    if (hasChildren) {
      AnimatedVisibility(
        visible = isExpanded,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
      ) {
        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .padding(vertical = 2.dp),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          item.children.forEach { child ->
            ExpandableDrawerItem(
              item = child,
              currentRoute = currentRoute,
              expandedMap = expandedMap,
              onToggleExpand = onToggleExpand,
              onLeafClick = onLeafClick,
              depth = depth + 1,
            )
          }
        }
      }
    }
  }
}
