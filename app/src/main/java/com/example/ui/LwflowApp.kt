package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.LWflowNavigationDrawer
import kotlinx.coroutines.launch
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
import com.example.auth.navigation.AuthNavigation
import com.example.auth.presentation.AuthContainer
import com.example.auth.presentation.AuthViewModel
import com.example.data.local.ConnectivityObserver
import com.example.data.local.LwflowDatabase
import com.example.data.local.UserPreferencesDataStore
import com.example.data.remote.AutomationRepository
import com.example.data.remote.safeFirebaseAuth
import com.example.domain.model.ThemePreference
import com.example.domain.model.UiState
import com.example.domain.model.WorkflowStatus
import com.example.ui.screens.AiAgentsScreen
import com.example.ui.screens.ChromeAutomationScreen
import com.example.ui.screens.CredentialsVaultScreen
import com.example.ui.screens.CustomIntegrationsScreen
import com.example.ui.screens.ExecutionDetailScreen
import com.example.ui.screens.ExecutionsScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.IntegrationsHubScreen
import com.example.ui.screens.McpHubScreen
import com.example.ui.screens.WorkflowEditorScreen
import com.example.ui.screens.WorkflowsScreen
import com.example.ui.screens.WorkspaceProfileScreen
import com.example.ui.theme.LWflowTheme
import com.example.ui.viewmodel.LwflowViewModel

object LwflowRoutes {
  const val HOME = "home"
  const val WORKFLOWS = "workflows"
  const val AI_AGENTS = "ai_agents"
  const val CHROME = "chrome"
  const val INTEGRATIONS = "integrations"
  const val EXECUTIONS = "executions"
  const val WORKSPACE = "workspace"
  const val WORKFLOW_EDITOR = "workflow_editor"
  const val MCP_HUB = "mcp_hub"
  const val CUSTOM_INTEGRATIONS = "custom_integrations"
  const val CREDENTIALS = "credentials"
  const val EXECUTION_DETAIL = "execution/{executionId}"

  fun executionDetail(executionId: String) = "execution/$executionId"
}

data class PrimaryTab(
  val route: String,
  val label: String,
  val contentDescription: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

// Five main authenticated LWflow destinations in exact order:
// 1. Home, 2. Workflows, 3. AI, 4. Chrome, 5. App Integration Hub
val primaryTabs =
  listOf(
    PrimaryTab(LwflowRoutes.HOME, "Home", "Home", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    PrimaryTab(LwflowRoutes.WORKFLOWS, "Workflows", "Workflows", Icons.Filled.AccountTree, Icons.Outlined.AccountTree),
    PrimaryTab(LwflowRoutes.AI_AGENTS, "AI", "AI", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    PrimaryTab(LwflowRoutes.CHROME, "Chrome", "Chrome", Icons.Filled.Language, Icons.Outlined.Language),
    PrimaryTab(LwflowRoutes.INTEGRATIONS, "Apps", "App Integration Hub", Icons.Filled.Extension, Icons.Outlined.Extension),
  )

@Composable
fun LwflowAppRoot() {
  val context = LocalContext.current
  val prefs = remember(context) { UserPreferencesDataStore(context.applicationContext) }
  val themePref by
    prefs.themePreference.collectAsStateWithLifecycle(initialValue = ThemePreference.SYSTEM)
  val isDark =
    when (themePref) {
      ThemePreference.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
      ThemePreference.LIGHT -> false
      ThemePreference.DARK -> true
    }

  val authViewModel: AuthViewModel = viewModel(factory = AuthContainer.viewModelFactory())
  val authState by authViewModel.authState.collectAsStateWithLifecycle()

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

  LWflowTheme(darkTheme = isDark) {
    AuthNavigation(
      authState = authState,
      isFirebaseConfigured = authViewModel.isFirebaseConfigured,
      firebaseConfigError = authViewModel.firebaseConfigError,
      onGoogleSignIn = authViewModel::signInWithGoogle,
      onRetryAuth = authViewModel::retryAuthentication,
      onContinueSandbox = authViewModel::enterLocalSandbox,
      authenticatedContent = { session ->
        key(session.user.uid) {
          AuthenticatedAutomationShell(
            session = session,
            onSignOut = authViewModel::signOut,
          )
        }
      },
    )
  }
}

@Composable
private fun AuthenticatedAutomationShell(
  session: AuthSession,
  onSignOut: () -> Unit,
) {
  val context = LocalContext.current
  val firebaseUser = remember(context, session.user.uid) {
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
  val isCreatingStarter by viewModel.isCreatingStarter.collectAsStateWithLifecycle()
  val chromeHttpTestState by viewModel.chromeHttpTestState.collectAsStateWithLifecycle()
  val customHttpTestState by viewModel.customHttpTestState.collectAsStateWithLifecycle()
  val isSyncingMcp by viewModel.isSyncingMcp.collectAsStateWithLifecycle()
  val syncingMcpServerId by viewModel.syncingMcpServerId.collectAsStateWithLifecycle()
  val isConnectingIntegration by viewModel.isConnectingIntegration.collectAsStateWithLifecycle()
  val isSavingCustomConnector by viewModel.isSavingCustomConnector.collectAsStateWithLifecycle()
  val isSavingAiAgent by viewModel.isSavingAiAgent.collectAsStateWithLifecycle()
  val aiTestState by viewModel.aiTestState.collectAsStateWithLifecycle()
  val themePreference by viewModel.themePreference.collectAsStateWithLifecycle()
  val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
  val failureAlertsEnabled by viewModel.failureAlertsEnabled.collectAsStateWithLifecycle()
  val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(snackbarMessage) {
    if (snackbarMessage != null) {
      snackbarHostState.showSnackbar(snackbarMessage!!)
      viewModel.dismissSnackbar()
    }
  }

  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route
  val showPrimaryChrome = currentRoute in primaryTabs.map { it.route }

  fun navigateTab(route: String) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
  val scope = rememberCoroutineScope()

  LWflowNavigationDrawer(
    drawerState = drawerState,
    currentRoute = currentRoute,
    session = session,
    onNavigate = { route ->
      scope.launch { drawerState.close() }
      if (route in primaryTabs.map { it.route }) {
        navigateTab(route)
      } else {
        navController.navigate(route) { launchSingleTop = true }
      }
    },
    onSignOut = onSignOut,
  ) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useRail = maxWidth >= 840.dp

      Scaffold(
        snackbarHost = {
          val editorBarPad = if (currentRoute == LwflowRoutes.WORKFLOW_EDITOR) 76.dp else 0.dp
          val hostModifier =
            if (showPrimaryChrome) Modifier
            else Modifier.navigationBarsPadding().padding(bottom = editorBarPad)
          SnackbarHost(snackbarHostState, modifier = hostModifier)
        },
        contentWindowInsets = if (showPrimaryChrome) WindowInsets.navigationBars else WindowInsets(0, 0, 0, 0),
        bottomBar = {
          if (showPrimaryChrome && !useRail) {
            NavigationBar(windowInsets = WindowInsets.navigationBars) {
              primaryTabs.forEach { tab ->
                val selected = currentRoute == tab.route
                NavigationBarItem(
                  selected = selected,
                  onClick = { navigateTab(tab.route) },
                  icon = {
                    Icon(
                      imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                      contentDescription = tab.contentDescription,
                    )
                  },
                  label = { Text(tab.label, maxLines = 1) },
                  modifier = Modifier.testTag("nav_tab_${tab.route}"),
                )
              }
            }
          }
        },
      ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (showPrimaryChrome && useRail) {
          NavigationRail {
            primaryTabs.forEach { tab ->
              val selected = currentRoute == tab.route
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
                onNewWorkflow = { wsId ->
                  viewModel.openNewWorkflowEditor(wsId)
                  navController.navigate(LwflowRoutes.WORKFLOW_EDITOR) { launchSingleTop = true }
                },
                onOpenWorkflows = { navigateTab(LwflowRoutes.WORKFLOWS) },
                onOpenIntegrations = { navigateTab(LwflowRoutes.INTEGRATIONS) },
                onOpenMcpHub = { navController.navigate(LwflowRoutes.MCP_HUB) { launchSingleTop = true } },
                onOpenCustomIntegrations = { navController.navigate(LwflowRoutes.CUSTOM_INTEGRATIONS) { launchSingleTop = true } },
                onOpenAiAgents = { navigateTab(LwflowRoutes.AI_AGENTS) },
                onOpenExecutionDetail = { execId ->
                  navController.navigate(LwflowRoutes.executionDetail(execId)) { launchSingleTop = true }
                },
                onSwitchWorkspace = viewModel::switchWorkspace,
                onMarkNotificationsRead = viewModel::markAllNotificationsRead,
                onOpenExecutions = { navController.navigate(LwflowRoutes.EXECUTIONS) { launchSingleTop = true } },
                onOpenWorkspaceSettings = { navController.navigate(LwflowRoutes.WORKSPACE) { launchSingleTop = true } },
              )
            }

            composable(LwflowRoutes.WORKFLOWS) {
              WorkflowsScreen(
                dashboardState = dashboardState,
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
                onDuplicate = viewModel::duplicateWorkflow,
                onArchive = viewModel::archiveWorkflow,
                onDelete = viewModel::deleteWorkflow,
                isCreatingStarter = isCreatingStarter,
                onRestore = viewModel::restoreWorkflow,
              )
            }

            composable(LwflowRoutes.AI_AGENTS) {
              AiAgentsScreen(
                dashboardState = dashboardState,
                aiTestState = aiTestState,
                isSavingAgent = isSavingAiAgent,
                onBack = null,
                onSaveAgent = viewModel::saveAiAgent,
                onRunAgentTest = viewModel::runAiAgentTest,
                onDeleteAgent = viewModel::deleteAiAgent,
              )
            }

            composable(LwflowRoutes.CHROME) {
              ChromeAutomationScreen(
                dashboardState = dashboardState,
                httpTestState = chromeHttpTestState,
                isSavingRelay = isSavingCustomConnector,
                onRunHttpTest = viewModel::executeChromeHttpTest,
                onSaveRelayConnector = viewModel::saveCustomIntegration,
                onDeleteRelayConnector = viewModel::deleteCustomIntegration,
                onCopied = { viewModel.showMessage("Copied Chrome relay payload") },
              )
            }

            composable(LwflowRoutes.INTEGRATIONS) {
              IntegrationsHubScreen(
                dashboardState = dashboardState,
                isConnectingIntegration = isConnectingIntegration,
                onConnectIntegration = viewModel::connectIntegration,
                onDisconnectIntegration = viewModel::disconnectIntegration,
                onOpenMcpHub = { navController.navigate(LwflowRoutes.MCP_HUB) { launchSingleTop = true } },
                onOpenCustomIntegrations = { navController.navigate(LwflowRoutes.CUSTOM_INTEGRATIONS) { launchSingleTop = true } },
                onOpenAiAgents = { navigateTab(LwflowRoutes.AI_AGENTS) },
                onOpenCredentialsVault = { navController.navigate(LwflowRoutes.CREDENTIALS) { launchSingleTop = true } },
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
                themePreference = themePreference,
                notificationsEnabled = notificationsEnabled,
                failureAlertsEnabled = failureAlertsEnabled,
                fallbackName = session.user.displayName,
                fallbackEmail = session.user.email ?: if (session.isLocalSandbox) "Local sandbox mode" else "Operator account",
                onSetThemePreference = viewModel::setThemePreference,
                onSetNotificationsEnabled = viewModel::setNotificationsEnabled,
                onSetFailureAlertsEnabled = viewModel::setFailureAlertsEnabled,
                onSwitchWorkspace = viewModel::switchWorkspace,
                onCreateWorkspace = viewModel::createWorkspace,
                onOpenCredentialsVault = { navController.navigate(LwflowRoutes.CREDENTIALS) { launchSingleTop = true } },
                onSignOut = onSignOut,
                onDeleteCloudData = viewModel::deleteAllWorkspaceData,
                onBack = { navController.popBackStack() },
              )
            }

            composable(LwflowRoutes.WORKFLOW_EDITOR) {
              WorkflowEditorScreen(
                editorState = editorState,
                onBack = { navController.popBackStack() },
                onUpdateMetadata = viewModel::updateEditorMetadata,
                onSelectNode = viewModel::selectEditorNode,
                onAddNode = { type -> viewModel.addEditorNode(type = type, label = type.label) },
                onUpdateNode = viewModel::updateEditorNode,
                onDeleteNode = viewModel::deleteEditorNode,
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

            composable(
              route = LwflowRoutes.EXECUTION_DETAIL,
              arguments = listOf(navArgument("executionId") { type = NavType.StringType }),
            ) { entry ->
              val executionId = entry.arguments?.getString("executionId").orEmpty()
              ExecutionDetailScreen(
                executionId = executionId,
                dashboardState = dashboardState,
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
                onCopied = { viewModel.showMessage("Copied execution log") },
              )
            }
          }
        }
      }
    }
  }
}
}
