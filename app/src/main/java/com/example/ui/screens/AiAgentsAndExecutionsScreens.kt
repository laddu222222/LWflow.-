package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.PluginMentionChipsRow
import com.example.ui.components.PluginMentionData
import com.example.ui.components.PluginMentionSelectorPopup
import com.example.domain.engine.AiErrorDiagnosis
import com.example.domain.model.AiAgentConfig
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiProtocol
import com.example.domain.model.AiProviderType
import com.example.domain.model.ExecutionStatus
import com.example.domain.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.JsonCodeBlock
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.PillTone
import com.example.ui.components.PrimaryGradientButton
import com.example.ui.components.StatusPill
import com.example.ui.components.pillTone
import com.example.ui.viewmodel.AiTestUiState
import com.example.ui.viewmodel.WorkspaceDashboardSnapshot
import kotlin.math.roundToInt

internal fun inferAiProviderForModel(model: AiModelConfig): AiProviderType {
  val providerText = "${model.providerId} ${model.resolvedProviderName} ${model.baseUrl} ${model.modelName}".lowercase()
  return when {
    model.resolvedProtocol == AiProtocol.GOOGLE_GEMINI ||
      model.resolvedProtocol == AiProtocol.GOOGLE_AI_STUDIO ||
      providerText.contains("gemini") -> AiProviderType.GEMINI
    model.resolvedProtocol == AiProtocol.ANTHROPIC_MESSAGES ||
      providerText.contains("anthropic") ||
      providerText.contains("claude") -> AiProviderType.ANTHROPIC
    providerText.contains("groq") -> AiProviderType.GROQ
    providerText.contains("ollama") || providerText.contains("11434") -> AiProviderType.OLLAMA
    else -> AiProviderType.OPENAI
  }
}



@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAgentsScreen(
  dashboardState: UiState<WorkspaceDashboardSnapshot>,
  aiTestState: AiTestUiState,
  isSavingAgent: Boolean = false,
  aiModels: List<AiModelConfig> = emptyList(),
  onOpenModels: () -> Unit = {},
  onBack: (() -> Unit)? = null,
  onSaveAgent: (
    workspaceId: String,
    name: String,
    provider: AiProviderType,
    modelId: String,
    systemPrompt: String,
    allowedTools: List<String>,
    requireApproval: Boolean,
    temperature: Double,
    onSaved: () -> Unit,
  ) -> Unit,
  onRunAgentTest: (workspaceId: String, agent: AiAgentConfig, promptInput: String) -> Unit,
  onDeleteAgent: (String) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  if (onBack != null) {
    BackHandler(onBack = onBack)
  }

  var name by remember { mutableStateOf("") }
  val usableModels =
    remember(aiModels) {
      aiModels.filter { it.isUsableForInference && it.isChatCapable }
        .ifEmpty { aiModels.filter { it.isUsableForInference } }
    }
  val defaultSelectedModel =
    remember(usableModels) {
      usableModels.firstOrNull { it.isDefault } ?: usableModels.firstOrNull()
    }
  var modelId by remember(defaultSelectedModel) { mutableStateOf(defaultSelectedModel?.modelName.orEmpty()) }
  val selectedModelConfig =
    remember(usableModels, modelId) {
      usableModels.firstOrNull { it.modelName == modelId } ?: defaultSelectedModel
    }
  val provider =
    remember(selectedModelConfig) {
      selectedModelConfig?.let(::inferAiProviderForModel) ?: AiProviderType.GEMINI
    }
  var systemPrompt by remember { mutableStateOf("You are an enterprise automation assistant. Return concise structured outputs.") }
  var requireApproval by remember { mutableStateOf(true) }
  var temperature by remember { mutableFloatStateOf(0.3f) }
  var selectedPluginTools by remember { mutableStateOf<List<PluginMentionData>>(emptyList()) }
  var showPluginToolPicker by remember { mutableStateOf(false) }
  var promptInput by remember { mutableStateOf("Triage incoming customer escalation: API returned 502 on webhook delivery.") }
  var deleteTarget by remember { mutableStateOf<AiAgentConfig?>(null) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    contentWindowInsets = if (onBack == null) WindowInsets(0, 0, 0, 0) else ScaffoldDefaults.contentWindowInsets,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        title = { Text("AI Agents & Models", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          if (onBack != null) {
            IconButton(onClick = onBack) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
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
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
          LazyColumn(
            modifier = Modifier.widthIn(max = 880.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            item {
              LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Text("Configure AI Agent", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Agent Name (e.g. Incident Triage Agent)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("ai_agent_name_input"),
                  )
                   if (usableModels.isEmpty()) {
                     OutlinedButton(
                       onClick = onOpenModels,
                       modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                     ) {
                       Text("No connected models — Configure AI Models")
                     }
                   } else {
                     Text("Select Connected Model:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                     LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                       items(usableModels, key = { it.id }) { m ->
                         FilterChip(
                           selected = modelId == m.modelName,
                           onClick = { modelId = m.modelName },
                           label = { Text("${m.modelName} (${m.resolvedProviderName.ifBlank { m.mode.label }})") },
                         )
                       }
                     }
                     Text(
                       text = "Active provider: ${selectedModelConfig?.resolvedProviderName?.ifBlank { provider.label } ?: provider.label}",
                       style = MaterialTheme.typography.labelSmall,
                       color = MaterialTheme.colorScheme.onSurfaceVariant,
                       modifier = Modifier.testTag("ai_agent_selected_provider"),
                     )
                   }
                  OutlinedTextField(
                    value = systemPrompt,
                    onValueChange = { systemPrompt = it },
                    label = { Text("System Prompt & Guardrails") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                  )
                  Column {
                    Text(
                      text = "Temperature: ${(temperature * 10f).roundToInt() / 10f}",
                      style = MaterialTheme.typography.labelMedium,
                    )
                    Slider(
                      value = temperature,
                      onValueChange = { temperature = it },
                      valueRange = 0f..1.5f,
                    )
                  }
                  Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = "Permitted Plugin Tools (@ Actions)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                      )
                      OutlinedButton(
                        onClick = { showPluginToolPicker = true },
                        modifier = Modifier.defaultMinSize(minHeight = 36.dp).testTag("agent_attach_plugin_tool_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                      ) {
                        Icon(Icons.Default.Extension, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("+ Mention Plugin Tool", fontSize = 11.sp)
                      }
                    }

                    if (selectedPluginTools.isNotEmpty()) {
                      PluginMentionChipsRow(
                        mentions = selectedPluginTools,
                        onRemoveMention = { toRemove ->
                          selectedPluginTools = selectedPluginTools.filterNot { it.uniqueKey == toRemove.uniqueKey }
                        },
                      )
                    }

                    if (showPluginToolPicker) {
                      PluginMentionSelectorPopup(
                        onDismiss = { showPluginToolPicker = false },
                        onSelectPlugin = { mention ->
                          if (selectedPluginTools.none { it.uniqueKey == mention.uniqueKey }) {
                            selectedPluginTools = selectedPluginTools + mention
                          }
                          showPluginToolPicker = false
                        },
                        installedPluginIds = data.connections.map { it.providerKey }.toSet(),
                        connectedAccounts = data.connections,
                      )
                    }
                  }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text("Require human approval before tool side-effects", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Switch(checked = requireApproval, onCheckedChange = { requireApproval = it })
                  }
                  PrimaryGradientButton(
                    onClick = {
                      val combinedTools = (selectedPluginTools.map { it.displayName } + data.mcpServers.flatMap { it.parsedTools() }.map { it.name }).take(20)
                      onSaveAgent(
                        data.activeWorkspace.workspaceId,
                        name,
                        provider,
                        modelId,
                        systemPrompt,
                        combinedTools,
                        requireApproval,
                        temperature.toDouble(),
                      ) {
                        name = ""
                        selectedPluginTools = emptyList()
                      }
                    },
                    enabled = !isSavingAgent && name.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("ai_agent_save_button"),
                  ) {
                    if (isSavingAgent) {
                      CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                      Spacer(Modifier.width(8.dp))
                      Text("Saving...")
                    } else {
                      Text("Save AI Agent", fontWeight = FontWeight.Bold)
                    }
                  }
                }
              }
            }

            item {
              OutlinedTextField(
                value = promptInput,
                onValueChange = { promptInput = it },
                label = { Text("Test Input Prompt (sent to selected agent)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth().testTag("ai_test_prompt_input"),
              )
            }

            if (aiTestState.outputText != null || aiTestState.errorText != null) {
              item {
                if (aiTestState.errorText != null) {
                  ErrorStateCard(message = aiTestState.errorText)
                } else {
                  LwflowGlassCard(highlightBorder = true, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                      Text("Live AI Response", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                      Text(aiTestState.outputText.orEmpty(), style = MaterialTheme.typography.bodyMedium)
                    }
                  }
                }
              }
            }

            if (data.aiAgents.isEmpty()) {
              item {
                EmptyStateCard(
                  icon = Icons.Default.AutoAwesome,
                  title = "No AI agents configured",
                  message = "Create an AI agent above to run live prompts and connect MCP tools.",
                )
              }
            } else {
              items(data.aiAgents, key = { it.agentId }) { agent ->
                val isTestingThis = aiTestState.isRunning && aiTestState.agentId == agent.agentId
                val matchingConnectedModel =
                  usableModels.firstOrNull { it.modelName.equals(agent.modelId, ignoreCase = true) }
                val canRunLiveTest = matchingConnectedModel != null || usableModels.isNotEmpty()
                LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
                  Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(agent.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${agent.provider.uppercase()} • ${agent.modelId}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                      }
                      StatusPill(
                        label = if (agent.requireApproval) "Approval Gated" else "Autonomous",
                        tone = if (agent.requireApproval) PillTone.WARNING else PillTone.SUCCESS,
                      )
                      IconButton(onClick = { deleteTarget = agent }) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete AI agent")
                      }
                    }
                    if (agent.systemPrompt.isNotBlank()) {
                      Text(agent.systemPrompt, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (agent.allowedTools.isNotEmpty()) {
                      Text(
                        text = "Tools (${agent.allowedTools.size}): ${agent.allowedTools.joinToString(", ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                      )
                    }
                    Button(
                      onClick = { onRunAgentTest(data.activeWorkspace.workspaceId, agent, promptInput) },
                      enabled = canRunLiveTest && !aiTestState.isRunning,
                      modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("run_agent_${agent.agentId}"),
                    ) {
                      if (isTestingThis) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text("Running ${agent.modelId.ifBlank { "AI" }}...")
                      } else if (!canRunLiveTest) {
                        Text("Connect an Active AI Model First")
                      } else {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Run Live Test")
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

  deleteTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      title = { Text("Delete AI Agent?") },
      text = { Text("Remove '${target.name}' from this workspace?") },
      confirmButton = {
        Button(
          onClick = {
            onDeleteAgent(target.agentId)
            deleteTarget = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) { Text("Delete") }
      },
      dismissButton = {
        TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExecutionsScreen(
  dashboardState: UiState<WorkspaceDashboardSnapshot>,
  onOpenExecutionDetail: (String) -> Unit,
  onBack: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  if (onBack != null) {
    BackHandler(onBack = onBack)
  }
  var searchQuery by remember { mutableStateOf("") }
  var selectedStatus by remember { mutableStateOf<ExecutionStatus?>(null) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    contentWindowInsets = if (onBack == null) WindowInsets(0, 0, 0, 0) else ScaffoldDefaults.contentWindowInsets,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        title = { Text("Execution Logs", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          if (onBack != null) {
            IconButton(onClick = onBack) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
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
        val runs = dashboardState.data.executions
        val filtered =
          remember(runs, searchQuery, selectedStatus) {
            val q = searchQuery.trim().lowercase()
            runs.filter { exec ->
              val statusOk = selectedStatus == null || exec.parsedStatus() == selectedStatus
              val queryOk =
                q.isEmpty() ||
                  exec.workflowName.lowercase().contains(q) ||
                  exec.errorSummary.orEmpty().lowercase().contains(q)
              statusOk && queryOk
            }
          }

        Box(modifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding).imePadding(), contentAlignment = Alignment.TopCenter) {
          LazyColumn(
            modifier = Modifier.widthIn(max = 880.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            item {
              OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search executions or errors") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("executions_search_input"),
              )
            }
            item {
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                  FilterChip(
                    selected = selectedStatus == null,
                    onClick = { selectedStatus = null },
                    label = { Text("All (${runs.size})") },
                  )
                }
                items(ExecutionStatus.entries) { status ->
                  FilterChip(
                    selected = selectedStatus == status,
                    onClick = { selectedStatus = if (selectedStatus == status) null else status },
                    label = { Text(status.label) },
                  )
                }
              }
            }

            if (filtered.isEmpty()) {
              item {
                EmptyStateCard(
                  icon = Icons.Default.History,
                  title = "No execution logs yet",
                  message = "Run a Workflow Test Preview or AI Agent test to inspect node-by-node execution traces.",
                )
              }
            } else {
              items(filtered, key = { it.executionId }) { exec ->
                ExecutionSummaryRow(exec = exec, onClick = { onOpenExecutionDetail(exec.executionId) })
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExecutionDetailScreen(
  executionId: String,
  dashboardState: UiState<WorkspaceDashboardSnapshot>,
  aiErrorDiagnosis: AiErrorDiagnosis?,
  isDiagnosingError: Boolean,
  isRetryingExecution: Boolean = false,
  onRetryExecution: (String) -> Unit = {},
  onBack: () -> Unit,
  onOpenWorkflowById: (String) -> Unit,
  onOpenWorkflowNode: (workflowId: String, focusNodeId: String?) -> Unit = { wfId, _ -> onOpenWorkflowById(wfId) },
  onCopied: () -> Unit,
  onDiagnoseWithAi: (String) -> Unit,
  onApplyAiFix: (AiErrorDiagnosis) -> Unit,
  onDismissDiagnosis: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        title = { Text("Execution Trace", fontWeight = FontWeight.Bold) },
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
        return@Scaffold
      }
      is UiState.Error -> {
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(20.dp), contentAlignment = Alignment.Center) {
          ErrorStateCard(message = dashboardState.message)
        }
        return@Scaffold
      }
      is UiState.Success -> Unit
    }

    val snapshot = (dashboardState as UiState.Success).data
    val exec = snapshot.executions.firstOrNull { it.executionId == executionId }
    if (exec == null) {
      Box(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(20.dp), contentAlignment = Alignment.Center) {
        ErrorStateCard(message = "Execution record not found.")
      }
      return@Scaffold
    }

    val steps = exec.parsedNodeResults()
    val firstFailedNodeId = steps.firstOrNull { ExecutionStatus.fromWire(it.status) == ExecutionStatus.FAILED }?.nodeId

    Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
      LazyColumn(
        modifier = Modifier.widthIn(max = 880.dp).fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item {
          LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text(exec.workflowName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPill(label = exec.parsedStatus().label, tone = exec.parsedStatus().pillTone())
                StatusPill(label = exec.parsedMode().label, tone = exec.parsedMode().pillTone())
                StatusPill(label = "${exec.durationMs}ms")
              }
              if (!exec.errorSummary.isNullOrBlank()) {
                Card(
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                      Spacer(Modifier.width(6.dp))
                      Text("Execution Issue Detected", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                    Text(
                      text = exec.errorSummary,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    Text(
                      text = "Run AI Diagnosis to inspect failure causes and review a guarded fix, or jump directly to the failing node in Workflow Editor.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                      Button(
                        onClick = { onDiagnoseWithAi(exec.executionId) },
                        enabled = !isDiagnosingError,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(1.2f).defaultMinSize(minHeight = 48.dp).testTag("fix_with_ai_button"),
                      ) {
                        if (isDiagnosingError) {
                          CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onError)
                          Spacer(Modifier.width(6.dp))
                          Text("Diagnosing...")
                        } else {
                          Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                          Spacer(Modifier.width(6.dp))
                          Text("Fix with AI")
                        }
                      }
                      if (snapshot.workflows.any { it.workflowId == exec.workflowId }) {
                        OutlinedButton(
                          onClick = { onOpenWorkflowNode(exec.workflowId, firstFailedNodeId) },
                          modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("fix_manually_button"),
                        ) {
                          Text("Fix Manually")
                        }
                      }
                    }
                    if (snapshot.workflows.any { it.workflowId == exec.workflowId }) {
                      OutlinedButton(
                        onClick = { onRetryExecution(exec.executionId) },
                        enabled = !isRetryingExecution,
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("retry_execution_button"),
                      ) {
                        if (isRetryingExecution) {
                          CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                          Spacer(Modifier.width(6.dp))
                          Text("Retrying Failed Nodes...")
                        } else {
                          Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                          Spacer(Modifier.width(6.dp))
                          Text("Retry Failed / Resume Run")
                        }
                      }
                    }
                  }
                }
              } else if (snapshot.workflows.any { it.workflowId == exec.workflowId }) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                  OutlinedButton(
                    onClick = { onOpenWorkflowNode(exec.workflowId, null) },
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                  ) {
                    Text("Open in Editor")
                  }
                  Button(
                    onClick = { onRetryExecution(exec.executionId) },
                    enabled = !isRetryingExecution,
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("rerun_execution_button"),
                  ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isRetryingExecution) "Running..." else "Re-run")
                  }
                }
              }
            }
          }
        }

        item {
          Text("Node Steps (${steps.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }

        items(steps) { step ->
          val stepStatus = ExecutionStatus.fromWire(step.status)
          LwflowGlassCard(
            highlightBorder = stepStatus == ExecutionStatus.FAILED,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(step.nodeLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                StatusPill(label = "${stepStatus.label} • ${step.durationMs}ms", tone = stepStatus.pillTone())
              }
              if (!step.errorMessage.isNullOrBlank()) {
                Text(step.errorMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
              }
              JsonCodeBlock(
                title = "REDACTED OUTPUT (${step.nodeType})",
                code = step.outputPreview.ifBlank { "(no output)" },
                onCopied = onCopied,
              )
            }
          }
        }
      }
    }
  }

  aiErrorDiagnosis?.let { diag ->
    AlertDialog(
      onDismissRequest = onDismissDiagnosis,
      title = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Text(diag.errorCategory)
        }
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          StatusPill(
            label = if (diag.isAiGenerated) "AI Diagnosis" else "Offline Rule Diagnosis",
            tone = if (diag.isAiGenerated) PillTone.PRIMARY else PillTone.NEUTRAL,
          )
          Text(diag.plainLanguageSummary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
          Text("Root Cause: ${diag.likelyRootCause}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text("Recommended Fix: ${diag.recommendedFix}", style = MaterialTheme.typography.bodySmall)
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "Proposed Guardrail Draft:\n${diag.proposedNodePatchSummary}",
              style = MaterialTheme.typography.labelMedium,
              modifier = Modifier.padding(10.dp),
            )
          }
          if (diag.requiresUserReauth) {
            Text(
              text = "Note: This integration requires re-authorizing credentials in Credentials Vault.",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.error,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      },
      confirmButton = {
        Button(
          onClick = { onApplyAiFix(diag) },
          modifier = Modifier.testTag("apply_ai_fix_draft_button"),
        ) {
          Text("Save Guarded Draft")
        }
      },
      dismissButton = {
        val snap = (dashboardState as? UiState.Success)?.data
        val hasWorkflow = snap?.workflows?.any { it.workflowId == diag.workflowId } == true
        val diagFailedNodeId =
          snap?.executions
            ?.firstOrNull { it.executionId == diag.executionId }
            ?.parsedNodeResults()
            ?.firstOrNull { ExecutionStatus.fromWire(it.status) == ExecutionStatus.FAILED }
            ?.nodeId
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          if (hasWorkflow) {
            TextButton(
              onClick = {
                onDismissDiagnosis()
                onOpenWorkflowNode(diag.workflowId, diagFailedNodeId)
              }
            ) { Text("Fix Manually") }
          }
          TextButton(onClick = onDismissDiagnosis) { Text("Close") }
        }
      },
    )
  }
}
