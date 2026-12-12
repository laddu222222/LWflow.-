package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.consumeWindowInsets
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.Approval
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.input.VisualTransformation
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
  isTestingBackendHealth: Boolean = false,
  isSyncingBackend: Boolean = false,
  onTestBackendHealth: (String) -> Unit = {},
  onAuthenticateBackend: (url: String, email: String, password: String, isRegister: Boolean) -> Unit = { _, _, _, _ -> },
  onDisconnectBackend: () -> Unit = {},
  onBuildBackupJson: (suspend () -> String)? = null,
  onRestoreBackupJson: (String) -> Unit = {},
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
  var serverPasswordVisible by remember { mutableStateOf(false) }
  var serverRegisterMode by remember { mutableStateOf(false) }
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var pendingBackupJson by remember { mutableStateOf<String?>(null) }
  val exportBackupLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
      val payload = pendingBackupJson
      pendingBackupJson = null
      if (uri != null && payload != null) {
        runCatching {
          context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(payload.toByteArray(Charsets.UTF_8))
          }
        }
      }
    }
  val importBackupLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        val raw =
          runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
          }.getOrNull()
        if (!raw.isNullOrBlank()) {
          onRestoreBackupJson(raw)
        }
      }
    }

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

        Box(
          modifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding).imePadding(),
          contentAlignment = Alignment.TopCenter,
        ) {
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
                        enabled = !isSyncingBackend,
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("profile_sync_now_button"),
                      ) {
                        if (isSyncingBackend) {
                          CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                          Spacer(Modifier.width(6.dp))
                          Text("Syncing...")
                        } else {
                          Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                          Spacer(Modifier.width(6.dp))
                          Text("Sync Now")
                        }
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
              val cleanUrlDraft = backendUrlInput.trim()
              val urlLooksInvalid =
                cleanUrlDraft.isNotEmpty() &&
                  !(cleanUrlDraft.startsWith("https://", ignoreCase = true) ||
                    cleanUrlDraft.startsWith("http://10.0.2.2", ignoreCase = true) ||
                    cleanUrlDraft.startsWith("http://127.0.0.1", ignoreCase = true) ||
                    cleanUrlDraft.startsWith("http://localhost", ignoreCase = true))
              val backendStatusLabel =
                when {
                  isTestingBackendHealth -> "Checking..."
                  isSyncingBackend -> "Syncing..."
                  backendHealth?.reachable == true && backendAuthEmail.isNotBlank() -> "Connected"
                  backendHealth?.reachable == true -> "Server Online"
                  backendHealth != null && !backendHealth.reachable -> "Unreachable"
                  backendAuthEmail.isNotBlank() -> "Session Saved"
                  else -> "Local Mode"
                }
              val backendStatusTone =
                when {
                  isTestingBackendHealth || isSyncingBackend -> PillTone.PRIMARY
                  backendHealth?.reachable == true -> PillTone.SUCCESS
                  backendHealth != null && !backendHealth.reachable -> PillTone.ERROR
                  backendAuthEmail.isNotBlank() -> PillTone.WARNING
                  else -> PillTone.NEUTRAL
                }

              LwflowGlassCard(
                modifier = Modifier.fillMaxWidth().testTag("backend_server_connection_card"),
                highlightBorder = backendHealth?.reachable == true || backendAuthEmail.isNotBlank(),
              ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                      modifier = Modifier.weight(1f),
                    ) {
                      Icon(
                        imageVector = Icons.Default.Dns,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                      )
                      Text(
                        text = "LWflow Server & Sandbox",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                    StatusPill(label = backendStatusLabel, tone = backendStatusTone)
                  }

                  Text(
                    text = "Optional self-hosted LWflow Server for cloud sync, background workers, browser automation, and Linux sandbox terminal.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )

                  // Quick development presets for faster setup on emulator / local workstation
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    FilterChip(
                      selected = cleanUrlDraft == "http://10.0.2.2:4000",
                      onClick = { backendUrlInput = "http://10.0.2.2:4000" },
                      label = { Text("Emulator (10.0.2.2:4000)") },
                    )
                    FilterChip(
                      selected = cleanUrlDraft == "http://localhost:4000",
                      onClick = { backendUrlInput = "http://localhost:4000" },
                      label = { Text("Localhost:4000") },
                    )
                  }

                  OutlinedTextField(
                    value = backendUrlInput,
                    onValueChange = { backendUrlInput = it },
                    label = { Text("Server URL") },
                    placeholder = { Text("https://api.your-domain.com or http://10.0.2.2:4000") },
                    isError = urlLooksInvalid,
                    supportingText =
                      if (urlLooksInvalid) {
                        { Text("Use https:// for remote servers, or http://10.0.2.2 / http://localhost for local testing.") }
                      } else {
                        null
                      },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("server_url_input"),
                  )

                  if (backendHealth != null) {
                    if (backendHealth.reachable) {
                      Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                      ) {
                        Column(
                          modifier = Modifier.padding(12.dp),
                          verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                          Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                          ) {
                            Row(
                              horizontalArrangement = Arrangement.spacedBy(6.dp),
                              verticalAlignment = Alignment.CenterVertically,
                            ) {
                              Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp),
                              )
                              Text(
                                text = "Server Ready",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.secondary,
                              )
                            }
                            if (backendHealth.latencyMs > 0L) {
                              Text(
                                text = formatBackendLatency(backendHealth.latencyMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                              )
                            }
                          }
                          FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                          ) {
                            StatusPill(
                              label = "Storage: ${humanizeSubsystem(backendHealth.storageDetail)}",
                              tone = subsystemTone(backendHealth.storageDetail),
                            )
                            StatusPill(
                              label = "Queue: ${humanizeSubsystem(backendHealth.redisDetail)}",
                              tone = subsystemTone(backendHealth.redisDetail),
                            )
                            StatusPill(
                              label = "Workers: ${humanizeSubsystem(backendHealth.temporalDetail)}",
                              tone = subsystemTone(backendHealth.temporalDetail),
                            )
                          }
                        }
                      }
                    } else {
                      Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                      ) {
                        Row(
                          modifier = Modifier.fillMaxWidth().padding(12.dp),
                          horizontalArrangement = Arrangement.spacedBy(8.dp),
                          verticalAlignment = Alignment.Top,
                        ) {
                          Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp).padding(top = 1.dp),
                          )
                          Text(
                            text = backendHealth.errorMessage ?: "Server is currently unreachable.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f),
                          )
                        }
                      }
                    }
                  }

                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                      onClick = { onTestBackendHealth(backendUrlInput) },
                      enabled = !isTestingBackendHealth && !isSyncingBackend && cleanUrlDraft.isNotEmpty(),
                      modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("server_test_health_btn"),
                    ) {
                      if (isTestingBackendHealth) {
                        CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(6.dp))
                        Text("Checking...", maxLines = 1)
                      } else {
                        Icon(Icons.Default.NetworkCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Test Health", maxLines = 1)
                      }
                    }
                    OutlinedButton(
                      onClick = { onSyncCloudNow(backendUrlInput, data.activeWorkspace.workspaceId) },
                      enabled = !isSyncingBackend && !isTestingBackendHealth && cleanUrlDraft.isNotEmpty(),
                      modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("server_sync_btn"),
                    ) {
                      if (isSyncingBackend) {
                        CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(6.dp))
                        Text("Syncing...", maxLines = 1)
                      } else {
                        Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sync Now", maxLines = 1)
                      }
                    }
                  }

                  if (backendAuthEmail.isNotBlank()) {
                    Surface(
                      shape = RoundedCornerShape(12.dp),
                      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                      modifier = Modifier.fillMaxWidth(),
                    ) {
                      Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Column(modifier = Modifier.weight(1f)) {
                          Text(
                            text = "Signed in as",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                          Text(
                            text = backendAuthEmail,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                          )
                        }
                        TextButton(
                          onClick = onDisconnectBackend,
                          modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("server_disconnect_btn"),
                        ) {
                          Text("Disconnect", color = MaterialTheme.colorScheme.error)
                        }
                      }
                    }
                  } else {
                    OutlinedTextField(
                      value = serverEmailInput,
                      onValueChange = { serverEmailInput = it },
                      label = { Text("Server Account Email") },
                      placeholder = { Text("operator@company.com") },
                      singleLine = true,
                      modifier = Modifier.fillMaxWidth().testTag("server_email_input"),
                    )
                    OutlinedTextField(
                      value = serverPasswordInput,
                      onValueChange = { serverPasswordInput = it },
                      label = { Text("Password (8+ chars)") },
                      singleLine = true,
                      visualTransformation = if (serverPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                      trailingIcon = {
                        IconButton(onClick = { serverPasswordVisible = !serverPasswordVisible }) {
                          Icon(
                            imageVector = if (serverPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (serverPasswordVisible) "Hide password" else "Show password",
                          )
                        }
                      },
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
                        label = { Text(if (serverRegisterMode) "Create Account" else "Existing User") },
                      )
                      Button(
                        onClick = {
                          onAuthenticateBackend(backendUrlInput, serverEmailInput, serverPasswordInput, serverRegisterMode)
                        },
                        enabled = !isBackendAuthenticating && !urlLooksInvalid && cleanUrlDraft.isNotEmpty() && serverEmailInput.contains("@") && serverPasswordInput.length >= 8,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("server_auth_submit_btn"),
                      ) {
                        if (isBackendAuthenticating) {
                          CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                          )
                          Spacer(Modifier.width(6.dp))
                          Text("Connecting...")
                        } else {
                          Text(if (serverRegisterMode) "Register & Connect" else "Sign In Server")
                        }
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
                  if (onBuildBackupJson != null) {
                    Text(
                      text = "Backup & Restore (Workflows, AI Chats, Workflow AI history — Keystore secrets excluded)",
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                      OutlinedButton(
                        onClick = {
                          scope.launch {
                            pendingBackupJson = onBuildBackupJson.invoke()
                            exportBackupLauncher.launch("lwflow-workspace-backup.json")
                          }
                        },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("export_workspace_backup_button"),
                      ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export Backup")
                      }
                      OutlinedButton(
                        onClick = { importBackupLauncher.launch(arrayOf("application/json", "text/*")) },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("import_workspace_backup_button"),
                      ) {
                        Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Restore")
                      }
                    }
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

private fun formatBackendLatency(latencyMs: Long): String =
  if (latencyMs < 1000L) "${latencyMs} ms"
  else String.format(java.util.Locale.US, "%.1f s", latencyMs / 1000.0)

private fun humanizeSubsystem(raw: String): String {
  val trimmed = raw.trim()
  return when (trimmed.lowercase()) {
    "unknown", "" -> "Optional"
    "unconfigured" -> "Not Set"
    "connected", "ready", "ok", "up", "in_app" -> "Ready"
    "unreachable", "down", "error" -> "Offline"
    else -> trimmed.replaceFirstChar { it.uppercase() }
  }
}

private fun subsystemTone(raw: String): PillTone =
  when (raw.trim().lowercase()) {
    "connected", "ready", "ok", "up", "in_app", "lwflow-backend" -> PillTone.SUCCESS
    "unreachable", "down", "error" -> PillTone.ERROR
    else -> PillTone.NEUTRAL
  }
