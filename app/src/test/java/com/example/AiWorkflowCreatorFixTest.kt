package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.example.data.remote.ai.AiAdapterRouter
import com.example.data.remote.ai.AiCatalogModel
import com.example.data.remote.ai.AiModelService
import com.example.data.remote.ai.AiSecretStore
import com.example.data.remote.ai.NoConnectedAiModelException
import com.example.domain.engine.AiConversationMessage
import com.example.domain.engine.AiWorkflowGenerator
import com.example.domain.engine.JsonObjectInspection
import com.example.domain.engine.WorkflowJsonValidation
import com.example.domain.model.AiAuthScheme
import com.example.domain.model.AiCapability
import com.example.domain.model.AiConnectionMode
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiModelConnectionStatus
import com.example.domain.model.AiProtocol
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.ConnectionStatus
import com.example.domain.model.UiState
import com.example.domain.model.WorkflowConnection
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import com.example.ui.screens.AiWorkflowCreatorScreen
import com.example.ui.theme.LWflowTheme
import com.example.ui.viewmodel.WorkspaceDashboardSnapshot
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import org.json.JSONException
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.InetSocketAddress
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicInteger

private class WorkflowFixSecretStore : AiSecretStore {
  private val secrets = linkedMapOf<String, String>()
  override fun storeSecret(alias: String, rawSecret: String): Boolean {
    secrets[alias] = rawSecret
    return true
  }

  override fun readSecret(alias: String): String? = secrets[alias]

  override fun deleteSecret(alias: String) {
    secrets.remove(alias)
  }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiWorkflowCreatorFixTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun inspectJsonObject_detectsLargeTruncatedArrayBeforeParsingAndNeverLeaksRawJsonException() {
    val padding = "x".repeat(5200)
    val truncatedAt5412 =
      """
      {
        "title": "Large Pipeline",
        "description": "$padding",
        "requiredAppIds": ["gmail", "slack"],
        "steps": [
          {"id": "n1", "label": "Watch Mail", "nodeType": "trigger_app_event", "integrationId": "gmail", "configSummary": "Inbox"},
          {"id": "n2", "label": "Notify Slack", "nodeType": "action_app", "integrationId": "slack"
      """.trimIndent()

    val inspection = WorkflowJsonValidation.inspectJsonObject(truncatedAt5412, responseWasTruncated = true)
    assertTrue(inspection is JsonObjectInspection.Truncated)

    val safeMsg = WorkflowJsonValidation.formatSafeUserError(JSONException("Unterminated array at character 5412"))
    assertFalse(safeMsg.contains("Unterminated array", ignoreCase = true))
    assertFalse(safeMsg.contains("5412"))
    assertTrue(safeMsg.contains("incomplete", ignoreCase = true) || safeMsg.contains("invalid", ignoreCase = true))
  }

  @Test
  fun generateWorkflowProposalWithAi_sendsGeminiResponseSchemaAndRecoversTruncatedArrayViaContinuation() = runTest {
    var capturedFirstBody = ""
    val callCount = AtomicInteger(0)
    val part1 =
      """{"title":"Mail Triage Pipeline","description":"Summarize urgent emails cleanly.","requiredAppIds":["gmail","slack"],"steps":[{"id":"n1","label":"Inbox Trigger","nodeType":"trigger_app_event","integrationId":"gmail","configSummary":"On new mail","endpointOrExpression":"gmail://inbox","payloadTemplate":"{}"},{"id":"n2","label":"Post Slack","nodeType":"action_app","integrationId":"slack","""
    val part2 =
      """"configSummary":"Send summary to #alerts","endpointOrExpression":"https://slack.com/api/chat.postMessage","payloadTemplate":"{}"}],"testPlan":["Run sandbox preview"],"clarificationQuestion":null}"""

    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    server.createContext("/v1beta/models/gemini-2.5-flash:generateContent") { ex ->
      val body = ex.requestBody.bufferedReader(StandardCharsets.UTF_8).readText()
      val attempt = callCount.incrementAndGet()
      if (attempt == 1) {
        capturedFirstBody = body
        val jsonResp =
          JSONObject().put(
            "candidates",
            org.json.JSONArray().put(
              JSONObject()
                .put("finishReason", "MAX_TOKENS")
                .put(
                  "content",
                  JSONObject().put(
                    "parts",
                    org.json.JSONArray().put(JSONObject().put("text", part1)),
                  ),
                ),
            ),
          ).toString().toByteArray(StandardCharsets.UTF_8)
        ex.sendResponseHeaders(200, jsonResp.size.toLong())
        ex.responseBody.use { it.write(jsonResp) }
      } else {
        val jsonResp =
          JSONObject().put(
            "candidates",
            org.json.JSONArray().put(
              JSONObject()
                .put("finishReason", "STOP")
                .put(
                  "content",
                  JSONObject().put(
                    "parts",
                    org.json.JSONArray().put(JSONObject().put("text", part2)),
                  ),
                ),
            ),
          ).toString().toByteArray(StandardCharsets.UTF_8)
        ex.sendResponseHeaders(200, jsonResp.size.toLong())
        ex.responseBody.use { it.write(jsonResp) }
      }
    }
    server.start()

    try {
      val port = server.address.port
      val secretStore = WorkflowFixSecretStore()
      val modelConfig =
        AiModelConfig(
          id = "cfg_gemini",
          mode = AiConnectionMode.CUSTOM,
          providerId = "google_gemini",
          modelName = "gemini-2.5-flash",
          baseUrl = "http://127.0.0.1:$port/v1beta",
          resolvedProtocol = AiProtocol.GOOGLE_GEMINI,
          authScheme = AiAuthScheme.X_GOOG_API_KEY,
          status = AiModelConnectionStatus.CONNECTED,
          isActive = true,
          isDefault = true,
          hasKey = true,
          capabilities = setOf(AiCapability.CHAT),
          supportedMethods = listOf("generateContent"),
        )
      secretStore.storeSecret(modelConfig.secretAlias(), "AIza-fake-test-key")
      val service = AiModelService(secretStore, AiAdapterRouter(OkHttpClient()))

      val liveCatalog =
        listOf(
          AiCatalogModel(
            id = "gemini-2.5-flash",
            capabilities = setOf(AiCapability.CHAT),
            supportedMethods = listOf("generateContent"),
            hasExplicitMethodsField = true,
          )
        )

      val result =
        AiWorkflowGenerator.generateWorkflowProposalWithAi(
          aiModelService = service,
          models = listOf(modelConfig),
          prompt = "Watch Gmail and notify Slack",
          preferredModel = "gemini-2.5-flash",
          connectedAccounts = emptyList(),
          liveCatalog = liveCatalog,
          liveCatalogBaseUrl = "http://127.0.0.1:$port/v1beta",
          liveCatalogProtocol = AiProtocol.GOOGLE_GEMINI,
        )

      assertTrue("Expected proposal to recover cleanly: ${result.exceptionOrNull()}", result.isSuccess)
      assertEquals(2, callCount.get())
      val requestJson = JSONObject(capturedFirstBody)
      val genConfig = requestJson.getJSONObject("generationConfig")
      assertEquals("application/json", genConfig.getString("responseMimeType"))
      assertTrue(genConfig.has("responseSchema"))
      assertEquals(4096, genConfig.getInt("maxOutputTokens"))

      val proposal = result.getOrThrow()
      assertEquals("Mail Triage Pipeline", proposal.title)
      assertEquals(2, proposal.nodes.size)
      assertTrue(proposal.validation.passed)
    } finally {
      server.stop(0)
    }
  }

  @Test
  fun generateWorkflowProposalWithAi_failsSafelyAfterBoundedRetriesWithoutExposingRawJsonError() = runTest {
    val callCount = AtomicInteger(0)
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    server.createContext("/v1/chat/completions") { ex ->
      callCount.incrementAndGet()
      val truncatedSnippet = """{"title":"Broken Flow","steps":[{"id":"n1","nodeType":"trigger_manual","""
      val payload =
        JSONObject().put(
          "choices",
          org.json.JSONArray().put(
            JSONObject()
              .put("finish_reason", "length")
              .put("message", JSONObject().put("content", truncatedSnippet)),
          ),
        ).toString().toByteArray(StandardCharsets.UTF_8)
      ex.sendResponseHeaders(200, payload.size.toLong())
      ex.responseBody.use { it.write(payload) }
    }
    server.start()

    try {
      val port = server.address.port
      val secretStore = WorkflowFixSecretStore()
      val modelConfig =
        AiModelConfig(
          id = "cfg_hf",
          mode = AiConnectionMode.CUSTOM,
          providerId = "huggingface",
          modelName = "Qwen/Qwen2.5-7B-Instruct",
          baseUrl = "http://127.0.0.1:$port/v1",
          resolvedProtocol = AiProtocol.OPENAI_COMPATIBLE,
          authScheme = AiAuthScheme.BEARER,
          status = AiModelConnectionStatus.CONNECTED,
          isActive = true,
          isDefault = true,
          hasKey = true,
          capabilities = setOf(AiCapability.CHAT),
        )
      secretStore.storeSecret(modelConfig.secretAlias(), "hf_test_secret")
      val service = AiModelService(secretStore, AiAdapterRouter(OkHttpClient()))

      val res =
        AiWorkflowGenerator.generateWorkflowProposalWithAi(
          aiModelService = service,
          models = listOf(modelConfig),
          prompt = "Create an alert pipeline",
          preferredModel = "Qwen/Qwen2.5-7B-Instruct",
          connectedAccounts = emptyList(),
        )

      assertTrue(res.isFailure)
      // Bounded: initial + 2 continuations + 1 retry + 2 continuations = at most 6 HTTP calls (never infinite)
      assertTrue("Call count should stay bounded, was ${callCount.get()}", callCount.get() in 2..6)
      val errText = res.exceptionOrNull()?.message.orEmpty()
      assertFalse(errText.contains("Unterminated array", ignoreCase = true))
      assertFalse(errText.contains("Unterminated object", ignoreCase = true))
      assertFalse(errText.contains("JSONException", ignoreCase = true))
      assertTrue(errText.isNotBlank())
    } finally {
      server.stop(0)
    }
  }

  @Test
  fun nodeAndIntegrationRegistry_rejectsUnsupportedTypesAndIntegrationsWhileAllowingConnectedApps() {
    val badNodeJson =
      """
      {
        "title": "Unsafe Flow",
        "description": "Uses unknown node",
        "steps": [
          {"id": "n1", "label": "Start", "nodeType": "trigger_manual"},
          {"id": "n2", "label": "Shell", "nodeType": "shell_exec"}
        ]
      }
      """.trimIndent()
    val badNodeErr =
      runCatching {
        AiWorkflowGenerator.parseWorkflowProposalJson("Run shell", "gpt-4o", badNodeJson, emptyList())
      }.exceptionOrNull()
    assertTrue(badNodeErr != null)
    assertTrue(badNodeErr!!.message!!.contains("unsupported node type", ignoreCase = true))

    val badIntegrationJson =
      """
      {
        "title": "Fake App Flow",
        "description": "Uses unknown integration",
        "requiredAppIds": ["unknown_crm_9000"],
        "steps": [
          {"id": "n1", "label": "Start", "nodeType": "trigger_manual"},
          {"id": "n2", "label": "Sync", "nodeType": "action_app", "integrationId": "unknown_crm_9000"}
        ]
      }
      """.trimIndent()
    val badAppErr =
      runCatching {
        AiWorkflowGenerator.parseWorkflowProposalJson("Sync CRM", "gpt-4o", badIntegrationJson, emptyList())
      }.exceptionOrNull()
    assertTrue(badAppErr != null)
    assertTrue(badAppErr!!.message!!.contains("unsupported integration", ignoreCase = true))

    val customConnected =
      listOf(
        ConnectedAccount(
          integrationId = "my_custom_erp",
          integrationName = "My Custom ERP",
          status = ConnectionStatus.CONNECTED.wireValue,
        )
      )
    val connectedAppJson =
      """
      {
        "title": "Custom ERP Flow",
        "description": "Uses connected custom integration",
        "requiredAppIds": ["my_custom_erp"],
        "steps": [
          {"id": "n1", "label": "Start", "nodeType": "trigger_manual"},
          {"id": "n2", "label": "Sync ERP", "nodeType": "action_app", "integrationId": "my_custom_erp"}
        ]
      }
      """.trimIndent()
    val accepted = AiWorkflowGenerator.parseWorkflowProposalJson("Sync ERP", "gpt-4o", connectedAppJson, customConnected)
    assertEquals("my_custom_erp", accepted.nodes[1].integrationId)
    assertTrue(accepted.validation.passed)
  }

  @Test
  fun modelVerification_rejectsUnverifiedOrFutureHardcodedModelIdsNotInConnectedCatalog() = runTest {
    val secretStore = WorkflowFixSecretStore()
    val verifiedConfig =
      AiModelConfig(
        id = "cfg_gem_25",
        mode = AiConnectionMode.CUSTOM,
        providerId = "google_gemini",
        modelName = "gemini-2.5-flash",
        baseUrl = "https://generativelanguage.googleapis.com/v1beta",
        resolvedProtocol = AiProtocol.GOOGLE_GEMINI,
        status = AiModelConnectionStatus.CONNECTED,
        isActive = true,
        isDefault = true,
        hasKey = true,
        capabilities = setOf(AiCapability.CHAT),
        supportedMethods = listOf("generateContent"),
      )
    val futureHardcodedConfig =
      verifiedConfig.copy(
        id = "cfg_future",
        modelName = "gemini-3.8-flash",
        isDefault = false,
      )
    val service = AiModelService(secretStore, AiAdapterRouter(OkHttpClient()))

    val liveCatalog =
      listOf(
        AiCatalogModel(
          id = "gemini-2.5-flash",
          capabilities = setOf(AiCapability.CHAT),
          supportedMethods = listOf("generateContent"),
          hasExplicitMethodsField = true,
        )
      )

    // Unverified preferred model must fail instead of silently falling back
    val unknownPref =
      WorkflowJsonValidation.verifyChatModelForWorkflow(
        aiModelService = service,
        models = listOf(verifiedConfig),
        preferredModel = "gemini-99-unverified",
        liveCatalog = liveCatalog,
        liveCatalogBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
        liveCatalogProtocol = AiProtocol.GOOGLE_GEMINI,
      )
    assertTrue(unknownPref.exceptionOrNull() is NoConnectedAiModelException)

    // Configured future model not present in connected live catalog must be rejected
    val staleModel =
      WorkflowJsonValidation.verifyChatModelForWorkflow(
        aiModelService = service,
        models = listOf(verifiedConfig, futureHardcodedConfig),
        preferredModel = "gemini-3.8-flash",
        liveCatalog = liveCatalog,
        liveCatalogBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
        liveCatalogProtocol = AiProtocol.GOOGLE_GEMINI,
      )
    assertTrue(staleModel.exceptionOrNull() is NoConnectedAiModelException)
    assertTrue(staleModel.exceptionOrNull()!!.message!!.contains("live model catalog", ignoreCase = true))

    // Verified model in live catalog passes
    val ok =
      WorkflowJsonValidation.verifyChatModelForWorkflow(
        aiModelService = service,
        models = listOf(verifiedConfig, futureHardcodedConfig),
        preferredModel = "gemini-2.5-flash",
        liveCatalog = liveCatalog,
        liveCatalogBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
        liveCatalogProtocol = AiProtocol.GOOGLE_GEMINI,
      )
    assertTrue(ok.isSuccess)
    assertEquals("gemini-2.5-flash", ok.getOrThrow().modelName)
  }

  @Test
  fun workflowEditWithAi_retriesOnceAndPreservesNodeIdsAndValidEdges() = runTest {
    val attempts = AtomicInteger(0)
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    server.createContext("/v1/chat/completions") { ex ->
      val n = attempts.incrementAndGet()
      val content =
        if (n == 1) {
          // Invalid nodeType on attempt 1 triggers controlled repair retry
          """{"summary":"Bad edit","nodes":[{"id":"n1","label":"Webhook","nodeType":"trigger_webhook"},{"id":"n2","label":"Bad","nodeType":"unregistered_block"}],"connections":[{"id":"e1","sourceId":"n1","targetId":"n2"}]}"""
        } else {
          """{"summary":"Added error guard cleanly","nodes":[{"id":"n1","label":"Webhook","nodeType":"trigger_webhook"},{"id":"n2","label":"Slack Post","nodeType":"action_app","integrationId":"slack"},{"id":"n3","label":"Guard","nodeType":"error_handler"}],"connections":[{"id":"e1","sourceId":"n1","targetId":"n2"},{"id":"e2","sourceId":"n2","targetId":"n3","branchLabel":"error"}]}"""
        }
      val body =
        JSONObject().put(
          "choices",
          org.json.JSONArray().put(
            JSONObject()
              .put("finish_reason", "stop")
              .put("message", JSONObject().put("content", content)),
          ),
        ).toString().toByteArray(StandardCharsets.UTF_8)
      ex.sendResponseHeaders(200, body.size.toLong())
      ex.responseBody.use { it.write(body) }
    }
    server.start()

    try {
      val port = server.address.port
      val secretStore = WorkflowFixSecretStore()
      val modelConfig =
        AiModelConfig(
          id = "cfg_edit",
          mode = AiConnectionMode.CUSTOM,
          providerId = "openai",
          modelName = "gpt-4o-mini",
          baseUrl = "http://127.0.0.1:$port/v1",
          resolvedProtocol = AiProtocol.OPENAI_COMPATIBLE,
          authScheme = AiAuthScheme.BEARER,
          status = AiModelConnectionStatus.CONNECTED,
          isActive = true,
          isDefault = true,
          hasKey = true,
          capabilities = setOf(AiCapability.CHAT),
        )
      secretStore.storeSecret(modelConfig.secretAlias(), "sk-test-key")
      val service = AiModelService(secretStore, AiAdapterRouter(OkHttpClient()))

      val existingNodes =
        listOf(
          WorkflowNode(id = "n1", type = WorkflowNodeType.TRIGGER_WEBHOOK, label = "Webhook"),
          WorkflowNode(id = "n2", type = WorkflowNodeType.ACTION_APP, label = "Slack Post", integrationId = "slack"),
        )
      val existingEdges = listOf(WorkflowConnection(id = "e1", sourceId = "n1", targetId = "n2"))

      val res =
        AiWorkflowGenerator.editWorkflowWithAi(
          aiModelService = service,
          models = listOf(modelConfig),
          instruction = "Add an error handler",
          currentNodes = existingNodes,
          currentConnections = existingEdges,
          preferredModel = "gpt-4o-mini",
        )

      assertTrue("Edit should recover via retry: ${res.exceptionOrNull()}", res.isSuccess)
      assertEquals(2, attempts.get())
      val edited = res.getOrThrow()
      assertEquals(listOf("n1", "n2", "n3"), edited.nodes.map { it.id })
      assertEquals(WorkflowNodeType.ERROR_HANDLER, edited.nodes[2].type)
      assertTrue(edited.validation.passed)
    } finally {
      server.stop(0)
    }
  }

  @Test
  fun aiWorkflowCreatorScreen_rendersErrorsSeparatelyFromWorkflowProposalsAndPreservesHistory() {
    val snapshot =
      WorkspaceDashboardSnapshot(
        profile = null,
        workspaces = emptyList(),
        activeWorkspace = com.example.domain.model.Workspace(workspaceId = "ws_1", name = "Default"),
        workflows = emptyList(),
        connections = emptyList(),
        mcpServers = emptyList(),
        customIntegrations = emptyList(),
        aiAgents = emptyList(),
        executions = emptyList(),
        metrics = com.example.domain.model.DashboardMetrics(0, 0, 0, 0, 0, 0, 0),
        notifications = emptyList(),
        isOnline = true,
        isCloudBacked = false,
      )
    val safeErrorText = WorkflowJsonValidation.formatSafeUserError(JSONException("Unterminated array at character 5412"))
    val history =
      listOf(
        AiConversationMessage(id = "u1", isUser = true, text = "Build an email triage workflow"),
        AiConversationMessage(
          id = "e1",
          isUser = false,
          text = safeErrorText,
          isError = true,
          failedPrompt = "Build an email triage workflow",
        ),
      )

    composeRule.setContent {
      LWflowTheme {
        AiWorkflowCreatorScreen(
          dashboardState = UiState.Success(snapshot),
          aiConversation = history,
          enhancedPrompt = null,
          isGeneratingWorkflow = false,
          isEnhancingPrompt = false,
          onEnhancePrompt = { _, _ -> },
          onClearEnhancedPrompt = {},
          onSubmitPrompt = { _, _, _ -> },
          onSaveProposal = { _, _, _ -> },
          onOpenWorkflowInEditor = {},
          onOpenAppIntegrationHub = {},
        )
      }
    }

    composeRule.onNodeWithText("Build an email triage workflow").assertIsDisplayed()
    composeRule.onNodeWithText("Workflow Generation Issue").assertIsDisplayed()
    composeRule.onNodeWithText(safeErrorText).assertIsDisplayed()
    assertTrue(composeRule.onAllNodesWithText("Validation Passed").fetchSemanticsNodes().isEmpty())
  }
}
