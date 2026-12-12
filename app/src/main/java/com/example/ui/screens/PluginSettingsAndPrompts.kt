package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.PluginCapabilityRegistry
import com.example.domain.engine.PluginChatPermissionMode
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.IntegrationDefinition
import com.example.domain.model.RegisteredPluginActionSpec
import com.example.ui.components.isDarkSurfaceTheme
import java.text.SimpleDateFormat
import java.util.Locale

internal data class PluginWebsiteMetadata(
  val websiteLabel: String,
  val websiteUrl: String?,
  val privacyLabel: String?,
  val privacyUrl: String?,
  val termsLabel: String?,
  val termsUrl: String?,
)

internal object PluginDetailShowcaseCatalog {
  fun mentionHandle(definition: IntegrationDefinition): String =
    "@" + definition.name.replace(Regex("\\s+"), "")

  fun starterPromptsFor(definition: IntegrationDefinition): List<String> {
    val handle = mentionHandle(definition)
    return when (definition.id.lowercase(Locale.US)) {
      "github" -> listOf(
        "$handle Explain this repo's architecture using files and docs: components, request flow, and authentication handling",
        "$handle Summarize this pull request like a senior reviewer: what changed, risks, and missing tests",
        "$handle Turn the latest commits and open issues into a crisp update: shipped work, blockers, and next steps",
      )
      "gmail" -> listOf(
        "$handle Read my latest emails and summarize the most urgent action items and deadlines",
        "$handle Find recent client updates and rewrite a clear, professional reply ready to review",
        "$handle Check unread receipts or invoices and organize key totals and dates into a clean list",
      )
      "slack" -> listOf(
        "$handle List my channels and summarize the latest highlights and decisions that need my input",
        "$handle Rewrite my rough project notes into a concise standup update ready for #general",
        "$handle Draft a polite follow-up announcement covering launch timing and next owners",
      )
      "google_workspace", "google_sheets", "google_drive" -> listOf(
        "$handle Read my recent sheet rows and summarize trends, anomalies, and top takeaways",
        "$handle Inspect Drive files for this project and outline the latest versions in one brief",
        "$handle Rewrite these status notes into structured table rows ready to append",
      )
      "notion" -> listOf(
        "$handle Query my workspace database and highlight overdue or high-priority tasks",
        "$handle Summarize recent meeting notes into key decisions, owners, and follow-up dates",
        "$handle Rewrite these rough bullet points into a polished Notion spec page",
      )
      "youtube" -> listOf(
        "$handle Check my recent videos and summarize performance takeaways and audience hooks",
        "$handle Rewrite my video title and description to be sharper, clearer, and easier to scan",
        "$handle Turn my latest video topic into a short pinned comment to spark replies",
      )
      "stripe" -> listOf(
        "$handle Check recent invoices and summarize paid, open, and overdue balances",
        "$handle List recent customers and highlight notable activity for a quick briefing",
        "$handle Draft a friendly payment reminder email based on the latest invoice details",
      )
      "discord" -> listOf(
        "$handle Rewrite my patch notes into a crisp, community-friendly Discord update",
        "$handle Summarize the channel announcement points into bullets with clear next steps",
        "$handle Draft a welcome message explaining rules, roles, and where to ask questions",
      )
      "telegram" -> listOf(
        "$handle Rewrite this alert into a short, readable Telegram message with key facts first",
        "$handle Draft a quick daily briefing ready to broadcast to my chat",
        "$handle Polish this reply so it stays clear, concise, and helpful",
      )
      else -> {
        val actions = definition.actions.take(3)
        val firstAction = actions.getOrNull(0)?.lowercase(Locale.US) ?: "check recent activity"
        val secondAction = actions.getOrNull(1)?.lowercase(Locale.US) ?: "summarize key details"
        listOf(
          "$handle Help me $firstAction and summarize the most important updates clearly",
          "$handle Pull key info to $secondAction, highlight priorities, and flag anything missing",
          "$handle Rewrite and polish a concise message or update tailored for ${definition.name}",
        )
      }
    }
  }

  fun websiteMetadataFor(definition: IntegrationDefinition): PluginWebsiteMetadata =
    when (definition.id.lowercase(Locale.US)) {
      "github" -> PluginWebsiteMetadata(
        websiteLabel = "github.com",
        websiteUrl = "https://github.com",
        privacyLabel = "docs.github.com",
        privacyUrl = "https://docs.github.com/site-policy/privacy-policies/github-general-privacy-statement",
        termsLabel = "docs.github.com",
        termsUrl = "https://docs.github.com/site-policy/github-terms/github-terms-of-service",
      )
      "gmail", "google_workspace", "google_sheets", "google_drive", "google_calendar", "youtube" -> PluginWebsiteMetadata(
        websiteLabel = if (definition.id == "youtube") "youtube.com" else "workspace.google.com",
        websiteUrl = if (definition.id == "youtube") "https://www.youtube.com" else "https://workspace.google.com",
        privacyLabel = "policies.google.com",
        privacyUrl = "https://policies.google.com/privacy",
        termsLabel = "policies.google.com",
        termsUrl = "https://policies.google.com/terms",
      )
      "slack" -> PluginWebsiteMetadata(
        websiteLabel = "slack.com",
        websiteUrl = "https://slack.com",
        privacyLabel = "slack.com/privacy",
        privacyUrl = "https://slack.com/trust/privacy/privacy-policy",
        termsLabel = "slack.com/terms",
        termsUrl = "https://slack.com/terms-of-service",
      )
      "notion" -> PluginWebsiteMetadata(
        websiteLabel = "notion.so",
        websiteUrl = "https://www.notion.so",
        privacyLabel = "notion.so/privacy",
        privacyUrl = "https://www.notion.so/Privacy-Policy-3468d120cf614d4c9014c09f6adc9091",
        termsLabel = "notion.so/terms",
        termsUrl = "https://www.notion.so/Terms-and-Privacy-28ffdd083dc3473e9c2da6ec011b58ac",
      )
      "discord" -> PluginWebsiteMetadata(
        websiteLabel = "discord.com",
        websiteUrl = "https://discord.com",
        privacyLabel = "discord.com/privacy",
        privacyUrl = "https://discord.com/privacy",
        termsLabel = "discord.com/terms",
        termsUrl = "https://discord.com/terms",
      )
      "telegram" -> PluginWebsiteMetadata(
        websiteLabel = "telegram.org",
        websiteUrl = "https://telegram.org",
        privacyLabel = "telegram.org/privacy",
        privacyUrl = "https://telegram.org/privacy",
        termsLabel = "telegram.org/tos",
        termsUrl = "https://telegram.org/tos",
      )
      "stripe" -> PluginWebsiteMetadata(
        websiteLabel = "stripe.com",
        websiteUrl = "https://stripe.com",
        privacyLabel = "stripe.com/privacy",
        privacyUrl = "https://stripe.com/privacy",
        termsLabel = "stripe.com/legal",
        termsUrl = "https://stripe.com/legal/ssa",
      )
      else -> {
        val domain = "${definition.id.replace("_", "")}.com"
        PluginWebsiteMetadata(
          websiteLabel = domain,
          websiteUrl = null,
          privacyLabel = "Provider privacy policy",
          privacyUrl = null,
          termsLabel = "Provider terms",
          termsUrl = null,
        )
      }
    }

  fun showcaseGradientFor(pluginId: String): Brush =
    when (pluginId.lowercase(Locale.US)) {
      "gmail", "youtube" -> Brush.linearGradient(
        colors = listOf(Color(0xFFA7D8F5), Color(0xFFCDE6F7), Color(0xFFB5E0CD)),
        start = Offset.Zero,
        end = Offset(700f, 1100f),
      )
      "slack", "discord", "notion" -> Brush.linearGradient(
        colors = listOf(Color(0xFFB2D4F8), Color(0xFFC5DFF8), Color(0xFFA9DFCA)),
        start = Offset.Zero,
        end = Offset(700f, 1100f),
      )
      else -> Brush.linearGradient(
        colors = listOf(Color(0xFF9AD9F5), Color(0xFF8CD3EA), Color(0xFFA5D9BC)),
        start = Offset.Zero,
        end = Offset(700f, 1100f),
      )
    }

  fun readableAuthType(raw: String): String =
    when (raw.trim().lowercase(Locale.US)) {
      "oauth", "oauth2", "google_oauth" -> "OAuth 2.0"
      "bearer", "bearer_token" -> "Bearer Token"
      "api_key", "apikey" -> "API Key"
      "bot_token" -> "Bot Token"
      "webhook" -> "Webhook URL"
      else -> raw.replace("_", " ").replaceFirstChar { it.uppercase() }.ifBlank { "Token" }
    }
}

internal fun openSafePluginUrl(context: Context, rawUrl: String?) {
  val url = rawUrl?.trim().orEmpty()
  if (!url.startsWith("https://")) return
  runCatching {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
  }
}

@Composable
internal fun FloatingPluginCircleButton(
  icon: ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isDark = isDarkSurfaceTheme()
  Box(
    modifier = modifier
      .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
      .clip(CircleShape)
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = CircleShape,
      color = if (isDark) Color(0xE0212229) else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
      border = BorderStroke(
        width = 0.8.dp,
        color = if (isDark) Color.White.copy(alpha = 0.12f) else MaterialTheme.colorScheme.outlineVariant,
      ),
      modifier = Modifier.size(42.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = icon,
          contentDescription = contentDescription,
          tint = if (isDark) Color.White else MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}

@Composable
internal fun GroupedPluginSurface(
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val isDark = isDarkSurfaceTheme()
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = if (isDark) Color(0xFF181920) else MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(
      width = 0.75.dp,
      color = if (isDark) Color.White.copy(alpha = 0.08f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
    ),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      content()
    }
  }
}

@Composable
internal fun PluginGroupDivider() {
  val isDark = isDarkSurfaceTheme()
  HorizontalDivider(
    thickness = 0.65.dp,
    color = if (isDark) Color.White.copy(alpha = 0.08f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
  )
}

@Composable
internal fun PluginAccountIdenticon(
  seed: String,
  size: Dp = 36.dp,
  modifier: Modifier = Modifier,
) {
  val hash = remember(seed) { seed.lowercase(Locale.US).hashCode() }
  val palette = remember {
    listOf(
      Color(0xFFE07A90),
      Color(0xFF60A5FA),
      Color(0xFF34D399),
      Color(0xFFA78BFA),
      Color(0xFFF59E0B),
      Color(0xFF38BDF8),
    )
  }
  val fg = palette[(hash and 0x7FFFFFFF) % palette.size]
  val bg = Color(0xFFF3F4F6)
  Canvas(
    modifier = modifier
      .size(size)
      .clip(CircleShape)
      .background(bg),
  ) {
    val cells = 5
    val pad = this.size.width * 0.14f
    val cellSize = (this.size.width - pad * 2f) / cells
    for (row in 0 until cells) {
      for (col in 0..2) {
        val bitIndex = (row * 3 + col) % 30
        val filled = ((hash ushr bitIndex) and 1) == 1 || (row == 2 && col == 2)
        if (filled) {
          drawRect(
            color = fg,
            topLeft = Offset(pad + col * cellSize, pad + row * cellSize),
            size = Size(cellSize + 0.6f, cellSize + 0.6f),
          )
          val mirrorCol = cells - 1 - col
          if (mirrorCol != col) {
            drawRect(
              color = fg,
              topLeft = Offset(pad + mirrorCol * cellSize, pad + row * cellSize),
              size = Size(cellSize + 0.6f, cellSize + 0.6f),
            )
          }
        }
      }
    }
  }
}

/**
 * Clean dark-mode plugin settings & capabilities screen modeled after modern AI chat plugin managers:
 * - Floating circular back button
 * - Plugin header summary card with overflow menu
 * - Connected accounts group with identicon avatars & "+ Connect another account"
 * - Permissions pill selector sheet
 * - Grouped Read actions & Write actions lists opening an Action Detail sheet with "Try in chat"
 * - Information metadata card (Connected on, Developer, Website, Privacy Policy)
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PluginSettingsScreen(
  definition: IntegrationDefinition,
  linkedAccounts: List<ConnectedAccount>,
  isInstalled: Boolean,
  onBack: () -> Unit,
  onConnectAccount: () -> Unit,
  onTestConnection: (ConnectedAccount, (Boolean, String) -> Unit) -> Unit,
  onDisconnectAccount: (ConnectedAccount) -> Unit,
  onGrantMissingScopes: (ConnectedAccount, List<String>) -> Unit,
  onUninstall: () -> Unit,
  onViewLogs: () -> Unit,
  onTryActionInChat: (prompt: String) -> Unit,
  permissionMode: PluginChatPermissionMode = PluginChatPermissionMode.ASK_WRITES,
  onChangePermissionMode: (PluginChatPermissionMode) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)
  val context = LocalContext.current
  val isDark = isDarkSurfaceTheme()
  val bgColor = if (isDark) Color(0xFF0A0B0F) else MaterialTheme.colorScheme.background
  val subtleLabelColor = if (isDark) Color(0xFF9CA3AF) else MaterialTheme.colorScheme.onSurfaceVariant
  val linkAccentColor = if (isDark) Color(0xFF7CC4FA) else MaterialTheme.colorScheme.primary

  val capability = remember(definition.id) { PluginCapabilityRegistry.getCapability(definition.id) }
  val allActions = capability?.actions.orEmpty()
  val readActions = remember(allActions) { allActions.filter { it.isReadOnly } }
  val writeActions = remember(allActions) { allActions.filter { !it.isReadOnly } }
  val meta = remember(definition.id) { PluginDetailShowcaseCatalog.websiteMetadataFor(definition) }

  var selectedPermissionMode by rememberSaveable(definition.id, permissionMode) { mutableStateOf(permissionMode) }
  var showPermissionsSheet by remember { mutableStateOf(false) }
  var selectedAction by remember { mutableStateOf<RegisteredPluginActionSpec?>(null) }
  var showHeaderMenu by remember { mutableStateOf(false) }
  var openAccountMenuId by remember { mutableStateOf<String?>(null) }
  var statusFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

  val primaryAccount = linkedAccounts.firstOrNull()
  val connectedOnLabel = remember(primaryAccount) {
    val ts = primaryAccount?.createdAt ?: primaryAccount?.updatedAt
    if (ts != null) {
      SimpleDateFormat("MMMM dd, yyyy", Locale.US).format(ts.toDate())
    } else if (primaryAccount != null) {
      "Connected"
    } else {
      "Not connected"
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(bgColor)
      .testTag("plugin_settings_screen"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(top = 68.dp, bottom = 36.dp, start = 16.dp, end = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(
        modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(22.dp),
      ) {
        // Header plugin summary card
        GroupedPluginSurface {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            PluginIconTile(definition = definition, size = 48.dp, cornerRadius = 12.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Text(
                text = definition.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = definition.summary,
                style = MaterialTheme.typography.bodySmall,
                color = subtleLabelColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Box {
              IconButton(
                onClick = { showHeaderMenu = true },
                modifier = Modifier.defaultMinSize(48.dp, 48.dp).testTag("plugin_settings_header_menu"),
              ) {
                Icon(Icons.Default.MoreVert, contentDescription = "More plugin options", tint = subtleLabelColor)
              }
              DropdownMenu(expanded = showHeaderMenu, onDismissRequest = { showHeaderMenu = false }) {
                DropdownMenuItem(
                  text = { Text(if (linkedAccounts.isEmpty()) "Connect account" else "Reconnect account") },
                  onClick = {
                    showHeaderMenu = false
                    onConnectAccount()
                  },
                )
                DropdownMenuItem(
                  text = { Text("View activity logs") },
                  onClick = {
                    showHeaderMenu = false
                    onViewLogs()
                  },
                )
                if (isInstalled || linkedAccounts.isNotEmpty()) {
                  DropdownMenuItem(
                    text = { Text("Uninstall plugin", color = MaterialTheme.colorScheme.error) },
                    onClick = {
                      showHeaderMenu = false
                      onUninstall()
                      onBack()
                    },
                  )
                }
              }
            }
          }
        }

        statusFeedback?.let { (ok, message) ->
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (ok) Color(0xFF14532D).copy(alpha = 0.45f) else Color(0xFF7F1D1D).copy(alpha = 0.45f),
            border = BorderStroke(1.dp, if (ok) Color(0xFF22C55E).copy(alpha = 0.5f) else Color(0xFFEF4444).copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = message,
              style = MaterialTheme.typography.bodySmall,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            )
          }
        }

        // Connected accounts group
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Connected accounts",
            style = MaterialTheme.typography.titleSmall,
            color = subtleLabelColor,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 12.dp),
          )
          GroupedPluginSurface {
            if (linkedAccounts.isEmpty()) {
              Text(
                text = "No account connected yet",
                style = MaterialTheme.typography.bodyMedium,
                color = subtleLabelColor,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
              )
            } else {
              linkedAccounts.forEachIndexed { index, account ->
                if (index > 0) PluginGroupDivider()
                val label = account.accountLabel.ifBlank { account.integrationName.ifBlank { definition.name } }
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 64.dp)
                    .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                  PluginAccountIdenticon(seed = label, size = 36.dp)
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                      text = label,
                      style = MaterialTheme.typography.bodyLarge,
                      fontWeight = FontWeight.Medium,
                      color = MaterialTheme.colorScheme.onSurface,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = if (index == 0) "Primary" else PluginDetailShowcaseCatalog.readableAuthType(account.authType),
                      style = MaterialTheme.typography.bodySmall,
                      color = subtleLabelColor,
                    )
                  }
                  Box {
                    IconButton(
                      onClick = { openAccountMenuId = account.connectionId },
                      modifier = Modifier.defaultMinSize(48.dp, 48.dp),
                    ) {
                      Icon(Icons.Default.MoreVert, contentDescription = "Account actions", tint = subtleLabelColor)
                    }
                    DropdownMenu(
                      expanded = openAccountMenuId == account.connectionId,
                      onDismissRequest = { openAccountMenuId = null },
                    ) {
                      DropdownMenuItem(
                        text = { Text("Test connection") },
                        onClick = {
                          openAccountMenuId = null
                          onTestConnection(account) { ok, msg -> statusFeedback = ok to msg }
                        },
                      )
                      DropdownMenuItem(
                        text = { Text("Reconnect") },
                        onClick = {
                          openAccountMenuId = null
                          onConnectAccount()
                        },
                      )
                      DropdownMenuItem(
                        text = { Text("Disconnect", color = MaterialTheme.colorScheme.error) },
                        onClick = {
                          openAccountMenuId = null
                          onDisconnectAccount(account)
                        },
                      )
                    }
                  }
                }
              }
            }
            PluginGroupDivider()
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 54.dp)
                .clickable(onClick = onConnectAccount)
                .padding(horizontal = 18.dp, vertical = 14.dp)
                .testTag("plugin_settings_connect_another"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
              Icon(Icons.Default.Add, contentDescription = null, tint = subtleLabelColor, modifier = Modifier.size(22.dp))
              Text(
                text = if (linkedAccounts.isEmpty()) "Connect account" else "Connect another account",
                style = MaterialTheme.typography.bodyLarge,
                color = linkAccentColor,
                fontWeight = FontWeight.Medium,
              )
            }
          }
        }

        // Permissions row pill
        GroupedPluginSurface {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .defaultMinSize(minHeight = 56.dp)
              .clickable { showPermissionsSheet = true }
              .padding(horizontal = 18.dp, vertical = 14.dp)
              .testTag("plugin_settings_permissions_row"),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Permissions",
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.weight(1f),
            )
            Text(
              text = selectedPermissionMode.label,
              style = MaterialTheme.typography.bodyMedium,
              color = subtleLabelColor,
            )
            Spacer(Modifier.width(4.dp))
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = null,
              tint = subtleLabelColor,
              modifier = Modifier.size(20.dp),
            )
          }
        }

        // Read actions section
        if (readActions.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "Read actions",
              style = MaterialTheme.typography.titleSmall,
              color = subtleLabelColor,
              fontWeight = FontWeight.Medium,
              modifier = Modifier.padding(horizontal = 12.dp),
            )
            GroupedPluginSurface {
              readActions.forEachIndexed { idx, action ->
                if (idx > 0) PluginGroupDivider()
                PluginActionChevronRow(
                  title = action.actionName,
                  chevronTint = subtleLabelColor,
                  onClick = { selectedAction = action },
                )
              }
            }
          }
        }

        // Write actions section
        if (writeActions.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "Write actions",
              style = MaterialTheme.typography.titleSmall,
              color = subtleLabelColor,
              fontWeight = FontWeight.Medium,
              modifier = Modifier.padding(horizontal = 12.dp),
            )
            GroupedPluginSurface {
              writeActions.forEachIndexed { idx, action ->
                if (idx > 0) PluginGroupDivider()
                PluginActionChevronRow(
                  title = action.actionName,
                  chevronTint = subtleLabelColor,
                  onClick = { selectedAction = action },
                )
              }
            }
          }
        }

        // Information section
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Information",
            style = MaterialTheme.typography.titleSmall,
            color = subtleLabelColor,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 12.dp),
          )
          GroupedPluginSurface {
            PluginInfoValueRow(label = "Connected on", value = connectedOnLabel, valueColor = subtleLabelColor)
            PluginGroupDivider()
            PluginInfoValueRow(label = "Developer", value = "LWflow", valueColor = subtleLabelColor)
            if (meta.websiteUrl != null) {
              PluginGroupDivider()
              PluginInfoExternalRow(
                label = "Website",
                iconTint = subtleLabelColor,
                onClick = { openSafePluginUrl(context, meta.websiteUrl) },
              )
            }
            if (meta.privacyUrl != null) {
              PluginGroupDivider()
              PluginInfoExternalRow(
                label = "Privacy Policy",
                iconTint = subtleLabelColor,
                onClick = { openSafePluginUrl(context, meta.privacyUrl) },
              )
            }
          }
        }
      }
    }

    // Top scrim + floating circular Back button matching screenshot layout
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.verticalGradient(
            colors = listOf(bgColor.copy(alpha = 0.94f), bgColor.copy(alpha = 0.65f), Color.Transparent),
          )
        )
        .statusBarsPadding()
        .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
      FloatingPluginCircleButton(
        icon = Icons.AutoMirrored.Filled.ArrowBack,
        contentDescription = "Back to plugin overview",
        onClick = onBack,
        modifier = Modifier.align(Alignment.CenterStart).testTag("plugin_settings_back_button"),
      )
    }
  }

  // Permissions ModalBottomSheet
  if (showPermissionsSheet) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { showPermissionsSheet = false },
      sheetState = sheetState,
      contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
      containerColor = if (isDark) Color(0xFF15161C) else MaterialTheme.colorScheme.surface,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Icon(Icons.Default.Shield, contentDescription = null, tint = linkAccentColor)
          Text("AI Chat Permissions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        GroupedPluginSurface {
          PluginChatPermissionMode.entries.forEachIndexed { idx, mode ->
            if (idx > 0) PluginGroupDivider()
            val selectMode = {
              selectedPermissionMode = mode
              onChangePermissionMode(mode)
            }
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = selectMode)
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              RadioButton(selected = selectedPermissionMode == mode, onClick = selectMode)
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(mode.label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text(mode.description, style = MaterialTheme.typography.bodySmall, color = subtleLabelColor)
              }
            }
          }
        }
        if (definition.requiredScopes.isNotEmpty()) {
          val grantedSet = primaryAccount?.scopes?.map { it.lowercase(Locale.US) }?.toSet().orEmpty()
          val missingScopes = definition.requiredScopes.filter { it.lowercase(Locale.US) !in grantedSet }
          Text("Required scopes", style = MaterialTheme.typography.labelLarge, color = subtleLabelColor)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            definition.requiredScopes.forEach { scope ->
              val granted = scope.lowercase(Locale.US) in grantedSet
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (granted) Color(0xFF14532D).copy(alpha = 0.45f) else Color.White.copy(alpha = 0.06f),
                border = BorderStroke(0.8.dp, if (granted) Color(0xFF22C55E).copy(alpha = 0.5f) else Color.White.copy(alpha = 0.12f)),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                  if (granted) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF4ADE80), modifier = Modifier.size(14.dp))
                  }
                  Text(scope, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                }
              }
            }
          }
          if (primaryAccount != null && missingScopes.isNotEmpty()) {
            Button(
              onClick = {
                onGrantMissingScopes(primaryAccount, missingScopes)
                showPermissionsSheet = false
              },
              shape = RoundedCornerShape(24.dp),
              modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
            ) {
              Text("Grant missing permissions")
            }
          }
        }
        Spacer(Modifier.height(12.dp))
      }
    }
  }

  // Individual Read / Write Action Detail Sheet
  selectedAction?.let { action ->
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { selectedAction = null },
      sheetState = sheetState,
      contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
      containerColor = if (isDark) Color(0xFF15161C) else MaterialTheme.colorScheme.surface,
    ) {
      val methodColor = if (action.isReadOnly) Color(0xFF34D399) else Color(0xFFFBBF24)
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Text(
          text = action.actionName,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = methodColor.copy(alpha = 0.16f),
            border = BorderStroke(0.8.dp, methodColor.copy(alpha = 0.45f)),
          ) {
            Text(
              text = action.httpMethod.uppercase(Locale.US),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = methodColor,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color.White.copy(alpha = 0.06f),
          ) {
            Text(
              text = if (action.isReadOnly) "Read-only" else "Confirms in chat",
              style = MaterialTheme.typography.labelMedium,
              color = subtleLabelColor,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }
        Text(
          text = action.description,
          style = MaterialTheme.typography.bodyMedium,
          color = subtleLabelColor,
        )
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = if (isDark) Color(0xFF0E1015) else MaterialTheme.colorScheme.surfaceContainerHighest,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = action.endpointTemplate,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, lineHeight = 18.sp),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(12.dp),
          )
        }
        if (action.inputSchema.isNotEmpty()) {
          Text("Parameters", style = MaterialTheme.typography.labelLarge, color = subtleLabelColor)
          GroupedPluginSurface {
            action.inputSchema.forEachIndexed { idx, field ->
              if (idx > 0) PluginGroupDivider()
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(field.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                  if (field.hint.isNotBlank()) {
                    Text(field.hint, style = MaterialTheme.typography.bodySmall, color = subtleLabelColor)
                  }
                }
                Text(
                  text = if (field.required) "Required" else "Optional",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (field.required) Color(0xFFFBBF24) else subtleLabelColor,
                )
              }
            }
          }
        }
        val canTry = !(selectedPermissionMode == PluginChatPermissionMode.READ_ONLY && !action.isReadOnly)
        Button(
          onClick = {
            val handle = PluginDetailShowcaseCatalog.mentionHandle(definition)
            val prompt = "$handle ${action.actionName}"
            selectedAction = null
            if (linkedAccounts.isEmpty()) {
              onConnectAccount()
            } else {
              onTryActionInChat(prompt)
            }
          },
          enabled = canTry,
          shape = RoundedCornerShape(28.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = if (isDark) Color.White else MaterialTheme.colorScheme.primary,
            contentColor = if (isDark) Color(0xFF0A0B0F) else MaterialTheme.colorScheme.onPrimary,
          ),
          modifier = Modifier.fillMaxWidth().height(52.dp).testTag("plugin_action_try_in_chat"),
        ) {
          Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(
            text = when {
              !canTry -> "Disabled by Read-only mode"
              linkedAccounts.isEmpty() -> "Connect to try in chat"
              else -> "Try in chat"
            },
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )
        }
        Spacer(Modifier.height(12.dp))
      }
    }
  }
}

@Composable
private fun PluginActionChevronRow(
  title: String,
  chevronTint: Color,
  onClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .defaultMinSize(minHeight = 54.dp)
      .clickable(onClick = onClick)
      .padding(horizontal = 18.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.weight(1f),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Icon(
      imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
      contentDescription = null,
      tint = chevronTint,
      modifier = Modifier.size(20.dp),
    )
  }
}

@Composable
private fun PluginInfoValueRow(
  label: String,
  value: String,
  valueColor: Color,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .defaultMinSize(minHeight = 52.dp)
      .padding(horizontal = 18.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium,
      color = valueColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun PluginInfoExternalRow(
  label: String,
  iconTint: Color,
  onClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .defaultMinSize(minHeight = 52.dp)
      .clickable(onClick = onClick)
      .padding(horizontal = 18.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Icon(
      imageVector = Icons.Default.NorthEast,
      contentDescription = "Open $label",
      tint = iconTint,
      modifier = Modifier.size(18.dp),
    )
  }
}
