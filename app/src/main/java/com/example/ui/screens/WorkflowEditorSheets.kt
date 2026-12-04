package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.AutomationRepository
import com.example.domain.engine.AiWorkflowGenerator
import com.example.domain.model.AiAgentRoutingPolicy
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiModelConnectionSettings
import com.example.domain.model.AiModelParameters
import com.example.domain.model.AiModelRole
import com.example.domain.model.HttpMethodType
import com.example.domain.model.McpServerConnection
import com.example.domain.model.NodeCatalogItem
import com.example.domain.model.NodeCategoryCatalog
import com.example.domain.model.NodeImplementationStatus
import com.example.domain.model.SecretSanitizer
import com.example.domain.model.WorkflowConnection
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.JsonCodeBlock
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.components.accentColor
import com.example.ui.components.icon
import org.json.JSONObject

private enum class NodePaletteFilter(val label: String) {
  ALL("All (40 Categories)"),
  RUNNABLE("Runnable"),
  PLANNED("Planned"),
  TRIGGERS("Triggers"),
  AI_MCP("AI & MCP"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddWorkflowNodeSheet(
  onDismiss: () -> Unit,
  onAddNode: (WorkflowNodeType) -> Unit,
  onAddCatalogItem: ((NodeCatalogItem) -> Unit)? = null,
) {
  var searchQuery by remember { mutableStateOf("") }
  var filter by remember { mutableStateOf(NodePaletteFilter.ALL) }
  var selectedCategoryNumber by remember { mutableStateOf<Int?>(null) }

  val filteredItems =
    remember(searchQuery, filter, selectedCategoryNumber) {
      val q = searchQuery.trim().lowercase()
      NodeCategoryCatalog.items.filter { item ->
        val matchesCategory = selectedCategoryNumber == null || item.categoryNumber == selectedCategoryNumber
        val matchesFilter =
          when (filter) {
            NodePaletteFilter.ALL -> true
            NodePaletteFilter.RUNNABLE -> item.status == NodeImplementationStatus.IMPLEMENTED
            NodePaletteFilter.PLANNED -> item.status == NodeImplementationStatus.PLANNED
            NodePaletteFilter.TRIGGERS -> item.nodeType.isTrigger
            NodePaletteFilter.AI_MCP ->
              item.nodeType == WorkflowNodeType.AI_MODEL ||
                item.nodeType == WorkflowNodeType.AI_AGENT ||
                item.nodeType == WorkflowNodeType.MEMORY ||
                item.nodeType == WorkflowNodeType.MCP_TOOL
          }
        val matchesSearch =
          q.isEmpty() ||
            item.name.lowercase().contains(q) ||
            item.categoryTitle.lowercase().contains(q) ||
            item.description.lowercase().contains(q)
        matchesCategory && matchesFilter && matchesSearch
      }
    }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    LazyColumn(
      modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      item {
        Text(
          text = "Add Workflow Node",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "Browse 40 automation categories. Runnable nodes execute live; Planned items show future specs.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          label = { Text("Search 40 node categories...") },
          leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("node_palette_search_input"),
        )
      }

      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(NodePaletteFilter.entries) { f ->
            FilterChip(
              selected = filter == f && selectedCategoryNumber == null,
              onClick = {
                filter = f
                selectedCategoryNumber = null
              },
              label = { Text(f.label) },
            )
          }
        }
      }

      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(NodeCategoryCatalog.categories) { cat ->
            FilterChip(
              selected = selectedCategoryNumber == cat.number,
              onClick = {
                selectedCategoryNumber = if (selectedCategoryNumber == cat.number) null else cat.number
              },
              label = { Text("${cat.number}. ${cat.title}", maxLines = 1) },
            )
          }
        }
      }

      items(filteredItems, key = { it.id }) { item ->
        LwflowGlassCard(
          onClick = {
            if (onAddCatalogItem != null) {
              onAddCatalogItem(item)
            } else {
              onAddNode(item.nodeType)
            }
          },
          modifier = Modifier.fillMaxWidth().testTag("palette_node_${item.id}"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              color = item.nodeType.accentColor().copy(alpha = 0.14f),
              shape = MaterialTheme.shapes.small,
              modifier = Modifier.size(40.dp),
            ) {
              Icon(
                imageVector = item.nodeType.icon(),
                contentDescription = null,
                tint = item.nodeType.accentColor(),
                modifier = Modifier.padding(8.dp),
              )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = item.name,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.weight(1f),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                StatusPill(
                  label = item.status.label,
                  tone =
                    if (item.status == NodeImplementationStatus.IMPLEMENTED) PillTone.SUCCESS
                    else PillTone.WARNING,
                )
              }
              Text(
                text = "${item.categoryNumber}. ${item.categoryTitle}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = item.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
      item { Spacer(Modifier.height(24.dp)) }
    }
  }
}

private val inspectorTabTitles = listOf("Setup", "Options", "Test", "Results", "Help")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NodeInspectorSheet(
  node: WorkflowNode,
  allNodes: List<WorkflowNode>,
  connections: List<WorkflowConnection>,
  testingNodeId: String? = null,
  onDismiss: () -> Unit,
  onSaveNode: (WorkflowNode) -> Unit,
  onDeleteNode: (String) -> Unit,
  onDuplicateNode: (String) -> Unit = {},
  onAddConnection: (sourceId: String, targetId: String, branchLabel: String) -> Unit,
  onRemoveConnection: (String) -> Unit,
  onTestSingleNode: (WorkflowNode, String, (AutomationRepository.SingleNodeTestResult) -> Unit) -> Unit = { _, _, _ -> },
  onSuggestNodeField: (WorkflowNode, String, String, (AiWorkflowGenerator.AiFieldSuggestion) -> Unit) -> Unit = { _, _, _, _ -> },
  aiModels: List<AiModelConfig> = emptyList(),
  mcpServers: List<McpServerConnection> = emptyList(),
  selectedMcpToolIds: Set<String> = emptySet(),
  onOpenNode: (WorkflowNode) -> Unit = {},
  onAddTypedConnection: (sourceId: String, sourcePortId: String, targetId: String, targetPortId: String, settings: AiModelConnectionSettings) -> Unit = { s, _, t, _, _ ->
    onAddConnection(s, t, "main")
  },
  onUpdateConnection: (String, (WorkflowConnection) -> WorkflowConnection) -> Unit = { _, _ -> },
  onToggleConnectionEnabled: (String) -> Unit = {},
  onReorderConnection: (String, Int) -> Unit = { _, _ -> },
  onCreateConnectedResourceNode: (consumerNodeId: String, resourceType: WorkflowNodeType, aiModelConfig: AiModelConfig?, role: AiModelRole, mcpServer: McpServerConnection?) -> Unit = { _, _, _, _, _ -> },
) {
  var selectedTab by remember(node.id) { mutableIntStateOf(0) }
  var label by remember(node.id) { mutableStateOf(node.label) }
  var integrationId by remember(node.id) { mutableStateOf(node.integrationId) }
  var endpointOrExpr by remember(node.id) { mutableStateOf(node.endpointOrExpression) }
  var configSummary by remember(node.id) { mutableStateOf(node.configSummary) }
  var payloadTemplate by remember(node.id) { mutableStateOf(node.payloadTemplate) }
  var timeoutMsInput by remember(node.id) { mutableStateOf(node.timeoutMs.toString()) }
  var retryCountInput by remember(node.id) { mutableStateOf(node.retryCount.toString()) }
  var continueOnError by remember(node.id) { mutableStateOf(node.continueOnError) }
  var nodeEnabled by remember(node.id) { mutableStateOf(node.enabled) }
  var routingPolicy by remember(node.id) { mutableStateOf(node.parsedAgentRoutingPolicy()) }
  var modelParams by remember(node.id) { mutableStateOf(node.parsedModelParameters()) }
  var selectedAiModelConfigId by remember(node.id) { mutableStateOf(node.parsedConfigObject().optString("aiModelConfigId")) }
  var memoryNamespace by remember(node.id) { mutableStateOf(node.parsedConfigObject().optString("namespace").ifBlank { "default" }) }
  var memoryMode by remember(node.id) { mutableStateOf(node.parsedConfigObject().optString("memoryMode").ifBlank { "read_write" }) }
  var memoryLimitInput by remember(node.id) { mutableStateOf(node.parsedConfigObject().optInt("retrievalLimit", 10).toString()) }
  var editingEdgeForOverrides by remember(node.id) { mutableStateOf<WorkflowConnection?>(null) }
  var sampleTestInput by remember(node.id) { mutableStateOf("{\n  \"event\": \"test_preview\",\n  \"status\": \"ok\"\n}") }

  var showTargetPicker by remember { mutableStateOf(false) }
  var showDeleteConfirm by remember { mutableStateOf(false) }
  var stagedRemovedEdgeIds by remember(node.id) { mutableStateOf(setOf<String>()) }
  var stagedAddedConnections by remember(node.id) { mutableStateOf(listOf<Pair<String, String>>()) }
  var selectedBranch by remember(node.id) {
    mutableStateOf(
      when (node.type) {
        WorkflowNodeType.LOGIC_IF, WorkflowNodeType.DATA_FILTER -> "true"
        WorkflowNodeType.ERROR_HANDLER -> "error"
        else -> "main"
      }
    )
  }

  // Inline AI Field Assistant preview (NEVER overwrites original field unless user taps Accept)
  var loadingAiField by remember { mutableStateOf<String?>(null) }
  var pendingSuggestion by remember { mutableStateOf<AiWorkflowGenerator.AiFieldSuggestion?>(null) }
  var editableSuggestionValue by remember { mutableStateOf("") }
  var localTestResult by remember(node.id) { mutableStateOf<AutomationRepository.SingleNodeTestResult?>(null) }

  fun buildDraftNode(): WorkflowNode {
    val cfgObj = SecretSanitizer.stripSecretsFromJsonObject(node.parsedConfigObject())
    when (node.type) {
      WorkflowNodeType.AI_AGENT -> {
        cfgObj.put("routingPolicy", routingPolicy.toJson())
      }
      WorkflowNodeType.AI_MODEL -> {
        if (selectedAiModelConfigId.isNotBlank()) cfgObj.put("aiModelConfigId", selectedAiModelConfigId)
        cfgObj.put("parameters", modelParams.toJson())
      }
      WorkflowNodeType.MEMORY -> {
        cfgObj.put("namespace", memoryNamespace.trim().ifBlank { "default" })
        cfgObj.put("memoryMode", memoryMode)
        cfgObj.put("retrievalLimit", memoryLimitInput.toIntOrNull()?.coerceIn(1, 200) ?: 10)
      }
      else -> Unit
    }
    return node.copy(
      label = label.trim().ifBlank { node.type.label },
      integrationId = integrationId.trim(),
      endpointOrExpression = endpointOrExpr.trim(),
      configSummary = configSummary.trim(),
      payloadTemplate = payloadTemplate.ifBlank { "{}" },
      timeoutMs = timeoutMsInput.toIntOrNull()?.coerceIn(1000, 120000) ?: node.timeoutMs,
      retryCount = retryCountInput.toIntOrNull()?.coerceIn(0, 5) ?: node.retryCount,
      continueOnError = continueOnError,
      enabled = nodeEnabled,
      configJson = SecretSanitizer.stripSecretsFromJsonObject(cfgObj).toString(),
    )
  }

  fun triggerFieldSuggestion(fieldKey: String, currentVal: String) {
    loadingAiField = fieldKey
    onSuggestNodeField(buildDraftNode(), fieldKey, currentVal) { suggestion ->
      loadingAiField = null
      pendingSuggestion = suggestion
      editableSuggestionValue = suggestion.suggestedValue
    }
  }

  val incomingEdges = connections.filter { it.targetId == node.id }
  val visibleExistingOutgoing = connections.filter { it.sourceId == node.id && it.id !in stagedRemovedEdgeIds }
  val totalOutgoingCount = visibleExistingOutgoing.size + stagedAddedConnections.size
  val availableTargets =
    allNodes.filter { candidate ->
      candidate.id != node.id &&
        visibleExistingOutgoing.none { it.targetId == candidate.id } &&
        stagedAddedConnections.none { it.first == candidate.id }
    }
  val branchOptions =
    when (node.type) {
      WorkflowNodeType.LOGIC_IF, WorkflowNodeType.DATA_FILTER -> listOf("true", "false", "main", "error")
      else -> listOf("main", "error", "true", "false")
    }

  val sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .imePadding()
          .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Shared Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(node.type.icon(), contentDescription = null, tint = node.type.accentColor())
          Spacer(Modifier.width(8.dp))
          Column {
            Text(label.ifBlank { "Inspect Node" }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(node.type.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
          }
        }
        Row {
          IconButton(
            onClick = {
              onDuplicateNode(node.id)
              onDismiss()
            },
            modifier = Modifier.testTag("inspector_duplicate_button"),
          ) {
            Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate node")
          }
          IconButton(
            onClick = { showDeleteConfirm = true },
            modifier = Modifier.testTag("inspector_delete_icon_button"),
          ) {
            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete node", tint = MaterialTheme.colorScheme.error)
          }
        }
      }

      // 5 Inspector Tabs: Setup | Options | Test | Results | Help
      ScrollableTabRow(
        selectedTabIndex = selectedTab,
        edgePadding = 0.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        inspectorTabTitles.forEachIndexed { idx, title ->
          Tab(
            selected = selectedTab == idx,
            onClick = { selectedTab = idx },
            text = { Text(title, fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium) },
            modifier = Modifier.testTag("inspector_tab_${title.lowercase()}"),
          )
        }
      }

      // Inline AI Field Suggestion Preview Card (Accept / Edit / Reject)
      AnimatedVisibility(visible = pendingSuggestion != null) {
        pendingSuggestion?.let { suggestion ->
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("AI Suggestion • ${suggestion.fieldName}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = { pendingSuggestion = null }) {
                  Icon(Icons.Default.Close, contentDescription = "Dismiss AI suggestion")
                }
              }
              Text(suggestion.rationale, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
              OutlinedTextField(
                value = editableSuggestionValue,
                onValueChange = { editableSuggestionValue = it },
                label = { Text("Preview & Edit Before Accepting") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth().testTag("ai_field_preview_input"),
              )
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                  onClick = {
                    val accepted = editableSuggestionValue
                    when {
                      suggestion.fieldName.equals("endpoint", ignoreCase = true) -> endpointOrExpr = accepted
                      suggestion.fieldName.equals("config", ignoreCase = true) -> configSummary = accepted
                      suggestion.fieldName.equals("payload", ignoreCase = true) -> payloadTemplate = accepted
                    }
                    pendingSuggestion = null
                  },
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ai_field_accept_button"),
                ) {
                  Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Accept")
                }
                OutlinedButton(
                  onClick = { pendingSuggestion = null },
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ai_field_reject_button"),
                ) {
                  Text("Reject")
                }
              }
            }
          }
        }
      }

      when (selectedTab) {
        0 -> {
          // ---- TAB 1: SETUP ----
          OutlinedTextField(
            value = label,
            onValueChange = { label = it },
            label = { Text("Node Label") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("inspector_label_input"),
          )

          if (node.type == WorkflowNodeType.ACTION_HTTP) {
            val currentMethod =
              HttpMethodType.entries.firstOrNull {
                configSummary.trim().uppercase().startsWith(it.wireValue)
              } ?: if (payloadTemplate.trim().let { it.isNotEmpty() && it != "{}" }) HttpMethodType.POST else HttpMethodType.GET
            Text("HTTP Method", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(HttpMethodType.entries) { method ->
                FilterChip(
                  selected = currentMethod == method,
                  onClick = {
                    val stripped =
                      configSummary.trim().replace(Regex("^(GET|POST|PUT|PATCH|DELETE)\\s*", RegexOption.IGNORE_CASE), "")
                    configSummary = if (stripped.isBlank()) method.wireValue else "${method.wireValue} $stripped"
                  },
                  label = { Text(method.wireValue) },
                )
              }
            }
          }

          if (node.type == WorkflowNodeType.AI_AGENT) {
            AiAgentInspectorSetupSection(
              agentNode = node,
              allNodes = allNodes,
              connections = connections,
              aiModels = aiModels,
              mcpServers = mcpServers,
              selectedMcpToolIds = selectedMcpToolIds,
              routingPolicy = routingPolicy,
              onRoutingPolicyChange = { routingPolicy = it },
              onAddTypedConnection = onAddTypedConnection,
              onUpdateConnection = onUpdateConnection,
              onToggleConnectionEnabled = onToggleConnectionEnabled,
              onReorderConnection = onReorderConnection,
              onRemoveConnection = onRemoveConnection,
              onCreateConnectedResourceNode = onCreateConnectedResourceNode,
              onOpenNode = { target ->
                onSaveNode(buildDraftNode())
                onOpenNode(target)
              },
              onEditConnectionOverrides = { edge -> editingEdgeForOverrides = edge },
            )
          }

          if (node.type == WorkflowNodeType.AI_MODEL) {
            AiModelNodeInspectorSection(
              modelNode = node,
              allNodes = allNodes,
              connections = connections,
              aiModels = aiModels,
              selectedConfigId = selectedAiModelConfigId,
              parameters = modelParams,
              onSelectAiModelConfig = { cfg ->
                selectedAiModelConfigId = cfg.id
                endpointOrExpr = cfg.modelName
                integrationId = cfg.providerId
                configSummary = cfg.resolvedProviderName
              },
              onParametersChange = { modelParams = it },
              onOpenAgentNode = { agent ->
                onSaveNode(buildDraftNode())
                onOpenNode(agent)
              },
            )
          }

          if (node.type == WorkflowNodeType.MEMORY) {
            Text("AI Memory Configuration", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            OutlinedTextField(
              value = memoryNamespace,
              onValueChange = { memoryNamespace = it },
              label = { Text("Memory Namespace (isolated per workspace & user)") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("memory_namespace_input"),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FilterChip(
                selected = memoryMode == "read_write",
                onClick = { memoryMode = "read_write" },
                label = { Text("Read / Write") },
              )
              FilterChip(
                selected = memoryMode == "read_only",
                onClick = { memoryMode = "read_only" },
                label = { Text("Read-Only") },
              )
            }
            OutlinedTextField(
              value = memoryLimitInput,
              onValueChange = { memoryLimitInput = it.filter(Char::isDigit) },
              label = { Text("Retrieval Limit (entries)") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
          }

          OutlinedTextField(
            value = endpointOrExpr,
            onValueChange = { endpointOrExpr = it },
            label = {
              Text(
                when (node.type) {
                  WorkflowNodeType.ACTION_HTTP -> "HTTPS URL (supports {{ \$json.* }})"
                  WorkflowNodeType.TRIGGER_SCHEDULE -> "Cron Expression (e.g. 0 * * * *)"
                  WorkflowNodeType.LOGIC_IF, WorkflowNodeType.DATA_FILTER -> "Condition Expression"
                  WorkflowNodeType.TRIGGER_WEBHOOK -> "Webhook Path (e.g. /hooks/orders)"
                  WorkflowNodeType.AI_MODEL, WorkflowNodeType.AI_AGENT -> "Connected Model Name or ID"
                  else -> "Endpoint / Expression / Tool Name"
                }
              )
            },
            trailingIcon = {
              IconButton(
                onClick = { triggerFieldSuggestion("endpoint", endpointOrExpr) },
                enabled = loadingAiField == null,
                modifier = Modifier.testTag("ai_suggest_endpoint_button"),
              ) {
                if (loadingAiField == "endpoint") {
                  CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                  Icon(Icons.Default.AutoAwesome, contentDescription = "AI suggest endpoint", tint = MaterialTheme.colorScheme.primary)
                }
              }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("inspector_endpoint_input"),
          )

          OutlinedTextField(
            value = configSummary,
            onValueChange = { configSummary = it },
            label = {
              Text(
                if (node.type == WorkflowNodeType.AI_MODEL || node.type == WorkflowNodeType.AI_AGENT)
                  "Prompt / Instruction"
                else
                  "Configuration Summary"
              )
            },
            trailingIcon = {
              IconButton(
                onClick = { triggerFieldSuggestion("config", configSummary) },
                enabled = loadingAiField == null,
                modifier = Modifier.testTag("ai_suggest_config_button"),
              ) {
                if (loadingAiField == "config") {
                  CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                  Icon(Icons.Default.AutoAwesome, contentDescription = "AI suggest configuration", tint = MaterialTheme.colorScheme.primary)
                }
              }
            },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth(),
          )

          OutlinedTextField(
            value = integrationId,
            onValueChange = { integrationId = it },
            label = { Text("Linked Integration / Server ID (optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )

          OutlinedTextField(
            value = payloadTemplate,
            onValueChange = { payloadTemplate = it },
            label = { Text("JSON Payload Template") },
            trailingIcon = {
              IconButton(
                onClick = { triggerFieldSuggestion("payload", payloadTemplate) },
                enabled = loadingAiField == null,
                modifier = Modifier.testTag("ai_suggest_payload_button"),
              ) {
                if (loadingAiField == "payload") {
                  CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                  Icon(Icons.Default.AutoAwesome, contentDescription = "AI suggest payload JSON", tint = MaterialTheme.colorScheme.primary)
                }
              }
            },
            minLines = 3,
            maxLines = 6,
            modifier = Modifier.fillMaxWidth(),
          )

          // Incoming & Outgoing Connections
          Text("Incoming Connections (${incomingEdges.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
          if (incomingEdges.isEmpty()) {
            Text(
              text = if (node.type.isTrigger) "Root trigger node (no upstream nodes required)." else "No incoming connection yet.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            incomingEdges.forEach { edge ->
              val srcName = allNodes.firstOrNull { it.id == edge.sourceId }?.label ?: edge.sourceId
              Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text("$srcName -> this (${edge.branchLabel})", style = MaterialTheme.typography.bodySmall)
                }
              }
            }
          }

          Text("Outgoing Connections ($totalOutgoingCount)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
          visibleExistingOutgoing.forEach { edge ->
            val targetName = allNodes.firstOrNull { it.id == edge.targetId }?.label ?: edge.targetId
            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("-> $targetName (${edge.branchLabel})", style = MaterialTheme.typography.bodySmall)
                IconButton(onClick = { stagedRemovedEdgeIds = stagedRemovedEdgeIds + edge.id }) {
                  Icon(Icons.Default.DeleteOutline, contentDescription = "Remove connection")
                }
              }
            }
          }
          stagedAddedConnections.forEach { (targetId, branch) ->
            val targetName = allNodes.firstOrNull { it.id == targetId }?.label ?: targetId
            Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f), shape = MaterialTheme.shapes.small) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("-> $targetName ($branch • pending)", style = MaterialTheme.typography.bodySmall)
                IconButton(onClick = { stagedAddedConnections = stagedAddedConnections.filterNot { it.first == targetId } }) {
                  Icon(Icons.Default.DeleteOutline, contentDescription = "Remove pending connection")
                }
              }
            }
          }

          if (availableTargets.isNotEmpty()) {
            OutlinedButton(
              onClick = { showTargetPicker = !showTargetPicker },
              modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
            ) {
              Icon(Icons.Default.AddLink, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(if (showTargetPicker) "Hide Target Nodes" else "Connect to Another Node")
            }
            if (showTargetPicker) {
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(branchOptions) { branch ->
                  FilterChip(
                    selected = selectedBranch == branch,
                    onClick = { selectedBranch = branch },
                    label = { Text("Branch: $branch") },
                  )
                }
              }
              availableTargets.forEach { target ->
                OutlinedButton(
                  onClick = {
                    stagedAddedConnections = stagedAddedConnections + (target.id to selectedBranch)
                    showTargetPicker = false
                  },
                  modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                ) {
                  Text("Link -> ${target.label} ($selectedBranch)")
                }
              }
            }
          }
        }

        1 -> {
          // ---- TAB 2: OPTIONS ----
          Text("Execution & Reliability Options", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          OutlinedTextField(
            value = timeoutMsInput,
            onValueChange = { timeoutMsInput = it.filter { ch -> ch.isDigit() } },
            label = { Text("Timeout (milliseconds)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("inspector_timeout_input"),
          )
          OutlinedTextField(
            value = retryCountInput,
            onValueChange = { retryCountInput = it.filter { ch -> ch.isDigit() } },
            label = { Text("Retry Attempts (0–5)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("inspector_retry_input"),
          )
          LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Node Enabled", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text("Disabled nodes and their attached bindings are skipped during execution.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Switch(
                checked = nodeEnabled,
                onCheckedChange = { nodeEnabled = it },
                modifier = Modifier.testTag("inspector_node_enabled_switch"),
              )
            }
          }
          LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Continue Workflow on Error", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text("Allow downstream error branches to run cleanly if this node fails.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Switch(checked = continueOnError, onCheckedChange = { continueOnError = it })
            }
          }
        }

        2 -> {
          // ---- TAB 3: TEST ----
          val isRunningThis = testingNodeId == node.id
          Text("Single-Node Live Test", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          Text(
            text = "Executes this node independently with your sample JSON input without saving unfinished edits.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = sampleTestInput,
            onValueChange = { sampleTestInput = it },
            label = { Text("Sample Upstream Input ({{ \$json.input }})") },
            minLines = 3,
            maxLines = 6,
            modifier = Modifier.fillMaxWidth().testTag("inspector_test_input"),
          )
          Button(
            onClick = {
              onTestSingleNode(buildDraftNode(), sampleTestInput) { res ->
                localTestResult = res
                selectedTab = 3
              }
            },
            enabled = !isRunningThis,
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("inspector_run_node_test_button"),
          ) {
            if (isRunningThis) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
              Spacer(Modifier.width(8.dp))
              Text("Running Node Test...")
            } else {
              Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Run Node Test")
            }
          }
        }

        3 -> {
          // ---- TAB 4: RESULTS ----
          val displayError = localTestResult?.errorMessage?.takeIf { it.isNotBlank() } ?: node.lastTestError.takeIf { it.isNotBlank() }
          val displayOutput = localTestResult?.outputPreview?.takeIf { it.isNotBlank() } ?: node.lastTestOutput.takeIf { it.isNotBlank() }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Latest Node Test Results", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            localTestResult?.let { res ->
              StatusPill(
                label = if (res.succeeded) "Passed • ${res.durationMs}ms" else "Failed",
                tone = if (res.succeeded) PillTone.SUCCESS else PillTone.ERROR,
              )
            }
          }
          if (displayError != null) {
            ErrorStateCard(message = displayError)
          }
          if (displayOutput != null) {
            JsonCodeBlock(title = "NODE OUTPUT PREVIEW", code = displayOutput, onCopied = {})
          } else if (displayError == null) {
            Text(
              text = "No test output captured yet for this node. Open the Test tab and tap 'Run Node Test'.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        else -> {
          // ---- TAB 5: HELP ----
          val guide = remember(node.type) { NodeCategoryCatalog.helpGuideFor(node.type) }
          LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text("${node.type.label} Documentation", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Text("Purpose: ${guide.purpose}", style = MaterialTheme.typography.bodySmall)
              Text("Inputs: ${guide.inputs}", style = MaterialTheme.typography.bodySmall)
              Text("Outputs: ${guide.outputs}", style = MaterialTheme.typography.bodySmall)
              Text("Example Config: ${guide.exampleConfig}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
              Text("Common Errors: ${guide.commonErrors}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
          }
        }
      }

      // Shared Footer: Reset & Apply Changes
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
          onClick = {
            label = node.label
            integrationId = node.integrationId
            endpointOrExpr = node.endpointOrExpression
            configSummary = node.configSummary
            payloadTemplate = node.payloadTemplate
            timeoutMsInput = node.timeoutMs.toString()
            retryCountInput = node.retryCount.toString()
            continueOnError = node.continueOnError
            stagedRemovedEdgeIds = emptySet()
            stagedAddedConnections = emptyList()
          },
          modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("inspector_reset_button"),
        ) {
          Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Reset")
        }
        Button(
          onClick = {
            onSaveNode(buildDraftNode())
            stagedRemovedEdgeIds.forEach(onRemoveConnection)
            stagedAddedConnections.forEach { (targetId, branch) ->
              onAddConnection(node.id, targetId, branch)
            }
            onDismiss()
          },
          modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("inspector_apply_button"),
        ) {
          Text("Apply Changes")
        }
      }
      Spacer(Modifier.height(20.dp))
    }
  }

  if (showDeleteConfirm) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      title = { Text("Delete Node?") },
      text = { Text("Remove '${label.ifBlank { node.label }}' and its connected edges from this workflow?") },
      confirmButton = {
        Button(
          onClick = {
            showDeleteConfirm = false
            onDeleteNode(node.id)
            onDismiss()
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("confirm_delete_node_button"),
        ) { Text("Delete") }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
      },
    )
  }

  editingEdgeForOverrides?.let { edge ->
    val srcNode = allNodes.firstOrNull { it.id == edge.sourceId }
    val dstNode = allNodes.firstOrNull { it.id == edge.targetId }
    val srcCfgId = srcNode?.parsedConfigObject()?.optString("aiModelConfigId").orEmpty()
    val matchedCfg =
      aiModels.firstOrNull { srcCfgId.isNotBlank() && it.id == srcCfgId }
        ?: aiModels.firstOrNull {
          val ref = srcNode?.endpointOrExpression.orEmpty()
          ref.isNotBlank() && (it.id == ref || it.modelName.equals(ref, ignoreCase = true))
        }
    ConnectionOverridesDialog(
      connection = edge,
      sourceNode = srcNode,
      targetNode = dstNode,
      support = matchedCfg?.supportedParameters() ?: com.example.domain.model.ModelParameterSupport(),
      onDismiss = { editingEdgeForOverrides = null },
      onSave = { updated ->
        onUpdateConnection(updated.id) { updated }
      },
    )
  }
}
