package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.catalog.IntegrationCatalog
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.DashboardMetrics
import com.example.domain.model.IntegrationCategory
import com.example.domain.model.McpServerConnection
import com.example.domain.model.UiState
import com.example.domain.model.UserProfile
import com.example.domain.model.Workspace
import com.example.ui.screens.ActionsLibraryScreen
import com.example.ui.screens.ConnectAccountScreen
import com.example.ui.screens.ConnectionSuccessScreen
import com.example.ui.screens.InstalledPluginsScreen
import com.example.ui.screens.IntegrationsHubScreen
import com.example.ui.screens.McpHubScreen
import com.example.ui.screens.PluginDetailsScreen
import com.example.ui.screens.PluginOptionsSheet
import com.example.ui.screens.RegisteredPluginAction
import com.example.ui.theme.LWflowTheme
import com.example.ui.viewmodel.WorkspaceDashboardSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppPluginFlowUiTest {

  @get:Rule
  val composeRule = createComposeRule()

  private fun sampleSnapshot(
    connections: List<ConnectedAccount> = emptyList(),
    mcpServers: List<McpServerConnection> = emptyList(),
  ): WorkspaceDashboardSnapshot =
    WorkspaceDashboardSnapshot(
      profile = UserProfile(userId = "u1", displayName = "Test", email = "test@example.com"),
      workspaces = listOf(Workspace(workspaceId = "ws_default", name = "Default")),
      activeWorkspace = Workspace(workspaceId = "ws_default", name = "Default"),
      workflows = emptyList(),
      connections = connections,
      mcpServers = mcpServers,
      customIntegrations = emptyList(),
      aiAgents = emptyList(),
      executions = emptyList(),
      notifications = emptyList(),
      metrics = DashboardMetrics(),
      isOnline = true,
      isCloudBacked = false,
    )

  private fun assertNoCategoryUiRendered() {
    listOf(
      IntegrationCategory.COMMUNICATION.title,
      IntegrationCategory.SOCIAL_MEDIA.title,
      IntegrationCategory.PRODUCTIVITY.title,
      IntegrationCategory.CLOUD_STORAGE.title,
      IntegrationCategory.AI_ML.title,
    ).forEach { categoryTitle ->
      assertEquals(
        "Category '$categoryTitle' must NOT appear in UI",
        0,
        composeRule.onAllNodesWithText(categoryTitle, substring = false).fetchSemanticsNodes().size,
      )
    }
  }

  @Test
  fun pluginStore_separatesCardDetailsFromInstall_andOmitsAllCategories() {
    var openedDetailsId: String? = null
    var installedId: String? = null

    composeRule.setContent {
      LWflowTheme(darkTheme = true) {
        IntegrationsHubScreen(
          dashboardState = UiState.Success(sampleSnapshot()),
          onInstallPlugin = { id, _ -> installedId = id },
          onOpenPluginDetails = { openedDetailsId = it.id },
          onOpenMcpHub = {},
          onOpenCustomIntegrations = {},
          onOpenCredentialsVault = {},
        )
      }
    }

    composeRule.onNodeWithText("LWflow").assertIsDisplayed()
    composeRule.onNodeWithText("App Plugin Store").assertIsDisplayed()
    assertNoCategoryUiRendered()

    composeRule.onNodeWithTag("connect_button_gmail").performScrollTo().performClick()
    assertEquals("gmail", installedId)
    assertNull(openedDetailsId)

    composeRule.onNodeWithTag("integration_card_slack").performScrollTo().performClick()
    assertEquals("slack", openedDetailsId)
  }

  @Test
  fun pluginDetails_showsInfoTabsWithoutCategories() {
    val gmail = IntegrationCatalog.integrations.first { it.id == "gmail" }
    composeRule.setContent {
      LWflowTheme(darkTheme = true) {
        PluginDetailsScreen(
          definition = gmail,
          linkedAccounts = emptyList(),
          isInstalled = true,
          isInstalling = false,
          onBack = {},
          onInstall = {},
          onOpenConnect = {},
          onOpenOptions = {},
          onAddActionToWorkflow = { _, _ -> },
        )
      }
    }

    composeRule.onNodeWithText("Gmail").assertIsDisplayed()
    composeRule.onNodeWithText("About").assertIsDisplayed()
    composeRule.onNodeWithText("Actions").assertIsDisplayed()
    composeRule.onNodeWithText("Permissions").assertIsDisplayed()
    assertNoCategoryUiRendered()

    composeRule.onNodeWithText("Permissions").performClick()
    composeRule.onNodeWithText("Requested Permissions").assertIsDisplayed()
  }

  @Test
  fun connectAccount_andSuccessScreen_respectSupportedAuthMethods() {
    val github = IntegrationCatalog.integrations.first { it.id == "github" }
    var submittedAuthType: String? = null
    var submittedSecret: String? = null

    composeRule.setContent {
      LWflowTheme(darkTheme = true) {
        ConnectAccountScreen(
          definition = github,
          linkedAccounts = emptyList(),
          isConnecting = false,
          onBack = {},
          onTestConnection = { _, _ -> },
          onDisconnect = {},
          onSubmit = { authType, _, secret, _ ->
            submittedAuthType = authType
            submittedSecret = secret
          },
        )
      }
    }

    assertEquals(
      0,
      composeRule.onAllNodesWithText("Continue with Google").fetchSemanticsNodes().size,
    )
    composeRule.onNodeWithTag("connect_secret_input").performScrollTo().performTextInput("ghp_test_token_123")
    composeRule.onNodeWithTag("confirm_connect_button").performScrollTo().performClick()

    assertEquals("api_key", submittedAuthType)
    assertEquals("ghp_test_token_123", submittedSecret)
  }

  @Test
  fun connectionSuccess_displaysConfirmedConnectedState() {
    val gmail = IntegrationCatalog.integrations.first { it.id == "gmail" }
    var doneClicked = false
    composeRule.setContent {
      LWflowTheme(darkTheme = true) {
        ConnectionSuccessScreen(
          definition = gmail,
          accountLabel = "user@example.com",
          onDone = { doneClicked = true },
          onManageAccount = {},
        )
      }
    }
    composeRule.onNodeWithText("Connected Successfully!").assertIsDisplayed()
    composeRule.onNodeWithText("Gmail is now connected to LWflow").assertIsDisplayed()
    composeRule.onNodeWithTag("connection_success_done_button").performClick()
    assertTrue(doneClicked)
  }

  @Test
  fun installedPlugins_filtersByStatusWithoutCategories() {
    val connectedGmail =
      ConnectedAccount(
        connectionId = "conn_gmail",
        workspaceId = "ws_default",
        integrationId = "gmail",
        integrationName = "Gmail",
        authType = "google_oauth",
        accountLabel = "user@example.com",
      )
    composeRule.setContent {
      LWflowTheme(darkTheme = true) {
        InstalledPluginsScreen(
          installedPluginIds = setOf("gmail", "slack"),
          connections = listOf(connectedGmail),
          onBack = {},
          onOpenDetails = {},
          onOpenConnect = {},
          onOpenOptions = {},
          onBrowseStore = {},
        )
      }
    }

    assertNoCategoryUiRendered()
    composeRule.onNodeWithTag("installed_filter_all").assertIsDisplayed()
    composeRule.onNodeWithTag("installed_filter_connected").performClick()
    composeRule.onNodeWithTag("installed_plugin_card_gmail").assertIsDisplayed()
    composeRule.onNodeWithTag("installed_filter_not_connected").performClick()
    composeRule.onNodeWithTag("installed_plugin_card_slack").assertIsDisplayed()
  }

  @Test
  fun actionsLibrary_listsRealActionsWithoutCategories_andAddsAction() {
    var addedAction: RegisteredPluginAction? = null
    composeRule.setContent {
      LWflowTheme(darkTheme = true) {
        ActionsLibraryScreen(
          installedPluginIds = setOf("gmail"),
          connections = emptyList(),
          onBack = {},
          onAddAction = { addedAction = it },
          onOpenPluginDetails = {},
        )
      }
    }

    assertNoCategoryUiRendered()
    composeRule.onNodeWithText("Actions Library").assertIsDisplayed()
    composeRule.onNodeWithTag("add_action_gmail_action_1").performClick()
    assertEquals("gmail_action_1", addedAction?.actionId)
    assertEquals("gmail", addedAction?.definition?.id)
  }

  @Test
  fun mcpServer_andPluginOptions_renderReferenceComponents() {
    val server =
      McpServerConnection(
        serverId = "mcp_1",
        workspaceId = "ws_default",
        name = "Local MCP Server",
        endpointUrl = "https://mcp.example.com",
        status = "connected",
      )
    composeRule.setContent {
      LWflowTheme(darkTheme = true) {
        McpHubScreen(
          dashboardState = UiState.Success(sampleSnapshot(mcpServers = listOf(server))),
          isSyncingMcp = false,
          onBack = {},
          onSaveAndSyncMcp = { _, _, _, _, _, _, _, _, _ -> },
          onDeleteMcpServer = {},
        )
      }
    }
    composeRule.onNodeWithText("MCP Server Support").assertIsDisplayed()
    composeRule.onNodeWithText("My MCP Servers (1)").assertIsDisplayed()
    composeRule.onNodeWithText("Local MCP Server").assertIsDisplayed()
    assertNoCategoryUiRendered()
  }

  @Test
  fun pluginOptionsSheet_requiresConfirmationBeforeUninstall() {
    val slack = IntegrationCatalog.integrations.first { it.id == "slack" }
    var uninstalled = false
    composeRule.setContent {
      LWflowTheme(darkTheme = true) {
        PluginOptionsSheet(
          definition = slack,
          linkedAccounts = emptyList(),
          isInstalled = true,
          logs = listOf("[12:00:00] Installed plugin 'Slack'"),
          onDismiss = {},
          onManageAccount = {},
          onViewPermissions = {},
          onCheckStatus = {},
          onDisconnect = {},
          onUninstall = { uninstalled = true },
        )
      }
    }

    composeRule.onNodeWithText("Plugin Options").assertIsDisplayed()
    composeRule.onNodeWithText("Uninstall Plugin").performScrollTo().performClick()
    assertEquals(false, uninstalled)
    composeRule.onNodeWithText("Uninstall").performClick()
    assertTrue(uninstalled)
  }
}
