package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dataset
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Support
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.auth.domain.model.AuthSession
import com.example.ui.LwflowRoutes

data class DrawerMenuItem(
  val id: String,
  val title: String,
  val icon: ImageVector,
  val route: String? = null,
  val requiredRole: String? = null,
  val children: List<DrawerMenuItem> = emptyList(),
)

/**
 * Finds all ancestor parent IDs whose subtree contains [targetRoute] so deep links and
 * route selection automatically expand the parent chain.
 */
fun findAncestorIdsForRoute(
  items: List<DrawerMenuItem>,
  targetRoute: String?,
): Set<String> {
  if (targetRoute.isNullOrBlank()) return emptySet()
  val result = mutableSetOf<String>()

  fun dfs(item: DrawerMenuItem, ancestors: List<String>) {
    if (item.route == targetRoute && item.children.isEmpty()) {
      result.addAll(ancestors)
    }
    for (child in item.children) {
      dfs(child, ancestors + item.id)
    }
  }

  items.forEach { dfs(it, emptyList()) }
  return result
}

/**
 * Exact 24 non-duplicate left drawer items per Android Master Prompt Section 5.3 with
 * rich 2-4 level nested hierarchies. Never duplicates the 5 bottom navigation tabs
 * (Home, Workflows, AI, Chrome, App Integration Hub).
 */
fun getExactDrawerMenuTree(): List<DrawerMenuItem> =
  listOf(
    DrawerMenuItem(
      id = "workspace_switcher",
      title = "Workspace Switcher",
      icon = Icons.Filled.SwapHoriz,
      children =
        listOf(
          DrawerMenuItem("ws_current", "Active Workspace", Icons.Filled.Work, LwflowRoutes.WORKSPACE),
          DrawerMenuItem("ws_switch", "Other Workspaces", Icons.Filled.SwapHoriz, LwflowRoutes.TEAM_GOVERNANCE),
          DrawerMenuItem("ws_create", "Create Workspace", Icons.Filled.AddCircleOutline, LwflowRoutes.WORKSPACE),
        ),
    ),
    DrawerMenuItem(
      id = "workspace_mgmt",
      title = "Workspace Management",
      icon = Icons.Filled.Work,
      children =
        listOf(
          DrawerMenuItem("ws_overview", "Workspace Overview", Icons.Filled.Work, LwflowRoutes.TEAM_GOVERNANCE),
          DrawerMenuItem("ws_settings_leaf", "Workspace Settings", Icons.Filled.Settings, LwflowRoutes.WORKSPACE),
          DrawerMenuItem("ws_activity", "Workspace Activity", Icons.Filled.History, LwflowRoutes.EXECUTIONS),
        ),
    ),
    DrawerMenuItem(
      id = "team",
      title = "Team Members",
      icon = Icons.Filled.People,
      children =
        listOf(
          DrawerMenuItem("team_all", "All Members", Icons.Filled.People, LwflowRoutes.TEAM_GOVERNANCE),
          DrawerMenuItem("team_invite", "Invite Member", Icons.Filled.PersonAdd, LwflowRoutes.TEAM_GOVERNANCE),
        ),
    ),
    DrawerMenuItem(
      id = "roles",
      title = "Roles & Permissions",
      icon = Icons.Filled.Security,
      children =
        listOf(
          DrawerMenuItem("roles_list", "Roles", Icons.Filled.Security, LwflowRoutes.TEAM_GOVERNANCE),
          DrawerMenuItem("roles_matrix", "Permission Matrix", Icons.Filled.Tune, LwflowRoutes.TEAM_GOVERNANCE),
        ),
    ),
    DrawerMenuItem(
      id = "credentials",
      title = "Credentials & Secrets Vault",
      icon = Icons.Filled.Lock,
      children =
        listOf(
          DrawerMenuItem("cred_vault", "All Credentials", Icons.Filled.Lock, LwflowRoutes.CREDENTIALS),
          DrawerMenuItem("cred_oauth", "OAuth Connections", Icons.Filled.Hub, LwflowRoutes.INTEGRATIONS),
          DrawerMenuItem("cred_keys", "API Keys", Icons.Filled.Key, LwflowRoutes.CREDENTIALS),
          DrawerMenuItem("cred_audit", "Credential Audit History", Icons.Filled.Security, LwflowRoutes.CREDENTIALS),
        ),
    ),
    DrawerMenuItem(
      id = "variables",
      title = "Variables & Environments",
      icon = Icons.Filled.Layers,
      children =
        listOf(
          DrawerMenuItem("vars_workspace", "Workspace Variables", Icons.Filled.Layers, LwflowRoutes.TEAM_GOVERNANCE),
          DrawerMenuItem(
            id = "vars_envs",
            title = "Environments",
            icon = Icons.Filled.Tune,
            children =
              listOf(
                DrawerMenuItem("env_dev", "Development", Icons.Filled.Code, LwflowRoutes.TEAM_GOVERNANCE),
                DrawerMenuItem("env_staging", "Testing", Icons.Filled.Tune, LwflowRoutes.TEAM_GOVERNANCE),
                DrawerMenuItem("env_prod", "Production", Icons.Filled.Security, LwflowRoutes.TEAM_GOVERNANCE),
              ),
          ),
        ),
    ),
    DrawerMenuItem(
      id = "folders",
      title = "Folders & Projects",
      icon = Icons.Filled.Folder,
      children =
        listOf(
          DrawerMenuItem("folders_all", "All Folders", Icons.Filled.Folder, LwflowRoutes.TEAM_GOVERNANCE),
          DrawerMenuItem("folders_projects", "Active Workflows", Icons.Filled.Work, LwflowRoutes.WORKFLOWS),
        ),
    ),
    DrawerMenuItem(
      id = "mcp",
      title = "MCP Server Manager",
      icon = Icons.Filled.Hub,
      children =
        listOf(
          DrawerMenuItem("mcp_servers", "Connected Servers", Icons.Filled.Hub, LwflowRoutes.MCP_HUB),
          DrawerMenuItem("mcp_tools", "Available Tools", Icons.Filled.Code, LwflowRoutes.MCP_HUB),
        ),
    ),
    DrawerMenuItem(
      id = "webhooks",
      title = "Webhooks",
      icon = Icons.Filled.Webhook,
      children =
        listOf(
          DrawerMenuItem("wh_incoming", "Incoming Webhooks", Icons.Filled.Webhook, LwflowRoutes.DEVELOPER_TOOLS),
          DrawerMenuItem("wh_outgoing", "Outgoing Webhooks", Icons.Filled.SwapHoriz, LwflowRoutes.CUSTOM_INTEGRATIONS),
          DrawerMenuItem("wh_deliveries", "Delivery History", Icons.Filled.History, LwflowRoutes.EXECUTIONS),
        ),
    ),
    DrawerMenuItem(
      id = "custom_node",
      title = "Custom Node Builder",
      icon = Icons.Filled.Code,
      children =
        listOf(
          DrawerMenuItem("cnb_mine", "My Custom Nodes", Icons.Filled.Code, LwflowRoutes.CUSTOM_INTEGRATIONS),
          DrawerMenuItem("cnb_create", "Create Node", Icons.Filled.AddCircleOutline, LwflowRoutes.CUSTOM_INTEGRATIONS),
          DrawerMenuItem("cnb_media_studio", "AI Media Studio", Icons.Filled.AutoAwesome, LwflowRoutes.AI_MEDIA_STUDIO),
        ),
    ),
    DrawerMenuItem(
      id = "api_console",
      title = "API Developer Console",
      icon = Icons.Filled.Api,
      children =
        listOf(
          DrawerMenuItem("api_overview", "API Overview", Icons.Filled.Api, LwflowRoutes.DEVELOPER_TOOLS),
          DrawerMenuItem("api_terminal", "Linux Sandbox Terminal", Icons.Filled.Terminal, LwflowRoutes.TERMINAL),
          DrawerMenuItem("api_keys", "API Keys", Icons.Filled.Key, LwflowRoutes.DEVELOPER_TOOLS),
          DrawerMenuItem("api_docs", "API Documentation", Icons.Filled.Description, LwflowRoutes.DEVELOPER_TOOLS),
        ),
    ),
    DrawerMenuItem(
      id = "data_sources",
      title = "Data Sources",
      icon = Icons.Filled.Dataset,
      children =
        listOf(
          DrawerMenuItem("ds_connected", "Connected Sources", Icons.Filled.Dataset, LwflowRoutes.DEVELOPER_TOOLS),
          DrawerMenuItem("ds_files", "Files", Icons.Filled.Folder, LwflowRoutes.INTEGRATIONS),
        ),
    ),
    DrawerMenuItem(
      id = "executions",
      title = "Execution Logs",
      icon = Icons.Filled.History,
      children =
        listOf(
          DrawerMenuItem("exec_all", "All Logs", Icons.Filled.History, LwflowRoutes.EXECUTIONS),
          DrawerMenuItem(
            id = "exec_errors",
            title = "Error Diagnostics",
            icon = Icons.Filled.ErrorOutline,
            children =
              listOf(
                DrawerMenuItem(
                  id = "exec_recovery_modes",
                  title = "Recovery Actions",
                  icon = Icons.Filled.Tune,
                  children =
                    listOf(
                      DrawerMenuItem("exec_ai_fix", "AI Fix Suggestions", Icons.Filled.Code, LwflowRoutes.EXECUTIONS),
                      DrawerMenuItem("exec_ai_assistant", "AI Execution Assistant", Icons.Filled.BugReport, LwflowRoutes.AI_EXECUTION_ASSISTANT),
                      DrawerMenuItem("exec_manual_fix", "Approvals Center", Icons.Filled.Settings, LwflowRoutes.APPROVALS),
                    ),
                ),
              ),
          ),
        ),
    ),
    DrawerMenuItem(
      id = "analytics",
      title = "Analytics & Reports",
      icon = Icons.Filled.Analytics,
      children =
        listOf(
          DrawerMenuItem("an_overview", "Overview", Icons.Filled.Analytics, LwflowRoutes.DEVELOPER_TOOLS),
          DrawerMenuItem("an_workflows", "Workflow Analytics", Icons.Filled.History, LwflowRoutes.EXECUTIONS),
        ),
    ),
    DrawerMenuItem(
      id = "notifications",
      title = "Notifications Center",
      icon = Icons.Filled.Notifications,
      children =
        listOf(
          DrawerMenuItem("notif_all", "All Notifications", Icons.Filled.Notifications, LwflowRoutes.SUPPORT_INFO),
          DrawerMenuItem("notif_prefs", "Notification Preferences", Icons.Filled.Tune, LwflowRoutes.WORKSPACE),
        ),
    ),
    DrawerMenuItem(
      id = "schedules",
      title = "Schedules & History",
      icon = Icons.Filled.Schedule,
      children =
        listOf(
          DrawerMenuItem("sch_workflows", "Scheduled Workflows", Icons.Filled.Schedule, LwflowRoutes.DEVELOPER_TOOLS),
          DrawerMenuItem("sch_past", "Past Runs", Icons.Filled.History, LwflowRoutes.EXECUTIONS),
        ),
    ),
    DrawerMenuItem(
      id = "settings",
      title = "Settings",
      icon = Icons.Filled.Settings,
      children =
        listOf(
          DrawerMenuItem("set_general", "General", Icons.Filled.Settings, LwflowRoutes.WORKSPACE),
          DrawerMenuItem("set_security", "Security & Approvals", Icons.Filled.Security, LwflowRoutes.APPROVALS),
        ),
    ),
    DrawerMenuItem(
      id = "appearance",
      title = "Appearance & Themes",
      icon = Icons.Filled.Palette,
      children =
        listOf(
          DrawerMenuItem("thm_studio", "Theme Studio", Icons.Filled.Palette, LwflowRoutes.THEME_STUDIO),
          DrawerMenuItem("thm_light", "Light Theme", Icons.Filled.LightMode, LwflowRoutes.THEME_STUDIO),
          DrawerMenuItem("thm_dark", "Dark Theme", Icons.Filled.DarkMode, LwflowRoutes.THEME_STUDIO),
        ),
    ),
    DrawerMenuItem(
      id = "docs",
      title = "Documentation & Help",
      icon = Icons.AutoMirrored.Filled.Help,
      children =
        listOf(
          DrawerMenuItem("doc_guide", "Getting Started", Icons.AutoMirrored.Filled.Help, LwflowRoutes.SUPPORT_INFO),
          DrawerMenuItem("doc_notes", "Release Notes", Icons.Filled.Description, LwflowRoutes.SUPPORT_INFO),
        ),
    ),
    DrawerMenuItem(
      id = "support",
      title = "Support Center",
      icon = Icons.Filled.Support,
      children =
        listOf(
          DrawerMenuItem("sup_contact", "Contact Support", Icons.Filled.Support, LwflowRoutes.SUPPORT_INFO),
          DrawerMenuItem("sup_bug", "Report a Bug", Icons.Filled.BugReport, LwflowRoutes.SUPPORT_INFO),
        ),
    ),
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
  activeWorkspaceName: String = "Default Workspace",
  activeEnvironment: String = "production",
  onNavigate: (String) -> Unit,
  onResetOrSignOut: () -> Unit,
  content: @Composable () -> Unit,
) {
  val menuItems = remember { getExactDrawerMenuTree() }
  val expandedSetSaver = remember {
    listSaver<Set<String>, String>(
      save = { it.toList() },
      restore = { it.toSet() },
    )
  }
  var expandedIds by rememberSaveable(stateSaver = expandedSetSaver) {
    mutableStateOf(emptySet())
  }
  val listState: LazyListState = rememberLazyListState()
  var showLogoutDialog by remember { mutableStateOf(false) }

  // Automatically expand ancestors when navigating to a nested route / deep link
  LaunchedEffect(currentRoute) {
    val ancestors = findAncestorIdsForRoute(menuItems, currentRoute)
    if (ancestors.isNotEmpty()) {
      expandedIds = expandedIds + ancestors
    }
  }

  ModalNavigationDrawer(
    drawerState = drawerState,
    drawerContent = {
      ModalDrawerSheet(
        modifier = Modifier.width(320.dp),
        drawerContainerColor = MaterialTheme.colorScheme.surface,
      ) {
        Column(
          modifier =
            Modifier
              .fillMaxHeight()
              .statusBarsPadding()
              .navigationBarsPadding()
              .padding(top = 12.dp, bottom = 10.dp),
        ) {
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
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
                text = "AI Automation Platform",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          WorkspaceSelector(
            workspaceName = activeWorkspaceName,
            environment = activeEnvironment,
            onClick = { onNavigate(LwflowRoutes.WORKSPACE) },
          )

          HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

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
              ExpandableMenuItem(
                item = item,
                currentRoute = currentRoute,
                expandedIds = expandedIds,
                onToggleExpand = { id ->
                  expandedIds = if (id in expandedIds) expandedIds - id else expandedIds + id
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

          HorizontalDivider(modifier = Modifier.padding(top = 6.dp, bottom = 8.dp))

          DrawerProfileFooter(
            displayName = session.user.displayName,
            email = session.user.email ?: "operator@lwflow.local",
            photoUrl = session.user.photoUrl,
            isSignedIn = !session.isLocalSandbox,
            onClick = { onNavigate(LwflowRoutes.WORKSPACE) },
          )
        }
      }
    },
    content = content,
  )

  if (showLogoutDialog) {
    LogoutConfirmationDialog(
      isSignedIn = !session.isLocalSandbox,
      onDismiss = { showLogoutDialog = false },
      onConfirm = {
        showLogoutDialog = false
        onResetOrSignOut()
      },
    )
  }
}

@Composable
fun WorkspaceSelector(
  workspaceName: String,
  environment: String,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier =
      Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 6.dp)
        .defaultMinSize(minHeight = 52.dp)
        .testTag("workspace_selector_card")
        .semantics { contentDescription = "Active workspace $workspaceName in $environment environment" },
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Filled.Work,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(20.dp),
      )
      Spacer(Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = workspaceName,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "Env: $environment",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
        )
      }
      Icon(
        imageVector = Icons.Filled.SwapHoriz,
        contentDescription = "Switch workspace",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
fun DrawerProfileFooter(
  displayName: String,
  email: String,
  photoUrl: String? = null,
  isSignedIn: Boolean = false,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    color = Color.Transparent,
    shape = MaterialTheme.shapes.small,
    modifier =
      Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp)
        .defaultMinSize(minHeight = 48.dp)
        .testTag("drawer_profile_footer"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (!photoUrl.isNullOrBlank()) {
        AsyncImage(
          model = photoUrl,
          contentDescription = "Operator photo",
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(32.dp).clip(CircleShape),
        )
      } else {
        Icon(
          imageVector = Icons.Filled.AccountCircle,
          contentDescription = "Operator profile",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(30.dp),
        )
      }
      Spacer(Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = displayName,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          StatusPill(
            label = if (isSignedIn) "Synced" else "Guest",
            tone = if (isSignedIn) PillTone.SUCCESS else PillTone.NEUTRAL,
          )
        }
        Text(
          text = email,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun LogoutConfirmationDialog(
  isSignedIn: Boolean = false,
  onDismiss: () -> Unit,
  onConfirm: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (isSignedIn) "Sign Out?" else "Reset Local Appearance?") },
    text = {
      Text(
        if (isSignedIn) {
          "Signing out switches LWflow back to Guest Local Mode while keeping your local workspace intact."
        } else {
          "Confirming will restore Dark Glass theme defaults and return to the Home dashboard."
        }
      )
    },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        modifier = Modifier.testTag("logout_confirm_button"),
      ) {
        Text(if (isSignedIn) "Sign Out" else "Confirm Reset")
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("logout_cancel_button"),
      ) {
        Text("Cancel")
      }
    },
  )
}

@Composable
private fun ExpandableMenuItem(
  item: DrawerMenuItem,
  currentRoute: String?,
  expandedIds: Set<String>,
  onToggleExpand: (String) -> Unit,
  onLeafClick: (DrawerMenuItem) -> Unit,
  depth: Int,
) {
  val hasChildren = item.children.isNotEmpty()
  val isExpanded = item.id in expandedIds
  val isSelected = item.route != null && currentRoute == item.route && !hasChildren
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
        if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        else Color.Transparent,
      shape = MaterialTheme.shapes.small,
      modifier =
        Modifier
          .fillMaxWidth()
          .defaultMinSize(minHeight = 48.dp)
          .padding(start = (depth * 14).dp)
          .testTag("drawer_item_${item.id}")
          .semantics {
            contentDescription =
              if (hasChildren) {
                "${item.title}, ${if (isExpanded) "expanded" else "collapsed"}"
              } else {
                item.title
              }
          },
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
              isSelected -> MaterialTheme.colorScheme.primary
              else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
          modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
          text = item.title,
          style = MaterialTheme.typography.bodyMedium,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          color =
            when {
              isDestructive -> MaterialTheme.colorScheme.error
              isSelected -> MaterialTheme.colorScheme.primary
              else -> MaterialTheme.colorScheme.onSurface
            },
          fontWeight =
            when {
              isDestructive || isSelected || hasChildren -> FontWeight.SemiBold
              else -> FontWeight.Normal
            },
          modifier = Modifier.weight(1f),
        )
        if (hasChildren) {
          Spacer(Modifier.width(6.dp))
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
            ExpandableMenuItem(
              item = child,
              currentRoute = currentRoute,
              expandedIds = expandedIds,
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
