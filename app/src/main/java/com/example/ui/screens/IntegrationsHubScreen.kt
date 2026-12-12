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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Webhook
import androidx.compose.material3.OutlinedTextFieldDefaults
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
  installedPluginIds: Set<String> = emptySet(),
  installingPluginIds: Set<String> = emptySet(),
  onInstallPlugin: (String, String) -> Unit = { _, _ -> },
  onOpenPluginDetails: (IntegrationDefinition) -> Unit = {},
  onOpenConnectPlugin: (IntegrationDefinition) -> Unit = {},
  onOpenPluginOptions: (IntegrationDefinition) -> Unit = {},
  onOpenInstalledPlugins: () -> Unit = {},
  onOpenActionsLibrary: () -> Unit = {},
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
  ) -> Unit = { _, _, _, _, _, _, _, onDone -> onDone() },
  onDisconnectIntegration: (connectionId: String, name: String) -> Unit = { _, _ -> },
  onTestIntegrationConnection: ((ConnectedAccount, (String) -> Unit) -> Unit)? = null,
  onOpenMcpHub: () -> Unit = {},
  onOpenCustomIntegrations: () -> Unit = {},
  onOpenAiAgents: () -> Unit = {},
  onOpenCredentialsVault: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  var searchQuery by rememberSaveable { mutableStateOf("") }
  var selectedCategoryPill by rememberSaveable { mutableStateOf("All") }
  var showFilterSheet by rememberSaveable { mutableStateOf(false) }
  var statusNote by remember { mutableStateOf<String?>(null) }
  var activeInstallTarget by remember { mutableStateOf<IntegrationDefinition?>(null) }

  val isDark = isDarkSurfaceTheme()
  val categoryPills = listOf("All", "Social", "Productivity", "AI", "Tools")

  // Recommended list prioritizing Google Drive, YouTube, Notion, Slack, OpenAI, GitHub
  val recommendedIds = listOf("google_drive", "youtube", "notion", "slack", "openai", "github")
  val recommendedPlugins = remember {
    recommendedIds.mapNotNull { recId ->
      IntegrationCatalog.integrations.firstOrNull { it.id == recId }
    }
  }

  when (dashboardState) {
    is UiState.Loading -> {
      Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = NeonViolet)
      }
    }
    is UiState.Error -> {
      Box(modifier = modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
        ErrorStateCard(message = dashboardState.message)
      }
    }
    is UiState.Success -> {
      val data = dashboardState.data
      val connectionsByIntegration = remember(data.connections) {
        data.connections.groupBy { it.integrationId }
      }
      val allInstalledIds = remember(installedPluginIds, data.connections) {
        installedPluginIds + data.connections.map { it.integrationId }.toSet()
      }

      val q = searchQuery.trim().lowercase()
      val featuredPlugins = remember(q, selectedCategoryPill, allInstalledIds) {
        IntegrationCatalog.integrations.filter { def ->
          val registeredActions = com.example.domain.engine.PluginCapabilityRegistry.getCapability(def.id)?.actions.orEmpty()
          val matchesQuery = q.isEmpty() ||
            def.name.lowercase().contains(q) ||
            def.summary.lowercase().contains(q) ||
            def.actions.any { it.lowercase().contains(q) } ||
            registeredActions.any { it.actionName.lowercase().contains(q) || it.description.lowercase().contains(q) }

          val matchesCategory = when (selectedCategoryPill) {
            "All" -> true
            "Social" -> def.category == IntegrationCategory.SOCIAL_MEDIA || def.category == IntegrationCategory.COMMUNICATION
            "Productivity" -> def.category == IntegrationCategory.PRODUCTIVITY || def.category == IntegrationCategory.PROJECT_MANAGEMENT || def.category == IntegrationCategory.CLOUD_STORAGE
            "AI" -> def.category == IntegrationCategory.AI_ML || def.category == IntegrationCategory.AI_AGENTS
            "Tools" -> def.category == IntegrationCategory.DEVOPS || def.category == IntegrationCategory.CUSTOM_INTEGRATIONS || def.category == IntegrationCategory.DATABASES
            else -> true
          }
          matchesQuery && matchesCategory
        }
      }

      Column(
        modifier = modifier
          .fillMaxSize()
          .statusBarsPadding(),
      ) {
        LazyColumn(
          modifier = Modifier.fillMaxSize().imePadding(),
          contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          // 1. Header (Screen 1 Plugin Store)
          item(key = "store_header") {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
              LwflowPuzzleEmblem(size = 56.dp)
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = "LWflow",
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                )
                Text(
                  text = "App Plugin Store",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = NeonVioletBright,
                )
                Text(
                  text = "Extend your workflows with powerful plugins",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }

          // Status note notification if any
          statusNote?.let { note ->
            item(key = "status_note") {
              Surface(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(14.dp),
                color = if (isDark) GlassPanelTranslucentDark else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(note, style = MaterialTheme.typography.bodySmall, color = Color.White, modifier = Modifier.weight(1f))
                  TextButton(onClick = { statusNote = null }) { Text("Dismiss", color = NeonCyan) }
                }
              }
            }
          }

          // 2. Search & Filter Bar (Screen 1)
          item(key = "search_filter_bar") {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                  Text("Search plugins...", color = MaterialTheme.colorScheme.onSurfaceVariant)
                },
                leadingIcon = {
                  Icon(Icons.Default.Search, contentDescription = "Search", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                },
                trailingIcon = {
                  if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                      Icon(Icons.Default.Close, contentDescription = "Clear", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                  }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedContainerColor = if (isDark) GlassPanelTranslucentDark else MaterialTheme.colorScheme.surface,
                  unfocusedContainerColor = if (isDark) GlassPanelTranslucentDark else MaterialTheme.colorScheme.surface,
                  focusedBorderColor = NeonViolet.copy(alpha = 0.6f),
                  unfocusedBorderColor = Color(0x337C5CFF),
                ),
                modifier = Modifier
                  .weight(1f)
                  .testTag("plugin_store_search_input"),
              )

              Surface(
                onClick = { showFilterSheet = true },
                shape = RoundedCornerShape(16.dp),
                color = if (isDark) GlassPanelTranslucentDark else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, Color(0x447C5CFF)),
                modifier = Modifier
                  .defaultMinSize(minHeight = 52.dp)
                  .testTag("plugin_store_filter_button"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(Icons.Default.FilterList, contentDescription = "Filter", tint = Color.White, modifier = Modifier.size(18.dp))
                  Text("Filter", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
              }
            }
          }

          // 3. Category Filter Pills Row (Screen 1: All, Social, Productivity, AI, Tools, >)
          item(key = "category_pills_row") {
            LazyRow(
              modifier = Modifier.fillMaxWidth(),
              contentPadding = PaddingValues(horizontal = 20.dp),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              items(categoryPills) { pill ->
                val selected = selectedCategoryPill == pill
                Surface(
                  onClick = { selectedCategoryPill = pill },
                  shape = RoundedCornerShape(20.dp),
                  color = if (selected) NeonViolet else (if (isDark) GlassPanelTranslucentDark else Color.Transparent),
                  border = if (selected) null else BorderStroke(1.dp, Color(0x447C5CFF)),
                  modifier = Modifier.defaultMinSize(minHeight = 36.dp),
                ) {
                  Box(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = pill,
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                      color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
              item {
                Surface(
                  onClick = { showFilterSheet = true },
                  shape = CircleShape,
                  color = if (isDark) GlassPanelTranslucentDark else Color.Transparent,
                  border = BorderStroke(1.dp, Color(0x447C5CFF)),
                  modifier = Modifier.size(36.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "More categories", tint = Color.White, modifier = Modifier.size(18.dp))
                  }
                }
              }
            }
          }

          // Quick Hub Navigation Bar (Installed, Actions Library, MCP Server)
          item(key = "hub_shortcuts_row") {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Surface(
                onClick = onOpenInstalledPlugins,
                shape = RoundedCornerShape(14.dp),
                color = if (isDark) GlassPanelElevatedDark.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, Color(0x337C5CFF)),
                modifier = Modifier.weight(1f),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Center,
                ) {
                  Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF4ADE80), modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Installed (${allInstalledIds.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
              }

              Surface(
                onClick = onOpenActionsLibrary,
                shape = RoundedCornerShape(14.dp),
                color = if (isDark) GlassPanelElevatedDark.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, Color(0x337C5CFF)),
                modifier = Modifier.weight(1f),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Center,
                ) {
                  Icon(Icons.Default.PlayArrow, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Actions Library", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
              }

              Surface(
                onClick = onOpenMcpHub,
                shape = RoundedCornerShape(14.dp),
                color = if (isDark) GlassPanelElevatedDark.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, Color(0x337C5CFF)),
                modifier = Modifier.weight(1f),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Center,
                ) {
                  Icon(Icons.Default.Dns, contentDescription = null, tint = NeonVioletBright, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("MCP Server", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
              }
            }
          }

          // 4. "Recommended for you" Section (Screen 1)
          item(key = "recommended_header") {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 2.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Recommended for you",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
              )
              Text(
                text = "See all >",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = NeonCyan,
                modifier = Modifier.clickable { onOpenInstalledPlugins() },
              )
            }
          }

          // Horizontal scrolling cards for Recommended (Google Drive, YouTube, Notion, Slack, OpenAI, GitHub)
          item(key = "recommended_cards_row") {
            LazyRow(
              modifier = Modifier.fillMaxWidth(),
              contentPadding = PaddingValues(horizontal = 20.dp),
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              items(recommendedPlugins, key = { "rec_${it.id}" }) { def ->
                val isConn = connectionsByIntegration[def.id]?.isNotEmpty() == true
                val isInst = def.id in allInstalledIds
                val isInstalling = def.id in installingPluginIds

                Surface(
                  onClick = { onOpenPluginDetails(def) },
                  shape = RoundedCornerShape(18.dp),
                  color = if (isDark) GlassPanelDark else MaterialTheme.colorScheme.surface,
                  border = BorderStroke(1.dp, if (isConn) NeonCyan.copy(alpha = 0.5f) else Color(0x337C5CFF)),
                  modifier = Modifier
                    .width(175.dp)
                    .testTag("recommended_card_${def.id}"),
                ) {
                  Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    PluginIconTile(definition = def, size = 48.dp, cornerRadius = 14.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                      Text(
                        text = def.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = def.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        minLines = 2,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }

                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                      ) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFACC15), modifier = Modifier.size(13.dp))
                        Text(
                          text = when (def.id) {
                            "google_drive" -> "4.8 (120k+)"
                            "youtube" -> "4.7 (98k+)"
                            "notion" -> "4.9 (210k+)"
                            "slack" -> "4.6 (85k+)"
                            "openai" -> "4.8 (150k+)"
                            else -> "4.9 (180k+)"
                          },
                          style = MaterialTheme.typography.labelSmall,
                          color = Color(0xFFE2E8F0),
                        )
                      }

                      when {
                        isConn -> {
                          OutlinedButton(
                            onClick = { onOpenPluginDetails(def) },
                            modifier = Modifier.height(32.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFF22C55E).copy(alpha = 0.6f)),
                          ) {
                            Text("Manage", style = MaterialTheme.typography.labelSmall, color = Color(0xFF4ADE80))
                          }
                        }
                        isInst -> {
                          PluginPrimaryGradientButton(
                            onClick = { onOpenConnectPlugin(def) },
                            minHeight = 32.dp,
                            cornerRadius = 10.dp,
                            contentPadding = PaddingValues(horizontal = 10.dp),
                          ) {
                            Text("Connect", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                          }
                        }
                        else -> {
                          PluginPrimaryGradientButton(
                            onClick = {
                              onInstallPlugin(def.id, def.name)
                              activeInstallTarget = def
                            },
                            enabled = !isInstalling,
                            minHeight = 32.dp,
                            cornerRadius = 10.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp),
                          ) {
                            if (isInstalling) {
                              CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp, color = Color.White)
                            } else {
                              Text("Install", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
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

          // 5. "Featured Plugins" Section (Screen 1)
          item(key = "featured_header") {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 2.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Featured Plugins",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
              )
              Text(
                text = "See all >",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = NeonCyan,
                modifier = Modifier.clickable {
                  selectedCategoryPill = "All"
                },
              )
            }
          }

          if (featuredPlugins.isEmpty()) {
            item(key = "empty_featured") {
              Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 20.dp), contentAlignment = Alignment.Center) {
                EmptyStateCard(
                  icon = Icons.Default.Search,
                  title = "No plugins match your filter",
                  message = "Try clearing your search query or selecting 'All'.",
                  actionLabel = "Show All Plugins",
                  onAction = {
                    searchQuery = ""
                    selectedCategoryPill = "All"
                  },
                )
              }
            }
          } else {
            items(featuredPlugins, key = { "feat_${it.id}" }) { def ->
              val isConn = connectionsByIntegration[def.id]?.isNotEmpty() == true
              val isInst = def.id in allInstalledIds
              val isInstalling = def.id in installingPluginIds

              Surface(
                onClick = { onOpenPluginDetails(def) },
                shape = RoundedCornerShape(18.dp),
                color = if (isDark) GlassPanelDark else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (isConn) NeonCyan.copy(alpha = 0.45f) else Color(0x287C5CFF)),
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 20.dp)
                  .testTag("featured_plugin_card_${def.id}"),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  PluginIconTile(definition = def, size = 48.dp, cornerRadius = 14.dp)
                  Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                  ) {
                    Text(
                      text = def.name,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      color = Color.White,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = def.summary,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFACC15), modifier = Modifier.size(12.dp))
                      val actionCount = remember(def.id) {
                        com.example.domain.engine.PluginCapabilityRegistry.getCapability(def.id)?.actions?.size ?: def.actions.size
                      }
                      Text(
                        text = "4.8 (120k+) • $actionCount actions",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }

                  // Action CTA
                  when {
                    isConn -> {
                      OutlinedButton(
                        onClick = { onOpenPluginDetails(def) },
                        modifier = Modifier.height(34.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFF22C55E).copy(alpha = 0.6f)),
                      ) {
                        Text("Connected", style = MaterialTheme.typography.labelSmall, color = Color(0xFF4ADE80))
                      }
                    }
                    isInst -> {
                      PluginPrimaryGradientButton(
                        onClick = { onOpenConnectPlugin(def) },
                        minHeight = 34.dp,
                        cornerRadius = 10.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp),
                      ) {
                        Text("Connect", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                      }
                    }
                    else -> {
                      PluginPrimaryGradientButton(
                        onClick = {
                          onInstallPlugin(def.id, def.name)
                          activeInstallTarget = def
                        },
                        enabled = !isInstalling,
                        minHeight = 34.dp,
                        cornerRadius = 10.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp),
                      ) {
                        if (isInstalling) {
                          CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Color.White)
                        } else {
                          Text("Install", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                      }
                    }
                  }

                  // More actions 3-dots
                  IconButton(
                    onClick = { onOpenPluginOptions(def) },
                    modifier = Modifier.size(36.dp),
                  ) {
                    Icon(
                      Icons.Default.MoreVert,
                      contentDescription = "Plugin Options",
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Filter Bottom Sheet (matching Filter button)
      if (showFilterSheet) {
        ModalBottomSheet(
          onDismissRequest = { showFilterSheet = false },
          containerColor = if (isDark) GlassPanelDark else MaterialTheme.colorScheme.surface,
          contentColor = MaterialTheme.colorScheme.onSurface,
          contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .navigationBarsPadding()
              .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            Text("Filter Plugins", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

            Text("Category", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              val allFilters = listOf("All", "Social", "Productivity", "AI", "Tools", "Communication", "Cloud Storage", "DevOps")
              items(allFilters) { cat ->
                FilterChip(
                  selected = selectedCategoryPill == cat,
                  onClick = { selectedCategoryPill = cat },
                  label = { Text(cat) },
                )
              }
            }

            Spacer(Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              OutlinedButton(
                onClick = {
                  selectedCategoryPill = "All"
                  searchQuery = ""
                  showFilterSheet = false
                },
                modifier = Modifier.weight(1f),
              ) {
                Text("Reset")
              }
              Button(
                onClick = { showFilterSheet = false },
                modifier = Modifier.weight(1f),
              ) {
                Text("Apply")
              }
            }
          }
        }
      }

      // Prompt to connect account after installing if applicable
      activeInstallTarget?.let { def ->
        if (def.id in allInstalledIds && connectionsByIntegration[def.id].isNullOrEmpty()) {
          AlertDialog(
            onDismissRequest = { activeInstallTarget = null },
            title = { Text("${def.name} Installed!") },
            text = { Text("Would you like to connect your account to ${def.name} now to enable workflows?") },
            confirmButton = {
              Button(
                onClick = {
                  activeInstallTarget = null
                  onOpenConnectPlugin(def)
                }
              ) {
                Text("Connect Account")
              }
            },
            dismissButton = {
              TextButton(onClick = { activeInstallTarget = null }) {
                Text("Later")
              }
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

  val connectSheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = connectSheetState,
    containerColor = if (isDark) GlassPanelDark else MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface,
    contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    modifier = Modifier.statusBarsPadding(),
  ) {
    com.example.ui.components.ImeFirstBackHandler()
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .navigationBarsPadding()
          .imePadding()
          .verticalScroll(rememberScrollState())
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PluginOptionsSheet(
  definition: IntegrationDefinition,
  linkedAccounts: List<ConnectedAccount>,
  isInstalled: Boolean,
  logs: List<String>,
  onDismiss: () -> Unit,
  onManageAccount: () -> Unit,
  onViewPermissions: () -> Unit,
  onCheckStatus: () -> Unit,
  onDisconnect: (ConnectedAccount) -> Unit,
  onUninstall: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isDark = isDarkSurfaceTheme()
  val isConnected = linkedAccounts.isNotEmpty()

  val detailSheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = detailSheetState,
    containerColor = if (isDark) GlassPanelDark else MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface,
    contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    modifier = Modifier.statusBarsPadding(),
  ) {
    com.example.ui.components.ImeFirstBackHandler()
    Column(
      modifier = modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .imePadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Top bar row matching Screen 8
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
        Text(
          text = "Plugin Options",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = Color.White,
        )
        IconButton(onClick = {}, modifier = Modifier.size(36.dp)) {
          Icon(Icons.Default.MoreVert, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }

      // Hero icon + name + status matching Screen 8
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        PluginIconTile(definition = definition, size = 64.dp, cornerRadius = 18.dp)
        Text(
          text = definition.name,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = Color.White,
        )
        PluginConnectionStatusDot(
          isConnected = isConnected,
          isInstalled = isInstalled,
          labelOverride = if (isConnected) "Connected" else if (isInstalled) "Installed" else "Not Installed",
        )
      }

      androidx.compose.material3.HorizontalDivider(color = Color(0x287C5CFF))

      // 1. Manage Account
      Surface(
        onClick = onManageAccount,
        shape = RoundedCornerShape(14.dp),
        color = if (isDark) GlassPanelElevatedDark else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
          Text(text = "Manage Account", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        }
      }

      // 2. View Logs
      Surface(
        onClick = onViewPermissions,
        shape = RoundedCornerShape(14.dp),
        color = if (isDark) GlassPanelElevatedDark else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Icon(Icons.Default.Description, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
          Text(text = "View Logs", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        }
      }

      // 3. Update Plugin
      Surface(
        onClick = onCheckStatus,
        shape = RoundedCornerShape(14.dp),
        color = if (isDark) GlassPanelElevatedDark else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
          Text(text = "Update Plugin", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        }
      }

      // 4. Uninstall Plugin (Red in Screen 8)
      Surface(
        onClick = onUninstall,
        shape = RoundedCornerShape(14.dp),
        color = if (isDark) GlassPanelElevatedDark else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Icon(Icons.Default.LinkOff, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(20.dp))
          Text(text = "Uninstall Plugin", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = Color(0xFFEF4444), modifier = Modifier.weight(1f))
        }
      }

      // Cancel button matching Screen 8
      Surface(
        onClick = onDismiss,
        shape = RoundedCornerShape(14.dp),
        color = if (isDark) GlassPanelTranslucentDark else Color.Transparent,
        border = BorderStroke(1.dp, Color(0x337C5CFF)),
        modifier = Modifier.fillMaxWidth().height(48.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text("Cancel", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = Color.White)
        }
      }

      Spacer(Modifier.height(8.dp))
    }
  }
}
