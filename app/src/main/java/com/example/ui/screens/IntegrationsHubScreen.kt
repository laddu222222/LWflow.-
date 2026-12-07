package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.auth.data.GoogleSignInManager
import com.example.auth.domain.model.GoogleCredentialResult
import com.example.data.catalog.IntegrationCatalog
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.IntegrationCategory
import com.example.domain.model.IntegrationDefinition
import com.example.domain.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.components.isDarkSurfaceTheme
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassPanelDark
import com.example.ui.theme.GlassPanelElevatedDark
import com.example.ui.theme.GlassPanelTranslucentDark
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.NeonVioletBright
import com.example.ui.viewmodel.WorkspaceDashboardSnapshot
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.clickable

private enum class ConnectionMethod(val label: String) {
  GOOGLE_OAUTH("Google / Gmail"),
  HTTP("HTTP"),
  API_KEY("API Key"),
}

internal fun allowedConnectionMethodsForIntegration(definition: IntegrationDefinition): List<String> =
  allowedConnectionMethods(definition).map { it.name }

private val GOOGLE_OAUTH_INTEGRATION_IDS = setOf("gmail", "google_workspace", "youtube")

private fun allowedConnectionMethods(definition: IntegrationDefinition): List<ConnectionMethod> =
  when {
    definition.id in GOOGLE_OAUTH_INTEGRATION_IDS ->
      listOf(ConnectionMethod.GOOGLE_OAUTH, ConnectionMethod.API_KEY)
    definition.id == "http_custom" || definition.authType == "custom_headers" ->
      listOf(ConnectionMethod.HTTP, ConnectionMethod.API_KEY)
    definition.authType == "oauth2" || definition.authType == "google_oauth" ->
      listOf(ConnectionMethod.API_KEY, ConnectionMethod.HTTP)
    else ->
      listOf(ConnectionMethod.API_KEY, ConnectionMethod.HTTP)
  }

private fun defaultConnectionMethod(definition: IntegrationDefinition): ConnectionMethod =
  allowedConnectionMethods(definition).first()

private tailrec fun Context.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }

private fun integrationIcon(definition: IntegrationDefinition): ImageVector =
  when (definition.id) {
    "gmail" -> Icons.Default.Email
    "google_workspace" -> Icons.Default.TableChart
    "http_custom" -> Icons.Default.Webhook
    "slack", "discord", "telegram" -> Icons.AutoMirrored.Filled.Chat
    "youtube" -> Icons.Default.PlayArrow
    "github" -> Icons.Default.Code
    "google_gemini", "openai" -> Icons.Default.AutoAwesome
    "postgres", "pinecone" -> Icons.Default.Storage
    "aws_s3" -> Icons.Default.Cloud
    "stripe" -> Icons.Default.AccountBalance
    "shopify" -> Icons.Default.ShoppingBag
    "zendesk" -> Icons.Default.SupportAgent
    "pagerduty" -> Icons.Default.NotificationsActive
    "calendly" -> Icons.Default.CalendarMonth
    "typeform", "docusign", "notion" -> Icons.Default.Description
    else ->
      when (definition.category) {
        IntegrationCategory.COMMUNICATION, IntegrationCategory.SOCIAL_MEDIA -> Icons.Default.Forum
        IntegrationCategory.AI_ML, IntegrationCategory.AI_AGENTS -> Icons.Default.AutoAwesome
        IntegrationCategory.DATABASES, IntegrationCategory.VECTOR_SEARCH -> Icons.Default.Storage
        IntegrationCategory.CLOUD_STORAGE, IntegrationCategory.CLOUD_INFRA -> Icons.Default.Cloud
        IntegrationCategory.DEVOPS -> Icons.Default.Code
        IntegrationCategory.CUSTOM_INTEGRATIONS -> Icons.Default.Webhook
        else -> Icons.Default.Extension
      }
  }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IntegrationsHubScreen(
  dashboardState: UiState<WorkspaceDashboardSnapshot>,
  isConnectingIntegration: Boolean = false,
  onConnectIntegration: (
    workspaceId: String,
    integrationId: String,
    integrationName: String,
    authType: String,
    accountLabel: String,
    scopes: List<String>,
    rawSecret: String,
    onDone: () -> Unit,
  ) -> Unit,
  onDisconnectIntegration: (connectionId: String, name: String) -> Unit,
  onTestIntegrationConnection: ((ConnectedAccount, (String) -> Unit) -> Unit)? = null,
  onOpenMcpHub: () -> Unit,
  onOpenCustomIntegrations: () -> Unit,
  onOpenAiAgents: () -> Unit,
  onOpenCredentialsVault: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var searchQuery by rememberSaveable { mutableStateOf("") }
  var selectedMainTab by rememberSaveable { mutableStateOf("AI Services") }
  var selectedBrowseFilter by rememberSaveable { mutableStateOf("All Plugins") }
  var installedPluginIds by rememberSaveable { mutableStateOf(setOf<String>()) }
  var expandedSections by rememberSaveable { mutableStateOf(setOf("OpenAI-Compatible", "Native API", "Communication", "Social Media", "MCP Servers & Tools", "Custom Plugins")) }
  var detailTarget by remember { mutableStateOf<IntegrationDefinition?>(null) }
  var connectTarget by remember { mutableStateOf<IntegrationDefinition?>(null) }
  var disconnectTarget by remember { mutableStateOf<ConnectedAccount?>(null) }
  var successTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
  var statusNote by remember { mutableStateOf<String?>(null) }

  val mainTabs = listOf("AI Services", "Apps", "Web", "APIs", "MCP", "Custom", "Others")
  val browseFilters = listOf("All Plugins", "Installed", "Connected")
  val scrollStates = remember { mainTabs.associateWith { androidx.compose.foundation.lazy.LazyListState() } }

  Column(modifier = modifier.fillMaxSize()) {
    TopAppBar(
      colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
      title = {
        Column {
          Text("App Plugin", fontWeight = FontWeight.Bold)
          Text(
            text = "${IntegrationCatalog.integrations.size} plugins available",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      },
      actions = {
        IconButton(
          onClick = onOpenCredentialsVault,
          modifier = Modifier.defaultMinSize(48.dp, 48.dp).testTag("open_vault_button"),
        ) {
          Icon(
            Icons.Default.Key,
            contentDescription = "Credentials Vault",
            tint = MaterialTheme.colorScheme.onSurface,
          )
        }
      },
    )

    when (dashboardState) {
      is UiState.Loading -> {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          item { Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
        }
      }
      is UiState.Error -> {
        Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
          ErrorStateCard(message = dashboardState.message)
        }
      }
      is UiState.Success -> {
        val data = dashboardState.data
        val connectionsByIntegration = remember(data.connections) {
          data.connections.groupBy { it.integrationId }
        }
        val isDark = isDarkSurfaceTheme()
        val listState = scrollStates[selectedMainTab] ?: rememberLazyListState()

        val q = searchQuery.trim().lowercase()
        fun matchesFilter(item: IntegrationDefinition): Boolean {
          val isConnected = connectionsByIntegration[item.id].orEmpty().isNotEmpty()
          val isInstalled = isConnected || item.id in installedPluginIds
          val filterOk =
            when (selectedBrowseFilter) {
              "Installed" -> isInstalled
              "Connected" -> isConnected
              else -> true
            }
          val queryOk =
            q.isEmpty() ||
              item.name.lowercase().contains(q) ||
              item.summary.lowercase().contains(q) ||
              item.category.title.lowercase().contains(q)
          return filterOk && queryOk
        }

        val sections: List<Triple<String, String, List<IntegrationDefinition>>> =
          when (selectedMainTab) {
            "AI Services" ->
              listOf(
                Triple("OpenAI-Compatible", "OpenAI and compatible chat/completion endpoints.", IntegrationCatalog.integrations.filter { it.id == "openai" || it.category == IntegrationCategory.AI_ML }.filter(::matchesFilter)),
                Triple("Native API", "Direct native provider APIs such as Google Gemini.", IntegrationCatalog.integrations.filter { it.id == "gemini" }.filter(::matchesFilter)),
                Triple("AI Gateways", "Unified AI gateway and routing plugins.", emptyList()),
                Triple("Cloud AI", "Managed cloud AI model services.", emptyList()),
                Triple("Local AI", "On-device and local model runners.", emptyList()),
                Triple("Custom Providers", "User-defined AI model endpoints.", emptyList()),
              )
            "Web" ->
              listOf(Triple("Web Apps & Websites", "Browser and web automation connectors.", IntegrationCatalog.integrations.filter { it.category == IntegrationCategory.DEVOPS }.filter(::matchesFilter)))
            "APIs" ->
              listOf(Triple("API Connectors", "HTTP, REST, and webhook connectors.", IntegrationCatalog.integrations.filter { it.category == IntegrationCategory.DEVOPS || it.category == IntegrationCategory.CUSTOM_INTEGRATIONS }.filter(::matchesFilter)))
            "MCP" ->
              listOf(Triple("MCP Servers & Tools", "Connect external MCP servers (${data.mcpServers.size} configured).", emptyList()))
            "Custom" ->
              listOf(Triple("Custom Plugins", "Build and manage custom HTTP/webhook plugins (${data.customIntegrations.size} configured).", emptyList()))
            "Others" ->
              listOf(Triple("Other Plugin Types", "Additional utility and workflow plugins.", IntegrationCatalog.integrations.filter { it.category == IntegrationCategory.PRODUCTIVITY }.filter(::matchesFilter)))
            else ->
              IntegrationCatalog.categories
                .filter { it != IntegrationCategory.AI_ML && it != IntegrationCategory.CUSTOM_INTEGRATIONS }
                .map { cat -> Triple(cat.title, "Plugins in ${cat.title}.", IntegrationCatalog.integrations.filter { it.category == cat }.filter(::matchesFilter)) }
                .filter { it.third.isNotEmpty() || selectedBrowseFilter == "All Plugins" }
          }

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
          LazyColumn(
            state = listState,
            modifier = Modifier.widthIn(max = 880.dp).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 136.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            statusNote?.let { note ->
              item(key = "status_note") {
                Surface(
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(14.dp),
                  color = if (isDark) GlassPanelTranslucentDark else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                  border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f)),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(note, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { statusNote = null }) { Text("Dismiss") }
                  }
                }
              }
            }

            item(key = "search_bar") {
              OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search plugins, actions, or capabilities") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                  if (searchQuery.isNotEmpty()) {
                    TextButton(onClick = { searchQuery = "" }) { Text("Clear") }
                  }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("integrations_search_input"),
              )
            }

            item(key = "browse_filters") {
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(browseFilters, key = { it }) { filter ->
                  FilterChip(
                    selected = selectedBrowseFilter == filter,
                    onClick = { selectedBrowseFilter = filter },
                    label = { Text(filter) },
                  )
                }
              }
            }

            item(key = "main_categories") {
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(mainTabs, key = { it }) { tab ->
                  FilterChip(
                    selected = selectedMainTab == tab,
                    onClick = { selectedMainTab = tab },
                    label = { Text(tab, fontWeight = if (selectedMainTab == tab) FontWeight.Bold else FontWeight.Normal) },
                    colors =
                      FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonViolet.copy(alpha = if (isDark) 0.28f else 0.16f),
                        selectedLabelColor = if (isDark) Color.White else MaterialTheme.colorScheme.primary,
                      ),
                  )
                }
              }
            }

            if (selectedMainTab == "MCP") {
              item(key = "mcp_entry") {
                LwflowGlassCard(highlightBorder = true, modifier = Modifier.fillMaxWidth()) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text("MCP Servers & Tools", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                      Text("${data.mcpServers.size} server(s) configured", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(onClick = onOpenMcpHub) { Text("Manage MCP") }
                  }
                }
              }
            } else if (selectedMainTab == "Custom") {
              item(key = "custom_entry") {
                LwflowGlassCard(highlightBorder = true, modifier = Modifier.fillMaxWidth()) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text("Custom Plugins", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                      Text("${data.customIntegrations.size} custom plugin(s) configured", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(onClick = onOpenCustomIntegrations) { Text("Open Builder") }
                  }
                }
              }
            } else {
              val hasAnyItems = sections.any { it.third.isNotEmpty() }
              if (!hasAnyItems && (selectedBrowseFilter != "All Plugins" || q.isNotEmpty())) {
                item(key = "empty_plugins") {
                  EmptyStateCard(
                    icon = Icons.Default.Extension,
                    title = "No matching plugins",
                    message = if (q.isNotEmpty()) "No plugins match $searchQuery." else "No plugins in $selectedBrowseFilter for $selectedMainTab.",
                    actionLabel = if (q.isNotEmpty()) "Clear Search" else "All Plugins",
                    onAction = {
                      if (q.isNotEmpty()) searchQuery = "" else selectedBrowseFilter = "All Plugins"
                    },
                  )
                }
              } else {
                sections.forEach { (secTitle, secDesc, itemsList) ->
                  val isExpanded = secTitle in expandedSections
                  item(key = "sec_$secTitle") {
                    LwflowGlassCard(
                      onClick = {
                        expandedSections = if (isExpanded) expandedSections - secTitle else expandedSections + secTitle
                      },
                      modifier = Modifier.fillMaxWidth(),
                    ) {
                      Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Column(modifier = Modifier.weight(1f)) {
                          Text(secTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                          Text(secDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.width(8.dp))
                        StatusPill(label = "${itemsList.size}", tone = PillTone.NEUTRAL)
                      }
                    }
                  }
                  if (isExpanded) {
                    items(itemsList, key = { "${secTitle}_${it.id}" }) { item ->
                      val conns = connectionsByIntegration[item.id].orEmpty()
                      val activeConn = conns.firstOrNull()
                      val isConnected = activeConn != null
                      val isInstalled = isConnected || item.id in installedPluginIds

                      LwflowGlassCard(
                        highlightBorder = isConnected,
                        modifier = Modifier.fillMaxWidth().testTag("integration_card_${item.id}"),
                      ) {
                        Row(
                          modifier = Modifier.fillMaxWidth().padding(14.dp),
                          horizontalArrangement = Arrangement.SpaceBetween,
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f).clickable { detailTarget = item },
                          ) {
                            Surface(
                              shape = RoundedCornerShape(12.dp),
                              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                              modifier = Modifier.size(44.dp),
                            ) {
                              Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Extension, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                              }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                              Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                              Text(item.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                          }
                          Spacer(Modifier.width(10.dp))
                          when {
                            isConnected -> {
                              OutlinedButton(onClick = { connectTarget = item }) {
                                Text("Connected")
                              }
                            }
                            isInstalled -> {
                              Button(onClick = { connectTarget = item }) {
                                Text("Connect Account")
                              }
                            }
                            else -> {
                              Button(onClick = { installedPluginIds = installedPluginIds + item.id }) {
                                Text("Install")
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
        }

        detailTarget?.let { target ->
          val activeConn = connectionsByIntegration[target.id]?.firstOrNull()
          val isConnected = activeConn != null
          val isInstalled = isConnected || target.id in installedPluginIds
          ModalBottomSheet(onDismissRequest = { detailTarget = null }) {
            Column(
              modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(target.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
              StatusPill(
                label = when {
                  isConnected -> "Connected"
                  isInstalled -> "Installed"
                  else -> "Not installed"
                },
                tone = if (isConnected) PillTone.SUCCESS else PillTone.NEUTRAL,
              )
              Text(target.summary, style = MaterialTheme.typography.bodyMedium)
              Text("Auth: ${target.authType} • Scopes: ${target.requiredScopes.joinToString()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
              Button(
                onClick = {
                  detailTarget = null
                  when {
                    isConnected -> connectTarget = target
                    isInstalled -> connectTarget = target
                    else -> installedPluginIds = installedPluginIds + target.id
                  }
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
              ) {
                Text(
                  when {
                    isConnected -> "Manage Account"
                    isInstalled -> "Connect Account"
                    else -> "Install Plugin"
                  }
                )
              }
              Spacer(Modifier.height(12.dp))
            }
          }
        }

        connectTarget?.let { target ->
          ConnectAccountSheet(
            definition = target,
            linkedAccounts = connectionsByIntegration[target.id].orEmpty(),
            isConnecting = isConnectingIntegration,
            onDismiss = { connectTarget = null },
            onTestConnection = { conn ->
              onTestIntegrationConnection?.invoke(conn) { msg -> statusNote = msg }
            },
            onDisconnect = { conn ->
              connectTarget = null
              disconnectTarget = conn
            },
            onSubmit = { label, secret, scopes ->
              onConnectIntegration(
                data.activeWorkspace.workspaceId,
                target.id,
                target.name,
                target.authType,
                label,
                scopes.split(",").map { it.trim() }.filter { it.isNotBlank() },
                secret,
              ) {
                connectTarget = null
                successTarget = target.name to label
              }
            },
          )
        }

        successTarget?.let { (pluginName, acctLabel) ->
          ConnectionSuccessSheet(
            pluginName = pluginName,
            accountLabel = acctLabel,
            onDone = { successTarget = null },
            onManageAccount = {
              successTarget = null
              onOpenCredentialsVault()
            },
          )
        }

        disconnectTarget?.let { conn ->
          AlertDialog(
            onDismissRequest = { disconnectTarget = null },
            title = { Text("Disconnect ${conn.accountLabel}?") },
            text = { Text("Workflows using this connection will pause until reconnected.") },
            confirmButton = {
              TextButton(
                onClick = {
                  onDisconnectIntegration(conn.connectionId, conn.accountLabel)
                  disconnectTarget = null
                }
              ) { Text("Disconnect", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
              TextButton(onClick = { disconnectTarget = null }) { Text("Cancel") }
            },
          )
        }
      }
    }
  }
}

@Composable
private fun QuickModulePill(
  icon: ImageVector,
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isDark = isDarkSurfaceTheme()
  Surface(
    onClick = onClick,
    modifier = modifier.defaultMinSize(minHeight = 48.dp),
    shape = RoundedCornerShape(14.dp),
    color = if (isDark) GlassPanelTranslucentDark else MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
    border =
      BorderStroke(
        width = 1.dp,
        color = if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
      ),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (isDark) NeonCyan else MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(16.dp),
      )
      Spacer(Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun IntegrationCatalogCard(
  definition: IntegrationDefinition,
  linkedAccounts: List<ConnectedAccount>,
  onConnect: () -> Unit,
) {
  val isDark = isDarkSurfaceTheme()
  val isConnected = linkedAccounts.isNotEmpty()
  val containerColor =
    if (isDark) GlassPanelTranslucentDark
    else MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
  val borderColor =
    when {
      isConnected && isDark -> NeonCyan.copy(alpha = 0.42f)
      isConnected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
      isDark -> MaterialTheme.colorScheme.outline.copy(alpha = 0.42f)
      else -> MaterialTheme.colorScheme.outlineVariant
    }
  val iconBg =
    if (isDark) {
      Brush.linearGradient(listOf(NeonViolet.copy(alpha = 0.24f), ElectricBlue.copy(alpha = 0.16f)))
    } else {
      Brush.linearGradient(listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.tertiaryContainer))
    }
  val iconTint =
    when {
      isConnected && isDark -> NeonCyan
      isDark -> NeonVioletBright
      else -> MaterialTheme.colorScheme.primary
    }

  Card(
    onClick = onConnect,
    modifier = Modifier.fillMaxWidth().testTag("integration_card_${definition.id}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = containerColor),
    border = BorderStroke(1.dp, borderColor),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(iconBg)
            .border(
              width = 1.dp,
              color = if (isConnected && isDark) NeonCyan.copy(alpha = 0.35f) else NeonViolet.copy(alpha = 0.28f),
              shape = RoundedCornerShape(12.dp),
            ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = integrationIcon(definition),
          contentDescription = null,
          tint = iconTint,
          modifier = Modifier.size(20.dp),
        )
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = definition.name,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = definition.category.title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (isConnected) {
            Box(
              modifier =
                Modifier.size(6.dp)
                  .clip(CircleShape)
                  .background(if (isDark) NeonCyan else MaterialTheme.colorScheme.primary)
            )
            Text(
              text = linkedAccounts.first().accountLabel,
              style = MaterialTheme.typography.labelSmall,
              color = if (isDark) NeonCyan else MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      Button(
        onClick = onConnect,
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
        colors =
          if (isConnected) {
            ButtonDefaults.buttonColors(
              containerColor = if (isDark) NeonCyan.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primaryContainer,
              contentColor = if (isDark) NeonCyan else MaterialTheme.colorScheme.onPrimaryContainer,
            )
          } else {
            ButtonDefaults.buttonColors(
              containerColor = if (isDark) NeonViolet else MaterialTheme.colorScheme.primary,
              contentColor = Color.White,
            )
          },
        modifier = Modifier.defaultMinSize(minWidth = 84.dp, minHeight = 40.dp).testTag("connect_button_${definition.id}"),
      ) {
        Text(
          text = if (isConnected) "Connected" else "Connect",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConnectAccountSheet(
  definition: IntegrationDefinition,
  linkedAccounts: List<ConnectedAccount>,
  isConnecting: Boolean,
  onDismiss: () -> Unit,
  onTestConnection: (ConnectedAccount) -> Unit,
  onDisconnect: (ConnectedAccount) -> Unit,
  onSubmit: (authType: String, accountLabel: String, rawSecret: String) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val isDark = isDarkSurfaceTheme()

  val availableMethods = remember(definition.id) { allowedConnectionMethods(definition) }
  var selectedMethod by remember(definition.id) { mutableStateOf(defaultConnectionMethod(definition)) }
  var httpMethod by remember(definition.id) { mutableStateOf("POST") }
  var endpointUrl by remember(definition.id) { mutableStateOf("") }
  var apiKey by remember(definition.id) { mutableStateOf("") }
  var showApiKey by remember { mutableStateOf(false) }
  var isAuthenticatingGoogle by remember { mutableStateOf(false) }
  var localError by remember(definition.id, selectedMethod) { mutableStateOf<String?>(null) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = if (isDark) GlassPanelDark else MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .imePadding()
          .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier =
            Modifier.size(44.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(
                Brush.linearGradient(
                  listOf(NeonViolet.copy(alpha = 0.25f), ElectricBlue.copy(alpha = 0.18f))
                )
              )
              .border(1.dp, NeonViolet.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = integrationIcon(definition),
            contentDescription = null,
            tint = if (isDark) NeonVioletBright else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = definition.name,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = definition.category.title,
            style = MaterialTheme.typography.labelMedium,
            color = if (isDark) NeonCyan else MaterialTheme.colorScheme.primary,
          )
        }
      }

      if (linkedAccounts.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          linkedAccounts.forEach { acc ->
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = if (isDark) GlassPanelElevatedDark else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
              border = BorderStroke(1.dp, if (isDark) NeonCyan.copy(alpha = 0.3f) else MaterialTheme.colorScheme.outlineVariant),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  Icons.Default.CheckCircle,
                  contentDescription = null,
                  tint = if (isDark) NeonCyan else MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = acc.accountLabel,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  if (acc.maskedSecretHint.isNotBlank()) {
                    Text(
                      text = acc.maskedSecretHint,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                TextButton(
                  onClick = { onTestConnection(acc) },
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) { Text("Test") }
                IconButton(
                  onClick = { onDisconnect(acc) },
                  modifier = Modifier.defaultMinSize(48.dp, 48.dp),
                ) {
                  Icon(
                    Icons.Default.LinkOff,
                    contentDescription = "Disconnect",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }
        }
      }

      // Connection methods scoped appropriately per integration definition
      if (availableMethods.size > 1) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = if (isDark) GlassPanelElevatedDark else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            availableMethods.forEach { method ->
              val selected = selectedMethod == method
              Surface(
                onClick = { selectedMethod = method },
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 44.dp).testTag("connect_method_${method.name.lowercase()}"),
                shape = RoundedCornerShape(10.dp),
                color =
                  when {
                    selected && isDark -> NeonViolet.copy(alpha = 0.32f)
                    selected -> MaterialTheme.colorScheme.primaryContainer
                    else -> Color.Transparent
                  },
                border =
                  if (selected) BorderStroke(1.dp, if (isDark) NeonCyan.copy(alpha = 0.45f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                  else null,
              ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)) {
                  Text(
                    text = method.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (selected && isDark) Color.White else if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }
      }

      when (selectedMethod) {
        ConnectionMethod.GOOGLE_OAUTH -> {
          Text(
            text = "Links your Google account identity via Credential Manager. Requested API scopes (${definition.requiredScopes.joinToString(", ").ifBlank { "profile" }}) also require OAuth consent via your backend.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Button(
            onClick = {
              val activity = context.findActivity()
              if (activity == null) {
                localError = "Unable to open Google sign-in from this context."
                return@Button
              }
              localError = null
              isAuthenticatingGoogle = true
              scope.launch {
                try {
                  when (val result = GoogleSignInManager(context).launchInteractiveSignIn(activity)) {
                    is GoogleCredentialResult.Success -> {
                      val accountName =
                        result.email.takeIf { it.isNotBlank() }
                          ?: result.displayName?.takeIf { it.isNotBlank() }
                          ?: "Google Account"
                      onSubmit("google_oauth", accountName, result.idToken)
                    }
                    is GoogleCredentialResult.Cancelled -> {
                      localError = "Google sign-in was cancelled."
                    }
                    is GoogleCredentialResult.NoGoogleAccount -> {
                      localError = "No Google account found on this device."
                    }
                    is GoogleCredentialResult.NetworkError -> {
                      localError = result.message
                    }
                    is GoogleCredentialResult.Failure -> {
                      localError = result.message
                    }
                  }
                } finally {
                  isAuthenticatingGoogle = false
                }
              }
            },
            enabled = !isConnecting && !isAuthenticatingGoogle,
            shape = RoundedCornerShape(14.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = if (isDark) NeonViolet else MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
              ),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("gmail_continue_google_button"),
          ) {
            if (isConnecting || isAuthenticatingGoogle) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
              Spacer(Modifier.width(8.dp))
              Text("Signing in with Google...")
            } else {
              Text("Continue with Google", fontWeight = FontWeight.SemiBold)
            }
          }
        }

        ConnectionMethod.HTTP -> {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("GET", "POST", "PUT", "DELETE").forEach { method ->
              FilterChip(
                selected = httpMethod == method,
                onClick = { httpMethod = method },
                label = { Text(method) },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = NeonViolet.copy(alpha = if (isDark) 0.28f else 0.16f),
                    selectedLabelColor = if (isDark) Color.White else MaterialTheme.colorScheme.primary,
                  ),
              )
            }
          }
          OutlinedTextField(
            value = endpointUrl,
            onValueChange = {
              endpointUrl = it
              localError = null
            },
            label = { Text("Endpoint URL") },
            placeholder = { Text("https://api.example.com/webhook") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth().testTag("connect_http_url_input"),
          )
          val cleanUrl = endpointUrl.trim()
          val parsedHost = remember(cleanUrl) { runCatching { Uri.parse(cleanUrl).host.orEmpty() }.getOrDefault("") }
          val validUrl =
            (cleanUrl.startsWith("https://", ignoreCase = true) ||
              cleanUrl.startsWith("http://", ignoreCase = true)) && parsedHost.isNotBlank()

          Button(
            onClick = {
              if (!validUrl) {
                localError = "Enter a valid http:// or https:// endpoint URL."
              } else {
                onSubmit("http", "$httpMethod $parsedHost", "$httpMethod $cleanUrl")
              }
            },
            enabled = !isConnecting && validUrl,
            shape = RoundedCornerShape(14.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = if (isDark) NeonViolet else MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
              ),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("confirm_connect_button"),
          ) {
            if (isConnecting) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
              Spacer(Modifier.width(8.dp))
              Text("Connecting...")
            } else {
              Text("Connect", fontWeight = FontWeight.SemiBold)
            }
          }
        }

        ConnectionMethod.API_KEY -> {
          OutlinedTextField(
            value = apiKey,
            onValueChange = {
              apiKey = it
              localError = null
            },
            label = { Text("API Key") },
            placeholder = { Text("Enter your API key") },
            visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
              IconButton(onClick = { showApiKey = !showApiKey }) {
                Icon(
                  imageVector = if (showApiKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                  contentDescription = if (showApiKey) "Hide API key" else "Show API key",
                )
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("connect_secret_input"),
          )
          Button(
            onClick = {
              val cleanKey = apiKey.trim()
              if (cleanKey.isEmpty()) {
                localError = "API key is required."
              } else {
                onSubmit("api_key", "${definition.name} Key", cleanKey)
              }
            },
            enabled = !isConnecting && apiKey.trim().isNotEmpty(),
            shape = RoundedCornerShape(14.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = if (isDark) NeonViolet else MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
              ),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("confirm_connect_button"),
          ) {
            if (isConnecting) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
              Spacer(Modifier.width(8.dp))
              Text("Connecting...")
            } else {
              Text("Connect", fontWeight = FontWeight.SemiBold)
            }
          }
        }
      }

      localError?.let { err ->
        Text(
          text = err,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
        )
      }

      Spacer(Modifier.height(12.dp))
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectionSuccessSheet(
  pluginName: String,
  accountLabel: String,
  onDone: () -> Unit,
  onManageAccount: () -> Unit,
) {
  ModalBottomSheet(onDismissRequest = onDone) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 24.dp, vertical = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = Icons.Default.CheckCircle,
        contentDescription = "Connected",
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(48.dp),
      )
      Text(
        text = "Connected Successfully",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = pluginName,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
      )
      if (accountLabel.isNotBlank()) {
        Text(
          text = "Account: $accountLabel",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      StatusPill(label = "Connected", tone = PillTone.SUCCESS)
      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = onManageAccount,
          modifier = Modifier.weight(1f).height(48.dp),
        ) {
          Text("Manage Account")
        }
        Button(
          onClick = onDone,
          modifier = Modifier.weight(1f).height(48.dp),
        ) {
          Text("Done")
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CredentialsVaultScreen(
  dashboardState: UiState<WorkspaceDashboardSnapshot>,
  onBack: () -> Unit,
  onDisconnect: (connectionId: String, name: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)
  var revokeTarget by remember { mutableStateOf<ConnectedAccount?>(null) }
  val isDark = isDarkSurfaceTheme()

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        title = { Text("Credentials Vault", fontWeight = FontWeight.Bold) },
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
        val connections = dashboardState.data.connections
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
          LazyColumn(
            modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            item {
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isDark) GlassPanelTranslucentDark else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, if (isDark) NeonCyan.copy(alpha = 0.35f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
              ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    Icons.Default.Shield,
                    contentDescription = null,
                    tint = if (isDark) NeonCyan else MaterialTheme.colorScheme.primary,
                  )
                  Spacer(Modifier.width(10.dp))
                  Text(
                    text = "Credentials stay encrypted on device via Android Keystore.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
            }

            if (connections.isEmpty()) {
              item {
                EmptyStateCard(
                  icon = Icons.Default.Key,
                  title = "Vault is empty",
                  message = "Connect an app in the Integration Hub to manage credentials here.",
                )
              }
            } else {
              items(connections, key = { it.connectionId }) { conn ->
                LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
                  Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(conn.integrationName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                      StatusPill(label = conn.parsedStatus().label, tone = PillTone.PRIMARY)
                    }
                    Text("${conn.accountLabel} • ${conn.authType}", style = MaterialTheme.typography.bodySmall)
                    if (conn.maskedSecretHint.isNotBlank()) {
                      Text(
                        text = conn.maskedSecretHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isDark) NeonCyan else MaterialTheme.colorScheme.primary,
                      )
                    }
                    OutlinedButton(
                      onClick = { revokeTarget = conn },
                      modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                      Text("Disconnect")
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

  revokeTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { revokeTarget = null },
      title = { Text("Disconnect ${target.integrationName}?") },
      text = { Text("Removes '${target.accountLabel}' and clears its encrypted credential.") },
      confirmButton = {
        Button(
          onClick = {
            onDisconnect(target.connectionId, target.integrationName)
            revokeTarget = null
          }
        ) { Text("Disconnect") }
      },
      dismissButton = {
        TextButton(onClick = { revokeTarget = null }) { Text("Cancel") }
      },
    )
  }
}
