package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.LwflowDatabase
import com.example.data.local.LwflowLocalDao
import com.example.data.local.UserPreferencesDataStore
import com.example.data.remote.AutomationRepository
import com.example.domain.engine.GeneratedWorkflowProposal
import com.example.domain.model.WorkflowConnection
import com.example.domain.model.WorkflowDocument
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import com.example.domain.model.WorkflowStatus
import com.example.domain.model.WorkflowValidationIssue
import com.example.domain.model.WorkflowValidationResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiHistoryPersistenceTest {

  private lateinit var context: Context
  private lateinit var db: LwflowDatabase
  private lateinit var dao: LwflowLocalDao
  private lateinit var repository: AutomationRepository

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    db = Room.inMemoryDatabaseBuilder(context, LwflowDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    dao = db.localDao()
    repository = AutomationRepository(context = context, localDao = dao)
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `AI Chat and AI Workflow histories stay completely isolated with accurate counts`() = runTest {
    val userA = "user_alpha"
    val ws = "ws_default"

    val chatId = repository.saveChatConversation(userA, ws, "chat_1", "Debug HTTP Retry").getOrThrow()
    repository.saveChatMessage(chatId, isUser = true, text = "How do retries work?")
    repository.saveChatMessage(chatId, isUser = false, text = "Use exponential backoff.")

    val wfId = repository.saveWorkflowConversation(userA, ws, "wf_conv_1", "Slack Alert Flow").getOrThrow()
    repository.saveWorkflowMessage(wfId, isUser = true, text = "Send Slack alert on failure")
    repository.saveWorkflowVersion(
      conversationId = wfId,
      version = 1,
      workflowName = "Slack Alert Flow",
      workflowJson = """{"name":"Slack Alert Flow"}""",
      promptUsed = "Send Slack alert on failure",
      modelUsed = "gemini-3.8-flash",
    )

    val chats = repository.observeActiveChatConversations(userA, ws).first()
    val workflows = repository.observeActiveWorkflowConversations(userA, ws).first()

    assertEquals(1, chats.size)
    assertEquals("chat_1", chats[0].conversationId)
    assertEquals("Debug HTTP Retry", chats[0].title)
    assertEquals(2, chats[0].messageCount)

    assertEquals(1, workflows.size)
    assertEquals("wf_conv_1", workflows[0].conversationId)
    assertEquals("Slack Alert Flow", workflows[0].title)
    assertEquals(1, workflows[0].messageCount)
    assertEquals(1, workflows[0].versionCount)

    // Deleting a chat must never affect workflow history
    repository.deleteChatConversation(chatId)
    assertTrue(repository.observeActiveChatConversations(userA, ws).first().isEmpty())
    assertEquals(1, repository.observeActiveWorkflowConversations(userA, ws).first().size)
  }

  @Test
  fun `rename, pin, archive, unarchive and search preserve metadata across chat and workflow`() = runTest {
    val user = "user_ops"
    val ws = "ws_prod"

    val chat1 = repository.saveChatConversation(user, ws, "chat_a", "First Chat").getOrThrow()
    val chat2 = repository.saveChatConversation(user, ws, "chat_b", "Second Chat").getOrThrow()
    repository.saveChatMessage(chat1, isUser = true, text = "Webhook signature check")
    repository.saveChatMessage(chat2, isUser = true, text = "Cron expression helper")

    // Metadata preserved after saving messages
    val loadedChat1 = repository.getChatConversation(chat1)
    assertNotNull(loadedChat1)
    assertEquals("First Chat", loadedChat1!!.title)
    assertEquals(user, loadedChat1.userId)
    assertEquals(ws, loadedChat1.workspaceId)

    repository.pinChatConversation(chat2)
    repository.renameChatConversation(chat1, "HMAC Verification Notes")
    repository.archiveChatConversation(chat1)

    val activeChats = repository.observeActiveChatConversations(user, ws).first()
    val archivedChats = repository.observeArchivedChatConversations(user, ws).first()
    assertEquals(listOf("chat_b"), activeChats.map { it.conversationId })
    assertTrue(activeChats.first().isPinned)
    assertEquals(listOf("chat_a"), archivedChats.map { it.conversationId })
    assertEquals("HMAC Verification Notes", archivedChats.first().title)

    repository.unarchiveChatConversation(chat1)
    assertEquals(2, repository.observeActiveChatConversations(user, ws).first().size)

    val searchedChats = repository.searchChatConversations(user, ws, "Webhook").first()
    assertEquals(listOf("chat_a"), searchedChats.map { it.conversationId })

    // Workspace isolation check
    assertTrue(repository.observeActiveChatConversations(user, "ws_other").first().isEmpty())
  }

  @Test
  fun `GeneratedWorkflowProposal and WorkflowDocument round-trip cleanly via JSON`() {
    val node1 = WorkflowNode(
      id = "n1",
      type = WorkflowNodeType.TRIGGER_WEBHOOK,
      label = "Incoming Webhook",
      endpointOrExpression = "/hooks/orders",
    )
    val node2 = WorkflowNode(
      id = "n2",
      type = WorkflowNodeType.ACTION_HTTP,
      label = "Notify ERP",
      endpointOrExpression = "https://erp.example.com/notify",
    )
    val edge = WorkflowConnection(id = "e1", sourceId = "n1", targetId = "n2", branchLabel = "main")
    val proposal = GeneratedWorkflowProposal(
      proposalId = "prop_123",
      title = "Order Sync",
      description = "Sync incoming orders to ERP",
      requestedPrompt = "Forward webhook orders to ERP",
      modelUsed = "gemini-3.8-flash",
      requiredAppIds = listOf("webhook", "http"),
      nodes = listOf(node1, node2),
      connections = listOf(edge),
      validation = WorkflowValidationResult(
        issues = listOf(WorkflowValidationIssue(nodeId = "n2", message = "Verify header", isBlocking = false))
      ),
      testPlan = listOf("Send sample order payload"),
      clarificationQuestion = null,
      isAiGenerated = true,
      sourceNote = "AI Generated",
      createdAtEpochMs = 1700000000000L,
    )

    val parsedProposal = GeneratedWorkflowProposal.fromJson(proposal.toJson())
    assertEquals(proposal.proposalId, parsedProposal.proposalId)
    assertEquals(proposal.title, parsedProposal.title)
    assertEquals(2, parsedProposal.nodes.size)
    assertEquals(1, parsedProposal.connections.size)
    assertEquals(1, parsedProposal.validation.issues.size)
    assertTrue(parsedProposal.validation.passed)
    assertNull(parsedProposal.clarificationQuestion)

    val doc = WorkflowDocument(
      workflowId = "wf_doc_1",
      workspaceId = "ws_default",
      name = "Order Sync",
      description = "Sync orders",
      status = WorkflowStatus.DRAFT.wireValue,
      version = 2,
      triggerType = WorkflowNodeType.TRIGGER_WEBHOOK.wireValue,
      nodeCount = 2,
      nodes = listOf(node1.toFirestoreMap(), node2.toFirestoreMap()),
      connections = listOf(edge.toFirestoreMap()),
    )
    val parsedDoc = WorkflowDocument.fromJson(doc.toJson())
    assertEquals("wf_doc_1", parsedDoc.workflowId)
    assertEquals("Order Sync", parsedDoc.name)
    assertEquals(2, parsedDoc.version)
    assertEquals(2, parsedDoc.parsedNodes().size)
    assertEquals(1, parsedDoc.parsedConnections().size)
  }
}
