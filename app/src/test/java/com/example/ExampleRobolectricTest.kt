package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.engine.AiWorkflowGenerator
import com.example.domain.model.WorkflowExecution
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("LWflow", appName)
  }

  @Test
  fun `parse AiWorkflowGenerator structured JSON schemas cleanly`() {
    val enhanceJson =
      """
      {
        "structuredPrompt": "Monitor Gmail inbox and summarize urgent threads with Gemini before posting to Slack.",
        "triggerSummary": "Gmail on new email",
        "actionsSummary": "Summarize -> Post Slack",
        "assumptions": ["Gmail OAuth connected"],
        "clarificationQuestion": null
      }
      """.trimIndent()
    val enhanced = AiWorkflowGenerator.parseEnhancedPromptJson("Summarize Gmail to Slack", enhanceJson, "gemini-3.8-flash")
    assertTrue(enhanced.isAiGenerated)
    assertTrue(enhanced.structuredPrompt.contains("Gmail"))
    assertEquals(1, enhanced.assumptions.size)

    val workflowJson =
      """
      {
        "title": "Gmail Triage",
        "description": "Auto-summarize incoming emails.",
        "requiredAppIds": ["gmail", "slack"],
        "steps": [
          {"id": "n1", "label": "Inbox Trigger", "nodeType": "trigger_app_event", "integrationId": "gmail", "configSummary": "New mail"},
          {"id": "n2", "label": "Gemini Summary", "nodeType": "ai_model", "integrationId": "gemini", "configSummary": "Summarize"},
          {"id": "n3", "label": "Slack Alert", "nodeType": "action_app", "integrationId": "slack", "configSummary": "Post"}
        ],
        "testPlan": ["Run sandbox test preview"]
      }
      """.trimIndent()
    val proposal = AiWorkflowGenerator.parseWorkflowProposalJson("Triage email", "gemini-3.8-flash", workflowJson, emptyList())
    assertEquals("Gmail Triage", proposal.title)
    assertEquals(3, proposal.nodes.size)
    assertEquals(2, proposal.connections.size)
    assertTrue(proposal.validation.passed)

    val diagJson =
      """
      {
        "errorCategory": "Authentication Error",
        "plainLanguageSummary": "Slack token expired.",
        "likelyRootCause": "HTTP 401 unauthorized",
        "recommendedFix": "Re-authorize Slack in Credentials Vault",
        "proposedNodePatchSummary": "Add Error Handler node",
        "requiresUserReauth": true,
        "safeToRetry": false
      }
      """.trimIndent()
    val diag = AiWorkflowGenerator.parseErrorDiagnosisJson(
      WorkflowExecution(executionId = "exec_1", workflowId = "wf_1", workflowName = "Gmail Triage"),
      diagJson,
    )
    assertEquals("Authentication Error", diag.errorCategory)
    assertTrue(diag.requiresUserReauth)
    assertTrue(diag.isAiGenerated)
  }
}
