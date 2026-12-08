package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import org.robolectric.Shadows.shadowOf
import com.example.data.local.ConnectivityObserver
import com.example.data.local.LwflowDatabase
import com.example.data.local.UserPreferencesDataStore
import com.example.data.remote.AutomationRepository
import com.example.domain.engine.AiConversationMessage
import com.example.domain.engine.PluginCapabilityRegistry
import com.example.domain.model.ChatCardType
import com.example.domain.model.ChatOrchestrationTask
import com.example.domain.model.ChatTaskLifecycleStatus
import com.example.domain.model.OrchestrationStepProgress
import com.example.domain.model.OrchestrationStepState
import com.example.domain.model.PluginActionFieldSpec
import com.example.domain.model.PluginReadinessReport
import com.example.domain.model.PluginReadinessStatus
import com.example.ui.screens.AiChatScreen
import com.example.ui.theme.LWflowTheme
import com.example.ui.viewmodel.LwflowViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiChatPluginUiAndMigrationTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun `12a_roomMigration3To4PreservesExistingChatRowsAndSupportsChatTasks`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val dbFile: File = context.getDatabasePath("migration_test_v3_v4.db")
    if (dbFile.exists()) dbFile.delete()
    dbFile.parentFile?.mkdirs()

    // Build and populate a genuine Room v3 schema database
    val helperConfig =
      SupportSQLiteOpenHelper.Configuration.builder(context)
        .name(dbFile.absolutePath)
        .callback(
          object : SupportSQLiteOpenHelper.Callback(3) {
            override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
              db.execSQL(
                """CREATE TABLE IF NOT EXISTS cached_workflows (
                  workflowId TEXT NOT NULL PRIMARY KEY,
                  userId TEXT NOT NULL,
                  workspaceId TEXT NOT NULL,
                  name TEXT NOT NULL,
                  status TEXT NOT NULL,
                  triggerType TEXT NOT NULL,
                  nodeCount INTEGER NOT NULL,
                  updatedAtEpochMs INTEGER NOT NULL
                )"""
              )
              db.execSQL(
                """CREATE TABLE IF NOT EXISTS recent_searches (
                  query TEXT NOT NULL PRIMARY KEY,
                  searchedAtEpochMs INTEGER NOT NULL
                )"""
              )
              db.execSQL(
                """CREATE TABLE IF NOT EXISTS workspace_notifications (
                  id TEXT NOT NULL PRIMARY KEY,
                  userId TEXT NOT NULL,
                  title TEXT NOT NULL,
                  message TEXT NOT NULL,
                  severity TEXT NOT NULL,
                  targetRoute TEXT,
                  createdAtEpochMs INTEGER NOT NULL,
                  unread INTEGER NOT NULL
                )"""
              )
              db.execSQL(
                """CREATE TABLE IF NOT EXISTS ai_chat_conversations (
                  conversationId TEXT NOT NULL PRIMARY KEY,
                  userId TEXT NOT NULL,
                  workspaceId TEXT NOT NULL,
                  title TEXT NOT NULL,
                  isArchived INTEGER NOT NULL,
                  isPinned INTEGER NOT NULL,
                  createdAtEpochMs INTEGER NOT NULL,
                  updatedAtEpochMs INTEGER NOT NULL
                )"""
              )
              db.execSQL("CREATE INDEX IF NOT EXISTS idx_ai_chat_user_workspace ON ai_chat_conversations (userId, workspaceId)")
              db.execSQL("CREATE INDEX IF NOT EXISTS idx_ai_chat_updated ON ai_chat_conversations (updatedAtEpochMs)")
              db.execSQL("CREATE INDEX IF NOT EXISTS idx_ai_chat_archived ON ai_chat_conversations (isArchived)")
              db.execSQL("CREATE INDEX IF NOT EXISTS idx_ai_chat_pinned ON ai_chat_conversations (isPinned)")
              db.execSQL(
                """CREATE TABLE IF NOT EXISTS ai_chat_messages (
                  messageId TEXT NOT NULL PRIMARY KEY,
                  conversationId TEXT NOT NULL,
                  isUser INTEGER NOT NULL,
                  text TEXT NOT NULL,
                  attachments TEXT NOT NULL,
                  proposalJson TEXT,
                  isError INTEGER NOT NULL,
                  timestamp INTEGER NOT NULL,
                  FOREIGN KEY(conversationId) REFERENCES ai_chat_conversations(conversationId) ON UPDATE NO ACTION ON DELETE CASCADE
                )"""
              )
              db.execSQL("CREATE INDEX IF NOT EXISTS idx_ai_chat_msg_conv ON ai_chat_messages (conversationId)")
              db.execSQL("CREATE INDEX IF NOT EXISTS idx_ai_chat_msg_timestamp ON ai_chat_messages (timestamp)")
              db.execSQL(
                """CREATE TABLE IF NOT EXISTS ai_workflow_conversations (
                  conversationId TEXT NOT NULL PRIMARY KEY,
                  userId TEXT NOT NULL,
                  workspaceId TEXT NOT NULL,
                  title TEXT NOT NULL,
                  isArchived INTEGER NOT NULL,
                  isPinned INTEGER NOT NULL,
                  createdAtEpochMs INTEGER NOT NULL,
                  updatedAtEpochMs INTEGER NOT NULL
                )"""
              )
              db.execSQL("CREATE INDEX IF NOT EXISTS idx_ai_wf_user_workspace ON ai_workflow_conversations (userId, workspaceId)")
              db.execSQL("CREATE INDEX IF NOT EXISTS idx_ai_wf_updated ON ai_workflow_conversations (updatedAtEpochMs)")
              db.execSQL("CREATE INDEX IF NOT EXISTS idx_ai_wf_archived ON ai_workflow_conversations (isArchived)")
              db.execSQL("CREATE INDEX IF NOT EXISTS idx_ai_wf_pinned ON ai_workflow_conversations (isPinned)")
              db.execSQL(
                """CREATE TABLE IF NOT EXISTS ai_workflow_messages (
                  messageId TEXT NOT NULL PRIMARY KEY,
                  conversationId TEXT NOT NULL,
                  isUser INTEGER NOT NULL,
                  text TEXT NOT NULL,
                  proposalJson TEXT,
                  modelUsed TEXT,
                  timestamp INTEGER NOT NULL,
                  FOREIGN KEY(conversationId) REFERENCES ai_workflow_conversations(conversationId) ON UPDATE NO ACTION ON DELETE CASCADE
                )"""
              )
              db.execSQL("CREATE INDEX IF NOT EXISTS idx_ai_wf_msg_conv ON ai_workflow_messages (conversationId)")
              db.execSQL("CREATE INDEX IF NOT EXISTS idx_ai_wf_msg_timestamp ON ai_workflow_messages (timestamp)")
              db.execSQL(
                """CREATE TABLE IF NOT EXISTS ai_workflow_versions (
                  versionId TEXT NOT NULL PRIMARY KEY,
                  conversationId TEXT NOT NULL,
                  version INTEGER NOT NULL,
                  workflowName TEXT NOT NULL,
                  workflowJson TEXT NOT NULL,
                  promptUsed TEXT NOT NULL,
                  modelUsed TEXT NOT NULL,
                  createdAtEpochMs INTEGER NOT NULL,
                  FOREIGN KEY(conversationId) REFERENCES ai_workflow_conversations(conversationId) ON UPDATE NO ACTION ON DELETE CASCADE
                )"""
              )
              db.execSQL("CREATE INDEX IF NOT EXISTS idx_ai_wf_ver_conv ON ai_workflow_versions (conversationId)")
              db.execSQL("CREATE INDEX IF NOT EXISTS idx_ai_wf_ver_version ON ai_workflow_versions (version)")
            }

            override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
          }
        )
        .build()

    val v3Db = FrameworkSQLiteOpenHelperFactory().create(helperConfig).writableDatabase
    v3Db.execSQL(
      """INSERT INTO ai_chat_conversations VALUES (
        'conv_legacy_1', 'u1', 'ws_default', 'Legacy Thread', 0, 0, 1000, 2000
      )"""
    )
    v3Db.execSQL(
      """INSERT INTO ai_chat_messages VALUES (
        'msg_legacy_1', 'conv_legacy_1', 1, 'How do webhooks work?', '', NULL, 0, 1500
      )"""
    )
    v3Db.close()

    // Open with Room v5 applying MIGRATION_3_4 and MIGRATION_4_5
    val migratedDb =
      Room.databaseBuilder(context, LwflowDatabase::class.java, dbFile.absolutePath)
        .addMigrations(LwflowDatabase.MIGRATION_3_4, LwflowDatabase.MIGRATION_4_5)
        .allowMainThreadQueries()
        .build()

    try {
      val dao = migratedDb.localDao()
      val convs = dao.observeActiveChatConversations("u1", "ws_default").first()
      assertEquals(1, convs.size)
      assertEquals("Legacy Thread", convs[0].conversation.title)

      val msgs = dao.observeChatMessages("conv_legacy_1").first()
      assertEquals(1, msgs.size)
      assertEquals("How do webhooks work?", msgs[0].text)

      // Persist a new v4 ChatOrchestrationTask alongside preserved legacy messages
      val repo = AutomationRepository(context = context, localDao = dao)
      val task =
        ChatOrchestrationTask(
          taskId = "task_migrated_1",
          conversationId = "conv_legacy_1",
          userGoal = "Notify Slack",
          status = ChatTaskLifecycleStatus.NEEDS_INSTALL,
          cardType = ChatCardType.PLUGIN_REQUIRED,
          targetPluginId = "slack",
          targetPluginName = "Slack",
        )
      repo.saveChatTask("u1", "ws_default", task)
      val loaded = repo.getChatTask("task_migrated_1")
      assertNotNull(loaded)
      assertEquals(ChatTaskLifecycleStatus.NEEDS_INSTALL, loaded!!.status)
      assertEquals("slack", loaded.targetPluginId)
    } finally {
      migratedDb.close()
      SQLiteDatabase.deleteDatabase(dbFile)
    }
  }

  @Test
  fun `12b_appRestartRestoresPendingChatTaskAndCardsIntoFreshViewModel`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db =
      Room.inMemoryDatabaseBuilder(context, LwflowDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    try {
      val dao = db.localDao()
      val repo = AutomationRepository(context = context, localDao = dao)
      val prefs = UserPreferencesDataStore(context)

      val gmailCap = PluginCapabilityRegistry.getCapability("gmail")!!
      val proposal =
        PluginCapabilityRegistry.buildValidatedProposal(
          goal = "Find invoices in Gmail",
          modelUsed = "LWflow",
          plannedSteps = listOf(com.example.domain.engine.PlannedActionStep(gmailCap.definition, gmailCap.actions.first())),
          connectedAccounts = emptyList(),
          inputs = emptyMap(),
        )
      val pendingTask =
        ChatOrchestrationTask(
          taskId = "task_restart_1",
          conversationId = "conv_restart_1",
          userGoal = "Find invoices in Gmail",
          status = ChatTaskLifecycleStatus.AWAITING_PROPOSAL_APPROVAL,
          cardType = ChatCardType.WORKFLOW_PROPOSAL,
          requiredPluginIds = listOf("gmail"),
          proposal = proposal,
        )
      runBlocking(kotlinx.coroutines.Dispatchers.IO) {
        repo.saveChatConversation("sandbox_user", "ws_default", "conv_restart_1", "Invoice Automation")
        repo.saveChatMessage(
          conversationId = "conv_restart_1",
          isUser = false,
          text = "Prepared workflow",
          messageId = "task_msg_task_restart_1",
          taskId = "task_restart_1",
          cardType = ChatCardType.WORKFLOW_PROPOSAL.wireValue,
          cardPayloadJson = pendingTask.toJsonString(),
        )
        repo.saveChatTask("sandbox_user", "ws_default", pendingTask)
      }

      // Fresh ViewModel simulates cold app restart, managed by ViewModelStore so onCleared cancels scopes before db.close()
      val store = ViewModelStore()
      try {
        val factory =
          object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
              LwflowViewModel(
                appContext = context,
                repository = repo,
                localDao = dao,
                preferences = prefs,
                connectivityObserver = ConnectivityObserver(context),
                currentUserId = "sandbox_user",
                currentUser = null,
              ) as T
          }
        val freshVm = ViewModelProvider(store, factory)[LwflowViewModel::class.java]

        val deadline = System.currentTimeMillis() + 5000L
        while (
          System.currentTimeMillis() < deadline &&
          (!freshVm.chatTasksById.value.containsKey("task_restart_1") ||
            freshVm.aiChatMessages.value.none { it.taskId == "task_restart_1" })
        ) {
          shadowOf(Looper.getMainLooper()).idle()
          Thread.sleep(25L)
        }
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(freshVm.chatTasksById.value.containsKey("task_restart_1"))
        assertTrue(freshVm.aiChatMessages.value.any { it.taskId == "task_restart_1" })
      } finally {
        store.clear()
        shadowOf(Looper.getMainLooper()).idle()
      }
    } finally {
      db.close()
    }
  }

  @Test
  fun `14_interactiveInChatCardsRenderAllStatesAndTriggerActionsAndNavigation`() {
    var installedPlugin: String? = null
    var connectedPlugin: String? = null
    var allowedPlugin: String? = null
    var submittedClarification: Map<String, String>? = null
    var approvedProposalTaskId: String? = null
    var editedWorkflowTaskId: String? = null
    var approvalResolution: Pair<String, Boolean>? = null
    var retriedTaskId: String? = null

    val gmailCap = PluginCapabilityRegistry.getCapability("gmail")!!
    val driveCap = PluginCapabilityRegistry.getCapability("google_workspace")!!
    val proposal =
      PluginCapabilityRegistry.buildValidatedProposal(
        goal = "Read Gmail and save to Drive",
        modelUsed = "LWflow",
        plannedSteps =
          listOf(
            com.example.domain.engine.PlannedActionStep(gmailCap.definition, gmailCap.actions.first { it.isReadOnly }),
            com.example.domain.engine.PlannedActionStep(driveCap.definition, driveCap.actions.first { !it.isReadOnly }),
          ),
        connectedAccounts = emptyList(),
        inputs = emptyMap(),
      )

    val installTask =
      ChatOrchestrationTask(
        taskId = "t_install",
        conversationId = "c_ui",
        userGoal = "g1",
        status = ChatTaskLifecycleStatus.NEEDS_INSTALL,
        cardType = ChatCardType.PLUGIN_REQUIRED,
        targetPluginId = "gmail",
        targetPluginName = "Gmail",
        readinessReports =
          listOf(
            PluginReadinessReport("gmail", "Gmail", PluginReadinessStatus.NOT_INSTALLED, reason = "Install Gmail")
          ),
      )
    val connectTask =
      ChatOrchestrationTask(
        taskId = "t_connect",
        conversationId = "c_ui",
        userGoal = "g2",
        status = ChatTaskLifecycleStatus.NEEDS_CONNECT,
        cardType = ChatCardType.CONNECT_ACCOUNT,
        targetPluginId = "google_workspace",
        targetPluginName = "Google Workspace",
      )
    val permissionTask =
      ChatOrchestrationTask(
        taskId = "t_perm",
        conversationId = "c_ui",
        userGoal = "g3",
        status = ChatTaskLifecycleStatus.NEEDS_PERMISSION,
        cardType = ChatCardType.PERMISSION_REQUIRED,
        targetPluginId = "slack",
        targetPluginName = "Slack",
        readinessReports =
          listOf(
            PluginReadinessReport(
              "slack",
              "Slack",
              PluginReadinessStatus.MISSING_PERMISSION,
              missingScopes = listOf("chat:write"),
              reason = "Grant chat:write",
            )
          ),
      )
    val clarifyTask =
      ChatOrchestrationTask(
        taskId = "t_clarify",
        conversationId = "c_ui",
        userGoal = "g4",
        status = ChatTaskLifecycleStatus.NEEDS_INPUT,
        cardType = ChatCardType.CLARIFICATION_NEEDED,
        missingInputs = listOf(PluginActionFieldSpec("to", "Recipient Email", "email", required = true, example = "team@acme.com")),
        clarificationQuestion = "Enter recipient email:",
      )
    val proposalTask =
      ChatOrchestrationTask(
        taskId = "t_proposal",
        conversationId = "c_ui",
        userGoal = "g5",
        status = ChatTaskLifecycleStatus.AWAITING_PROPOSAL_APPROVAL,
        cardType = ChatCardType.WORKFLOW_PROPOSAL,
        proposal = proposal,
      )
    val gateTask =
      ChatOrchestrationTask(
        taskId = "t_gate",
        conversationId = "c_ui",
        userGoal = "g6",
        status = ChatTaskLifecycleStatus.AWAITING_EXECUTION_APPROVAL,
        cardType = ChatCardType.APPROVAL_GATE,
        pendingApprovalId = "appr_99",
        steps =
          listOf(
            OrchestrationStepProgress("n1", "Read Gmail", "gmail", "Gmail", "gmail_action_2", "Read Emails", true, false, OrchestrationStepState.SUCCEEDED),
            OrchestrationStepProgress("n2", "Save Drive", "google_workspace", "Google Workspace", "google_workspace_action_3", "Create Drive Folder", false, true, OrchestrationStepState.WAITING_APPROVAL),
          ),
      )
    val partialTask =
      ChatOrchestrationTask(
        taskId = "t_result",
        conversationId = "c_ui",
        userGoal = "g7",
        status = ChatTaskLifecycleStatus.PARTIAL_SUCCESS,
        cardType = ChatCardType.EXECUTION_RESULT,
        workflowId = "wf_ui_1",
        errorSummary = "Drive returned 500",
        steps =
          listOf(
            OrchestrationStepProgress("n1", "Read Gmail", "gmail", "Gmail", "gmail_action_2", "Read Emails", true, false, OrchestrationStepState.SUCCEEDED),
            OrchestrationStepProgress("n2", "Save Drive", "google_workspace", "Google Workspace", "google_workspace_action_3", "Create Drive Folder", false, true, OrchestrationStepState.FAILED, errorMessage = "HTTP 500"),
          ),
      )

    val allTasks =
      listOf(installTask, connectTask, permissionTask, clarifyTask, proposalTask, gateTask, partialTask)
        .associateBy { it.taskId }
    val messages =
      allTasks.values.mapIndexed { idx, t ->
        AiConversationMessage(
          id = "msg_$idx",
          isUser = false,
          text = "Task ${t.taskId}",
          taskId = t.taskId,
          cardType = t.cardType.wireValue,
          taskSnapshotJson = t.toJsonString(),
        )
      }

    composeRule.setContent {
      LWflowTheme(darkTheme = true) {
        AiChatScreen(
          messages = messages,
          isSending = false,
          defaultModelId = "",
          onSendMessage = { _, _ -> },
          onClearChat = {},
          chatTasksById = allTasks,
          onInstallPlugin = { _, pId -> installedPlugin = pId },
          onConnectPluginAccount = { _, pId -> connectedPlugin = pId },
          onAllowPluginPermissions = { _, pId -> allowedPlugin = pId },
          onSubmitTaskClarification = { _, inputs -> submittedClarification = inputs },
          onApproveTaskProposal = { tId -> approvedProposalTaskId = tId },
          onEditTaskWorkflow = { tId -> editedWorkflowTaskId = tId },
          onResolveTaskApproval = { _, aId, ok -> approvalResolution = aId to ok },
          onRetryTask = { tId -> retriedTaskId = tId },
          onCancelTask = {},
        )
      }
    }

    composeRule.waitForIdle()

    composeRule.onNodeWithTag("ai_chat_messages_list").performScrollToIndex(0)
    composeRule.onNodeWithTag("chat_install_gmail").performScrollTo().performClick()
    assertEquals("gmail", installedPlugin)

    composeRule.onNodeWithTag("ai_chat_messages_list").performScrollToIndex(1)
    composeRule.onNodeWithTag("chat_connect_google_workspace").performScrollTo().performClick()
    assertEquals("google_workspace", connectedPlugin)

    composeRule.onNodeWithTag("ai_chat_messages_list").performScrollToIndex(2)
    composeRule.onNodeWithTag("chat_allow_slack").performScrollTo().performClick()
    assertEquals("slack", allowedPlugin)

    composeRule.onNodeWithTag("ai_chat_messages_list").performScrollToIndex(3)
    composeRule.onNodeWithTag("chat_input_to").performScrollTo().performTextInput("alerts@acme.com")
    composeRule.onNodeWithTag("chat_submit_clarification").performScrollTo().performClick()
    assertEquals("alerts@acme.com", submittedClarification?.get("to"))

    composeRule.onNodeWithTag("ai_chat_messages_list").performScrollToIndex(4)
    composeRule.onNodeWithTag("chat_proposal_approve").performScrollTo().performClick()
    assertEquals("t_proposal", approvedProposalTaskId)
    composeRule.onNodeWithTag("chat_proposal_edit").performScrollTo().performClick()
    assertEquals("t_proposal", editedWorkflowTaskId)

    composeRule.onNodeWithTag("ai_chat_messages_list").performScrollToIndex(5)
    composeRule.onNodeWithTag("chat_gate_approve").performScrollTo().performClick()
    assertEquals("appr_99" to true, approvalResolution)

    composeRule.onNodeWithTag("ai_chat_messages_list").performScrollToIndex(6)
    composeRule.onNodeWithTag("chat_result_retry").performScrollTo().performClick()
    assertEquals("t_result", retriedTaskId)
  }
}
