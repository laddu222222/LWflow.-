package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.engine.AiConversationMessage
import com.example.domain.engine.AiErrorDiagnosis
import com.example.domain.engine.AiWorkflowGenerator
import com.example.domain.engine.EnhancedPromptResult
import com.example.domain.model.AiPreferencesState
import com.example.domain.model.AiProviderConnection
import com.example.domain.model.AiUsageStats
import com.example.domain.model.ExecutionStatus
import com.example.domain.model.UiState
import com.example.domain.model.WorkflowDocument
import com.example.domain.model.WorkflowNode
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.MetricTile
import com.example.ui.components.PillTone
import com.example.ui.components.PrimaryGradientButton
import com.example.ui.components.StatusPill
import com.example.ui.components.pillTone
import com.example.ui.viewmodel.WorkspaceDashboardSnapshot

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiChatScreen(
  messages: List<AiConversationMessage>,
  isSending: Boolean,
  defaultModelId: String,
  onSendMessage: (String, String) -> Unit,
  onClearChat: () -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)
  var input by remember { mutableStateOf("") }
  val listState = rememberLazyListState()

  LaunchedEffect(messages.size, isSending) {
    if (messages.isNotEmpty()) {
      listState.animateScrollToItem(messages.size - 1)
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        title = { Text("AI Chat", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          IconButton(onClick = onClearChat, modifier = Modifier.testTag("ai_chat_clear_button")) {
            Icon(Icons.Default.DeleteSweep, contentDescription = "Clear AI Chat")
          }
        },
      )
    },
  ) { innerPadding ->
    Column(
      modifier =
        Modifier.fillMaxSize()
          .padding(innerPadding)
          .navigationBarsPadding()
          .imePadding(),
    ) {
      LazyColumn(
        state = listState,
        modifier = Modifier.weight(1f).fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(messages, key = { it.id }) { msg ->
          Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = if (msg.isUser) Alignment.CenterEnd else Alignment.CenterStart,
          ) {
            Card(
              shape = RoundedCornerShape(16.dp),
              colors =
                CardDefaults.cardColors(
                  containerColor =
                    when {
                      msg.isError -> MaterialTheme.colorScheme.errorContainer
                      msg.isUser -> MaterialTheme.colorScheme.primary
                      else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                ),
              modifier = Modifier.widthIn(max = 520.dp),
            ) {
              Text(
                text = msg.text,
                style = MaterialTheme.typography.bodyMedium,
                color =
                  when {
                    msg.isError -> MaterialTheme.colorScheme.onErrorContainer
                    msg.isUser -> MaterialTheme.colorScheme.onPrimary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                  },
                modifier = Modifier.padding(14.dp),
              )
            }
          }
        }
        if (isSending) {
          item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
              Text("Thinking ($defaultModelId)...", style = MaterialTheme.typography.bodySmall)
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedTextField(
          value = input,
          onValueChange = { input = it },
          label = { Text("Ask about nodes, HTTP, MCP or debugging") },
          maxLines = 4,
          modifier = Modifier.weight(1f).testTag("ai_chat_input"),
        )
        Button(
          onClick = {
            val text = input.trim()
            if (text.isNotEmpty()) {
              input = ""
              onSendMessage(text, defaultModelId)
            }
          },
          enabled = input.isNotBlank() && !isSending,
          modifier = Modifier.defaultMinSize(minWidth = 52.dp, minHeight = 52.dp).testTag("ai_chat_send_button"),
        ) {
          Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send message")
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PromptEnhancerScreen(
  enhancedPrompt: EnhancedPromptResult?,
  isEnhancing: Boolean,
  defaultModelId: String,
  onEnhancePrompt: (String, String) -> Unit,
  onClearEnhanced: () -> Unit,
  onOpenInCreator: (String) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)
  var draftInput by remember { mutableStateOf("") }
  var editedSpec by remember(enhancedPrompt) { mutableStateOf(enhancedPrompt?.structuredPrompt.orEmpty()) }
  val clipboard = LocalClipboardManager.current

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        title = { Text("Prompt Enhancer", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding).imePadding(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Raw Automation Idea", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            OutlinedTextField(
              value = draftInput,
              onValueChange = { draftInput = it },
              label = { Text("Describe rough workflow idea") },
              minLines = 3,
              maxLines = 6,
              modifier = Modifier.fillMaxWidth().testTag("enhancer_raw_input"),
            )
            PrimaryGradientButton(
              onClick = { onEnhancePrompt(draftInput, defaultModelId) },
              enabled = draftInput.isNotBlank() && !isEnhancing,
              modifier = Modifier.fillMaxWidth().testTag("enhancer_run_button"),
            ) {
              if (isEnhancing) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                Spacer(Modifier.width(8.dp))
                Text("Enhancing Specification...")
              } else {
                Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Enhance with AI", fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }

      enhancedPrompt?.let { res ->
        item {
          LwflowGlassCard(highlightBorder = true, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("Structured Specification", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                StatusPill(label = res.sourceNote, tone = PillTone.PRIMARY)
              }
              OutlinedTextField(
                value = editedSpec,
                onValueChange = { editedSpec = it },
                label = { Text("Editable Enhanced Prompt") },
                minLines = 3,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth(),
              )
              Text("Trigger: ${res.triggerSummary}", style = MaterialTheme.typography.bodySmall)
              Text("Pipeline: ${res.actionsSummary}", style = MaterialTheme.typography.bodySmall)
              if (res.assumptions.isNotEmpty()) {
                Text("Prerequisites: ${res.assumptions.joinToString("; ")}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                  onClick = {
                    val chosen = editedSpec.ifBlank { res.structuredPrompt }
                    onClearEnhanced()
                    onOpenInCreator(chosen)
                  },
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                  Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Build in Creator")
                }
                OutlinedButton(
                  onClick = { clipboard.setText(AnnotatedString(editedSpec.ifBlank { res.structuredPrompt })) },
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                  Text("Copy Spec")
                }
                TextButton(onClick = onClearEnhanced, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                  Text("Clear")
                }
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
fun AiExecutionAssistantScreen(
  dashboardState: UiState<WorkspaceDashboardSnapshot>,
  diagnosis: AiErrorDiagnosis?,
  isDiagnosing: Boolean,
  onDiagnose: (String) -> Unit,
  onApplyFixDraft: (AiErrorDiagnosis) -> Unit,
  onDismissDiagnosis: () -> Unit,
  onOpenExecutionDetail: (String) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        title = { Text("AI Execution Assistant", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { innerPadding ->
    when (dashboardState) {
      is UiState.Loading -> Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
      is UiState.Error -> Box(Modifier.fillMaxSize().padding(innerPadding).padding(20.dp), contentAlignment = Alignment.Center) { ErrorStateCard(dashboardState.message) }
      is UiState.Success -> {
        val runs =
          remember(dashboardState.data.executions) {
            dashboardState.data.executions.filter {
              it.parsedStatus() == ExecutionStatus.FAILED ||
                it.parsedStatus() == ExecutionStatus.WAITING ||
                !it.errorSummary.isNullOrBlank()
            }
          }
        LazyColumn(
          modifier = Modifier.fillMaxSize().padding(innerPadding),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          diagnosis?.let { diag ->
            item {
              LwflowGlassCard(highlightBorder = true, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(diag.errorCategory, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismissDiagnosis) { Icon(Icons.Default.Close, contentDescription = "Close diagnosis") }
                  }
                  Text(diag.plainLanguageSummary, style = MaterialTheme.typography.bodyMedium)
                  Text("Root Cause: ${diag.likelyRootCause}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Text("Recommended Fix: ${diag.recommendedFix}", style = MaterialTheme.typography.bodySmall)
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                      onClick = { onApplyFixDraft(diag) },
                      modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                    ) { Text("Apply Guarded Draft") }
                    OutlinedButton(
                      onClick = { onOpenExecutionDetail(diag.executionId) },
                      modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) { Text("View Trace") }
                  }
                }
              }
            }
          }

          if (runs.isEmpty()) {
            item {
              EmptyStateCard(
                icon = Icons.Default.Build,
                title = "No failed or paused runs",
                message = "Whenever a workflow fails or pauses on an approval gate, analyze it here with AI Execution Assistant.",
              )
            }
          } else {
            items(runs, key = { it.executionId }) { exec ->
              LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(exec.workflowName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    StatusPill(label = exec.parsedStatus().label, tone = exec.parsedStatus().pillTone())
                  }
                  if (!exec.errorSummary.isNullOrBlank()) {
                    Text(exec.errorSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                  }
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                      onClick = { onDiagnose(exec.executionId) },
                      enabled = !isDiagnosing,
                      modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                    ) {
                      Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(6.dp))
                      Text(if (isDiagnosing) "Diagnosing..." else "Analyze with AI")
                    }
                    OutlinedButton(
                      onClick = { onOpenExecutionDetail(exec.executionId) },
                      modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) { Text("Trace") }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiFieldAssistantScreen(
  dashboardState: UiState<WorkspaceDashboardSnapshot>,
  onSuggestField: (WorkflowNode, String, String, (AiWorkflowGenerator.AiFieldSuggestion) -> Unit) -> Unit,
  onAcceptIntoWorkflowNode: (WorkflowDocument, WorkflowNode) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)
  var selectedWorkflowId by remember { mutableStateOf<String?>(null) }
  var selectedNodeId by remember { mutableStateOf<String?>(null) }
  var targetField by remember { mutableStateOf("config") }
  var isGenerating by remember { mutableStateOf(false) }
  var suggestion by remember { mutableStateOf<AiWorkflowGenerator.AiFieldSuggestion?>(null) }
  var editableValue by remember { mutableStateOf("") }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        title = { Text("AI Field Assistant", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { innerPadding ->
    when (dashboardState) {
      is UiState.Loading -> Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
      is UiState.Error -> Box(Modifier.fillMaxSize().padding(innerPadding).padding(20.dp), contentAlignment = Alignment.Center) { ErrorStateCard(dashboardState.message) }
      is UiState.Success -> {
        val workflows = dashboardState.data.workflows
        val selectedWf = workflows.firstOrNull { it.workflowId == selectedWorkflowId } ?: workflows.firstOrNull()
        val nodes = selectedWf?.parsedNodes().orEmpty()
        val selectedNode = nodes.firstOrNull { it.id == selectedNodeId } ?: nodes.firstOrNull()

        LazyColumn(
          modifier = Modifier.fillMaxSize().padding(innerPadding),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          if (selectedWf == null || selectedNode == null) {
            item {
              EmptyStateCard(
                icon = Icons.Default.Tune,
                title = "No workflow nodes available",
                message = "Create a workflow with at least one node, then use AI Field Assistant to optimize expressions and payloads.",
              )
            }
          } else {
            item {
              Text("1. Select Workflow", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Spacer(Modifier.height(6.dp))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(workflows, key = { it.workflowId }) { wf ->
                  FilterChip(
                    selected = wf.workflowId == selectedWf.workflowId,
                    onClick = {
                      selectedWorkflowId = wf.workflowId
                      selectedNodeId = null
                      suggestion = null
                    },
                    label = { Text(wf.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                  )
                }
              }
            }

            item {
              Text("2. Select Node", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Spacer(Modifier.height(6.dp))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(nodes, key = { it.id }) { n ->
                  FilterChip(
                    selected = n.id == selectedNode.id,
                    onClick = {
                      selectedNodeId = n.id
                      suggestion = null
                    },
                    label = { Text(n.label, maxLines = 1) },
                  )
                }
              }
            }

            item {
              Text("3. Select Target Field", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Spacer(Modifier.height(6.dp))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("endpoint" to "Endpoint / Expr", "config" to "Prompt / Config", "payload" to "JSON Payload")) { (key, title) ->
                  FilterChip(
                    selected = targetField == key,
                    onClick = { targetField = key },
                    label = { Text(title) },
                  )
                }
              }
            }

            item {
              val currentVal =
                when (targetField) {
                  "endpoint" -> selectedNode.endpointOrExpression
                  "payload" -> selectedNode.payloadTemplate
                  else -> selectedNode.configSummary
                }
              LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Text("Current Value (${selectedNode.label})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                  Text(currentVal.ifBlank { "<empty>" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  PrimaryGradientButton(
                    onClick = {
                      isGenerating = true
                      onSuggestField(selectedNode, targetField, currentVal) { res ->
                        isGenerating = false
                        suggestion = res
                        editableValue = res.suggestedValue
                      }
                    },
                    enabled = !isGenerating,
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    if (isGenerating) {
                      CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                      Spacer(Modifier.width(8.dp))
                      Text("Generating Suggestion...")
                    } else {
                      Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(Modifier.width(8.dp))
                      Text("Generate Field Suggestion", fontWeight = FontWeight.Bold)
                    }
                  }
                }
              }
            }

            suggestion?.let { res ->
              item {
                LwflowGlassCard(highlightBorder = true, modifier = Modifier.fillMaxWidth()) {
                  Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(res.rationale, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                      value = editableValue,
                      onValueChange = { editableValue = it },
                      label = { Text("Edit Before Accepting") },
                      minLines = 2,
                      maxLines = 6,
                      modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                      Button(
                        onClick = {
                          val patched =
                            when (targetField) {
                              "endpoint" -> selectedNode.copy(endpointOrExpression = editableValue.trim())
                              "payload" -> selectedNode.copy(payloadTemplate = editableValue)
                              else -> selectedNode.copy(configSummary = editableValue.trim())
                            }
                          onAcceptIntoWorkflowNode(selectedWf, patched)
                          suggestion = null
                        },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                      ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Accept & Save Draft")
                      }
                      OutlinedButton(
                        onClick = { suggestion = null },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                      ) { Text("Reject") }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiModelsProvidersScreen(
  providers: List<AiProviderConnection>,
  probingProviderId: String?,
  onSaveAndTestProvider: (providerId: String, endpointUrl: String, selectedModel: String, rawApiKey: String) -> Unit,
  onDisconnectProvider: (String) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        title = { Text("AI Models & Providers", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding).imePadding(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
        ) {
          Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.width(10.dp))
            Text(
              text = "All third-party API keys are encrypted with Android Keystore AES-256-GCM and verified against live provider endpoints.",
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }
      }

      items(providers, key = { it.providerId }) { item ->
        var endpoint by remember(item.providerId, item.endpointUrl) { mutableStateOf(item.endpointUrl) }
        var selectedModel by remember(item.providerId, item.selectedModel) { mutableStateOf(item.selectedModel) }
        var apiKeyInput by remember(item.providerId) { mutableStateOf("") }
        val isProbing = probingProviderId == item.providerId

        LwflowGlassCard(highlightBorder = item.verified, modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(item.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
              StatusPill(
                label = if (item.verified) "Connected" else "Not Verified",
                tone = if (item.verified) PillTone.SUCCESS else PillTone.WARNING,
              )
            }
            Text(
              text = "${item.lastStatusNote}${if (item.maskedKeyHint.isNotBlank()) " • Key ${item.maskedKeyHint}" else ""}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              items(item.availableModels) { m ->
                FilterChip(
                  selected = selectedModel == m,
                  onClick = { selectedModel = m },
                  label = { Text(m) },
                )
              }
            }

            if (item.providerId != "gemini") {
              OutlinedTextField(
                value = endpoint,
                onValueChange = { endpoint = it },
                label = { Text("Base API Endpoint URL") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )
              OutlinedTextField(
                value = apiKeyInput,
                onValueChange = { apiKeyInput = it },
                label = { Text(if (item.hasKey) "Replace API Key (${item.maskedKeyHint})" else "API Key (Keystore encrypted)") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
              Button(
                onClick = {
                  onSaveAndTestProvider(item.providerId, endpoint, selectedModel, apiKeyInput)
                  apiKeyInput = ""
                },
                enabled = probingProviderId == null,
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("provider_test_${item.providerId}"),
              ) {
                if (isProbing) {
                  CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                  Spacer(Modifier.width(6.dp))
                  Text("Testing...")
                } else {
                  Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(if (item.providerId == "gemini") "Verify Gemini" else "Save & Test")
                }
              }
              if (item.hasKey || item.verified) {
                OutlinedButton(
                  onClick = { onDisconnectProvider(item.providerId) },
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                  Icon(Icons.Default.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Clear")
                }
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
fun AiUsageAnalyticsScreen(
  stats: AiUsageStats,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        title = { Text("Model Usage & Analytics", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
          MetricTile("Total AI Requests", stats.totalRequests.toString(), Icons.Default.Analytics, PillTone.PRIMARY, Modifier.weight(1f))
          MetricTile("Avg Latency", "${stats.averageLatencyMs}ms", Icons.Default.Refresh, PillTone.VIOLET, Modifier.weight(1f))
        }
      }
      item {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
          MetricTile("Succeeded", stats.successfulRequests.toString(), Icons.Default.CheckCircle, PillTone.SUCCESS, Modifier.weight(1f))
          MetricTile("Failed", stats.failedRequests.toString(), Icons.Default.Close, PillTone.ERROR, Modifier.weight(1f))
        }
      }

      if (stats.totalRequests == 0) {
        item {
          EmptyStateCard(
            icon = Icons.Default.Analytics,
            title = "0 AI requests recorded yet",
            message = "Real counts and latency averages appear here as you run AI Chat, Prompt Enhancer, Field Assistant, or AI Workflow Creator.",
          )
        }
      } else {
        item {
          LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("By Feature", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              stats.perFeatureCounts.forEach { (feature, count) ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(feature, style = MaterialTheme.typography.bodySmall)
                  StatusPill(label = "$count calls", tone = PillTone.PRIMARY)
                }
              }
            }
          }
        }
        item {
          LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("By Model", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              stats.perModelCounts.forEach { (model, count) ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(model, style = MaterialTheme.typography.bodySmall)
                  StatusPill(label = "$count calls", tone = PillTone.VIOLET)
                }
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
fun AiPreferencesScreen(
  preferences: AiPreferencesState,
  onSavePreferences: (AiPreferencesState) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)
  var draft by remember(preferences) { mutableStateOf(preferences) }
  val availableModels = listOf("gemini-3.8-flash", "gemini-2.5-flash", "gemini-3.5-flash-lite", "gemini-4-argon")

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        title = { Text("AI Preferences", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Default Model", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(availableModels) { m ->
                FilterChip(
                  selected = draft.defaultModelId == m,
                  onClick = { draft = draft.copy(defaultModelId = m) },
                  label = { Text(m) },
                )
              }
            }
            Text("Fallback Model", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(availableModels) { m ->
                FilterChip(
                  selected = draft.fallbackModelId == m,
                  onClick = { draft = draft.copy(fallbackModelId = m) },
                  label = { Text(m) },
                )
              }
            }
          }
        }
      }

      item {
        LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Streaming Output", fontWeight = FontWeight.SemiBold)
                Text("Stream tokens progressively when supported", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Switch(checked = draft.streamingEnabled, onCheckedChange = { draft = draft.copy(streamingEnabled = it) })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Secret Redaction Before Prompting", fontWeight = FontWeight.SemiBold)
                Text("Strip Bearer tokens & API keys before AI analysis", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Switch(checked = draft.privacyRedactionEnabled, onCheckedChange = { draft = draft.copy(privacyRedactionEnabled = it) })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Inline Node AI Field Helper", fontWeight = FontWeight.SemiBold)
                Text("Show sparkle suggestion icons in Inspect Node", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Switch(checked = draft.inlineAutoSuggest, onCheckedChange = { draft = draft.copy(inlineAutoSuggest = it) })
            }
          }
        }
      }

      item {
        PrimaryGradientButton(
          onClick = { onSavePreferences(draft) },
          modifier = Modifier.fillMaxWidth().testTag("save_ai_preferences_button"),
        ) {
          Text("Save AI Preferences", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}
