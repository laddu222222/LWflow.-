package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.Webhook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.domain.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.JsonCodeBlock
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.HttpTestUiState
import com.example.ui.viewmodel.WorkspaceDashboardSnapshot
import org.json.JSONObject
import java.net.URLEncoder
import java.util.UUID

private data class BrowserTabState(
  val id: String = UUID.randomUUID().toString(),
  val url: String = "https://example.com",
  val title: String = "Example Domain",
  val isIncognito: Boolean = false,
)

private data class BrowserBookmark(
  val title: String,
  val url: String,
)

private data class BrowserHistoryEntry(
  val title: String,
  val url: String,
  val visitedAtEpochMs: Long = System.currentTimeMillis(),
)

private val browserShortcuts =
  listOf(
    BrowserBookmark("Example", "https://example.com"),
    BrowserBookmark("Developer Android", "https://developer.android.com"),
    BrowserBookmark("GitHub", "https://github.com"),
    BrowserBookmark("Wikipedia", "https://en.m.wikipedia.org"),
    BrowserBookmark("HTTPBin", "https://httpbin.org"),
  )

private fun resolveBrowserInput(raw: String): String {
  val trimmed = raw.trim()
  if (trimmed.isEmpty()) return "https://example.com"
  return when {
    trimmed.startsWith("https://", ignoreCase = true) ||
      trimmed.startsWith("http://", ignoreCase = true) -> trimmed
    trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
    else -> "https://www.google.com/search?q=${URLEncoder.encode(trimmed, "UTF-8")}"
  }
}

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChromeAutomationScreen(
  dashboardState: UiState<WorkspaceDashboardSnapshot>,
  httpTestState: HttpTestUiState,
  isSavingRelay: Boolean = false,
  onRunHttpTest: (
    url: String,
    method: String,
    headersRaw: String,
    bodyPayload: String,
    authType: String,
    secretValue: String,
  ) -> Unit,
  onSaveRelayConnector: (
    workspaceId: String,
    name: String,
    description: String,
    connectorType: String,
    baseUrl: String,
    httpMethod: String,
    authType: String,
    headersSummary: String,
    samplePayload: String,
    published: Boolean,
    secretToken: String,
    onSaved: () -> Unit,
  ) -> Unit,
  onDeleteRelayConnector: (String) -> Unit = {},
  onCopied: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current

  // Mode switcher: 0 = Browser, 1 = Automation
  var chromeMode by remember { mutableIntStateOf(0) }

  // Multi-tab interactive browser state
  val tabs = remember { mutableStateListOf(BrowserTabState()) }
  var activeTabIndex by remember { mutableIntStateOf(0) }
  val activeTab = tabs.getOrElse(activeTabIndex) { BrowserTabState() }

  var addressInput by remember(activeTab.id, activeTab.url) { mutableStateOf(activeTab.url) }
  var loadProgress by remember { mutableIntStateOf(100) }
  var isPageLoading by remember { mutableStateOf(false) }
  var desktopMode by remember { mutableStateOf(false) }
  var showFindBar by remember { mutableStateOf(false) }
  var findQuery by remember { mutableStateOf("") }
  var showOverflowMenu by remember { mutableStateOf(false) }
  var showTabsDialog by remember { mutableStateOf(false) }
  var showBookmarksDialog by remember { mutableStateOf(false) }
  var showHistoryDialog by remember { mutableStateOf(false) }

  val bookmarks = remember { mutableStateListOf(*browserShortcuts.toTypedArray()) }
  val history = remember { mutableStateListOf<BrowserHistoryEntry>() }
  var webViewRef by remember { mutableStateOf<WebView?>(null) }

  // Controlled DOM extraction + Bitmap capture state
  var extractedDomJson by remember { mutableStateOf<String?>(null) }
  var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }

  // Remote Relay Bridge state
  var relayName by remember { mutableStateOf("Chrome Extension Relay") }
  var relayUrl by remember { mutableStateOf("https://httpbin.org/post") }
  var targetUrl by remember(activeTab.url) { mutableStateOf(activeTab.url) }
  var selectedAction by remember { mutableStateOf("extract_dom") }
  var bearerToken by remember { mutableStateOf("") }
  var showRelayConfirmDialog by remember { mutableStateOf(false) }

  val relayPayload =
    remember(selectedAction, targetUrl) {
      JSONObject()
        .put("source", "lwflow_chrome_relay")
        .put("action", selectedAction)
        .put("targetUrl", targetUrl.trim())
        .put("captureMetadata", true)
        .toString(2)
    }

  val isBookmarked = bookmarks.any { it.url.equals(activeTab.url, ignoreCase = true) }

  fun navigateActiveTab(rawInput: String) {
    val resolved = resolveBrowserInput(rawInput)
    addressInput = resolved
    if (activeTabIndex in tabs.indices) {
      tabs[activeTabIndex] = tabs[activeTabIndex].copy(url = resolved)
    }
    webViewRef?.loadUrl(resolved)
  }

  Column(modifier = modifier.fillMaxSize()) {
    TopAppBar(
      title = { Text("Chrome Workspace", fontWeight = FontWeight.Bold) },
      actions = {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.padding(end = 12.dp)) {
          SegmentedButton(
            selected = chromeMode == 0,
            onClick = { chromeMode = 0 },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            modifier = Modifier.testTag("chrome_mode_browser"),
          ) {
            Text("Browser", maxLines = 1)
          }
          SegmentedButton(
            selected = chromeMode == 1,
            onClick = { chromeMode = 1 },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            modifier = Modifier.testTag("chrome_mode_automation"),
          ) {
            Text("Automation", maxLines = 1)
          }
        }
      },
    )

    if (chromeMode == 0) {
      // =====================================================================
      // INTERACTIVE MOBILE BROWSER MODE
      // =====================================================================
      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            OutlinedTextField(
              value = addressInput,
              onValueChange = { addressInput = it },
              placeholder = { Text("Search or enter URL") },
              leadingIcon = {
                Icon(
                  if (activeTab.isIncognito) Icons.Default.PrivacyTip else Icons.Default.Search,
                  contentDescription = null,
                  tint = if (activeTab.isIncognito) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                )
              },
              trailingIcon = {
                IconButton(onClick = { navigateActiveTab(addressInput) }) {
                  Icon(Icons.Default.PlayArrow, contentDescription = "Go")
                }
              },
              singleLine = true,
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
              keyboardActions = KeyboardActions(onGo = { navigateActiveTab(addressInput) }),
              shape = RoundedCornerShape(24.dp),
              modifier = Modifier.weight(1f).testTag("chrome_address_bar"),
            )

            Surface(
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              modifier = Modifier.defaultMinSize(minWidth = 40.dp, minHeight = 40.dp).clickable { showTabsDialog = true }.testTag("chrome_tabs_button"),
            ) {
              Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                Text("${tabs.size}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
              }
            }

            Box {
              IconButton(
                onClick = { showOverflowMenu = true },
                modifier = Modifier.testTag("chrome_more_button"),
              ) {
                Icon(Icons.Default.MoreVert, contentDescription = "Browser menu")
              }
              DropdownMenu(expanded = showOverflowMenu, onDismissRequest = { showOverflowMenu = false }) {
                DropdownMenuItem(
                  text = { Text("New Tab") },
                  leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
                  onClick = {
                    showOverflowMenu = false
                    tabs.add(BrowserTabState(url = "https://example.com", title = "New Tab", isIncognito = false))
                    activeTabIndex = tabs.lastIndex
                  },
                )
                DropdownMenuItem(
                  text = { Text("New Incognito Tab") },
                  leadingIcon = { Icon(Icons.Default.PrivacyTip, contentDescription = null) },
                  onClick = {
                    showOverflowMenu = false
                    tabs.add(BrowserTabState(url = "https://example.com", title = "Incognito", isIncognito = true))
                    activeTabIndex = tabs.lastIndex
                  },
                )
                DropdownMenuItem(
                  text = { Text(if (isBookmarked) "Remove Bookmark" else "Bookmark Page") },
                  leadingIcon = { Icon(if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, contentDescription = null) },
                  onClick = {
                    showOverflowMenu = false
                    if (isBookmarked) {
                      bookmarks.removeAll { it.url.equals(activeTab.url, ignoreCase = true) }
                    } else {
                      bookmarks.add(0, BrowserBookmark(activeTab.title.ifBlank { activeTab.url }, activeTab.url))
                    }
                  },
                )
                DropdownMenuItem(
                  text = { Text("Bookmarks (${bookmarks.size})") },
                  leadingIcon = { Icon(Icons.Default.Bookmark, contentDescription = null) },
                  onClick = {
                    showOverflowMenu = false
                    showBookmarksDialog = true
                  },
                )
                DropdownMenuItem(
                  text = { Text("History (${history.size})") },
                  leadingIcon = { Icon(Icons.Default.History, contentDescription = null) },
                  onClick = {
                    showOverflowMenu = false
                    showHistoryDialog = true
                  },
                )
                DropdownMenuItem(
                  text = { Text("Find in Page") },
                  leadingIcon = { Icon(Icons.Default.FindInPage, contentDescription = null) },
                  onClick = {
                    showOverflowMenu = false
                    showFindBar = !showFindBar
                  },
                )
                DropdownMenuItem(
                  text = { Text(if (desktopMode) "Mobile Site" else "Desktop Site") },
                  leadingIcon = { Icon(Icons.Default.DesktopWindows, contentDescription = null) },
                  onClick = {
                    showOverflowMenu = false
                    desktopMode = !desktopMode
                    webViewRef?.let { wv ->
                      wv.settings.userAgentString =
                        if (desktopMode) {
                          "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
                        } else {
                          null
                        }
                      wv.settings.useWideViewPort = desktopMode
                      wv.settings.loadWithOverviewMode = desktopMode
                      wv.reload()
                    }
                  },
                )
                DropdownMenuItem(
                  text = { Text("Share Page") },
                  leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                  onClick = {
                    showOverflowMenu = false
                    val shareIntent =
                      Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, activeTab.title)
                        putExtra(Intent.EXTRA_TEXT, activeTab.url)
                      }
                    context.startActivity(Intent.createChooser(shareIntent, "Share URL"))
                  },
                )
              }
            }
          }

          // Quick Homepage Shortcuts strip
          LazyRow(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            items(browserShortcuts) { shortcut ->
              FilterChip(
                selected = activeTab.url.startsWith(shortcut.url),
                onClick = { navigateActiveTab(shortcut.url) },
                label = { Text(shortcut.title, maxLines = 1) },
              )
            }
          }

          AnimatedVisibility(visible = showFindBar) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              OutlinedTextField(
                value = findQuery,
                onValueChange = { q ->
                  findQuery = q
                  webViewRef?.findAllAsync(q)
                },
                label = { Text("Find in page") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
              IconButton(onClick = { webViewRef?.findNext(true) }) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next match")
              }
              IconButton(
                onClick = {
                  webViewRef?.clearMatches()
                  findQuery = ""
                  showFindBar = false
                }
              ) {
                Icon(Icons.Default.Close, contentDescription = "Close find")
              }
            }
          }

          if (isPageLoading && loadProgress in 1..99) {
            LinearProgressIndicator(
              progress = { loadProgress / 100f },
              modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            )
          }
        }
      }

      // Live Android WebView
      Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        AndroidView(
          factory = { ctx ->
            WebView(ctx).apply {
              settings.javaScriptEnabled = true
              settings.domStorageEnabled = !activeTab.isIncognito
              settings.builtInZoomControls = true
              settings.displayZoomControls = false
              CookieManager.getInstance().setAcceptCookie(!activeTab.isIncognito)
              webChromeClient =
                object : WebChromeClient() {
                  override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    loadProgress = newProgress
                    isPageLoading = newProgress < 100
                  }

                  override fun onReceivedTitle(view: WebView?, title: String?) {
                    if (!title.isNullOrBlank() && activeTabIndex in tabs.indices) {
                      tabs[activeTabIndex] = tabs[activeTabIndex].copy(title = title)
                    }
                  }
                }
              webViewClient =
                object : WebViewClient() {
                  override fun onPageFinished(view: WebView?, url: String?) {
                    isPageLoading = false
                    if (!url.isNullOrBlank() && activeTabIndex in tabs.indices) {
                      val title = view?.title?.takeIf { it.isNotBlank() } ?: url
                      tabs[activeTabIndex] = tabs[activeTabIndex].copy(url = url, title = title)
                      addressInput = url
                      if (!activeTab.isIncognito &&
                        history.firstOrNull()?.url != url
                      ) {
                        history.add(0, BrowserHistoryEntry(title = title, url = url))
                        if (history.size > 40) history.removeAt(history.lastIndex)
                      }
                    }
                  }

                  override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                    if (url != null && !url.startsWith("http://") && !url.startsWith("https://")) {
                      try {
                        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                      } catch (_: Exception) {
                      }
                      return true
                    }
                    return false
                  }
                }
              loadUrl(activeTab.url)
              webViewRef = this
            }
          },
          update = { wv ->
            webViewRef = wv
            if (wv.url != null && wv.url != activeTab.url && !isPageLoading) {
              wv.loadUrl(activeTab.url)
            }
          },
          modifier = Modifier.fillMaxSize().testTag("chrome_webview"),
        )
      }

      // Bottom Browser Navigation Bar
      HorizontalDivider()
      Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(onClick = { webViewRef?.goBack() }, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
          IconButton(onClick = { webViewRef?.goForward() }, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Forward")
          }
          IconButton(onClick = { navigateActiveTab("https://example.com") }, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)) {
            Icon(Icons.Default.Home, contentDescription = "Home")
          }
          IconButton(
            onClick = {
              if (isPageLoading) webViewRef?.stopLoading() else webViewRef?.reload()
            },
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
          ) {
            Icon(if (isPageLoading) Icons.Default.Close else Icons.Default.Refresh, contentDescription = "Reload")
          }
          IconButton(
            onClick = {
              val nextState = !isBookmarked
              if (nextState) {
                bookmarks.add(0, BrowserBookmark(activeTab.title.ifBlank { activeTab.url }, activeTab.url))
              } else {
                bookmarks.removeAll { it.url.equals(activeTab.url, ignoreCase = true) }
              }
            },
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
          ) {
            Icon(
              if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
              contentDescription = "Toggle bookmark",
              tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      // =====================================================================
      // CONTROLLED BROWSER AUTOMATION & RELAY MODE
      // =====================================================================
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
          val chromeRelays =
            remember(data.customIntegrations) {
              data.customIntegrations.filter {
                it.name.contains("chrome", ignoreCase = true) ||
                  it.connectorType.contains("browser", ignoreCase = true) ||
                  it.connectorType.contains("webhook", ignoreCase = true)
              }
            }

          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
              modifier = Modifier.widthIn(max = 880.dp).fillMaxSize(),
              contentPadding = PaddingValues(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              // Controlled on-device DOM inspector & visual snapshot
              item {
                Card(
                  modifier = Modifier.fillMaxWidth(),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
                ) {
                  Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                      Spacer(Modifier.width(8.dp))
                      Column(modifier = Modifier.weight(1f)) {
                        Text("Active Browser Session Inspector", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Current tab: ${activeTab.title} (${activeTab.url})", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                      }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                      Button(
                        onClick = {
                          val wv = webViewRef
                          if (wv != null) {
                            wv.evaluateJavascript(
                              """
                              (function(){
                                return JSON.stringify({
                                  title: document.title || '',
                                  url: window.location.href || '',
                                  linksCount: document.querySelectorAll('a').length,
                                  headingsCount: document.querySelectorAll('h1,h2,h3').length,
                                  formsCount: document.querySelectorAll('form').length,
                                  textPreview: (document.body && document.body.innerText ? document.body.innerText : '').slice(0, 400)
                                });
                              })();
                              """.trimIndent()
                            ) { raw ->
                              extractedDomJson = raw ?: "{\"status\":\"no_dom_response\"}"
                            }
                          } else {
                            extractedDomJson =
                              JSONObject()
                                .put("status", "webview_not_initialized")
                                .put("note", "Open the Browser tab first to load a page, then extract DOM metadata.")
                                .toString(2)
                          }
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp).testTag("chrome_extract_dom_button"),
                      ) {
                        Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Inspect DOM")
                      }

                      OutlinedButton(
                        onClick = {
                          val wv = webViewRef
                          if (wv != null && wv.width > 0 && wv.height > 0) {
                            val bmp = Bitmap.createBitmap(wv.width.coerceAtMost(1080), wv.height.coerceAtMost(1440), Bitmap.Config.ARGB_8888)
                            val canvas = Canvas(bmp)
                            wv.draw(canvas)
                            capturedBitmap = bmp
                          }
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp).testTag("chrome_capture_snapshot_button"),
                      ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Capture Snapshot")
                      }
                    }

                    extractedDomJson?.let { dom ->
                      JsonCodeBlock(title = "EXTRACTED DOM METADATA", code = dom, onCopied = onCopied)
                    }

                    capturedBitmap?.let { bmp ->
                      Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                        Image(
                          bitmap = bmp.asImageBitmap(),
                          contentDescription = "Captured WebView snapshot",
                          contentScale = ContentScale.Crop,
                          modifier = Modifier.fillMaxWidth().height(180.dp),
                        )
                      }
                    }
                  }
                }
              }

              // Chrome HTTPS Relay Bridge configuration
              item {
                Card(
                  modifier = Modifier.fillMaxWidth(),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                  Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Configure Chrome Relay Endpoint", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                      value = relayName,
                      onValueChange = { relayName = it },
                      label = { Text("Relay Name") },
                      singleLine = true,
                      modifier = Modifier.fillMaxWidth().testTag("chrome_relay_name_input"),
                    )
                    OutlinedTextField(
                      value = relayUrl,
                      onValueChange = { relayUrl = it },
                      label = { Text("HTTPS Relay Webhook URL") },
                      singleLine = true,
                      modifier = Modifier.fillMaxWidth().testTag("chrome_relay_url_input"),
                    )
                    OutlinedTextField(
                      value = targetUrl,
                      onValueChange = { targetUrl = it },
                      label = { Text("Target Browser Tab URL") },
                      singleLine = true,
                      modifier = Modifier.fillMaxWidth().testTag("chrome_target_url_input"),
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      items(listOf("extract_dom", "capture_screenshot", "fill_form", "run_macro")) { action ->
                        FilterChip(
                          selected = selectedAction == action,
                          onClick = { selectedAction = action },
                          label = { Text(action) },
                        )
                      }
                    }
                    OutlinedTextField(
                      value = bearerToken,
                      onValueChange = { bearerToken = it },
                      label = { Text("Optional Relay Bearer Token (Keystore encrypted)") },
                      visualTransformation = PasswordVisualTransformation(),
                      singleLine = true,
                      modifier = Modifier.fillMaxWidth(),
                    )
                    JsonCodeBlock(
                      title = "CHROME RELAY COMMAND PAYLOAD",
                      code = relayPayload,
                      onCopied = onCopied,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                      OutlinedButton(
                        onClick = { showRelayConfirmDialog = true },
                        enabled = !httpTestState.isRunning && relayUrl.isNotBlank(),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("chrome_test_relay_button"),
                      ) {
                        if (httpTestState.isRunning) {
                          CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                          Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text("Run Relay")
                      }
                      Button(
                        onClick = {
                          onSaveRelayConnector(
                            data.activeWorkspace.workspaceId,
                            relayName,
                            "Chrome browser relay action: $selectedAction",
                            "browser_relay",
                            relayUrl,
                            "POST",
                            if (bearerToken.isNotBlank()) "bearer" else "none",
                            "Content-Type: application/json",
                            relayPayload,
                            false,
                            bearerToken,
                          ) { bearerToken = "" }
                        },
                        enabled = !isSavingRelay && relayName.isNotBlank() && relayUrl.isNotBlank(),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("chrome_save_relay_button"),
                      ) {
                        if (isSavingRelay) {
                          CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        } else {
                          Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(if (isSavingRelay) "Saving..." else "Save Relay")
                      }
                    }
                  }
                }
              }

              httpTestState.preview?.let { preview ->
                item {
                  Card(
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                  ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Text("Last Chrome Relay Test", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        StatusPill(
                          label = if (preview.succeeded) "HTTP ${preview.statusCode} • ${preview.durationMs}ms" else "Failed",
                          tone = if (preview.succeeded) PillTone.SUCCESS else PillTone.ERROR,
                        )
                      }
                      JsonCodeBlock(
                        title = "RELAY RESPONSE",
                        code = preview.responseBody.ifBlank { preview.errorMessage.orEmpty() },
                        onCopied = onCopied,
                      )
                    }
                  }
                }
              }

              item {
                Text(
                  text = "Saved Browser & Webhook Relays (${chromeRelays.size})",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.SemiBold,
                )
              }

              if (chromeRelays.isEmpty()) {
                item {
                  EmptyStateCard(
                    icon = Icons.Default.Webhook,
                    title = "No Chrome relays saved yet",
                    message = "Save a Chrome extension or headless browser webhook above to reuse it across workflows.",
                  )
                }
              } else {
                items(chromeRelays, key = { it.customId }) { item ->
                  Card(
                    onClick = {
                      relayName = item.name
                      relayUrl = item.baseUrl
                    },
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(14.dp),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                          Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                          StatusPill(label = item.httpMethod, tone = PillTone.PRIMARY)
                        }
                        Text(item.baseUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        if (item.description.isNotBlank()) {
                          Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                      }
                      IconButton(onClick = { onDeleteRelayConnector(item.customId) }) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete relay")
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

  // Tabs Modal
  if (showTabsDialog) {
    AlertDialog(
      onDismissRequest = { showTabsDialog = false },
      title = { Text("Browser Tabs (${tabs.size})") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          tabs.forEachIndexed { idx, tab ->
            Surface(
              onClick = {
                activeTabIndex = idx
                showTabsDialog = false
              },
              color =
                if (idx == activeTabIndex) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant,
              shape = RoundedCornerShape(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  if (tab.isIncognito) Icons.Default.PrivacyTip else Icons.Default.Tab,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(tab.title.ifBlank { tab.url }, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  Text(tab.url, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (tabs.size > 1) {
                  IconButton(
                    onClick = {
                      tabs.removeAt(idx)
                      if (activeTabIndex >= tabs.size) activeTabIndex = (tabs.size - 1).coerceAtLeast(0)
                    }
                  ) {
                    Icon(Icons.Default.Close, contentDescription = "Close tab", modifier = Modifier.size(16.dp))
                  }
                }
              }
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            tabs.add(BrowserTabState(url = "https://example.com", title = "New Tab"))
            activeTabIndex = tabs.lastIndex
            showTabsDialog = false
          }
        ) { Text("New Tab") }
      },
      dismissButton = {
        TextButton(onClick = { showTabsDialog = false }) { Text("Close") }
      },
    )
  }

  // Bookmarks Modal
  if (showBookmarksDialog) {
    AlertDialog(
      onDismissRequest = { showBookmarksDialog = false },
      title = { Text("Bookmarks (${bookmarks.size})") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          bookmarks.forEach { bm ->
            Surface(
              onClick = {
                navigateActiveTab(bm.url)
                showBookmarksDialog = false
              },
              color = MaterialTheme.colorScheme.surfaceVariant,
              shape = RoundedCornerShape(8.dp),
            ) {
              Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(bm.title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  Text(bm.url, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }
            }
          }
        }
      },
      confirmButton = { TextButton(onClick = { showBookmarksDialog = false }) { Text("Done") } },
    )
  }

  // History Modal
  if (showHistoryDialog) {
    AlertDialog(
      onDismissRequest = { showHistoryDialog = false },
      title = { Text("Browsing History (${history.size})") },
      text = {
        if (history.isEmpty()) {
          Text("No pages visited in this session yet.")
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            history.take(15).forEach { entry ->
              Surface(
                onClick = {
                  navigateActiveTab(entry.url)
                  showHistoryDialog = false
                },
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(8.dp),
              ) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                  Text(entry.title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  Text(entry.url, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }
            }
          }
        }
      },
      confirmButton = { TextButton(onClick = { history.clear() }) { Text("Clear History") } },
      dismissButton = { TextButton(onClick = { showHistoryDialog = false }) { Text("Close") } },
    )
  }

  // Confirmation dialog before dispatching remote relay command
  if (showRelayConfirmDialog) {
    AlertDialog(
      onDismissRequest = { showRelayConfirmDialog = false },
      title = { Text("Dispatch Browser Relay Action?") },
      text = { Text("Send '$selectedAction' command for '${targetUrl.trim()}' to HTTPS endpoint '${relayUrl.trim()}'?") },
      confirmButton = {
        Button(
          onClick = {
            showRelayConfirmDialog = false
            onRunHttpTest(
              relayUrl,
              "POST",
              "Content-Type: application/json",
              relayPayload,
              if (bearerToken.isNotBlank()) "bearer" else "none",
              bearerToken,
            )
          }
        ) { Text("Confirm & Send") }
      },
      dismissButton = {
        TextButton(onClick = { showRelayConfirmDialog = false }) { Text("Cancel") }
      },
    )
  }
}
