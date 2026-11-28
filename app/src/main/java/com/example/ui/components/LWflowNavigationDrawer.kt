package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Dataset
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Language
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
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.DrawerState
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

fun getExactDrawerMenuTree(onNavigate: (String) -> Unit): List<DrawerMenuItem> =
  listOf(
    DrawerMenuItem("home", "Home", Icons.Outlined.Dashboard, LwflowRoutes.HOME, listOf(
      DrawerMenuItem("home_dashboard", "Dashboard", Icons.Outlined.Dashboard, LwflowRoutes.HOME),
      DrawerMenuItem("home_activity", "Recent Activity", Icons.Filled.History, LwflowRoutes.HOME),
      DrawerMenuItem("home_favorites", "Favorites", Icons.Filled.Work, LwflowRoutes.HOME)
    )),
    DrawerMenuItem("workflows", "Workflows", Icons.Outlined.AccountTree, LwflowRoutes.WORKFLOWS, listOf(
      DrawerMenuItem("workflows_all", "All Workflows", Icons.Outlined.AccountTree, LwflowRoutes.WORKFLOWS),
      DrawerMenuItem("workflows_create", "Create Workflow", Icons.Filled.Code, LwflowRoutes.WORKFLOW_EDITOR),
      DrawerMenuItem("workflows_executions", "Executions", Icons.Filled.History, LwflowRoutes.EXECUTIONS, listOf(
        DrawerMenuItem("exec_running", "Running", Icons.Filled.Schedule, LwflowRoutes.EXECUTIONS),
        DrawerMenuItem("exec_success", "Successful", Icons.Filled.History, LwflowRoutes.EXECUTIONS),
        DrawerMenuItem("exec_failed", "Failed", Icons.Filled.History, LwflowRoutes.EXECUTIONS)
      ))
    )),
    DrawerMenuItem("ai", "AI", Icons.Filled.AutoAwesome, LwflowRoutes.AI_AGENTS, listOf(
      DrawerMenuItem("ai_overview", "AI Overview", Icons.Filled.AutoAwesome, LwflowRoutes.AI_AGENTS),
      DrawerMenuItem("ai_agents", "AI Agents", Icons.Filled.Hub, LwflowRoutes.AI_AGENTS),
      DrawerMenuItem("ai_models", "AI Models", Icons.Filled.Layers, LwflowRoutes.AI_AGENTS)
    )),
    DrawerMenuItem("chrome", "Chrome", Icons.Filled.Language, LwflowRoutes.CHROME, listOf(
      DrawerMenuItem("chrome_dashboard", "Browser Dashboard", Icons.Filled.Language, LwflowRoutes.CHROME),
      DrawerMenuItem("chrome_profiles", "Browser Profiles", Icons.Filled.AccountCircle, LwflowRoutes.CHROME)
    )),
    DrawerMenuItem("integrations", "App Integration Hub", Icons.Outlined.Extension, LwflowRoutes.INTEGRATIONS, listOf(
      DrawerMenuItem("integrations_hub", "Discover Integrations", Icons.Outlined.Extension, LwflowRoutes.INTEGRATIONS),
      DrawerMenuItem("integrations_connected", "Connected Apps", Icons.Filled.Hub, LwflowRoutes.INTEGRATIONS),
      DrawerMenuItem("integrations_custom", "Custom API", Icons.Filled.Api, LwflowRoutes.CUSTOM_INTEGRATIONS)
    )),
    DrawerMenuItem("workspace_switcher", "Workspace Switcher", Icons.Filled.SwapHoriz, LwflowRoutes.WORKSPACE, listOf(
      DrawerMenuItem("ws_current", "Current Workspace", Icons.Filled.Work, LwflowRoutes.WORKSPACE),
      DrawerMenuItem("ws_other", "Other Workspaces", Icons.Filled.SwapHoriz, LwflowRoutes.WORKSPACE)
    )),
    DrawerMenuItem("workspace_mgmt", "Workspace Management", Icons.Filled.Work, LwflowRoutes.WORKSPACE, listOf(
      DrawerMenuItem("ws_settings", "Workspace Settings", Icons.Filled.Settings, LwflowRoutes.WORKSPACE)
    )),
    DrawerMenuItem("team", "Team Members", Icons.Filled.People, LwflowRoutes.WORKSPACE),
    DrawerMenuItem("roles", "Roles & Permissions", Icons.Filled.Security, LwflowRoutes.WORKSPACE),
    DrawerMenuItem("credentials", "Credentials & Secrets Vault", Icons.Filled.Lock, LwflowRoutes.CREDENTIALS, listOf(
      DrawerMenuItem("cred_vault", "All Credentials", Icons.Filled.Lock, LwflowRoutes.CREDENTIALS),
      DrawerMenuItem("cred_audit", "Credential Audit", Icons.Filled.History, LwflowRoutes.CREDENTIALS)
    )),
    DrawerMenuItem("variables", "Variables & Environments", Icons.Filled.Layers, LwflowRoutes.WORKSPACE),
    DrawerMenuItem("folders", "Folders & Projects", Icons.Filled.Folder, LwflowRoutes.WORKSPACE),
    DrawerMenuItem("mcp", "MCP Server Manager", Icons.Filled.Hub, LwflowRoutes.MCP_HUB, listOf(
      DrawerMenuItem("mcp_servers", "Connected Servers", Icons.Filled.Hub, LwflowRoutes.MCP_HUB),
      DrawerMenuItem("mcp_tools", "Available Tools", Icons.Filled.Code, LwflowRoutes.MCP_HUB)
    )),
    DrawerMenuItem("webhooks", "Webhooks", Icons.Filled.Webhook, LwflowRoutes.WORKSPACE),
    DrawerMenuItem("custom_node", "Custom Node Builder", Icons.Filled.Code, LwflowRoutes.CUSTOM_INTEGRATIONS),
    DrawerMenuItem("api_console", "API Developer Console", Icons.Filled.Api, LwflowRoutes.WORKSPACE),
    DrawerMenuItem("data_sources", "Data Sources", Icons.Filled.Dataset, LwflowRoutes.WORKSPACE),
    DrawerMenuItem("executions", "Execution Logs", Icons.Filled.History, LwflowRoutes.EXECUTIONS),
    DrawerMenuItem("analytics", "Analytics & Reports", Icons.Filled.Analytics, LwflowRoutes.WORKSPACE),
    DrawerMenuItem("notifications", "Notifications Center", Icons.Filled.Notifications, LwflowRoutes.HOME),
    DrawerMenuItem("schedules", "Schedules & History", Icons.Filled.Schedule, LwflowRoutes.WORKSPACE),
    DrawerMenuItem("settings", "Settings", Icons.Filled.Settings, LwflowRoutes.WORKSPACE),
    DrawerMenuItem("appearance", "Appearance & Themes", Icons.Filled.Palette, LwflowRoutes.WORKSPACE),
    DrawerMenuItem("docs", "Documentation & Help", Icons.Filled.Help, LwflowRoutes.WORKSPACE),
    DrawerMenuItem("support", "Support Center", Icons.Filled.Support, LwflowRoutes.WORKSPACE),
    DrawerMenuItem("about", "About LWflow", Icons.Filled.Info, LwflowRoutes.WORKSPACE),
    DrawerMenuItem("profile", "User Profile", Icons.Filled.AccountCircle, LwflowRoutes.WORKSPACE),
    DrawerMenuItem("billing", "Subscription & Billing", Icons.Filled.Payment, LwflowRoutes.WORKSPACE),
    DrawerMenuItem("logout", "Logout", Icons.AutoMirrored.Filled.ExitToApp, null)
  )

@Composable
fun LWflowNavigationDrawer(
  drawerState: DrawerState,
  currentRoute: String?,
  session: AuthSession,
  onNavigate: (String) -> Unit,
  onSignOut: () -> Unit,
  content: @Composable () -> Unit,
) {
  val menuItems = remember { getExactDrawerMenuTree(onNavigate) }
  val expandedState = remember { mutableStateMapOf<String, Boolean>() }
  var showLogoutDialog by remember { mutableStateOf(false) }

  ModalNavigationDrawer(
    drawerState = drawerState,
    drawerContent = {
      ModalDrawerSheet(
        modifier = Modifier.width(320.dp),
        drawerContainerColor = MaterialTheme.colorScheme.surface,
      ) {
        Column(
          modifier = Modifier
            .fillMaxHeight()
            .padding(vertical = 16.dp),
        ) {
          // Drawer Header
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            LwflowBrandMark(size = 36.dp)
            Spacer(Modifier.width(12.dp))
            Column {
              Text(
                text = "LWflow",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = session.user.displayName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Divider(modifier = Modifier.padding(vertical = 12.dp))

          // Menu Items List (Scrollable)
          LazyColumn(
            modifier = Modifier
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
                onLeafClick = { route ->
                  if (item.id == "logout") {
                    showLogoutDialog = true
                  } else if (route != null) {
                    onNavigate(route)
                  }
                },
                depth = 0,
              )
            }
          }

          Divider(modifier = Modifier.padding(vertical = 8.dp))

          // Footer Logout Action
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 4.dp)
              .clickable { showLogoutDialog = true }
              .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ExitToApp,
              contentDescription = "Logout",
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(12.dp))
            Text(
              text = "Logout",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.error,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    },
    content = content,
  )

  if (showLogoutDialog) {
    AlertDialog(
      onDismissRequest = { showLogoutDialog = false },
      title = { Text("Confirm Logout") },
      text = { Text("Are you sure you want to sign out of your LWflow workspace?") },
      confirmButton = {
        Button(
          onClick = {
            showLogoutDialog = false
            onSignOut()
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("logout_confirm_button"),
        ) {
          Text("Sign Out")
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
  onLeafClick: (String?) -> Unit,
  depth: Int,
) {
  val hasChildren = item.children.isNotEmpty()
  val isExpanded = expandedMap[item.id] == true
  val isSelected = item.route != null && currentRoute == item.route

  Column(modifier = Modifier.fillMaxWidth()) {
    Surface(
      onClick = {
        if (hasChildren) {
          onToggleExpand(item.id)
        } else {
          onLeafClick(item.route)
        }
      },
      color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else Color.Transparent,
      shape = MaterialTheme.shapes.small,
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = (depth * 16).dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = item.icon,
          contentDescription = null,
          tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
          text = item.title,
          style = MaterialTheme.typography.bodyMedium,
          color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
          fontWeight = if (isSelected || hasChildren) FontWeight.SemiBold else FontWeight.Normal,
          modifier = Modifier.weight(1f),
        )
        if (hasChildren) {
          Icon(
            imageVector = if (isExpanded) Icons.Filled.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = if (isExpanded) "Collapse" else "Expand",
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
          modifier = Modifier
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
