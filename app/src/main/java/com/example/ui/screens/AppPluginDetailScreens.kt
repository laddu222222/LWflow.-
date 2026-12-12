package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Http
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.auth.data.GoogleSignInManager
import com.example.auth.domain.model.GoogleCredentialResult
import com.example.domain.engine.PluginCapabilityRegistry
import com.example.domain.engine.PluginChatPermissionMode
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
 * Clean dark-mode AI chat plugin showcase: floating back & settings controls, app icon + title,
 * luminous gradient hero containing tappable @plugin starter prompt cards, expandable description,
 * connected app row, structured Information table, disclosure text, and sticky bottom pill CTA.
 */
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
  onAddActionToWorkflow: (actionName: String, actionId: String) -> Unit = { _, _ -> },
  onTryInChat: (initialPrompt: String) -> Unit = {},
  onTestConnection: (ConnectedAccount, (Boolean, String) -> Unit) -> Unit = { _, _ -> },
  onDisconnectAccount: (ConnectedAccount) -> Unit = {},
  onGrantMissingScopes: (ConnectedAccount, List<String>) -> Unit = { _, _ -> },
  onUninstall: () -> Unit = {},
  onViewLogs: () -> Unit = {},
  permissionMode: PluginChatPermissionMode = PluginChatPermissionMode.ASK_WRITES,
  onChangePermissionMode: (PluginChatPermissionMode) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  var showSettingsScreen by rememberSaveable(definition.id) { mutableStateOf(false) }

  if (showSettingsScreen) {
    PluginSettingsScreen(
      definition = definition,
      linkedAccounts = linkedAccounts,
      isInstalled = isInstalled,
      onBack = { showSettingsScreen = false },
      onConnectAccount = onOpenConnect,
      onTestConnection = onTestConnection,
      onDisconnectAccount = onDisconnectAccount,
      onGrantMissingScopes = onGrantMissingScopes,
      onUninstall = onUninstall,
      onViewLogs = onViewLogs,
      onTryActionInChat = { prompt ->
        showSettingsScreen = false
        onTryInChat(prompt)
      },
      permissionMode = permissionMode,
      onChangePermissionMode = onChangePermissionMode,
      modifier = modifier,
    )
    return
  }

  BackHandler(onBack = onBack)
  val context = LocalContext.current
  val isDark = isDarkSurfaceTheme()
  val bgColor = if (isDark) Color(0xFF0A0B0F) else MaterialTheme.colorScheme.background
  val subtleColor = if (isDark) Color(0xFF9CA3AF) else MaterialTheme.colorScheme.onSurfaceVariant
  val linkColor = if (isDark) Color(0xFF7CC4FA) else MaterialTheme.colorScheme.primary
  val isConnected = linkedAccounts.isNotEmpty()
  val handle = remember(definition.id) { PluginDetailShowcaseCatalog.mentionHandle(definition) }
  val prompts = remember(definition.id) { PluginDetailShowcaseCatalog.starterPromptsFor(definition) }
  val heroBrush = remember(definition.id) { PluginDetailShowcaseCatalog.showcaseGradientFor(definition.id) }
  val meta = remember(definition.id) { PluginDetailShowcaseCatalog.websiteMetadataFor(definition) }
  val capability = remember(definition.id) { PluginCapabilityRegistry.getCapability(definition.id) }
  val capabilitySummary = remember(capability) {
    val actions = capability?.actions.orEmpty()
    val hasRead = actions.any { it.isReadOnly }
    val hasWrite = actions.any { !it.isReadOnly }
    when {
      hasRead && hasWrite -> "Interactive and Write"
      hasRead -> "Read & Summarize"
      hasWrite -> "Write actions"
      else -> "Interactive"
    }
  }
  val fullDescription = remember(definition.id) {
    val hint = definition.docsHint.trim()
    if (hint.isNotBlank() && !definition.summary.contains(hint, ignoreCase = true)) {
      "${definition.summary.trimEnd('.')}. $hint"
    } else {
      definition.summary
    }
  }
  var descriptionExpanded by rememberSaveable(definition.id) { mutableStateOf(false) }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(bgColor)
      .testTag("plugin_detail_screen"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(top = 74.dp, bottom = 112.dp, start = 20.dp, end = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(
        modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(22.dp),
      ) {
        // App icon, display name, publisher
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (isDark) Color(0xFF14151B) else MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(
              width = 0.8.dp,
              color = if (isDark) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.outlineVariant,
            ),
          ) {
            Box(modifier = Modifier.padding(4.dp)) {
              PluginIconTile(definition = definition, size = 56.dp, cornerRadius = 14.dp)
            }
          }
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = definition.name,
              style = MaterialTheme.typography.headlineMedium.copy(fontSize = 30.sp, letterSpacing = (-0.5).sp),
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "By LWflow",
              style = MaterialTheme.typography.bodyMedium,
              color = subtleColor,
            )
          }
        }

        // Hero gradient prompt showcase card containing 3 tappable @plugin prompt suggestions
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(heroBrush)
            .padding(14.dp)
            .testTag("plugin_detail_prompt_showcase"),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            prompts.forEachIndexed { idx, prompt ->
              val bodyText = prompt.removePrefix(handle)
              Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White.copy(alpha = 0.68f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(18.dp))
                  .clickable {
                    when {
                      isConnected -> onTryInChat(prompt)
                      isInstalled -> onOpenConnect()
                      else -> onInstall()
                    }
                  }
                  .testTag("plugin_detail_prompt_card_$idx"),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Text(
                    text = buildAnnotatedString {
                      withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color(0xFF0B1220))) {
                        append(handle)
                      }
                      withStyle(SpanStyle(fontWeight = FontWeight.Normal, color = Color(0xFF111827))) {
                        append(bodyText)
                      }
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                    modifier = Modifier.weight(1f),
                  )
                  Surface(
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 2.dp,
                    modifier = Modifier.size(34.dp),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Try prompt in AI Chat",
                        tint = Color(0xFF0F172A),
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }
                }
              }
            }
          }
        }

        // Expandable plugin description
        Column(
          modifier = Modifier.fillMaxWidth().animateContentSize(),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = fullDescription,
            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 23.sp),
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
            maxLines = if (descriptionExpanded) Int.MAX_VALUE else 3,
            overflow = TextOverflow.Ellipsis,
          )
          if (fullDescription.length > 110) {
            Text(
              text = if (descriptionExpanded) "Less" else "More",
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Medium,
              color = linkColor,
              modifier = Modifier
                .defaultMinSize(minHeight = 32.dp)
                .clickable { descriptionExpanded = !descriptionExpanded }
                .padding(vertical = 4.dp),
            )
          }
        }

        // Apps / Account status section
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(
            text = "Apps",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .defaultMinSize(minHeight = 56.dp)
              .clip(RoundedCornerShape(14.dp))
              .clickable {
                if (isInstalled || isConnected) {
                  showSettingsScreen = true
                } else {
                  onOpenConnect()
                }
              }
              .padding(vertical = 6.dp)
              .testTag("plugin_detail_app_row"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            PluginIconTile(definition = definition, size = 40.dp, cornerRadius = 11.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = definition.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = when {
                  isConnected -> linkedAccounts.first().accountLabel.ifBlank { "Connected" }
                  isInstalled -> "Installed • Tap to manage or connect"
                  else -> "Available for AI Chat"
                },
                style = MaterialTheme.typography.bodySmall,
                color = subtleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          PluginGroupDivider()
        }

        // Structured Information table matching reference screenshot
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = "Information",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 8.dp),
          )
          PluginDetailMetaRow(label = "Capabilities", value = capabilitySummary, subtleColor = subtleColor)
          PluginGroupDivider()
          PluginDetailMetaRow(label = "Developer", value = "LWflow", subtleColor = subtleColor)
          PluginGroupDivider()
          PluginDetailMetaRow(
            label = "Website",
            value = meta.websiteLabel,
            subtleColor = subtleColor,
            valueColor = if (meta.websiteUrl != null) linkColor else MaterialTheme.colorScheme.onSurface,
            onClick = meta.websiteUrl?.let { url -> { openSafePluginUrl(context, url) } },
          )
          PluginGroupDivider()
          PluginDetailMetaRow(
            label = "Auth",
            value = PluginDetailShowcaseCatalog.readableAuthType(definition.authType),
            subtleColor = subtleColor,
          )
          PluginGroupDivider()
          PluginDetailMetaRow(
            label = "Actions",
            value = "${capability?.actions?.size ?: definition.actions.size} in AI Chat",
            subtleColor = subtleColor,
            valueColor = if (isInstalled || isConnected) linkColor else MaterialTheme.colorScheme.onSurface,
            onClick = if (isInstalled || isConnected) ({ showSettingsScreen = true }) else null,
          )
          if (meta.privacyLabel != null) {
            PluginGroupDivider()
            PluginDetailMetaRow(
              label = "Privacy Policy",
              value = meta.privacyLabel,
              subtleColor = subtleColor,
              valueColor = if (meta.privacyUrl != null) linkColor else subtleColor,
              onClick = meta.privacyUrl?.let { url -> { openSafePluginUrl(context, url) } },
            )
          }
          if (meta.termsLabel != null) {
            PluginGroupDivider()
            PluginDetailMetaRow(
              label = "Terms of Service",
              value = meta.termsLabel,
              subtleColor = subtleColor,
              valueColor = if (meta.termsUrl != null) linkColor else subtleColor,
              onClick = meta.termsUrl?.let { url -> { openSafePluginUrl(context, url) } },
            )
          }
        }

        // Concise privacy & usage disclosure footer
        Text(
          text = "This plugin connects ${definition.name} directly inside LWflow AI Chat. When you ask about ${definition.name} or mention $handle, LWflow sends only relevant request context using your encrypted Android Keystore credential. Write actions stay under your control, and you can manage permissions or disconnect anytime from plugin settings.",
          style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
          color = subtleColor,
          modifier = Modifier.padding(top = 6.dp),
        )
      }
    }

    // Floating top bar: Back circle + centered plugin title + Settings gear circle
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .align(Alignment.TopCenter)
        .background(
          Brush.verticalGradient(
            colors = listOf(bgColor.copy(alpha = 0.96f), bgColor.copy(alpha = 0.72f), Color.Transparent),
          )
        )
        .statusBarsPadding()
        .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
      FloatingPluginCircleButton(
        icon = Icons.AutoMirrored.Filled.ArrowBack,
        contentDescription = "Back",
        onClick = onBack,
        modifier = Modifier.align(Alignment.CenterStart).testTag("plugin_detail_back_button"),
      )
      Text(
        text = definition.name,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.align(Alignment.Center).padding(horizontal = 60.dp),
      )
      if (isInstalled || isConnected) {
        FloatingPluginCircleButton(
          icon = Icons.Outlined.Settings,
          contentDescription = "Plugin settings",
          onClick = { showSettingsScreen = true },
          modifier = Modifier.align(Alignment.CenterEnd).testTag("plugin_detail_settings_button"),
        )
      }
    }

    // Sticky bottom fade scrim + full-width pill CTA ("Install" / "Connect" / "Try in chat")
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .align(Alignment.BottomCenter)
        .background(
          Brush.verticalGradient(
            colors = listOf(Color.Transparent, bgColor.copy(alpha = 0.88f), bgColor),
          )
        )
        .navigationBarsPadding()
        .padding(horizontal = 20.dp, vertical = 14.dp),
      contentAlignment = Alignment.Center,
    ) {
      val (ctaLabel, ctaTag, ctaAction) = when {
        !isInstalled && !isConnected -> Triple(
          if (isInstalling) "Installing..." else "Install",
          "plugin_detail_install_button",
          onInstall,
        )
        !isConnected -> Triple(
          "Connect",
          "plugin_detail_connect_button",
          onOpenConnect,
        )
        else -> Triple(
          "Try in chat",
          "plugin_detail_try_in_chat_button",
          { onTryInChat("") },
        )
      }
      Button(
        onClick = ctaAction,
        enabled = !isInstalling,
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = if (isDark) Color.White else MaterialTheme.colorScheme.primary,
          contentColor = if (isDark) Color(0xFF0A0B0F) else MaterialTheme.colorScheme.onPrimary,
          disabledContainerColor = if (isDark) Color.White.copy(alpha = 0.6f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
          disabledContentColor = if (isDark) Color(0xFF0A0B0F) else MaterialTheme.colorScheme.onPrimary,
        ),
        modifier = Modifier
          .widthIn(max = 680.dp)
          .fillMaxWidth()
          .height(54.dp)
          .testTag(ctaTag),
      ) {
        if (isInstalling) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = if (isDark) Color(0xFF0A0B0F) else MaterialTheme.colorScheme.onPrimary,
          )
          Spacer(Modifier.width(10.dp))
        }
        Text(
          text = ctaLabel,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }
}

@Composable
private fun PluginDetailMetaRow(
  label: String,
  value: String,
  subtleColor: Color,
  valueColor: Color = MaterialTheme.colorScheme.onSurface,
  onClick: (() -> Unit)? = null,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .defaultMinSize(minHeight = 48.dp)
      .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
      .padding(vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = subtleColor,
      modifier = Modifier.weight(0.44f),
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium,
      color = valueColor,
      fontWeight = FontWeight.Normal,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(0.56f),
    )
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
  onTryInChat: (() -> Unit)? = null,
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

      Button(
        onClick = { onTryInChat?.invoke() ?: onDone() },
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = if (isDarkSurfaceTheme()) Color.White else MaterialTheme.colorScheme.primary,
          contentColor = if (isDarkSurfaceTheme()) Color(0xFF0A0B0F) else MaterialTheme.colorScheme.onPrimary,
        ),
        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("connection_success_done_button"),
      ) {
        Text(
          text = if (onTryInChat != null) "Try in chat" else "Done",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )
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





