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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Shield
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import com.example.domain.model.ThemePreference
import com.example.domain.model.UiState
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.WorkspaceDashboardSnapshot

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceProfileScreen(
  dashboardState: UiState<WorkspaceDashboardSnapshot>,
  themePreference: ThemePreference,
  notificationsEnabled: Boolean,
  failureAlertsEnabled: Boolean,
  fallbackName: String,
  fallbackEmail: String,
  onSetThemePreference: (ThemePreference) -> Unit,
  onSetNotificationsEnabled: (Boolean) -> Unit,
  onSetFailureAlertsEnabled: (Boolean) -> Unit,
  onSwitchWorkspace: (String) -> Unit,
  onCreateWorkspace: (name: String, env: String) -> Unit,
  onOpenCredentialsVault: () -> Unit,
  onOpenThemeStudio: () -> Unit = {},
  onResetSession: () -> Unit,
  onDeleteCloudData: (onComplete: (Boolean) -> Unit) -> Unit,
  onBack: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  if (onBack != null) {
    BackHandler(onBack = onBack)
  }
  var showCreateWsDialog by remember { mutableStateOf(false) }
  var showDeleteDataDialog by remember { mutableStateOf(false) }
  var isDeleting by remember { mutableStateOf(false) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      TopAppBar(
        title = { Text("Workspace & Settings", fontWeight = FontWeight.Bold) },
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
        val displayName = data.profile?.displayName?.ifBlank { fallbackName } ?: fallbackName
        val email = data.profile?.email?.ifBlank { fallbackEmail } ?: fallbackEmail

        Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
          LazyColumn(
            modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            item {
              Card(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    StatusPill(label = data.activeWorkspace.role.uppercase(), tone = PillTone.PRIMARY)
                  }
                  Text(email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Text(
                    text = if (data.isCloudBacked) "Synced with Firebase Firestore" else "Local Sandbox Mode",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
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
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text("Workspaces (${data.workspaces.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedButton(
                      onClick = { showCreateWsDialog = true },
                      modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("create_workspace_button"),
                    ) {
                      Icon(Icons.Default.AddBusiness, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("New")
                    }
                  }
                  data.workspaces.forEach { ws ->
                    val current = ws.workspaceId == data.activeWorkspace.workspaceId
                    Surface(
                      onClick = { onSwitchWorkspace(ws.workspaceId) },
                      color = if (current) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surfaceVariant,
                      shape = MaterialTheme.shapes.small,
                    ) {
                      Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Column(modifier = Modifier.weight(1f)) {
                          Text(ws.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                          Text("Env: ${ws.environmentLabel} • Role: ${ws.role}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (current) StatusPill(label = "Active", tone = PillTone.SUCCESS)
                      }
                    }
                  }
                }
              }
            }

            item {
              Card(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Text("Appearance & Alerts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemePreference.entries.forEach { pref ->
                      FilterChip(
                        selected = themePreference == pref,
                        onClick = { onSetThemePreference(pref) },
                        label = { Text(pref.name.lowercase().replaceFirstChar { it.uppercase() }) },
                      )
                    }
                  }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text("Workspace Notifications", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = notificationsEnabled, onCheckedChange = onSetNotificationsEnabled)
                  }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text("Failed Run Alerts", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = failureAlertsEnabled, onCheckedChange = onSetFailureAlertsEnabled)
                  }
                }
              }
            }

            item {
              Card(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(8.dp))
                    Text("Security & Credentials", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  }
                  Text(
                    text = "All API tokens and MCP bearer credentials use AES-256-GCM encryption via Android Keystore. About LWflow: Work Automation Platform v2.0.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  OutlinedButton(
                    onClick = onOpenCredentialsVault,
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                  ) {
                    Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Credentials Vault (${data.connections.size})")
                  }
                  OutlinedButton(
                    onClick = onOpenThemeStudio,
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("open_theme_studio_button"),
                  ) {
                    Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Theme & Appearance Studio")
                  }
                }
              }
            }

            item {
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                  onClick = onResetSession,
                  modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("reset_workspace_session_button"),
                ) {
                  Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Reset Defaults")
                }
                OutlinedButton(
                  onClick = { showDeleteDataDialog = true },
                  enabled = !isDeleting,
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                  modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("delete_cloud_data_button"),
                ) {
                  Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Delete Data")
                }
              }
            }
          }
        }
      }
    }
  }

  if (showCreateWsDialog) {
    var wsName by remember { mutableStateOf("") }
    var env by remember { mutableStateOf("production") }
    AlertDialog(
      onDismissRequest = { showCreateWsDialog = false },
      title = { Text("Create Workspace") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = wsName,
            onValueChange = { wsName = it },
            label = { Text("Workspace Name") },
            singleLine = true,
          )
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("production", "staging", "sandbox")) { option ->
              FilterChip(selected = env == option, onClick = { env = option }, label = { Text(option) })
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onCreateWorkspace(wsName, env)
            showCreateWsDialog = false
          },
          enabled = wsName.trim().isNotEmpty(),
        ) { Text("Create") }
      },
      dismissButton = {
        TextButton(onClick = { showCreateWsDialog = false }) { Text("Cancel") }
      },
    )
  }

  if (showDeleteDataDialog) {
    AlertDialog(
      onDismissRequest = { showDeleteDataDialog = false },
      title = { Text("Delete Workspace Data?") },
      text = { Text("Deletes all workflows, connections, MCP servers, AI agents, execution logs, and encrypted Keystore secrets.") },
      confirmButton = {
        Button(
          onClick = {
            isDeleting = true
            showDeleteDataDialog = false
            onDeleteCloudData { isDeleting = false }
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) { Text("Delete Everything") }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteDataDialog = false }) { Text("Cancel") }
      },
    )
  }
}
