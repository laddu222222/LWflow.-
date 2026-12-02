package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import android.app.DownloadManager
import android.content.Intent
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Webhook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.domain.model.ALL_DISCOVER_TOPICS
import com.example.domain.model.BrowserTabState
import com.example.domain.model.ChromeBookmarkItem
import com.example.domain.model.ChromeDiscoverArticle
import com.example.domain.model.ChromeDownloadItem
import com.example.domain.model.ChromeShortcutItem
import com.example.domain.model.DiscoverFeedTab
import com.example.domain.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.isDarkSurfaceTheme
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassBorderBlue
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassPanelDark
import com.example.ui.theme.GlassPanelElevatedDark
import com.example.ui.theme.GlassPanelTranslucentDark
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.NeonVioletBright

@Composable
internal fun ChromeTopToolbar(
  activeTab: BrowserTabState,
  addressInput: String,
  onAddressChange: (String) -> Unit,
  onSubmitAddress: (String) -> Unit,
  isHomePage: Boolean,
  isBookmarked: Boolean,
  tabCount: Int,
  bookmarksCount: Int,
  historyCount: Int,
  desktopMode: Boolean,
  loadProgress: Int,
  isPageLoading: Boolean,
  onGoHome: () -> Unit,
  onBookmarkAction: () -> Unit,
  onOpenTabs: () -> Unit,
  onGoBack: () -> Unit,
  onGoForward: () -> Unit,
  onReloadOrStop: () -> Unit,
  onNewTab: () -> Unit,
  onNewIncognitoTab: () -> Unit,
  onOpenBookmarks: () -> Unit,
  onOpenHistory: () -> Unit,
  onToggleFindInPage: () -> Unit,
  onToggleDesktopMode: () -> Unit,
  onOpenSiteSettings: () -> Unit,
  onSharePage: () -> Unit,
  onSwitchToAutomation: () -> Unit,
  downloadsCount: Int = 0,
  onOpenDownloads: () -> Unit = {},
) {
  val isDark = isDarkSurfaceTheme()
  var showOverflowMenu by remember { mutableStateOf(false) }

  val toolbarBg =
    if (isDark) GlassPanelTranslucentDark.copy(alpha = 0.92f)
    else MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
  val omniboxBg =
    if (isDark) GlassPanelElevatedDark
    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
  val omniboxBorder =
    if (activeTab.isIncognito) NeonViolet.copy(alpha = 0.7f)
    else if (isDark) GlassBorderSubtle
    else MaterialTheme.colorScheme.outlineVariant

  Surface(
    color = toolbarBg,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        IconButton(
          onClick = onGoHome,
          modifier = Modifier.defaultMinSize(minWidth = 44.dp, minHeight = 48.dp).testTag("chrome_home_button"),
        ) {
          Icon(
            imageVector = Icons.Default.Home,
            contentDescription = "Chrome Home",
            tint = if (isHomePage && isDark) NeonCyan else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
          )
        }

        Surface(
          shape = RoundedCornerShape(24.dp),
          color = omniboxBg,
          border = BorderStroke(1.dp, omniboxBorder),
          modifier =
            Modifier.weight(1f)
              .heightIn(min = 42.dp)
              .testTag("chrome_address_bar"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector =
                when {
                  activeTab.isIncognito -> Icons.Default.PrivacyTip
                  !isHomePage && activeTab.url.startsWith("https://", ignoreCase = true) -> Icons.Default.Lock
                  else -> Icons.Default.Search
                },
              contentDescription = null,
              tint =
                when {
                  activeTab.isIncognito -> NeonVioletBright
                  !isHomePage && isDark -> NeonCyan
                  else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
              modifier = Modifier.size(17.dp),
            )

            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
              if (addressInput.isEmpty()) {
                Text(
                  text = if (activeTab.isIncognito) "Search Incognito or type URL" else "Search or type URL",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              BasicTextField(
                value = addressInput,
                onValueChange = onAddressChange,
                singleLine = true,
                textStyle =
                  MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                  ),
                cursorBrush = SolidColor(if (isDark) NeonCyan else MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { onSubmitAddress(addressInput) }),
                modifier = Modifier.fillMaxWidth().testTag("chrome_address_input"),
              )
            }

            if (addressInput.isNotEmpty()) {
              Box(
                modifier =
                  Modifier.size(24.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) { onAddressChange("") },
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Default.Close,
                  contentDescription = "Clear address",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
        }

        IconButton(
          onClick = onBookmarkAction,
          modifier = Modifier.defaultMinSize(minWidth = 44.dp, minHeight = 48.dp).testTag("chrome_bookmark_button"),
        ) {
          Icon(
            imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
            contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmarks",
            tint =
              when {
                isBookmarked && isDark -> NeonCyan
                isBookmarked -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurfaceVariant
              },
            modifier = Modifier.size(22.dp),
          )
        }

        Box(
          modifier =
            Modifier.defaultMinSize(minWidth = 44.dp, minHeight = 48.dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable(role = Role.Button, onClick = onOpenTabs)
              .testTag("chrome_tabs_button"),
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier =
              Modifier.size(22.dp)
                .border(
                  width = 1.7.dp,
                  color =
                    if (activeTab.isIncognito && isDark) NeonVioletBright
                    else MaterialTheme.colorScheme.onSurface,
                  shape = RoundedCornerShape(6.dp),
                ),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = if (tabCount > 99) ":D" else tabCount.toString(),
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
              fontWeight = FontWeight.Bold,
              color =
                if (activeTab.isIncognito && isDark) NeonVioletBright
                else MaterialTheme.colorScheme.onSurface,
            )
          }
        }

        Box {
          IconButton(
            onClick = { showOverflowMenu = true },
            modifier = Modifier.defaultMinSize(minWidth = 44.dp, minHeight = 48.dp).testTag("chrome_more_button"),
          ) {
            Icon(
              imageVector = Icons.Default.MoreVert,
              contentDescription = "Browser menu",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(22.dp),
            )
          }

          DropdownMenu(
            expanded = showOverflowMenu,
            onDismissRequest = { showOverflowMenu = false },
          ) {
            if (!isHomePage) {
              DropdownMenuItem(
                text = { Text("Back") },
                enabled = activeTab.canGoBack,
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null) },
                onClick = {
                  showOverflowMenu = false
                  onGoBack()
                },
              )
              DropdownMenuItem(
                text = { Text("Forward") },
                enabled = activeTab.canGoForward,
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null) },
                onClick = {
                  showOverflowMenu = false
                  onGoForward()
                },
              )
              DropdownMenuItem(
                text = { Text(if (isPageLoading) "Stop loading" else "Reload") },
                leadingIcon = {
                  Icon(
                    if (isPageLoading) Icons.Default.Close else Icons.Default.Refresh,
                    contentDescription = null,
                  )
                },
                onClick = {
                  showOverflowMenu = false
                  onReloadOrStop()
                },
              )
              HorizontalDivider()
            }
            DropdownMenuItem(
              text = { Text("New tab") },
              leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
              onClick = {
                showOverflowMenu = false
                onNewTab()
              },
            )
            DropdownMenuItem(
              text = { Text("New Incognito tab") },
              leadingIcon = { Icon(Icons.Default.PrivacyTip, contentDescription = null) },
              onClick = {
                showOverflowMenu = false
                onNewIncognitoTab()
              },
            )
            DropdownMenuItem(
              text = { Text("Bookmarks ($bookmarksCount)") },
              leadingIcon = { Icon(Icons.Default.Bookmark, contentDescription = null) },
              onClick = {
                showOverflowMenu = false
                onOpenBookmarks()
              },
            )
            DropdownMenuItem(
              text = { Text("History ($historyCount)") },
              leadingIcon = { Icon(Icons.Default.History, contentDescription = null) },
              onClick = {
                showOverflowMenu = false
                onOpenHistory()
              },
            )
            DropdownMenuItem(
              text = { Text("Downloads ($downloadsCount)") },
              leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) },
              onClick = {
                showOverflowMenu = false
                onOpenDownloads()
              },
            )
            if (!isHomePage) {
              DropdownMenuItem(
                text = { Text("Find in page") },
                leadingIcon = { Icon(Icons.Default.FindInPage, contentDescription = null) },
                onClick = {
                  showOverflowMenu = false
                  onToggleFindInPage()
                },
              )
              DropdownMenuItem(
                text = { Text("Share") },
                leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                onClick = {
                  showOverflowMenu = false
                  onSharePage()
                },
              )
            }
            DropdownMenuItem(
              text = { Text(if (desktopMode) "Mobile site" else "Desktop site") },
              leadingIcon = { Icon(Icons.Default.DesktopWindows, contentDescription = null) },
              onClick = {
                showOverflowMenu = false
                onToggleDesktopMode()
              },
            )
            DropdownMenuItem(
              text = { Text("Site settings & clear data") },
              leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
              onClick = {
                showOverflowMenu = false
                onOpenSiteSettings()
              },
            )
            HorizontalDivider()
            DropdownMenuItem(
              text = { Text("Automation Mode") },
              leadingIcon = {
                Icon(
                  Icons.Default.Webhook,
                  contentDescription = null,
                  tint = if (isDark) NeonCyan else MaterialTheme.colorScheme.primary,
                )
              },
              onClick = {
                showOverflowMenu = false
                onSwitchToAutomation()
              },
            )
          }
        }
      }

      if (isPageLoading && loadProgress in 1..99) {
        LinearProgressIndicator(
          progress = { loadProgress / 100f },
          color = if (isDark) NeonCyan else MaterialTheme.colorScheme.primary,
          trackColor = Color.Transparent,
          modifier = Modifier.fillMaxWidth().height(2.5.dp),
        )
      } else {
        HorizontalDivider(color = if (isDark) GlassBorderSubtle.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant)
      }
    }
  }
}

@Composable
internal fun ChromeHomepageContent(
  isIncognito: Boolean,
  shortcuts: List<ChromeShortcutItem>,
  discoverTab: DiscoverFeedTab,
  discoverState: UiState<List<ChromeDiscoverArticle>>,
  bookmarks: List<ChromeBookmarkItem>,
  hasBottomBarClearance: Boolean,
  onSubmitSearchOrUrl: (String) -> Unit,
  onVoiceSearch: () -> Unit,
  onLensClick: () -> Unit,
  onOpenShortcut: (ChromeShortcutItem) -> Unit,
  onAddShortcutClick: () -> Unit,
  onEditShortcutClick: (ChromeShortcutItem) -> Unit,
  onSelectDiscoverTab: (DiscoverFeedTab) -> Unit,
  onOpenDiscoverSettings: () -> Unit,
  onRefreshDiscover: () -> Unit,
  onToggleBookmarkArticle: (ChromeDiscoverArticle) -> Unit,
  modifier: Modifier = Modifier,
) {
  val isDark = isDarkSurfaceTheme()
  var homeSearchInput by remember { mutableStateOf("") }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val shortcutColumns = if (maxWidth >= 640.dp) 6 else 4
    val gridEntries: List<ChromeShortcutItem?> =
      remember(shortcuts) { shortcuts.map<ChromeShortcutItem, ChromeShortcutItem?> { it } + null }
    val shortcutRows = remember(gridEntries, shortcutColumns) { gridEntries.chunked(shortcutColumns) }

    LazyColumn(
      modifier = Modifier.fillMaxSize().testTag("chrome_homepage_feed"),
      contentPadding =
        PaddingValues(
          start = 16.dp,
          end = 16.dp,
          top = 18.dp,
          bottom = if (hasBottomBarClearance) 108.dp else 24.dp,
        ),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Google Logo + Search Pill
      item(key = "google_hero_search") {
        Column(
          modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          if (isIncognito) {
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = NeonViolet.copy(alpha = 0.22f),
              border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.55f)),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  Icons.Default.PrivacyTip,
                  contentDescription = null,
                  tint = NeonVioletBright,
                  modifier = Modifier.size(14.dp),
                )
                Text(
                  text = "Incognito Mode",
                  style = MaterialTheme.typography.labelSmall,
                  color = NeonVioletBright,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
            Spacer(Modifier.height(10.dp))
          }

          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.fillMaxWidth()
                .drawBehind {
                  if (isDark) {
                    drawCircle(
                      brush =
                        Brush.radialGradient(
                          colors = listOf(NeonViolet.copy(alpha = 0.20f), Color.Transparent),
                          center = Offset(size.width / 2f, size.height / 2f),
                          radius = size.width * 0.34f,
                        )
                    )
                  }
                }
                .padding(vertical = 8.dp),
          ) {
            Text(
              text = "Google",
              fontSize = 42.sp,
              fontWeight = FontWeight.SemiBold,
              letterSpacing = (-1.2).sp,
              color = if (isDark) Color.White else MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.testTag("chrome_google_logo"),
            )
          }

          Spacer(Modifier.height(14.dp))

          val searchBorderBrush =
            if (isDark) {
              Brush.horizontalGradient(
                listOf(NeonViolet.copy(alpha = 0.65f), NeonCyan.copy(alpha = 0.55f))
              )
            } else {
              Brush.horizontalGradient(
                listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), MaterialTheme.colorScheme.outlineVariant)
              )
            }

          Surface(
            shape = RoundedCornerShape(32.dp),
            color = if (isDark) GlassPanelElevatedDark.copy(alpha = 0.94f) else MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, searchBorderBrush),
            shadowElevation = if (isDark) 10.dp else 4.dp,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("chrome_home_search_bar"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = if (isDark) NeonCyan else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
              )
              Spacer(Modifier.width(10.dp))
              Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (homeSearchInput.isEmpty()) {
                  Text(
                    text = "Search Google or type URL",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                BasicTextField(
                  value = homeSearchInput,
                  onValueChange = { homeSearchInput = it },
                  singleLine = true,
                  textStyle =
                    MaterialTheme.typography.bodyLarge.copy(
                      color = MaterialTheme.colorScheme.onSurface,
                      fontSize = 16.sp,
                    ),
                  cursorBrush = SolidColor(if (isDark) NeonCyan else MaterialTheme.colorScheme.primary),
                  keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                  keyboardActions =
                    KeyboardActions(
                      onSearch = {
                        val query = homeSearchInput.trim()
                        if (query.isNotEmpty()) {
                          onSubmitSearchOrUrl(query)
                          homeSearchInput = ""
                        }
                      }
                    ),
                  modifier = Modifier.fillMaxWidth().testTag("chrome_home_search_input"),
                )
              }

              IconButton(
                onClick = onVoiceSearch,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("chrome_home_mic_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.Mic,
                  contentDescription = "Voice search",
                  tint = if (isDark) NeonVioletBright else MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(22.dp),
                )
              }

              IconButton(
                onClick = onLensClick,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("chrome_home_lens_button"),
              ) {
                GoogleLensVectorIcon(
                  tintColor = if (isDark) NeonCyan else MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(22.dp),
                )
              }
            }
          }
        }
      }

      // Quick Shortcuts Grid
      item(key = "quick_shortcuts_grid") {
        Column(
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          shortcutRows.forEach { rowItems ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              rowItems.forEach { shortcut ->
                if (shortcut != null) {
                  ShortcutTile(
                    shortcut = shortcut,
                    onClick = { onOpenShortcut(shortcut) },
                    onLongClick = { onEditShortcutClick(shortcut) },
                    modifier = Modifier.weight(1f),
                  )
                } else {
                  AddShortcutTile(
                    onClick = onAddShortcutClick,
                    modifier = Modifier.weight(1f),
                  )
                }
              }
              repeat(shortcutColumns - rowItems.size) {
                Spacer(Modifier.weight(1f))
              }
            }
          }
        }
      }

      // Discover & Following Header
      item(key = "discover_header") {
        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            DiscoverTabPill(
              label = DiscoverFeedTab.DISCOVER.label,
              selected = discoverTab == DiscoverFeedTab.DISCOVER,
              onClick = { onSelectDiscoverTab(DiscoverFeedTab.DISCOVER) },
              modifier = Modifier.testTag("chrome_discover_tab"),
            )
            DiscoverTabPill(
              label = DiscoverFeedTab.FOLLOWING.label,
              selected = discoverTab == DiscoverFeedTab.FOLLOWING,
              onClick = { onSelectDiscoverTab(DiscoverFeedTab.FOLLOWING) },
              modifier = Modifier.testTag("chrome_following_tab"),
            )
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = onRefreshDiscover,
              modifier = Modifier.defaultMinSize(minWidth = 44.dp, minHeight = 48.dp).testTag("chrome_discover_refresh"),
            ) {
              Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = "Refresh feed",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
            }
            IconButton(
              onClick = onOpenDiscoverSettings,
              modifier = Modifier.defaultMinSize(minWidth = 44.dp, minHeight = 48.dp).testTag("chrome_discover_settings"),
            ) {
              Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "Discover settings",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }

      // Live Discover Stories
      when (discoverState) {
        is UiState.Loading -> {
          item(key = "discover_loading_header") {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            ) {
              CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = if (isDark) NeonCyan else MaterialTheme.colorScheme.primary,
              )
              Text(
                text = "Loading live ${discoverTab.label} stories...",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          items(3, key = { "skeleton_$it" }) {
            Surface(
              shape = RoundedCornerShape(20.dp),
              color = if (isDark) GlassPanelTranslucentDark else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              border = BorderStroke(1.dp, if (isDark) GlassBorderSubtle else MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.fillMaxWidth().height(104.dp),
            ) {}
          }
        }

        is UiState.Error -> {
          item(key = "discover_error") {
            ErrorStateCard(
              message = discoverState.message,
              onRetry = onRefreshDiscover,
            )
          }
        }

        is UiState.Success -> {
          val articles = discoverState.data
          if (articles.isEmpty()) {
            item(key = "discover_empty") {
              EmptyStateCard(
                icon = Icons.Default.Language,
                title = "No topics followed yet",
                message = "Tap Discover Settings to pick news topics and sources for your Following feed.",
                actionLabel = "Choose Topics",
                onAction = onOpenDiscoverSettings,
              )
            }
          } else {
            itemsIndexed(articles, key = { _, item -> item.id }) { idx, article ->
              val isArticleBookmarked = bookmarks.any { it.url.equals(article.url, ignoreCase = true) }
              DiscoverArticleCard(
                article = article,
                featured = idx == 0 && !article.imageUrl.isNullOrBlank(),
                isBookmarked = isArticleBookmarked,
                onClick = { onSubmitSearchOrUrl(article.url) },
                onBookmarkClick = { onToggleBookmarkArticle(article) },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun DiscoverTabPill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isDark = isDarkSurfaceTheme()
  val bg =
    when {
      selected && isDark -> GlassPanelElevatedDark
      selected -> MaterialTheme.colorScheme.primaryContainer
      else -> Color.Transparent
    }
  val border =
    when {
      selected && isDark -> BorderStroke(1.dp, Brush.horizontalGradient(listOf(NeonViolet.copy(alpha = 0.7f), NeonCyan.copy(alpha = 0.6f))))
      selected -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
      else -> BorderStroke(1.dp, if (isDark) GlassBorderSubtle.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant)
    }

  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(999.dp),
    color = bg,
    border = border,
    modifier = modifier.defaultMinSize(minHeight = 40.dp),
  ) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color =
          when {
            selected && isDark -> NeonCyan
            selected -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.onSurfaceVariant
          },
      )
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ShortcutTile(
  shortcut: ChromeShortcutItem,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isDark = isDarkSurfaceTheme()
  val haptics = LocalHapticFeedback.current

  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(16.dp))
        .combinedClickable(
          onClick = onClick,
          onLongClick = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onLongClick()
          },
        )
        .padding(vertical = 4.dp)
        .testTag("chrome_shortcut_${shortcut.brandKey.ifBlank { shortcut.id }}"),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Surface(
      shape = RoundedCornerShape(18.dp),
      color = if (isDark) GlassPanelElevatedDark.copy(alpha = 0.92f) else MaterialTheme.colorScheme.surfaceVariant,
      border =
        BorderStroke(
          1.dp,
          if (isDark) GlassBorderSubtle else MaterialTheme.colorScheme.outlineVariant,
        ),
      shadowElevation = if (isDark) 6.dp else 1.dp,
      modifier = Modifier.size(54.dp),
    ) {
      Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        ShortcutBrandArtwork(shortcut = shortcut)
      }
    }

    Text(
      text = shortcut.title,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      textAlign = TextAlign.Center,
    )
  }
}

@Composable
private fun AddShortcutTile(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isDark = isDarkSurfaceTheme()
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(16.dp))
        .clickable(role = Role.Button, onClick = onClick)
        .padding(vertical = 4.dp)
        .testTag("chrome_add_shortcut_button"),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Surface(
      shape = RoundedCornerShape(18.dp),
      color = if (isDark) GlassPanelDark.copy(alpha = 0.85f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
      border =
        BorderStroke(
          1.dp,
          if (isDark) NeonCyan.copy(alpha = 0.45f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
        ),
      modifier = Modifier.size(54.dp),
    ) {
      Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        Icon(
          imageVector = Icons.Default.Add,
          contentDescription = "Add shortcut",
          tint = if (isDark) NeonCyan else MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(24.dp),
        )
      }
    }

    Text(
      text = "Add shortcut",
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      textAlign = TextAlign.Center,
    )
  }
}

@Composable
private fun ShortcutBrandArtwork(shortcut: ChromeShortcutItem) {
  val key =
    shortcut.brandKey.ifBlank {
      val host = shortcut.url.lowercase()
      when {
        host.contains("youtube.com") || host.contains("youtu.be") -> "youtube"
        host.contains("google.") -> "google"
        host.contains("facebook.com") -> "facebook"
        host.contains("instagram.com") -> "instagram"
        host.contains("wikipedia.org") -> "wikipedia"
        else -> ""
      }
    }

  when (key) {
    "youtube" -> {
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFFFF0033),
        modifier = Modifier.size(width = 32.dp, height = 22.dp),
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val cx = size.width * 0.52f
          val cy = size.height / 2f
          val r = size.height * 0.27f
          val path =
            Path().apply {
              moveTo(cx - r * 0.65f, cy - r)
              lineTo(cx + r * 1.05f, cy)
              lineTo(cx - r * 0.65f, cy + r)
              close()
            }
          drawPath(path, color = Color.White)
        }
      }
    }

    "google" -> {
      Canvas(modifier = Modifier.size(26.dp)) {
        val stroke = Stroke(width = size.minDimension * 0.20f, cap = StrokeCap.Butt)
        val inset = size.minDimension * 0.10f
        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
        drawArc(
          color = Color(0xFFEA4335),
          startAngle = 200f,
          sweepAngle = 115f,
          useCenter = false,
          topLeft = Offset(inset, inset),
          size = arcSize,
          style = stroke,
        )
        drawArc(
          color = Color(0xFFFBBC05),
          startAngle = 140f,
          sweepAngle = 60f,
          useCenter = false,
          topLeft = Offset(inset, inset),
          size = arcSize,
          style = stroke,
        )
        drawArc(
          color = Color(0xFF34A853),
          startAngle = 42f,
          sweepAngle = 98f,
          useCenter = false,
          topLeft = Offset(inset, inset),
          size = arcSize,
          style = stroke,
        )
        drawArc(
          color = Color(0xFF4285F4),
          startAngle = -15f,
          sweepAngle = 57f,
          useCenter = false,
          topLeft = Offset(inset, inset),
          size = arcSize,
          style = stroke,
        )
        drawLine(
          color = Color(0xFF4285F4),
          start = Offset(size.width * 0.52f, size.height * 0.5f),
          end = Offset(size.width - inset, size.height * 0.5f),
          strokeWidth = size.minDimension * 0.19f,
        )
      }
    }

    "facebook" -> {
      Surface(
        shape = CircleShape,
        color = Color(0xFF1877F2),
        modifier = Modifier.size(28.dp),
      ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
          Text(
            text = "f",
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
          )
        }
      }
    }

    "instagram" -> {
      Box(
        modifier =
          Modifier.size(28.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
              Brush.linearGradient(
                listOf(Color(0xFFF58529), Color(0xFFDD2A7B), Color(0xFF8134AF), Color(0xFF515BD4))
              )
            ),
        contentAlignment = Alignment.Center,
      ) {
        Canvas(modifier = Modifier.size(18.dp)) {
          val stroke = Stroke(width = 2.dp.toPx())
          drawRoundRect(
            color = Color.White,
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            style = stroke,
          )
          drawCircle(
            color = Color.White,
            radius = size.minDimension * 0.23f,
            style = stroke,
          )
          drawCircle(
            color = Color.White,
            radius = 1.3.dp.toPx(),
            center = Offset(size.width * 0.77f, size.height * 0.23f),
          )
        }
      }
    }

    "wikipedia" -> {
      Surface(
        shape = CircleShape,
        color = Color.White,
        modifier = Modifier.size(28.dp),
      ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
          Text(
            text = "W",
            color = Color(0xFF111827),
            fontSize = 16.sp,
            fontFamily = com.example.ui.theme.TimesNewRomanFontFamily,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }

    else -> {
      val host = runCatching { Uri.parse(shortcut.url).host }.getOrNull().orEmpty()
      val faviconUrl =
        if (host.isNotBlank()) "https://www.google.com/s2/favicons?domain=$host&sz=64" else null
      val initial = shortcut.title.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "W"
      if (faviconUrl != null) {
        SubcomposeAsyncImage(
          model = faviconUrl,
          contentDescription = shortcut.title,
          contentScale = ContentScale.Fit,
          modifier = Modifier.size(26.dp).clip(RoundedCornerShape(6.dp)),
          loading = {
            Text(initial, fontWeight = FontWeight.Bold, color = NeonCyan, fontSize = 16.sp)
          },
          error = {
            Text(initial, fontWeight = FontWeight.Bold, color = NeonCyan, fontSize = 16.sp)
          },
        )
      } else {
        Text(initial, fontWeight = FontWeight.Bold, color = NeonCyan, fontSize = 16.sp)
      }
    }
  }
}

@Composable
private fun GoogleLensVectorIcon(
  tintColor: Color,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val strokeWidth = 2.dp.toPx()
    val w = size.width
    val h = size.height
    val corner = w * 0.28f

    // Top-left bracket
    drawLine(tintColor, Offset(w * 0.14f, h * 0.38f), Offset(w * 0.14f, h * 0.22f), strokeWidth, StrokeCap.Round)
    drawLine(tintColor, Offset(w * 0.14f, h * 0.22f), Offset(w * 0.14f + corner * 0.7f, h * 0.22f), strokeWidth, StrokeCap.Round)
    // Top-right bracket
    drawLine(tintColor, Offset(w * 0.62f, h * 0.22f), Offset(w * 0.86f, h * 0.22f), strokeWidth, StrokeCap.Round)
    drawLine(tintColor, Offset(w * 0.86f, h * 0.22f), Offset(w * 0.86f, h * 0.38f), strokeWidth, StrokeCap.Round)
    // Bottom-left bracket
    drawLine(tintColor, Offset(w * 0.14f, h * 0.62f), Offset(w * 0.14f, h * 0.78f), strokeWidth, StrokeCap.Round)
    drawLine(tintColor, Offset(w * 0.14f, h * 0.78f), Offset(w * 0.38f, h * 0.78f), strokeWidth, StrokeCap.Round)
    // Bottom-right dot + center lens circle
    drawCircle(tintColor, radius = w * 0.16f, center = Offset(w * 0.5f, h * 0.5f), style = Stroke(strokeWidth))
    drawCircle(tintColor, radius = w * 0.08f, center = Offset(w * 0.78f, h * 0.76f))
  }
}

@Composable
private fun DiscoverArticleCard(
  article: ChromeDiscoverArticle,
  featured: Boolean,
  isBookmarked: Boolean,
  onClick: () -> Unit,
  onBookmarkClick: () -> Unit,
) {
  val isDark = isDarkSurfaceTheme()
  val cardColor =
    if (isDark) GlassPanelTranslucentDark
    else MaterialTheme.colorScheme.surface
  val cardBorder =
    if (isDark) GlassBorderSubtle
    else MaterialTheme.colorScheme.outlineVariant

  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(20.dp),
    color = cardColor,
    border = BorderStroke(1.dp, cardBorder),
    shadowElevation = if (isDark) 6.dp else 1.dp,
    modifier = Modifier.fillMaxWidth().testTag("chrome_discover_card"),
  ) {
    if (featured && !article.imageUrl.isNullOrBlank()) {
      Column(modifier = Modifier.fillMaxWidth()) {
        SubcomposeAsyncImage(
          model = article.imageUrl,
          contentDescription = article.title,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxWidth().height(184.dp),
          loading = {
            Box(
              modifier = Modifier.fillMaxSize().background(if (isDark) GlassPanelElevatedDark else MaterialTheme.colorScheme.surfaceVariant),
              contentAlignment = Alignment.Center,
            ) {
              CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            }
          },
          error = {
            Box(
              modifier = Modifier.fillMaxSize().background(if (isDark) GlassPanelElevatedDark else MaterialTheme.colorScheme.surfaceVariant),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(28.dp))
            }
          },
        )
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = article.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
          )
          DiscoverArticleMetaRow(
            article = article,
            isBookmarked = isBookmarked,
            onBookmarkClick = onBookmarkClick,
          )
        }
      }
    } else {
      Row(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = article.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
          )
          DiscoverArticleMetaRow(
            article = article,
            isBookmarked = isBookmarked,
            onBookmarkClick = onBookmarkClick,
          )
        }

        if (!article.imageUrl.isNullOrBlank()) {
          SubcomposeAsyncImage(
            model = article.imageUrl,
            contentDescription = article.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(92.dp).clip(RoundedCornerShape(14.dp)),
            loading = {
              Box(
                modifier = Modifier.fillMaxSize().background(if (isDark) GlassPanelElevatedDark else MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
              ) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
              }
            },
            error = {
              DiscoverSourceThumbFallback(article.source)
            },
          )
        } else {
          DiscoverSourceThumbFallback(article.source)
        }
      }
    }
  }
}

@Composable
private fun DiscoverSourceThumbFallback(source: String) {
  val isDark = isDarkSurfaceTheme()
  val initial = source.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "N"
  Box(
    modifier =
      Modifier.size(72.dp)
        .clip(RoundedCornerShape(14.dp))
        .background(
          Brush.linearGradient(
            listOf(
              NeonViolet.copy(alpha = if (isDark) 0.28f else 0.16f),
              ElectricBlue.copy(alpha = if (isDark) 0.24f else 0.12f),
            )
          )
        )
        .border(1.dp, if (isDark) GlassBorderSubtle else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = initial,
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Bold,
      color = if (isDark) NeonCyan else MaterialTheme.colorScheme.primary,
    )
  }
}

@Composable
private fun DiscoverArticleMetaRow(
  article: ChromeDiscoverArticle,
  isBookmarked: Boolean,
  onBookmarkClick: () -> Unit,
) {
  val isDark = isDarkSurfaceTheme()
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      modifier = Modifier.weight(1f),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (isDark) NeonViolet.copy(alpha = 0.20f) else MaterialTheme.colorScheme.primaryContainer,
      ) {
        Text(
          text = article.source,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Medium,
          color = if (isDark) NeonCyan else MaterialTheme.colorScheme.primary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
      }
      Text(
        text = "• ${article.publishedLabel}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
    }

    IconButton(
      onClick = onBookmarkClick,
      modifier = Modifier.size(36.dp),
    ) {
      Icon(
        imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
        contentDescription = if (isBookmarked) "Remove bookmark" else "Save article bookmark",
        tint = if (isBookmarked && isDark) NeonCyan else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
internal fun ChromeShortcutEditorDialog(
  existingShortcut: ChromeShortcutItem?,
  onDismiss: () -> Unit,
  onSave: (title: String, url: String) -> Unit,
  onDelete: ((ChromeShortcutItem) -> Unit)? = null,
) {
  var title by remember(existingShortcut?.id) { mutableStateOf(existingShortcut?.title.orEmpty()) }
  var url by remember(existingShortcut?.id) { mutableStateOf(existingShortcut?.url ?: "https://") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(if (existingShortcut == null) Icons.Default.Add else Icons.Default.Edit, contentDescription = null)
        Text(if (existingShortcut == null) "Add Shortcut" else "Edit Shortcut")
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Name") },
          placeholder = { Text("e.g. GitHub") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("chrome_shortcut_name_input"),
        )
        OutlinedTextField(
          value = url,
          onValueChange = { url = it },
          label = { Text("URL") },
          placeholder = { Text("https://github.com") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("chrome_shortcut_url_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(title, url) },
        enabled = url.trim().length > 3,
        modifier = Modifier.testTag("chrome_shortcut_save_button"),
      ) {
        Text("Save")
      }
    },
    dismissButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (existingShortcut != null && onDelete != null) {
          TextButton(
            onClick = { onDelete(existingShortcut) },
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.testTag("chrome_shortcut_delete_button"),
          ) {
            Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Remove")
          }
        }
        TextButton(onClick = onDismiss) { Text("Cancel") }
      }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChromeDiscoverSettingsDialog(
  selectedTopics: Set<String>,
  onToggleTopic: (String) -> Unit,
  onResetShortcuts: () -> Unit,
  onRefreshFeed: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Default.Tune, contentDescription = null)
        Text("Discover & Feed Settings")
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Select topics to follow in your live Following & Discover news feeds:",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          ALL_DISCOVER_TOPICS.forEach { topic ->
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(8.dp))
                  .clickable { onToggleTopic(topic) }
                  .padding(vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Checkbox(
                checked = topic in selectedTopics,
                onCheckedChange = { onToggleTopic(topic) },
              )
              Spacer(Modifier.width(6.dp))
              Text(topic, style = MaterialTheme.typography.bodyMedium)
            }
          }
        }
        OutlinedButton(
          onClick = {
            onResetShortcuts()
            onDismiss()
          },
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text("Restore Default Quick Shortcuts")
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onRefreshFeed()
          onDismiss()
        }
      ) {
        Text("Done")
      }
    },
  )
}

@Composable
internal fun ChromeDownloadsDialog(
  downloads: List<ChromeDownloadItem>,
  onRemoveDownload: (String) -> Unit,
  onOpenSystemDownloads: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Default.Download, contentDescription = null)
        Text("Downloads (${downloads.size})")
      }
    },
    text = {
      if (downloads.isEmpty()) {
        Text(
          text = "No downloads yet. Files downloaded from websites in LWflow Chrome are queued via Android DownloadManager and appear here.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        Column(
          modifier = Modifier.heightIn(max = 360.dp).fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            itemsIndexed(downloads, key = { _, d -> d.id }) { _, item ->
              val sizeText =
                if (item.contentLengthBytes > 0L) {
                  val kb = (item.contentLengthBytes / 1024L).coerceAtLeast(1L)
                  if (kb >= 1024L) "${kb / 1024L} MB" else "$kb KB"
                } else {
                  "Unknown size"
                }
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth().testTag("chrome_download_row_${item.id}"),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    Icons.Default.Download,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(Modifier.width(8.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      item.fileName,
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.SemiBold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      "${item.status} • $sizeText • ${item.mimeType}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  IconButton(
                    onClick = { onRemoveDownload(item.id) },
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                  ) {
                    Icon(
                      Icons.Default.DeleteOutline,
                      contentDescription = "Remove download record",
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onOpenSystemDownloads,
        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("chrome_open_system_downloads_button"),
      ) {
        Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Android Downloads")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    },
  )
}
