package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.domain.engine.PluginCapabilityRegistry
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.IntegrationDefinition
import com.example.domain.model.PluginActionFieldSpec
import com.example.domain.model.PluginReadinessReport
import com.example.domain.model.PluginReadinessStatus
import com.example.domain.model.RegisteredPluginActionSpec
import com.example.domain.model.RegisteredPluginCapability
import com.example.ui.screens.PluginConnectionStatusDot
import com.example.ui.screens.PluginIconTile
import com.example.ui.components.isDarkSurfaceTheme
import java.util.Locale

/**
 * Structured model representing a selected @ plugin or @ plugin:action mention.
 */
data class PluginMentionData(
  val pluginId: String,
  val pluginName: String,
  val actionId: String? = null,
  val actionName: String? = null,
  val connectionStatus: PluginReadinessStatus = PluginReadinessStatus.NOT_INSTALLED,
  val statusLabel: String = "",
  val isInstalled: Boolean = false,
  val isConnected: Boolean = false,
  val requiresApproval: Boolean = false,
  val isReadOnly: Boolean = true,
  val requiredScopes: List<String> = emptyList(),
  val inputSchema: List<PluginActionFieldSpec> = emptyList(),
  val description: String = "",
) {
  val displayName: String
    get() = if (actionName.isNullOrBlank()) "@$pluginName" else "@$pluginName:$actionName"

  val uniqueKey: String
    get() = if (actionId.isNullOrBlank()) pluginId else "${pluginId}::$actionId"
}

/**
 * Information about an active '@' trigger detected in text input.
 */
data class MentionTriggerInfo(
  val query: String,
  val atIndex: Int,
  val triggerLength: Int,
)

/**
 * Shared parser for @ plugin mention triggers, tokens, and canonical resolutions.
 */
object PluginMentionParser {

  /**
   * Detects if the cursor is directly positioned inside an active @mention query.
   * Ensures we don't trigger on email addresses like user@domain.com.
   */
  fun detectTrigger(text: String, selectionEnd: Int): MentionTriggerInfo? {
    if (selectionEnd <= 0 || selectionEnd > text.length) return null
    val textBeforeCursor = text.substring(0, selectionEnd)
    val lastAtIndex = textBeforeCursor.lastIndexOf('@')
    if (lastAtIndex < 0) return null

    // Ensure @ is at start of text or preceded by whitespace / punctuation, not word chars
    if (lastAtIndex > 0) {
      val charBeforeAt = textBeforeCursor[lastAtIndex - 1]
      if (charBeforeAt.isLetterOrDigit() || charBeforeAt == '_') {
        return null // Part of an email address or username
      }
    }

    val queryAfterAt = textBeforeCursor.substring(lastAtIndex + 1)
    // Mentions should not contain newlines or multiple whitespace breaks
    if (queryAfterAt.contains('\n') || queryAfterAt.contains("  ")) return null

    return MentionTriggerInfo(
      query = queryAfterAt.trim(),
      atIndex = lastAtIndex,
      triggerLength = selectionEnd - lastAtIndex,
    )
  }

  /**
   * Formats a canonical mention token suitable for chat or prompt insertion.
   */
  fun formatMentionToken(pluginName: String, actionName: String? = null): String {
    val cleanPlugin = pluginName.replace(" ", "")
    return if (actionName.isNullOrBlank()) {
      "@$cleanPlugin"
    } else {
      val cleanAction = actionName.replace(" ", "")
      "@$cleanPlugin:$cleanAction"
    }
  }

  /**
   * Replaces an active @query with the chosen mention token in the input string.
   */
  fun applyMentionReplacement(
    text: String,
    trigger: MentionTriggerInfo,
    token: String,
  ): Pair<String, Int> {
    val before = text.substring(0, trigger.atIndex)
    val after = if (trigger.atIndex + trigger.triggerLength <= text.length) {
      text.substring(trigger.atIndex + trigger.triggerLength)
    } else {
      ""
    }
    val inserted = if (after.startsWith(" ")) token else "$token "
    val newText = "$before$inserted$after"
    val newCursor = before.length + token.length + 1
    return Pair(newText, newCursor)
  }

  /**
   * Resolves a set of plugin mentions from plain text or selected chips against real registry.
   */
  fun resolveMentionData(
    pluginId: String,
    actionId: String? = null,
    installedPluginIds: Set<String>,
    connectedAccounts: List<ConnectedAccount>,
  ): PluginMentionData? {
    val cap = PluginCapabilityRegistry.getCapability(pluginId) ?: return null
    val def = cap.definition
    val isInstalled = pluginId in installedPluginIds
    val matchingConn = connectedAccounts.firstOrNull {
      it.connectionId.equals(pluginId, ignoreCase = true) || it.integrationId.equals(pluginId, ignoreCase = true)
    }
    val isConnected = isInstalled && matchingConn != null && matchingConn.parsedStatus() == com.example.domain.model.ConnectionStatus.CONNECTED

    val action = actionId?.let { aid ->
      cap.actions.firstOrNull { it.actionId == aid || it.actionName.equals(aid, ignoreCase = true) }
    }

    val readiness: PluginReadinessStatus = when {
      !isInstalled -> PluginReadinessStatus.NOT_INSTALLED
      matchingConn == null -> PluginReadinessStatus.INSTALLED_DISCONNECTED
      matchingConn.parsedStatus() == com.example.domain.model.ConnectionStatus.REVOKED -> PluginReadinessStatus.EXPIRED_OR_REVOKED
      else -> PluginReadinessStatus.READY
    }

    val statusLabel = when (readiness) {
      PluginReadinessStatus.READY -> "Connected"
      PluginReadinessStatus.INSTALLED_DISCONNECTED -> "Connect Required"
      PluginReadinessStatus.NOT_INSTALLED -> "Not Installed"
      PluginReadinessStatus.EXPIRED_OR_REVOKED -> "Re-auth Required"
      else -> "Unavailable"
    }

    return PluginMentionData(
      pluginId = def.id,
      pluginName = def.name,
      actionId = action?.actionId,
      actionName = action?.actionName,
      connectionStatus = readiness,
      statusLabel = statusLabel,
      isInstalled = isInstalled,
      isConnected = isConnected,
      requiresApproval = action?.requiresExplicitApproval ?: false,
      isReadOnly = action?.isReadOnly ?: true,
      requiredScopes = action?.requiredScopes ?: def.requiredScopes,
      inputSchema = action?.inputSchema.orEmpty(),
      description = action?.description ?: def.summary,
    )
  }
}

/**
 * Row displaying active @ plugin mention chips with remove button and real status indicator.
 */
@Composable
fun PluginMentionChipsRow(
  mentions: List<PluginMentionData>,
  onRemoveMention: (PluginMentionData) -> Unit,
  onMentionClick: ((PluginMentionData) -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  if (mentions.isEmpty()) return

  LazyRow(
    modifier = modifier.fillMaxWidth().testTag("mention_chips_row"),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
  ) {
    items(mentions, key = { it.uniqueKey }) { mention ->
      val isDark = isDarkSurfaceTheme()
      val dotColor = when (mention.connectionStatus) {
        PluginReadinessStatus.READY -> Color(0xFF22C55E)
        PluginReadinessStatus.INSTALLED_DISCONNECTED -> Color(0xFFF59E0B)
        PluginReadinessStatus.EXPIRED_OR_REVOKED -> Color(0xFFEF4444)
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
      }

      Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isDark) Color(0xFF1E1B4B).copy(alpha = 0.85f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, Color(0xFF8B5CF6).copy(alpha = 0.45f)),
        modifier = Modifier
          .defaultMinSize(minHeight = 34.dp)
          .clip(RoundedCornerShape(12.dp))
          .clickable(enabled = onMentionClick != null) { onMentionClick?.invoke(mention) }
          .testTag("mention_chip_${mention.pluginId}"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          // Status dot
          Box(
            modifier = Modifier
              .size(7.dp)
              .clip(CircleShape)
              .background(dotColor)
          )

          Text(
            text = mention.displayName,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )

          if (mention.requiresApproval) {
            Icon(
              Icons.Default.Shield,
              contentDescription = "Approval required",
              modifier = Modifier.size(12.dp),
              tint = Color(0xFFF59E0B),
            )
          }

          IconButton(
            onClick = { onRemoveMention(mention) },
            modifier = Modifier.size(18.dp).testTag("remove_mention_${mention.pluginId}"),
          ) {
            Icon(
              Icons.Default.Close,
              contentDescription = "Remove mention ${mention.displayName}",
              modifier = Modifier.size(14.dp),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

/**
 * Glassmorphic popup selector that lists available plugins and their registered actions.
 */
@Composable
fun PluginMentionSelectorPopup(
  onDismiss: () -> Unit,
  onSelectPlugin: (PluginMentionData) -> Unit,
  installedPluginIds: Set<String>,
  connectedAccounts: List<ConnectedAccount>,
  initialQuery: String = "",
  onInstallPlugin: ((pluginId: String) -> Unit)? = null,
  onConnectPlugin: ((pluginId: String) -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  var searchQuery by remember(initialQuery) { mutableStateOf(initialQuery) }
  var selectedTab by remember { mutableStateOf("All") } // "All", "Installed", "Connected"
  val expandedPluginIds = remember { mutableStateMapOf<String, Boolean>() }

  val allCaps = remember { PluginCapabilityRegistry.allCapabilities() }

  val filteredCaps = remember(searchQuery, selectedTab, installedPluginIds, connectedAccounts) {
    val q = searchQuery.trim().lowercase(Locale.US)
    allCaps.filter { cap ->
      val def = cap.definition
      val isInstalled = def.id in installedPluginIds
      val isConnected = isInstalled && connectedAccounts.any {
        (it.providerKey.equals(def.id, ignoreCase = true) || it.integrationId.equals(def.id, ignoreCase = true)) &&
          it.parsedStatus() == com.example.domain.model.ConnectionStatus.CONNECTED
      }

      val matchesTab = when (selectedTab) {
        "Installed" -> isInstalled
        "Connected" -> isConnected
        else -> true
      }

      val matchesSearch = if (q.isBlank()) true else {
        def.name.lowercase(Locale.US).contains(q) ||
          def.id.lowercase(Locale.US).contains(q) ||
          def.summary.lowercase(Locale.US).contains(q) ||
          def.category.title.lowercase(Locale.US).contains(q) ||
          cap.actions.any { it.actionName.lowercase(Locale.US).contains(q) }
      }

      matchesTab && matchesSearch
    }.sortedWith(
      compareByDescending<RegisteredPluginCapability> { cap ->
        // Prioritize installed & connected plugins
        val isInstalled = cap.definition.id in installedPluginIds
        val isConn = isInstalled && connectedAccounts.any {
          (it.providerKey.equals(cap.definition.id, ignoreCase = true) || it.integrationId.equals(cap.definition.id, ignoreCase = true)) &&
            it.parsedStatus() == com.example.domain.model.ConnectionStatus.CONNECTED
        }
        when {
          isConn -> 2
          isInstalled -> 1
          else -> 0
        }
      }.thenBy { it.definition.name }
    )
  }

  Popup(
    alignment = Alignment.BottomStart,
    onDismissRequest = onDismiss,
    properties = PopupProperties(focusable = true, dismissOnClickOutside = true),
  ) {
    val isDark = isDarkSurfaceTheme()
    Surface(
      shape = RoundedCornerShape(18.dp),
      color = if (isDark) Color(0xFF0F172A).copy(alpha = 0.95f) else MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, Color(0xFF8B5CF6).copy(alpha = 0.40f)),
      shadowElevation = 12.dp,
      modifier = modifier
        .widthIn(min = 320.dp, max = 440.dp)
        .heightIn(max = 420.dp)
        .padding(horizontal = 8.dp, vertical = 6.dp)
        .testTag("plugin_mention_selector_popup"),
    ) {
      Column(modifier = Modifier.padding(12.dp)) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(
              Icons.Default.Extension,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
              tint = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = "Mention App Plugin",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onSurface,
            )
          }

          IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(28.dp).testTag("close_mention_popup"),
          ) {
            Icon(Icons.Default.Close, contentDescription = "Close", modifier = Modifier.size(16.dp))
          }
        }

        Spacer(Modifier.height(8.dp))

        // Search field
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text("Search plugins or actions...", fontSize = 13.sp) },
          leadingIcon = {
            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
          },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(14.dp))
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("mention_search_input"),
        )

        Spacer(Modifier.height(8.dp))

        // Filter tabs
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf("All", "Connected", "Installed").forEach { tab ->
            FilterChip(
              selected = selectedTab == tab,
              onClick = { selectedTab = tab },
              label = { Text(tab, fontSize = 11.sp) },
              modifier = Modifier.height(28.dp),
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                selectedLabelColor = MaterialTheme.colorScheme.primary,
              ),
            )
          }
        }

        Spacer(Modifier.height(8.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
        Spacer(Modifier.height(4.dp))

        // Results list
        if (filteredCaps.isEmpty()) {
          Box(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "No matching plugins found for '$searchQuery'",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            items(filteredCaps, key = { it.definition.id }) { cap ->
              val def = cap.definition
              val isInstalled = def.id in installedPluginIds
              val isConnected = isInstalled && connectedAccounts.any {
                (it.providerKey.equals(def.id, ignoreCase = true) || it.integrationId.equals(def.id, ignoreCase = true)) &&
                  it.parsedStatus() == com.example.domain.model.ConnectionStatus.CONNECTED
              }
              val isExpanded = expandedPluginIds[def.id] == true

              Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isDark) Color(0xFF1E293B).copy(alpha = 0.6f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth().testTag("mention_item_${def.id}"),
              ) {
                Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Row(
                      modifier = Modifier.weight(1f).clickable {
                        // Quick-select whole plugin
                        val mention = PluginMentionParser.resolveMentionData(
                          pluginId = def.id,
                          actionId = null,
                          installedPluginIds = installedPluginIds,
                          connectedAccounts = connectedAccounts,
                        )
                        if (mention != null) {
                          onSelectPlugin(mention)
                          onDismiss()
                        }
                      },
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      PluginIconTile(definition = def, size = 32.dp, cornerRadius = 8.dp)
                      Column(modifier = Modifier.weight(1f)) {
                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                          Text(
                            text = def.name,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                          PluginConnectionStatusDot(isConnected = isConnected, isInstalled = isInstalled)
                        }
                        Text(
                          text = def.summary,
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                          fontSize = 11.sp,
                        )
                      }
                    }

                    // Action expansion button
                    if (cap.actions.isNotEmpty()) {
                      IconButton(
                        onClick = { expandedPluginIds[def.id] = !isExpanded },
                        modifier = Modifier.size(28.dp).testTag("expand_actions_${def.id}"),
                      ) {
                        Icon(
                          if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                          contentDescription = "Toggle actions",
                          modifier = Modifier.size(18.dp),
                        )
                      }
                    }
                  }

                  // Quick Install / Connect helper if needed
                  if (!isInstalled && onInstallPlugin != null) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                      horizontalArrangement = Arrangement.End,
                    ) {
                      TextButton(
                        onClick = { onInstallPlugin(def.id) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp).testTag("quick_install_${def.id}"),
                      ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Install Plugin", fontSize = 11.sp)
                      }
                    }
                  } else if (isInstalled && !isConnected && onConnectPlugin != null) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                      horizontalArrangement = Arrangement.End,
                    ) {
                      TextButton(
                        onClick = { onConnectPlugin(def.id) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp).testTag("quick_connect_${def.id}"),
                      ) {
                        Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Connect Account", fontSize = 11.sp)
                      }
                    }
                  }

                  // Expanded registered action list
                  AnimatedVisibility(
                    visible = isExpanded,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                  ) {
                    Column(
                      modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                      verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                      Text(
                        text = "Registered Actions (${cap.actions.size}):",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(vertical = 2.dp),
                      )

                      cap.actions.forEach { action ->
                        Surface(
                          shape = RoundedCornerShape(8.dp),
                          color = if (isDark) Color(0xFF0F172A).copy(alpha = 0.7f) else MaterialTheme.colorScheme.surface,
                          border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                          modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                              val mention = PluginMentionParser.resolveMentionData(
                                pluginId = def.id,
                                actionId = action.actionId,
                                installedPluginIds = installedPluginIds,
                                connectedAccounts = connectedAccounts,
                              )
                              if (mention != null) {
                                onSelectPlugin(mention)
                                onDismiss()
                              }
                            }
                            .testTag("action_item_${action.actionId}"),
                        ) {
                          Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                          ) {
                            Column(modifier = Modifier.weight(1f)) {
                              Text(
                                text = action.actionName,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                              )
                              Text(
                                text = action.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontSize = 10.sp,
                              )
                            }

                            if (action.requiresExplicitApproval) {
                              Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFFF59E0B).copy(alpha = 0.15f),
                              ) {
                                Text(
                                  text = "Approval Gate",
                                  style = MaterialTheme.typography.labelSmall,
                                  color = Color(0xFFF59E0B),
                                  modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                  fontSize = 9.sp,
                                )
                              }
                            } else if (action.isReadOnly) {
                              Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF22C55E).copy(alpha = 0.15f),
                              ) {
                                Text(
                                  text = "Read Only",
                                  style = MaterialTheme.typography.labelSmall,
                                  color = Color(0xFF22C55E),
                                  modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                  fontSize = 9.sp,
                                )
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
      }
    }
  }
}

/**
 * Dialog for explicit approval and permission inspection before sensitive plugin execution.
 */
@Composable
fun PluginPermissionApprovalDialog(
  pluginName: String,
  actionName: String,
  requiredScopes: List<String>,
  reason: String = "",
  onApprove: () -> Unit,
  onReject: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onReject,
    icon = {
      Icon(Icons.Default.Shield, contentDescription = null, tint = Color(0xFFF59E0B))
    },
    title = {
      Text("Authorize Plugin Action", fontWeight = FontWeight.Bold)
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "The workflow or agent is requesting permission to execute an external action:",
          style = MaterialTheme.typography.bodyMedium,
        )
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        ) {
          Column(modifier = Modifier.padding(10.dp)) {
            Text(text = "Plugin: $pluginName", fontWeight = FontWeight.Bold)
            Text(text = "Action: $actionName", color = MaterialTheme.colorScheme.primary)
            if (reason.isNotBlank()) {
              Text(
                text = "Reason: $reason",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        if (requiredScopes.isNotEmpty()) {
          Text(
            text = "Required Permissions / Scopes:",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
          )
          requiredScopes.forEach { scope ->
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.primary)
              Text(text = scope, style = MaterialTheme.typography.bodySmall, fontSize = 11.sp)
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onApprove,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
      ) {
        Text("Approve & Execute")
      }
    },
    dismissButton = {
      OutlinedButton(onClick = onReject) {
        Text("Reject")
      }
    },
  )
}
