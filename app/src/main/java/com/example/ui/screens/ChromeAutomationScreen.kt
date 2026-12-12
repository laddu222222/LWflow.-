package com.example.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.speech.RecognizerIntent
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.domain.model.BrowserTabState
import com.example.domain.model.BrowserTaskPlan
import com.example.domain.model.CHROME_HOME_URL
import com.example.domain.model.ChromeBookmarkItem
import com.example.domain.model.ChromeDiscoverArticle
import com.example.domain.model.ChromeDownloadItem
import com.example.domain.model.ChromeHistoryItem
import com.example.domain.model.ChromeShortcutItem
import com.example.domain.model.DEFAULT_DISCOVER_TOPICS
import com.example.domain.model.DiscoverFeedTab
import com.example.domain.model.UiState
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.isDarkSurfaceTheme
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassPanelTranslucentDark
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonVioletBright
import com.example.ui.viewmodel.HttpTestUiState
import com.example.ui.viewmodel.WorkspaceDashboardSnapshot
import java.net.URLEncoder

private fun resolveBrowserInput(raw: String): String {
  val trimmed = raw.trim()
  if (trimmed.isEmpty() || trimmed == CHROME_HOME_URL) return CHROME_HOME_URL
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
  bookmarks: List<ChromeBookmarkItem> = ChromeBookmarkItem.defaults(),
  history: List<ChromeHistoryItem> = emptyList(),
  shortcuts: List<ChromeShortcutItem> = ChromeShortcutItem.defaults(),
  browserTabs: List<BrowserTabState> = listOf(BrowserTabState()),
  activeTabIndex: Int = 0,
  discoverTab: DiscoverFeedTab = DiscoverFeedTab.DISCOVER,
  discoverTopics: Set<String> = DEFAULT_DISCOVER_TOPICS,
  discoverArticlesState: UiState<List<ChromeDiscoverArticle>> = UiState.Loading,
  browserTaskPlan: BrowserTaskPlan? = null,
  isSavingRelay: Boolean = false,
  onRecordVisit: (title: String, url: String) -> Unit = { _, _ -> },
  onAddBookmark: (title: String, url: String) -> Unit = { _, _ -> },
  onRemoveBookmark: (url: String) -> Unit = {},
  onClearBrowsingData: () -> Unit = {},
  onAddShortcut: (title: String, url: String) -> Unit = { _, _ -> },
  onUpdateShortcut: (id: String, title: String, url: String) -> Unit = { _, _, _ -> },
  onRemoveShortcut: (id: String) -> Unit = {},
  onResetShortcuts: () -> Unit = {},
  onAddTab: (incognito: Boolean) -> Unit = {},
  onSelectTab: (Int) -> Unit = {},
  onCloseTab: (Int) -> Unit = {},
  onUpdateTab: (tabId: String, (BrowserTabState) -> BrowserTabState) -> Unit = { _, _ -> },
  onSaveTabBundle: (tabId: String, Bundle) -> Unit = { _, _ -> },
  onEnsureDiscoverLoaded: () -> Unit = {},
  onSelectDiscoverTab: (DiscoverFeedTab) -> Unit = {},
  onToggleDiscoverTopic: (String) -> Unit = {},
  onRefreshDiscover: () -> Unit = {},
  onNotifyUser: (String) -> Unit = {},
  onGenerateTaskPlan: (goal: String, targetUrl: String) -> Unit = { _, _ -> },
  onTogglePauseTaskPlan: () -> Unit = {},
  onStopTaskPlan: () -> Unit = {},
  onMarkTaskStepDone: (String) -> Unit = {},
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
  downloads: List<ChromeDownloadItem> = emptyList(),
  onRecordDownload: (fileName: String, url: String, mimeType: String, totalBytes: Long, systemDownloadId: Long) -> Unit = { _, _, _, _, _ -> },
  onRemoveDownload: (String) -> Unit = {},
  onDispatchCloudBrowserPlan: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val safeIndex = activeTabIndex.coerceIn(0, (browserTabs.size - 1).coerceAtLeast(0))
  val activeTab = browserTabs.getOrElse(safeIndex) { BrowserTabState() }
  val isHomePage = activeTab.url == CHROME_HOME_URL

  // Mode switcher: 0 = Browser (Pure Chrome experience), 1 = Automation
  var chromeMode by remember { mutableIntStateOf(0) }

  var addressInput by remember(activeTab.id, activeTab.url) {
    mutableStateOf(if (activeTab.url == CHROME_HOME_URL) "" else activeTab.url)
  }
  var desktopMode by remember { mutableStateOf(false) }
  var cookiesEnabled by remember { mutableStateOf(true) }
  var showFindBar by remember { mutableStateOf(false) }
  var findQuery by remember { mutableStateOf("") }

  var showTabsDialog by remember { mutableStateOf(false) }
  var showBookmarksDialog by remember { mutableStateOf(false) }
  var showHistoryDialog by remember { mutableStateOf(false) }
  var showDownloadsDialog by remember { mutableStateOf(false) }
  var showSiteSettingsDialog by remember { mutableStateOf(false) }
  var showDiscoverSettingsDialog by remember { mutableStateOf(false) }
  var showShortcutEditor by remember { mutableStateOf(false) }
  var shortcutBeingEdited by remember { mutableStateOf<ChromeShortcutItem?>(null) }

  var webViewRef by remember(activeTab.id) { mutableStateOf<WebView?>(null) }

  LaunchedEffect(Unit) {
    onEnsureDiscoverLoaded()
  }

  val isBookmarked =
    !isHomePage && bookmarks.any { it.url.equals(activeTab.url, ignoreCase = true) }

  fun navigateActiveTab(rawInput: String) {
    val resolved = resolveBrowserInput(rawInput)
    addressInput = if (resolved == CHROME_HOME_URL) "" else resolved
    if (resolved == CHROME_HOME_URL) {
      onUpdateTab(activeTab.id) {
        it.copy(
          url = CHROME_HOME_URL,
          title = if (it.isIncognito) "Incognito" else "Chrome Home",
          canGoBack = false,
          canGoForward = false,
          isLoading = false,
          loadProgress = 100,
          errorMessage = null,
          failingUrl = null,
          savedState = null,
        )
      }
    } else {
      val currentWv = webViewRef
      if (currentWv != null && !isHomePage) {
        onUpdateTab(activeTab.id) {
          it.copy(
            url = resolved,
            isLoading = true,
            loadProgress = 10,
            errorMessage = null,
            failingUrl = null,
          )
        }
        currentWv.loadUrl(resolved)
      } else {
        onUpdateTab(activeTab.id) {
          it.copy(
            url = resolved,
            title = resolved,
            isLoading = true,
            loadProgress = 10,
            errorMessage = null,
            failingUrl = null,
            savedState = null,
          )
        }
      }
    }
  }

  val voiceLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
      if (result.resultCode == Activity.RESULT_OK) {
        val spoken =
          result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
          navigateActiveTab(spoken)
        }
      }
    }

  fun launchVoiceSearch() {
    val intent =
      Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH)
        putExtra(RecognizerIntent.EXTRA_PROMPT, "Search the web or say a URL")
      }
    try {
      voiceLauncher.launch(intent)
    } catch (_: Exception) {
      onNotifyUser("Speech recognition is unavailable on this device.")
    }
  }

  fun launchGoogleLens() {
    val lensIntent =
      Intent(Intent.ACTION_VIEW, Uri.parse("googleapp://lens")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    try {
      context.startActivity(lensIntent)
    } catch (_: Exception) {
      navigateActiveTab("https://lens.google.com")
    }
  }

  if (chromeMode == 0 && !isHomePage) {
    BackHandler {
      val wv = webViewRef
      if (wv != null && wv.canGoBack()) {
        wv.goBack()
      } else {
        navigateActiveTab(CHROME_HOME_URL)
      }
    }
  } else if (chromeMode == 1) {
    BackHandler { chromeMode = 0 }
  }

  val isDark = isDarkSurfaceTheme()

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val useRail = maxWidth >= 840.dp
    val imeVisible = WindowInsets.isImeVisible
    val hasBottomBarClearance = !useRail && !imeVisible

    Column(modifier = Modifier.fillMaxSize().imePadding()) {
      if (chromeMode == 0) {
        ChromeTopToolbar(
          activeTab = activeTab,
          addressInput = addressInput,
          onAddressChange = { addressInput = it },
          onSubmitAddress = { navigateActiveTab(it) },
          isHomePage = isHomePage,
          isBookmarked = isBookmarked,
          tabCount = browserTabs.size,
          bookmarksCount = bookmarks.size,
          historyCount = history.size,
          desktopMode = desktopMode,
          loadProgress = activeTab.loadProgress,
          isPageLoading = activeTab.isLoading,
          onGoHome = { navigateActiveTab(CHROME_HOME_URL) },
          onBookmarkAction = {
            if (isHomePage) {
              showBookmarksDialog = true
            } else if (isBookmarked) {
              onRemoveBookmark(activeTab.url)
            } else {
              onAddBookmark(activeTab.title.ifBlank { activeTab.url }, activeTab.url)
            }
          },
          onOpenTabs = { showTabsDialog = true },
          onGoBack = {
            val wv = webViewRef
            if (wv != null && wv.canGoBack()) wv.goBack() else navigateActiveTab(CHROME_HOME_URL)
          },
          onGoForward = { webViewRef?.goForward() },
          onReloadOrStop = {
            if (activeTab.isLoading) {
              webViewRef?.stopLoading()
              onUpdateTab(activeTab.id) { it.copy(isLoading = false, loadProgress = 100) }
            } else {
              onUpdateTab(activeTab.id) { it.copy(errorMessage = null, failingUrl = null, isLoading = true, loadProgress = 15) }
              webViewRef?.reload()
            }
          },
          onNewTab = { onAddTab(false) },
          onNewIncognitoTab = { onAddTab(true) },
          onOpenBookmarks = { showBookmarksDialog = true },
          onOpenHistory = { showHistoryDialog = true },
          onToggleFindInPage = { showFindBar = !showFindBar },
          onToggleDesktopMode = {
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
          onOpenSiteSettings = { showSiteSettingsDialog = true },
          onSharePage = {
            val shareIntent =
              Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, activeTab.title)
                putExtra(Intent.EXTRA_TEXT, activeTab.url)
              }
            context.startActivity(Intent.createChooser(shareIntent, "Share URL"))
          },
          onSwitchToAutomation = { chromeMode = 1 },
          downloadsCount = downloads.size,
          onOpenDownloads = { showDownloadsDialog = true },
        )

        AnimatedVisibility(visible = showFindBar && !isHomePage) {
          Surface(
            color = if (isDark) GlassPanelTranslucentDark else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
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
        }

        if (isHomePage) {
          ChromeHomepageContent(
            isIncognito = activeTab.isIncognito,
            shortcuts = shortcuts,
            discoverTab = discoverTab,
            discoverState = discoverArticlesState,
            bookmarks = bookmarks,
            hasBottomBarClearance = hasBottomBarClearance,
            onSubmitSearchOrUrl = { navigateActiveTab(it) },
            onVoiceSearch = ::launchVoiceSearch,
            onLensClick = ::launchGoogleLens,
            onOpenShortcut = { shortcut -> navigateActiveTab(shortcut.url) },
            onAddShortcutClick = {
              shortcutBeingEdited = null
              showShortcutEditor = true
            },
            onEditShortcutClick = { shortcut ->
              shortcutBeingEdited = shortcut
              showShortcutEditor = true
            },
            onSelectDiscoverTab = onSelectDiscoverTab,
            onOpenDiscoverSettings = { showDiscoverSettingsDialog = true },
            onRefreshDiscover = onRefreshDiscover,
            onToggleBookmarkArticle = { article ->
              val saved = bookmarks.any { it.url.equals(article.url, ignoreCase = true) }
              if (saved) onRemoveBookmark(article.url) else onAddBookmark(article.title, article.url)
            },
            modifier = Modifier.weight(1f).fillMaxWidth(),
          )
        } else {
          // Live Android WebView with per-tab Bundle preservation
          Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            key(activeTab.id) {
              DisposableEffect(activeTab.id) {
                onDispose {
                  webViewRef?.let { wv ->
                    val outBundle = Bundle()
                    if (wv.saveState(outBundle) != null) {
                      onSaveTabBundle(activeTab.id, outBundle)
                    }
                  }
                }
              }

              AndroidView(
                factory = { ctx ->
                  WebView(ctx).apply {
                    layoutParams =
                      ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                      )
                    settings.javaScriptEnabled = true
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true
                    settings.domStorageEnabled = !activeTab.isIncognito
                    settings.builtInZoomControls = true
                    settings.displayZoomControls = false
                    if (desktopMode) {
                      settings.userAgentString =
                        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
                    }
                    CookieManager.getInstance().setAcceptCookie(cookiesEnabled && !activeTab.isIncognito)
                    webChromeClient =
                      object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                          onUpdateTab(activeTab.id) {
                            it.copy(
                              loadProgress = newProgress,
                              isLoading = newProgress < 100,
                              canGoBack = view?.canGoBack() ?: it.canGoBack,
                              canGoForward = view?.canGoForward() ?: it.canGoForward,
                            )
                          }
                        }

                        override fun onReceivedTitle(view: WebView?, title: String?) {
                          if (!title.isNullOrBlank()) {
                            onUpdateTab(activeTab.id) { it.copy(title = title) }
                          }
                        }
                      }
                    webViewClient =
                      object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                          if (!url.isNullOrBlank()) {
                            addressInput = url
                          }
                          onUpdateTab(activeTab.id) {
                            it.copy(
                              url = url?.takeIf { u -> u.isNotBlank() } ?: it.url,
                              isLoading = true,
                              errorMessage = null,
                              failingUrl = null,
                              canGoBack = view?.canGoBack() ?: false,
                              canGoForward = view?.canGoForward() ?: false,
                            )
                          }
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                          val resolvedUrl = url?.takeIf { it.isNotBlank() } ?: activeTab.url
                          val resolvedTitle = view?.title?.takeIf { it.isNotBlank() } ?: resolvedUrl
                          addressInput = resolvedUrl
                          onUpdateTab(activeTab.id) {
                            it.copy(
                              url = resolvedUrl,
                              title = resolvedTitle,
                              isLoading = false,
                              loadProgress = 100,
                              canGoBack = view?.canGoBack() ?: false,
                              canGoForward = view?.canGoForward() ?: false,
                            )
                          }
                          if (!activeTab.isIncognito && resolvedUrl != CHROME_HOME_URL && activeTab.errorMessage == null) {
                            onRecordVisit(resolvedTitle, resolvedUrl)
                          }
                        }

                        override fun onReceivedError(
                          view: WebView?,
                          request: WebResourceRequest?,
                          error: WebResourceError?,
                        ) {
                          if (request?.isForMainFrame == true) {
                            val failing = request.url?.toString() ?: activeTab.url
                            val desc = error?.description?.toString()?.takeIf { it.isNotBlank() }
                              ?: "Unable to reach this site."
                            onUpdateTab(activeTab.id) {
                              it.copy(
                                isLoading = false,
                                loadProgress = 100,
                                errorMessage = desc,
                                failingUrl = failing,
                              )
                            }
                          }
                        }

                        override fun shouldOverrideUrlLoading(
                          view: WebView?,
                          request: WebResourceRequest?,
                        ): Boolean {
                          val target = request?.url?.toString().orEmpty()
                          if (target.isNotBlank() && !target.startsWith("http://") && !target.startsWith("https://")) {
                            try {
                              ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)))
                            } catch (_: Exception) {
                            }
                            return true
                          }
                          return false
                        }
                      }

                    setDownloadListener { url, userAgent, contentDisposition, mimeType, contentLength ->
                      if (!url.startsWith("http://", ignoreCase = true) && !url.startsWith("https://", ignoreCase = true)) {
                        onNotifyUser("Blocked unsupported download scheme.")
                        return@setDownloadListener
                      }
                      val guessedName =
                        URLUtil.guessFileName(url, contentDisposition, mimeType)
                          .replace(Regex("[^a-zA-Z0-9._-]"), "_")
                          .ifBlank { "download" }
                      runCatching {
                        val dm = ctx.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
                        val request =
                          DownloadManager.Request(Uri.parse(url)).apply {
                            if (!mimeType.isNullOrBlank()) setMimeType(mimeType)
                            if (!userAgent.isNullOrBlank()) addRequestHeader("User-Agent", userAgent)
                            setTitle(guessedName)
                            setDescription("Downloading via LWflow Chrome")
                            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                            setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, guessedName)
                          }
                        val systemId = dm?.enqueue(request)
                        onRecordDownload(
                          guessedName,
                          url,
                          mimeType.orEmpty().ifBlank { "application/octet-stream" },
                          contentLength,
                          systemId ?: -1L,
                        )
                        onNotifyUser("Downloading $guessedName")
                      }.onFailure { err ->
                        onNotifyUser("Download failed: ${err.localizedMessage ?: "error"}")
                      }
                    }

                    val saved = activeTab.savedState
                    if (saved != null) {
                      restoreState(saved)
                    } else {
                      loadUrl(activeTab.url)
                    }
                    webViewRef = this
                  }
                },
                update = { wv ->
                  webViewRef = wv
                },
                modifier = Modifier.fillMaxSize().testTag("chrome_webview"),
              )
            }

            if (!activeTab.errorMessage.isNullOrBlank()) {
              Surface(
                color = if (isDark) MaterialTheme.colorScheme.background.copy(alpha = 0.96f) else MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxSize(),
              ) {
                Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                  Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                  ) {
                    ErrorStateCard(
                      message = "${activeTab.errorMessage}\n${activeTab.failingUrl ?: activeTab.url}",
                      onRetry = {
                        onUpdateTab(activeTab.id) { it.copy(errorMessage = null, failingUrl = null, isLoading = true) }
                        webViewRef?.loadUrl(activeTab.failingUrl ?: activeTab.url)
                      },
                    )
                    OutlinedButton(
                      onClick = { navigateActiveTab(CHROME_HOME_URL) },
                      modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                      Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(Modifier.width(6.dp))
                      Text("Return to Chrome Home")
                    }
                  }
                }
              }
            }
          }

          // Compact Web Page Navigation Strip above LWflow Bottom Bar
          Surface(
            color = if (isDark) GlassPanelTranslucentDark else MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
            border = BorderStroke(1.dp, if (isDark) GlassBorderSubtle else MaterialTheme.colorScheme.outlineVariant),
            modifier =
              Modifier.fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = if (hasBottomBarClearance) 84.dp else 0.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
              horizontalArrangement = Arrangement.SpaceEvenly,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              IconButton(
                onClick = {
                  val wv = webViewRef
                  if (wv != null && wv.canGoBack()) wv.goBack() else navigateActiveTab(CHROME_HOME_URL)
                },
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("chrome_web_back"),
              ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
              }
              IconButton(
                onClick = { webViewRef?.goForward() },
                enabled = activeTab.canGoForward,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("chrome_web_forward"),
              ) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Forward")
              }
              IconButton(
                onClick = { navigateActiveTab(CHROME_HOME_URL) },
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("chrome_web_home"),
              ) {
                Icon(Icons.Default.Home, contentDescription = "Home")
              }
              IconButton(
                onClick = {
                  if (activeTab.isLoading) {
                    webViewRef?.stopLoading()
                    onUpdateTab(activeTab.id) { it.copy(isLoading = false, loadProgress = 100) }
                  } else {
                    onUpdateTab(activeTab.id) { it.copy(errorMessage = null, failingUrl = null, isLoading = true) }
                    webViewRef?.reload()
                  }
                },
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("chrome_web_reload"),
              ) {
                Icon(
                  if (activeTab.isLoading) Icons.Default.Close else Icons.Default.Refresh,
                  contentDescription = if (activeTab.isLoading) "Stop" else "Reload",
                )
              }
              IconButton(
                onClick = {
                  if (isBookmarked) onRemoveBookmark(activeTab.url)
                  else onAddBookmark(activeTab.title.ifBlank { activeTab.url }, activeTab.url)
                },
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("chrome_web_bookmark"),
              ) {
                Icon(
                  if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                  contentDescription = "Toggle bookmark",
                  tint = if (isBookmarked && isDark) NeonCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      } else {
        // Separated Automation Mode with clean mode toggle header
        TopAppBar(
          colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
          title = { Text("Chrome Automation", fontWeight = FontWeight.Bold) },
          actions = {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.padding(end = 12.dp)) {
              SegmentedButton(
                selected = false,
                onClick = { chromeMode = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                modifier = Modifier.testTag("chrome_mode_browser"),
              ) {
                Text("Browser", maxLines = 1)
              }
              SegmentedButton(
                selected = true,
                onClick = { chromeMode = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                modifier = Modifier.testTag("chrome_mode_automation"),
              ) {
                Text("Automation", maxLines = 1)
              }
            }
          },
        )
        ChromeAutomationModeContent(
          dashboardState = dashboardState,
          httpTestState = httpTestState,
          activeTab = activeTab,
          webViewRef = webViewRef,
          browserTaskPlan = browserTaskPlan,
          isSavingRelay = isSavingRelay,
          onGenerateTaskPlan = onGenerateTaskPlan,
          onTogglePauseTaskPlan = onTogglePauseTaskPlan,
          onStopTaskPlan = onStopTaskPlan,
          onMarkTaskStepDone = onMarkTaskStepDone,
          onRunHttpTest = onRunHttpTest,
          onSaveRelayConnector = onSaveRelayConnector,
          onDeleteRelayConnector = onDeleteRelayConnector,
          onCopied = onCopied,
          onNavigateTargetUrl = { target ->
            navigateActiveTab(target)
          },
          onDispatchCloudBrowserPlan = onDispatchCloudBrowserPlan,
          onNotifyUser = onNotifyUser,
          modifier = Modifier.weight(1f).fillMaxWidth(),
        )
      }
    }
  }

  // Shortcut Add / Edit / Remove Dialog
  if (showShortcutEditor) {
    ChromeShortcutEditorDialog(
      existingShortcut = shortcutBeingEdited,
      onDismiss = {
        showShortcutEditor = false
        shortcutBeingEdited = null
      },
      onSave = { title, url ->
        val existing = shortcutBeingEdited
        if (existing == null) {
          onAddShortcut(title, url)
        } else {
          onUpdateShortcut(existing.id, title, url)
        }
        showShortcutEditor = false
        shortcutBeingEdited = null
      },
      onDelete = { existing ->
        onRemoveShortcut(existing.id)
        showShortcutEditor = false
        shortcutBeingEdited = null
      },
    )
  }

  // Discover Feed Settings Dialog
  if (showDiscoverSettingsDialog) {
    ChromeDiscoverSettingsDialog(
      selectedTopics = discoverTopics,
      onToggleTopic = onToggleDiscoverTopic,
      onResetShortcuts = onResetShortcuts,
      onRefreshFeed = onRefreshDiscover,
      onDismiss = { showDiscoverSettingsDialog = false },
    )
  }

  // Site Settings & Clear Browsing Data Dialog
  if (showSiteSettingsDialog) {
    AlertDialog(
      onDismissRequest = { showSiteSettingsDialog = false },
      title = { Text("Browser Site Settings") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Enable Cookies (Non-Incognito)")
            Switch(
              checked = cookiesEnabled,
              onCheckedChange = { enabled ->
                cookiesEnabled = enabled
                CookieManager.getInstance().setAcceptCookie(enabled && !activeTab.isIncognito)
              },
            )
          }
          OutlinedButton(
            onClick = {
              onClearBrowsingData()
              webViewRef?.clearCache(true)
              CookieManager.getInstance().removeAllCookies(null)
              showSiteSettingsDialog = false
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text("Clear History, Cookies & WebView Cache")
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showSiteSettingsDialog = false }) { Text("Done") }
      },
    )
  }

  // Tabs Modal
  if (showTabsDialog) {
    AlertDialog(
      onDismissRequest = { showTabsDialog = false },
      title = { Text("Browser Tabs (${browserTabs.size})") },
      text = {
        Column(
          modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          browserTabs.forEachIndexed { idx, tab ->
            val selected = idx == safeIndex
            Surface(
              onClick = {
                onSelectTab(idx)
                showTabsDialog = false
              },
              color =
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant,
              shape = RoundedCornerShape(12.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  if (tab.isIncognito) Icons.Default.PrivacyTip else Icons.Default.Tab,
                  contentDescription = null,
                  tint = if (tab.isIncognito && isDark) NeonVioletBright else MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(tab.title.ifBlank { tab.url }, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  Text(
                    text = if (tab.url == CHROME_HOME_URL) "New Tab Homepage" else tab.url,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                if (browserTabs.size > 1) {
                  IconButton(onClick = { onCloseTab(idx) }) {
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
            onAddTab(false)
            showTabsDialog = false
          }
        ) { Text("New Tab") }
      },
      dismissButton = {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          TextButton(
            onClick = {
              onAddTab(true)
              showTabsDialog = false
            }
          ) { Text("Incognito") }
          TextButton(onClick = { showTabsDialog = false }) { Text("Close") }
        }
      },
    )
  }

  // Bookmarks Modal
  if (showBookmarksDialog) {
    AlertDialog(
      onDismissRequest = { showBookmarksDialog = false },
      title = { Text("Bookmarks (${bookmarks.size})") },
      text = {
        if (bookmarks.isEmpty()) {
          Text("No bookmarks saved yet.")
        } else {
          Column(
            modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            bookmarks.forEach { bm ->
              Surface(
                onClick = {
                  navigateActiveTab(bm.url)
                  showBookmarksDialog = false
                },
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(10.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(Icons.Default.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                  Spacer(Modifier.width(8.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(bm.title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(bm.url, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                  IconButton(onClick = { onRemoveBookmark(bm.url) }) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete bookmark", modifier = Modifier.size(18.dp))
                  }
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
          Text("No pages visited yet.")
        } else {
          Column(
            modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            history.take(20).forEach { entry ->
              Surface(
                onClick = {
                  navigateActiveTab(entry.url)
                  showHistoryDialog = false
                },
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(10.dp),
              ) {
                Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                  Spacer(Modifier.width(8.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(entry.title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(entry.url, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                }
              }
            }
          }
        }
      },
      confirmButton = { TextButton(onClick = onClearBrowsingData) { Text("Clear History") } },
      dismissButton = { TextButton(onClick = { showHistoryDialog = false }) { Text("Close") } },
    )
  }

  if (showDownloadsDialog) {
    ChromeDownloadsDialog(
      downloads = downloads,
      onRemoveDownload = onRemoveDownload,
      onOpenSystemDownloads = {
        runCatching {
          context.startActivity(
            Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
              addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
          )
        }.onFailure {
          onNotifyUser("System Downloads viewer unavailable on this device.")
        }
      },
      onDismiss = { showDownloadsDialog = false },
    )
  }
}
