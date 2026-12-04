package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Sync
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.domain.model.CustomConnectorType
import com.example.domain.model.HttpMethodType
import com.example.domain.model.McpAuthMode
import com.example.domain.model.McpServerConnection
import com.example.domain.model.McpServerStatus
import com.example.domain.model.McpTransport
import com.example.domain.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.JsonCodeBlock
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.HttpTestUiState
import com.example.ui.viewmodel.WorkspaceDashboardSnapshot

import com.example.data.remote.McpDiscoveryResult
import com.example.data.remote.McpToolCallResult
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import com.example.domain.model.McpToolSummary
import androidx.compose.material3.TextButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun McpHubScreen(
  dashboardState: UiState<WorkspaceDashboardSnapshot>,
  isSyncingMcp: Boolean,
  syncingServerId: String? = null,
  onBack: () -> Unit,
  onSaveAndSyncMcp: (
    workspaceId: String,
    existingServerId: String?,
    name: String,
    endpointUrl: String,
    transport: String,
    authMode: String,
    requiresApproval: Boolean,
    rawToken: String,
    onComplete: (McpDiscoveryResult?) -> Unit,
  ) -> Unit,
  onDeleteMcpServer: (String) -> Unit,
  /** Invoke a discovered tool on a connected server. */
  onCallMcpTool: (serverId: String, toolName: String, arguments: Map<String, Any>?) -> Unit = { _, _, _ -> },
  selectedMcpToolIds: Set<String> = emptySet(),
  /** Toggle whether a discovered tool is enabled (permissioned) for use. */
  onToggleMcpTool: (serverId: String, toolName: String) -> Unit = { _, _ -> },
  /** Tool names currently enabled per server ("serverId::toolName"). */
  enabledMcpToolIds: Set<String> = emptySet(),
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  var serverName by remember { mutableStateOf("") }
  var endpointUrl by remember { mutableStateOf("https://") }
  var selectedTransport by remember { mutableStateOf(McpTransport.STREAMABLE_HTTP) }
  var selectedAuth by remember { mutableStateOf(McpAuthMode.BEARER) }
  var requiresApproval by remember { mutableStateOf(true) }
  var bearerToken by remember { mutableStateOf("") }

  /** Tool selected for detail view ("serverId::toolName"). */
  var selectedToolKey by remember { mutableStateOf<String?>(null) }
  /** Last tool-invocation result. */
  var mcpTestResult by remember { mutableStateOf<McpToolCallResult?>(null) }
  /** Tool currently being invoked ("serverId::toolName"). */
  var testingToolKey by remember { mutableStateOf<String?>(null) }

  /** Helper: is a given tool enabled for a given server? */
  fun isToolEnabled(serverId: String, toolName: String): Boolean =
    selectedMcpToolIds.contains("$serverId::$toolName")

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      TopAppBar(
        title = { Text("MCP Server Hub", fontWeight = FontWeight.Bold) },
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
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding).imePadding(), contentAlignment = Alignment.TopCenter) {
          LazyColumn(
            modifier = Modifier.widthIn(max = 880.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            item {
              Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
              ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Text("LWflow MCP Architecture", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                  Text(
                    text = "Connect remote Streamable HTTP or SSE MCP servers via JSON-RPC 2.0 (initialize, tools/list, resources/list, prompts/list). Stdio servers are hosted remotely on your backend bridge, not spawned locally on Android.",
                    style = MaterialTheme.typography.bodySmall,
                  )
                }
              }
            }

            item {
              Card(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Text("Register Remote MCP Server", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  OutlinedTextField(
                    value = serverName,
                    onValueChange = { serverName = it },
                    label = { Text("Server Name (e.g. GitHub MCP Gateway)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("mcp_name_input"),
                  )
                  OutlinedTextField(
                    value = endpointUrl,
                    onValueChange = { endpointUrl = it },
                    label = { Text("HTTPS Endpoint URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("mcp_url_input"),
                  )
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(McpTransport.entries) { t ->
                      FilterChip(
                        selected = selectedTransport == t,
                        onClick = { selectedTransport = t },
                        label = { Text(t.label) },
                      )
                    }
                  }
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(McpAuthMode.entries) { auth ->
                      FilterChip(
                        selected = selectedAuth == auth,
                        onClick = { selectedAuth = auth },
                        label = { Text(auth.label) },
                      )
                    }
                  }
                  if (selectedAuth != McpAuthMode.NONE) {
                    OutlinedTextField(
                      value = bearerToken,
                      onValueChange = { bearerToken = it },
                      label = { Text("Auth Token / API Key (Keystore encrypted)") },
                      visualTransformation = PasswordVisualTransformation(),
                      singleLine = true,
                      modifier = Modifier.fillMaxWidth(),
                    )
                  }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text("Require human approval before tool calls", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = requiresApproval, onCheckedChange = { requiresApproval = it })
                  }
                  val trimmedUrl = endpointUrl.trim()
                  val hasEndpointHost =
                    trimmedUrl.removePrefix("https://").removePrefix("http://").trim().isNotEmpty() &&
                      (trimmedUrl.startsWith("https://", ignoreCase = true) || trimmedUrl.startsWith("http://", ignoreCase = true))
                  val isRegisterSyncing = isSyncingMcp && syncingServerId == null
                  Button(
                    onClick = {
                      onSaveAndSyncMcp(
                        data.activeWorkspace.workspaceId,
                        null,
                        serverName,
                        endpointUrl,
                        selectedTransport.wireValue,
                        selectedAuth.wireValue,
                        requiresApproval,
                        bearerToken,
                      ) { discovery ->
                        if (discovery != null) {
                          serverName = ""
                          endpointUrl = "https://"
                          bearerToken = ""
                        }
                      }
                    },
                    enabled = !isSyncingMcp && serverName.isNotBlank() && hasEndpointHost,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("mcp_sync_button"),
                  ) {
                    if (isRegisterSyncing) {
                      CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                      Spacer(Modifier.width(8.dp))
                      Text("Discovering Tools...")
                    } else {
                      Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(Modifier.width(6.dp))
                      Text("Save & Discover MCP Capabilities")
                    }
                  }
                }
              }
            }

            if (data.mcpServers.isEmpty()) {
              item {
                EmptyStateCard(
                  icon = Icons.Default.Hub,
                  title = "No MCP servers connected",
                  message = "Add an HTTPS MCP endpoint above to inspect live tools, resources, and prompts.",
                )
              }
            } else {
              items(data.mcpServers, key = { it.serverId }) { server ->
                McpServerCard(
                  server = server,
                  isAnySyncing = isSyncingMcp,
                  isSyncingThis = isSyncingMcp && syncingServerId == server.serverId,
                  onResync = {
                    onSaveAndSyncMcp(
                      server.workspaceId,
                      server.serverId,
                      server.name,
                      server.endpointUrl,
                      server.transport,
                      server.authMode,
                      server.requiresApproval,
                      "",
                    ) {}
                  },
                  onDelete = { onDeleteMcpServer(server.serverId) },
                  onCallMcpTool = { toolName, arguments ->
                    onCallMcpTool(server.serverId, toolName, arguments)
                  },
                  onToggleMcpTool = { toolName ->
                    onToggleMcpTool(server.serverId, toolName)
                  },
                  enabledToolIds = selectedMcpToolIds.filter { it.startsWith("${server.serverId}::") }
                    .map { it.removePrefix("${server.serverId}::") },
                  testingToolKey = testingToolKey,
                  mcpTestResult = mcpTestResult,
                  onSelectTool = { selectedToolKey = it },
                  onStartToolTest = {
                    mcpTestResult = null
                    testingToolKey = it
                  },
                )
              }
            }
          }
          // Tool detail dialog overlay.
          selectedToolKey?.let { toolKey ->
            val serverId = toolKey.substringBeforeLast("::")
            val toolName = toolKey.substringAfterLast("::")
            val tool = data.mcpServers
              .firstOrNull { it.serverId == serverId }
              ?.parsedTools()
              ?.firstOrNull { it.name == toolName }
            if (tool != null) {
              McpToolDetailDialog(tool = tool, onDismiss = { selectedToolKey = null })
            }
          }
        }
      }
    }
  }
}

@Composable
private fun McpServerCard(
  server: McpServerConnection,
  isAnySyncing: Boolean,
  isSyncingThis: Boolean,
  onResync: () -> Unit,
  onDelete: () -> Unit,
  onCallMcpTool: (toolName: String, arguments: Map<String, Any>?) -> Unit,
  onToggleMcpTool: (toolName: String) -> Unit,
  enabledToolIds: List<String>,
  testingToolKey: String?,
  mcpTestResult: McpToolCallResult?,
  onSelectTool: (String) -> Unit = {},
  onStartToolTest: (String) -> Unit = {},
) {
  val status = server.parsedStatus()
  val tone =
    when (status) {
      McpServerStatus.CONNECTED -> PillTone.SUCCESS
      McpServerStatus.ERROR -> PillTone.ERROR
      McpServerStatus.UNTESTED -> PillTone.WARNING
    }
  val tools = server.parsedTools()
  val serverId = server.serverId

  /** Is a given tool enabled (permissioned) for this server? */
  fun isToolEnabled(toolName: String): Boolean = enabledToolIds.contains(toolName)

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
        Column(modifier = Modifier.weight(1f)) {
          Text(server.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(server.endpointUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
        StatusPill(label = status.label, tone = tone)
      }
      Text(
        text = "${tools.size} tools • ${server.resourcesCount} resources • ${server.promptsCount} prompts • Approval: ${if (server.requiresApproval) "Required" else "Auto"}",
        style = MaterialTheme.typography.labelMedium,
      )
      if (!server.lastError.isNullOrBlank()) {
        Text(server.lastError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
      }

      // Tool list: each tool row shows name/description, enable toggle, and test button.
      if (tools.isEmpty()) {
        Text("No tools discovered yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      } else {
        tools.forEach { tool ->
          val isEnabled = isToolEnabled(tool.name)
          val isTesting = testingToolKey == "$serverId::${tool.name}"
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            // Tap tool row to view input schema detail.
            Column(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .clickable { onSelectTool("$serverId::${tool.name}") }
                .padding(vertical = 4.dp),
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(
                  imageVector = if (isEnabled) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                  contentDescription = if (isEnabled) "Enabled" else "Disabled",
                  tint = if (isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(16.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                  Text(tool.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                  Text(tool.description.ifBlank { "No description" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }
            }
            Row(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              // Enable/disable toggle.
              OutlinedButton(
                onClick = { onToggleMcpTool(tool.name) },
                enabled = !isAnySyncing,
                modifier = Modifier.defaultMinSize(minHeight = 40.dp),
              ) {
                Text(if (isEnabled) "Enabled" else "Enable", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
              }
              // Test invocation.
              OutlinedButton(
                onClick = {
                  onStartToolTest("$serverId::${tool.name}")
                  val emptyArgs = mutableMapOf<String, Any>()
                  onCallMcpTool(tool.name, emptyArgs)
                },
                enabled = isEnabled && !isAnySyncing && !isTesting,
                modifier = Modifier.defaultMinSize(minHeight = 40.dp),
              ) {
                if (isTesting) {
                  CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                  Spacer(Modifier.width(6.dp))
                  Text("Testing...", style = MaterialTheme.typography.labelSmall)
                } else {
                  Text("Test", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
                }
              }
            }
          }
        }
      }

      // Tool invocation result.
      mcpTestResult?.let { result ->
        Surface(
          color = if (result.ok) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f),
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(
                imageVector = if (result.ok) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                contentDescription = if (result.ok) "Success" else "Error",
                tint = if (result.ok) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = result.toolName,
                style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium,
              )
            }
            Text(
              text = if (result.ok) result.output ?: "No output returned." else result.errorMessage ?: "Tool call failed.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 4,
              overflow = TextOverflow.Ellipsis,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("${result.durationMs}ms", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              if (result.isError) {
                OutlinedButton(
                  onClick = { onStartToolTest("") },
                  modifier = Modifier.defaultMinSize(minHeight = 32.dp),
                ) {
                  Text("Dismiss", style = MaterialTheme.typography.labelSmall)
                }
              }
            }
          }
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = onResync,
          enabled = !isAnySyncing,
          modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
        ) {
          if (isSyncingThis) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(6.dp))
            Text("Syncing...")
          } else {
            Text("Re-Sync Tools")
          }
        }
        IconButton(onClick = onDelete) {
          Icon(Icons.Default.DeleteOutline, contentDescription = "Delete MCP server")
        }
      }
    }
  }
}

/** Detail dialog for a single MCP tool: name, description, and full input schema. */
@Composable
private fun McpToolDetailDialog(
  tool: McpToolSummary,
  onDismiss: () -> Unit,
) {
  val schemaText = try {
    tool.inputSchemaSummary.takeIf { it.isNotEmpty() && it != "{}" }
      ?: "No input schema exposed by this tool."
  } catch (_: Exception) {
    "Unable to parse input schema."
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(tool.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
    text = {
      Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(tool.description.ifBlank { "No description provided." }, style = MaterialTheme.typography.bodyMedium)
        HorizontalDivider()
        Text("Input Schema (JSON)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        ) {
          Text(
            text = schemaText,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(12.dp),
            maxLines = 20,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomIntegrationsScreen(
  dashboardState: UiState<WorkspaceDashboardSnapshot>,
  httpTestState: HttpTestUiState,
  isSavingConnector: Boolean = false,
  onBack: () -> Unit,
  onRunHttpTest: (url: String, method: String, headers: String, body: String, authType: String, secret: String) -> Unit,
  onSaveCustomIntegration: (
    workspaceId: String,
    name: String,
    description: String,
    connectorType: String,
    baseUrl: String,
    httpMethod: String,
    authType: String,
    headersSummary: String,
    samplePayload: String,
    published: Boolean,
    secretToken: String,
    onSaved: () -> Unit,
  ) -> Unit,
  onDeleteCustomIntegration: (String) -> Unit,
  onCopied: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  var name by remember { mutableStateOf("") }
  var description by remember { mutableStateOf("") }
  var connectorType by remember { mutableStateOf(CustomConnectorType.REST_API) }
  var httpMethod by remember { mutableStateOf(HttpMethodType.GET) }
  var baseUrl by remember { mutableStateOf("https://httpbin.org/json") }
  var headersRaw by remember { mutableStateOf("Accept: application/json") }
  var bodyPayload by remember { mutableStateOf("{\n  \"source\": \"lwflow\"\n}") }
  var authType by remember { mutableStateOf("none") }
  var secretToken by remember { mutableStateOf("") }
  var published by remember { mutableStateOf(true) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      TopAppBar(
        title = { Text("Custom APIs & Webhooks", fontWeight = FontWeight.Bold) },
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
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding).imePadding(), contentAlignment = Alignment.TopCenter) {
          LazyColumn(
            modifier = Modifier.widthIn(max = 880.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            item {
              Card(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Text("Build & Test Live HTTPS Connector", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Connector Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("custom_api_name_input"),
                  )
                  OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                  )
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CustomConnectorType.entries) { type ->
                      FilterChip(
                        selected = connectorType == type,
                        onClick = { connectorType = type },
                        label = { Text(type.label) },
                      )
                    }
                  }
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(HttpMethodType.entries) { method ->
                      FilterChip(
                        selected = httpMethod == method,
                        onClick = { httpMethod = method },
                        label = { Text(method.wireValue) },
                      )
                    }
                  }
                  OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text("HTTPS URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("custom_api_url_input"),
                  )
                  OutlinedTextField(
                    value = headersRaw,
                    onValueChange = { headersRaw = it },
                    label = { Text("Headers (Key: Value per line)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                  )
                  if (httpMethod != HttpMethodType.GET && httpMethod != HttpMethodType.DELETE) {
                    OutlinedTextField(
                      value = bodyPayload,
                      onValueChange = { bodyPayload = it },
                      label = { Text("JSON Body Payload") },
                      minLines = 3,
                      modifier = Modifier.fillMaxWidth(),
                    )
                  }
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("none", "bearer", "api_key")) { mode ->
                      FilterChip(
                        selected = authType == mode,
                        onClick = { authType = mode },
                        label = { Text(mode.uppercase()) },
                      )
                    }
                  }
                  if (authType != "none") {
                    OutlinedTextField(
                      value = secretToken,
                      onValueChange = { secretToken = it },
                      label = { Text("Secret Token (Keystore encrypted)") },
                      visualTransformation = PasswordVisualTransformation(),
                      singleLine = true,
                      modifier = Modifier.fillMaxWidth(),
                    )
                  }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text("Publish to workspace palette", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = published, onCheckedChange = { published = it })
                  }
                  Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                      onClick = {
                        onRunHttpTest(baseUrl, httpMethod.wireValue, headersRaw, bodyPayload, authType, secretToken)
                      },
                      enabled = !httpTestState.isRunning && baseUrl.isNotBlank(),
                      modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("custom_api_test_button"),
                    ) {
                      if (httpTestState.isRunning) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                      } else {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                      }
                      Spacer(Modifier.width(4.dp))
                      Text("Test HTTPS")
                    }
                    Button(
                      onClick = {
                        onSaveCustomIntegration(
                          data.activeWorkspace.workspaceId,
                          name,
                          description,
                          connectorType.wireValue,
                          baseUrl,
                          httpMethod.wireValue,
                          authType,
                          headersRaw,
                          bodyPayload,
                          published,
                          secretToken,
                        ) {
                          name = ""
                          description = ""
                          secretToken = ""
                        }
                      },
                      enabled = !isSavingConnector && name.isNotBlank() && baseUrl.isNotBlank(),
                      modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("custom_api_save_button"),
                    ) {
                      if (isSavingConnector) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                      } else {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                      }
                      Spacer(Modifier.width(4.dp))
                      Text(if (isSavingConnector) "Saving..." else if (published) "Publish" else "Save Draft")
                    }
                  }
                }
              }
            }

            httpTestState.preview?.let { preview ->
              item {
                JsonCodeBlock(
                  title = "LIVE RESPONSE • ${preview.method} • HTTP ${preview.statusCode} • ${preview.durationMs}ms",
                  code =
                    buildString {
                      if (!preview.errorMessage.isNullOrBlank()) appendLine("Error: ${preview.errorMessage}")
                      if (preview.responseHeaders.isNotBlank()) appendLine(preview.responseHeaders.take(600))
                      appendLine()
                      append(preview.responseBody.ifBlank { "(empty body)" })
                    },
                  onCopied = onCopied,
                )
              }
            }

            item {
              Text("Saved Workspace Connectors (${data.customIntegrations.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            if (data.customIntegrations.isEmpty()) {
              item {
                EmptyStateCard(
                  icon = Icons.Default.Webhook,
                  title = "No custom connectors published",
                  message = "Test any HTTPS endpoint above and publish it to reuse in workflows.",
                )
              }
            } else {
              items(data.customIntegrations, key = { it.customId }) { item ->
                Card(
                  onClick = {
                    name = item.name
                    description = item.description
                    connectorType = CustomConnectorType.fromWire(item.connectorType)
                    httpMethod = HttpMethodType.fromWire(item.httpMethod)
                    baseUrl = item.baseUrl
                    headersRaw = item.headersSummary
                    bodyPayload = item.samplePayload
                    authType = item.authType
                    published = item.published
                    secretToken = ""
                  },
                  modifier = Modifier.fillMaxWidth(),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                      Text("${item.httpMethod} • ${item.baseUrl}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { onDeleteCustomIntegration(item.customId) }) {
                      Icon(Icons.Default.DeleteOutline, contentDescription = "Delete custom connector")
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
