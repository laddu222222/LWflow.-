package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.Approval
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sync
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
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.auth.domain.model.AuthUiState
import com.example.data.remote.BackendHealthSnapshot
import com.example.domain.model.ThemePreference
import com.example.domain.model.UiState
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.PillTone
import com.example.ui.components.PrimaryGradientButton
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.WorkspaceDashboardSnapshot

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceProfileScreen(
  dashboardState: UiState<WorkspaceDashboardSnapshot>,
  authState: AuthUiState = AuthUiState.SignedOut,
  isFirebaseConfigured: Boolean = true,
  themePreference: ThemePreference,
  notificationsEnabled: Boolean,
  failureAlertsEnabled: Boolean,
  fallbackName: String,
  fallbackEmail: String,
  onSignInWithGoogle: () -> Unit = {},
  onSignInWithEmail: (email: String, password: String, createAccountIfMissing: Boolean) -> Unit = { _, _, _ -> },
  onSignOut: () -> Unit = {},
  onSyncCloudNow: (backendUrl: String, workspaceId: String) -> Unit = { _, _ -> },
  onSetThemePreference: (ThemePreference) -> Unit,
  onSetNotificationsEnabled: (Boolean) -> Unit,
  onSetFailureAlertsEnabled: (Boolean) -> Unit,
  onSwitchWorkspace: (String) -> Unit,
  onCreateWorkspace: (name: String, env: String) -> Unit,
  onOpenCredentialsVault: () -> Unit,
  onOpenThemeStudio: () -> Unit = {},
  onOpenApprovals: () -> Unit = {},
  onResetSession: () -> Unit,
  onDeleteCloudData: (onComplete: (Boolean) -> Unit) -> Unit,
  savedBackendUrl: String = "",
  backendHealth: BackendHealthSnapshot? = null,
  backendAuthEmail: String = "",
  isBackendAuthenticating: Boolean = false,
  onTestBackendHealth: (String) -> Unit = {},
  onAuthenticateBackend: (url: String, email: String, password: String, isRegister: Boolean) -> Unit = { _, _, _, _ -> },
  onDisconnectBackend: () -> Unit = {},
  onBack: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  if (onBack != null) {
    BackHandler(onBack = onBack)
  }
  var showCreateWsDialog by remember { mutableStateOf(false) }
  var showDeleteDataDialog by remember { mutableStateOf(false) }
  var isDeleting by remember { mutableStateOf(false) }
  var showEmailForm by remember { mutableStateOf(false) }
  var emailInput by remember { mutableStateOf("") }
  var passwordInput by remember { mutableStateOf("") }
  var createAccountMode by remember { mutableStateOf(false) }
  var backendUrlInput by remember(savedBackendUrl) { mutableStateOf(savedBackendUrl) }
  var serverEmailInput by remember { mutableStateOf(backendAuthEmail) }
  var serverPasswordInput by remember { mutableStateOf("") }
  var serverRegisterMode by remember { mutableStateOf(false) }

  val signedInSession =
    (authState as? AuthUiState.Authenticated)?.session?.takeIf { !it.isLocalSandbox }
  val isAuthBusy =
    authState is AuthUiState.GoogleAccountSelection ||
      authState is AuthUiState.Authenticating ||
      authState is AuthUiState.CreatingAccount ||
      authState is AuthUiState.LoadingWorkspace
  val authErrorText: String? =
    when (authState) {
      is AuthUiState.AuthenticationFailed -> authState.message
      is AuthUiState.NetworkUnavailable -> authState.message
      else -> null
    }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        title = { Text("Account, Workspace & Settings", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          if (onBack != null) {
            IconButton(onClick = onBack, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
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
        val activeName =
          signedInSession?.user?.displayName?.takeIf { it.isNotBlank() }
            ?: data.profile?.displayName?.ifBlank { fallbackName }
            ?: fallbackName
        val activeEmail =
          signedInSession?.user?.email?.takeIf { it.isNotBlank() }
            ?: data.profile?.email?.ifBlank { fallbackEmail }
            ?: fallbackEmail

        Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
          LazyColumn(
            modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            // Optional Account & Cloud Sync Card
            item {
              LwflowGlassCard(
                modifier = Modifier.fillMaxWidth().testTag("account_sync_card"),
                highlightBorder = true,
              ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = "Account & Cloud Sync",
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                    )
                    StatusPill(
                      label = if (signedInSession != null) "Cloud Synced" else "Guest / Local",
                      tone = if (signedInSession != null) PillTone.SUCCESS else PillTone.NEUTRAL,
                    )
                  }

                  if (signedInSession != null) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                      val photo = signedInSession.user.photoUrl
                      if (!photo.isNullOrBlank()) {
                        AsyncImage(
                          model = photo,
                          contentDescription = "Google Profile Photo",
                          contentScale = ContentScale.Crop,
                          modifier =
                            Modifier.size(52.dp)
                              .clip(CircleShape)
                              .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
                        )
                      } else {
                        Box(
                          modifier =
                            Modifier.size(52.dp)
                              .clip(CircleShape)
                              .background(MaterialTheme.colorScheme.primaryContainer),
                          contentAlignment = Alignment.Center,
                        ) {
                          Icon(
                            Icons.Default.AccountCircle,
                            contentDescription = "Profile avatar",
                            modifier = Modifier.size(34.dp),
                            tint = MaterialTheme.colorScheme.primary,
                          )
                        }
                      }
                      Column(modifier = Modifier.weight(1f)) {
                        Text(activeName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(activeEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                          Icon(Icons.Default.CloudDone, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.secondary)
                          Text(
                            text = "Bearer token sync active for ${data.activeWorkspace.name}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                          )
                        }
                      }
                    }

                    OutlinedTextField(
                      value = backendUrlInput,
                      onValueChange = { backendUrlInput = it },
                      label = { Text("Optional LWflow Backend URL (HTTPS)") },
                      placeholder = { Text("https://api.your-lwflow.example.com") },
                      singleLine = true,
                      modifier = Modifier.fillMaxWidth().testTag("profile_backend_url_input"),
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                      Button(
                        onClick = { onSyncCloudNow(backendUrlInput, data.activeWorkspace.workspaceId) },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("profile_sync_now_button"),
                      ) {
                        Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sync Now")
                      }
                      OutlinedButton(
                        onClick = onSignOut,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("profile_sign_out_button"),
                      ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sign Out")
                      }
                    }
                  } else {
                    Text(
                      text = "You are using LWflow directly in Guest/Local mode with full workflow editing, node registry, and Keystore vault access. Sign in optionally to sync workspaces across devices.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (!isFirebaseConfigured) {
                      Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        shape = MaterialTheme.shapes.small,
                      ) {
                        Text(
                          text = "Note: google-services.json uses a development config; Google Sign-In requires Firebase project configuration & SHA-1.",
                          style = MaterialTheme.typography.labelSmall,
                          modifier = Modifier.padding(10.dp),
                        )
                      }
                    }

                    if (authErrorText != null) {
                      Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth().testTag("profile_auth_error_banner"),
                      ) {
                        Text(
                          text = authErrorText,
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onErrorContainer,
                          modifier = Modifier.padding(12.dp),
                        )
                      }
                    }

                    PrimaryGradientButton(
                      onClick = onSignInWithGoogle,
                      enabled = !isAuthBusy && isFirebaseConfigured,
                      modifier = Modifier.fillMaxWidth().testTag("profile_google_signin_button"),
                    ) {
                      if (isAuthBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Signing in...", fontWeight = FontWeight.SemiBold)
                      } else {
                        Icon(Icons.Default.AccountCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sign in with Google", fontWeight = FontWeight.SemiBold)
                      }
                    }

                    OutlinedButton(
                      onClick = { showEmailForm = !showEmailForm },
                      modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("profile_toggle_email_button"),
                    ) {
                      Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(Modifier.width(8.dp))
                      Text(if (showEmailForm) "Hide Email Sign-In" else "Continue with Email & Password")
                    }

                    AnimatedVisibility(visible = showEmailForm) {
                      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                          value = emailInput,
                          onValueChange = { emailInput = it },
                          label = { Text("Email address") },
                          singleLine = true,
                          modifier = Modifier.fillMaxWidth().testTag("profile_email_input"),
                        )
                        OutlinedTextField(
                          value = passwordInput,
                          onValueChange = { passwordInput = it },
                          label = { Text("Password (min 6 chars)") },
                          singleLine = true,
                          visualTransformation = PasswordVisualTransformation(),
                          modifier = Modifier.fillMaxWidth().testTag("profile_password_input"),
                        )
                        Row(
                          modifier = Modifier.fillMaxWidth(),
                          horizontalArrangement = Arrangement.SpaceBetween,
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          FilterChip(
                            selected = createAccountMode,
                            onClick = { createAccountMode = !createAccountMode },
                            label = { Text(if (createAccountMode) "Creating new account" else "Existing account") },
                          )
                          Button(
                            onClick = { onSignInWithEmail(emailInput, passwordInput, createAccountMode) },
                            enabled = !isAuthBusy && emailInput.contains("@") && passwordInput.length >= 6,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("profile_email_submit_button"),
                          ) {
                            Text(if (createAccountMode) "Create Account" else "Sign In")
                          }
                        }
                      }
                    }
                  }
                }
              }
            }

            // LWflow Server, NestJS Backend & Linux Sandbox Card
            item {
              LwflowGlassCard(
                modifier = Modifier.fillMaxWidth().testTag("backend_server_connection_card"),
                highlightBorder = backendAuthEmail.isNotBlank(),
              ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = "LWflow Server & Sandbox",
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                    )
                    StatusPill(
                      label =
                        when {
                          backendHealth?.reachable == true && backendAuthEmail.isNotBlank() -> "Connected"
                          backendHealth?.reachable == true -> "Healthy"
                          backendAuthEmail.isNotBlank() -> "Token Saved"
                          else -> "Offline"
                        },
                      tone = if (backendHealth?.reachable == true || backendAuthEmail.isNotBlank()) PillTone.SUCCESS else PillTone.NEUTRAL,
                    )
                  }
                  Text(
                    "Connect your NestJS backend (PostgreSQL/Prisma, Redis/BullMQ, Linux Terminal Sandbox & Cloud Playwright).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  OutlinedTextField(
                    value = backendUrlInput,
                    onValueChange = { backendUrlInput = it },
                    label = { Text("Server URL (HTTPS or http://10.0.2.2:4000)") },
                    placeholder = { Text("http://10.0.2.2:4000") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("server_url_input"),
                  )
                  if (backendHealth != null) {
                    Text(
                      text =
                        if (backendHealth.reachable) {
                          "Status: ${backendHealth.status} • DB: ${backendHealth.storageDetail} • Redis: ${backendHealth.redisDetail} • Worker: ${backendHealth.temporalDetail}"
                        } else {
                          backendHealth.errorMessage ?: "Server unreachable"
                        },
                      style = MaterialTheme.typography.labelSmall,
                      color =
                        if (backendHealth.reachable) MaterialTheme.colorScheme.secondary
                        else MaterialTheme.colorScheme.error,
                    )
                  }
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                      onClick = { onTestBackendHealth(backendUrlInput) },
                      modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("server_test_health_btn"),
                    ) {
                      Text("Test Health")
                    }
                    OutlinedButton(
                      onClick = { onSyncCloudNow(backendUrlInput, data.activeWorkspace.workspaceId) },
                      modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("server_sync_btn"),
                    ) {
                      Text("Sync Now")
                    }
                  }
                  if (backendAuthEmail.isNotBlank()) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text("Authenticated: $backendAuthEmail", style = MaterialTheme.typography.bodySmall)
                      TextButton(
                        onClick = onDisconnectBackend,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("server_disconnect_btn"),
                      ) {
                        Text("Disconnect", color = MaterialTheme.colorScheme.error)
                      }
                    }
                  } else {
                    OutlinedTextField(
                      value = serverEmailInput,
                      onValueChange = { serverEmailInput = it },
                      label = { Text("Backend Account Email") },
                      singleLine = true,
                      modifier = Modifier.fillMaxWidth().testTag("server_email_input"),
                    )
                    OutlinedTextField(
                      value = serverPasswordInput,
                      onValueChange = { serverPasswordInput = it },
                      label = { Text("Backend Password (8+ chars)") },
                      singleLine = true,
                      visualTransformation = PasswordVisualTransformation(),
                      modifier = Modifier.fillMaxWidth().testTag("server_password_input"),
                    )
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      FilterChip(
                        selected = serverRegisterMode,
                        onClick = { serverRegisterMode = !serverRegisterMode },
                        label = { Text(if (serverRegisterMode) "Register New" else "Existing User") },
                      )
                      Button(
                        onClick = {
                          onAuthenticateBackend(backendUrlInput, serverEmailInput, serverPasswordInput, serverRegisterMode)
                        },
                        enabled = !isBackendAuthenticating && backendUrlInput.isNotBlank() && serverEmailInput.contains("@") && serverPasswordInput.length >= 8,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("server_auth_submit_btn"),
                      ) {
                        Text(
                          when {
                            isBackendAuthenticating -> "Connecting..."
                            serverRegisterMode -> "Register & Connect"
                            else -> "Sign In Server"
                          }
                        )
                      }
                    }
                  }
                }
              }
            }

            // Workspaces Card
            item {
              LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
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

            // Appearance & Alerts
            item {
              LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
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

            // Security, Approvals & Theme Studio
            item {
              LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(8.dp))
                    Text("Security, Approvals & Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  }
                  Text(
                    text = "API tokens & MCP credentials use AES-256-GCM encryption via Android Keystore.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  OutlinedButton(
                    onClick = onOpenApprovals,
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("open_approvals_center_button"),
                  ) {
                    Icon(Icons.Default.Approval, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Approval Gates (Human / Auto / Conditional)")
                  }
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
