package com.example

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.domain.model.AiCapability
import com.example.domain.model.AiConnectionMode
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiModelConnectionSettings
import com.example.domain.model.AiModelConnectionStatus
import com.example.domain.engine.NodeConfigurationEngine
import com.example.domain.engine.WorkflowGraphValidator
import com.example.domain.model.AiModelRole
import com.example.domain.model.WorkflowConnection
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import com.example.ui.screens.WorkflowEditorScreen
import com.example.ui.screens.NodeInspectorSheet
import com.example.ui.theme.LWflowTheme
import com.example.ui.viewmodel.WorkflowEditorState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WorkflowEditorMultiConnectionUiTest {

  @get:Rule
  val composeRule = createComposeRule()

  private fun sampleEditorState(): WorkflowEditorState {
    val trig = WorkflowNode("t1", WorkflowNodeType.TRIGGER_MANUAL, "Manual Trigger", posX = 12f, posY = 24f)
    val model1 =
      WorkflowNode(
        id = "m1",
        type = WorkflowNodeType.AI_MODEL,
        label = "Primary GPT-4o",
        endpointOrExpression = "gpt-4o",
        posX = 12f,
        posY = 160f,
        configJson = """{"aiModelConfigId":"cfg_1"}""",
      )
    val model2 =
      WorkflowNode(
        id = "m2",
        type = WorkflowNodeType.AI_MODEL,
        label = "Fallback Gemini",
        endpointOrExpression = "gemini-2.5-flash",
        posX = 12f,
        posY = 300f,
        configJson = """{"aiModelConfigId":"cfg_2"}""",
      )
    val agent =
      WorkflowNode(
        id = "ag1",
        type = WorkflowNodeType.AI_AGENT,
        label = "Triage Agent",
        configSummary = "Classify and respond",
        posX = 120f,
        posY = 80f,
      )
    val conns =
      listOf(
        WorkflowConnection("e_flow", "t1", "ag1", "main", sourcePortId = "main", targetPortId = "main", connectionType = "sequential"),
        WorkflowConnection(
          id = "e_m1",
          sourceId = "m1",
          targetId = "ag1",
          branchLabel = "ai_model",
          sourcePortId = "ai_model",
          targetPortId = "ai_model",
          connectionType = "ai_model",
          displayOrder = 0,
          settings = AiModelConnectionSettings(role = AiModelRole.PRIMARY, priority = 0),
        ),
        WorkflowConnection(
          id = "e_m2",
          sourceId = "m2",
          targetId = "ag1",
          branchLabel = "ai_model",
          sourcePortId = "ai_model",
          targetPortId = "ai_model",
          connectionType = "ai_model",
          displayOrder = 1,
          settings = AiModelConnectionSettings(role = AiModelRole.FALLBACK, priority = 1),
        ),
      )
    return WorkflowEditorState(
      workflowId = "wf_ui_test",
      name = "Multi-Model Triage",
      nodes = listOf(trig, model1, model2, agent),
      connections = conns,
      selectedNodeId = "ag1",
    )
  }

  @Test
  fun aiNodeSchemasExposePromptEnhancementAndAgentIdentityFields() {
    val modelFields = NodeConfigurationEngine.schemaFor(WorkflowNodeType.AI_MODEL).parameters.associateBy { it.key }
    val agentFields = NodeConfigurationEngine.schemaFor(WorkflowNodeType.AI_AGENT).parameters.associateBy { it.key }

    assertTrue(modelFields.getValue("prompt").aiAssistField != null)
    assertTrue(modelFields.getValue("systemPrompt").aiAssistField != null)
    assertTrue(agentFields.getValue("systemMessage").aiAssistField != null)
    assertTrue(agentFields.getValue("prompt").required)
    assertTrue(agentFields.getValue("agentDescription").required.not())
    assertTrue(agentFields.getValue("agentRole").required.not())
  }

  @Test
  fun aiAgentRejectsMoreThanOnePrimaryModel() {
    val agent = WorkflowNode("agent", WorkflowNodeType.AI_AGENT, "Agent")
    val first = WorkflowNode("model1", WorkflowNodeType.AI_MODEL, "Primary 1")
    val second = WorkflowNode("model2", WorkflowNodeType.AI_MODEL, "Primary 2")
    val edges = listOf("model1", "model2").mapIndexed { index, sourceId ->
      WorkflowConnection(
        id = "edge$index",
        sourceId = sourceId,
        targetId = agent.id,
        branchLabel = "ai_model",
        sourcePortId = "ai_model",
        targetPortId = "ai_model",
        connectionType = "ai_model",
        settings = AiModelConnectionSettings(role = AiModelRole.PRIMARY),
      )
    }

    val issues = WorkflowGraphValidator.validateGraph(listOf(agent, first, second), edges)

    assertTrue(issues.any { it.nodeId == agent.id && it.message.contains("only one enabled Primary model") })
  }

  @Test
  fun everyNodeTypeUsesTheSameInspectorShell() {
    val activeType = mutableStateOf(WorkflowNodeType.TRIGGER_MANUAL)
    composeRule.setContent {
      LWflowTheme {
        val node = WorkflowNode(id = "inspected_${activeType.value.wireValue}", type = activeType.value, label = activeType.value.label)
        NodeInspectorSheet(
          node = node,
          allNodes = listOf(node),
          connections = emptyList(),
          onDismiss = {},
          onSaveNode = {},
          onDeleteNode = {},
          onAddConnection = { _, _, _ -> },
          onRemoveConnection = {},
        )
      }
    }

    val sharedControls = listOf(
      "inspector_tab_setup",
      "inspector_tab_options",
      "inspector_tab_test",
      "inspector_tab_results",
      "inspector_tab_help",
      "inspector_header_execute_button",
      "inspector_duplicate_button",
      "inspector_delete_icon_button",
      "inspector_close_button",
      "inspector_reset_button",
      "inspector_connect_node_button",
      "inspector_apply_button",
    )
    WorkflowNodeType.entries.forEach { type ->
      composeRule.runOnIdle { activeType.value = type }
      composeRule.waitForIdle()
      sharedControls.forEach { tag ->
        assertTrue("Missing shared inspector control $tag for $type", composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty())
      }
    }
    composeRule.runOnIdle { activeType.value = WorkflowNodeType.AI_AGENT }
    composeRule.waitForIdle()
    listOf(
      "inspector_agent_identity_section",
      "inspector_agent_instructions_section",
      "agent_model_section",
      "agent_tools_section",
      "agent_memory_section",
      "agent_execution_section",
    ).forEach { tag ->
      assertTrue("Missing AI Agent section $tag", composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty())
    }
  }

  private fun sampleModels(): List<AiModelConfig> =
    listOf(
      AiModelConfig(
        id = "cfg_1",
        mode = AiConnectionMode.CUSTOM,
        providerId = "openai",
        modelName = "gpt-4o",
        resolvedProviderName = "OpenAI",
        capabilities = setOf(AiCapability.CHAT, AiCapability.VISION),
        status = AiModelConnectionStatus.CONNECTED,
        hasKey = true,
      ),
      AiModelConfig(
        id = "cfg_2",
        mode = AiConnectionMode.CUSTOM,
        providerId = "gemini",
        modelName = "gemini-2.5-flash",
        resolvedProviderName = "Google Gemini",
        capabilities = setOf(AiCapability.CHAT, AiCapability.VISION),
        status = AiModelConnectionStatus.CONNECTED,
        hasKey = true,
      ),
    )

  @Test
  fun structuredEditorAndAgentInspectorRenderMultiModelBindingsAndAll5Tabs() {
    var toggledEdgeId: String? = null
    var reorderedEdge: Pair<String, Int>? = null
    var savedOverridesEdge: WorkflowConnection? = null

    composeRule.setContent {
      LWflowTheme {
        WorkflowEditorScreen(
          editorState = sampleEditorState(),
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
          aiModels = sampleModels(),
          onToggleConnectionEnabled = { toggledEdgeId = it },
          onReorderConnection = { id, dir -> reorderedEdge = id to dir },
          onUpdateConnection = { _, mut -> savedOverridesEdge = mut(sampleEditorState().connections[1]) },
        )
      }
    }

    // Structured node card shows attached model count
    composeRule.onNodeWithTag("editor_node_list")
      .performScrollToNode(androidx.compose.ui.test.hasTestTag("editor_node_card_ag1"))
    composeRule.onNodeWithTag("editor_node_card_ag1").assertIsDisplayed()
    composeRule.onNodeWithText("2 models • 0 out").assertIsDisplayed()

    // Tap agent card to open 5-tab Inspector
    composeRule.onNodeWithTag("editor_node_card_ag1").performClick()

    composeRule.onNodeWithTag("inspector_tab_setup").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("inspector_tab_options").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("inspector_tab_test").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("inspector_tab_results").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("inspector_tab_help").performScrollTo().assertIsDisplayed()

    // Multi-model section shows both bound models cleanly
    composeRule.onNodeWithTag("agent_model_binding_e_m1").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("agent_model_binding_e_m2").performScrollTo().assertIsDisplayed()

    // Toggle edge & reorder priority work cleanly
    composeRule.onNodeWithTag("agent_model_toggle_e_m1").performScrollTo().performClick()
    assertTrue(toggledEdgeId == "e_m1")

    composeRule.onNodeWithTag("agent_model_up_e_m2").performScrollTo().performClick()
    assertTrue(reorderedEdge == ("e_m2" to -1))

    // Open per-connection Overrides dialog & save
    composeRule.onNodeWithTag("agent_model_overrides_e_m1").performScrollTo().performClick()
    composeRule.onNodeWithTag("edge_overrides_save_button").assertIsDisplayed().performClick()
    assertTrue(savedOverridesEdge != null)
  }

  @Test
  fun canvasModeRendersMultiPortsEdgeBadgesAndFloatingEdgeActionBar() {
    var selectedEdge: String? = "e_m1"

    composeRule.setContent {
      LWflowTheme {
        WorkflowEditorScreen(
          editorState = sampleEditorState().copy(selectedEdgeId = selectedEdge),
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
          aiModels = sampleModels(),
          onSelectEdge = { selectedEdge = it },
        )
      }
    }

    // Switch to Canvas view
    composeRule.onNodeWithTag("editor_mode_canvas_chip").performClick()

    // Canvas node + distinct typed ports on Agent and AI Model nodes render
    composeRule.onNodeWithTag("canvas_node_ag1").assertIsDisplayed()
    composeRule.onNodeWithTag("port_in_ag1_ai_model").assertIsDisplayed()
    composeRule.onNodeWithTag("port_in_ag1_mcp_tool").assertIsDisplayed()
    composeRule.onNodeWithTag("port_in_ag1_ai_memory").assertIsDisplayed()
    composeRule.onNodeWithTag("port_out_m1_ai_model").assertIsDisplayed()

    // Edge midpoint badge + floating action bar render when edge selected
    composeRule.onNodeWithTag("canvas_edge_badge_e_m1").assertIsDisplayed()
    composeRule.onNodeWithTag("canvas_edge_action_bar").assertIsDisplayed()
  }
}
