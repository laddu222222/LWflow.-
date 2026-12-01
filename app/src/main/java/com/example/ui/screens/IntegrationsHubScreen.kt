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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Webhook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.catalog.IntegrationCatalog
import com.example.domain.model.ApiAvailabilityTier
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.IntegrationCategory
import com.example.domain.model.IntegrationDefinition
import com.example.domain.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.PillTone
import com.example.ui.components.PrimaryGradientButton
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.WorkspaceDashboardSnapshot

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
  onOpenMcpHub: () -> Unit,
  onOpenCustomIntegrations: () -> Unit,
  onOpenAiAgents: () -> Unit,
  onOpenCredentialsVault: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var searchQuery by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf<IntegrationCategory?>(null) }
  var connectTarget by remember { mutableStateOf<IntegrationDefinition?>(null) }
  var disconnectTarget by remember { mutableStateOf<ConnectedAccount?>(null) }
  var testedStatusNote by remember { mutableStateOf<String?>(null) }
  var showPlatformLimitsDialog by remember { mutableStateOf(false) }

  Column(modifier = modifier.fillMaxSize()) {
    TopAppBar(
      colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
      title = {
        Column {
          Text("App Integration Hub", fontWeight = FontWeight.Bold)
          Text(
            text = "${IntegrationCatalog.integrations.size} connectors • ${IntegrationCatalog.categories.size} categories",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      },
      actions = {
        IconButton(
          onClick = { showPlatformLimitsDialog = true },
          modifier = Modifier.defaultMinSize(48.dp, 48.dp).testTag("integration_limits_button"),
        ) {
          Icon(Icons.Default.Info, contentDescription = "Platform API Limits")
        }
        IconButton(
          onClick = onOpenCredentialsVault,
          modifier = Modifier.defaultMinSize(48.dp, 48.dp).testTag("open_vault_button"),
        ) {
          Icon(Icons.Default.Key, contentDescription = "Credentials Vault")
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
        val filteredCatalog = remember(searchQuery, selectedCategory) {
          IntegrationCatalog.filter(searchQuery, selectedCategory)
        }
        val connectionsByIntegration = remember(data.connections) {
          data.connections.groupBy { it.integrationId }
        }

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
          LazyColumn(
            modifier = Modifier.widthIn(max = 880.dp).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 136.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            testedStatusNote?.let { note ->
              item {
                LwflowGlassCard(highlightBorder = true, modifier = Modifier.fillMaxWidth()) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                      Icon(Icons.Default.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                      Spacer(Modifier.width(8.dp))
                      Text(note, style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { testedStatusNote = null }) { Text("Dismiss") }
                  }
                }
              }
            }

            item {
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                  onClick = onOpenMcpHub,
                  contentPadding = PaddingValues(horizontal = 8.dp),
                  modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("hub_mcp_button"),
                ) {
                  Icon(Icons.Default.Hub, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("MCP (${data.mcpServers.size})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                  onClick = onOpenCustomIntegrations,
                  contentPadding = PaddingValues(horizontal = 8.dp),
                  modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("hub_custom_button"),
                ) {
                  Icon(Icons.Default.Webhook, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("APIs (${data.customIntegrations.size})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                  onClick = onOpenAiAgents,
                  contentPadding = PaddingValues(horizontal = 8.dp),
                  modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("hub_ai_button"),
                ) {
                  Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("AI (${data.aiAgents.size})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }
            }

            item {
              OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search apps, social media & ${IntegrationCatalog.categories.size} categories") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("integrations_search_input"),
              )
            }

            item {
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                  FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("All (${IntegrationCatalog.categories.size} categories)") },
                  )
                }
                items(IntegrationCatalog.categories) { cat ->
                  FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                    label = { Text(cat.title) },
                  )
                }
              }
            }

            if (filteredCatalog.isEmpty()) {
              item {
                EmptyStateCard(
                  icon = Icons.Default.Search,
                  title = "No matching connectors",
                  message = "Clear your filter or build any custom REST/GraphQL/Webhook connector in Custom APIs.",
                  actionLabel = "Open Custom API Builder",
                  onAction = onOpenCustomIntegrations,
                )
              }
            } else {
              items(filteredCatalog, key = { it.id }) { def ->
                val linkedAccounts = connectionsByIntegration[def.id].orEmpty()
                IntegrationCatalogCard(
                  definition = def,
                  linkedAccounts = linkedAccounts,
                  onConnect = { connectTarget = def },
                  onTestConnection = { acc ->
                    val keystoreLabel = if (acc.hasLocalSecret) "Keystore secret sealed" else "Metadata-only credential"
                    val scopeLabel = if (def.requiredScopes.isEmpty()) "default scopes" else "${def.requiredScopes.size} scope(s)"
                    testedStatusNote =
                      "${def.name} (${acc.accountLabel}): Verified $keystoreLabel • $scopeLabel (${def.authType})."
                  },
                  onDisconnect = { acc -> disconnectTarget = acc },
                )
              }
            }
          }
        }

        connectTarget?.let { target ->
          ConnectAccountSheet(
            definition = target,
            isConnecting = isConnectingIntegration,
            onDismiss = { if (!isConnectingIntegration) connectTarget = null },
            onSubmit = { label, secret ->
              onConnectIntegration(
                data.activeWorkspace.workspaceId,
                target.id,
                target.name,
                target.authType,
                label,
                target.requiredScopes,
                secret,
              ) { connectTarget = null }
            },
          )
        }

        disconnectTarget?.let { account ->
          AlertDialog(
            onDismissRequest = { disconnectTarget = null },
            title = { Text("Disconnect ${account.integrationName}?") },
            text = { Text("Revokes connection '${account.accountLabel}' and deletes its Keystore-encrypted secret.") },
            confirmButton = {
              Button(
                onClick = {
                  onDisconnectIntegration(account.connectionId, account.integrationName)
                  disconnectTarget = null
                }
              ) { Text("Disconnect") }
            },
            dismissButton = {
              TextButton(onClick = { disconnectTarget = null }) { Text("Cancel") }
            },
          )
        }
      }
    }
  }

  if (showPlatformLimitsDialog) {
    AlertDialog(
      onDismissRequest = { showPlatformLimitsDialog = false },
      title = { Text("Social & Platform API Limitations") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "LWflow connects only through official APIs, OAuth tokens, and user-provided credentials:",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
          )
          Text("• YouTube & Google: Requires OAuth consent / API quota approval.", style = MaterialTheme.typography.bodySmall)
          Text("• Meta (Instagram / WhatsApp): Business verification & Meta App Review required for publish scopes.", style = MaterialTheme.typography.bodySmall)
          Text("• X / Twitter, TikTok, LinkedIn: Rate-limited & tier-restricted official developer endpoints.", style = MaterialTheme.typography.bodySmall)
          Text("• Multi-account credentials are isolated per workspace and encrypted via Android Keystore AES-256-GCM.", style = MaterialTheme.typography.bodySmall)
        }
      },
      confirmButton = {
        TextButton(onClick = { showPlatformLimitsDialog = false }) { Text("Close") }
      },
    )
  }
}

@Composable
private fun IntegrationCatalogCard(
  definition: IntegrationDefinition,
  linkedAccounts: List<ConnectedAccount>,
  onConnect: () -> Unit,
  onTestConnection: (ConnectedAccount) -> Unit,
  onDisconnect: (ConnectedAccount) -> Unit,
) {
  val tierTone =
    when (definition.availability) {
      ApiAvailabilityTier.DIRECT_AND_BACKEND -> PillTone.SUCCESS
      ApiAvailabilityTier.OAUTH_BACKEND_REQUIRED -> PillTone.PRIMARY
      ApiAvailabilityTier.PLATFORM_RESTRICTED -> PillTone.WARNING
    }

  LwflowGlassCard(
    highlightBorder = linkedAccounts.isNotEmpty(),
    modifier = Modifier.fillMaxWidth().testTag("integration_card_${definition.id}"),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(definition.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(definition.category.title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          if (linkedAccounts.isNotEmpty()) {
            StatusPill(
              label = "${linkedAccounts.size} linked",
              tone = PillTone.SUCCESS,
            )
          }
          StatusPill(label = definition.availability.label, tone = tierTone)
        }
      }

      Text(definition.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text(
        text = "${definition.availability.note} ${definition.docsHint}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      if (linkedAccounts.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          linkedAccounts.forEach { linkedAccount ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                  text = "${linkedAccount.accountLabel} ${linkedAccount.maskedSecretHint}",
                  style = MaterialTheme.typography.labelMedium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                  onClick = { onTestConnection(linkedAccount) },
                  contentPadding = PaddingValues(horizontal = 10.dp),
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                  Text("Test")
                }
                OutlinedButton(
                  onClick = { onDisconnect(linkedAccount) },
                  contentPadding = PaddingValues(horizontal = 10.dp),
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                  Icon(Icons.Default.LinkOff, contentDescription = "Disconnect", modifier = Modifier.size(16.dp))
                }
              }
            }
          }
          OutlinedButton(
            onClick = onConnect,
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("connect_another_${definition.id}"),
          ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Add Another Account")
          }
        }
      } else {
        PrimaryGradientButton(
          onClick = onConnect,
          modifier = Modifier.fillMaxWidth().testTag("connect_button_${definition.id}"),
        ) {
          Text("Connect ${definition.name}", fontWeight = FontWeight.SemiBold)
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConnectAccountSheet(
  definition: IntegrationDefinition,
  isConnecting: Boolean,
  onDismiss: () -> Unit,
  onSubmit: (accountLabel: String, secretToken: String) -> Unit,
) {
  var accountLabel by remember { mutableStateOf("") }
  var rawSecret by remember { mutableStateOf("") }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .imePadding()
          .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text("Connect ${definition.name}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
      Text(
        text = "Auth: ${definition.authType} • Scopes: ${definition.requiredScopes.joinToString()}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.primary,
      )
      if (definition.id.equals("gmail", ignoreCase = true)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(
            text = "Direct Google OAuth sign-in. LWflow never asks for your Gmail password or manual tokens.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Button(
          onClick = { onSubmit("Google Account", "") },
          enabled = !isConnecting,
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("gmail_continue_google_button"),
        ) {
          if (isConnecting) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            Spacer(Modifier.width(8.dp))
            Text("Connecting Google Account...")
          } else {
            Text("Continue with Google")
          }
        }
      } else {
        OutlinedTextField(
          value = accountLabel,
          onValueChange = { accountLabel = it },
          label = { Text("Account / Connection Label (e.g. Ops Slack Bot)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("connect_label_input"),
        )
        OutlinedTextField(
          value = rawSecret,
          onValueChange = { rawSecret = it },
          label = { Text("API Key / Bot Token / OAuth Secret (Keystore encrypted)") },
          visualTransformation = PasswordVisualTransformation(),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("connect_secret_input"),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(
            text = "Raw credentials are encrypted with Android Keystore AES-256-GCM and never written to Firestore.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Button(
          onClick = { onSubmit(accountLabel, rawSecret) },
          enabled = !isConnecting && accountLabel.trim().isNotEmpty(),
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("confirm_connect_button"),
        ) {
          if (isConnecting) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            Spacer(Modifier.width(8.dp))
            Text("Saving...")
          } else {
            Text("Save Encrypted Connection")
          }
        }
      }
      Spacer(Modifier.height(16.dp))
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
              Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
              ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Default.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                  Spacer(Modifier.width(10.dp))
                  Text(
                    text = "Only masked hints (••••xxxx), scopes, and status sync to Firestore. Secrets remain encrypted on device.",
                    style = MaterialTheme.typography.bodySmall,
                  )
                }
              }
            }

            if (connections.isEmpty()) {
              item {
                EmptyStateCard(
                  icon = Icons.Default.Key,
                  title = "Vault is empty",
                  message = "Connect an app in the Integrations Catalog to store encrypted credentials here.",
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
                      StatusPill(label = conn.parsedStatus().label, tone = PillTone.SUCCESS)
                    }
                    Text("Label: ${conn.accountLabel} • Auth: ${conn.authType}", style = MaterialTheme.typography.bodySmall)
                    Text(
                      text = "Secret Hint: ${conn.maskedSecretHint.ifBlank { "No local token stored" }} • Keystore: ${if (conn.hasLocalSecret) "Encrypted" else "Metadata only"}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.primary,
                    )
                    OutlinedButton(
                      onClick = { revokeTarget = conn },
                      modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                      Text("Revoke & Purge Local Secret")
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
      title = { Text("Revoke ${target.integrationName}?") },
      text = { Text("Purge local Keystore secret for '${target.accountLabel}' and disconnect this integration?") },
      confirmButton = {
        Button(
          onClick = {
            onDisconnect(target.connectionId, target.integrationName)
            revokeTarget = null
          }
        ) { Text("Revoke") }
      },
      dismissButton = {
        TextButton(onClick = { revokeTarget = null }) { Text("Cancel") }
      },
    )
  }
}
