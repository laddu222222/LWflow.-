package com.example

import android.content.Context
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppFontChoice
import com.example.domain.engine.AiWorkflowGenerator
import com.example.domain.model.WorkflowExecution
import com.example.ui.LwflowRoutes
import com.example.ui.components.FloatingGlassBottomBar
import com.example.ui.primaryTabs
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LWflowTheme
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TimesNewRomanFontFamily
import com.example.ui.theme.buildLwflowShapes
import com.example.ui.theme.buildLwflowTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("LWflow", appName)
  }

  @Test
  fun `global typography applies distinct FontFamily per AppFontChoice`() {
    val expected =
      mapOf(
        AppFontChoice.TIMES_NEW_ROMAN to TimesNewRomanFontFamily,
        AppFontChoice.INTER to InterFontFamily,
        AppFontChoice.PLUS_JAKARTA_SANS to PlusJakartaSansFontFamily,
        AppFontChoice.SPACE_GROTESK to SpaceGroteskFontFamily,
        AppFontChoice.JETBRAINS_MONO to JetBrainsMonoFontFamily,
        AppFontChoice.SYSTEM_DEFAULT to FontFamily.SansSerif,
      )
    assertEquals(AppFontChoice.entries.size, expected.values.toSet().size)
    AppFontChoice.entries.forEach { choice ->
      val expectedFamily = expected.getValue(choice)
      val typography = buildLwflowTypography(choice)
      assertEquals(expectedFamily, typography.displayLarge.fontFamily)
      assertEquals(expectedFamily, typography.displayMedium.fontFamily)
      assertEquals(expectedFamily, typography.displaySmall.fontFamily)
      assertEquals(expectedFamily, typography.headlineLarge.fontFamily)
      assertEquals(expectedFamily, typography.headlineMedium.fontFamily)
      assertEquals(expectedFamily, typography.headlineSmall.fontFamily)
      assertEquals(expectedFamily, typography.titleLarge.fontFamily)
      assertEquals(expectedFamily, typography.titleMedium.fontFamily)
      assertEquals(expectedFamily, typography.titleSmall.fontFamily)
      assertEquals(expectedFamily, typography.bodyLarge.fontFamily)
      assertEquals(expectedFamily, typography.bodyMedium.fontFamily)
      assertEquals(expectedFamily, typography.bodySmall.fontFamily)
      assertEquals(expectedFamily, typography.labelLarge.fontFamily)
      assertEquals(expectedFamily, typography.labelMedium.fontFamily)
      assertEquals(expectedFamily, typography.labelSmall.fontFamily)
    }
    assertNotEquals(buildLwflowShapes(8).large, buildLwflowShapes(24).large)
  }

  @Test
  fun `bottom navigation renders centered icons only without text labels`() {
    var selectedRoute = LwflowRoutes.HOME
    composeRule.setContent {
      LWflowTheme(darkTheme = true) {
        FloatingGlassBottomBar(
          tabs = primaryTabs,
          currentRoute = selectedRoute,
          onSelectTab = { selectedRoute = it },
        )
      }
    }

    primaryTabs.forEach { tab ->
      composeRule.onNodeWithTag("nav_tab_${tab.route}").assertIsDisplayed()
      composeRule.onNodeWithContentDescription(tab.contentDescription).assertIsDisplayed()
      composeRule.onNodeWithText(tab.label).assertDoesNotExist()
    }

    composeRule.onNodeWithTag("nav_tab_${LwflowRoutes.CHROME}").performClick()
    assertEquals(LwflowRoutes.CHROME, selectedRoute)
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
