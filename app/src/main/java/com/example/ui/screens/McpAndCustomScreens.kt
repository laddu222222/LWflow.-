package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Webhook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.McpDiscoveryResult
import com.example.data.remote.McpToolCallResult
import com.example.domain.model.CustomConnectorType
import com.example.domain.model.HttpMethodType
import com.example.domain.model.McpAuthMode
import com.example.domain.model.McpServerConnection
import com.example.domain.model.McpServerStatus
import com.example.domain.model.McpToolSummary
import com.example.domain.model.McpTransport
import com.example.domain.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.JsonCodeBlock
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.components.isDarkSurfaceTheme
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassPanelDark
import com.example.ui.theme.GlassPanelElevatedDark
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.NeonVioletBright
import com.example.ui.viewmodel.HttpTestUiState
import com.example.ui.viewmodel.WorkspaceDashboardSnapshot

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
  onCallMcpTool: (serverId: String, toolName: String, arguments: Map<String, Any>?) -> Unit = { _, _, _ -> },
  selectedMcpToolIds: Set<String> = emptySet(),
  onToggleMcpTool: (serverId: String, toolName: String) -> Unit = { _, _ -> },
  enabledMcpToolIds: Set<String> = emptySet(),
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)
  val isDark = isDarkSurfaceTheme()

  var showAddServerSheet by remember { mutableStateOf(false) }
  var showLearnMoreDialog by remember { mutableStateOf(false) }
  var showAllServers by remember { mutableStateOf(true) }

  var serverName by remember { mutableStateOf("") }
  var endpointUrl by remember { mutableStateOf("https://") }
  var selectedTransport by remember { mutableStateOf(McpTransport.STREAMABLE_HTTP) }
  var selectedAuth by remember { mutableStateOf(McpAuthMode.BEARER) }
  var requiresApproval by remember { mutableStateOf(true) }
  var bearerToken by remember { mutableStateOf("") }

  var selectedToolKey by remember { mutableStateOf<String?>(null) }
  var mcpTestResult by remember { mutableStateOf<McpToolCallResult?>(null) }
  var testingToolKey by remember { mutableStateOf<String?>(null) }
  var deleteTarget by remember { mutableStateOf<McpServerConnection?>(null) }

  Column(modifier = modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
    TopAppBar(
      colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
      title = { Text("MCP Server", fontWeight = FontWeight.Bold) },
      navigationIcon = {
        IconButton(onClick = onBack, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
      },
      actions = {
        IconButton(
          onClick = { showAddServerSheet = true },
          modifier = Modifier.defaultMinSize(48.dp, 48.dp).testTag("mcp_add_server_button"),
        ) {
          Icon(Icons.Default.Add, contentDescription = "Add MCP Server")
        }
      },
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
        val displayedServers =
          if (showAllServers) data.mcpServers else data.mcpServers.take(3)

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
          LazyColumn(
            modifier = Modifier.widthIn(max = 880.dp).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            // Hero Banner matching Screen 7 (MCP Server Support + Beta + Learn More + Isometric Graphic)
            item {
              PluginGlassCard(
                modifier = Modifier.fillMaxWidth(),
                isHighlighted = true,
                highlightColor = NeonViolet,
                cornerRadius = 20.dp,
              ) {
                Row(
                  modifier =
                    Modifier
                      .fillMaxWidth()
                      .background(
                        Brush.horizontalGradient(
                          listOf(
                            Color(0xFF1D1B4B).copy(alpha = 0.72f),
                            Color(0xFF172554).copy(alpha = 0.48f),
                          )
                        )
                      )
                      .padding(16.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Text(
                        text = "MCP Server Support",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                      )
                      Surface(
                        color = Color(0xFFF59E0B),
                        shape = RoundedCornerShape(6.dp),
                      ) {
                        Text(
                          text = "Beta",
                          style = MaterialTheme.typography.labelSmall,
                          fontWeight = FontWeight.Bold,
                          color = Color(0xFF1E1B4B),
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                      }
                    }
                    Text(
                      text = "Connect to Model Context Protocol servers for advanced capabilities.",
                      style = MaterialTheme.typography.bodySmall,
                      color = Color(0xFFCBD5E1),
                    )
                    PluginPrimaryGradientButton(
                      onClick = { showLearnMoreDialog = true },
                      minHeight = 36.dp,
                      cornerRadius = 12.dp,
                      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                      modifier = Modifier.widthIn(min = 112.dp, max = 148.dp),
                    ) {
                      Text("Learn More", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    }
                  }
                  McpServerCubeGraphic(size = 86.dp)
                }
              }
            }

            // Section Header matching Screen 7: "My MCP Servers (N)" + "See all >"
            item {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "My MCP Servers (${data.mcpServers.size})",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                if (data.mcpServers.size > 3) {
                  TextButton(onClick = { showAllServers = !showAllServers }) {
                    Text(
                      text = if (showAllServers) "Compact" else "See all >",
                      color = NeonVioletBright,
                    )
                  }
                } else {
                  TextButton(onClick = { showAddServerSheet = true }) {
                    Text("+ Add Server", color = NeonVioletBright)
                  }
                }
              }
            }

            if (data.mcpServers.isEmpty()) {
              item {
                EmptyStateCard(
                  icon = Icons.Default.Hub,
                  title = "No MCP servers connected",
                  message = "Add an HTTPS Streamable HTTP or SSE MCP server to discover live tools, resources, and prompts.",
                  actionLabel = "Add MCP Server",
                  onAction = { showAddServerSheet = true },
                )
              }
            } else {
              items(displayedServers, key = { it.serverId }) { server ->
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
                  onDelete = { deleteTarget = server },
                  onCallMcpTool = { toolName, arguments ->
                    onCallMcpTool(server.serverId, toolName, arguments)
                  },
                  onToggleMcpTool = { toolName ->
                    onToggleMcpTool(server.serverId, toolName)
                  },
                  enabledToolIds =
                    selectedMcpToolIds
                      .filter { it.startsWith("${server.serverId}::") }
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

          selectedToolKey?.let { toolKey ->
            val serverId = toolKey.substringBeforeLast("::")
            val toolName = toolKey.substringAfterLast("::")
            val tool =
              data.mcpServers
                .firstOrNull { it.serverId == serverId }
                ?.parsedTools()
                ?.firstOrNull { it.name == toolName }
            if (tool != null) {
              McpToolDetailDialog(tool = tool, onDismiss = { selectedToolKey = null })
            }
          }
        }

        if (showAddServerSheet) {
          val addMcpSheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
          ModalBottomSheet(
            onDismissRequest = { if (!isSyncingMcp) showAddServerSheet = false },
            sheetState = addMcpSheetState,
            containerColor = if (isDark) GlassPanelDark else MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
            modifier = Modifier.statusBarsPadding(),
          ) {
            com.example.ui.components.ImeFirstBackHandler()
            Column(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .navigationBarsPadding()
                  .imePadding()
                  .verticalScroll(rememberScrollState())
                  .padding(horizontal = 20.dp, vertical = 8.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Text("Add MCP Server", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
              Text(
                text = "Connect a remote Streamable HTTP or SSE MCP gateway via JSON-RPC 2.0.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              OutlinedTextField(
                value = serverName,
                onValueChange = { serverName = it },
                label = { Text("Server Name (e.g. GitHub MCP Gateway)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("mcp_name_input"),
              )
              OutlinedTextField(
                value = endpointUrl,
                onValueChange = { endpointUrl = it },
                label = { Text("HTTPS Endpoint URL") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("mcp_url_input"),
              )
              Text("Transport", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(McpTransport.entries) { t ->
                  FilterChip(
                    selected = selectedTransport == t,
                    onClick = { selectedTransport = t },
                    label = { Text(t.label) },
                    colors =
                      FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonViolet.copy(alpha = 0.28f),
                        selectedLabelColor = Color.White,
                      ),
                  )
                }
              }
              Text("Authentication", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(McpAuthMode.entries) { auth ->
                  FilterChip(
                    selected = selectedAuth == auth,
                    onClick = { selectedAuth = auth },
                    label = { Text(auth.label) },
                    colors =
                      FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonViolet.copy(alpha = 0.28f),
                        selectedLabelColor = Color.White,
                      ),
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
                  shape = RoundedCornerShape(14.dp),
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
              PluginPrimaryGradientButton(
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
                      showAddServerSheet = false
                    }
                  }
                },
                enabled = !isSyncingMcp && serverName.isNotBlank() && hasEndpointHost,
                minHeight = 50.dp,
                modifier = Modifier.fillMaxWidth().testTag("mcp_sync_button"),
              ) {
                if (isRegisterSyncing) {
                  CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                  Spacer(Modifier.width(8.dp))
                  Text("Discovering Tools...", fontWeight = FontWeight.SemiBold)
                } else {
                  Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Save & Discover MCP Capabilities", fontWeight = FontWeight.SemiBold)
                }
              }
              Spacer(Modifier.height(10.dp))
            }
          }
        }
      }
    }
  }

  if (showLearnMoreDialog) {
    AlertDialog(
      onDismissRequest = { showLearnMoreDialog = false },
      title = { Text("LWflow MCP Architecture", fontWeight = FontWeight.Bold) },
      text = {
        Text(
          "Connect remote Streamable HTTP or SSE MCP servers via JSON-RPC 2.0 (initialize, tools/list, resources/list, prompts/list). Stdio servers run remotely behind an HTTPS gateway rather than spawning local processes on Android.",
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        TextButton(onClick = { showLearnMoreDialog = false }) { Text("Got it") }
      },
    )
  }

  deleteTarget?.let { srv ->
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      title = { Text("Remove ${srv.name}?") },
      text = { Text("Deletes this MCP server registration and its saved credential from this workspace.") },
      confirmButton = {
        Button(
          onClick = {
            onDeleteMcpServer(srv.serverId)
            deleteTarget = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) { Text("Remove") }
      },
      dismissButton = {
        TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
      },
    )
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
  val tools = server.parsedTools()
  val serverId = server.serverId
  var expanded by remember(serverId) { mutableStateOf(false) }

  val statusColor =
    when (status) {
      McpServerStatus.CONNECTED -> Color(0xFF22C55E)
      McpServerStatus.ERROR -> MaterialTheme.colorScheme.error
      McpServerStatus.UNTESTED -> Color(0xFFF59E0B)
    }

  fun isToolEnabled(toolName: String): Boolean = enabledToolIds.contains(toolName)

  PluginGlassCard(
    modifier = Modifier.fillMaxWidth(),
    isHighlighted = status == McpServerStatus.CONNECTED,
    highlightColor = statusColor,
    onClick = { expanded = !expanded },
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier =
            Modifier
              .size(44.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(statusColor.copy(alpha = 0.16f))
              .border(1.dp, statusColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Default.Dns, contentDescription = null, tint = statusColor, modifier = Modifier.size(22.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = server.name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(statusColor))
            Text(
              text = "${status.label} • ${tools.size} tools",
              style = MaterialTheme.typography.labelSmall,
              color = statusColor,
            )
          }
        }
        IconButton(onClick = { expanded = !expanded }, modifier = Modifier.defaultMinSize(40.dp, 40.dp)) {
          Icon(
            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
            contentDescription = if (expanded) "Collapse server" else "Expand server",
          )
        }
      }

      if (!server.lastError.isNullOrBlank()) {
        Text(server.lastError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
      }

      if (expanded) {
        HorizontalDivider(color = Color(0x287C5CFF))
        Text(server.endpointUrl, style = MaterialTheme.typography.bodySmall, color = NeonCyan)
        Text(
          text = "${tools.size} tools • ${server.resourcesCount} resources • ${server.promptsCount} prompts • Approval: ${if (server.requiresApproval) "Required" else "Auto"}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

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
              Column(
                modifier =
                  Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelectTool("$serverId::${tool.name}") }
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = if (isEnabled) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = if (isEnabled) "Enabled" else "Disabled",
                    tint = if (isEnabled) Color(0xFF22C55E) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                  )
                  Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(tool.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Text(
                      text = tool.description.ifBlank { "Tap to inspect schema" },
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
              Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                OutlinedButton(
                  onClick = { onToggleMcpTool(tool.name) },
                  enabled = !isAnySyncing,
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("mcp_tool_permission_${serverId}_${tool.name}"),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                ) {
                  Text(if (isEnabled) "Allowed" else "Allow", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                  onClick = {
                    onStartToolTest("$serverId::${tool.name}")
                    onCallMcpTool(tool.name, mutableMapOf())
                  },
                  enabled = isEnabled && !isAnySyncing && !isTesting,
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                ) {
                  if (isTesting) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                  } else {
                    Text("Test", style = MaterialTheme.typography.labelSmall)
                  }
                }
              }
            }
          }
        }

        mcpTestResult?.let { result ->
          Surface(
            color = if (result.ok) Color(0xFF064E3B).copy(alpha = 0.45f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = if (result.ok) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                  contentDescription = null,
                  tint = if (result.ok) Color(0xFF4ADE80) else MaterialTheme.colorScheme.error,
                  modifier = Modifier.size(16.dp),
                )
                Text(result.toolName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
              }
              Text(
                text = if (result.ok) result.output ?: "No output returned." else result.errorMessage ?: "Tool call failed.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
              )
              Text("${result.durationMs}ms", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          PluginGlassOutlinedButton(
            onClick = onResync,
            enabled = !isAnySyncing,
            minHeight = 44.dp,
            modifier = Modifier.weight(1f),
          ) {
            if (isSyncingThis) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
              Spacer(Modifier.width(6.dp))
              Text("Syncing...")
            } else {
              Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Re-Sync Tools")
            }
          }
          IconButton(onClick = onDelete, modifier = Modifier.defaultMinSize(44.dp, 44.dp)) {
            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete MCP server", tint = MaterialTheme.colorScheme.error)
          }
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
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding).imePadding(), contentAlignment = Alignment.TopCenter) {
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
