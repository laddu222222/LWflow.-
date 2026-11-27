package com.example.ui

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Workspaces
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Workspaces
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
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
import com.example.data.local.ConnectivityObserver
import com.example.data.local.LwflowDatabase
import com.example.data.local.UserPreferencesDataStore
import com.example.data.remote.AutomationRepository
import com.example.data.remote.authStateFlow
import com.example.data.remote.safeCredentialManager
import com.example.data.remote.safeFirebaseAuth
import com.example.data.remote.signOut
import com.example.domain.model.ThemePreference
import com.example.domain.model.UiState
import com.example.domain.model.WorkflowStatus
import com.example.ui.screens.AiAgentsScreen
import com.example.ui.screens.AuthScreen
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
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.flowOf

private object LwflowRoutes {
  const val HOME = "home"
  const val WORKFLOWS = "workflows"
  const val INTEGRATIONS = "integrations"
  const val EXECUTIONS = "executions"
  const val WORKSPACE = "workspace"
  const val WORKFLOW_EDITOR = "workflow_editor"
  const val MCP_HUB = "mcp_hub"
  const val CUSTOM_INTEGRATIONS = "custom_integrations"
  const val AI_AGENTS = "ai_agents"
  const val CREDENTIALS = "credentials"
  const val EXECUTION_DETAIL = "execution/{executionId}"

  fun executionDetail(executionId: String) = "execution/$executionId"
}

private data class PrimaryTab(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

private val primaryTabs =
  listOf(
    PrimaryTab(LwflowRoutes.HOME, "Home", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    PrimaryTab(LwflowRoutes.WORKFLOWS, "Workflows", Icons.Filled.AccountTree, Icons.Outlined.AccountTree),
    PrimaryTab(LwflowRoutes.INTEGRATIONS, "Apps", Icons.Filled.Extension, Icons.Outlined.Extension),
    PrimaryTab(LwflowRoutes.EXECUTIONS, "Runs", Icons.Filled.History, Icons.Outlined.History),
    PrimaryTab(LwflowRoutes.WORKSPACE, "Workspace", Icons.Filled.Workspaces, Icons.Outlined.Workspaces),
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

  val auth = remember(context) { safeFirebaseAuth(context) }
  val currentUser by
    remember(auth) { auth?.authStateFlow() ?: flowOf(null) }
      .collectAsStateWithLifecycle(initialValue = auth?.currentUser)
  var offlineSandbox by remember { mutableStateOf(false) }

  LWflowTheme(darkTheme = isDark) {
    val user = currentUser
    when {
      user != null -> {
        key(user.uid) {
          AuthenticatedAutomationShell(user = user, auth = auth, onExitSandbox = {})
        }
      }
      auth == null && offlineSandbox -> {
        key("local_sandbox") {
          AuthenticatedAutomationShell(
            user = null,
            auth = null,
            onExitSandbox = { offlineSandbox = false },
          )
        }
      }
      else -> {
        AuthScreen(
          isFirebaseConfigured = auth != null,
          onContinueOffline = { offlineSandbox = true },
          onAuthSuccess = {},
        )
      }
    }
  }
}

@Composable
private fun AuthenticatedAutomationShell(
  user: FirebaseUser?,
  auth: FirebaseAuth?,
  onExitSandbox: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { safeCredentialManager(context) }
  val effectiveUid = user?.uid ?: "local_sandbox"

  val viewModel: LwflowViewModel =
    viewModel(
      key = effectiveUid,
      factory =
        viewModelFactory {
          initializer {
            val app = checkNotNull(this[APPLICATION_KEY]) as Application
            val dao = LwflowDatabase.getInstance(app).localDao()
            LwflowViewModel(
              repository = AutomationRepository(app, dao),
              localDao = dao,
              preferences = UserPreferencesDataStore(app),
              connectivityObserver = ConnectivityObserver(app),
              currentUserId = effectiveUid,
              currentUser = user,
            )
          }
        },
    )

  val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
  val editorState by viewModel.editorState.collectAsStateWithLifecycle()
  val httpTestState by viewModel.httpTestState.collectAsStateWithLifecycle()
  val isSyncingMcp by viewModel.isSyncingMcp.collectAsStateWithLifecycle()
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

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 840.dp

    Scaffold(
      snackbarHost = { SnackbarHost(snackbarHostState) },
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
                    contentDescription = tab.label,
                  )
                },
                label = { Text(tab.label) },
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
                    contentDescription = tab.label,
                  )
                },
                label = { Text(tab.label) },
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
                fallbackDisplayName = user?.displayName ?: "Operator",
                onNewWorkflow = { wsId ->
                  viewModel.openNewWorkflowEditor(wsId)
                  navController.navigate(LwflowRoutes.WORKFLOW_EDITOR)
                },
                onOpenWorkflows = { navigateTab(LwflowRoutes.WORKFLOWS) },
                onOpenIntegrations = { navigateTab(LwflowRoutes.INTEGRATIONS) },
                onOpenMcpHub = { navController.navigate(LwflowRoutes.MCP_HUB) },
                onOpenCustomIntegrations = { navController.navigate(LwflowRoutes.CUSTOM_INTEGRATIONS) },
                onOpenAiAgents = { navController.navigate(LwflowRoutes.AI_AGENTS) },
                onOpenExecutionDetail = { execId ->
                  navController.navigate(LwflowRoutes.executionDetail(execId))
                },
                onSwitchWorkspace = viewModel::switchWorkspace,
                onMarkNotificationsRead = viewModel::markAllNotificationsRead,
              )
            }

            composable(LwflowRoutes.WORKFLOWS) {
              WorkflowsScreen(
                dashboardState = dashboardState,
                onCreateBlankWorkflow = { wsId ->
                  viewModel.openNewWorkflowEditor(wsId)
                  navController.navigate(LwflowRoutes.WORKFLOW_EDITOR)
                },
                onCreateFromStarter = { wsId, title, desc, nodes, edges ->
                  viewModel.createStarterWorkflow(wsId, title, desc, nodes, edges) { doc ->
                    viewModel.openExistingWorkflowEditor(doc)
                    navController.navigate(LwflowRoutes.WORKFLOW_EDITOR)
                  }
                },
                onOpenWorkflow = { wf ->
                  viewModel.openExistingWorkflowEditor(wf)
                  navController.navigate(LwflowRoutes.WORKFLOW_EDITOR)
                },
                onToggleStatus = viewModel::toggleWorkflowStatus,
                onDuplicate = viewModel::duplicateWorkflow,
                onArchive = viewModel::archiveWorkflow,
                onDelete = viewModel::deleteWorkflow,
              )
            }

            composable(LwflowRoutes.INTEGRATIONS) {
              IntegrationsHubScreen(
                dashboardState = dashboardState,
                onConnectIntegration = viewModel::connectIntegration,
                onDisconnectIntegration = viewModel::disconnectIntegration,
                onOpenMcpHub = { navController.navigate(LwflowRoutes.MCP_HUB) },
                onOpenCustomIntegrations = { navController.navigate(LwflowRoutes.CUSTOM_INTEGRATIONS) },
                onOpenAiAgents = { navController.navigate(LwflowRoutes.AI_AGENTS) },
                onOpenCredentialsVault = { navController.navigate(LwflowRoutes.CREDENTIALS) },
              )
            }

            composable(LwflowRoutes.EXECUTIONS) {
              ExecutionsScreen(
                dashboardState = dashboardState,
                onOpenExecutionDetail = { execId ->
                  navController.navigate(LwflowRoutes.executionDetail(execId))
                },
              )
            }

            composable(LwflowRoutes.WORKSPACE) {
              WorkspaceProfileScreen(
                dashboardState = dashboardState,
                themePreference = themePreference,
                notificationsEnabled = notificationsEnabled,
                failureAlertsEnabled = failureAlertsEnabled,
                fallbackName = user?.displayName ?: "Local Sandbox Operator",
                fallbackEmail = user?.email ?: "Local sandbox mode",
                onSetThemePreference = viewModel::setThemePreference,
                onSetNotificationsEnabled = viewModel::setNotificationsEnabled,
                onSetFailureAlertsEnabled = viewModel::setFailureAlertsEnabled,
                onSwitchWorkspace = viewModel::switchWorkspace,
                onCreateWorkspace = viewModel::createWorkspace,
                onOpenCredentialsVault = { navController.navigate(LwflowRoutes.CREDENTIALS) },
                onSignOut = {
                  if (user != null) {
                    signOut(credentialManager, scope, auth = auth)
                  } else {
                    onExitSandbox()
                  }
                },
                onDeleteCloudData = viewModel::deleteAllWorkspaceData,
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
                    navController.navigate(LwflowRoutes.executionDetail(execId))
                  }
                },
              )
            }

            composable(LwflowRoutes.MCP_HUB) {
              McpHubScreen(
                dashboardState = dashboardState,
                isSyncingMcp = isSyncingMcp,
                onBack = { navController.popBackStack() },
                onSaveAndSyncMcp = { wsId, existingId, name, url, transport, authMode, reqApproval, token ->
                  viewModel.saveAndSyncMcpServer(wsId, existingId, name, url, transport, authMode, reqApproval, token)
                },
                onDeleteMcpServer = viewModel::deleteMcpServer,
              )
            }

            composable(LwflowRoutes.CUSTOM_INTEGRATIONS) {
              CustomIntegrationsScreen(
                dashboardState = dashboardState,
                httpTestState = httpTestState,
                onBack = { navController.popBackStack() },
                onRunHttpTest = viewModel::executeCustomHttpTest,
                onSaveCustomIntegration = viewModel::saveCustomIntegration,
                onDeleteCustomIntegration = viewModel::deleteCustomIntegration,
                onCopied = { viewModel.showMessage("Copied to clipboard") },
              )
            }

            composable(LwflowRoutes.AI_AGENTS) {
              AiAgentsScreen(
                dashboardState = dashboardState,
                aiTestState = aiTestState,
                onBack = { navController.popBackStack() },
                onSaveAgent = viewModel::saveAiAgent,
                onRunAgentTest = viewModel::runAiAgentTest,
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
                    navController.navigate(LwflowRoutes.WORKFLOW_EDITOR)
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
