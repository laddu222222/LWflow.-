package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoAwesomeMosaic
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Webhook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.ExecutionStatus
import com.example.domain.model.UiState
import com.example.domain.model.WorkflowExecution
import com.example.domain.model.WorkflowStatus
import com.example.domain.model.Workspace
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LwflowBrandMark
import com.example.ui.components.MetricTile
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.components.pillTone
import com.example.ui.viewmodel.WorkspaceDashboardSnapshot

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeDashboardScreen(
  dashboardState: UiState<WorkspaceDashboardSnapshot>,
  fallbackDisplayName: String,
  onOpenDrawer: () -> Unit,
  onNewWorkflow: (workspaceId: String) -> Unit,
  onOpenWorkflows: () -> Unit,
  onOpenTemplates: () -> Unit,
  onOpenIntegrations: () -> Unit,
  onOpenMcpHub: () -> Unit,
  onOpenCustomIntegrations: () -> Unit,
  onOpenAiAgents: () -> Unit,
  onOpenExecutionDetail: (String) -> Unit,
  onSwitchWorkspace: (String) -> Unit,
  onMarkNotificationsRead: () -> Unit,
  onOpenExecutions: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  var showWorkspacePicker by remember { mutableStateOf(false) }
  var showNotificationsSheet by remember { mutableStateOf(false) }

  Column(modifier = modifier.fillMaxSize()) {
    val snapshot = (dashboardState as? UiState.Success)?.data
    val unreadCount = snapshot?.notifications?.count { it.unread } ?: 0

    // Note per Master Prompt 5.3: Home header opens drawer via hamburger icon;
    // do not put a separate Settings gear in Home header since Settings is in drawer.
    TopAppBar(
      navigationIcon = {
        IconButton(
          onClick = onOpenDrawer,
          modifier = Modifier.testTag("home_drawer_button"),
        ) {
          Icon(Icons.Default.Menu, contentDescription = "Open navigation drawer")
        }
      },
      title = {
        Row(verticalAlignment = Alignment.CenterVertically) {
          LwflowBrandMark(size = 32.dp)
          Spacer(Modifier.width(10.dp))
          Column {
            Text(
              text = snapshot?.activeWorkspace?.name ?: "LWflow",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text =
                snapshot?.activeWorkspace?.let { "${it.environmentLabel.uppercase()} • ${it.role}" }
                  ?: "Automation Workspace",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      },
      actions = {
        if (snapshot != null) {
          IconButton(
            onClick = { showWorkspacePicker = true },
            modifier = Modifier.testTag("switch_workspace_button"),
          ) {
            Icon(Icons.Default.SwapHoriz, contentDescription = "Switch workspace")
          }
          IconButton(
            onClick = onOpenExecutions,
            modifier = Modifier.testTag("home_executions_button"),
          ) {
            Icon(Icons.Default.History, contentDescription = "Execution logs")
          }
          IconButton(
            onClick = { showNotificationsSheet = true },
            modifier = Modifier.testTag("notifications_button"),
          ) {
            BadgedBox(
              badge = {
                if (unreadCount > 0) {
                  Badge { Text(unreadCount.toString()) }
                }
              }
            ) {
              Icon(Icons.Default.Notifications, contentDescription = "Workspace alerts")
            }
          }
        }
      },
      colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
    )

    when (dashboardState) {
      is UiState.Loading -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      }
      is UiState.Error -> {
        Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
          ErrorStateCard(message = dashboardState.message)
        }
      }
      is UiState.Success -> {
        val data = dashboardState.data
        val draftCount = data.workflows.count { it.parsedStatus() == WorkflowStatus.DRAFT }
        val recentFailures = data.executions.filter { it.parsedStatus() == ExecutionStatus.FAILED }.take(3)
        val recentEdited = data.workflows.take(3)
        val recentRuns = data.executions.take(6)

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
          LazyColumn(
            modifier = Modifier.widthIn(max = 880.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            if (!data.isOnline || !data.isCloudBacked) {
              item {
                OfflineStatusBanner(
                  isOnline = data.isOnline,
                  isCloudBacked = data.isCloudBacked,
                )
              }
            }

            item {
              Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
              ) {
                Column(modifier = Modifier.padding(18.dp)) {
                  val operatorName = data.profile?.displayName?.ifBlank { fallbackDisplayName } ?: fallbackDisplayName
                  Text(
                    text = "Control Center • $operatorName",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  Spacer(Modifier.height(4.dp))
                  Text(
                    text = "${data.metrics.activeWorkflows} active automations • $draftCount draft(s) in ${data.activeWorkspace.name}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Spacer(Modifier.height(14.dp))
                  Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                      onClick = { onNewWorkflow(data.activeWorkspace.workspaceId) },
                      modifier = Modifier.weight(1f).height(48.dp).testTag("home_new_workflow_button"),
                    ) {
                      Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(Modifier.width(6.dp))
                      Text("Create Workflow")
                    }
                    OutlinedButton(
                      onClick = onOpenAiAgents,
                      modifier = Modifier.height(48.dp).testTag("home_describe_ai_button"),
                    ) {
                      Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(6.dp))
                      Text("Describe with AI")
                    }
                  }
                }
              }
            }

            // KPI Metrics Grid
            item {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                  MetricTile(
                    label = "Active / Total",
                    value = "${data.metrics.activeWorkflows} / ${data.metrics.totalWorkflows}",
                    icon = Icons.Default.AccountTree,
                    tone = PillTone.PRIMARY,
                    modifier = Modifier.weight(1f),
                  )
                  MetricTile(
                    label = "Drafts / Today",
                    value = "$draftCount / ${data.metrics.executionsToday}",
                    icon = Icons.Default.PlayArrow,
                    tone = PillTone.VIOLET,
                    modifier = Modifier.weight(1f),
                  )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                  MetricTile(
                    label = "Succeeded",
                    value = data.metrics.succeededExecutions.toString(),
                    icon = Icons.Default.CheckCircle,
                    tone = PillTone.SUCCESS,
                    modifier = Modifier.weight(1f),
                  )
                  MetricTile(
                    label = "Failed",
                    value = data.metrics.failedExecutions.toString(),
                    icon = Icons.Default.ErrorOutline,
                    tone = if (data.metrics.failedExecutions > 0) PillTone.ERROR else PillTone.NEUTRAL,
                    modifier = Modifier.weight(1f),
                  )
                }
              }
            }

            // Quick Actions (Section 5.2)
            item {
              Text(
                text = "Quick Actions & Modules",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
              )
              Spacer(Modifier.height(8.dp))
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                  QuickActionTile(
                    title = "Browse Templates",
                    subtitle = "Starter blueprints",
                    icon = Icons.Default.AutoAwesomeMosaic,
                    onClick = onOpenTemplates,
                    modifier = Modifier.weight(1f).testTag("quick_templates"),
                  )
                  QuickActionTile(
                    title = "Connect App",
                    subtitle = "${data.metrics.connectedApps} linked",
                    icon = Icons.Default.Extension,
                    onClick = onOpenIntegrations,
                    modifier = Modifier.weight(1f).testTag("quick_connect_app"),
                  )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                  QuickActionTile(
                    title = "View Errors",
                    subtitle = "${data.metrics.failedExecutions} recent issue(s)",
                    icon = Icons.Default.ErrorOutline,
                    onClick = onOpenExecutions,
                    modifier = Modifier.weight(1f).testTag("quick_view_errors"),
                  )
                  QuickActionTile(
                    title = "MCP Servers",
                    subtitle = "${data.metrics.mcpServersCount} registered",
                    icon = Icons.Default.Hub,
                    onClick = onOpenMcpHub,
                    modifier = Modifier.weight(1f).testTag("quick_mcp_hub"),
                  )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                  QuickActionTile(
                    title = "HTTP & Webhooks",
                    subtitle = "${data.customIntegrations.size} custom APIs",
                    icon = Icons.Default.Webhook,
                    onClick = onOpenCustomIntegrations,
                    modifier = Modifier.weight(1f).testTag("quick_custom_api"),
                  )
                  QuickActionTile(
                    title = "AI & Agents",
                    subtitle = "${data.aiAgents.size} agent(s)",
                    icon = Icons.Default.AutoAwesome,
                    onClick = onOpenAiAgents,
                    modifier = Modifier.weight(1f).testTag("quick_ai_agents"),
                  )
                }
              }
            }

            // Integrations & Service Status Summary
            item {
              Card(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Text("Platform Health & Integrations", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                  FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                      label = if (data.isOnline) "Network: Online" else "Network: Offline",
                      tone = if (data.isOnline) PillTone.SUCCESS else PillTone.WARNING,
                    )
                    StatusPill(
                      label = "${data.connections.size} App Connections",
                      tone = PillTone.PRIMARY,
                    )
                    StatusPill(
                      label = "${data.mcpServers.size} MCP Endpoints",
                      tone = PillTone.VIOLET,
                    )
                    StatusPill(
                      label = "${data.aiAgents.size} AI Agents",
                      tone = PillTone.NEUTRAL,
                    )
                  }
                }
              }
            }

            if (recentEdited.isNotEmpty()) {
              item {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "Recently Edited Workflows",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                  )
                  TextButton(onClick = onOpenWorkflows) {
                    Text("All (${data.workflows.size})")
                  }
                }
              }
              items(recentEdited, key = { "recent_${it.workflowId}" }) { wf ->
                Card(
                  onClick = onOpenWorkflows,
                  modifier = Modifier.fillMaxWidth(),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(wf.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                      Text("${wf.nodeCount} step(s) • v${wf.version}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusPill(label = wf.parsedStatus().label, tone = wf.parsedStatus().pillTone())
                  }
                }
              }
            }

            if (recentFailures.isNotEmpty()) {
              item {
                Card(
                  modifier = Modifier.fillMaxWidth(),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                ) {
                  Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                      Spacer(Modifier.width(8.dp))
                      Text(
                        text = "Attention Needed (${recentFailures.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                      )
                    }
                    recentFailures.forEach { failedRun ->
                      Surface(
                        onClick = { onOpenExecutionDetail(failedRun.executionId) },
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                      ) {
                        Row(
                          modifier = Modifier.fillMaxWidth().padding(12.dp),
                          horizontalArrangement = Arrangement.SpaceBetween,
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          Column(modifier = Modifier.weight(1f)) {
                            Text(
                              text = failedRun.workflowName,
                              style = MaterialTheme.typography.labelLarge,
                              color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                              text = failedRun.errorSummary ?: "Execution failed",
                              style = MaterialTheme.typography.bodySmall,
                              color = MaterialTheme.colorScheme.error,
                              maxLines = 1,
                              overflow = TextOverflow.Ellipsis,
                            )
                          }
                          Spacer(Modifier.width(8.dp))
                          Text(
                            text = "Fix / Inspect",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                          )
                        }
                      }
                    }
                  }
                }
              }
            }

            item {
              Text(
                text = "Recent Execution Activity",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
              )
            }

            if (recentRuns.isEmpty()) {
              item {
                EmptyStateCard(
                  icon = Icons.Default.PlayArrow,
                  title = "No workflow runs yet",
                  message = "Describe an automation with AI or build a visual graph and run Test Preview to see traces here.",
                  actionLabel = "Create First Workflow",
                  onAction = { onNewWorkflow(data.activeWorkspace.workspaceId) },
                )
              }
            } else {
              items(recentRuns, key = { it.executionId }) { exec ->
                ExecutionSummaryRow(exec = exec, onClick = { onOpenExecutionDetail(exec.executionId) })
              }
            }
          }
        }

        if (showWorkspacePicker) {
          WorkspaceSwitchDialog(
            workspaces = data.workspaces,
            activeWorkspaceId = data.activeWorkspace.workspaceId,
            onSelect = { wsId ->
              onSwitchWorkspace(wsId)
              showWorkspacePicker = false
            },
            onDismiss = { showWorkspacePicker = false },
          )
        }

        if (showNotificationsSheet) {
          ModalBottomSheet(
            onDismissRequest = {
              if (unreadCount > 0) onMarkNotificationsRead()
              showNotificationsSheet = false
            }
          ) {
            Column(
              modifier =
                Modifier.fillMaxWidth()
                  .verticalScroll(rememberScrollState())
                  .navigationBarsPadding()
                  .padding(horizontal = 20.dp, vertical = 12.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Workspace Alerts",
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                )
                if (unreadCount > 0) {
                  TextButton(onClick = onMarkNotificationsRead) {
                    Text("Mark all read")
                  }
                }
              }
              if (data.notifications.isEmpty()) {
                Text(
                  text = "No alerts yet. Failed execution previews and system diagnostics appear here.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              } else {
                data.notifications.take(15).forEach { alert ->
                  val targetExecId = alert.targetRoute?.removePrefix("execution/")?.takeIf {
                    alert.targetRoute.startsWith("execution/") && it.isNotBlank()
                  }
                  Card(
                    onClick = {
                      if (targetExecId != null) {
                        if (unreadCount > 0) onMarkNotificationsRead()
                        showNotificationsSheet = false
                        onOpenExecutionDetail(targetExecId)
                      }
                    },
                    enabled = targetExecId != null,
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                  ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Text(
                          alert.title,
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.SemiBold,
                          modifier = Modifier.weight(1f),
                        )
                        if (alert.unread) {
                          StatusPill(label = "New", tone = PillTone.PRIMARY)
                        }
                      }
                      Spacer(Modifier.height(2.dp))
                      Text(alert.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      if (targetExecId != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                          text = "Tap to inspect execution trace",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.primary,
                        )
                      }
                    }
                  }
                }
              }
              Spacer(Modifier.height(16.dp))
            }
          }
        }
      }
    }
  }
}

@Composable
private fun QuickActionTile(
  title: String,
  subtitle: String,
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  FilledTonalButton(
    onClick = onClick,
    modifier = modifier.height(68.dp),
    shape = MaterialTheme.shapes.medium,
    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
      Spacer(Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
    }
  }
}

@Composable
fun ExecutionSummaryRow(
  exec: WorkflowExecution,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val status = exec.parsedStatus()
  val mode = exec.parsedMode()
  Card(
    onClick = onClick,
    modifier = modifier.fillMaxWidth().testTag("execution_row_${exec.executionId}"),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = exec.workflowName,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          StatusPill(label = status.label, tone = status.pillTone())
          StatusPill(label = mode.label, tone = mode.pillTone())
          Text(
            text = "${exec.durationMs}ms",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (!exec.errorSummary.isNullOrBlank()) {
          Spacer(Modifier.height(4.dp))
          Text(
            text = exec.errorSummary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      Text(
        text = "${exec.nodeResults.size} step(s)",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
      )
    }
  }
}

@Composable
private fun WorkspaceSwitchDialog(
  workspaces: List<Workspace>,
  activeWorkspaceId: String,
  onSelect: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Switch Workspace") },
    text = {
      Column(
        modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        workspaces.forEach { ws ->
          val isCurrent = ws.workspaceId == activeWorkspaceId
          Surface(
            onClick = { onSelect(ws.workspaceId) },
            color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
            shape = MaterialTheme.shapes.small,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(ws.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text("${ws.environmentLabel} • ${ws.role}", style = MaterialTheme.typography.bodySmall)
              }
              if (isCurrent) {
                StatusPill(label = "Active", tone = PillTone.SUCCESS)
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    },
  )
}
