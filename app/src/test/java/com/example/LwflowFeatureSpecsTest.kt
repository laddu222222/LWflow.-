package com.example

import com.example.domain.engine.ApprovalCheckOutcome
import com.example.domain.engine.WorkflowEngine
import com.example.domain.model.AiConnectionMode
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiModelConnectionStatus
import com.example.domain.model.AiUsageStats
import com.example.domain.model.ApprovalMode
import com.example.domain.model.ApprovalPolicyConfig
import com.example.domain.model.ChromeBookmarkItem
import com.example.domain.model.NodeCategoryCatalog
import com.example.domain.model.NodeImplementationStatus
import com.example.domain.model.WorkflowConnection
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LwflowFeatureSpecsTest {

  @Test
  fun nodeCategoryCatalog_coversAll40CategoriesWithRunnableAndPlannedBadges() {
    assertEquals(40, NodeCategoryCatalog.categories.size)
    val coveredNumbers = NodeCategoryCatalog.items.map { it.categoryNumber }.toSet()
    assertEquals((1..40).toSet(), coveredNumbers)
    assertTrue(NodeCategoryCatalog.items.any { it.status == NodeImplementationStatus.IMPLEMENTED })
    assertTrue(NodeCategoryCatalog.items.any { it.status == NodeImplementationStatus.PLANNED })
  }

  @Test
  fun approvalPolicy_evaluatesHumanAutoAndConditionalCorrectly() {
    val mutatingHttpNode =
      WorkflowNode(
        id = "n_http_post",
        type = WorkflowNodeType.ACTION_HTTP,
        label = "POST Invoice",
        configSummary = "POST",
        endpointOrExpression = "https://httpbin.org/post",
        payloadTemplate = "{\"method\":\"POST\",\"amount\":100}",
      )
    val readOnlyTrigger =
      WorkflowNode(
        id = "n_manual",
        type = WorkflowNodeType.TRIGGER_MANUAL,
        label = "Manual Trigger",
      )

    // HUMAN always requires manual approval for side-effect actions
    val humanPolicy = ApprovalPolicyConfig(mode = ApprovalMode.HUMAN, pauseOnMutations = true)
    assertTrue(WorkflowEngine.evaluateApprovalDecision(mutatingHttpNode, humanPolicy) is ApprovalCheckOutcome.RequiresHumanApproval)
    assertTrue(WorkflowEngine.evaluateApprovalDecision(readOnlyTrigger, humanPolicy) is ApprovalCheckOutcome.AutoApproved)

    // AUTO approves trusted HTTPS HTTP nodes while escalating non-HTTP app/agent mutations when trusted only applies to HTTPS
    val autoPolicy = ApprovalPolicyConfig(mode = ApprovalMode.AUTO, autoApproveTrustedHttps = true)
    assertTrue(WorkflowEngine.evaluateApprovalDecision(mutatingHttpNode, autoPolicy) is ApprovalCheckOutcome.AutoApproved)

    val appMutationNode =
      WorkflowNode(
        id = "n_slack_post",
        type = WorkflowNodeType.ACTION_APP,
        label = "Delete Records in CRM",
        integrationId = "crm",
      )
    assertTrue(WorkflowEngine.evaluateApprovalDecision(appMutationNode, autoPolicy) is ApprovalCheckOutcome.RequiresHumanApproval)

    // CONDITIONAL evaluates boolean condition expressions against node metadata/runtime values
    val getHttpNode = mutatingHttpNode.copy(id = "n_http_get", configSummary = "GET", payloadTemplate = "{\"q\":1}")
    val conditionalRiskLow =
      ApprovalPolicyConfig(mode = ApprovalMode.CONDITIONAL, conditionalExpression = "risk == low")
    assertTrue(WorkflowEngine.evaluateApprovalDecision(getHttpNode, conditionalRiskLow) is ApprovalCheckOutcome.AutoApproved)
    assertTrue(WorkflowEngine.evaluateApprovalDecision(mutatingHttpNode, conditionalRiskLow) is ApprovalCheckOutcome.RequiresHumanApproval)
  }

  @Test
  fun autoLayoutNodes_placesGraphWithoutOverlappingCoordinates() {
    val nodes =
      listOf(
        WorkflowNode("a", WorkflowNodeType.TRIGGER_MANUAL, "Trigger", posX = 50f, posY = 50f),
        WorkflowNode("b", WorkflowNodeType.ACTION_HTTP, "HTTP", posX = 50f, posY = 50f),
        WorkflowNode("c", WorkflowNodeType.AI_MODEL, "AI", posX = 50f, posY = 50f),
      )
    val edges =
      listOf(
        WorkflowConnection("e1", "a", "b"),
        WorkflowConnection("e2", "b", "c"),
      )

    val laidOut = WorkflowEngine.autoLayoutNodes(nodes, edges)
    assertEquals(3, laidOut.size)
    assertNotEquals(laidOut[0].posX, laidOut[1].posX)
    assertNotEquals(laidOut[1].posX, laidOut[2].posX)
  }

  @Test
  fun aiModelsAndChromeBookmarks_roundTripCleanly() {
    val models =
      listOf(
        AiModelConfig(
          mode = AiConnectionMode.CUSTOM,
          modelName = "gpt-4o-mini",
          baseUrl = "https://api.openai.com/v1",
          status = AiModelConnectionStatus.CONNECTED,
          hasKey = true,
        ),
        AiModelConfig(
          mode = AiConnectionMode.DIRECT_API,
          modelName = "claude-3-5-sonnet-latest",
          status = AiModelConnectionStatus.CONNECTED,
          hasKey = true,
        ),
      )
    val rawModels = AiModelConfig.serializeList(models)
    val parsedModels = AiModelConfig.parseList(rawModels)
    assertEquals(models.size, parsedModels.size)
    assertEquals("gpt-4o-mini", parsedModels[0].modelName)

    val stats = AiUsageStats().record("gpt-4o-mini", "AI Chat", succeeded = true, latencyMs = 240L)
    val parsedStats = AiUsageStats.fromJsonString(stats.toJsonString())
    assertEquals(1, parsedStats.totalRequests)
    assertEquals(240L, parsedStats.averageLatencyMs)

    val bookmarks = ChromeBookmarkItem.defaults()
    val roundTrip = ChromeBookmarkItem.parseList(ChromeBookmarkItem.serializeList(bookmarks))
    assertEquals(bookmarks.size, roundTrip.size)
  }
}
