package com.example

import com.example.domain.engine.PluginCapabilityRegistry
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.PluginReadinessStatus
import com.example.ui.components.PluginMentionData
import com.example.ui.components.PluginMentionParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PluginMentionSystemPureJvmTest {

  @Test
  fun testTriggerDetectionAtStartAndWhitespace() {
    // 1. Trigger at start of input
    val trigger1 = PluginMentionParser.detectTrigger("@", 1)
    assertNotNull(trigger1)
    assertEquals("", trigger1?.query)
    assertEquals(0, trigger1?.atIndex)

    // 2. Trigger with query
    val trigger2 = PluginMentionParser.detectTrigger("Hello @gma", 10)
    assertNotNull(trigger2)
    assertEquals("gma", trigger2?.query)
    assertEquals(6, trigger2?.atIndex)

    // 3. Trigger preceded by newline
    val trigger3 = PluginMentionParser.detectTrigger("First line\n@sla", 15)
    assertNotNull(trigger3)
    assertEquals("sla", trigger3?.query)
    assertEquals(11, trigger3?.atIndex)
  }

  @Test
  fun testTriggerDetectionIgnoresEmailAddresses() {
    // Should NOT trigger inside email addresses
    val emailText = "contact support@example.com for help"
    val cursorInsideEmail = 16 // Right after support@
    val trigger = PluginMentionParser.detectTrigger(emailText, cursorInsideEmail)
    assertNull("Cursor inside an email address must not trigger @ plugin mention", trigger)

    val triggerAtEnd = PluginMentionParser.detectTrigger("alice@domain.org", 16)
    assertNull("End of email address must not trigger mention", triggerAtEnd)
  }

  @Test
  fun testMentionTokenFormatting() {
    val tokenPlugin = PluginMentionParser.formatMentionToken("Google Workspace")
    assertEquals("@GoogleWorkspace", tokenPlugin)

    val tokenAction = PluginMentionParser.formatMentionToken("Gmail", "Send Email")
    assertEquals("@Gmail:SendEmail", tokenAction)
  }

  @Test
  fun testMentionReplacementInText() {
    val original = "Send summary to @sl and finish"
    val trigger = PluginMentionParser.detectTrigger(original, 19)
    assertNotNull(trigger)

    val (newText, newPos) = PluginMentionParser.applyMentionReplacement(original, trigger!!, "@Slack:SendChannelMessage")
    assertEquals("Send summary to @Slack:SendChannelMessage and finish", newText)
    assertEquals("Send summary to @Slack:SendChannelMessage ".length, newPos)
  }

  @Test
  fun testMentionResolutionAgainstRegistry() {
    val installed = setOf("gmail", "slack")
    val accounts = listOf(
      ConnectedAccount(
        id = "acc_gmail_01",
        connectionId = "acc_gmail_01",
        workspaceId = "ws_test",
        integrationId = "gmail",
        integrationName = "Gmail",
        accountLabel = "Work Gmail",
        status = com.example.domain.model.ConnectionStatus.CONNECTED.wireValue,
        scopes = listOf("gmail.send", "gmail.readonly"),
      ),
    )

    // Gmail is installed and connected -> READY
    val gmailMention = PluginMentionParser.resolveMentionData("gmail", null, installed, accounts)
    assertNotNull(gmailMention)
    assertEquals("Gmail", gmailMention?.pluginName)
    assertEquals(PluginReadinessStatus.READY, gmailMention?.connectionStatus)
    assertTrue(gmailMention?.isConnected == true)
    assertTrue(gmailMention?.isInstalled == true)

    // Slack is installed but NOT connected -> INSTALLED_DISCONNECTED
    val slackMention = PluginMentionParser.resolveMentionData("slack", null, installed, accounts)
    assertNotNull(slackMention)
    assertEquals("Slack", slackMention?.pluginName)
    assertEquals(PluginReadinessStatus.INSTALLED_DISCONNECTED, slackMention?.connectionStatus)
    assertFalse(slackMention?.isConnected == true)
    assertTrue(slackMention?.isInstalled == true)

    // GitHub is NOT installed -> NOT_INSTALLED
    val githubMention = PluginMentionParser.resolveMentionData("github", null, installed, accounts)
    assertNotNull(githubMention)
    assertEquals(PluginReadinessStatus.NOT_INSTALLED, githubMention?.connectionStatus)
    assertFalse(githubMention?.isInstalled == true)
  }

  @Test
  fun testMentionActionResolutionAndApprovalFlag() {
    val installed = setOf("gmail")
    val accounts = listOf(
      ConnectedAccount(
        id = "acc_gmail_01",
        connectionId = "acc_gmail_01",
        workspaceId = "ws_test",
        integrationId = "gmail",
        integrationName = "Gmail",
        accountLabel = "Ops Gmail",
        status = com.example.domain.model.ConnectionStatus.CONNECTED.wireValue,
        scopes = listOf("gmail.send", "gmail.readonly"),
      ),
    )

    // Action 1: Send Email -> requires approval
    val sendEmailSpec = PluginCapabilityRegistry.resolveAction("gmail", "Send Email")
    assertNotNull(sendEmailSpec)

    val mention = PluginMentionParser.resolveMentionData("gmail", sendEmailSpec?.actionId, installed, accounts)
    assertNotNull(mention)
    assertEquals("Send Email", mention?.actionName)
    assertTrue("Write action like Send Email must require explicit approval", mention?.requiresApproval == true)
    assertFalse("Send Email is not read only", mention?.isReadOnly == true)
    assertTrue(mention?.inputSchema?.any { it.key == "to" } == true)
  }

  @Test
  fun testCapabilityRegistryDetectsMentionsInPrompt() {
    val promptWithMentions = "Automate workflow with @Gmail:ReadInbox and forward to @Slack:SendChannelMessage"
    val detected = PluginCapabilityRegistry.detectPluginsFromPrompt(promptWithMentions)
    assertEquals(2, detected.size)
    assertEquals("gmail", detected[0].id)
    assertEquals("slack", detected[1].id)
  }

  @Test
  fun testPlannerResolvesExplicitActionMention() {
    val prompt = "Workflow: @Gmail:ReadInbox then summarize"
    val analysis = PluginCapabilityRegistry.analyzeRequest(
      userGoal = prompt,
      installedPluginIds = setOf("gmail"),
      connectedAccounts = emptyList(),
    )
    assertTrue(analysis.isAutomationRequest)
    assertTrue(analysis.isSupported)
    assertEquals(1, analysis.plannedSteps.size)
    val step = analysis.plannedSteps[0]
    assertEquals("gmail", step.plugin.id)
    assertTrue(
      "Planned step must pick Read Inbox when explicitly mentioned",
      step.action.actionName.contains("Read", ignoreCase = true),
    )
  }
}
