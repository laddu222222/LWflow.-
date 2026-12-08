package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Http
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.auth.data.GoogleSignInManager
import com.example.auth.domain.model.GoogleCredentialResult
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.IntegrationDefinition
import com.example.ui.components.isDarkSurfaceTheme
import com.example.ui.theme.GlassPanelElevatedDark
import com.example.ui.theme.GlassPanelTranslucentDark
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.NeonVioletBright
import kotlinx.coroutines.launch

/**
 * Screen 2 — Plugin Details
 * Full-screen dark glass view showing plugin overview, information tabs (About / Actions / Permissions),
 * installation & connection controls, and zero category UI.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PluginDetailsScreen(
  definition: IntegrationDefinition,
  linkedAccounts: List<ConnectedAccount>,
  isInstalled: Boolean,
  isInstalling: Boolean,
  onBack: () -> Unit,
  onInstall: () -> Unit,
  onOpenConnect: () -> Unit,
  onOpenOptions: () -> Unit,
  onAddActionToWorkflow: (actionName: String, actionId: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)
  val context = LocalContext.current
  val isDark = isDarkSurfaceTheme()
  val isConnected = linkedAccounts.isNotEmpty()
  var selectedTab by remember(definition.id) { mutableIntStateOf(0) }
  val tabs = listOf("About", "Actions", "Permissions")

  Column(
    modifier = modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    TopAppBar(
      colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
      title = {},
      navigationIcon = {
        IconButton(onClick = onBack, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
      },
      actions = {
        IconButton(
          onClick = {
            val sendIntent =
              Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(
                  Intent.EXTRA_TEXT,
                  "${definition.name} plugin for LWflow — ${definition.summary}",
                )
              }
            runCatching {
              context.startActivity(Intent.createChooser(sendIntent, "Share ${definition.name}"))
            }
          },
          modifier = Modifier.defaultMinSize(48.dp, 48.dp),
        ) {
          Icon(Icons.Default.Share, contentDescription = "Share plugin")
        }
        if (isInstalled || isConnected) {
          IconButton(onClick = onOpenOptions, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
            Icon(Icons.Default.MoreVert, contentDescription = "Plugin Options")
          }
        }
      },
    )

    Column(
      modifier =
        Modifier
          .widthIn(max = 760.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      // Hero row matching Screen 2
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        PluginIconTile(definition = definition, size = 72.dp, cornerRadius = 20.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = definition.name,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = definition.summary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          PluginConnectionStatusDot(
            isConnected = isConnected,
            isInstalled = isInstalled,
            labelOverride =
              when {
                isConnected -> "Connected • ${linkedAccounts.first().accountLabel}"
                isInstalled -> "Installed • Not Connected"
                else -> "${definition.actions.size} actions • ${definition.triggers.size} triggers"
              },
          )
        }
      }

      // Full-width CTA button
      when {
        !isInstalled && !isConnected -> {
          PluginPrimaryGradientButton(
            onClick = onInstall,
            enabled = !isInstalling,
            minHeight = 52.dp,
            modifier = Modifier.fillMaxWidth().testTag("plugin_detail_install_button"),
          ) {
            if (isInstalling) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
              Spacer(Modifier.width(8.dp))
              Text("Installing...", fontWeight = FontWeight.SemiBold)
            } else {
              Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("Install", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
          }
        }
        !isConnected -> {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            PluginPrimaryGradientButton(
              onClick = onOpenConnect,
              minHeight = 52.dp,
              modifier = Modifier.weight(1f).testTag("plugin_detail_connect_button"),
            ) {
              Text("Connect Account", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
            PluginGlassOutlinedButton(
              onClick = onOpenOptions,
              minHeight = 52.dp,
            ) {
              Icon(Icons.Default.Settings, contentDescription = "Options", modifier = Modifier.size(18.dp))
            }
          }
        }
        else -> {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            PluginPrimaryGradientButton(
              onClick = onOpenConnect,
              minHeight = 52.dp,
              modifier = Modifier.weight(1f).testTag("plugin_detail_manage_button"),
            ) {
              Text("Manage Account", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
            PluginGlassOutlinedButton(
              onClick = onOpenOptions,
              minHeight = 52.dp,
            ) {
              Icon(Icons.Default.MoreVert, contentDescription = "Plugin Options", modifier = Modifier.size(18.dp))
            }
          }
        }
      }

      // Information tabs (not categories)
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          tabs.forEachIndexed { index, title ->
            val selected = selectedTab == index
            Column(
              modifier =
                Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(8.dp))
                  .clickable { selectedTab = index }
                  .padding(vertical = 8.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(Modifier.height(6.dp))
              Box(
                modifier =
                  Modifier
                    .fillMaxWidth(0.7f)
                    .height(2.5.dp)
                    .background(
                      if (selected) NeonViolet else Color.Transparent,
                      RoundedCornerShape(2.dp),
                    ),
              )
            }
          }
        }
        HorizontalDivider(color = if (isDark) Color(0x287C5CFF) else MaterialTheme.colorScheme.outlineVariant)
      }

      when (selectedTab) {
        0 -> {
          // About
          Text(
            text = definition.summary,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
          )
          if (definition.docsHint.isNotBlank()) {
            Text(
              text = definition.docsHint,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          // Capability 2x2 grid matching Screen 2
          val highlights =
            (definition.actions.map { it to true } + definition.triggers.map { it to false }).take(4)
          if (highlights.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              highlights.chunked(2).forEach { pair ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  pair.forEach { (itemLabel, isAction) ->
                    Row(
                      modifier = Modifier.weight(1f),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                      Box(
                        modifier =
                          Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                              if (isAction) Color(0xFF1D4ED8).copy(alpha = 0.28f)
                              else Color(0xFF047857).copy(alpha = 0.28f)
                            ),
                        contentAlignment = Alignment.Center,
                      ) {
                        Icon(
                          imageVector = if (isAction) Icons.Default.PlayArrow else Icons.Default.Bolt,
                          contentDescription = null,
                          tint = if (isAction) Color(0xFF60A5FA) else Color(0xFF34D399),
                          modifier = Modifier.size(18.dp),
                        )
                      }
                      Text(
                        text = itemLabel,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                  if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
              }
            }
          }

          // Connection Required
          val (reqTitle, reqSubtitle) = authRequirementDisplay(definition)
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Connection Required",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            PluginGlassCard(
              modifier = Modifier.fillMaxWidth(),
              isHighlighted = isConnected,
              onClick = onOpenConnect,
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                PluginIconTile(definition = definition, size = 38.dp, cornerRadius = 10.dp)
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = reqTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = reqSubtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Text(
                  text = if (isConnected) "Manage" else "Connect",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = if (isConnected) Color(0xFF4ADE80) else NeonVioletBright,
                )
              }
            }
          }
        }

        1 -> {
          // Actions & Triggers
          if (definition.actions.isNotEmpty()) {
            Text(
              text = "Supported Actions (${definition.actions.size})",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              definition.actions.forEachIndexed { idx, action ->
                val actionId = "${definition.id}_action_${idx + 1}"
                PluginGlassCard(modifier = Modifier.fillMaxWidth()) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    PluginIconTile(definition = definition, size = 38.dp, cornerRadius = 10.dp)
                    Column(modifier = Modifier.weight(1f)) {
                      Text(action, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                      Text(
                        text = if (isConnected) "Ready in workflow editor" else "Requires ${definition.name} connection",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    PluginPrimaryGradientButton(
                      onClick = { onAddActionToWorkflow(action, actionId) },
                      minHeight = 36.dp,
                      cornerRadius = 10.dp,
                      contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                      modifier = Modifier.widthIn(min = 68.dp),
                    ) {
                      Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("Add", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    }
                  }
                }
              }
            }
          }

          if (definition.triggers.isNotEmpty()) {
            Text(
              text = "Supported Triggers (${definition.triggers.size})",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              definition.triggers.forEach { trig ->
                PluginGlassCard(modifier = Modifier.fillMaxWidth()) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    Icon(Icons.Default.Bolt, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(20.dp))
                    Text(trig, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                  }
                }
              }
            }
          }
        }

        2 -> {
          // Permissions
          Text(
            text = "Requested Permissions",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )
          PluginGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              val scopes = definition.requiredScopes.ifEmpty { listOf("api.access") }
              scopes.forEach { scopeName ->
                Row(
                  verticalAlignment = Alignment.Top,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF22C55E),
                    modifier = Modifier.size(18.dp).padding(top = 2.dp),
                  )
                  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                      text = plainLanguageScopeReason(scopeName, definition.name),
                      style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                      text = "Scope: $scopeName",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }
          Text(
            text = "Availability: ${definition.availability.label} — ${definition.availability.note}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Spacer(Modifier.height(24.dp))
    }
  }
}

/**
 * Screen 3 — Connect Account
 * Centered dark glass connection experience supporting only real methods for each integration,
 * with explicit permissions, secret visibility toggle, input validation, and honest error/loading states.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectAccountScreen(
  definition: IntegrationDefinition,
  linkedAccounts: List<ConnectedAccount>,
  isConnecting: Boolean,
  onBack: () -> Unit,
  onTestConnection: (ConnectedAccount, (String) -> Unit) -> Unit,
  onDisconnect: (ConnectedAccount) -> Unit,
  onSubmit: (authType: String, accountLabel: String, rawSecret: String, onSuccessLabel: (String) -> Unit) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(enabled = !isConnecting, onBack = onBack)
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val isDark = isDarkSurfaceTheme()

  val methods = remember(definition.id) { allowedConnectionMethods(definition) }
  var activeSecondaryMethod by remember(definition.id) {
    mutableStateOf(
      if (ConnectionMethod.GOOGLE_OAUTH in methods) null else defaultConnectionMethod(definition)
    )
  }
  var httpMethod by remember(definition.id) { mutableStateOf("POST") }
  var endpointUrl by remember(definition.id) { mutableStateOf("") }
  var apiKey by remember(definition.id) { mutableStateOf("") }
  var showApiKey by remember { mutableStateOf(false) }
  var isAuthenticatingGoogle by remember { mutableStateOf(false) }
  var localError by remember(definition.id) { mutableStateOf<String?>(null) }
  var testFeedback by remember(definition.id) { mutableStateOf<String?>(null) }
  var disconnectTarget by remember { mutableStateOf<ConnectedAccount?>(null) }

  Column(
    modifier = modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    TopAppBar(
      colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
      title = {
        Text(
          text = "Connect ${definition.name}",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      },
      navigationIcon = {
        IconButton(
          onClick = { if (!isConnecting && !isAuthenticatingGoogle) onBack() },
          modifier = Modifier.defaultMinSize(48.dp, 48.dp),
        ) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
      },
    )

    Column(
      modifier =
        Modifier
          .widthIn(max = 560.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 24.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      PluginIconTile(definition = definition, size = 76.dp, cornerRadius = 22.dp)

      Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text =
            if (ConnectionMethod.GOOGLE_OAUTH in methods) "Connect your Google Account"
            else "Connect your ${definition.name} Account",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          textAlign = TextAlign.Center,
        )
        Text(
          text = "Allow LWflow to access permitted ${definition.name} capabilities for automated workflows",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }

      // Already connected accounts (manage / test / disconnect)
      if (linkedAccounts.isNotEmpty()) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          linkedAccounts.forEach { acc ->
            PluginGlassCard(modifier = Modifier.fillMaxWidth(), isHighlighted = true) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF22C55E), modifier = Modifier.size(18.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(acc.accountLabel, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  if (acc.maskedSecretHint.isNotBlank()) {
                    Text(acc.maskedSecretHint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                }
                TextButton(
                  onClick = { onTestConnection(acc) { msg -> testFeedback = msg } },
                  modifier = Modifier.defaultMinSize(minHeight = 40.dp),
                ) { Text("Test") }
                IconButton(onClick = { disconnectTarget = acc }, modifier = Modifier.defaultMinSize(40.dp, 40.dp)) {
                  Icon(Icons.Default.LinkOff, contentDescription = "Disconnect", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                }
              }
            }
          }
        }
      }

      testFeedback?.let { msg ->
        Text(text = msg, style = MaterialTheme.typography.bodySmall, color = NeonCyan, textAlign = TextAlign.Center)
      }

      // Permissions Card matching Screen 3
      PluginGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          val scopeList = definition.requiredScopes.ifEmpty { definition.actions.take(3) }
          scopeList.take(4).forEach { scopeItem ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF22C55E), modifier = Modifier.size(18.dp))
              Text(
                text = plainLanguageScopeReason(scopeItem, definition.name),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }

      // Primary Google OAuth button when supported
      if (ConnectionMethod.GOOGLE_OAUTH in methods) {
        PluginPrimaryGradientButton(
          onClick = {
            val activity = context.findIntegrationActivity()
            if (activity == null) {
              localError = "Unable to open Google sign-in from this context."
              return@PluginPrimaryGradientButton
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
                    onSubmit("google_oauth", accountName, result.idToken) {}
                  }
                  is GoogleCredentialResult.Cancelled -> localError = "Google sign-in was cancelled."
                  is GoogleCredentialResult.NoGoogleAccount -> localError = "No Google account found on this device."
                  is GoogleCredentialResult.NetworkError -> localError = result.message
                  is GoogleCredentialResult.Failure -> localError = result.message
                }
              } finally {
                isAuthenticatingGoogle = false
              }
            }
          },
          enabled = !isConnecting && !isAuthenticatingGoogle,
          minHeight = 52.dp,
          modifier = Modifier.fillMaxWidth().testTag("gmail_continue_google_button"),
        ) {
          if (isConnecting || isAuthenticatingGoogle) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
            Spacer(Modifier.width(8.dp))
            Text("Signing in with Google...")
          } else {
            Box(
              modifier = Modifier.size(22.dp).clip(CircleShape).background(Color.White),
              contentAlignment = Alignment.Center,
            ) {
              Text("G", color = Color(0xFF4285F4), fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelMedium)
            }
            Spacer(Modifier.width(10.dp))
            Text("Continue with Google", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
          }
        }

        if (methods.size > 1) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0x337C5CFF))
            Text("or", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0x337C5CFF))
          }
        }
      }

      // Secondary connection methods (API Key / HTTP Endpoint) strictly from allowedConnectionMethods
      methods.filter { it != ConnectionMethod.GOOGLE_OAUTH }.forEach { method ->
        val expanded = activeSecondaryMethod == method
        PluginGlassCard(
          modifier = Modifier.fillMaxWidth().testTag("connect_method_${method.name.lowercase()}"),
          isHighlighted = expanded,
          highlightColor = NeonViolet,
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .clickable {
                    localError = null
                    activeSecondaryMethod = if (expanded && ConnectionMethod.GOOGLE_OAUTH in methods) null else method
                  }
                  .defaultMinSize(minHeight = 40.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              Icon(
                imageVector = if (method == ConnectionMethod.API_KEY) Icons.Default.Key else Icons.Default.Http,
                contentDescription = null,
                tint = if (expanded) NeonVioletBright else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = if (method == ConnectionMethod.API_KEY) "Use API Key" else "Use HTTP Endpoint",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
              )
            }

            if (expanded && method == ConnectionMethod.API_KEY) {
              OutlinedTextField(
                value = apiKey,
                onValueChange = {
                  apiKey = it
                  localError = null
                },
                label = { Text("API Key / Token") },
                placeholder = { Text("Enter ${definition.name} key") },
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
              PluginPrimaryGradientButton(
                onClick = {
                  val clean = apiKey.trim()
                  if (clean.isEmpty()) {
                    localError = "API key is required."
                  } else {
                    onSubmit("api_key", "${definition.name} Key", clean) {}
                  }
                },
                enabled = !isConnecting && apiKey.trim().isNotEmpty(),
                minHeight = 48.dp,
                modifier = Modifier.fillMaxWidth().testTag("confirm_connect_button"),
              ) {
                if (isConnecting) {
                  CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                  Spacer(Modifier.width(8.dp))
                  Text("Connecting...")
                } else {
                  Text("Connect ${definition.name}", fontWeight = FontWeight.SemiBold)
                }
              }
            }

            if (expanded && method == ConnectionMethod.HTTP) {
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("GET", "POST", "PUT", "DELETE").forEach { m ->
                  FilterChip(
                    selected = httpMethod == m,
                    onClick = { httpMethod = m },
                    label = { Text(m) },
                    colors =
                      FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonViolet.copy(alpha = if (isDark) 0.28f else 0.16f),
                        selectedLabelColor = Color.White,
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

              PluginPrimaryGradientButton(
                onClick = {
                  if (!validUrl) {
                    localError = "Enter a valid http:// or https:// endpoint URL."
                  } else {
                    onSubmit("http", "$httpMethod $parsedHost", "$httpMethod $cleanUrl") {}
                  }
                },
                enabled = !isConnecting && validUrl,
                minHeight = 48.dp,
                modifier = Modifier.fillMaxWidth().testTag("confirm_connect_button"),
              ) {
                if (isConnecting) {
                  CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                  Spacer(Modifier.width(8.dp))
                  Text("Connecting...")
                } else {
                  Text("Connect Endpoint", fontWeight = FontWeight.SemiBold)
                }
              }
            }
          }
        }
      }

      localError?.let { err ->
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
        ) {
          Text(
            text = err,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(12.dp),
          )
        }
      }

      Spacer(Modifier.height(4.dp))
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(Icons.Default.Shield, contentDescription = null, tint = Color(0xFF22C55E), modifier = Modifier.size(16.dp))
        Text(
          text = "Your data is secure and encrypted via Android Keystore",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Spacer(Modifier.height(16.dp))
    }
  }

  disconnectTarget?.let { acc ->
    AlertDialog(
      onDismissRequest = { disconnectTarget = null },
      title = { Text("Disconnect ${acc.integrationName}?") },
      text = { Text("Removes '${acc.accountLabel}' and clears its encrypted credential.") },
      confirmButton = {
        Button(
          onClick = {
            onDisconnect(acc)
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

/**
 * Screen 4 — Connection Success
 * Shown ONLY after backend/Vault connection confirms success.
 */
@Composable
fun ConnectionSuccessScreen(
  definition: IntegrationDefinition,
  accountLabel: String,
  onDone: () -> Unit,
  onManageAccount: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onDone)
  Box(
    modifier = modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier.widthIn(max = 520.dp).fillMaxSize().padding(horizontal = 24.dp, vertical = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Spacer(Modifier.weight(0.6f))
      SuccessCheckEmblem(size = 116.dp)
      Spacer(Modifier.height(18.dp))
      Text(
        text = "Connected Successfully!",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(8.dp))
      Text(
        text = "${definition.name} is now connected to LWflow",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(22.dp))

      PluginGlassCard(modifier = Modifier.fillMaxWidth(), isHighlighted = true, highlightColor = Color(0xFF22C55E)) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          PluginIconTile(definition = definition, size = 48.dp, cornerRadius = 14.dp)
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(definition.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            PluginConnectionStatusDot(
              isConnected = true,
              isInstalled = true,
              labelOverride = if (accountLabel.isNotBlank()) "Connected • $accountLabel" else "Connected",
            )
          }
          Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF22C55E)))
        }
      }

      Spacer(Modifier.weight(1f))

      PluginPrimaryGradientButton(
        onClick = onDone,
        minHeight = 52.dp,
        modifier = Modifier.fillMaxWidth().testTag("connection_success_done_button"),
      ) {
        Text("Done", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
      }
      Spacer(Modifier.height(10.dp))
      PluginGlassOutlinedButton(
        onClick = onManageAccount,
        minHeight = 50.dp,
        modifier = Modifier.fillMaxWidth().testTag("connection_success_manage_button"),
      ) {
        Text("Manage Account", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
      }
      Spacer(Modifier.height(12.dp))
    }
  }
}

@Composable
fun PluginLogsDialog(
  pluginName: String,
  logs: List<String>,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("$pluginName Logs", fontWeight = FontWeight.Bold) },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (logs.isEmpty()) {
          Text(
            text = "No recent events recorded for $pluginName yet.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          logs.forEach { entry ->
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = GlassPanelElevatedDark.copy(alpha = 0.7f),
            ) {
              Text(
                text = entry,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.fillMaxWidth().padding(10.dp),
              )
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    },
  )
}





