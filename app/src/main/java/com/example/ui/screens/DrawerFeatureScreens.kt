package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dataset
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Webhook
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AppFontChoice
import com.example.domain.model.ThemePreference
import com.example.domain.model.UiState
import com.example.domain.model.WorkflowNodeType
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.JsonCodeBlock
import com.example.ui.components.MetricTile
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.library.buttons.LwflowButton
import com.example.ui.library.charts.LwflowBarChart
import com.example.ui.library.charts.LwflowChartContainer
import com.example.ui.library.charts.LwflowChartPoint
import com.example.ui.library.icons.LwflowIcons
import com.example.ui.library.layout.LwflowSection
import com.example.ui.library.variants.LwflowSize
import com.example.ui.library.variants.LwflowVariant
import com.example.ui.theme.LwflowThemeCatalog
import com.example.ui.viewmodel.WorkspaceDashboardSnapshot
import kotlin.math.roundToInt

// =========================================================================
// 1. TEAM, GOVERNANCE, VARIABLES & FOLDERS
// =========================================================================

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TeamAndGovernanceScreen(
  dashboardState: UiState<WorkspaceDashboardSnapshot>,
  activeEnvironment: String,
  envVariables: Map<String, String>,
  workflowFolders: Map<String, String>,
  onSwitchEnvironment: (String) -> Unit,
  onUpsertEnvVariable: (String, String) -> Unit,
  onRemoveEnvVariable: (String) -> Unit,
  onSwitchWorkspace: (String) -> Unit,
  onOpenWorkflows: () -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)
  var varKey by remember { mutableStateOf("") }
  var varValue by remember { mutableStateOf("") }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      TopAppBar(
        title = { Text("Governance & Environments", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { innerPadding ->
    when (dashboardState) {
      is UiState.Loading -> {
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      }
      is UiState.Error -> {
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(20.dp), contentAlignment = Alignment.Center) {
          ErrorStateCard(message = dashboardState.message)
        }
      }
      is UiState.Success -> {
        val data = dashboardState.data
        val groupedFolders =
          remember(data.workflows, workflowFolders) {
            data.workflows.groupBy { wf -> workflowFolders[wf.workflowId]?.ifBlank { "Unassigned" } ?: "Unassigned" }
          }

        Box(modifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding).imePadding(), contentAlignment = Alignment.TopCenter) {
          LazyColumn(
            modifier = Modifier.widthIn(max = 880.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            // Workspaces & Access
            item {
              Card(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.People, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Workspaces & Team Access", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  }
                  data.workspaces.forEach { ws ->
                    val current = ws.workspaceId == data.activeWorkspace.workspaceId
                    Surface(
                      onClick = { onSwitchWorkspace(ws.workspaceId) },
                      color = if (current) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceVariant,
                      shape = MaterialTheme.shapes.small,
                    ) {
                      Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Column {
                          Text(ws.name, fontWeight = FontWeight.SemiBold)
                          Text("Environment: ${ws.environmentLabel} • Role: ${ws.role}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (current) StatusPill("Active", PillTone.SUCCESS)
                      }
                    }
                  }
                }
              }
            }

            // RBAC Matrix
            item {
              Card(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(8.dp))
                    Text("Roles & Permissions Matrix", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  }
                  listOf(
                    "Owner" to "Full access to workflows, secrets vault, billing, and role assignment",
                    "Admin" to "Manage workflows, AI agents, MCP servers, and environment variables",
                    "Builder" to "Create/edit drafts, run test previews, view redacted logs",
                    "Viewer" to "Read-only access to workflow graphs and execution summaries",
                  ).forEach { (role, scope) ->
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(role, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(scope, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      }
                      if (data.activeWorkspace.role.equals(role, ignoreCase = true)) {
                        StatusPill("You", PillTone.PRIMARY)
                      }
                    }
                  }
                }
              }
            }

            // Environment & Variables
            item {
              Card(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Text("Runtime Environment & Variables", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("sandbox", "staging", "production").forEach { env ->
                      FilterChip(
                        selected = activeEnvironment.equals(env, ignoreCase = true),
                        onClick = { onSwitchEnvironment(env) },
                        label = { Text(env.uppercase()) },
                        modifier = Modifier.testTag("env_chip_$env"),
                      )
                    }
                  }
                  OutlinedTextField(
                    value = varKey,
                    onValueChange = { varKey = it },
                    label = { Text("Variable Key (e.g. SLACK_CHANNEL_ID)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                  )
                  OutlinedTextField(
                    value = varValue,
                    onValueChange = { varValue = it },
                    label = { Text("Variable Value") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                  )
                  Button(
                    onClick = {
                      onUpsertEnvVariable(varKey, varValue)
                      varKey = ""
                      varValue = ""
                    },
                    enabled = varKey.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                  ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Variable")
                  }
                  if (envVariables.isNotEmpty()) {
                    envVariables.entries.forEach { (k, v) ->
                      Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {
                        Row(
                          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                          horizontalArrangement = Arrangement.SpaceBetween,
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          Column(modifier = Modifier.weight(1f)) {
                            Text(k, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text(v, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                          }
                          IconButton(onClick = { onRemoveEnvVariable(k) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete variable")
                          }
                        }
                      }
                    }
                  }
                }
              }
            }

            // Folders & Projects
            item {
              Card(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Icon(Icons.Default.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                      Spacer(Modifier.width(8.dp))
                      Text("Folders & Projects (${groupedFolders.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = onOpenWorkflows) { Text("Organize") }
                  }
                  groupedFolders.forEach { (folder, list) ->
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(folder, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                      StatusPill("${list.size} workflow(s)", PillTone.NEUTRAL)
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

// =========================================================================
// 2. DEVELOPER TOOLS (Webhooks, API Console, Data Sources, Analytics, Schedules)
// =========================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeveloperToolsScreen(
  dashboardState: UiState<WorkspaceDashboardSnapshot>,
  onOpenCustomIntegrations: () -> Unit,
  onOpenExecutions: () -> Unit,
  onOpenUiShowcase: () -> Unit = {},
  onCopied: () -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      TopAppBar(
        title = { Text("Developer & Analytics", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { innerPadding ->
    when (dashboardState) {
      is UiState.Loading -> {
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      }
      is UiState.Error -> {
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(20.dp), contentAlignment = Alignment.Center) {
          ErrorStateCard(message = dashboardState.message)
        }
      }
      is UiState.Success -> {
        val data = dashboardState.data
        val webhookWorkflows =
          remember(data.workflows) {
            data.workflows.filter { it.triggerType == WorkflowNodeType.TRIGGER_WEBHOOK.wireValue }
          }
        val scheduledWorkflows =
          remember(data.workflows) {
            data.workflows.filter { it.triggerType == WorkflowNodeType.TRIGGER_SCHEDULE.wireValue }
          }
        val totalRuns = data.executions.size
        val successRuns = data.metrics.succeededExecutions
        val successRatePct = if (totalRuns == 0) 100 else (successRuns * 100) / totalRuns
        val avgDurationMs =
          if (totalRuns == 0) 0 else (data.executions.sumOf { it.durationMs } / totalRuns).toInt()

        Box(modifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding).imePadding(), contentAlignment = Alignment.TopCenter) {
          LazyColumn(
            modifier = Modifier.widthIn(max = 880.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            // Analytics & Reports
            item {
              Card(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Icon(Icons.Default.Analytics, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                      Spacer(Modifier.width(8.dp))
                      Text("Analytics & Reports", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = onOpenExecutions) { Text("Logs") }
                  }
                  Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    MetricTile(
                      label = "Success Rate",
                      value = "$successRatePct%",
                      icon = Icons.Default.CheckCircle,
                      tone = PillTone.SUCCESS,
                      modifier = Modifier.weight(1f),
                    )
                    MetricTile(
                      label = "Avg Duration",
                      value = "${avgDurationMs}ms",
                      icon = Icons.Default.Schedule,
                      tone = PillTone.PRIMARY,
                      modifier = Modifier.weight(1f),
                    )
                  }
                  LwflowChartContainer(title = "Workspace Telemetry Snapshot") {
                    LwflowBarChart(
                      points =
                        listOf(
                          LwflowChartPoint("Workflows", data.workflows.size.toFloat()),
                          LwflowChartPoint("Runs", totalRuns.toFloat()),
                          LwflowChartPoint("Success", successRuns.toFloat()),
                          LwflowChartPoint("Plugins", data.connections.size.toFloat()),
                        ),
                      heightDp = 110,
                    )
                  }
                }
              }
            }

            // Developer-only UI Component Library Showcase Entry (23 Categories)
            item {
              LwflowSection(
                title = "LWflow UI Library (23 Categories)",
                subtitle = "Interactive developer catalog, variants, state rings & accessibility specs",
                icon = LwflowIcons.Palette,
                variant = LwflowVariant.FROSTED_GLASS,
              ) {
                LwflowButton(
                  label = "Open Component Showcase",
                  onClick = onOpenUiShowcase,
                  variant = LwflowVariant.PRIMARY,
                  size = LwflowSize.MD,
                  leadingIcon = LwflowIcons.Layers,
                  modifier = Modifier.fillMaxWidth().testTag("open_ui_showcase_button"),
                )
              }
            }

            // Webhooks & Schedules
            item {
              Card(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Icon(Icons.Default.Webhook, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                      Spacer(Modifier.width(8.dp))
                      Text("Webhooks (${webhookWorkflows.size}) & Schedules (${scheduledWorkflows.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = onOpenCustomIntegrations) { Text("HTTP Builder") }
                  }
                  if (webhookWorkflows.isEmpty() && scheduledWorkflows.isEmpty()) {
                    Text(
                      "No webhook or cron-scheduled triggers defined yet. Add one in the Workflow Editor.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  } else {
                    (webhookWorkflows + scheduledWorkflows).forEach { wf ->
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Column(modifier = Modifier.weight(1f)) {
                          Text(wf.name, fontWeight = FontWeight.SemiBold)
                          Text(wf.triggerType, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        StatusPill(wf.parsedStatus().label, PillTone.PRIMARY)
                      }
                    }
                  }
                }
              }
            }

            // API Developer Console
            item {
              Card(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Api, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("API Developer Console", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  }
                  JsonCodeBlock(
                    title = "WORKSPACE DISPATCH CURL TEMPLATE",
                    code =
                      "curl -X POST https://httpbin.org/post \\\n" +
                        "  -H \"Content-Type: application/json\" \\\n" +
                        "  -d '{\"workspaceId\":\"${data.activeWorkspace.workspaceId}\",\"event\":\"manual_dispatch\"}'",
                    onCopied = onCopied,
                  )
                }
              }
            }

            // Data Sources summary
            item {
              Card(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Dataset, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                    Spacer(Modifier.width(8.dp))
                    Text("Connected Data Sources", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  }
                  Text(
                    "Connected App Accounts: ${data.connections.size} • MCP Endpoints: ${data.mcpServers.size} • Custom Connectors: ${data.customIntegrations.size}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

// =========================================================================
// 3. APPEARANCE & THEME STUDIO (50 Presets + Fonts + Corner Radius)
// =========================================================================

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ThemeStudioScreen(
  themePreference: ThemePreference,
  selectedPresetId: String,
  fontChoice: AppFontChoice,
  cornerRadiusDp: Int,
  onSetThemePreference: (ThemePreference) -> Unit,
  onSetThemePresetId: (String) -> Unit,
  onSetFontChoice: (AppFontChoice) -> Unit,
  onSetCornerRadiusDp: (Int) -> Unit,
  onResetDefaults: () -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)
  var searchQuery by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf("All") }
  var previewFeedback by remember(selectedPresetId, fontChoice, cornerRadiusDp, themePreference) { mutableStateOf<String?>(null) }

  val categories =
    remember {
      listOf("All") + LwflowThemeCatalog.presets.map { it.category }.distinct()
    }
  val filteredPresets =
    remember(searchQuery, selectedCategory) {
      val q = searchQuery.trim().lowercase()
      LwflowThemeCatalog.presets.filter { preset ->
        val catOk = selectedCategory == "All" || preset.category == selectedCategory
        val queryOk = q.isEmpty() || preset.name.lowercase().contains(q) || preset.category.lowercase().contains(q)
        catOk && queryOk
      }
    }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      TopAppBar(
        title = { Text("Theme Studio (50 Presets)", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          TextButton(onClick = onResetDefaults, modifier = Modifier.testTag("theme_reset_button")) {
            Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Reset")
          }
        },
      )
    },
  ) { innerPadding ->
    Box(modifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding).imePadding(), contentAlignment = Alignment.TopCenter) {
      LazyColumn(
        modifier = Modifier.widthIn(max = 880.dp).fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Live Theme Preview Card
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                  Spacer(Modifier.width(8.dp))
                  Text(
                    text = LwflowThemeCatalog.findById(selectedPresetId).name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                }
                StatusPill("${cornerRadiusDp}dp • ${fontChoice.label}", PillTone.PRIMARY)
              }
              Text(
                text = "Live preview of your selected color tokens, typography scale, and rounded card surfaces.",
                style = MaterialTheme.typography.bodySmall,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                  onClick = {
                    val activePresetName = LwflowThemeCatalog.findById(selectedPresetId).name
                    previewFeedback = "Primary token active • $activePresetName (${cornerRadiusDp}dp, ${fontChoice.label})"
                  },
                  modifier = Modifier.testTag("theme_preview_primary_button"),
                ) { Text("Primary Action") }
                OutlinedButton(
                  onClick = {
                    val nextPref =
                      when (themePreference) {
                        ThemePreference.DARK -> ThemePreference.LIGHT
                        ThemePreference.LIGHT -> ThemePreference.SYSTEM
                        ThemePreference.SYSTEM -> ThemePreference.DARK
                      }
                    onSetThemePreference(nextPref)
                  },
                  modifier = Modifier.testTag("theme_preview_secondary_button"),
                ) { Text("Cycle Mode (${themePreference.name.lowercase().replaceFirstChar { it.uppercase() }})") }
              }
              previewFeedback?.let { feedback ->
                Text(
                  text = feedback,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.testTag("theme_preview_feedback"),
                )
              }
            }
          }
        }

        // Light / Dark / System + Typography + Corner Radius
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Text("Brightness Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemePreference.entries.forEach { pref ->
                  FilterChip(
                    selected = themePreference == pref,
                    onClick = { onSetThemePreference(pref) },
                    label = { Text(pref.name.lowercase().replaceFirstChar { it.uppercase() }) },
                  )
                }
              }

              Text("Typography Family", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AppFontChoice.entries.forEach { fc ->
                  FilterChip(
                    selected = fontChoice == fc,
                    onClick = { onSetFontChoice(fc) },
                    label = { Text(fc.label) },
                  )
                }
              }

              Text("Corner Radius: ${cornerRadiusDp}dp", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Slider(
                value = cornerRadiusDp.toFloat(),
                onValueChange = { onSetCornerRadiusDp(it.roundToInt()) },
                valueRange = 6f..26f,
              )
            }
          }
        }

        // Search & Category filter for 50 Themes
        item {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Search 50 themes (e.g. Glass, Dark, Ruby, Solar)") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("theme_search_input"),
          )
          Spacer(Modifier.height(8.dp))
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categories) { cat ->
              FilterChip(
                selected = selectedCategory == cat,
                onClick = { selectedCategory = cat },
                label = { Text(cat) },
              )
            }
          }
        }

        items(filteredPresets, key = { it.id }) { preset ->
          val isSelected = preset.id == selectedPresetId
          Card(
            modifier = Modifier.fillMaxWidth().clickable { onSetThemePresetId(preset.id) }.testTag("theme_preset_${preset.id}"),
            border =
              BorderStroke(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
              ),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                  listOf(preset.primaryHex, preset.secondaryHex, preset.tertiaryHex).forEach { hex ->
                    Box(
                      modifier =
                        Modifier.size(18.dp)
                          .clip(CircleShape)
                          .background(Color(hex))
                          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    )
                  }
                }
                Column {
                  Text(preset.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                  Text(preset.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
              }
              if (isSelected) {
                Icon(Icons.Default.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
              }
            }
          }
        }
      }
    }
  }
}

// =========================================================================
// 4. NOTIFICATIONS, DOCS, SUPPORT, ABOUT & BILLING
// =========================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupportAndInfoScreen(
  dashboardState: UiState<WorkspaceDashboardSnapshot>,
  onMarkNotificationsRead: () -> Unit,
  onOpenExecutionDetail: (String) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      TopAppBar(
        title = { Text("Notifications & Support", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { innerPadding ->
    when (dashboardState) {
      is UiState.Loading -> {
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      }
      is UiState.Error -> {
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(20.dp), contentAlignment = Alignment.Center) {
          ErrorStateCard(message = dashboardState.message)
        }
      }
      is UiState.Success -> {
        val data = dashboardState.data
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding).imePadding(), contentAlignment = Alignment.TopCenter) {
          LazyColumn(
            modifier = Modifier.widthIn(max = 880.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            // Notifications Center
            item {
              Card(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Icon(Icons.Default.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                      Spacer(Modifier.width(8.dp))
                      Text("Notifications Center (${data.notifications.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    if (data.notifications.any { it.unread }) {
                      TextButton(onClick = onMarkNotificationsRead) { Text("Mark all read") }
                    }
                  }
                  if (data.notifications.isEmpty()) {
                    EmptyStateCard(
                      icon = Icons.Default.Notifications,
                      title = "All caught up",
                      message = "Workflow execution alerts and failure diagnostics will appear here.",
                    )
                  } else {
                    data.notifications.take(10).forEach { alert ->
                      val execId = alert.targetRoute?.removePrefix("execution/")?.takeIf {
                        alert.targetRoute.startsWith("execution/") && it.isNotBlank()
                      }
                      Surface(
                        onClick = { if (execId != null) onOpenExecutionDetail(execId) },
                        enabled = execId != null,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                      ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(alert.title, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            if (alert.unread) StatusPill("New", PillTone.PRIMARY)
                          }
                          Text(alert.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                      }
                    }
                  }
                }
              }
            }

            // Documentation & Help
            item {
              Card(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.Help, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(8.dp))
                    Text("Documentation & Support Center", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  }
                  Text(
                    "1. Use the AI tab to describe workflows in plain English and review prompts before saving.\n" +
                      "2. Test every draft safely with Test Preview before turning it Active.\n" +
                      "3. Store tokens inside Credentials Vault using AES-256-GCM Android Keystore.\n" +
                      "4. Inspect failed runs via 'Fix with AI' or open the visual Editor directly.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }

            // Subscription & About
            item {
              Card(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Payment, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Subscription & Quotas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  }
                  Text(
                    "Workspace Plan: LWflow Workspace Pro (Direct Access Mode)\n" +
                      "Active Workflows: ${data.metrics.activeWorkflows} / Unlimited • Connected Apps: ${data.connections.size} • MCP Endpoints: ${data.mcpServers.size}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Spacer(Modifier.height(4.dp))
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(6.dp))
                    Text("About LWflow: Work Automation Platform v2.1", style = MaterialTheme.typography.labelMedium)
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
