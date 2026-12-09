package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiPreferencesState
import com.example.domain.model.AiUsageStats
import com.example.domain.model.UiState
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.PillTone
import com.example.ui.components.PrimaryGradientButton
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.WorkspaceDashboardSnapshot

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiWorkspaceHubScreen(
  dashboardState: UiState<WorkspaceDashboardSnapshot>,
  aiModels: List<AiModelConfig>,
  aiPreferences: AiPreferencesState,
  aiUsageStats: AiUsageStats,
  onOpenWorkflowCreator: () -> Unit,
  onOpenAiChat: () -> Unit,
  onOpenPromptEnhancer: () -> Unit,
  onOpenAiAgents: () -> Unit,
  onOpenExecutionAssistant: () -> Unit,
  onOpenFieldAssistant: () -> Unit,
  onOpenModels: () -> Unit,
  onOpenMcpHub: () -> Unit,
  onOpenUsageAnalytics: () -> Unit,
  onOpenAiPreferences: () -> Unit,
  onBack: (() -> Unit)? = null,
  showTopBar: Boolean = true,
  modifier: Modifier = Modifier,
) {
  if (onBack != null) {
    BackHandler(onBack = onBack)
  }
  var showHelpDialog by remember { mutableStateOf(false) }

  val connectedModels = remember(aiModels) { aiModels.filter { it.isVerifiedConnected } }
  val activeDefault = remember(aiModels) { AiModelConfig.resolveDefaultModel(aiModels) }
  val activeProviderLabel =
    activeDefault?.let { "${it.resolvedProviderName.ifBlank { it.mode.label }} • ${it.modelName}" }
      ?: "Default: ${aiPreferences.defaultModelId}"
  val isAnyConnected = connectedModels.isNotEmpty()
  val snapshot = (dashboardState as? UiState.Success)?.data
  val mcpCount = snapshot?.mcpServers?.size ?: 0
  val agentsCount = snapshot?.aiAgents?.size ?: 0

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      if (showTopBar) {
        TopAppBar(
          colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
          navigationIcon = {
            if (onBack != null) {
              IconButton(onClick = onBack, modifier = Modifier.testTag("ai_hub_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
              }
            }
          },
          title = {
            Column {
              Text("Workspace Hub", fontWeight = FontWeight.Bold)
              Text(
                text = "Builders, agents, models & diagnostics",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          },
          actions = {
            IconButton(
              onClick = { showHelpDialog = true },
              modifier = Modifier.testTag("ai_hub_help_button"),
            ) {
              Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = "AI Workspace Help")
            }
            IconButton(
              onClick = onOpenAiPreferences,
              modifier = Modifier.testTag("ai_hub_settings_button"),
            ) {
              Icon(Icons.Default.Settings, contentDescription = "AI Preferences")
            }
          },
        )
      }
    },
  ) { innerPadding ->
    Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
      LazyColumn(
        modifier = Modifier.widthIn(max = 880.dp).fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // 1. AI Model Status Card (Honest live verification status, zero fake stats)
        item {
          LwflowGlassCard(
            highlightBorder = isAnyConnected,
            modifier = Modifier.fillMaxWidth().testTag("ai_model_status_card"),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Default.Psychology, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                  Spacer(Modifier.width(8.dp))
                  Text("AI Model Connection", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                StatusPill(
                  label = if (isAnyConnected) "Connected" else "Not Connected",
                  tone = if (isAnyConnected) PillTone.SUCCESS else PillTone.WARNING,
                )
              }
              Text(
                text =
                  if (isAnyConnected) {
                    "${connectedModels.size} connected model(s) active • $activeProviderLabel"
                  } else {
                    "No model connected yet ($activeProviderLabel). Configure and test a model before running cloud AI actions."
                  },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (isAnyConnected) {
                OutlinedButton(
                  onClick = onOpenModels,
                  modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("ai_status_configure_button"),
                ) {
                  Text("Manage Models & Keys")
                }
              } else {
                PrimaryGradientButton(
                  onClick = onOpenModels,
                  modifier = Modifier.fillMaxWidth().testTag("ai_status_configure_button"),
                ) {
                  Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(8.dp))
                  Text("Configure Model", fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }

        // 2. 2-Column AI Features Grid (Exact 6 items)
        item {
          Text(
            text = "AI Features",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }

        item {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
              AiFeatureTile(
                icon = Icons.Default.AutoAwesome,
                title = "AI Workflow Creator",
                subtitle = "Prompt to validated workflow graph",
                tag = "ai_feature_creator",
                onClick = onOpenWorkflowCreator,
                modifier = Modifier.weight(1f),
              )
              AiFeatureTile(
                icon = Icons.AutoMirrored.Filled.Chat,
                title = "AI Chat",
                subtitle = "Ask architecture & node Q&A",
                tag = "ai_feature_chat",
                onClick = onOpenAiChat,
                modifier = Modifier.weight(1f),
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
              AiFeatureTile(
                icon = Icons.Default.AutoFixHigh,
                title = "Prompt Enhancer",
                subtitle = "Refine rough specs safely",
                tag = "ai_feature_enhancer",
                onClick = onOpenPromptEnhancer,
                modifier = Modifier.weight(1f),
              )
              AiFeatureTile(
                icon = Icons.Default.SmartToy,
                title = "AI Agent",
                subtitle = "$agentsCount workspace agent(s)",
                tag = "ai_feature_agent",
                onClick = onOpenAiAgents,
                modifier = Modifier.weight(1f),
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
              AiFeatureTile(
                icon = Icons.Default.Build,
                title = "AI Execution Assistant",
                subtitle = "Diagnose failed & paused runs",
                tag = "ai_feature_exec_assistant",
                onClick = onOpenExecutionAssistant,
                modifier = Modifier.weight(1f),
              )
              AiFeatureTile(
                icon = Icons.Default.Tune,
                title = "AI Field Assistant",
                subtitle = "Suggest expressions & JSON fields",
                tag = "ai_feature_field_assistant",
                onClick = onOpenFieldAssistant,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }

        // 3. AI Management Panel (Exact 4 items)
        item {
          Text(
            text = "AI Management",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }

        item {
          LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
              AiManagementRow(
                icon = Icons.Default.Key,
                title = "AI Models",
                subtitle = "${connectedModels.size}/${aiModels.size} connected • Keystore protected",
                tag = "ai_mgmt_models",
                onClick = onOpenModels,
              )
              AiManagementRow(
                icon = Icons.Default.Hub,
                title = "MCP Servers",
                subtitle = "$mcpCount connected Streamable HTTP / SSE server(s)",
                tag = "ai_mgmt_mcp",
                onClick = onOpenMcpHub,
              )
              AiManagementRow(
                icon = Icons.Default.Analytics,
                title = "Model Usage & Analytics",
                subtitle = "${aiUsageStats.totalRequests} recorded request(s) • ${aiUsageStats.averageLatencyMs}ms avg",
                tag = "ai_mgmt_usage",
                onClick = onOpenUsageAnalytics,
              )
              AiManagementRow(
                icon = Icons.Default.Settings,
                title = "AI Preferences",
                subtitle = "Default: ${aiPreferences.defaultModelId} • Redaction: ${if (aiPreferences.privacyRedactionEnabled) "On" else "Off"}",
                tag = "ai_mgmt_preferences",
                onClick = onOpenAiPreferences,
              )
            }
          }
        }
      }
    }
  }

  if (showHelpDialog) {
    AlertDialog(
      onDismissRequest = { showHelpDialog = false },
      title = { Text("About AI Workspace") },
      text = {
        Text(
          "AI Workspace groups your Gemini workflow builder, conversational Q&A, prompt enhancer, execution diagnostics, field assistant, and model connections into one dedicated hub. Keys are encrypted via Android Keystore, and suggestions require explicit acceptance before modifying any workflow."
        )
      },
      confirmButton = {
        TextButton(onClick = { showHelpDialog = false }) { Text("Got it") }
      },
    )
  }
}

@Composable
private fun AiFeatureTile(
  icon: ImageVector,
  title: String,
  subtitle: String,
  tag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  LwflowGlassCard(
    onClick = onClick,
    modifier = modifier.defaultMinSize(minHeight = 112.dp).testTag(tag),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Surface(
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.size(38.dp),
      ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(8.dp))
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun AiManagementRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  tag: String,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    color = Color.Transparent,
    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp).testTag(tag),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
      Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}
