package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesomeMosaic
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.UiState
import com.example.domain.model.WorkflowConnection
import com.example.domain.model.WorkflowDocument
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import com.example.domain.model.WorkflowStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.components.pillTone
import com.example.ui.viewmodel.WorkspaceDashboardSnapshot

private data class StarterBlueprint(
  val title: String,
  val description: String,
  val nodes: List<WorkflowNode>,
  val edges: List<WorkflowConnection>,
)

private val starterBlueprints =
  listOf(
    StarterBlueprint(
      title = "Webhook -> Gemini Summary -> Slack",
      description = "Classify incoming JSON payloads with Gemini and post alerts to HTTPS webhook.",
      nodes =
        listOf(
          WorkflowNode("n1", WorkflowNodeType.TRIGGER_WEBHOOK, "Incoming Webhook", endpointOrExpression = "/hooks/triage", posX = 80f, posY = 120f),
          WorkflowNode("n2", WorkflowNodeType.AI_MODEL, "Gemini Classifier", configSummary = "Summarize incoming event JSON and assign urgency.", posX = 320f, posY = 120f),
          WorkflowNode("n3", WorkflowNodeType.ACTION_HTTP, "Post Alert Webhook", endpointOrExpression = "https://httpbin.org/post", posX = 560f, posY = 120f),
        ),
      edges =
        listOf(
          WorkflowConnection("e1", "n1", "n2"),
          WorkflowConnection("e2", "n2", "n3"),
        ),
    ),
    StarterBlueprint(
      title = "Scheduled API Health Check",
      description = "Poll production HTTPS endpoint and route failures to Error Handler.",
      nodes =
        listOf(
          WorkflowNode("n1", WorkflowNodeType.TRIGGER_SCHEDULE, "Every 15 Minutes", endpointOrExpression = "*/15 * * * *", posX = 80f, posY = 120f),
          WorkflowNode("n2", WorkflowNodeType.ACTION_HTTP, "GET Health Endpoint", endpointOrExpression = "https://httpbin.org/json", posX = 320f, posY = 120f),
          WorkflowNode("n3", WorkflowNodeType.LOGIC_IF, "Status == 200?", endpointOrExpression = "{{ \$json.n2 }}", posX = 560f, posY = 120f),
        ),
      edges =
        listOf(
          WorkflowConnection("e1", "n1", "n2"),
          WorkflowConnection("e2", "n2", "n3"),
        ),
    ),
  )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkflowsScreen(
  dashboardState: UiState<WorkspaceDashboardSnapshot>,
  onCreateBlankWorkflow: (workspaceId: String) -> Unit,
  onCreateFromStarter: (workspaceId: String, name: String, desc: String, nodes: List<WorkflowNode>, edges: List<WorkflowConnection>) -> Unit,
  onOpenWorkflow: (WorkflowDocument) -> Unit,
  onToggleStatus: (WorkflowDocument) -> Unit,
  onDuplicate: (WorkflowDocument) -> Unit,
  onArchive: (WorkflowDocument) -> Unit,
  onDelete: (String) -> Unit,
  isCreatingStarter: Boolean = false,
  onRestore: (WorkflowDocument) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  var searchQuery by remember { mutableStateOf("") }
  var selectedStatus by remember { mutableStateOf<WorkflowStatus?>(null) }
  var deleteTarget by remember { mutableStateOf<WorkflowDocument?>(null) }
  var showTemplatesSheet by remember { mutableStateOf(false) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      TopAppBar(
        title = { Text("Workflows", fontWeight = FontWeight.Bold) },
        actions = {
          val wsId = (dashboardState as? UiState.Success)?.data?.activeWorkspace?.workspaceId
          if (wsId != null) {
            TextButton(
              onClick = { showTemplatesSheet = true },
              modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("workflows_templates_button"),
            ) {
              Icon(Icons.Default.AutoAwesomeMosaic, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("Blueprints")
            }
          }
        },
      )
    },
    floatingActionButton = {
      val wsId = (dashboardState as? UiState.Success)?.data?.activeWorkspace?.workspaceId
      if (wsId != null) {
        FloatingActionButton(
          onClick = { onCreateBlankWorkflow(wsId) },
          modifier = Modifier.testTag("fab_new_workflow"),
        ) {
          Icon(Icons.Default.Add, contentDescription = "Create workflow")
        }
      }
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
        val filtered =
          remember(data.workflows, searchQuery, selectedStatus) {
            val q = searchQuery.trim().lowercase()
            data.workflows.filter { wf ->
              val statusOk = selectedStatus == null || wf.parsedStatus() == selectedStatus
              val queryOk =
                q.isEmpty() ||
                  wf.name.lowercase().contains(q) ||
                  wf.description.orEmpty().lowercase().contains(q) ||
                  wf.triggerType.lowercase().contains(q)
              statusOk && queryOk
            }
          }

        Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
          LazyColumn(
            modifier = Modifier.widthIn(max = 880.dp).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            item {
              OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search workflows") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("workflows_search_input"),
              )
            }

            item {
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                  FilterChip(
                    selected = selectedStatus == null,
                    onClick = { selectedStatus = null },
                    label = { Text("All (${data.workflows.size})") },
                  )
                }
                items(WorkflowStatus.entries) { status ->
                  val count = data.workflows.count { it.parsedStatus() == status }
                  FilterChip(
                    selected = selectedStatus == status,
                    onClick = { selectedStatus = if (selectedStatus == status) null else status },
                    label = { Text("${status.label} ($count)") },
                  )
                }
              }
            }

            if (filtered.isEmpty()) {
              item {
                EmptyStateCard(
                  icon = Icons.Default.AccountTree,
                  title = if (data.workflows.isEmpty()) "Build your first automation" else "No matching workflows",
                  message =
                    if (data.workflows.isEmpty())
                      "Start with a blank visual graph or launch one of the starter blueprints below."
                    else
                      "Try clearing your search or status filter.",
                  actionLabel = "Create Blank Workflow",
                  onAction = { onCreateBlankWorkflow(data.activeWorkspace.workspaceId) },
                )
              }

              if (data.workflows.isEmpty()) {
                item {
                  Text(
                    text = "Starter Automation Templates",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
                items(starterBlueprints) { template ->
                  Card(
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                  ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                      Text(template.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                      Spacer(Modifier.height(4.dp))
                      Text(template.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      Spacer(Modifier.height(10.dp))
                      OutlinedButton(
                        onClick = {
                          onCreateFromStarter(
                            data.activeWorkspace.workspaceId,
                            template.title,
                            template.description,
                            template.nodes,
                            template.edges,
                          )
                        },
                        enabled = !isCreatingStarter,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                      ) {
                        Text(if (isCreatingStarter) "Creating..." else "Use Blueprint")
                      }
                    }
                  }
                }
              }
            } else {
              items(filtered, key = { it.workflowId }) { wf ->
                WorkflowCard(
                  workflow = wf,
                  onOpen = { onOpenWorkflow(wf) },
                  onToggleActive = { onToggleStatus(wf) },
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
  if (showTemplatesSheet) {
    val wsId = (dashboardState as? UiState.Success)?.data?.activeWorkspace?.workspaceId
    if (wsId != null) {
      ModalBottomSheet(onDismissRequest = { showTemplatesSheet = false }) {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .verticalScroll(rememberScrollState())
              .navigationBarsPadding()
              .padding(horizontal = 20.dp, vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text("Starter Automation Blueprints", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
          starterBlueprints.forEach { template ->
            Card(
              modifier = Modifier.fillMaxWidth(),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Text(template.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(template.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                  onClick = {
                    showTemplatesSheet = false
                    onCreateFromStarter(wsId, template.title, template.description, template.nodes, template.edges)
                  },
                  enabled = !isCreatingStarter,
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                  Text(if (isCreatingStarter) "Creating..." else "Use Blueprint")
                }
              }
            }
          }
          Spacer(Modifier.height(20.dp))
        }
      }
    }
  }
}

@Composable
private fun WorkflowCard(
  workflow: WorkflowDocument,
  onOpen: () -> Unit,
  onToggleActive: () -> Unit,
  onDuplicate: () -> Unit,
  onArchive: () -> Unit,
  onRestore: () -> Unit,
  onRequestDelete: () -> Unit,
) {
  val status = workflow.parsedStatus()
  Card(
    onClick = onOpen,
    modifier = Modifier.fillMaxWidth().testTag("workflow_card_${workflow.workflowId}"),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          StatusPill(label = status.label, tone = status.pillTone())
          StatusPill(label = "v${workflow.version} • ${workflow.nodeCount} nodes", tone = PillTone.NEUTRAL)
        }
        if (status != WorkflowStatus.ARCHIVED) {
          Switch(
            checked = status == WorkflowStatus.ACTIVE,
            onCheckedChange = { onToggleActive() },
            modifier = Modifier.testTag("workflow_switch_${workflow.workflowId}"),
          )
        }
      }
      Spacer(Modifier.height(8.dp))
      Text(
        text = workflow.name,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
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
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = onDuplicate) {
            Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate workflow", modifier = Modifier.size(19.dp))
          }
          if (status == WorkflowStatus.ARCHIVED) {
            IconButton(onClick = onRestore) {
              Icon(Icons.Default.Unarchive, contentDescription = "Restore workflow", modifier = Modifier.size(19.dp))
            }
          } else {
            IconButton(onClick = onArchive) {
              Icon(Icons.Default.Archive, contentDescription = "Archive workflow", modifier = Modifier.size(19.dp))
            }
          }
          IconButton(onClick = onRequestDelete) {
            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete workflow", modifier = Modifier.size(19.dp))
          }
        }
      }
    }
  }
}
