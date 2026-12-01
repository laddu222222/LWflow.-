package com.example

import com.example.data.catalog.IntegrationCatalog
import com.example.data.security.AndroidKeystoreVault
import com.example.domain.engine.WorkflowEngine
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.IntegrationCategory
import com.example.domain.model.McpServerConnection
import com.example.domain.model.WorkflowConnection
import com.example.domain.model.WorkflowDocument
import com.example.domain.model.WorkflowExecution
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LwflowAutomationEngineTest {

  @Test
  fun validateWorkflow_requiresTriggerAndRejectsCycles() {
    val noTriggerResult =
      WorkflowEngine.validateWorkflow(
        nodes = listOf(WorkflowNode("n1", WorkflowNodeType.ACTION_HTTP, "HTTP Step", endpointOrExpression = "https://httpbin.org/json")),
        connections = emptyList(),
      )
    assertFalse(noTriggerResult.passed)

    val trigger = WorkflowNode("t1", WorkflowNodeType.TRIGGER_MANUAL, "Manual Trigger")
    val http = WorkflowNode("h1", WorkflowNodeType.ACTION_HTTP, "Fetch", endpointOrExpression = "https://httpbin.org/json")
    val cycleEdges =
      listOf(
        WorkflowConnection("e1", "t1", "h1"),
        WorkflowConnection("e2", "h1", "t1"),
      )
    val cyclicResult = WorkflowEngine.validateWorkflow(listOf(trigger, http), cycleEdges)
    assertFalse(cyclicResult.passed)
  }

  @Test
  fun validateWorkflow_blocksInsecureHttpAction() {
    val trigger = WorkflowNode("t1", WorkflowNodeType.TRIGGER_MANUAL, "Trigger")
    val insecureHttp = WorkflowNode("h1", WorkflowNodeType.ACTION_HTTP, "Plain HTTP", endpointOrExpression = "http://example.com/hook")
    val result =
      WorkflowEngine.validateWorkflow(
        nodes = listOf(trigger, insecureHttp),
        connections = listOf(WorkflowConnection("e1", "t1", "h1")),
      )
    assertFalse(result.passed)
  }

  @Test
  fun topologicalOrder_ordersUpstreamBeforeDownstream() {
    val n1 = WorkflowNode("t1", WorkflowNodeType.TRIGGER_WEBHOOK, "Webhook")
    val n2 = WorkflowNode("a1", WorkflowNodeType.AI_MODEL, "Gemini Classify", configSummary = "Classify")
    val n3 = WorkflowNode("h1", WorkflowNodeType.ACTION_HTTP, "Slack Post", endpointOrExpression = "https://httpbin.org/post")
    val ordered =
      WorkflowEngine.topologicalOrder(
        nodes = listOf(n3, n2, n1),
        connections = listOf(WorkflowConnection("e1", "t1", "a1"), WorkflowConnection("e2", "a1", "h1")),
      )
    assertEquals(listOf("t1", "a1", "h1"), ordered.map { it.id })
  }

  @Test
  fun resolveExpressions_substitutesJsonTokens() {
    val resolved =
      WorkflowEngine.resolveExpressions(
        "https://api.example.com/items/{{ \$json.itemId }}?wf={{\$json.workflowId}}&extra={{  \$json.extra  }}",
        mapOf("itemId" to "42", "workflowId" to "wf_9", "extra" to "ok"),
      )
    assertEquals("https://api.example.com/items/42?wf=wf_9&extra=ok", resolved)
  }

  @Test
  fun evaluateCondition_evaluatesEqualityAndContains() {
    val values = mapOf("n2" to "HTTP 200: ok")
    assertTrue(WorkflowEngine.evaluateCondition("{{ \$json.n2 }} contains 200", values))
    assertFalse(WorkflowEngine.evaluateCondition("{{ \$json.n2 }} contains 500", values))
    assertTrue(WorkflowEngine.evaluateCondition("prod == prod", values))
    assertFalse(WorkflowEngine.evaluateCondition("prod == staging", values))
  }

  @Test
  fun computeMetrics_aggregatesActiveWorkflowsAndExecutions() {
    val nowMs = System.currentTimeMillis()
    val nowTs = Timestamp(nowMs / 1000L, 0)
    val workflows =
      listOf(
        WorkflowDocument(workflowId = "w1", status = "active"),
        WorkflowDocument(workflowId = "w2", status = "draft"),
      )
    val executions =
      listOf(
        WorkflowExecution(executionId = "e1", status = "succeeded", startedAt = nowTs),
        WorkflowExecution(executionId = "e2", status = "failed", startedAt = nowTs),
      )
    val connections = listOf(ConnectedAccount(connectionId = "c1", status = "connected"))
    val mcpServers = listOf(McpServerConnection(serverId = "m1"))

    val metrics = WorkflowEngine.computeMetrics(workflows, executions, connections, mcpServers, nowMs)
    assertEquals(2, metrics.totalWorkflows)
    assertEquals(1, metrics.activeWorkflows)
    assertEquals(2, metrics.executionsToday)
    assertEquals(1, metrics.succeededExecutions)
    assertEquals(1, metrics.failedExecutions)
    assertEquals(1, metrics.connectedApps)
    assertEquals(1, metrics.mcpServersCount)
  }

  @Test
  fun integrationCatalog_coversAll30CategoriesAndFiltersCorrectly() {
    assertEquals(30, IntegrationCatalog.categories.size)
    val social = IntegrationCatalog.filter("", IntegrationCategory.SOCIAL_MEDIA)
    assertTrue(social.any { it.id == "discord" })
    assertTrue(social.any { it.id == "youtube" })
    val slackSearch = IntegrationCatalog.filter("slack", null)
    assertTrue(slackSearch.any { it.id == "slack" })
    assertTrue(slackSearch.all { it.name.contains("slack", ignoreCase = true) || it.summary.contains("slack", ignoreCase = true) })
  }

  @Test
  fun secretMaskingAndRedaction_hidesRawCredentials() {
    assertEquals("••••6789", AndroidKeystoreVault.maskSecret("sk-live-123456789"))
    assertEquals("••••", AndroidKeystoreVault.maskSecret("abc"))
    val redacted =
      AndroidKeystoreVault.redactSecrets(
        text = "Authorization: Bearer super_secret_token_999 and api_key=abc123456",
        knownSecrets = listOf("super_secret_token_999"),
      )
    assertFalse(redacted.contains("super_secret_token_999"))
    assertFalse(redacted.contains("abc123456"))
    assertTrue(redacted.contains("[REDACTED]"))
  }

  @Test
  fun aiWorkflowGenerator_enhancesPromptWithStructuredSpecification() {
    val prompt = "Whenever a new email arrives, summarize it using AI and send the summary to Telegram."
    val result = com.example.domain.engine.AiWorkflowGenerator.enhancePrompt(prompt)
    assertTrue(result.structuredPrompt.contains("Gmail", ignoreCase = true))
    assertTrue(result.structuredPrompt.contains("Telegram", ignoreCase = true))
    assertTrue(result.structuredPrompt.contains("summary", ignoreCase = true))
    assertTrue(result.assumptions.isNotEmpty())
    assertEquals(prompt, result.originalPrompt)
  }

  @Test
  fun aiWorkflowGenerator_generatesValidEndToEndProposal() {
    val prompt = "Whenever a new email arrives, summarize it using AI and send the summary to Telegram."
    val proposal =
      com.example.domain.engine.AiWorkflowGenerator.generateWorkflowProposal(
        prompt = prompt,
        modelUsed = "Gemini 3.8 Flash",
        connectedAccounts = emptyList(),
      )
    assertEquals("Gmail to Telegram AI Summarizer", proposal.title)
    assertEquals(4, proposal.nodes.size)
    assertEquals(3, proposal.connections.size)
    assertTrue(proposal.requiredAppIds.contains("gmail"))
    assertTrue(proposal.requiredAppIds.contains("telegram"))
    assertTrue(proposal.validation.passed)
  }

  @Test
  fun navigationDrawer_hasSixCategoriesWithoutPrimaryTabDuplicates() {
    val tree = com.example.ui.components.getThreeLevelDrawerMenuTree()
    assertEquals(6, tree.size)
    assertEquals(6, tree.map { it.id }.distinct().size)
    val primaryIds = setOf("home", "workflows", "ai_hub", "chrome", "integrations")
    assertTrue(tree.none { it.id in primaryIds })
    // Every category holds expandable sections; every section holds navigable leaf items.
    tree.forEach { category ->
      assertTrue(category.children.isNotEmpty())
      category.children.forEach { section ->
        assertTrue(section.children.isNotEmpty())
        section.children.forEach { leaf ->
          assertTrue(leaf.children.isEmpty())
          assertTrue(leaf.route.isNotBlank())
        }
      }
    }
  }

  @Test
  fun themeCatalog_contains50UniqueNamedPresets() {
    val presets = com.example.ui.theme.LwflowThemeCatalog.presets
    assertEquals(50, presets.size)
    assertEquals(50, presets.map { it.id }.distinct().size)
    assertEquals("Signature LWflow", com.example.ui.theme.LwflowThemeCatalog.findById("unknown_id").name)
  }
}

