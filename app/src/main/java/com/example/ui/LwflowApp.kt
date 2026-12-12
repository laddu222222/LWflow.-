package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.auth.domain.model.AuthSession
import com.example.auth.domain.model.AuthUiState
import com.example.auth.domain.model.AuthUser
import com.example.auth.presentation.AuthContainer
import com.example.auth.presentation.AuthViewModel
import com.example.data.local.AppFontChoice
import com.example.data.local.ConnectivityObserver
import com.example.data.local.LwflowDatabase
import com.example.data.local.UserPreferencesDataStore
import com.example.data.remote.AutomationRepository
import com.example.data.remote.safeFirebaseAuth
import com.example.domain.model.AiConnectionMode
import com.example.domain.model.ApprovalRequestStatus
import com.example.domain.model.ThemePreference
import com.example.domain.model.UiState
import com.example.domain.model.WorkflowStatus
import com.example.ui.components.FloatingGlassBottomBar
import com.example.ui.components.LWflowNavigationDrawer
import com.example.ui.components.LwflowGlassCanvas
import com.example.data.catalog.IntegrationCatalog
import com.example.ui.library.showcase.UiComponentShowcaseScreen
import com.example.ui.screens.ActionsLibraryScreen
import com.example.ui.screens.AiAgentsScreen
import com.example.ui.screens.AiAiTabMode
import com.example.ui.screens.AiChatHistoryScreen
import com.example.ui.screens.AiChatScreen
import com.example.ui.screens.AiExecutionAssistantScreen
import com.example.ui.screens.AiFieldAssistantScreen
import com.example.ui.screens.AiMediaStudioScreen
import com.example.ui.screens.AiModelsScreen
import com.example.ui.screens.AiPreferencesScreen
import com.example.ui.screens.AiUsageAnalyticsScreen
import com.example.ui.screens.AiWorkflowCreatorScreen
import com.example.ui.screens.AiWorkflowHistoryScreen
import com.example.ui.screens.AiWorkspaceHubScreen
import com.example.ui.screens.ApprovalsCenterScreen
import com.example.ui.screens.ChromeAutomationScreen
import com.example.ui.screens.ConnectAccountScreen
import com.example.ui.screens.ConnectionSuccessScreen
import com.example.ui.screens.CredentialsVaultScreen
import com.example.ui.screens.CustomIntegrationsScreen
import com.example.ui.screens.DeveloperToolsScreen
import com.example.ui.screens.ExecutionDetailScreen
import com.example.ui.screens.ExecutionsScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.InstalledPluginsScreen
import com.example.ui.screens.IntegrationsHubScreen
import com.example.ui.screens.McpHubScreen
import com.example.ui.screens.PluginDetailsScreen
import com.example.ui.screens.PluginOptionsSheet
import com.example.ui.screens.PromptEnhancerScreen
import com.example.ui.screens.SupportAndInfoScreen
import com.example.ui.screens.TeamAndGovernanceScreen
import com.example.ui.screens.TerminalScreen
import com.example.ui.screens.ThemeStudioScreen
import com.example.ui.screens.WorkflowEditorScreen
import com.example.ui.screens.WorkflowsScreen
import com.example.ui.screens.WorkspaceProfileScreen
import com.example.ui.theme.LWflowTheme
import com.example.ui.viewmodel.LwflowViewModel
import kotlinx.coroutines.launch

object LwflowRoutes {
  const val HOME = "home"
  const val WORKFLOWS = "workflows"
  const val AI_HUB = "ai_hub"
  const val INTEGRATIONS = "integrations"
  const val CHROME = "chrome"

  const val AI_CREATOR = "ai_creator"
  const val AI_CHAT = "ai_chat"
  const val AI_PROMPT_ENHANCER = "ai_prompt_enhancer"
  const val AI_EXECUTION_ASSISTANT = "ai_execution_assistant"
  const val AI_FIELD_ASSISTANT = "ai_field_assistant"
  const val AI_MODELS = "ai_models"
  const val AI_USAGE = "ai_usage"
  const val AI_PREFERENCES = "ai_preferences"
  const val AI_AGENTS = "ai_agents"
  const val AI_MEDIA_STUDIO = "ai_media_studio"
  const val AI_CHAT_HISTORY = "ai_chat_history"
  const val AI_WORKFLOW_HISTORY = "ai_workflow_history"
  const val AI_WORKSPACE_HUB = "ai_workspace_hub"

  const val APPROVALS = "approvals"
  const val EXECUTIONS = "executions"
  const val WORKSPACE = "workspace"
  const val WORKFLOW_EDITOR = "workflow_editor"
  const val MCP_HUB = "mcp_hub"
  const val CUSTOM_INTEGRATIONS = "custom_integrations"
  const val CREDENTIALS = "credentials"
  const val INSTALLED_PLUGINS = "installed_plugins"
  const val ACTIONS_LIBRARY = "actions_library"
  const val PLUGIN_DETAILS = "plugin_details/{pluginId}"
  const val PLUGIN_CONNECT = "plugin_connect/{pluginId}"
  const val PLUGIN_SUCCESS = "plugin_success/{pluginId}?accountLabel={accountLabel}"
  const val TEAM_GOVERNANCE = "team_governance"
  const val DEVELOPER_TOOLS = "developer_tools"
  const val UI_SHOWCASE = "ui_showcase"
  const val TERMINAL = "terminal"
  const val THEME_STUDIO = "theme_studio"
  const val SUPPORT_INFO = "support_info"
  const val EXECUTION_DETAIL = "execution/{executionId}"

  fun executionDetail(executionId: String) = "execution/$executionId"
  fun pluginDetails(pluginId: String) = "plugin_details/$pluginId"
  fun pluginConnect(pluginId: String) = "plugin_connect/$pluginId"
  fun pluginSuccess(pluginId: String, accountLabel: String) =
    "plugin_success/$pluginId?accountLabel=${android.net.Uri.encode(accountLabel)}"
}

data class PrimaryTab(
  val route: String,
  val label: String,
  val contentDescription: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

// Six main LWflow destinations in exact required order:
// 1. Home, 2. Workflows, 3. AI, 4. App Integration, 5. Chrome, 6. Terminal
val primaryTabs =
  listOf(
    PrimaryTab(LwflowRoutes.HOME, "Home", "Home", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    PrimaryTab(LwflowRoutes.WORKFLOWS, "Workflows", "Workflows", Icons.Filled.AccountTree, Icons.Outlined.AccountTree),
    PrimaryTab(LwflowRoutes.AI_HUB, "AI", "AI", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    PrimaryTab(LwflowRoutes.INTEGRATIONS, "App Plugin", "App Integration", Icons.Filled.Extension, Icons.Outlined.Extension),
    PrimaryTab(LwflowRoutes.CHROME, "Chrome", "Chrome", Icons.Filled.Language, Icons.Outlined.Language),
    PrimaryTab(LwflowRoutes.TERMINAL, "Terminal", "Terminal", Icons.Filled.Terminal, Icons.Outlined.Terminal),
  )

private tailrec fun Context.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LwflowAppRoot() {
  val context = LocalContext.current
  val prefs = remember(context) { UserPreferencesDataStore(context.applicationContext) }
  val themePref by
    prefs.themePreference.collectAsStateWithLifecycle(initialValue = ThemePreference.DARK)
  val themePresetId by
    prefs.themePresetId.collectAsStateWithLifecycle(initialValue = "signature_lwflow")
  val fontChoice by
    prefs.fontChoice.collectAsStateWithLifecycle(initialValue = AppFontChoice.TIMES_NEW_ROMAN)
  val cornerRadiusDp by
    prefs.cornerRadiusDp.collectAsStateWithLifecycle(initialValue = 16)

  val isDark =
    when (themePref) {
      ThemePreference.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
      ThemePreference.LIGHT -> false
      ThemePreference.DARK -> true
    }

  val authViewModel: AuthViewModel = viewModel(factory = AuthContainer.viewModelFactory())
  val authState by authViewModel.authState.collectAsStateWithLifecycle()
  var pendingAuthNotice by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(authViewModel) {
    authViewModel.authNoticeEvents.collect { notice ->
      pendingAuthNotice = notice
    }
  }

  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        val current = authViewModel.authState.value
        if (current is AuthUiState.Authenticated && !current.session.isLocalSandbox) {
          authViewModel.refreshSessionIfNeeded()
        }
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val guestSession = remember {
    AuthSession(
      user =
        AuthUser(
          uid = "user_default_operator",
          displayName = "LWflow Operator",
          email = "Guest Local Mode",
          photoUrl = null,
        ),
      activeWorkspaceId = "ws_default",
      isLocalSandbox = true,
    )
  }

  // Never block launch on auth; Guest Local mode is immediately active and optional Google/Email Sign-In swaps smoothly.
  val activeSession: AuthSession =
    (authState as? AuthUiState.Authenticated)?.session ?: guestSession

  LWflowTheme(
    darkTheme = isDark,
    themePresetId = themePresetId,
    fontChoice = fontChoice,
    cornerRadiusDp = cornerRadiusDp,
  ) {
    key(activeSession.user.uid) {
      LwflowMainShell(
        session = activeSession,
        authState = authState,
        isFirebaseConfigured = authViewModel.isFirebaseConfigured,
        pendingAuthNotice = pendingAuthNotice,
        onConsumeAuthNotice = { pendingAuthNotice = null },
        onSignInWithGoogle = { authViewModel.signInWithGoogle(context.findActivity()) },
        onSignInWithEmail = { email, password, createMissing ->
          authViewModel.signInWithEmail(email, password, createMissing)
        },
        onSignOut = { authViewModel.signOut() },
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LwflowMainShell(
  session: AuthSession,
  authState: AuthUiState,
  isFirebaseConfigured: Boolean,
  pendingAuthNotice: String?,
  onConsumeAuthNotice: () -> Unit,
  onSignInWithGoogle: () -> Unit,
  onSignInWithEmail: (email: String, password: String, createAccountIfMissing: Boolean) -> Unit,
  onSignOut: () -> Unit,
) {
  val context = LocalContext.current
  val firebaseUser =
    remember(context, session.user.uid, session.isLocalSandbox) {
      if (session.isLocalSandbox) null else safeFirebaseAuth(context)?.currentUser
    }
  val effectiveUid = session.user.uid

  val viewModel: LwflowViewModel =
    viewModel(
      key = effectiveUid,
      factory =
        viewModelFactory {
          initializer {
            val app = checkNotNull(this[APPLICATION_KEY])
            val dao = LwflowDatabase.getInstance(app).localDao()
            LwflowViewModel(
              appContext = app,
              repository = AutomationRepository(app, dao),
              localDao = dao,
              preferences = UserPreferencesDataStore(app),
              connectivityObserver = ConnectivityObserver(app),
              currentUserId = effectiveUid,
              currentUser = firebaseUser,
            )
          }
        },
    )

  val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
  val editorState by viewModel.editorState.collectAsStateWithLifecycle()
  val editorVersions by viewModel.editorVersions.collectAsStateWithLifecycle()
  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (!granted) {
        viewModel.showMessage("Notification permission denied — running workflow without system alert")
      }
      viewModel.runCurrentWorkflowInBackground()
    }
  val isCreatingStarter by viewModel.isCreatingStarter.collectAsStateWithLifecycle()
  val chromeHttpTestState by viewModel.chromeHttpTestState.collectAsStateWithLifecycle()
  val customHttpTestState by viewModel.customHttpTestState.collectAsStateWithLifecycle()
  val isSyncingMcp by viewModel.isSyncingMcp.collectAsStateWithLifecycle()
  val syncingMcpServerId by viewModel.syncingMcpServerId.collectAsStateWithLifecycle()
  val isConnectingIntegration by viewModel.isConnectingIntegration.collectAsStateWithLifecycle()
  val installedPluginIds by viewModel.installedPluginIds.collectAsStateWithLifecycle()
  val installingPluginIds by viewModel.installingPluginIds.collectAsStateWithLifecycle()
  val pluginPermissionModes by viewModel.pluginPermissionModes.collectAsStateWithLifecycle()
  val pluginLogs by viewModel.pluginLogs.collectAsStateWithLifecycle()
  val isSavingCustomConnector by viewModel.isSavingCustomConnector.collectAsStateWithLifecycle()
  val isSavingAiAgent by viewModel.isSavingAiAgent.collectAsStateWithLifecycle()
  val aiTestState by viewModel.aiTestState.collectAsStateWithLifecycle()
  val aiConversation by viewModel.aiConversation.collectAsStateWithLifecycle()
  val enhancedPrompt by viewModel.enhancedPrompt.collectAsStateWithLifecycle()
  val isGeneratingWorkflow by viewModel.isGeneratingWorkflow.collectAsStateWithLifecycle()
  val isEnhancingPrompt by viewModel.isEnhancingPrompt.collectAsStateWithLifecycle()
  val aiErrorDiagnosis by viewModel.aiErrorDiagnosis.collectAsStateWithLifecycle()
  val isDiagnosingError by viewModel.isDiagnosingError.collectAsStateWithLifecycle()
  val approvalPolicy by viewModel.approvalPolicy.collectAsStateWithLifecycle()
  val pendingApprovals by viewModel.pendingApprovals.collectAsStateWithLifecycle()
  val aiModels by viewModel.aiModels.collectAsStateWithLifecycle()
  val selectedMcpToolIds by viewModel.selectedMcpToolIds.collectAsStateWithLifecycle()
  val aiUsageStats by viewModel.aiUsageStats.collectAsStateWithLifecycle()
  val aiPreferences by viewModel.aiPreferences.collectAsStateWithLifecycle()
  val aiChatMessages by viewModel.aiChatMessages.collectAsStateWithLifecycle()
  val chatTasksById by viewModel.chatTasksById.collectAsStateWithLifecycle()
  val isSendingAiChat by viewModel.isSendingAiChat.collectAsStateWithLifecycle()
  val testingAiModelId by viewModel.testingAiModelId.collectAsStateWithLifecycle()
  val testingConnectionMode by viewModel.testingConnectionMode.collectAsStateWithLifecycle()
  val directApiState by viewModel.directApiState.collectAsStateWithLifecycle()
  val testingSingleNodeId by viewModel.testingSingleNodeId.collectAsStateWithLifecycle()
  val chromeBookmarks by viewModel.chromeBookmarks.collectAsStateWithLifecycle()
  val chromeHistory by viewModel.chromeHistory.collectAsStateWithLifecycle()
  val chromeShortcuts by viewModel.chromeShortcuts.collectAsStateWithLifecycle()
  val browserTabs by viewModel.browserTabs.collectAsStateWithLifecycle()
  val activeBrowserTabIndex by viewModel.activeBrowserTabIndex.collectAsStateWithLifecycle()
  val discoverTab by viewModel.discoverTab.collectAsStateWithLifecycle()
  val chromeDiscoverTopics by viewModel.chromeDiscoverTopics.collectAsStateWithLifecycle()
  val discoverArticlesState by viewModel.discoverArticlesState.collectAsStateWithLifecycle()
  val browserTaskPlan by viewModel.browserTaskPlan.collectAsStateWithLifecycle()
  val themePreference by viewModel.themePreference.collectAsStateWithLifecycle()
  val themePresetId by viewModel.themePresetId.collectAsStateWithLifecycle()
  val fontChoice by viewModel.fontChoice.collectAsStateWithLifecycle()
  val cornerRadiusDp by viewModel.cornerRadiusDp.collectAsStateWithLifecycle()
  val favoriteWorkflowIds by viewModel.favoriteWorkflowIds.collectAsStateWithLifecycle()
  val activeEnvironment by viewModel.activeEnvironment.collectAsStateWithLifecycle()
  val workflowFolders by viewModel.workflowFolders.collectAsStateWithLifecycle()
  val envVariables by viewModel.envVariables.collectAsStateWithLifecycle()
  val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
  val failureAlertsEnabled by viewModel.failureAlertsEnabled.collectAsStateWithLifecycle()
  val backendBaseUrl by viewModel.backendBaseUrl.collectAsStateWithLifecycle()
  val backendHealth by viewModel.backendHealth.collectAsStateWithLifecycle()
  val backendAuthEmail by viewModel.backendAuthEmail.collectAsStateWithLifecycle()
  val isBackendAuthenticating by viewModel.isBackendAuthenticating.collectAsStateWithLifecycle()
  val isTestingBackendHealth by viewModel.isTestingBackendHealth.collectAsStateWithLifecycle()
  val isSyncingBackend by viewModel.isSyncingBackend.collectAsStateWithLifecycle()
  val terminalState by viewModel.terminalState.collectAsStateWithLifecycle()
  val aiMediaState by viewModel.aiMediaState.collectAsStateWithLifecycle()
  val isEditingWorkflowWithAi by viewModel.isEditingWorkflowWithAi.collectAsStateWithLifecycle()
  val chromeDownloads by viewModel.chromeDownloads.collectAsStateWithLifecycle()
  val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()
  val globalSearchResults by viewModel.globalSearchResults.collectAsStateWithLifecycle()
  val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
  var openTemplatesRequested by remember { mutableStateOf(false) }
  var pendingCreatorDraftPrompt by remember { mutableStateOf("") }
  var optionsSheetPluginId by remember { mutableStateOf<String?>(null) }
  var showGlobalSearchDialog by remember { mutableStateOf(false) }
  var globalSearchQuery by remember { mutableStateOf("") }

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(snackbarMessage) {
    snackbarMessage?.let { message ->
      snackbarHostState.showSnackbar(message)
      viewModel.dismissSnackbar()
    }
  }
  LaunchedEffect(pendingAuthNotice) {
    if (pendingAuthNotice != null) {
      snackbarHostState.showSnackbar(pendingAuthNotice)
      onConsumeAuthNotice()
    }
  }

  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route
  val showPrimaryChrome =
    currentRoute in primaryTabs.map { it.route } || currentRoute == LwflowRoutes.INSTALLED_PLUGINS
  val activeTabRoute =
    if (currentRoute == LwflowRoutes.INSTALLED_PLUGINS) LwflowRoutes.INTEGRATIONS else currentRoute

  fun navigateTab(route: String) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
  val scope = rememberCoroutineScope()
  val isHomeTab = currentRoute == LwflowRoutes.HOME

  LaunchedEffect(isHomeTab) {
    if (!isHomeTab && drawerState.isOpen) {
      drawerState.close()
    }
  }

  com.example.ui.components.ImeFirstBackHandler()

  BackHandler(enabled = drawerState.isOpen) {
    scope.launch { drawerState.close() }
  }

  val activeWsName =
    (dashboardState as? UiState.Success)?.data?.activeWorkspace?.name ?: "Primary Workspace"
  val pendingCount =
    pendingApprovals.count { it.status == ApprovalRequestStatus.PENDING }

  LWflowNavigationDrawer(
    drawerState = drawerState,
    currentRoute = currentRoute,
    session = session,
    activeWorkspaceName = activeWsName,
    activeEnvironment = activeEnvironment,
    gesturesEnabled = isHomeTab,
    onNavigate = { route ->
      scope.launch { drawerState.close() }
      if (route in primaryTabs.map { it.route }) {
        navigateTab(route)
      } else {
        navController.navigate(route) { launchSingleTop = true }
      }
    },
    onResetOrSignOut = {
      scope.launch { drawerState.close() }
      if (!session.isLocalSandbox) {
        onSignOut()
      } else {
        viewModel.resetThemeDefaults()
      }
      navigateTab(LwflowRoutes.HOME)
    },
  ) {
    LwflowGlassCanvas {
      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
          containerColor = Color.Transparent,
          snackbarHost = {
            val extraBottomPad =
              when {
                showPrimaryChrome && !useRail -> 92.dp
                currentRoute == LwflowRoutes.WORKFLOW_EDITOR -> 76.dp
                else -> 0.dp
              }
            val hostModifier =
              if (showPrimaryChrome && !useRail) {
                Modifier.navigationBarsPadding().padding(bottom = extraBottomPad)
              } else if (!showPrimaryChrome) {
                Modifier.navigationBarsPadding().padding(bottom = extraBottomPad)
              } else {
                Modifier
              }
            SnackbarHost(snackbarHostState, modifier = hostModifier)
          },
          contentWindowInsets = WindowInsets(0, 0, 0, 0),
          bottomBar = {
            if (showPrimaryChrome && !useRail && !WindowInsets.isImeVisible) {
              FloatingGlassBottomBar(
                tabs = primaryTabs,
                currentRoute = activeTabRoute,
                onSelectTab = ::navigateTab,
              )
            }
          },
        ) { _ ->
          Row(modifier = Modifier.fillMaxSize()) {
            if (showPrimaryChrome && useRail) {
              NavigationRail(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)) {
                primaryTabs.forEach { tab ->
                  val selected = activeTabRoute == tab.route
                  NavigationRailItem(
                    selected = selected,
                    onClick = { navigateTab(tab.route) },
                    icon = {
                      Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.contentDescription,
                      )
                    },
                    label = { Text(tab.label, maxLines = 1) },
                    modifier = Modifier.testTag("rail_tab_${tab.route}"),
                  )
                }
              }
            }

            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
              NavHost(
                navController = navController,
                startDestination = LwflowRoutes.HOME,
              ) {
                composable(LwflowRoutes.HOME) {
                  HomeDashboardScreen(
                    dashboardState = dashboardState,
                    fallbackDisplayName = session.user.displayName,
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    onNewWorkflow = { wsId ->
                      viewModel.openNewWorkflowEditor(wsId)
                      navController.navigate(LwflowRoutes.WORKFLOW_EDITOR) { launchSingleTop = true }
                    },
                    onOpenWorkflows = { navigateTab(LwflowRoutes.WORKFLOWS) },
                    onOpenTemplates = {
                      openTemplatesRequested = true
                      navigateTab(LwflowRoutes.WORKFLOWS)
                    },
                    onOpenIntegrations = { navigateTab(LwflowRoutes.INTEGRATIONS) },
                    onOpenMcpHub = { navController.navigate(LwflowRoutes.MCP_HUB) { launchSingleTop = true } },
                    onOpenCustomIntegrations = { navController.navigate(LwflowRoutes.CUSTOM_INTEGRATIONS) { launchSingleTop = true } },
                    onOpenAiAgents = { navigateTab(LwflowRoutes.AI_HUB) },
                    onOpenExecutionDetail = { execId ->
                      navController.navigate(LwflowRoutes.executionDetail(execId)) { launchSingleTop = true }
                    },
                    onSwitchWorkspace = viewModel::switchWorkspace,
                    onMarkNotificationsRead = viewModel::markAllNotificationsRead,
                    onOpenExecutions = { navController.navigate(LwflowRoutes.EXECUTIONS) { launchSingleTop = true } },
                    onOpenProfile = { navController.navigate(LwflowRoutes.WORKSPACE) { launchSingleTop = true } },
                    onOpenGlobalSearch = {
                      viewModel.searchWorkspaceAll(globalSearchQuery, recordRecent = false)
                      showGlobalSearchDialog = true
                    },
                    onOpenWorkflow = { wf ->
                      viewModel.openExistingWorkflowEditor(wf)
                      navController.navigate(LwflowRoutes.WORKFLOW_EDITOR) { launchSingleTop = true }
                    },
                    onOpenApprovals = { navController.navigate(LwflowRoutes.APPROVALS) { launchSingleTop = true } },
                    pendingApprovalsCount = pendingCount,
                    signedInUser = session.user.takeIf { !session.isLocalSandbox },
                    isSignedIn = !session.isLocalSandbox,
                  )
                }

                composable(LwflowRoutes.WORKFLOWS) {
                  WorkflowsScreen(
                    dashboardState = dashboardState,
                    favoriteWorkflowIds = favoriteWorkflowIds,
                    workflowFolders = workflowFolders,
                    initialShowTemplates = openTemplatesRequested,
                    onConsumeTemplatesTrigger = { openTemplatesRequested = false },
                    onCreateBlankWorkflow = { wsId ->
                      viewModel.openNewWorkflowEditor(wsId)
                      navController.navigate(LwflowRoutes.WORKFLOW_EDITOR) { launchSingleTop = true }
                    },
                    onCreateFromStarter = { wsId, title, desc, nodes, edges ->
                      viewModel.createStarterWorkflow(wsId, title, desc, nodes, edges) { doc ->
                        viewModel.openExistingWorkflowEditor(doc)
                        navController.navigate(LwflowRoutes.WORKFLOW_EDITOR) { launchSingleTop = true }
                      }
                    },
                    onOpenWorkflow = { wf ->
                      viewModel.openExistingWorkflowEditor(wf)
                      navController.navigate(LwflowRoutes.WORKFLOW_EDITOR) { launchSingleTop = true }
                    },
                    onToggleStatus = viewModel::toggleWorkflowStatus,
                    onToggleFavorite = viewModel::toggleFavoriteWorkflow,
                    onAssignFolder = viewModel::assignWorkflowFolder,
                    onExportJson = viewModel::exportWorkflowJson,
                    onImportJson = { wsId, raw -> viewModel.importWorkflowFromJson(wsId, raw) },
                    onDuplicate = viewModel::duplicateWorkflow,
                    onArchive = viewModel::archiveWorkflow,
                    onDelete = viewModel::deleteWorkflow,
                    onCopied = { viewModel.showMessage("Copied workflow JSON") },
                    isCreatingStarter = isCreatingStarter,
                    onRestore = viewModel::restoreWorkflow,
                  )
                }

                composable(LwflowRoutes.AI_HUB) {
                  var primaryAiMode by rememberSaveable { mutableStateOf(AiAiTabMode.AI_CHAT) }
                  val activeWsId =
                    (dashboardState as? UiState.Success)?.data?.activeWorkspace?.workspaceId ?: "ws_default"
                  if (primaryAiMode == AiAiTabMode.WORKFLOW_AI) {
                    AiWorkflowCreatorScreen(
                      dashboardState = dashboardState,
                      aiConversation = aiConversation,
                      enhancedPrompt = enhancedPrompt,
                      isGeneratingWorkflow = isGeneratingWorkflow,
                      isEnhancingPrompt = isEnhancingPrompt,
                      initialDraftPrompt = pendingCreatorDraftPrompt,
                      onConsumeInitialDraft = { pendingCreatorDraftPrompt = "" },
                      onBack = { primaryAiMode = AiAiTabMode.AI_CHAT },
                      onOpenAiAgents = { navController.navigate(LwflowRoutes.AI_AGENTS) { launchSingleTop = true } },
                      aiModels = aiModels,
                      onOpenModels = { navController.navigate(LwflowRoutes.AI_MODELS) { launchSingleTop = true } },
                      onEnhancePrompt = viewModel::enhancePrompt,
                      onClearEnhancedPrompt = viewModel::clearEnhancedPrompt,
                      onSubmitPrompt = { prompt, model, attachments ->
                        viewModel.submitNaturalLanguagePrompt(prompt, model, attachments) { proposal ->
                          viewModel.saveProposalAsWorkflow(proposal, activeWsId, activate = false) { savedDraft ->
                            viewModel.openExistingWorkflowEditor(savedDraft)
                            navController.navigate(LwflowRoutes.WORKFLOW_EDITOR) { launchSingleTop = true }
                          }
                        }
                      },
                      onSaveProposal = { prop, wsId, activate ->
                        viewModel.saveProposalAsWorkflow(prop, wsId, activate)
                      },
                      onOpenWorkflowInEditor = { doc ->
                        viewModel.openExistingWorkflowEditor(doc)
                        navController.navigate(LwflowRoutes.WORKFLOW_EDITOR) { launchSingleTop = true }
                      },
                      onOpenAppIntegrationHub = { navigateTab(LwflowRoutes.INTEGRATIONS) },
                      onOpenHistory = { navController.navigate(LwflowRoutes.AI_WORKFLOW_HISTORY) { launchSingleTop = true } },
                      onNewConversation = viewModel::clearAiWorkflowConversation,
                      installedPluginIds = installedPluginIds,
                      isPrimaryTab = true,
                      onSelectAiChat = { primaryAiMode = AiAiTabMode.AI_CHAT },
                      onOpenWorkspaceHub = { navController.navigate(LwflowRoutes.AI_WORKSPACE_HUB) { launchSingleTop = true } },
                      onOpenWorkflowBuilder = {
                        viewModel.openNewWorkflowEditor(activeWsId)
                        navController.navigate(LwflowRoutes.WORKFLOW_EDITOR) { launchSingleTop = true }
                      },
                    )
                  } else {
                    AiChatScreen(
                      messages = aiChatMessages,
                      isSending = isSendingAiChat,
                      defaultModelId = aiPreferences.defaultModelId,
                      onSendMessage = viewModel::sendAiChatMessage,
                      onClearChat = viewModel::clearAiChat,
                      onOpenModels = { navController.navigate(LwflowRoutes.AI_MODELS) { launchSingleTop = true } },
                      onOpenWorkflows = { navigateTab(LwflowRoutes.WORKFLOWS) },
                      onSendMessageWithAttachments = { text, model, attachments ->
                        viewModel.sendAiChatMessage(text, model, attachments)
                      },
                      onOpenMediaStudio = { navController.navigate(LwflowRoutes.AI_MEDIA_STUDIO) { launchSingleTop = true } },
                      onOpenWorkflowCreator = { primaryAiMode = AiAiTabMode.WORKFLOW_AI },
                      onOpenPromptEnhancer = { navController.navigate(LwflowRoutes.AI_PROMPT_ENHANCER) { launchSingleTop = true } },
                      onOpenAiAgents = { navController.navigate(LwflowRoutes.AI_AGENTS) { launchSingleTop = true } },
                      onOpenExecutionAssistant = { navController.navigate(LwflowRoutes.AI_EXECUTION_ASSISTANT) { launchSingleTop = true } },
                      onOpenFieldAssistant = { navController.navigate(LwflowRoutes.AI_FIELD_ASSISTANT) { launchSingleTop = true } },
                      onOpenUsageAnalytics = { navController.navigate(LwflowRoutes.AI_USAGE) { launchSingleTop = true } },
                      onOpenAiPreferences = { navController.navigate(LwflowRoutes.AI_PREFERENCES) { launchSingleTop = true } },
                      onOpenWorkspaceHub = { navController.navigate(LwflowRoutes.AI_WORKSPACE_HUB) { launchSingleTop = true } },
                      isEnhancingPrompt = isEnhancingPrompt,
                      enhancedPrompt = enhancedPrompt,
                      onEnhancePrompt = viewModel::enhancePrompt,
                      onClearEnhancedPrompt = viewModel::clearEnhancedPrompt,
                      models = aiModels,
                      onSelectModel = viewModel::selectAiModel,
                      onRetryMessage = { msg -> viewModel.retryAiChatMessage(msg, aiPreferences.defaultModelId) },
                      isPrimaryTab = true,
                      onBack = null,
                      onOpenHistory = { navController.navigate(LwflowRoutes.AI_CHAT_HISTORY) { launchSingleTop = true } },
                      directKeyHint = directApiState.savedKeyHint,
                      dashboardState = dashboardState,
                      installedPluginIds = installedPluginIds,
                      aiPreferences = aiPreferences,
                      aiUsageStats = aiUsageStats,
                      onOpenMcpHub = { navController.navigate(LwflowRoutes.MCP_HUB) { launchSingleTop = true } },
                      chatTasksById = chatTasksById,
                      onInstallPlugin = viewModel::installPluginFromChat,
                      onConnectPluginAccount = { taskId, pluginId ->
                        viewModel.beginConnectAccountFromChat(taskId, pluginId)
                        navController.navigate(LwflowRoutes.pluginConnect(pluginId)) { launchSingleTop = true }
                      },
                      onAllowPluginPermissions = viewModel::allowPluginPermissionsFromChat,
                      onSubmitTaskClarification = viewModel::submitClarificationFromChat,
                      onApproveTaskProposal = viewModel::approveProposalAndRunFromChat,
                      onEditTaskWorkflow = { taskId ->
                        viewModel.editChatTaskInWorkflowEditor(taskId) {
                          navController.navigate(LwflowRoutes.WORKFLOW_EDITOR) { launchSingleTop = true }
                        }
                      },
                      onResolveTaskApproval = viewModel::resolveChatExecutionApproval,
                      onRetryTask = viewModel::retryChatTaskFromChat,
                      onCancelTask = viewModel::cancelChatTaskFromChat,
                      onSelectWorkflowAiTab = { primaryAiMode = AiAiTabMode.WORKFLOW_AI },
                    )
                  }
                }

                composable(LwflowRoutes.AI_WORKSPACE_HUB) {
                  AiWorkspaceHubScreen(
                    dashboardState = dashboardState,
                    aiModels = aiModels,
                    aiPreferences = aiPreferences,
                    aiUsageStats = aiUsageStats,
                    onOpenWorkflowCreator = { navController.navigate(LwflowRoutes.AI_CREATOR) { launchSingleTop = true } },
                    onOpenAiChat = { navController.navigate(LwflowRoutes.AI_CHAT) { launchSingleTop = true } },
                    onOpenPromptEnhancer = { navController.navigate(LwflowRoutes.AI_PROMPT_ENHANCER) { launchSingleTop = true } },
                    onOpenAiAgents = { navController.navigate(LwflowRoutes.AI_AGENTS) { launchSingleTop = true } },
                    onOpenExecutionAssistant = { navController.navigate(LwflowRoutes.AI_EXECUTION_ASSISTANT) { launchSingleTop = true } },
                    onOpenFieldAssistant = { navController.navigate(LwflowRoutes.AI_FIELD_ASSISTANT) { launchSingleTop = true } },
                    onOpenModels = { navController.navigate(LwflowRoutes.AI_MODELS) { launchSingleTop = true } },
                    onOpenMcpHub = { navController.navigate(LwflowRoutes.MCP_HUB) { launchSingleTop = true } },
                    onOpenUsageAnalytics = { navController.navigate(LwflowRoutes.AI_USAGE) { launchSingleTop = true } },
                    onOpenAiPreferences = { navController.navigate(LwflowRoutes.AI_PREFERENCES) { launchSingleTop = true } },
                    onBack = { navController.popBackStack() },
                  )
                }

                composable(LwflowRoutes.INTEGRATIONS) {
                  IntegrationsHubScreen(
                    dashboardState = dashboardState,
                    installedPluginIds = installedPluginIds,
                    installingPluginIds = installingPluginIds,
                    onInstallPlugin = { pluginId, pluginName ->
                      viewModel.installPlugin(pluginId, pluginName)
                    },
                    onOpenPluginDetails = { def ->
                      navController.navigate(LwflowRoutes.pluginDetails(def.id)) { launchSingleTop = true }
                    },
                    onOpenConnectPlugin = { def ->
                      navController.navigate(LwflowRoutes.pluginConnect(def.id)) { launchSingleTop = true }
                    },
                    onOpenPluginOptions = { def ->
                      optionsSheetPluginId = def.id
                    },
                    onOpenInstalledPlugins = {
                      navController.navigate(LwflowRoutes.INSTALLED_PLUGINS) { launchSingleTop = true }
                    },
                    onOpenActionsLibrary = {
                      navController.navigate(LwflowRoutes.ACTIONS_LIBRARY) { launchSingleTop = true }
                    },
                    onOpenMcpHub = { navController.navigate(LwflowRoutes.MCP_HUB) { launchSingleTop = true } },
                    onOpenCustomIntegrations = { navController.navigate(LwflowRoutes.CUSTOM_INTEGRATIONS) { launchSingleTop = true } },
                    onOpenCredentialsVault = { navController.navigate(LwflowRoutes.CREDENTIALS) { launchSingleTop = true } },
                  )
                }

                composable(LwflowRoutes.INSTALLED_PLUGINS) {
                  val snapshot = (dashboardState as? UiState.Success)?.data
                  InstalledPluginsScreen(
                    installedPluginIds = installedPluginIds,
                    connections = snapshot?.connections.orEmpty(),
                    onBack = { navController.popBackStack() },
                    onOpenDetails = { def ->
                      navController.navigate(LwflowRoutes.pluginDetails(def.id)) { launchSingleTop = true }
                    },
                    onOpenConnect = { def ->
                      navController.navigate(LwflowRoutes.pluginConnect(def.id)) { launchSingleTop = true }
                    },
                    onOpenOptions = { def -> optionsSheetPluginId = def.id },
                    onBrowseStore = { navigateTab(LwflowRoutes.INTEGRATIONS) },
                  )
                }

                composable(LwflowRoutes.ACTIONS_LIBRARY) {
                  val snapshot = (dashboardState as? UiState.Success)?.data
                  val wsId = snapshot?.activeWorkspace?.workspaceId ?: "ws_default"
                  ActionsLibraryScreen(
                    installedPluginIds = installedPluginIds,
                    connections = snapshot?.connections.orEmpty(),
                    onBack = { navController.popBackStack() },
                    onAddAction = { entry ->
                      viewModel.addPluginActionToWorkflow(
                        workspaceId = wsId,
                        pluginId = entry.definition.id,
                        pluginName = entry.definition.name,
                        actionName = entry.actionName,
                        actionId = entry.actionId,
                      ) {
                        navController.navigate(LwflowRoutes.WORKFLOW_EDITOR) { launchSingleTop = true }
                      }
                    },
                    onOpenPluginDetails = { def ->
                      navController.navigate(LwflowRoutes.pluginDetails(def.id)) { launchSingleTop = true }
                    },
                  )
                }

                composable(
                  route = LwflowRoutes.PLUGIN_DETAILS,
                  arguments = listOf(navArgument("pluginId") { type = NavType.StringType }),
                ) { entry ->
                  val pluginId = entry.arguments?.getString("pluginId").orEmpty()
                  val def = IntegrationCatalog.integrations.firstOrNull { it.id == pluginId }
                  val snapshot = (dashboardState as? UiState.Success)?.data
                  val wsId = snapshot?.activeWorkspace?.workspaceId ?: "ws_default"
                  if (def == null) {
                    LaunchedEffect(Unit) { navController.popBackStack() }
                  } else {
                    val linked = snapshot?.connections.orEmpty().filter { it.integrationId == def.id }
                    val isInstalled = def.id in installedPluginIds || linked.isNotEmpty()
                    PluginDetailsScreen(
                      definition = def,
                      linkedAccounts = linked,
                      isInstalled = isInstalled,
                      isInstalling = def.id in installingPluginIds,
                      onBack = { navController.popBackStack() },
                      onInstall = { viewModel.installPlugin(def.id, def.name) },
                      onOpenConnect = {
                        navController.navigate(LwflowRoutes.pluginConnect(def.id)) { launchSingleTop = true }
                      },
                      onOpenOptions = { optionsSheetPluginId = def.id },
                      onTryInChat = { initialPrompt ->
                        navController.navigate(LwflowRoutes.AI_CHAT) { launchSingleTop = true }
                        if (initialPrompt.isNotBlank()) {
                          viewModel.sendAiChatMessage(initialPrompt)
                        }
                      },
                      onTestConnection = { acc, onResult ->
                        viewModel.verifyIntegrationConnection(acc) { msg ->
                          val failed = msg.contains("fail", ignoreCase = true) ||
                            msg.contains("error", ignoreCase = true) ||
                            msg.contains("missing", ignoreCase = true) ||
                            msg.contains("invalid", ignoreCase = true)
                          onResult(!failed, msg)
                        }
                      },
                      onDisconnectAccount = { acc ->
                        viewModel.disconnectIntegration(acc.connectionId, acc.integrationName)
                      },
                      onUninstall = {
                        viewModel.uninstallPlugin(
                          pluginId = def.id,
                          pluginName = def.name,
                          connectionIds = linked.map { it.connectionId },
                        )
                      },
                      onViewLogs = { optionsSheetPluginId = def.id },
                      permissionMode = com.example.domain.engine.PluginChatPermissionMode.fromWire(pluginPermissionModes[def.id]),
                      onChangePermissionMode = { mode -> viewModel.setPluginPermissionMode(def.id, mode) },
                    )
                  }
                }

                composable(
                  route = LwflowRoutes.PLUGIN_CONNECT,
                  arguments = listOf(navArgument("pluginId") { type = NavType.StringType }),
                ) { entry ->
                  val pluginId = entry.arguments?.getString("pluginId").orEmpty()
                  val def = IntegrationCatalog.integrations.firstOrNull { it.id == pluginId }
                  val snapshot = (dashboardState as? UiState.Success)?.data
                  val wsId = snapshot?.activeWorkspace?.workspaceId ?: "ws_default"
                  if (def == null) {
                    LaunchedEffect(Unit) { navController.popBackStack() }
                  } else {
                    val linked = snapshot?.connections.orEmpty().filter { it.integrationId == def.id }
                    ConnectAccountScreen(
                      definition = def,
                      linkedAccounts = linked,
                      isConnecting = isConnectingIntegration,
                      onBack = { navController.popBackStack() },
                      onTestConnection = { acc, onResult ->
                        viewModel.verifyIntegrationConnection(acc, onResult)
                      },
                      onDisconnect = { acc ->
                        viewModel.disconnectIntegration(acc.connectionId, acc.integrationName)
                      },
                      onSubmit = { authType, label, secret, _ ->
                        viewModel.connectIntegration(
                          workspaceId = wsId,
                          integrationId = def.id,
                          integrationName = def.name,
                          authType = authType,
                          accountLabel = label,
                          scopes = def.requiredScopes,
                          rawSecret = secret,
                        ) {
                          navController.navigate(LwflowRoutes.pluginSuccess(def.id, label)) {
                            popUpTo(LwflowRoutes.pluginConnect(def.id)) { inclusive = true }
                            launchSingleTop = true
                          }
                        }
                      },
                    )
                  }
                }

                composable(
                  route = LwflowRoutes.PLUGIN_SUCCESS,
                  arguments =
                    listOf(
                      navArgument("pluginId") { type = NavType.StringType },
                      navArgument("accountLabel") {
                        type = NavType.StringType
                        defaultValue = ""
                      },
                    ),
                ) { entry ->
                  val pluginId = entry.arguments?.getString("pluginId").orEmpty()
                  val accountLabel = entry.arguments?.getString("accountLabel").orEmpty()
                  val def = IntegrationCatalog.integrations.firstOrNull { it.id == pluginId }
                  if (def == null) {
                    LaunchedEffect(Unit) { navController.popBackStack() }
                  } else {
                    ConnectionSuccessScreen(
                      definition = def,
                      accountLabel = accountLabel,
                      onDone = { navController.popBackStack() },
                      onManageAccount = { navController.popBackStack() },
                      onTryInChat = {
                        navController.navigate(LwflowRoutes.AI_CHAT) { launchSingleTop = true }
                      },
                    )
                  }
                }

                composable(LwflowRoutes.CHROME) {
                  ChromeAutomationScreen(
                    dashboardState = dashboardState,
                    httpTestState = chromeHttpTestState,
                    bookmarks = chromeBookmarks,
                    history = chromeHistory,
                    shortcuts = chromeShortcuts,
                    browserTabs = browserTabs,
                    activeTabIndex = activeBrowserTabIndex,
                    discoverTab = discoverTab,
                    discoverTopics = chromeDiscoverTopics,
                    discoverArticlesState = discoverArticlesState,
                    browserTaskPlan = browserTaskPlan,
                    isSavingRelay = isSavingCustomConnector,
                    onRecordVisit = viewModel::recordChromeVisit,
                    onAddBookmark = viewModel::addChromeBookmark,
                    onRemoveBookmark = viewModel::removeChromeBookmark,
                    onClearBrowsingData = viewModel::clearChromeBrowsingData,
                    onAddShortcut = viewModel::addChromeShortcut,
                    onUpdateShortcut = viewModel::updateChromeShortcut,
                    onRemoveShortcut = viewModel::removeChromeShortcut,
                    onResetShortcuts = viewModel::resetChromeDefaultShortcuts,
                    onAddTab = { incognito -> viewModel.addBrowserTab(incognito = incognito) },
                    onSelectTab = viewModel::selectBrowserTab,
                    onCloseTab = viewModel::closeBrowserTab,
                    onUpdateTab = viewModel::updateBrowserTab,
                    onSaveTabBundle = viewModel::saveBrowserTabBundle,
                    onEnsureDiscoverLoaded = viewModel::ensureDiscoverFeedLoaded,
                    onSelectDiscoverTab = viewModel::selectDiscoverTab,
                    onToggleDiscoverTopic = viewModel::toggleDiscoverTopic,
                    onRefreshDiscover = { viewModel.refreshDiscoverFeed(force = true) },
                    onNotifyUser = viewModel::showMessage,
                    onGenerateTaskPlan = viewModel::generateBrowserTaskPlan,
                    onTogglePauseTaskPlan = viewModel::togglePauseBrowserPlan,
                    onStopTaskPlan = viewModel::stopBrowserPlan,
                    onMarkTaskStepDone = viewModel::markBrowserStepDone,
                    onRunHttpTest = viewModel::executeChromeHttpTest,
                    onSaveRelayConnector = viewModel::saveCustomIntegration,
                    onDeleteRelayConnector = viewModel::deleteCustomIntegration,
                    onCopied = { viewModel.showMessage("Copied Chrome relay payload") },
                    downloads = chromeDownloads,
                    onRecordDownload = viewModel::recordChromeDownload,
                    onRemoveDownload = viewModel::removeChromeDownload,
                    onDispatchCloudBrowserPlan = viewModel::dispatchBrowserPlanToCloud,
                  )
                }

                composable(LwflowRoutes.AI_CREATOR) {
                  val activeWsId =
                    (dashboardState as? UiState.Success)?.data?.activeWorkspace?.workspaceId ?: "ws_default"
                  AiWorkflowCreatorScreen(
                    dashboardState = dashboardState,
                    aiConversation = aiConversation,
                    enhancedPrompt = enhancedPrompt,
                    isGeneratingWorkflow = isGeneratingWorkflow,
                    isEnhancingPrompt = isEnhancingPrompt,
                    initialDraftPrompt = pendingCreatorDraftPrompt,
                    onConsumeInitialDraft = { pendingCreatorDraftPrompt = "" },
                    onBack = { navController.popBackStack() },
                    onOpenAiAgents = { navController.navigate(LwflowRoutes.AI_AGENTS) { launchSingleTop = true } },
                    aiModels = aiModels,
                    onOpenModels = { navController.navigate(LwflowRoutes.AI_MODELS) { launchSingleTop = true } },
                    onEnhancePrompt = viewModel::enhancePrompt,
                    onClearEnhancedPrompt = viewModel::clearEnhancedPrompt,
                    onSubmitPrompt = { prompt, model, attachments ->
                      viewModel.submitNaturalLanguagePrompt(prompt, model, attachments) { proposal ->
                        viewModel.saveProposalAsWorkflow(proposal, activeWsId, activate = false) { savedDraft ->
                          viewModel.openExistingWorkflowEditor(savedDraft)
                          navController.navigate(LwflowRoutes.WORKFLOW_EDITOR) { launchSingleTop = true }
                        }
                      }
                    },
                    onSaveProposal = { prop, wsId, activate ->
                      viewModel.saveProposalAsWorkflow(prop, wsId, activate)
                    },
                    onOpenWorkflowInEditor = { doc ->
                      viewModel.openExistingWorkflowEditor(doc)
                      navController.navigate(LwflowRoutes.WORKFLOW_EDITOR) { launchSingleTop = true }
                    },
                    onOpenAppIntegrationHub = { navigateTab(LwflowRoutes.INTEGRATIONS) },
                    onOpenHistory = { navController.navigate(LwflowRoutes.AI_WORKFLOW_HISTORY) { launchSingleTop = true } },
                    onNewConversation = viewModel::clearAiWorkflowConversation,
                    installedPluginIds = installedPluginIds,
                    isPrimaryTab = false,
                    onSelectAiChat = { navController.navigate(LwflowRoutes.AI_CHAT) { launchSingleTop = true } },
                    onOpenWorkspaceHub = { navController.navigate(LwflowRoutes.AI_WORKSPACE_HUB) { launchSingleTop = true } },
                    onOpenWorkflowBuilder = {
                      viewModel.openNewWorkflowEditor(activeWsId)
                      navController.navigate(LwflowRoutes.WORKFLOW_EDITOR) { launchSingleTop = true }
                    },
                  )
                }

                composable(LwflowRoutes.AI_WORKFLOW_HISTORY) {
                  AiWorkflowHistoryScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenConversation = { conversationId ->
                      viewModel.selectAiWorkflowConversation(conversationId)
                      val prevRoute = navController.previousBackStackEntry?.destination?.route
                      if (prevRoute == LwflowRoutes.AI_CREATOR) {
                        navController.popBackStack()
                      } else {
                        navController.navigate(LwflowRoutes.AI_CREATOR) { launchSingleTop = true }
                      }
                    },
                  )
                }

                composable(LwflowRoutes.AI_CHAT) {
                  AiChatScreen(
                    messages = aiChatMessages,
                    isSending = isSendingAiChat,
                    defaultModelId = aiPreferences.defaultModelId,
                    onSendMessage = viewModel::sendAiChatMessage,
                    onClearChat = viewModel::clearAiChat,
                    onOpenModels = { navController.navigate(LwflowRoutes.AI_MODELS) { launchSingleTop = true } },
                    onOpenWorkflows = { navigateTab(LwflowRoutes.WORKFLOWS) },
                    onSendMessageWithAttachments = { text, model, attachments ->
                      viewModel.sendAiChatMessage(text, model, attachments)
                    },
                    onOpenMediaStudio = { navController.navigate(LwflowRoutes.AI_MEDIA_STUDIO) { launchSingleTop = true } },
                    onOpenWorkflowCreator = { navController.navigate(LwflowRoutes.AI_CREATOR) { launchSingleTop = true } },
                    onOpenPromptEnhancer = { navController.navigate(LwflowRoutes.AI_PROMPT_ENHANCER) { launchSingleTop = true } },
                    onOpenAiAgents = { navController.navigate(LwflowRoutes.AI_AGENTS) { launchSingleTop = true } },
                    onOpenExecutionAssistant = { navController.navigate(LwflowRoutes.AI_EXECUTION_ASSISTANT) { launchSingleTop = true } },
                    onOpenFieldAssistant = { navController.navigate(LwflowRoutes.AI_FIELD_ASSISTANT) { launchSingleTop = true } },
                    onOpenUsageAnalytics = { navController.navigate(LwflowRoutes.AI_USAGE) { launchSingleTop = true } },
                    onOpenAiPreferences = { navController.navigate(LwflowRoutes.AI_PREFERENCES) { launchSingleTop = true } },
                    onOpenWorkspaceHub = { navController.navigate(LwflowRoutes.AI_WORKSPACE_HUB) { launchSingleTop = true } },
                    isEnhancingPrompt = isEnhancingPrompt,
                    enhancedPrompt = enhancedPrompt,
                    onEnhancePrompt = viewModel::enhancePrompt,
                    onClearEnhancedPrompt = viewModel::clearEnhancedPrompt,
                    models = aiModels,
                    onSelectModel = viewModel::selectAiModel,
                    onRetryMessage = { msg -> viewModel.retryAiChatMessage(msg, aiPreferences.defaultModelId) },
                    isPrimaryTab = false,
                    onBack = { navController.popBackStack() },
                    onOpenHistory = { navController.navigate(LwflowRoutes.AI_CHAT_HISTORY) { launchSingleTop = true } },
                    directKeyHint = directApiState.savedKeyHint,
                    dashboardState = dashboardState,
                    installedPluginIds = installedPluginIds,
                    chatTasksById = chatTasksById,
                    onInstallPlugin = viewModel::installPluginFromChat,
                    onConnectPluginAccount = { taskId, pluginId ->
                      viewModel.beginConnectAccountFromChat(taskId, pluginId)
                      navController.navigate(LwflowRoutes.pluginConnect(pluginId)) { launchSingleTop = true }
                    },
                    onAllowPluginPermissions = viewModel::allowPluginPermissionsFromChat,
                    onSubmitTaskClarification = viewModel::submitClarificationFromChat,
                    onApproveTaskProposal = viewModel::approveProposalAndRunFromChat,
                    onEditTaskWorkflow = { taskId ->
                      viewModel.editChatTaskInWorkflowEditor(taskId) {
                        navController.navigate(LwflowRoutes.WORKFLOW_EDITOR) { launchSingleTop = true }
                      }
                    },
                    onResolveTaskApproval = viewModel::resolveChatExecutionApproval,
                    onRetryTask = viewModel::retryChatTaskFromChat,
                    onCancelTask = viewModel::cancelChatTaskFromChat,
                  )
                }

                composable(LwflowRoutes.AI_CHAT_HISTORY) {
                  AiChatHistoryScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenConversation = { conversationId ->
                      viewModel.selectAiChatConversation(conversationId)
                      val prevRoute = navController.previousBackStackEntry?.destination?.route
                      if (prevRoute == LwflowRoutes.AI_HUB || prevRoute == LwflowRoutes.AI_CHAT) {
                        navController.popBackStack()
                      } else {
                        navController.navigate(LwflowRoutes.AI_CHAT) { launchSingleTop = true }
                      }
                    },
                  )
                }

                composable(LwflowRoutes.AI_PROMPT_ENHANCER) {
                  PromptEnhancerScreen(
                    enhancedPrompt = enhancedPrompt,
                    isEnhancing = isEnhancingPrompt,
                    defaultModelId = aiPreferences.defaultModelId,
                    onEnhancePrompt = viewModel::enhancePrompt,
                    onClearEnhanced = viewModel::clearEnhancedPrompt,
                    onOpenInCreator = { promptSpec ->
                      pendingCreatorDraftPrompt = promptSpec
                      navController.navigate(LwflowRoutes.AI_CREATOR) { launchSingleTop = true }
                    },
                    onBack = { navController.popBackStack() },
                  )
                }

                composable(LwflowRoutes.AI_EXECUTION_ASSISTANT) {
                  AiExecutionAssistantScreen(
                    dashboardState = dashboardState,
                    diagnosis = aiErrorDiagnosis,
                    isDiagnosing = isDiagnosingError,
                    onDiagnose = viewModel::diagnoseExecutionWithAi,
                    onApplyFixDraft = viewModel::applyAiFixDraft,
                    onDismissDiagnosis = viewModel::clearErrorDiagnosis,
                    onOpenExecutionDetail = { execId ->
                      navController.navigate(LwflowRoutes.executionDetail(execId)) { launchSingleTop = true }
                    },
                    onBack = { navController.popBackStack() },
                  )
                }

                composable(LwflowRoutes.AI_FIELD_ASSISTANT) {
                  AiFieldAssistantScreen(
                    dashboardState = dashboardState,
                    onSuggestField = viewModel::suggestNodeFieldWithAi,
                    onAcceptIntoWorkflowNode = { wf, updatedNode ->
                      viewModel.openExistingWorkflowEditor(wf)
                      viewModel.updateEditorNode(updatedNode)
                      viewModel.saveCurrentWorkflow(WorkflowStatus.DRAFT)
                    },
                    onBack = { navController.popBackStack() },
                  )
                }

                composable(LwflowRoutes.AI_MODELS) {
                  AiModelsScreen(
                    models = aiModels,
                    directApiState = directApiState,
                    testingModelId = testingAiModelId,
                    testingMode = testingConnectionMode,
                    onConnectAndFetchModels = { key, url, format, auth, headers ->
                      viewModel.connectAndFetchDirectModels(
                        rawApiKey = key,
                        rawBaseUrl = url,
                        formatOverride = format,
                        authOverride = auth,
                        customHeaders = headers,
                      )
                    },
                    onRefreshModels = viewModel::refreshDirectModels,
                    onSelectAvailableModel = { catalogModel ->
                      viewModel.selectAndVerifyDirectModel(catalogModel)
                    },
                    onClearDirectConnection = viewModel::clearDirectConnection,
                    onSaveAndTest = viewModel::saveAndTestAiModel,
                    onTestModel = viewModel::testExistingAiModel,
                    onSetDefaultModel = viewModel::setDefaultAiModel,
                    onSetModelActive = viewModel::setAiModelActive,
                    onDisconnectModel = viewModel::disconnectAiModel,
                    onDeleteModel = viewModel::deleteAiModel,
                    onBack = { navController.popBackStack() },
                  )
                }

                composable(LwflowRoutes.AI_USAGE) {
                  AiUsageAnalyticsScreen(
                    stats = aiUsageStats,
                    onBack = { navController.popBackStack() },
                  )
                }

                composable(LwflowRoutes.AI_PREFERENCES) {
                  AiPreferencesScreen(
                    preferences = aiPreferences,
                    models = aiModels,
                    onSavePreferences = viewModel::updateAiPreferences,
                    onBack = { navController.popBackStack() },
                  )
                }

                composable(LwflowRoutes.AI_AGENTS) {
                  AiAgentsScreen(
                    dashboardState = dashboardState,
                    aiTestState = aiTestState,
                    isSavingAgent = isSavingAiAgent,
                    aiModels = aiModels,
                    onOpenModels = { navController.navigate(LwflowRoutes.AI_MODELS) { launchSingleTop = true } },
                    onBack = { navController.popBackStack() },
                    onSaveAgent = viewModel::saveAiAgent,
                    onRunAgentTest = viewModel::runAiAgentTest,
                    onDeleteAgent = viewModel::deleteAiAgent,
                  )
                }

                composable(LwflowRoutes.APPROVALS) {
                  ApprovalsCenterScreen(
                    policy = approvalPolicy,
                    requests = pendingApprovals,
                    onSavePolicy = viewModel::setApprovalPolicy,
                    onResolveRequest = viewModel::resolveApprovalRequest,
                    onBack = { navController.popBackStack() },
                  )
                }

                composable(LwflowRoutes.EXECUTIONS) {
                  ExecutionsScreen(
                    dashboardState = dashboardState,
                    onOpenExecutionDetail = { execId ->
                      navController.navigate(LwflowRoutes.executionDetail(execId)) { launchSingleTop = true }
                    },
                    onBack = { navController.popBackStack() },
                  )
                }

                composable(LwflowRoutes.WORKSPACE) {
                  WorkspaceProfileScreen(
                    dashboardState = dashboardState,
                    authState = authState,
                    isFirebaseConfigured = isFirebaseConfigured,
                    themePreference = themePreference,
                    notificationsEnabled = notificationsEnabled,
                    failureAlertsEnabled = failureAlertsEnabled,
                    fallbackName = session.user.displayName,
                    fallbackEmail = session.user.email ?: if (session.isLocalSandbox) "Guest Local Mode" else "Operator account",
                    onSignInWithGoogle = onSignInWithGoogle,
                    onSignInWithEmail = onSignInWithEmail,
                    onSignOut = onSignOut,
                    onSyncCloudNow = viewModel::triggerCloudSync,
                    onSetThemePreference = viewModel::setThemePreference,
                    onSetNotificationsEnabled = viewModel::setNotificationsEnabled,
                    onSetFailureAlertsEnabled = viewModel::setFailureAlertsEnabled,
                    onSwitchWorkspace = viewModel::switchWorkspace,
                    onCreateWorkspace = viewModel::createWorkspace,
                    onOpenCredentialsVault = { navController.navigate(LwflowRoutes.CREDENTIALS) { launchSingleTop = true } },
                    onOpenThemeStudio = { navController.navigate(LwflowRoutes.THEME_STUDIO) { launchSingleTop = true } },
                    onOpenApprovals = { navController.navigate(LwflowRoutes.APPROVALS) { launchSingleTop = true } },
                    onResetSession = {
                      viewModel.resetThemeDefaults()
                      viewModel.showMessage("Workspace appearance & defaults restored")
                    },
                    onDeleteCloudData = viewModel::deleteAllWorkspaceData,
                    savedBackendUrl = backendBaseUrl,
                    backendHealth = backendHealth,
                    backendAuthEmail = backendAuthEmail,
                    isBackendAuthenticating = isBackendAuthenticating,
                    isTestingBackendHealth = isTestingBackendHealth,
                    isSyncingBackend = isSyncingBackend,
                    onTestBackendHealth = viewModel::saveAndTestBackendHealth,
                    onAuthenticateBackend = { url, email, password, isRegister ->
                      viewModel.authenticateBackend(url, email, password, isRegister)
                    },
                    onDisconnectBackend = viewModel::disconnectBackendSession,
                    onBuildBackupJson = viewModel::buildWorkspaceBackupJson,
                    onRestoreBackupJson = viewModel::restoreWorkspaceBackupJson,
                    onBack = { navController.popBackStack() },
                  )
                }

                composable(LwflowRoutes.WORKFLOW_EDITOR) {
                  val dashboardSnapshot = (dashboardState as? UiState.Success)?.data
                  val mcpServersSnapshot = dashboardSnapshot?.mcpServers.orEmpty()
                  val connectionsSnapshot = dashboardSnapshot?.connections.orEmpty()
                  val workflowsSnapshot = dashboardSnapshot?.workflows.orEmpty()
                  WorkflowEditorScreen(
                    editorState = editorState,
                    onBack = { navController.popBackStack() },
                    onUpdateMetadata = viewModel::updateEditorMetadata,
                    onSelectNode = viewModel::selectEditorNode,
                    onAddNode = { type -> viewModel.addEditorNode(type = type, label = type.label) },
                    onAddCatalogNode = { item ->
                      viewModel.addEditorNode(
                        type = item.nodeType,
                        label = item.name,
                        integrationId = item.integrationId,
                        configSummary = item.defaultConfigSummary,
                        endpointOrExpression = item.defaultEndpoint,
                        payloadTemplate = item.defaultPayload,
                        catalogId = item.id,
                      )
                    },
                    onUpdateNode = viewModel::updateEditorNode,
                    onDeleteNode = viewModel::deleteEditorNode,
                    onDuplicateNode = viewModel::duplicateEditorNode,
                    onAutoLayout = viewModel::autoLayoutEditorNodes,
                    onAddConnection = viewModel::addEditorConnection,
                    onRemoveConnection = viewModel::removeEditorConnection,
                    onUndo = viewModel::undoEditor,
                    onRedo = viewModel::redoEditor,
                    onValidate = { viewModel.validateCurrentWorkflow() },
                    onSaveDraft = { viewModel.saveCurrentWorkflow(WorkflowStatus.DRAFT) },
                    onToggleActivate = {
                      val next =
                        if (editorState.status == WorkflowStatus.ACTIVE) WorkflowStatus.INACTIVE
                        else WorkflowStatus.ACTIVE
                      viewModel.saveCurrentWorkflow(next)
                    },
                    onRunTestPreview = {
                      viewModel.runCurrentWorkflowTestPreview { execId ->
                        navController.navigate(LwflowRoutes.executionDetail(execId)) { launchSingleTop = true }
                      }
                    },
                    onMoveNode = viewModel::updateEditorNodePosition,
                    testingNodeId = testingSingleNodeId,
                    onTestSingleNode = viewModel::testSingleEditorNode,
                    onSuggestNodeField = viewModel::suggestNodeFieldWithAi,
                    isEditingWithAi = isEditingWorkflowWithAi,
                    onAiEditWorkflow = { instruction, onDone ->
                      viewModel.editCurrentWorkflowWithAi(instruction = instruction, onDone = onDone)
                    },
                    aiModels = aiModels,
                    mcpServers = mcpServersSnapshot,
                    selectedMcpToolIds = selectedMcpToolIds,
                    onSelectEdge = viewModel::selectEditorEdge,
                    onAddTypedConnection = viewModel::addEditorTypedConnection,
                    onUpdateConnection = viewModel::updateEditorConnection,
                    onToggleConnectionEnabled = viewModel::toggleEditorConnectionEnabled,
                    onReorderConnection = viewModel::reorderEditorConnection,
                    onReconnectConnection = viewModel::reconnectEditorConnection,
                    onCreateConnectedResourceNode = { consumerId, resType, cfg, role, mcpSrv ->
                      viewModel.createConnectedResourceNode(
                        consumerNodeId = consumerId,
                        resourceNodeType = resType,
                        aiModelConfig = cfg,
                        role = role,
                        mcpServer = mcpSrv,
                      )
                    },
                    initialCanvasMode = true,
                    onAddCatalogItemWithOptions = { item, connectFromSelected ->
                      viewModel.addEditorNode(
                        type = item.nodeType,
                        label = item.name,
                        integrationId = item.integrationId,
                        configSummary = item.defaultConfigSummary,
                        endpointOrExpression = item.defaultEndpoint,
                        payloadTemplate = item.defaultPayload,
                        connectFromSelected = connectFromSelected,
                        catalogId = item.id,
                      )
                    },
                    onToggleFavoriteCatalog = viewModel::toggleFavoriteCatalogNode,
                    onToggleMultiSelectNode = viewModel::toggleNodeMultiSelection,
                    onSetSelectedNodeIds = viewModel::setSelectedNodeIds,
                    onToggleSnapToGrid = viewModel::toggleSnapToGrid,
                    onToggleAutosave = viewModel::toggleAutosave,
                    onCopySelectedNodes = viewModel::copySelectedNodes,
                    onPasteClipboardNodes = viewModel::pasteClipboardNodes,
                    onDuplicateSelectedNodes = viewModel::duplicateSelectedNodes,
                    onDeleteSelectedNodes = viewModel::deleteSelectedNodes,
                    onGroupSelectedNodes = { viewModel.groupSelectedNodes() },
                    onUngroupSelectedNodes = viewModel::ungroupSelectedNodes,
                    onDuplicateWorkflow = { viewModel.duplicateOpenWorkflow() },
                    onRunInBackground = {
                      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !com.example.domain.engine.WorkflowNotificationHelper.hasNotificationPermission(context)
                      ) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                      } else {
                        viewModel.runCurrentWorkflowInBackground()
                      }
                    },
                    onPauseTestPreview = viewModel::pauseCurrentWorkflowTestPreview,
                    onCancelTestPreview = viewModel::cancelCurrentWorkflowTestPreview,
                    editorVersions = editorVersions,
                    onRestoreVersion = viewModel::restoreEditorVersion,
                    onRetryFailedNode = viewModel::retryFailedEditorNode,
                    onDiagnoseNodeWithAi = viewModel::diagnoseEditorNodeFailureWithAi,
                    isDiagnosingWithAi = isDiagnosingError,
                    activeNodeDiagnosis = aiErrorDiagnosis,
                    onApplyAiDiagnosisPatch = viewModel::applyAiNodePatchToEditor,
                    onDismissNodeDiagnosis = viewModel::clearErrorDiagnosis,
                    onPreviewOrApplyAiEdit = { instruction, modelChoice, requireDiffApproval, onDone ->
                      viewModel.previewOrApplyAiWorkflowEdit(
                        instruction = instruction,
                        modelChoice = modelChoice,
                        requireDiffApprovalForDestructive = requireDiffApproval,
                        onDone = onDone,
                      )
                    },
                    onApprovePendingAiEdit = viewModel::confirmPendingAiWorkflowEdit,
                    onDiscardPendingAiEdit = viewModel::discardPendingAiWorkflowEdit,
                    onExplainWorkflowWithAi = viewModel::explainCurrentWorkflowWithAi,
                    onClearWorkflowExplanation = viewModel::clearWorkflowExplanation,
                    onOptimizeWorkflowWithAi = viewModel::optimizeCurrentWorkflowWithAi,
                    onClearOptimizationReport = viewModel::clearOptimizationReport,
                    onExportWorkflowJson = viewModel::exportCurrentEditorWorkflowJson,
                    onImportWorkflowJson = { rawJson ->
                      viewModel.importWorkflowFromJson(editorState.workspaceId, rawJson) { doc ->
                        viewModel.openExistingWorkflowEditor(doc)
                      }
                    },
                    testingAiModelId = testingAiModelId,
                    onTestAiModelConnection = viewModel::testExistingAiModel,
                    ownerWorkflowId = editorState.workflowId.orEmpty(),
                    connectedAccounts = connectionsSnapshot,
                    availableWorkflows = workflowsSnapshot,
                    directApiState = directApiState,
                    onConnectAndFetchDirectModels = { rawKey, rawUrl, formatOverride, authOverride, headers, useStoredIfBlank ->
                      viewModel.connectAndFetchDirectModels(
                        rawApiKey = rawKey,
                        rawBaseUrl = rawUrl,
                        formatOverride = formatOverride,
                        authOverride = authOverride,
                        customHeaders = headers,
                        useStoredKeyIfBlank = useStoredIfBlank,
                      )
                    },
                    onSelectDirectCatalogModel = { catalogModel, onSelected ->
                      viewModel.selectAndVerifyDirectModel(catalogModel) { outcome ->
                        onSelected(outcome.savedConfig)
                      }
                    },
                    onSaveAndTestCustomModel = { modelName, rawApiKey, rawBaseUrl, apiFormat, onSaved ->
                      viewModel.saveAndTestAiModel(
                        editingModelId = null,
                        mode = AiConnectionMode.CUSTOM,
                        modelName = modelName,
                        rawApiKey = rawApiKey,
                        rawBaseUrl = rawBaseUrl,
                        apiFormat = apiFormat,
                      ) { outcome ->
                        onSaved(outcome.savedConfig)
                      }
                    },
                  )
                }

                composable(LwflowRoutes.MCP_HUB) {
                  McpHubScreen(
                    dashboardState = dashboardState,
                    isSyncingMcp = isSyncingMcp,
                    syncingServerId = syncingMcpServerId,
                    onBack = { navController.popBackStack() },
                    onSaveAndSyncMcp = { wsId, existingId, name, url, transport, authMode, reqApproval, token, onDone ->
                      viewModel.saveAndSyncMcpServer(wsId, existingId, name, url, transport, authMode, reqApproval, token, onDone)
                    },
                    onDeleteMcpServer = viewModel::deleteMcpServer,
                    onCallMcpTool = { serverId, toolName, args ->
                      viewModel.callMcpTool(serverId, toolName, args)
                    },
                    onToggleMcpTool = { serverId, toolName ->
                      viewModel.toggleMcpTool(serverId, toolName)
                    },
                    enabledMcpToolIds = viewModel.selectedMcpToolIds.value,
                  )
                }

                composable(LwflowRoutes.CUSTOM_INTEGRATIONS) {
                  CustomIntegrationsScreen(
                    dashboardState = dashboardState,
                    httpTestState = customHttpTestState,
                    isSavingConnector = isSavingCustomConnector,
                    onBack = { navController.popBackStack() },
                    onRunHttpTest = viewModel::executeCustomHttpTest,
                    onSaveCustomIntegration = viewModel::saveCustomIntegration,
                    onDeleteCustomIntegration = viewModel::deleteCustomIntegration,
                    onCopied = { viewModel.showMessage("Copied to clipboard") },
                  )
                }

                composable(LwflowRoutes.CREDENTIALS) {
                  CredentialsVaultScreen(
                    dashboardState = dashboardState,
                    onBack = { navController.popBackStack() },
                    onDisconnect = viewModel::disconnectIntegration,
                  )
                }

                composable(LwflowRoutes.TEAM_GOVERNANCE) {
                  TeamAndGovernanceScreen(
                    dashboardState = dashboardState,
                    activeEnvironment = activeEnvironment,
                    envVariables = envVariables,
                    workflowFolders = workflowFolders,
                    onSwitchEnvironment = viewModel::setActiveEnvironment,
                    onUpsertEnvVariable = viewModel::upsertEnvVariable,
                    onRemoveEnvVariable = viewModel::removeEnvVariable,
                    onSwitchWorkspace = viewModel::switchWorkspace,
                    onOpenWorkflows = { navigateTab(LwflowRoutes.WORKFLOWS) },
                    onBack = { navController.popBackStack() },
                  )
                }

                composable(LwflowRoutes.DEVELOPER_TOOLS) {
                  DeveloperToolsScreen(
                    dashboardState = dashboardState,
                    onOpenCustomIntegrations = { navController.navigate(LwflowRoutes.CUSTOM_INTEGRATIONS) { launchSingleTop = true } },
                    onOpenExecutions = { navController.navigate(LwflowRoutes.EXECUTIONS) { launchSingleTop = true } },
                    onOpenUiShowcase = { navController.navigate(LwflowRoutes.UI_SHOWCASE) { launchSingleTop = true } },
                    onCopied = { viewModel.showMessage("Copied cURL command") },
                    onBack = { navController.popBackStack() },
                  )
                }

                composable(LwflowRoutes.UI_SHOWCASE) {
                  UiComponentShowcaseScreen(
                    onBack = { navController.popBackStack() },
                  )
                }

                composable(LwflowRoutes.TERMINAL) {
                  TerminalScreen(
                    state = terminalState,
                    onLoadInfo = viewModel::loadTerminalInfo,
                    onRunCommand = viewModel::runTerminalCommand,
                    onClearConsole = viewModel::clearTerminalHistory,
                    onRefreshFiles = viewModel::refreshTerminalFiles,
                    onReadFile = viewModel::readTerminalFile,
                    onSaveFile = viewModel::saveTerminalFile,
                    onDeleteFile = viewModel::deleteTerminalFile,
                    onRunGit = { action, message, branch ->
                      viewModel.runTerminalGit(action, message, branch)
                    },
                    onRequestAiAssist = viewModel::requestTerminalAiAssist,
                    onOpenServerSettings = { navController.navigate(LwflowRoutes.WORKSPACE) { launchSingleTop = true } },
                    onBack = null,
                    isPrimaryTab = true,
                  )
                }

                composable(LwflowRoutes.AI_MEDIA_STUDIO) {
                  AiMediaStudioScreen(
                    mediaState = aiMediaState,
                    configuredModels = aiModels,
                    selectedModelName = aiPreferences.defaultModelId,
                    onGenerateImage = { prompt, aspectRatio, size, chosenModel ->
                      viewModel.generateAiImage(
                        prompt = prompt,
                        preferredModelIdOrName = chosenModel ?: aiPreferences.defaultModelId,
                        aspectRatio = aspectRatio,
                        size = size,
                      )
                    },
                    onGenerateVideo = { prompt, aspectRatio, durationSeconds, chosenModel ->
                      viewModel.generateAiVideo(
                        prompt = prompt,
                        preferredModelIdOrName = chosenModel ?: aiPreferences.defaultModelId,
                        aspectRatio = aspectRatio,
                        durationSeconds = durationSeconds,
                      )
                    },
                    onPollVideoStatus = { chosenModel ->
                      viewModel.pollAiVideoStatus(chosenModel ?: aiPreferences.defaultModelId)
                    },
                    onClearError = viewModel::clearAiMediaError,
                    onOpenAiModels = { navController.navigate(LwflowRoutes.AI_MODELS) { launchSingleTop = true } },
                    onBack = { navController.popBackStack() },
                  )
                }

                composable(LwflowRoutes.THEME_STUDIO) {
                  ThemeStudioScreen(
                    themePreference = themePreference,
                    selectedPresetId = themePresetId,
                    fontChoice = fontChoice,
                    cornerRadiusDp = cornerRadiusDp,
                    onSetThemePreference = viewModel::setThemePreference,
                    onSetThemePresetId = viewModel::setThemePresetId,
                    onSetFontChoice = viewModel::setFontChoice,
                    onSetCornerRadiusDp = viewModel::setCornerRadiusDp,
                    onResetDefaults = viewModel::resetThemeDefaults,
                    onBack = { navController.popBackStack() },
                  )
                }

                composable(LwflowRoutes.SUPPORT_INFO) {
                  SupportAndInfoScreen(
                    dashboardState = dashboardState,
                    onMarkNotificationsRead = viewModel::markAllNotificationsRead,
                    onOpenExecutionDetail = { execId ->
                      navController.navigate(LwflowRoutes.executionDetail(execId)) { launchSingleTop = true }
                    },
                    onBack = { navController.popBackStack() },
                  )
                }

                composable(
                  route = LwflowRoutes.EXECUTION_DETAIL,
                  arguments = listOf(navArgument("executionId") { type = NavType.StringType }),
                ) { entry ->
                  val executionId = entry.arguments?.getString("executionId").orEmpty()
                  ExecutionDetailScreen(
                    executionId = executionId,
                    dashboardState = dashboardState,
                    aiErrorDiagnosis = aiErrorDiagnosis,
                    isDiagnosingError = isDiagnosingError,
                    isRetryingExecution = editorState.isTesting,
                    onRetryExecution = { execId ->
                      viewModel.retryExecutionById(execId) { newExecId ->
                        navController.navigate(LwflowRoutes.executionDetail(newExecId)) { launchSingleTop = true }
                      }
                    },
                    onBack = { navController.popBackStack() },
                    onOpenWorkflowById = { wfId ->
                      val wf = (dashboardState as? UiState.Success)?.data?.workflows?.firstOrNull { it.workflowId == wfId }
                      if (wf != null) {
                        viewModel.openExistingWorkflowEditor(wf)
                        navController.navigate(LwflowRoutes.WORKFLOW_EDITOR) {
                          popUpTo(LwflowRoutes.WORKFLOW_EDITOR) { inclusive = true }
                          launchSingleTop = true
                        }
                      }
                    },
                    onOpenWorkflowNode = { wfId, focusNodeId ->
                      val wf = (dashboardState as? UiState.Success)?.data?.workflows?.firstOrNull { it.workflowId == wfId }
                      if (wf != null) {
                        viewModel.openWorkflowEditorFocusedOnNode(wf, focusNodeId)
                        navController.navigate(LwflowRoutes.WORKFLOW_EDITOR) {
                          popUpTo(LwflowRoutes.WORKFLOW_EDITOR) { inclusive = true }
                          launchSingleTop = true
                        }
                      }
                    },
                    onCopied = { viewModel.showMessage("Copied execution log") },
                    onDiagnoseWithAi = viewModel::diagnoseExecutionWithAi,
                    onApplyAiFix = viewModel::applyAiFixDraft,
                    onDismissDiagnosis = viewModel::clearErrorDiagnosis,
                  )
                }
              }
            }
          }
        }
      }
    }

    optionsSheetPluginId?.let { pluginId ->
      val def = IntegrationCatalog.integrations.firstOrNull { it.id == pluginId }
      if (def != null) {
        val snapshot = (dashboardState as? UiState.Success)?.data
        val linked = snapshot?.connections.orEmpty().filter { it.integrationId == def.id }
        val isInstalled = def.id in installedPluginIds || linked.isNotEmpty()
        PluginOptionsSheet(
          definition = def,
          linkedAccounts = linked,
          isInstalled = isInstalled,
          logs = pluginLogs[def.id].orEmpty(),
          onDismiss = { optionsSheetPluginId = null },
          onManageAccount = {
            navController.navigate(LwflowRoutes.pluginConnect(def.id)) { launchSingleTop = true }
          },
          onViewPermissions = {
            navController.navigate(LwflowRoutes.pluginDetails(def.id)) { launchSingleTop = true }
          },
          onCheckStatus = {
            val firstAcc = linked.firstOrNull()
            if (firstAcc != null) {
              viewModel.verifyIntegrationConnection(firstAcc)
            } else {
              viewModel.showMessage("${def.name}: ${if (isInstalled) "Installed (Not connected)" else "Not installed"}")
            }
          },
          onDisconnect = { acc ->
            viewModel.disconnectIntegration(acc.connectionId, acc.integrationName)
          },
          onUninstall = {
            viewModel.uninstallPlugin(
              pluginId = def.id,
              pluginName = def.name,
              connectionIds = linked.map { it.connectionId },
            )
          },
        )
      }
    }

    if (showGlobalSearchDialog) {
      GlobalSearchDialog(
        query = globalSearchQuery,
        recentSearches = recentSearches,
        results = globalSearchResults,
        onQueryChange = { q ->
          globalSearchQuery = q
          viewModel.searchWorkspaceAll(q, recordRecent = false)
        },
        onSubmitSearch = { q ->
          globalSearchQuery = q
          viewModel.searchWorkspaceAll(q, recordRecent = true)
        },
        onClearRecent = viewModel::clearRecentSearchHistory,
        onDismiss = { showGlobalSearchDialog = false },
        onSelectWorkflow = { wf ->
          viewModel.searchWorkspaceAll(globalSearchQuery, recordRecent = true)
          showGlobalSearchDialog = false
          viewModel.openExistingWorkflowEditor(wf)
          navController.navigate(LwflowRoutes.WORKFLOW_EDITOR) { launchSingleTop = true }
        },
        onSelectChat = { conv ->
          viewModel.searchWorkspaceAll(globalSearchQuery, recordRecent = true)
          showGlobalSearchDialog = false
          viewModel.selectAiChatConversation(conv.conversationId)
          navController.navigate(LwflowRoutes.AI_CHAT) { launchSingleTop = true }
        },
        onSelectWorkflowThread = { thread ->
          viewModel.searchWorkspaceAll(globalSearchQuery, recordRecent = true)
          showGlobalSearchDialog = false
          viewModel.selectAiWorkflowConversation(thread.conversationId)
          navController.navigate(LwflowRoutes.AI_CREATOR) { launchSingleTop = true }
        },
        onSelectExecution = { exec ->
          viewModel.searchWorkspaceAll(globalSearchQuery, recordRecent = true)
          showGlobalSearchDialog = false
          navController.navigate(LwflowRoutes.executionDetail(exec.executionId)) { launchSingleTop = true }
        },
        onSelectPlugin = { plugin ->
          viewModel.searchWorkspaceAll(globalSearchQuery, recordRecent = true)
          showGlobalSearchDialog = false
          navController.navigate(LwflowRoutes.pluginDetails(plugin.id)) { launchSingleTop = true }
        },
      )
    }
  }
}

@Composable
private fun GlobalSearchDialog(
  query: String,
  recentSearches: List<String>,
  results: com.example.ui.viewmodel.WorkspaceSearchResults,
  onQueryChange: (String) -> Unit,
  onSubmitSearch: (String) -> Unit,
  onClearRecent: () -> Unit,
  onDismiss: () -> Unit,
  onSelectWorkflow: (com.example.domain.model.WorkflowDocument) -> Unit,
  onSelectChat: (com.example.domain.model.AiChatConversation) -> Unit,
  onSelectWorkflowThread: (com.example.domain.model.AiWorkflowConversation) -> Unit,
  onSelectExecution: (com.example.domain.model.WorkflowExecution) -> Unit,
  onSelectPlugin: (com.example.domain.model.IntegrationDefinition) -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Search Workspace", fontWeight = FontWeight.Bold)
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.defaultMinSize(48.dp, 48.dp).testTag("global_search_close_button"),
        ) {
          Icon(Icons.Default.Close, contentDescription = "Close global search")
        }
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = query,
          onValueChange = onQueryChange,
          singleLine = true,
          label = { Text("Workflows, chats, executions, plugins") },
          leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
          trailingIcon = {
            if (query.isNotEmpty()) {
              IconButton(
                onClick = { onQueryChange("") },
                modifier = Modifier.defaultMinSize(48.dp, 48.dp),
              ) {
                Icon(Icons.Default.Close, contentDescription = "Clear search query")
              }
            }
          },
          modifier = Modifier.fillMaxWidth().testTag("global_search_input"),
        )

        if (recentSearches.isNotEmpty()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Recent", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            TextButton(
              onClick = onClearRecent,
              modifier = Modifier.defaultMinSize(48.dp, 48.dp).testTag("clear_recent_searches_button"),
            ) {
              Text("Clear")
            }
          }
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(recentSearches) { recent ->
              FilterChip(
                selected = query.equals(recent, ignoreCase = true),
                onClick = { onSubmitSearch(recent) },
                label = { Text(recent, maxLines = 1, overflow = TextOverflow.Ellipsis) },
              )
            }
          }
        }

        val totalCount =
          results.workflows.size +
            results.chats.size +
            results.workflowThreads.size +
            results.executions.size +
            results.plugins.size

        if (totalCount == 0) {
          Text(
            "No matching workflows, chats, executions, or plugins found.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            if (results.workflows.isNotEmpty()) {
              item { SearchSectionLabel("Workflows (${results.workflows.size})") }
              items(results.workflows, key = { "wf_${it.workflowId}" }) { wf ->
                SearchResultRow(
                  title = wf.name,
                  subtitle = "${wf.status} • ${wf.nodeCount} nodes",
                  onClick = { onSelectWorkflow(wf) },
                  tag = "search_result_wf_${wf.workflowId}",
                )
              }
            }
            if (results.workflowThreads.isNotEmpty()) {
              item { SearchSectionLabel("Workflow AI (${results.workflowThreads.size})") }
              items(results.workflowThreads, key = { "wft_${it.conversationId}" }) { thread ->
                SearchResultRow(
                  title = thread.title,
                  subtitle = "Workflow AI conversation",
                  onClick = { onSelectWorkflowThread(thread) },
                  tag = "search_result_wft_${thread.conversationId}",
                )
              }
            }
            if (results.chats.isNotEmpty()) {
              item { SearchSectionLabel("AI Chats (${results.chats.size})") }
              items(results.chats, key = { "chat_${it.conversationId}" }) { conv ->
                SearchResultRow(
                  title = conv.title,
                  subtitle = "AI Chat conversation",
                  onClick = { onSelectChat(conv) },
                  tag = "search_result_chat_${conv.conversationId}",
                )
              }
            }
            if (results.executions.isNotEmpty()) {
              item { SearchSectionLabel("Executions (${results.executions.size})") }
              items(results.executions, key = { "exec_${it.executionId}" }) { exec ->
                SearchResultRow(
                  title = exec.workflowName,
                  subtitle = "${exec.status} • ${exec.durationMs}ms",
                  onClick = { onSelectExecution(exec) },
                  tag = "search_result_exec_${exec.executionId}",
                )
              }
            }
            if (results.plugins.isNotEmpty()) {
              item { SearchSectionLabel("Plugins (${results.plugins.size})") }
              items(results.plugins, key = { "plug_${it.id}" }) { plugin ->
                SearchResultRow(
                  title = plugin.name,
                  subtitle = "${plugin.category.title} • ${plugin.summary}",
                  onClick = { onSelectPlugin(plugin) },
                  tag = "search_result_plugin_${plugin.id}",
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = { onSubmitSearch(query) },
        modifier = Modifier.defaultMinSize(48.dp, 48.dp).testTag("global_search_submit_button"),
      ) {
        Text("Search")
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.defaultMinSize(48.dp, 48.dp),
      ) {
        Text("Close")
      }
    },
  )
}

@Composable
private fun SearchSectionLabel(title: String) {
  Text(
    text = title,
    style = MaterialTheme.typography.labelSmall,
    fontWeight = FontWeight.Bold,
    color = MaterialTheme.colorScheme.primary,
    modifier = Modifier.padding(top = 4.dp),
  )
}

@Composable
private fun SearchResultRow(
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  tag: String,
) {
  Surface(
    shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    modifier =
      Modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 48.dp)
        .clickable(onClick = onClick)
        .testTag(tag),
  ) {
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
