package com.example.ui.screens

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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesomeMosaic
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.engine.WorkflowEngine
import com.example.domain.model.ExecutionStatus
import com.example.domain.model.UiState
import com.example.domain.model.WorkflowConnection
import com.example.domain.model.WorkflowDocument
import com.example.domain.model.WorkflowExecution
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import com.example.domain.model.WorkflowStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.JsonCodeBlock
import com.example.ui.components.LoadingSkeletonCard
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.components.pillTone
import com.example.ui.viewmodel.WorkspaceDashboardSnapshot

private enum class WorkflowFilterMode(val label: String) {
  ALL("All"),
  ACTIVE("Running"),
  DRAFT("Drafts"),
  NEEDS_ATTENTION("Needs Attention"),
  INACTIVE("Turned Off"),
  FAVORITES("Favorites"),
  ARCHIVED("Archived"),
  TEMPLATES("Templates"),
}

private enum class WorkflowSortMode(val label: String) {
  RECENT("Recently Updated"),
  ALPHABETICAL("A–Z"),
  NODE_COUNT("Node Count"),
}

private data class StarterBlueprint(
  val category: String,
  val title: String,
  val description: String,
  val nodes: List<WorkflowNode>,
  val edges: List<WorkflowConnection>,
)

private val starterBlueprints =
  listOf(
    StarterBlueprint(
      category = "Beginner • Email & AI",
      title = "Gmail to Telegram AI Summarizer",
      description = "Whenever a new email arrives, summarize the message using Gemini and post to Telegram.",
      nodes =
        listOf(
          WorkflowNode("n1", WorkflowNodeType.TRIGGER_APP_EVENT, "New Email Trigger", integrationId = "gmail", configSummary = "Triggers on incoming inbox email", posX = 80f, posY = 120f),
          WorkflowNode("n2", WorkflowNodeType.AI_MODEL, "Email Summarizer", configSummary = "Summarize sender, topic, and action items in 3 bullets", posX = 320f, posY = 120f),
          WorkflowNode("n3", WorkflowNodeType.ACTION_APP, "Send Telegram Summary", integrationId = "telegram", configSummary = "Deliver summary to target Telegram chat", posX = 560f, posY = 120f),
        ),
      edges = listOf(WorkflowConnection("e1", "n1", "n2"), WorkflowConnection("e2", "n2", "n3")),
    ),
    StarterBlueprint(
      category = "Beginner • Productivity",
      title = "Send Daily Reminders",
      description = "Run every morning at 9:00 AM and dispatch your daily checklist digest.",
      nodes =
        listOf(
          WorkflowNode("n1", WorkflowNodeType.TRIGGER_SCHEDULE, "Daily 9 AM Schedule", endpointOrExpression = "0 9 * * *", posX = 80f, posY = 120f),
          WorkflowNode("n2", WorkflowNodeType.AI_MODEL, "Format Morning Checklist", configSummary = "Generate concise daily priority reminder", posX = 320f, posY = 120f),
          WorkflowNode("n3", WorkflowNodeType.ACTION_APP, "Notify Channel", integrationId = "slack", configSummary = "Post daily reminder message", posX = 560f, posY = 120f),
        ),
      edges = listOf(WorkflowConnection("e1", "n1", "n2"), WorkflowConnection("e2", "n2", "n3")),
    ),
    StarterBlueprint(
      category = "Developer • Webhooks",
      title = "Webhook -> Gemini Summary -> Slack",
      description = "Classify incoming JSON payloads with Gemini and post alerts to HTTPS webhook.",
      nodes =
        listOf(
          WorkflowNode("n1", WorkflowNodeType.TRIGGER_WEBHOOK, "Incoming Webhook", endpointOrExpression = "/hooks/triage", posX = 80f, posY = 120f),
          WorkflowNode("n2", WorkflowNodeType.AI_MODEL, "Event Classifier", configSummary = "Summarize incoming event JSON and assign urgency.", posX = 320f, posY = 120f),
          WorkflowNode("n3", WorkflowNodeType.ACTION_HTTP, "Post Alert Webhook", endpointOrExpression = "https://httpbin.org/post", posX = 560f, posY = 120f),
        ),
      edges = listOf(WorkflowConnection("e1", "n1", "n2"), WorkflowConnection("e2", "n2", "n3")),
    ),
    StarterBlueprint(
      category = "Data & Forms",
      title = "Save Form Responses",
      description = "Validate incoming form webhook payloads and append structured rows into storage.",
      nodes =
        listOf(
          WorkflowNode("n1", WorkflowNodeType.TRIGGER_WEBHOOK, "Form Submit Webhook", endpointOrExpression = "/hooks/form", posX = 80f, posY = 120f),
          WorkflowNode("n2", WorkflowNodeType.LOGIC_IF, "Validate Email Present", endpointOrExpression = "{{ \$json.n1 }}", posX = 320f, posY = 120f),
          WorkflowNode("n3", WorkflowNodeType.ACTION_APP, "Save to Google Sheets", integrationId = "google_sheets", configSummary = "Append validated submission row", posX = 560f, posY = 120f),
        ),
      edges = listOf(WorkflowConnection("e1", "n1", "n2"), WorkflowConnection("e2", "n2", "n3")),
    ),
    StarterBlueprint(
      category = "Monitoring",
      title = "Website Change Check",
      description = "Poll target URL every 15 minutes and flag HTTP errors or content changes.",
      nodes =
        listOf(
          WorkflowNode("n1", WorkflowNodeType.TRIGGER_SCHEDULE, "Every 15 Minutes", endpointOrExpression = "*/15 * * * *", posX = 80f, posY = 120f),
          WorkflowNode("n2", WorkflowNodeType.ACTION_HTTP, "GET Endpoint Check", endpointOrExpression = "https://httpbin.org/json", posX = 320f, posY = 120f),
          WorkflowNode("n3", WorkflowNodeType.LOGIC_IF, "Status == 200?", endpointOrExpression = "{{ \$json.n2 }}", posX = 560f, posY = 120f),
        ),
      edges = listOf(WorkflowConnection("e1", "n1", "n2"), WorkflowConnection("e2", "n2", "n3")),
    ),
  )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkflowsScreen(
  dashboardState: UiState<WorkspaceDashboardSnapshot>,
  favoriteWorkflowIds: Set<String> = emptySet(),
  workflowFolders: Map<String, String> = emptyMap(),
  initialShowTemplates: Boolean = false,
  onConsumeTemplatesTrigger: () -> Unit = {},
  onCreateBlankWorkflow: (workspaceId: String) -> Unit,
  onCreateFromStarter: (workspaceId: String, name: String, desc: String, nodes: List<WorkflowNode>, edges: List<WorkflowConnection>) -> Unit,
  onOpenWorkflow: (WorkflowDocument) -> Unit,
  onToggleStatus: (WorkflowDocument) -> Unit,
  onToggleFavorite: (String) -> Unit = {},
  onAssignFolder: (String, String) -> Unit = { _, _ -> },
  onExportJson: (WorkflowDocument) -> String = { "{}" },
  onImportJson: (String, String) -> Unit = { _, _ -> },
  onDuplicate: (WorkflowDocument) -> Unit,
  onArchive: (WorkflowDocument) -> Unit,
  onDelete: (String) -> Unit,
  onCopied: () -> Unit = {},
  isCreatingStarter: Boolean = false,
  onRestore: (WorkflowDocument) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  var searchQuery by remember { mutableStateOf("") }
  var selectedFilter by remember { mutableStateOf(WorkflowFilterMode.ALL) }
  var sortMode by remember { mutableStateOf(WorkflowSortMode.RECENT) }
  var showSortMenu by remember { mutableStateOf(false) }
  var deleteTarget by remember { mutableStateOf<WorkflowDocument?>(null) }
  var folderTarget by remember { mutableStateOf<WorkflowDocument?>(null) }
  var exportTarget by remember { mutableStateOf<WorkflowDocument?>(null) }
  var versionInfoTarget by remember { mutableStateOf<WorkflowDocument?>(null) }
  var showImportDialog by remember { mutableStateOf(false) }
  var showTemplatesSheet by remember { mutableStateOf(false) }

  LaunchedEffect(initialShowTemplates) {
    if (initialShowTemplates) {
      selectedFilter = WorkflowFilterMode.TEMPLATES
      onConsumeTemplatesTrigger()
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        title = { Text("Workflows", fontWeight = FontWeight.Bold) },
        actions = {
          val wsId = (dashboardState as? UiState.Success)?.data?.activeWorkspace?.workspaceId
          Box {
            IconButton(
              onClick = { showSortMenu = true },
              modifier = Modifier.testTag("workflows_sort_button"),
            ) {
              Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Sort workflows")
            }
            DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
              WorkflowSortMode.entries.forEach { mode ->
                DropdownMenuItem(
                  text = { Text("${if (sortMode == mode) "✓ " else ""}${mode.label}") },
                  onClick = {
                    sortMode = mode
                    showSortMenu = false
                  },
                )
              }
            }
          }
          if (wsId != null) {
            IconButton(
              onClick = { showImportDialog = true },
              modifier = Modifier.testTag("workflows_import_json_button"),
            ) {
              Icon(Icons.Default.UploadFile, contentDescription = "Import workflow JSON")
            }
            TextButton(
              onClick = { showTemplatesSheet = true },
              modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("workflows_templates_button"),
            ) {
              Icon(Icons.Default.AutoAwesomeMosaic, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("Templates")
            }
          }
        },
      )
    },
    floatingActionButton = {
      val wsId = (dashboardState as? UiState.Success)?.data?.activeWorkspace?.workspaceId
      if (wsId != null) {
        val imeBottom = WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current)
        if (imeBottom == 0) {
          FloatingActionButton(
            onClick = { onCreateBlankWorkflow(wsId) },
            modifier = Modifier.navigationBarsPadding().padding(bottom = 84.dp).testTag("fab_new_workflow"),
          ) {
            Icon(Icons.Default.Add, contentDescription = "Create workflow")
          }
        }
      }
    },
  ) { innerPadding ->
    when (dashboardState) {
      is UiState.Loading -> {
        LazyColumn(
          modifier = Modifier.fillMaxSize().padding(innerPadding),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(4) { LoadingSkeletonCard(height = 112.dp) }
        }
      }
      is UiState.Error -> {
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(20.dp), contentAlignment = Alignment.Center) {
          ErrorStateCard(message = dashboardState.message)
        }
      }
      is UiState.Success -> {
        val data = dashboardState.data
        val latestExecByWorkflow =
          remember(data.executions) {
            data.executions.groupBy { it.workflowId }.mapValues { (_, list) ->
              list.maxByOrNull { it.startedAt?.seconds ?: 0L }
            }
          }
        val failedWorkflowIds =
          remember(data.executions) {
            data.executions.filter { it.parsedStatus() == ExecutionStatus.FAILED }.map { it.workflowId }.toSet()
          }
        val attentionWorkflowIds =
          remember(data.workflows, failedWorkflowIds) {
            data.workflows
              .filter { wf ->
                wf.workflowId in failedWorkflowIds ||
                  !WorkflowEngine.validateWorkflow(wf.parsedNodes(), wf.parsedConnections()).passed
              }
              .map { it.workflowId }
              .toSet()
          }

        val filtered =
          remember(data.workflows, searchQuery, selectedFilter, sortMode, favoriteWorkflowIds, attentionWorkflowIds, workflowFolders) {
            val q = searchQuery.trim().lowercase()
            val list =
              data.workflows.filter { wf ->
                val filterOk =
                  when (selectedFilter) {
                    WorkflowFilterMode.ALL -> wf.parsedStatus() != WorkflowStatus.ARCHIVED
                    WorkflowFilterMode.ACTIVE -> wf.parsedStatus() == WorkflowStatus.ACTIVE
                    WorkflowFilterMode.DRAFT -> wf.parsedStatus() == WorkflowStatus.DRAFT
                    WorkflowFilterMode.NEEDS_ATTENTION -> wf.workflowId in attentionWorkflowIds
                    WorkflowFilterMode.INACTIVE -> wf.parsedStatus() == WorkflowStatus.INACTIVE
                    WorkflowFilterMode.FAVORITES -> wf.workflowId in favoriteWorkflowIds
                    WorkflowFilterMode.ARCHIVED -> wf.parsedStatus() == WorkflowStatus.ARCHIVED
                    WorkflowFilterMode.TEMPLATES -> false
                  }
                val folderLabel = workflowFolders[wf.workflowId].orEmpty().lowercase()
                val queryOk =
                  q.isEmpty() ||
                    wf.name.lowercase().contains(q) ||
                    wf.description.orEmpty().lowercase().contains(q) ||
                    wf.triggerType.lowercase().contains(q) ||
                    folderLabel.contains(q)
                filterOk && queryOk
              }
            when (sortMode) {
              WorkflowSortMode.RECENT -> list.sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
              WorkflowSortMode.ALPHABETICAL -> list.sortedBy { it.name.lowercase() }
              WorkflowSortMode.NODE_COUNT -> list.sortedByDescending { it.nodeCount }
            }
          }

        Box(
          modifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding).imePadding(),
          contentAlignment = Alignment.TopCenter,
        ) {
          LazyColumn(
            modifier = Modifier.widthIn(max = 880.dp).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            item {
              OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search workflows, triggers, or folders") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("workflows_search_input"),
              )
            }

            item {
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(WorkflowFilterMode.entries) { mode ->
                  val badge =
                    when (mode) {
                      WorkflowFilterMode.ALL -> " (${data.workflows.count { it.parsedStatus() != WorkflowStatus.ARCHIVED }})"
                      WorkflowFilterMode.ACTIVE -> " (${data.workflows.count { it.parsedStatus() == WorkflowStatus.ACTIVE }})"
                      WorkflowFilterMode.DRAFT -> " (${data.workflows.count { it.parsedStatus() == WorkflowStatus.DRAFT }})"
                      WorkflowFilterMode.NEEDS_ATTENTION -> " (${attentionWorkflowIds.size})"
                      WorkflowFilterMode.FAVORITES -> " (${favoriteWorkflowIds.size})"
                      WorkflowFilterMode.TEMPLATES -> " (${starterBlueprints.size})"
                      else -> ""
                    }
                  FilterChip(
                    selected = selectedFilter == mode,
                    onClick = { selectedFilter = mode },
                    label = { Text("${mode.label}$badge") },
                    modifier = Modifier.testTag("wf_filter_${mode.name.lowercase()}"),
                  )
                }
              }
            }

            if (selectedFilter == WorkflowFilterMode.TEMPLATES) {
              item {
                Text(
                  text = "Ready-to-Use Automation Templates",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.SemiBold,
                )
              }
              items(starterBlueprints) { template ->
                TemplateBlueprintCard(
                  template = template,
                  isCreatingStarter = isCreatingStarter,
                  onUse = {
                    onCreateFromStarter(
                      data.activeWorkspace.workspaceId,
                      template.title,
                      template.description,
                      template.nodes,
                      template.edges,
                    )
                  },
                )
              }
            } else if (filtered.isEmpty()) {
              item {
                EmptyStateCard(
                  icon = Icons.Default.AccountTree,
                  title = if (data.workflows.isEmpty()) "Build your first automation" else "No matching workflows",
                  message =
                    if (data.workflows.isEmpty())
                      "Start with a blank visual graph or launch one of the beginner templates below."
                    else
                      "Try switching filter tabs or clearing your search query.",
                  actionLabel = "Create Blank Workflow",
                  onAction = { onCreateBlankWorkflow(data.activeWorkspace.workspaceId) },
                )
              }

              if (data.workflows.isEmpty()) {
                item {
                  Text(
                    text = "Beginner Starter Templates",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
                items(starterBlueprints) { template ->
                  TemplateBlueprintCard(
                    template = template,
                    isCreatingStarter = isCreatingStarter,
                    onUse = {
                      onCreateFromStarter(
                        data.activeWorkspace.workspaceId,
                        template.title,
                        template.description,
                        template.nodes,
                        template.edges,
                      )
                    },
                  )
                }
              }
            } else {
              items(filtered, key = { it.workflowId }) { wf ->
                WorkflowCard(
                  workflow = wf,
                  latestExecution = latestExecByWorkflow[wf.workflowId],
                  isFavorite = wf.workflowId in favoriteWorkflowIds,
                  needsAttention = wf.workflowId in attentionWorkflowIds,
                  folderName = workflowFolders[wf.workflowId],
                  onOpen = { onOpenWorkflow(wf) },
                  onToggleActive = { onToggleStatus(wf) },
                  onToggleFavorite = { onToggleFavorite(wf.workflowId) },
                  onRequestFolder = { folderTarget = wf },
                  onRequestExport = { exportTarget = wf },
                  onVersionInfo = { versionInfoTarget = wf },
                  onDuplicate = { onDuplicate(wf) },
                  onArchive = { onArchive(wf) },
                  onRestore = { onRestore(wf) },
                  onRequestDelete = { deleteTarget = wf },
                )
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
      title = { Text("Delete Workflow?") },
      text = { Text("Permanently remove '${target.name}' from this workspace?") },
      confirmButton = {
        Button(
          onClick = {
            onDelete(target.workflowId)
            deleteTarget = null
          }
        ) {
          Text("Delete")
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
      },
    )
  }

  folderTarget?.let { target ->
    var folderInput by remember(target.workflowId) { mutableStateOf(workflowFolders[target.workflowId].orEmpty()) }
    AlertDialog(
      onDismissRequest = { folderTarget = null },
      title = { Text("Assign Folder") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Group '${target.name}' inside a project folder.")
          OutlinedTextField(
            value = folderInput,
            onValueChange = { folderInput = it },
            label = { Text("Folder name (leave empty to clear)") },
            singleLine = true,
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onAssignFolder(target.workflowId, folderInput)
            folderTarget = null
          }
        ) { Text("Save") }
      },
      dismissButton = {
        TextButton(onClick = { folderTarget = null }) { Text("Cancel") }
      },
    )
  }

  exportTarget?.let { target ->
    val exported = remember(target.workflowId) { onExportJson(target) }
    AlertDialog(
      onDismissRequest = { exportTarget = null },
      title = { Text("Export Workflow JSON") },
      text = {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
          JsonCodeBlock(title = target.name.uppercase(), code = exported, onCopied = onCopied)
        }
      },
      confirmButton = {
        TextButton(onClick = { exportTarget = null }) { Text("Close") }
      },
    )
  }

  versionInfoTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { versionInfoTarget = null },
      title = { Text("Workflow Version Info") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(target.name, fontWeight = FontWeight.Bold)
          Text("Workflow ID: ${target.workflowId}", style = MaterialTheme.typography.bodySmall)
          Text("Version: v${target.version}", style = MaterialTheme.typography.bodySmall)
          Text("Status: ${target.parsedStatus().label}", style = MaterialTheme.typography.bodySmall)
          Text("Trigger: ${WorkflowNodeType.fromWire(target.triggerType).label}", style = MaterialTheme.typography.bodySmall)
          Text("Nodes: ${target.nodeCount} • Connections: ${target.parsedConnections().size}", style = MaterialTheme.typography.bodySmall)
        }
      },
      confirmButton = {
        Button(
          onClick = {
            versionInfoTarget = null
            onOpenWorkflow(target)
          }
        ) { Text("Open in Editor") }
      },
      dismissButton = {
        TextButton(onClick = { versionInfoTarget = null }) { Text("Close") }
      },
    )
  }

  if (showImportDialog) {
    val wsId = (dashboardState as? UiState.Success)?.data?.activeWorkspace?.workspaceId
    var jsonInput by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showImportDialog = false },
      title = { Text("Import Workflow JSON") },
      text = {
        OutlinedTextField(
          value = jsonInput,
          onValueChange = { jsonInput = it },
          label = { Text("Paste exported LWflow JSON") },
          minLines = 5,
          maxLines = 8,
          modifier = Modifier.fillMaxWidth().testTag("import_workflow_json_input"),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            if (wsId != null) {
              onImportJson(wsId, jsonInput)
            }
            showImportDialog = false
          },
          enabled = wsId != null && jsonInput.isNotBlank(),
        ) { Text("Import Draft") }
      },
      dismissButton = {
        TextButton(onClick = { showImportDialog = false }) { Text("Cancel") }
      },
    )
  }

  if (showTemplatesSheet) {
    val wsId = (dashboardState as? UiState.Success)?.data?.activeWorkspace?.workspaceId
    if (wsId != null) {
      ModalBottomSheet(
        onDismissRequest = { showTemplatesSheet = false },
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
      ) {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .navigationBarsPadding()
              .imePadding()
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 20.dp, vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text("Starter Automation Templates", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
          starterBlueprints.forEach { template ->
            TemplateBlueprintCard(
              template = template,
              isCreatingStarter = isCreatingStarter,
              onUse = {
                showTemplatesSheet = false
                onCreateFromStarter(wsId, template.title, template.description, template.nodes, template.edges)
              },
            )
          }
          Spacer(Modifier.height(20.dp))
        }
      }
    }
  }
}

@Composable
private fun TemplateBlueprintCard(
  template: StarterBlueprint,
  isCreatingStarter: Boolean,
  onUse: () -> Unit,
) {
  LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      StatusPill(label = template.category, tone = PillTone.PRIMARY)
      Text(template.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
      Text(template.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text(
        text = "${template.nodes.size} nodes • ${template.edges.size} connections",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.secondary,
      )
      Spacer(Modifier.height(4.dp))
      OutlinedButton(
        onClick = onUse,
        enabled = !isCreatingStarter,
        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
      ) {
        Text(if (isCreatingStarter) "Creating..." else "Use Template")
      }
    }
  }
}

@Composable
private fun WorkflowCard(
  workflow: WorkflowDocument,
  latestExecution: WorkflowExecution?,
  isFavorite: Boolean,
  needsAttention: Boolean,
  folderName: String?,
  onOpen: () -> Unit,
  onToggleActive: () -> Unit,
  onToggleFavorite: () -> Unit,
  onRequestFolder: () -> Unit,
  onRequestExport: () -> Unit,
  onVersionInfo: () -> Unit,
  onDuplicate: () -> Unit,
  onArchive: () -> Unit,
  onRestore: () -> Unit,
  onRequestDelete: () -> Unit,
) {
  val status = workflow.parsedStatus()
  LwflowGlassCard(
    onClick = onOpen,
    highlightBorder = status == WorkflowStatus.ACTIVE,
    modifier = Modifier.fillMaxWidth().testTag("workflow_card_${workflow.workflowId}"),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f),
        ) {
          StatusPill(label = status.label, tone = status.pillTone())
          StatusPill(label = "v${workflow.version} • ${workflow.nodeCount} nodes", tone = PillTone.NEUTRAL)
          latestExecution?.let { exec ->
            val execStatus = exec.parsedStatus()
            StatusPill(label = execStatus.label, tone = execStatus.pillTone())
          }
          if (needsAttention) {
            StatusPill(label = "Attention", tone = PillTone.ERROR)
          }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = onToggleFavorite) {
            Icon(
              imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
              contentDescription = if (isFavorite) "Remove favorite" else "Add favorite",
              tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (status != WorkflowStatus.ARCHIVED) {
            Switch(
              checked = status == WorkflowStatus.ACTIVE,
              onCheckedChange = { onToggleActive() },
              modifier = Modifier.testTag("workflow_switch_${workflow.workflowId}"),
            )
          }
        }
      }
      Spacer(Modifier.height(6.dp))
      Text(
        text = workflow.name,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (!folderName.isNullOrBlank()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
          Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.secondary)
          Spacer(Modifier.width(4.dp))
          Text(folderName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
        }
      }
      if (!workflow.description.isNullOrBlank()) {
        Spacer(Modifier.height(2.dp))
        Text(
          text = workflow.description,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(Modifier.height(10.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Trigger: ${WorkflowNodeType.fromWire(workflow.triggerType).label}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.weight(1f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = onVersionInfo) {
            Icon(Icons.Default.Info, contentDescription = "Workflow version info", modifier = Modifier.size(18.dp))
          }
          IconButton(onClick = onRequestFolder) {
            Icon(Icons.Default.DriveFileMove, contentDescription = "Move to folder", modifier = Modifier.size(18.dp))
          }
          IconButton(onClick = onRequestExport) {
            Icon(Icons.Default.Code, contentDescription = "Export JSON", modifier = Modifier.size(18.dp))
          }
          IconButton(onClick = onDuplicate) {
            Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate workflow", modifier = Modifier.size(18.dp))
          }
          if (status == WorkflowStatus.ARCHIVED) {
            IconButton(onClick = onRestore) {
              Icon(Icons.Default.Unarchive, contentDescription = "Restore workflow", modifier = Modifier.size(18.dp))
            }
          } else {
            IconButton(onClick = onArchive) {
              Icon(Icons.Default.Archive, contentDescription = "Archive workflow", modifier = Modifier.size(18.dp))
            }
          }
          IconButton(onClick = onRequestDelete) {
            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete workflow", modifier = Modifier.size(18.dp))
          }
        }
      }
    }
  }
}
