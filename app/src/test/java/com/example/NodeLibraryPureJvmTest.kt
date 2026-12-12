package com.example

import androidx.compose.foundation.ScrollState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import com.example.domain.engine.AiWorkflowGenerator
import com.example.domain.engine.IntegrationNodeSchemaRegistry
import com.example.domain.engine.NodeConfigurationEngine
import com.example.domain.model.AiModelRole
import com.example.domain.model.NodeCategoryCatalog
import com.example.domain.model.NodeParameterType
import com.example.domain.model.SubAgentConfig
import com.example.domain.model.WorkflowConnection
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import com.example.ui.screens.TopOverscrollCollapseConnection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NodeLibraryPureJvmTest {

  @Test
  fun beginnerFriendlyNodeNamesAndSubAgentDescriptionRoundTripWork() {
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

    assertEquals(52, NodeCategoryCatalog.items.size)
    assertEquals("AI Model", WorkflowNodeType.AI_MODEL.label)
    assertEquals("AI Agent", WorkflowNodeType.AI_AGENT.label)
    assertEquals("Memory", WorkflowNodeType.MEMORY.label)
    assertEquals("Custom Code", WorkflowNodeType.CUSTOM_CODE.label)
    assertEquals("Schedule Trigger", WorkflowNodeType.TRIGGER_SCHEDULE.label)
    assertEquals("Transform JSON", WorkflowNodeType.DATA_TRANSFORM.label)

    val sub =
      SubAgentConfig(
        id = "sub_billing",
        name = "Billing Specialist",
        description = "Handles refund checks and invoice verification.",
        role = "Finance",
        modelRole = AiModelRole.FAST,
      )
    assertEquals("Billing Specialist", sub.name)
    assertEquals("Handles refund checks and invoice verification.", sub.description)
    assertEquals(AiModelRole.FAST, sub.modelRole)

    val defaultSub = SubAgentConfig(id = "sub_default", name = "Default Agent")
    assertEquals("", defaultSub.description)
    assertTrue(NodeCategoryCatalog.items.any { it.name == "AI Model" })
    assertTrue(NodeCategoryCatalog.items.any { it.name == "AI Agent" })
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

    // Frame hitting value == 0 (consumed.y > 0) must NEVER immediately close the section
    val atZeroState = ScrollState(initial = 0)
    val zeroConn =
      TopOverscrollCollapseConnection(
        scrollState = atZeroState,
        thresholdPx = 100f,
        isExpanded = { true },
        onCollapse = { collapseCalls++ },
      )
    zeroConn.onPostScroll(consumed = Offset(0f, 40f), available = Offset(0f, 200f), source = NestedScrollSource.UserInput)
    assertEquals(0, collapseCalls)

    // Momentum fling (SideEffect) at value == 0 must NEVER close the section
    zeroConn.onPostScroll(consumed = Offset.Zero, available = Offset(0f, 250f), source = NestedScrollSource.SideEffect)
    assertEquals(0, collapseCalls)

    // Small downward drag below threshold (< 100px) must NOT close
    zeroConn.onPostScroll(consumed = Offset.Zero, available = Offset(0f, 60f), source = NestedScrollSource.UserInput)
    assertEquals(0, collapseCalls)

    // Step 3: Continued UserInput downward drag past threshold at top boundary closes once
    zeroConn.onPostScroll(consumed = Offset.Zero, available = Offset(0f, 50f), source = NestedScrollSource.UserInput)
    assertEquals(1, collapseCalls)
  }

  @Test
  fun perIntegrationNodeSchemasAreTailoredAndBackwardCompatible() {
    // Label-inferred YouTube trigger resolves schema and fills default event while keeping credentialId required
    val ytNode = WorkflowNode(id = "n_yt", type = WorkflowNodeType.TRIGGER_APP_EVENT, label = "YouTube New Video Trigger")
    val ytSnap = NodeConfigurationEngine.readSnapshot(ytNode)
    assertEquals("YouTube Trigger", ytSnap.schema.displayName)
    assertEquals("youtube", ytSnap.values["providerKey"])
    assertEquals("new_video_published", ytSnap.values["eventType"])
    assertTrue(ytSnap.schema.parameters.any { it.key == "channelId" })
    assertTrue(ytSnap.schema.parameters.any { it.key == "visibilityScope" })
    assertTrue(ytSnap.schema.parameters.first { it.key == "credentialId" }.required)
    val ytErrors = NodeConfigurationEngine.validateNode(ytNode, ytSnap)
    assertTrue(ytErrors.any { it.key == "credentialId" })
    assertFalse("Default YouTube eventType should be pre-populated", ytErrors.any { it.key == "eventType" })

    // Distinct ACTION_APP nodes produce distinct tailored schemas with real HTTPS preset endpoints
    val slackSchema = NodeConfigurationEngine.schemaFor(WorkflowNode("n_s", WorkflowNodeType.ACTION_APP, "Slack", integrationId = "slack"))
    val gmailSchema = NodeConfigurationEngine.schemaFor(WorkflowNode("n_g", WorkflowNodeType.ACTION_APP, "Gmail", integrationId = "gmail"))
    val sheetsSchema = NodeConfigurationEngine.schemaFor(WorkflowNode("n_sh", WorkflowNodeType.ACTION_APP, "Sheets", integrationId = "google_sheets"))
    assertEquals("Slack Action", slackSchema.displayName)
    assertEquals("Gmail Action", gmailSchema.displayName)
    assertEquals("Google Sheets Action", sheetsSchema.displayName)
    assertTrue(slackSchema.parameters.any { it.key == "channel" })
    assertTrue(gmailSchema.parameters.any { it.key == "toEmail" })
    assertTrue(sheetsSchema.parameters.any { it.key == "spreadsheetId" })
    listOf(slackSchema, gmailSchema, sheetsSchema).forEach { schema ->
      val opSpec = schema.parameters.first { it.key == "operation" }
      assertEquals(NodeParameterType.SELECT, opSpec.type)
      assertTrue(opSpec.options.isNotEmpty())
      assertTrue(opSpec.options.all { it.value.startsWith("https://") })
    }

    // IntegrationCatalog-backed fallback works for apps without dedicated profiles
    val calendlySchema = NodeConfigurationEngine.schemaFor(WorkflowNode("n_c", WorkflowNodeType.TRIGGER_APP_EVENT, "Calendly", integrationId = "calendly"))
    assertEquals("Calendly Trigger", calendlySchema.displayName)
    assertTrue(calendlySchema.parameters.first { it.key == "eventType" }.options.any { it.value == "invitee.created" })

    // Live providerKey override switches schema dynamically in the inspector
    val genericNode = WorkflowNode("n_gen", WorkflowNodeType.TRIGGER_APP_EVENT, "App Event")
    assertEquals("App Event Trigger", NodeConfigurationEngine.schemaFor(genericNode).displayName)
    val switched = NodeConfigurationEngine.schemaFor(genericNode, mapOf("providerKey" to "stripe"))
    assertEquals("Stripe Trigger", switched.displayName)
    assertTrue(switched.parameters.any { it.key == "currencyFilter" })

    // Label-aware default trigger event picking
    assertEquals("new_comment", IntegrationNodeSchemaRegistry.defaultTriggerEventFor("youtube", "YouTube New Comment Trigger"))
  }

  @Test
  fun workflowAiBuildsAndLayoutsNodesInSequenceOrder() {
    val nNotify = WorkflowNode("n3", WorkflowNodeType.ACTION_HTTP, "Send Alert")
    val nTransform = WorkflowNode("n2", WorkflowNodeType.DATA_TRANSFORM, "Summarize")
    val nTrigger = WorkflowNode("n1", WorkflowNodeType.TRIGGER_MANUAL, "Start")

    // Scrambled node input with explicit edges -> returned strictly in n1 -> n2 -> n3 sequence with increasing posX
    val edges = listOf(WorkflowConnection("e2", "n2", "n3"), WorkflowConnection("e1", "n1", "n2"))
    val (ordered, orderedEdges) = AiWorkflowGenerator.normalizeSequentialGraph(listOf(nNotify, nTransform, nTrigger), edges)
    assertEquals(listOf("n1", "n2", "n3"), ordered.map { it.id })
    assertTrue(ordered[0].posX < ordered[1].posX && ordered[1].posX < ordered[2].posX)
    assertEquals(listOf("n1", "n2"), orderedEdges.map { it.sourceId })

    // Partially connected workflow where n3 was left dangling -> auto-chained sequentially after n2
    val partial = listOf(WorkflowConnection("e1", "n1", "n2"))
    val (chained, chainedEdges) = AiWorkflowGenerator.normalizeSequentialGraph(listOf(nTrigger, nTransform, nNotify), partial)
    assertEquals(listOf("n1", "n2", "n3"), chained.map { it.id })
    assertTrue(chainedEdges.any { it.sourceId == "n2" && it.targetId == "n3" })
    assertTrue(chained[0].posX < chained[1].posX && chained[1].posX < chained[2].posX)
  }

  @Test
  fun appPluginsAreScopedToAiChatAndExcludedFromWorkflowPalette() {
    // Email addresses must not trigger explicit plugin mentions
    val emailOnly = com.example.domain.engine.PluginCapabilityRegistry.extractExplicitPluginMentions("Reply to alice@gmail.com about tomorrow")
    assertTrue(emailOnly.isEmpty())

    // Explicit @mentions and composer prefix tokens resolve cleanly
    val explicit = com.example.domain.engine.PluginCapabilityRegistry.extractExplicitPluginMentions("Read my @gmail inbox and rewrite the latest update for @slack")
    assertEquals(listOf("gmail", "slack"), explicit.map { it.id })

    val prefixed =
      com.example.domain.engine.PluginCapabilityRegistry.extractExplicitPluginMentions(
        "[Active Plugin & Data Access Context: Gmail -> Read Emails [Connected]]\n\nSummarize my recent messages"
      )
    assertEquals(listOf("gmail"), prefixed.map { it.id })

    // Natural-language plugin requests work directly in chat without typing '@', while pure questions stay normal chat
    val naturalRead = com.example.domain.engine.PluginCapabilityRegistry.resolveTargetPluginsForChat("Check my latest gmail messages and rewrite a reply")
    assertEquals(listOf("gmail"), naturalRead.map { it.id })
    val naturalWrite = com.example.domain.engine.PluginCapabilityRegistry.resolveTargetPluginsForChat("Send a slack message to #general saying done")
    assertEquals(listOf("slack"), naturalWrite.map { it.id })
    assertTrue(com.example.domain.engine.PluginCapabilityRegistry.resolveTargetPluginsForChat("What is GitHub?").isEmpty())
    assertTrue(com.example.domain.engine.PluginCapabilityRegistry.resolveTargetPluginsForChat("Build a workflow for Gmail and Slack").isEmpty())

    // Read / summarize / rewrite prompts stay in live-read AI Chat mode; write prompts open approval plans
    assertTrue(com.example.domain.engine.PluginCapabilityRegistry.isReadOrRewriteIntent("Read my @gmail messages and rewrite professionally"))
    assertTrue(com.example.domain.engine.PluginCapabilityRegistry.isReadOrRewriteIntent("@gmail rewrite this email before sending"))
    assertFalse(com.example.domain.engine.PluginCapabilityRegistry.isReadOrRewriteIntent("@gmail send an email to bob@example.com saying hello"))
    assertFalse(com.example.domain.engine.PluginCapabilityRegistry.isReadOrRewriteIntent("@slack post standup notes to #general"))

    // Workflow palette hides ACTION_APP while preserving the underlying 52-item catalog
    assertFalse(com.example.domain.engine.PluginCapabilityRegistry.isVisibleInWorkflowPalette(WorkflowNodeType.ACTION_APP))
    assertTrue(com.example.domain.engine.PluginCapabilityRegistry.isVisibleInWorkflowPalette(WorkflowNodeType.ACTION_HTTP))
    assertTrue(com.example.domain.engine.PluginCapabilityRegistry.isVisibleInWorkflowPalette(WorkflowNodeType.AI_AGENT))
    assertEquals(52, NodeCategoryCatalog.items.size)
  }

  @Test
  fun expandedPluginCatalogAndToolLoopHelpersWork() {
    val github = com.example.domain.engine.PluginCapabilityRegistry.getCapability("github")!!
    assertEquals(15, github.actions.count { it.isReadOnly })
    assertEquals(20, github.actions.count { !it.isReadOnly })

    val gmail = com.example.domain.engine.PluginCapabilityRegistry.getCapability("gmail")!!
    assertEquals(7, gmail.actions.count { it.isReadOnly })
    assertEquals(7, gmail.actions.count { !it.isReadOnly })

    val allCaps = com.example.domain.engine.PluginCapabilityRegistry.allCapabilities()
    val allActions = allCaps.flatMap { it.actions }
    assertEquals(31, allCaps.size)
    assertTrue("Expected every plugin to have >= 5 actions", allCaps.all { it.actions.size >= 5 })
    assertTrue("Expected all actions to use HTTPS templates", allActions.all { it.endpointTemplate.startsWith("https://") })
    assertEquals("Expected unique action IDs across catalog", allActions.size, allActions.map { it.actionId }.distinct().size)
    assertTrue("Expected expanded catalog >= 290 actions, got ${allActions.size}", allActions.size >= 290)

    // Mastodon 'Post Status' must be classified as write, not read-only
    val mastodon = com.example.domain.engine.PluginCapabilityRegistry.getCapability("mastodon")!!
    assertFalse(mastodon.actions.first { it.actionName == "Post Status" }.isReadOnly)

    // Endpoint resolution preserves '/' in path/ref/key/url and encodes query strings
    val (fileUrl, fileMissing) =
      com.example.domain.engine.ChatPluginToolLoop.resolveToolEndpoint(
        template = "https://api.github.com/repos/{{\$json.owner}}/{{\$json.repo}}/contents/{{\$json.path}}",
        pathParams = mapOf("owner" to "octocat", "repo" to "lwflow", "path" to "src/main/App.kt"),
        queryParams = mapOf("ref" to "main"),
      )
    assertTrue(fileMissing.isEmpty())
    assertEquals("https://api.github.com/repos/octocat/lwflow/contents/src/main/App.kt?ref=main", fileUrl)

    val (refUrl, refMissing) =
      com.example.domain.engine.ChatPluginToolLoop.resolveToolEndpoint(
        template = "https://api.github.com/repos/{{\$json.owner}}/{{\$json.repo}}/git/refs/{{\$json.ref}}",
        pathParams = mapOf("owner" to "octocat", "repo" to "lwflow", "ref" to "heads/main"),
      )
    assertTrue(refMissing.isEmpty())
    assertEquals("https://api.github.com/repos/octocat/lwflow/git/refs/heads/main", refUrl)

    val (customUrl, customMissing) =
      com.example.domain.engine.ChatPluginToolLoop.resolveToolEndpoint(
        template = "https://{{\$json.url}}",
        pathParams = mapOf("url" to "https://api.example.com/v1/orders"),
      )
    assertTrue(customMissing.isEmpty())
    assertEquals("https://api.example.com/v1/orders", customUrl)

    // Missing URL placeholders are flagged honestly
    val (_, missing) =
      com.example.domain.engine.ChatPluginToolLoop.resolveToolEndpoint(
        template = "https://api.github.com/repos/{{\$json.owner}}/{{\$json.repo}}/issues",
        pathParams = mapOf("owner" to "octocat"),
      )
    assertEquals(listOf("repo"), missing)

    // GitHub file update helper auto-encodes plain UTF-8 content to Base64 and keeps Base64 intact
    val encoded =
      com.example.domain.engine.ChatPluginToolLoop.ensureGitHubBase64Content("# Hello LWflow")
    val decoded = String(java.util.Base64.getDecoder().decode(encoded))
    assertEquals("# Hello LWflow", decoded)
    assertEquals(encoded, com.example.domain.engine.ChatPluginToolLoop.ensureGitHubBase64Content(encoded))

    // Permission mode round-trip defaults safely to ASK_WRITES
    assertEquals(
      com.example.domain.engine.PluginChatPermissionMode.ALLOW_ALL,
      com.example.domain.engine.PluginChatPermissionMode.fromWire("allow_all"),
    )
    assertEquals(
      com.example.domain.engine.PluginChatPermissionMode.READ_ONLY,
      com.example.domain.engine.PluginChatPermissionMode.fromWire("read_only"),
    )
    assertEquals(
      com.example.domain.engine.PluginChatPermissionMode.ASK_WRITES,
      com.example.domain.engine.PluginChatPermissionMode.fromWire("unknown"),
    )
  }
}
