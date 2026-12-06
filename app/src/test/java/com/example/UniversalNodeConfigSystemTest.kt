package com.example

import android.content.Context
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.LwflowDatabase
import com.example.data.local.LwflowLocalDao
import com.example.data.remote.AutomationRepository
import com.example.domain.engine.AiWorkflowGenerator
import com.example.domain.engine.NodeConfigurationEngine
import com.example.domain.engine.WorkflowEngine
import com.example.domain.model.AiConnectionMode
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiModelConnectionStatus
import com.example.domain.model.AiModelRole
import com.example.domain.model.AiProtocol
import com.example.domain.model.ApprovalMode
import com.example.domain.model.ApprovalPolicyConfig
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.ExecutionStatus
import com.example.domain.model.McpAuthMode
import com.example.domain.model.McpServerConnection
import com.example.domain.model.McpServerStatus
import com.example.domain.model.McpToolSummary
import com.example.domain.model.NodeCategoryCatalog
import com.example.domain.model.NodeImplementationStatus
import com.example.domain.model.NodeParameterType
import com.example.domain.model.NodeRuntimeSettingsValues
import com.example.domain.model.SecretSanitizer
import com.example.domain.model.SubAgentConfig
import com.example.domain.model.WorkflowConnection
import com.example.domain.model.WorkflowDocument
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import com.example.domain.model.WorkflowStatus
import com.example.ui.screens.NodeInspectorSheet
import com.example.ui.screens.NodeLibraryPanelContent
import com.example.ui.screens.TopOverscrollCollapseConnection
import com.example.ui.screens.UniversalExpandableSectionCard
import com.example.ui.screens.WorkflowEditorScreen
import com.example.ui.theme.LWflowTheme
import com.example.ui.viewmodel.WorkflowEditorState
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.InetSocketAddress
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UniversalNodeConfigSystemTest {

  @get:Rule
  val composeRule = createComposeRule()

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

  private fun startLocalServer(handler: (path: String, query: String?, method: String, body: String) -> Pair<Int, String>): HttpServer {
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    server.createContext("/") { exchange ->
      val body = exchange.requestBody.bufferedReader().use { it.readText() }
      val (code, resp) =
        handler(
          exchange.requestURI.path ?: "/",
          exchange.requestURI.rawQuery,
          exchange.requestMethod ?: "GET",
          body,
        )
      val bytes = resp.toByteArray(Charsets.UTF_8)
      exchange.responseHeaders.add("Content-Type", "application/json")
      exchange.sendResponseHeaders(code, bytes.size.toLong())
      exchange.responseBody.use { it.write(bytes) }
    }
    server.start()
    return server
  }

  @Test
  fun allSchemasAndAllCatalogItemsResolveCleanly() {
    assertEquals(21, WorkflowNodeType.entries.size)
    val schemas = NodeConfigurationEngine.allSchemas()
    assertEquals(21, schemas.size)

    schemas.forEach { schema ->
      assertTrue(schema.schemaId.isNotBlank())
      assertTrue(schema.displayName.isNotBlank())
      val keys = schema.parameters.map { it.key }
      assertEquals("Duplicate parameter keys in ${schema.schemaId}", keys.distinct().size, keys.size)
      schema.parameters.filter { it.type == NodeParameterType.SELECT }.forEach { selectParam ->
        assertTrue("Select ${selectParam.key} in ${schema.schemaId} must have options", selectParam.options.isNotEmpty())
        assertTrue(
          "Default value ${selectParam.defaultValue} invalid for ${selectParam.key}",
          selectParam.defaultValue.isBlank() || selectParam.options.any { it.value == selectParam.defaultValue },
        )
      }
    }

    assertEquals(40, NodeCategoryCatalog.categories.size)
    assertEquals(52, NodeCategoryCatalog.items.size)
    NodeCategoryCatalog.items.forEachIndexed { idx, item ->
      val node = NodeConfigurationEngine.nodeWithCatalogDefaults("n_$idx", item)
      val snap = NodeConfigurationEngine.readSnapshot(node)
      assertEquals(item.nodeType, snap.schema.nodeType)
      assertEquals(item.status, snap.effectiveStatus)
      assertEquals(item.id, node.parsedConfigObject().optString("catalogId"))
    }
  }

  @Test
  fun validationConditionalVisibilityAndSubWorkflowGuardWork() {
    val httpNode =
      WorkflowNode(
        id = "n_http",
        type = WorkflowNodeType.ACTION_HTTP,
        label = "Bad HTTP",
        endpointOrExpression = "http://example.com/insecure",
      )
    val httpSnap = NodeConfigurationEngine.readSnapshot(httpNode)
    val visibleWhenNone = NodeConfigurationEngine.visibleParameters(httpSnap.schema, httpSnap.values).map { it.key }
    assertFalse("credentialId should be hidden when auth=none", "credentialId" in visibleWhenNone)
    assertFalse("body should be hidden when method=GET", "body" in visibleWhenNone)

    val httpPostAuthValues = httpSnap.values + mapOf("method" to "POST", "authentication" to "predefined_credential")
    val visibleWhenPostAuth = NodeConfigurationEngine.visibleParameters(httpSnap.schema, httpPostAuthValues).map { it.key }
    assertTrue("credentialId should be visible when auth=predefined_credential", "credentialId" in visibleWhenPostAuth)
    assertTrue("body should be visible when method=POST", "body" in visibleWhenPostAuth)

    val urlSpec = httpSnap.schema.parameters.first { it.key == "url" }
    assertNotNull(NodeConfigurationEngine.validateParameter(urlSpec, "http://example.com/x", httpSnap.values))
    assertNull(NodeConfigurationEngine.validateParameter(urlSpec, "https://api.example.com/x", httpSnap.values))
    assertNull(NodeConfigurationEngine.validateParameter(urlSpec, "http://127.0.0.1:8080/hook", httpSnap.values))
    assertNull(NodeConfigurationEngine.validateParameter(urlSpec, "{{ \$json.targetUrl }}", httpSnap.values))

    val mergeSchema = NodeConfigurationEngine.schemaFor(WorkflowNodeType.LOGIC_MERGE)
    val mergeJoinHidden = NodeConfigurationEngine.visibleParameters(mergeSchema, mapOf("mergeMode" to "append")).map { it.key }
    val mergeJoinVisible = NodeConfigurationEngine.visibleParameters(mergeSchema, mapOf("mergeMode" to "combine_by_key")).map { it.key }
    assertFalse("joinField" in mergeJoinHidden)
    assertTrue("joinField" in mergeJoinVisible)

    val cronSpec = NodeConfigurationEngine.schemaFor(WorkflowNodeType.TRIGGER_SCHEDULE).parameters.first { it.key == "cronExpression" }
    assertNotNull(NodeConfigurationEngine.validateParameter(cronSpec, "* * *", emptyMap()))
    assertNull(NodeConfigurationEngine.validateParameter(cronSpec, "0 9 * * *", emptyMap()))

    val hookSpec = NodeConfigurationEngine.schemaFor(WorkflowNodeType.TRIGGER_WEBHOOK).parameters.first { it.key == "webhookPath" }
    assertNotNull(NodeConfigurationEngine.validateParameter(hookSpec, "no-leading-slash", emptyMap()))
    assertNull(NodeConfigurationEngine.validateParameter(hookSpec, "/hooks/orders", emptyMap()))

    val maxIterSpec = NodeConfigurationEngine.schemaFor(WorkflowNodeType.LOGIC_LOOP).parameters.first { it.key == "maxIterations" }
    assertNotNull(NodeConfigurationEngine.validateParameter(maxIterSpec, "0", emptyMap()))
    assertNotNull(NodeConfigurationEngine.validateParameter(maxIterSpec, "999", emptyMap()))
    assertNull(NodeConfigurationEngine.validateParameter(maxIterSpec, "50", emptyMap()))

    val jsonSpec = NodeConfigurationEngine.schemaFor(WorkflowNodeType.DATA_TRANSFORM).parameters.first { it.key == "mapping" }
    assertNotNull(NodeConfigurationEngine.validateParameter(jsonSpec, "{bad-json", emptyMap()))
    assertNull(NodeConfigurationEngine.validateParameter(jsonSpec, """{"a":"ok"}""", emptyMap()))
    assertNull(NodeConfigurationEngine.validateParameter(jsonSpec, "{{ \$json.payload }}", emptyMap()))

    val selfSub =
      WorkflowNode(
        id = "n_sub",
        type = WorkflowNodeType.SUB_WORKFLOW,
        label = "Self Loop Sub",
        endpointOrExpression = "wf_parent",
        configJson = """{"targetWorkflowId":"wf_parent","ownerWorkflowId":"wf_parent"}""",
      )
    val subErrors = NodeConfigurationEngine.validateNode(selfSub)
    assertTrue(subErrors.any { it.key == "targetWorkflowId" && it.message.contains("own parent workflow") })

    val plannedItem = NodeCategoryCatalog.items.first { it.status == NodeImplementationStatus.PLANNED }
    val plannedNode = NodeConfigurationEngine.nodeWithCatalogDefaults("n_plan", plannedItem)
    val wfValidation = WorkflowEngine.validateWorkflow(listOf(plannedNode), emptyList(), strictRequiredFields = true)
    assertFalse(wfValidation.passed)
    assertTrue(wfValidation.issues.any { it.isBlocking && it.message.contains("Planned") })
  }

  @Test
  fun nestedExpressionsAndOperatorsEvaluateAccurately() {
    val ctx =
      mapOf(
        "input" to """{"user":{"email":"ops@lwflow.dev","age":27},"items":[{"id":"it_1"},{"id":"it_2"}],"tag":"priority_high"}""",
        "now" to "2026-12-05T08:00:00Z",
      )
    assertEquals("ops@lwflow.dev", WorkflowEngine.resolveExpressions("{{ \$json.user.email }}", ctx))
    assertEquals("it_2", WorkflowEngine.resolveExpressions("{{ \$json.items.1.id }}", ctx))
    assertEquals("2026-12-05T08:00:00Z", WorkflowEngine.resolveExpressions("{{ \$now }}", ctx))
    assertTrue(WorkflowEngine.resolveExpressions("{{ \$input }}", ctx).contains("ops@lwflow.dev"))

    assertTrue(WorkflowEngine.evaluateCondition("{{ \$json.user.age }} >= 18", ctx))
    assertFalse(WorkflowEngine.evaluateCondition("{{ \$json.user.age }} < 18", ctx))
    assertTrue(WorkflowEngine.evaluateCondition("{{ \$json.user.email }} != admin@lwflow.dev", ctx))
    assertTrue(WorkflowEngine.evaluateCondition("{{ \$json.tag }} contains priority", ctx))
  }

  @Test
  fun configPersistenceAndSecretSanitizationPreserveData() {
    val rawNode =
      WorkflowNode(
        id = "n_http_sec",
        type = WorkflowNodeType.ACTION_HTTP,
        label = "Webhook Forwarder",
        configJson = """{"apiKey":"sk-raw-secret","customFlag":"keep_me"}""",
      )
    val baseSnap = NodeConfigurationEngine.readSnapshot(rawNode)
    val updatedNode =
      NodeConfigurationEngine.applyToNode(
        baseNode = rawNode,
        values =
          baseSnap.values +
            mapOf(
              "method" to "POST",
              "url" to "https://api.example.com/events",
              "headers" to """{"Authorization":"Bearer raw-leak","X-Env":"prod"}""",
              "body" to """{"status":"ok"}""",
            ),
        settings =
          NodeRuntimeSettingsValues(
            alwaysOutputData = true,
            executeOnce = true,
            retryOnFail = true,
            retryCount = 3,
            retryBackoffMs = 250,
            errorBehavior = "fallback",
            timeoutMs = 18000,
            enabled = true,
            notes = "Forwards order webhook",
            displayNoteInFlow = true,
          ),
      )

    assertFalse(updatedNode.configJson.contains("sk-raw-secret"))
    assertFalse(updatedNode.configJson.contains("raw-leak"))
    val doc =
      WorkflowDocument(
        workflowId = "wf_roundtrip",
        workspaceId = "ws_default",
        name = "Persistence Flow",
        status = WorkflowStatus.ACTIVE.wireValue,
        nodes = listOf(updatedNode.toFirestoreMap()),
        connections = emptyList(),
      )
    val reloaded = WorkflowDocument.fromJson(doc.toJson())
    val reloadedNode = reloaded.parsedNodes().single()
    val reloadedSnap = NodeConfigurationEngine.readSnapshot(reloadedNode)

    assertEquals("POST", reloadedSnap.values["method"])
    assertEquals("https://api.example.com/events", reloadedSnap.values["url"])
    assertTrue(reloadedSnap.settings.alwaysOutputData)
    assertTrue(reloadedSnap.settings.executeOnce)
    assertTrue(reloadedSnap.settings.retryOnFail)
    assertEquals(3, reloadedSnap.settings.retryCount)
    assertEquals(250, reloadedSnap.settings.retryBackoffMs)
    assertEquals("fallback", reloadedSnap.settings.errorBehavior)
    assertEquals(18000, reloadedNode.timeoutMs)
    assertEquals("Forwards order webhook", reloadedSnap.settings.notes)
    assertTrue(reloadedSnap.settings.displayNoteInFlow)
  }

  @Test
  fun triggersAndHttpAndAppActionsExecuteRealHandlersAndRespectCredentials() = runBlocking {
    val server =
      startLocalServer { path, query, method, body ->
        when (path) {
          "/poll" -> 200 to """{"status":"ok","items":[{"id":"evt_99"}]}"""
          "/submit" ->
            200 to JSONObject()
              .put("method", method)
              .put("query", query.orEmpty())
              .put("receivedBody", body)
              .toString()
          else -> 404 to """{"error":"not found"}"""
        }
      }
    try {
      val baseUrl = "http://127.0.0.1:${server.address.port}"

      val trigManual =
        NodeConfigurationEngine.applyToNode(
          WorkflowNode("t_man", WorkflowNodeType.TRIGGER_MANUAL, "Manual"),
          mapOf("samplePayload" to """{"orderId":"ord_7"}"""),
          NodeRuntimeSettingsValues(),
        )
      val manRes = repository.runSingleNodeTestPreview(trigManual)
      assertTrue(manRes.succeeded)
      assertTrue(manRes.outputPreview.contains("ord_7"))

      val trigHook =
        NodeConfigurationEngine.applyToNode(
          WorkflowNode("t_hook", WorkflowNodeType.TRIGGER_WEBHOOK, "Hook"),
          mapOf("httpMethod" to "POST", "webhookPath" to "/hooks/orders", "authentication" to "none", "samplePayload" to """{"ok":true}"""),
          NodeRuntimeSettingsValues(),
        )
      val hookRes = repository.runSingleNodeTestPreview(trigHook)
      assertTrue(hookRes.errorMessage.orEmpty(), hookRes.succeeded)
      assertEquals("/hooks/orders", JSONObject(hookRes.outputPreview).optString("path"))

      val trigCron =
        NodeConfigurationEngine.applyToNode(
          WorkflowNode("t_cron", WorkflowNodeType.TRIGGER_SCHEDULE, "Daily"),
          mapOf("cronExpression" to "0 9 * * *", "timezone" to "UTC"),
          NodeRuntimeSettingsValues(),
        )
      val cronRes = repository.runSingleNodeTestPreview(trigCron)
      assertTrue(cronRes.succeeded)
      assertTrue(cronRes.outputPreview.contains("0 9 * * *"))

      val trigPoll =
        NodeConfigurationEngine.applyToNode(
          WorkflowNode("t_poll", WorkflowNodeType.TRIGGER_POLLING, "Poller"),
          mapOf("pollUrl" to "$baseUrl/poll", "intervalSeconds" to "60"),
          NodeRuntimeSettingsValues(),
        )
      val pollRes = repository.runSingleNodeTestPreview(trigPoll)
      assertTrue(pollRes.succeeded)
      assertTrue(pollRes.outputPreview.contains("evt_99"))

      val trigAppEventNoCred =
        NodeConfigurationEngine.applyToNode(
          WorkflowNode("t_app", WorkflowNodeType.TRIGGER_APP_EVENT, "GitHub Trigger"),
          mapOf("providerKey" to "github", "credentialId" to "conn_missing_gh", "eventType" to "push"),
          NodeRuntimeSettingsValues(),
        )
      val appEventRes = repository.runSingleNodeTestPreview(trigAppEventNoCred)
      assertFalse(appEventRes.succeeded)
      assertTrue(appEventRes.errorMessage.orEmpty().contains("Android Keystore"))

      val httpPost =
        NodeConfigurationEngine.applyToNode(
          WorkflowNode("a_http", WorkflowNodeType.ACTION_HTTP, "POST Local"),
          mapOf(
            "method" to "POST",
            "url" to "$baseUrl/submit",
            "authentication" to "none",
            "queryParams" to """{"source":"lwflow"}""",
            "body" to """{"customer":"{{ ${'$'}json.email }}"}""",
          ),
          NodeRuntimeSettingsValues(),
        )
      val httpRes = repository.runSingleNodeTestPreview(httpPost, sampleInputJson = """{"email":"dev@lwflow.io"}""")
      assertTrue(httpRes.succeeded)
      assertTrue(httpRes.outputPreview.contains("source=lwflow"))
      assertTrue(httpRes.outputPreview.contains("dev@lwflow.io"))

      val appNoCred =
        NodeConfigurationEngine.applyToNode(
          WorkflowNode("a_app", WorkflowNodeType.ACTION_APP, "Slack Post"),
          mapOf("providerKey" to "slack", "credentialId" to "conn_missing_slack", "operation" to "https://slack.com/api/chat.postMessage"),
          NodeRuntimeSettingsValues(),
        )
      val appRes = repository.runSingleNodeTestPreview(appNoCred)
      assertFalse(appRes.succeeded)
      assertTrue(appRes.errorMessage.orEmpty().contains("Keystore"))
    } finally {
      server.stop(0)
    }
  }

  @Test
  fun logicDataMemoryMcpCustomCodeAndSubWorkflowExecuteRealHandlers() = runBlocking {
    val mcpServer =
      startLocalServer { _, _, _, body ->
        val req = JSONObject(body)
        val id = req.opt("id")
        val toolName = req.optJSONObject("params")?.optString("name").orEmpty()
        val resp =
          JSONObject()
            .put("jsonrpc", "2.0")
            .put("id", id)
            .put(
              "result",
              JSONObject().put(
                "content",
                JSONArray().put(
                  JSONObject().put("type", "text").put("text", """{"tool":"$toolName","status":"executed"}""")
                ),
              ),
            )
        200 to resp.toString()
      }
    try {
      // LOGIC_IF
      val ifNode =
        NodeConfigurationEngine.applyToNode(
          WorkflowNode("l_if", WorkflowNodeType.LOGIC_IF, "Check High"),
          mapOf("expression" to "{{ ${'$'}json.score }} >= 80"),
          NodeRuntimeSettingsValues(),
        )
      assertTrue(repository.runSingleNodeTestPreview(ifNode, """{"score":95}""").outputPreview.contains("\"branch\": \"true\""))
      assertTrue(repository.runSingleNodeTestPreview(ifNode, """{"score":40}""").outputPreview.contains("\"branch\": \"false\""))

      // LOGIC_SWITCH
      val swNode =
        NodeConfigurationEngine.applyToNode(
          WorkflowNode("l_sw", WorkflowNodeType.LOGIC_SWITCH, "Route Priority"),
          mapOf("field" to "{{ ${'$'}json.tier }}", "cases" to """["gold","silver"]"""),
          NodeRuntimeSettingsValues(),
        )
      assertTrue(repository.runSingleNodeTestPreview(swNode, """{"tier":"gold"}""").outputPreview.contains("case_0"))
      assertTrue(repository.runSingleNodeTestPreview(swNode, """{"tier":"bronze"}""").outputPreview.contains("default"))

      // LOGIC_MERGE
      val mergeNode =
        NodeConfigurationEngine.applyToNode(
          WorkflowNode("l_merge", WorkflowNodeType.LOGIC_MERGE, "Merge Branches"),
          mapOf("mergeMode" to "combine_by_key", "joinField" to "accountId"),
          NodeRuntimeSettingsValues(),
        )
      val mergeRes = repository.runSingleNodeTestPreview(mergeNode, """{"accountId":"acc_1","plan":"pro"}""")
      assertTrue(mergeRes.succeeded)
      assertTrue(mergeRes.outputPreview.contains("accountId"))

      // LOGIC_LOOP
      val loopNode =
        NodeConfigurationEngine.applyToNode(
          WorkflowNode("l_loop", WorkflowNodeType.LOGIC_LOOP, "Loop Orders"),
          mapOf("itemsKey" to "orders", "maxIterations" to "2", "batchSize" to "1"),
          NodeRuntimeSettingsValues(),
        )
      val loopRes = repository.runSingleNodeTestPreview(loopNode, """{"orders":[{"id":1},{"id":2},{"id":3}]}""")
      assertTrue(loopRes.succeeded)
      assertTrue(loopRes.outputPreview.contains("\"processedCount\": 2"))

      // LOGIC_WAIT
      val waitNode =
        NodeConfigurationEngine.applyToNode(
          WorkflowNode("l_wait", WorkflowNodeType.LOGIC_WAIT, "Quick Wait"),
          mapOf("resumeMode" to "delay_ms", "delayMs" to "10"),
          NodeRuntimeSettingsValues(),
        )
      val waitRes = repository.runSingleNodeTestPreview(waitNode)
      assertTrue(waitRes.succeeded)
      assertTrue(waitRes.outputPreview.contains("\"resumed\": true"))

      // DATA_FILTER
      val filterNode =
        NodeConfigurationEngine.applyToNode(
          WorkflowNode("d_flt", WorkflowNodeType.DATA_FILTER, "Filter Active"),
          mapOf("predicate" to "{{ ${'$'}json.active }} == true"),
          NodeRuntimeSettingsValues(),
        )
      assertTrue(repository.runSingleNodeTestPreview(filterNode, """{"active":true}""").outputPreview.contains("\"passed\": true"))
      assertTrue(repository.runSingleNodeTestPreview(filterNode, """{"active":false}""").outputPreview.contains("\"passed\": false"))

      // DATA_TRANSFORM
      val transformNode =
        NodeConfigurationEngine.applyToNode(
          WorkflowNode("d_trn", WorkflowNodeType.DATA_TRANSFORM, "Map Lead"),
          mapOf("mapping" to """{"leadEmail":"{{ ${'$'}json.email }}"}""", "keepOriginalFields" to "false"),
          NodeRuntimeSettingsValues(),
        )
      val trnRes = repository.runSingleNodeTestPreview(transformNode, """{"email":"lead@acme.dev","internalSecret":"hidden"}""")
      assertTrue(trnRes.succeeded)
      assertTrue(trnRes.outputPreview.contains("lead@acme.dev"))
      assertFalse(trnRes.outputPreview.contains("internalSecret"))

      // MEMORY
      val memNode =
        NodeConfigurationEngine.applyToNode(
          WorkflowNode("m_mem", WorkflowNodeType.MEMORY, "Triage Memory"),
          mapOf("namespace" to "ns_test_${System.nanoTime()}", "memoryMode" to "read_write", "retrievalLimit" to "5"),
          NodeRuntimeSettingsValues(),
        )
      val memRes = repository.runSingleNodeTestPreview(memNode, """{"note":"remember_ticket_123"}""")
      assertTrue(memRes.succeeded)
      assertTrue(memRes.outputPreview.contains("remember_ticket_123"))

      // CUSTOM_CODE
      val codeNode =
        NodeConfigurationEngine.applyToNode(
          WorkflowNode("c_code", WorkflowNodeType.CUSTOM_CODE, "Calc Flag"),
          mapOf("executionMode" to "expression_eval", "expressionScript" to "{{ ${'$'}json.total }} >= 100", "outputKey" to "eligible"),
          NodeRuntimeSettingsValues(),
        )
      val codeRes = repository.runSingleNodeTestPreview(codeNode, """{"total":150}""")
      assertTrue(codeRes.succeeded)
      assertTrue(codeRes.outputPreview.contains("\"eligible\": true"))

      // MCP_TOOL against local JSON-RPC server
      val mcpConn =
        McpServerConnection(
          serverId = "mcp_local_1",
          name = "Local MCP",
          endpointUrl = "http://127.0.0.1:${mcpServer.address.port}/mcp",
          authMode = McpAuthMode.NONE.wireValue,
          status = McpServerStatus.CONNECTED.wireValue,
          discoveredTools = listOf(McpToolSummary("search_records", "Search workspace records").toFirestoreMap()),
        )
      val mcpNode =
        NodeConfigurationEngine.applyToNode(
          WorkflowNode("mcp_1", WorkflowNodeType.MCP_TOOL, "Search Records"),
          mapOf("mcpServerId" to "mcp_local_1", "toolName" to "search_records", "argumentsJson" to """{"q":"{{ ${'$'}json.q }}"}"""),
          NodeRuntimeSettingsValues(),
        )
      val mcpRes =
        repository.runSingleNodeTestPreview(
          node = mcpNode,
          sampleInputJson = """{"q":"invoices"}""",
          mcpServers = listOf(mcpConn),
        )
      assertTrue("MCP failed: ${mcpRes.errorMessage}", mcpRes.succeeded)
      assertTrue("MCP output unexpected: ${mcpRes.outputPreview}", mcpRes.outputPreview.contains("search_records"))

      // SUB_WORKFLOW execution + depth guard
      val childNode =
        NodeConfigurationEngine.applyToNode(
          WorkflowNode("ch_1", WorkflowNodeType.CUSTOM_CODE, "Child Transform"),
          mapOf("executionMode" to "json_template", "expressionScript" to """{"childSaw":"{{ ${'$'}json.tag }}"}"""),
          NodeRuntimeSettingsValues(),
        )
      val childWf =
        WorkflowDocument(
          workflowId = "wf_child_1",
          name = "Child Flow",
          nodes = listOf(childNode.toFirestoreMap()),
          connections = emptyList(),
        )
      val subNode =
        NodeConfigurationEngine.applyToNode(
          WorkflowNode("sub_1", WorkflowNodeType.SUB_WORKFLOW, "Invoke Child"),
          mapOf("targetWorkflowId" to "wf_child_1", "passInputPayload" to "true"),
          NodeRuntimeSettingsValues(),
        )
      val subRes =
        repository.runSingleNodeTestPreview(
          node = subNode,
          sampleInputJson = """{"tag":"from_parent"}""",
          availableWorkflows = listOf(childWf),
        )
      assertTrue(subRes.succeeded)
      assertTrue(subRes.outputPreview.contains("Child Flow"))

      val deepRes =
        repository.runWorkflowTestPreviewWithApproval(
          userId = "local_sandbox",
          workflow = WorkflowDocument(workflowId = "wf_deep", name = "Deep"),
          nodes = listOf(subNode),
          connections = emptyList(),
          availableWorkflows = listOf(childWf),
          subWorkflowDepth = 3,
          approvedNodeIds = setOf("sub_1"),
        )
      val deepExec = deepRes.getOrThrow().execution
      assertEquals(ExecutionStatus.FAILED, deepExec.parsedStatus())
      assertTrue(deepExec.errorSummary.orEmpty().contains("depth"))

      // ERROR_HANDLER
      val errHandler =
        NodeConfigurationEngine.applyToNode(
          WorkflowNode("eh_1", WorkflowNodeType.ERROR_HANDLER, "Recover Node"),
          mapOf("handlerMode" to "catch_and_recover", "actionSummary" to "Alert ops", "fallbackPayload" to """{"recovered":true}"""),
          NodeRuntimeSettingsValues(),
        )
      val ehRes = repository.runSingleNodeTestPreview(errHandler)
      assertTrue(ehRes.succeeded)
      assertTrue(ehRes.outputPreview.contains("\"recovered\": true"))
    } finally {
      mcpServer.stop(0)
    }
  }

  @Test
  fun retryAlwaysOutputErrorFallbackAndPlannedRefusalWorkInRuntime() = runBlocking {
    val calls = AtomicInteger(0)
    val server =
      startLocalServer { path, _, _, _ ->
        when (path) {
          "/flaky" -> {
            if (calls.incrementAndGet() == 1) 500 to """{"err":"transient"}"""
            else 200 to """{"ok":true,"attempt":2}"""
          }
          "/always-fail" -> 500 to """{"err":"permanent"}"""
          else -> 200 to """{}"""
        }
      }
    try {
      val baseUrl = "http://127.0.0.1:${server.address.port}"

      // Retry succeeds on 2nd attempt
      val flakyNode =
        NodeConfigurationEngine.applyToNode(
          WorkflowNode("n_retry", WorkflowNodeType.ACTION_HTTP, "Flaky Endpoint"),
          mapOf("method" to "GET", "url" to "$baseUrl/flaky", "authentication" to "none"),
          NodeRuntimeSettingsValues(retryOnFail = true, retryCount = 2, retryBackoffMs = 20),
        )
      val retryRes = repository.runSingleNodeTestPreview(flakyNode)
      assertTrue("Retry failed (calls=${calls.get()}): ${retryRes.errorMessage}", retryRes.succeeded)
      assertEquals(2, calls.get())
      assertTrue(retryRes.outputPreview.contains("Succeeded after 1 retry attempt"))

      // alwaysOutputData emits {"empty":true}
      val emptyCustom =
        NodeConfigurationEngine.applyToNode(
          WorkflowNode("n_empty", WorkflowNodeType.CUSTOM_CODE, "Empty Out"),
          mapOf("executionMode" to "json_template", "expressionScript" to "{}"),
          NodeRuntimeSettingsValues(alwaysOutputData = true),
        )
      val emptyRes = repository.runSingleNodeTestPreview(emptyCustom)
      assertTrue(emptyRes.succeeded)
      assertTrue(emptyRes.outputPreview.contains("""{"empty":true}"""))

      // Workflow errorBehavior = "fallback" routes to error edge -> ERROR_HANDLER recovers cleanly
      val trig = WorkflowNode("n1", WorkflowNodeType.TRIGGER_MANUAL, "Start")
      val failHttp =
        NodeConfigurationEngine.applyToNode(
          WorkflowNode("n2", WorkflowNodeType.ACTION_HTTP, "Failing Call"),
          mapOf("method" to "GET", "url" to "$baseUrl/always-fail", "authentication" to "none"),
          NodeRuntimeSettingsValues(errorBehavior = "fallback"),
        )
      val errNode =
        NodeConfigurationEngine.applyToNode(
          WorkflowNode("n3", WorkflowNodeType.ERROR_HANDLER, "Error Recovery"),
          mapOf("handlerMode" to "catch_and_recover", "actionSummary" to "Recovered from HTTP error"),
          NodeRuntimeSettingsValues(),
        )
      val edges =
        listOf(
          WorkflowConnection("e1", "n1", "n2", branchLabel = "main", sourcePortId = "main", targetPortId = "main"),
          WorkflowConnection("e2", "n2", "n3", branchLabel = "error", sourcePortId = "error", targetPortId = "main"),
        )
      val wfOutcome =
        repository.runWorkflowTestPreviewWithApproval(
          userId = "local_sandbox",
          workflow = WorkflowDocument(workflowId = "wf_err_fb", name = "Error Fallback Test"),
          nodes = listOf(trig, failHttp, errNode),
          connections = edges,
          policy = ApprovalPolicyConfig(mode = ApprovalMode.AUTO, pauseOnMutations = false, autoApproveReadOnly = true),
          approvedNodeIds = setOf("n1", "n2", "n3"),
        ).getOrThrow()
      assertEquals(ExecutionStatus.SUCCEEDED, wfOutcome.execution.parsedStatus())
      val resultsById = wfOutcome.execution.parsedNodeResults().associateBy { it.nodeId }
      assertEquals(ExecutionStatus.FAILED.wireValue, resultsById["n2"]?.status)
      assertEquals(ExecutionStatus.SUCCEEDED.wireValue, resultsById["n3"]?.status)

      // PLANNED catalog node must fail honestly on single-node test
      val plannedCatalog = NodeCategoryCatalog.items.first { it.status == NodeImplementationStatus.PLANNED }
      val plannedNode = NodeConfigurationEngine.nodeWithCatalogDefaults("n_planned", plannedCatalog)
      val plannedRes = repository.runSingleNodeTestPreview(plannedNode)
      assertFalse(plannedRes.succeeded)
      assertTrue(plannedRes.errorMessage.orEmpty().contains("Planned"))
    } finally {
      server.stop(0)
    }
  }

  @Test
  fun universalInspectorRendersDynamicSchemasCollapsibleOptionsAndPlannedBanner() {
    val httpNode =
      WorkflowNode(
        id = "n_http",
        type = WorkflowNodeType.ACTION_HTTP,
        label = "Fetch CRM",
        endpointOrExpression = "http://example.com/bad",
      )
    composeRule.setContent {
      LWflowTheme {
        NodeInspectorSheet(
          node = httpNode,
          allNodes = listOf(httpNode),
          connections = emptyList(),
          connectedAccounts = listOf(ConnectedAccount(connectionId = "conn_1", integrationName = "Slack", accountLabel = "Ops", maskedSecretHint = "xoxb-***12")),
          onDismiss = {},
          onSaveNode = {},
          onDeleteNode = {},
          onAddConnection = { _, _, _ -> },
          onRemoveConnection = {},
        )
      }
    }

    // Primary parameter section starts collapsed by default; expand it before checking fields
    composeRule.onNodeWithTag("inspector_param_method_POST").assertDoesNotExist()
    composeRule.onNodeWithTag("inspector_section_toggle_1").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("inspector_param_method_POST").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("inspector_endpoint_input").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("URL must use https:// (or localhost/10.0.2.2 for local dev).").assertIsDisplayed()
    // Credential field is hidden while authentication == none, appears after selecting Predefined Credential
    composeRule.onNodeWithTag("inspector_param_credentialId").assertDoesNotExist()
    composeRule.onNodeWithTag("inspector_param_authentication_predefined_credential").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("inspector_param_credentialId").performScrollTo().assertIsDisplayed()

    // Additional Options collapsed by default
    composeRule.onNodeWithTag("inspector_input_mapping_input").assertDoesNotExist()
    composeRule.onNodeWithTag("inspector_additional_options_toggle").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("inspector_input_mapping_input").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun plannedCatalogInspectorShowsWarningBannerAndHidesUnrelatedSchemaFields() {
    val plannedItem = NodeCategoryCatalog.items.first { it.status == NodeImplementationStatus.PLANNED }
    val plannedNode = NodeConfigurationEngine.nodeWithCatalogDefaults("n_plan_ui", plannedItem)

    composeRule.setContent {
      LWflowTheme {
        NodeInspectorSheet(
          node = plannedNode,
          allNodes = listOf(plannedNode),
          connections = emptyList(),
          onDismiss = {},
          onSaveNode = {},
          onDeleteNode = {},
          onAddConnection = { _, _, _ -> },
          onRemoveConnection = {},
        )
      }
    }

    composeRule.onNodeWithTag("inspector_planned_node_banner").performScrollTo().assertIsDisplayed()
    // Planned Slack/Social items map to ACTION_APP or AI_MODEL; HTTP-only method chips are absent
    composeRule.onNodeWithTag("inspector_param_method_POST").assertDoesNotExist()
  }

  @Test
  @Config(sdk = [36], qualifiers = "w1000dp-h800dp")
  fun tabletLayoutRendersDockedUniversalInspectorAlongsideCanvas() {
    val trig = WorkflowNode("t1", WorkflowNodeType.TRIGGER_MANUAL, "Trigger", posX = 40f, posY = 60f)
    val sw =
      NodeConfigurationEngine.applyToNode(
        WorkflowNode("s1", WorkflowNodeType.LOGIC_SWITCH, "Route", posX = 280f, posY = 60f),
        mapOf("field" to "{{ ${'$'}json.tier }}", "cases" to """["vip","std"]"""),
        NodeRuntimeSettingsValues(),
      )
    composeRule.setContent {
      LWflowTheme {
        WorkflowEditorScreen(
          editorState =
            WorkflowEditorState(
              workflowId = "wf_tab",
              name = "Tablet Flow",
              nodes = listOf(trig, sw),
              connections = listOf(WorkflowConnection("e1", "t1", "s1")),
              selectedNodeId = "s1",
            ),
          initialCanvasMode = true,
          onBack = {},
          onUpdateMetadata = { _, _ -> },
          onSelectNode = {},
          onAddNode = {},
          onUpdateNode = {},
          onDeleteNode = {},
          onAddConnection = { _, _, _ -> },
          onRemoveConnection = {},
          onUndo = {},
          onRedo = {},
          onValidate = {},
          onSaveDraft = {},
          onToggleActivate = {},
          onRunTestPreview = {},
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("tablet_docked_node_library_toggle").assertIsDisplayed()
    composeRule.onNodeWithTag("tablet_docked_inspector").assertIsDisplayed()
    composeRule.onNodeWithTag("inspector_section_toggle_1").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("inspector_param_cases").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("inspector_param_method_POST").assertDoesNotExist()
  }

  @Test
  fun nodeLibraryUsesSimplifiedNamesAndFlatUnifiedListWithoutCategories() {
    val names = NodeCategoryCatalog.items.map { it.name.trim() }
    assertEquals("All catalog item names should be unique", names.distinct().size, names.size)
    assertTrue("AI Model node must exist", names.contains("AI Model"))
    assertTrue("AI Agent node must exist", names.contains("AI Agent"))
    assertFalse("Legacy Gemini AI Step name must not exist", names.any { it.equals("Gemini AI Step", ignoreCase = true) })
    assertFalse("Legacy AI Agent Runner name must not exist", names.any { it.equals("AI Agent Runner", ignoreCase = true) })

    composeRule.setContent {
      LWflowTheme {
        NodeLibraryPanelContent(
          onAddNode = {},
          selectedNodeLabel = "AI Agent",
          selectedNodeType = WorkflowNodeType.AI_AGENT,
          onAddCatalogItemWithOptions = { _, _ -> },
        )
      }
    }

    composeRule.onNodeWithTag("palette_filter_all").assertIsDisplayed()
    composeRule.onNodeWithTag("palette_filter_favorites").assertIsDisplayed()
    composeRule.onNodeWithTag("palette_filter_recent").assertIsDisplayed()
    composeRule.onNodeWithTag("palette_filter_runnable").assertIsDisplayed()
    composeRule.onNodeWithTag("palette_filter_planned").assertIsDisplayed()
    composeRule.onNodeWithTag("node_palette_list").assertIsDisplayed()
    composeRule.onNodeWithText("Trigger Nodes").assertDoesNotExist()
  }

  @Test
  fun aiAgentInspectorDisplaysSingleHorizontalModelToolMemoryRow() {
    val agentNode = WorkflowNode("ag_ui", WorkflowNodeType.AI_AGENT, "AI Agent")

    composeRule.setContent {
      LWflowTheme {
        NodeInspectorSheet(
          node = agentNode,
          allNodes = listOf(agentNode),
          connections = emptyList(),
          onDismiss = {},
          onSaveNode = {},
          onDeleteNode = {},
          onAddConnection = { _, _, _ -> },
          onRemoveConnection = {},
        )
      }
    }

    composeRule.onNodeWithTag("agent_section_toggle_3").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("agent_selector_model").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("agent_selector_tool").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("agent_selector_memory").performScrollTo().assertIsDisplayed()

    composeRule.onNodeWithTag("agent_selector_tool").performClick()
    composeRule.onNodeWithTag("agent_add_tool_button").performScrollTo().assertIsDisplayed()

    composeRule.onNodeWithTag("agent_selector_memory").performClick()
    composeRule.onNodeWithTag("agent_create_memory_node_button").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun beginnerFriendlyNodeNamesAndSubAgentDescriptionSchemaAreConsistent() {
    val forbiddenLegacyNames = setOf("gemini ai model", "gemini ai step", "ai agent runner")
    WorkflowNodeType.entries.forEach { type ->
      assertFalse(
        "Legacy node type label '${type.label}' must not remain",
        type.label.trim().lowercase() in forbiddenLegacyNames,
      )
    }
    NodeConfigurationEngine.allSchemas().forEach { schema ->
      assertFalse(
        "Legacy schema displayName '${schema.displayName}' must not remain",
        schema.displayName.trim().lowercase() in forbiddenLegacyNames,
      )
    }
    NodeCategoryCatalog.items.forEach { item ->
      assertFalse(
        "Legacy catalog item name '${item.name}' must not remain",
        item.name.trim().lowercase() in forbiddenLegacyNames,
      )
    }
    assertEquals("AI Model", WorkflowNodeType.AI_MODEL.label)
    assertEquals("AI Agent", WorkflowNodeType.AI_AGENT.label)
    assertEquals("Memory", WorkflowNodeType.MEMORY.label)
    assertEquals("Custom Code", WorkflowNodeType.CUSTOM_CODE.label)

    // SubAgentConfig description JSON serialization + backward compatibility
    val sub =
      SubAgentConfig(
        id = "sub_billing",
        name = "Billing Specialist",
        description = "Handles refund checks and invoice verification.",
        role = "Finance",
        modelRole = AiModelRole.FAST,
      )
    val parsed = SubAgentConfig.fromJson(sub.toJson())!!
    assertEquals("Billing Specialist", parsed.name)
    assertEquals("Handles refund checks and invoice verification.", parsed.description)
    assertEquals(AiModelRole.FAST, parsed.modelRole)

    val legacyJson = JSONObject().put("id", "sub_old").put("name", "Legacy Agent")
    val legacyParsed = SubAgentConfig.fromJson(legacyJson)!!
    assertEquals("", legacyParsed.description)
  }

  @Test
  fun topOverscrollCollapseConnectionRespects3StepScrollAndIgnoresFling() {
    val scrollState = ScrollState(initial = 100)
    var collapseCalls = 0
    val conn =
      TopOverscrollCollapseConnection(
        scrollState = scrollState,
        thresholdPx = 100f,
        isExpanded = { true },
        onCollapse = { collapseCalls++ },
      )

    // Step 1: Scrolling up (moving toward bottom items, available.y < 0) keeps section open
    conn.onPreScroll(Offset(0f, -80f), NestedScrollSource.UserInput)
    conn.onPostScroll(consumed = Offset(0f, -80f), available = Offset.Zero, source = NestedScrollSource.UserInput)
    assertEquals(0, collapseCalls)

    // Step 2: Scrolling back down while scrollState.value > 0 keeps section open
    conn.onPostScroll(consumed = Offset(0f, 120f), available = Offset.Zero, source = NestedScrollSource.UserInput)
    assertEquals(0, collapseCalls)

    // Reached value == 0 on this exact frame (consumed.y > 0) -> must NOT collapse!
    val atZeroState = ScrollState(initial = 0)
    val zeroConn =
      TopOverscrollCollapseConnection(
        scrollState = atZeroState,
        thresholdPx = 100f,
        isExpanded = { true },
        onCollapse = { collapseCalls++ },
      )
    zeroConn.onPostScroll(consumed = Offset(0f, 40f), available = Offset(0f, 200f), source = NestedScrollSource.UserInput)
    assertEquals("Hitting top boundary must never immediately close", 0, collapseCalls)

    // Momentum fling (SideEffect) at value == 0 must NEVER collapse
    zeroConn.onPostScroll(consumed = Offset.Zero, available = Offset(0f, 250f), source = NestedScrollSource.SideEffect)
    assertEquals("Fling at top must never close section", 0, collapseCalls)

    // Small downward drag below threshold (< 100px) must NOT collapse
    zeroConn.onPostScroll(consumed = Offset.Zero, available = Offset(0f, 60f), source = NestedScrollSource.UserInput)
    assertEquals(0, collapseCalls)

    // Step 3: Continued UserInput downward drag past threshold at top boundary closes section once
    zeroConn.onPostScroll(consumed = Offset.Zero, available = Offset(0f, 50f), source = NestedScrollSource.UserInput)
    assertEquals(1, collapseCalls)
  }

  @Test
  fun universalExpandableSectionScrollsAndCollapsesOnlyOnTopOverscrollDrag() {
    composeRule.setContent {
      LWflowTheme {
        var expanded1 by remember { mutableStateOf(true) }
        var expanded2 by remember { mutableStateOf(true) }
        Column(modifier = Modifier_fillWidthPadding()) {
          UniversalExpandableSectionCard(
            sectionNumber = 1,
            title = "Long Scrollable Section",
            expanded = expanded1,
            onToggle = { expanded1 = !expanded1 },
            scrollMaxHeight = 200.dp,
            collapseThreshold = 48.dp,
            toggleTestTag = "test_sec_1",
          ) {
            repeat(18) { idx ->
              Text(
                text = "Section 1 Item $idx",
                modifier = androidx.compose.ui.Modifier.padding(vertical = 8.dp),
              )
            }
          }
          UniversalExpandableSectionCard(
            sectionNumber = 2,
            title = "Sibling Section",
            expanded = expanded2,
            onToggle = { expanded2 = !expanded2 },
            toggleTestTag = "test_sec_2",
          ) {
            Text("Sibling Section Body")
          }
        }
      }
    }

    // Scroll up inside Section 1 -> reveals last item, both sections stay open
    composeRule.onNodeWithTag("test_sec_1_scroll_content").performTouchInput {
      swipeUp()
      swipeUp()
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithText("Section 1 Item 17").assertIsDisplayed()
    composeRule.onNodeWithText("Sibling Section Body").assertIsDisplayed()

    // Scroll back down to top -> returns to Item 0 while keeping Section 1 open
    composeRule.onNodeWithTag("test_sec_1_scroll_content").performTouchInput {
      swipeDown(startY = top + height * 0.25f, endY = top + height * 0.65f, durationMillis = 250L)
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithText("Section 1 Item 0").assertIsDisplayed()

    // Now at top boundary (value == 0), continue dragging downward -> collapses ONLY Section 1
    composeRule.onNodeWithTag("test_sec_1_scroll_content").performTouchInput {
      swipeDown(startY = top + 10f, endY = bottom - 10f, durationMillis = 300L)
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithText("Section 1 Item 0").assertDoesNotExist()
    // Sibling Section 2 stays open!
    composeRule.onNodeWithText("Sibling Section Body").assertIsDisplayed()
  }

  @Test
  fun aiAgentSubAgentDescriptionPreferredRoleAndAiEnhanceErrorNoticeWorkCleanly() {
    val sub =
      SubAgentConfig(
        id = "sub_1",
        name = "Triage Specialist",
        description = "Classifies customer support tickets by severity.",
        role = "Triage",
      )
    val agentNode =
      WorkflowNode(
        id = "ag_sub",
        type = WorkflowNodeType.AI_AGENT,
        label = "AI Agent",
        configJson = JSONObject().put("subAgents", SubAgentConfig.toJsonArray(listOf(sub))).toString(),
      )
    val sampleModel =
      AiModelConfig(
        id = "cfg_1",
        mode = AiConnectionMode.DIRECT_API,
        providerId = "openai",
        modelName = "gpt-4o-mini",
        displayName = "GPT-4o Mini",
        resolvedProviderName = "OpenAI",
        resolvedProtocol = AiProtocol.OPENAI_COMPATIBLE,
        status = AiModelConnectionStatus.CONNECTED,
      )

    composeRule.setContent {
      LWflowTheme {
        NodeInspectorSheet(
          node = agentNode,
          allNodes = listOf(agentNode),
          connections = emptyList(),
          aiModels = listOf(sampleModel),
          onDismiss = {},
          onSaveNode = {},
          onDeleteNode = {},
          onAddConnection = { _, _, _ -> },
          onRemoveConnection = {},
          onSuggestNodeField = { _, fieldName, cur, onDone ->
            onDone(
              AiWorkflowGenerator.AiFieldSuggestion(
                fieldName = fieldName,
                suggestedValue = cur,
                rationale = "No connected AI model found. Connect a model under Model Connection or AI Models first.",
                isAiGenerated = false,
                sourceNote = "AI Prompt Enhance unavailable",
              )
            )
          },
        )
      }
    }

    // Expand Main Agent Model, Tool & Memory -> verify Preferred Routing Role row
    composeRule.onNodeWithTag("agent_section_toggle_3").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("agent_main_preferred_role_row").performScrollTo().assertIsDisplayed()

    // Expand Sub-Agent Agent Instructions -> verify Agent Description field & AI Prompt Enhance error handling
    composeRule.onNodeWithText("Agent Instructions").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sub_agent_description_input").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("ai_suggest_sub_sub_1_description_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("ai_field_preview_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("AI Prompt Enhance Unavailable").assertIsDisplayed()
    composeRule.onNodeWithTag("ai_field_accept_button").assertDoesNotExist()
    composeRule.onNodeWithTag("ai_field_reject_button").performScrollTo().performClick()
    composeRule.waitForIdle()

    // Expand Sub-Agent Model Connection -> verify Inherit Main + Model + Preferred Role rows
    composeRule.onNodeWithTag("sub_agent_section_toggle_3").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sub_agent_model_row").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("sub_agent_model_inherit").assertIsDisplayed()
    composeRule.onNodeWithTag("sub_agent_preferred_role_row").performScrollTo().assertIsDisplayed()
  }

  private fun Modifier_fillWidthPadding() =
    androidx.compose.ui.Modifier.fillMaxWidth().padding(12.dp)
}
