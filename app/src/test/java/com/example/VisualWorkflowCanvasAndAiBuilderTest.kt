package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.remote.ai.AiModelService
import com.example.data.remote.ai.AiSecretStore
import com.example.domain.engine.AiErrorDiagnosis
import com.example.domain.engine.AiWorkflowEditResult
import com.example.domain.engine.AiWorkflowGenerator
import com.example.domain.engine.WorkflowEngine
import com.example.domain.engine.WorkflowExplanation
import com.example.domain.engine.WorkflowOptimizationReport
import com.example.domain.engine.WorkflowOptimizationSuggestion
import com.example.domain.model.AiCapability
import com.example.domain.model.AiConnectionMode
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiModelConnectionStatus
import com.example.domain.model.SecretSanitizer
import com.example.domain.model.WorkflowConnection
import com.example.domain.model.WorkflowConnectionType
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import com.example.domain.model.WorkflowStatus
import com.example.ui.screens.NodeInspectorSheet
import com.example.ui.screens.NodeLibraryPanelContent
import com.example.ui.screens.WorkflowEditorScreen
import com.example.ui.screens.computeFocalZoomTransform
import com.example.ui.screens.computeMarqueeSelectedNodeIds
import com.example.ui.screens.computeMinimapPanOffset
import com.example.ui.theme.LWflowTheme
import com.example.ui.viewmodel.CanvasNodeRuntimeStatus
import com.example.ui.viewmodel.NodeExecutionDebugSnapshot
import com.example.ui.viewmodel.PendingAiWorkflowEdit
import com.example.ui.viewmodel.WorkflowEditorState
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class CanvasTestSecretStore : AiSecretStore {
  override fun storeSecret(alias: String, rawSecret: String) = true
  override fun readSecret(alias: String): String? = null
  override fun deleteSecret(alias: String) {}
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VisualWorkflowCanvasAndAiBuilderTest {

  @get:Rule
  val composeRule = createComposeRule()

  private fun baseNodes(): List<WorkflowNode> =
    listOf(
      WorkflowNode(
        id = "n_trig",
        type = WorkflowNodeType.TRIGGER_MANUAL,
        label = "Manual Trigger",
        posX = 40f,
        posY = 80f,
      ),
      WorkflowNode(
        id = "n_http",
        type = WorkflowNodeType.ACTION_HTTP,
        label = "Fetch CRM",
        endpointOrExpression = "https://api.example.com/crm",
        configSummary = "GET CRM Lead",
        posX = 280f,
        posY = 80f,
      ),
      WorkflowNode(
        id = "n_model",
        type = WorkflowNodeType.AI_MODEL,
        label = "Claude Model",
        endpointOrExpression = "claude-sonnet-4",
        configSummary = "Anthropic",
        configJson = """{"aiModelConfigId":"cfg_claude"}""",
        posX = 280f,
        posY = 260f,
      ),
    )

  private fun baseEdges(): List<WorkflowConnection> =
    listOf(
      WorkflowConnection(
        id = "e1",
        sourceId = "n_trig",
        targetId = "n_http",
        branchLabel = "main",
        sourcePortId = "main",
        targetPortId = "main",
        connectionType = "sequential",
      ),
    )

  @Test
  fun focalZoomAndMinimapAndMarqueeMathHoldInvariants() {
    val centroid = Offset(300f, 200f)
    val initialPan = Offset(40f, 20f)
    val (nextZoom, nextPan) =
      computeFocalZoomTransform(
        currentZoom = 1f,
        zoomChange = 1.5f,
        currentPan = initialPan,
        panDelta = Offset.Zero,
        centroid = centroid,
      )
    assertEquals(1.5f, nextZoom, 0.001f)
    // Verify focal point maps back to identical world coordinate
    val worldBefore = (centroid - initialPan) / 1f
    val worldAfter = (centroid - nextPan) / nextZoom
    assertEquals(worldBefore.x, worldAfter.x, 0.05f)
    assertEquals(worldBefore.y, worldAfter.y, 0.05f)

    val minimapPan =
      computeMinimapPanOffset(
        tapNormalized = Offset(0.5f, 0.5f),
        worldMaxX = 800f,
        worldMaxY = 400f,
        viewportWidthPx = 1000f,
        viewportHeightPx = 600f,
        densityPxPerDp = 2f,
        zoomScale = 1f,
      )
    // Target world center = (400dp*2=800px, 200dp*2=400px); screen center = (500,300) => pan = (-300, -100)
    assertEquals(-300f, minimapPan.x, 0.5f)
    assertEquals(-100f, minimapPan.y, 0.5f)

    val selected =
      computeMarqueeSelectedNodeIds(
        nodes = baseNodes(),
        dragStartPx = Offset(30f, 60f),
        dragEndPx = Offset(250f, 200f),
        panOffset = Offset.Zero,
        zoomScale = 1f,
        densityPxPerDp = 1f,
      )
    assertTrue("n_trig" in selected)
    assertFalse("n_model" in selected)
  }

  @Test
  fun diffComputationExplainAndOptimizeProduceAccurateReports() = runBlocking {
    val beforeNodes = baseNodes()
    val beforeEdges = baseEdges()
    val afterNodes =
      beforeNodes.dropLast(1) +
        WorkflowNode(
          id = "n_http",
          type = WorkflowNodeType.ACTION_HTTP,
          label = "Fetch CRM V2",
          endpointOrExpression = "https://api.example.com/v2/crm",
        ) +
        WorkflowNode(
          id = "n_slack",
          type = WorkflowNodeType.ACTION_APP,
          label = "Slack Notify",
          integrationId = "slack",
        )
    val afterEdges =
      beforeEdges +
        WorkflowConnection(
          id = "e2",
          sourceId = "n_http",
          targetId = "n_slack",
          connectionType = WorkflowConnectionType.SEQUENTIAL.wireValue,
        )

    val diff = AiWorkflowGenerator.computeWorkflowDiff(beforeNodes, beforeEdges, afterNodes, afterEdges)
    assertEquals(listOf("n_slack"), diff.addedNodes.map { it.id })
    assertEquals(listOf("n_model"), diff.removedNodes.map { it.id })
    assertEquals(1, diff.addedConnectionCount)
    assertTrue(diff.isDestructiveOrBroad)

    val svc = AiModelService(CanvasTestSecretStore())
    val explanation =
      AiWorkflowGenerator.explainWorkflowWithAi(
        aiModelService = svc,
        models = emptyList(),
        workflowName = "CRM Lead Sync",
        nodes = afterNodes,
        connections = afterEdges,
      )
    assertTrue(explanation.summary.contains("CRM Lead Sync"))
    assertEquals(afterNodes.size, explanation.stepByStep.size)

    val optimization =
      AiWorkflowGenerator.optimizeWorkflowWithAi(
        aiModelService = svc,
        models = emptyList(),
        workflowName = "CRM Lead Sync",
        nodes = afterNodes,
        connections = afterEdges,
      )
    assertTrue(optimization.suggestions.isNotEmpty())

    // Secret stripping check for copy/export safety
    val rawObj = JSONObject().put("apiKey", "sk-secret-123").put("notes", "safe note")
    val sanitized = SecretSanitizer.stripSecretsFromJsonObject(rawObj)
    assertFalse(sanitized.has("apiKey"))
    assertEquals("safe note", sanitized.getString("notes"))
  }

  @Test
  fun canvasControlsMinimapBatchToolbarAndStopButtonWorkCleanly() {
    var copied = false
    var grouped = false
    var ungrouped = false
    var deletedBatch = false
    var stopped = false

    val state =
      WorkflowEditorState(
        workflowId = "wf_canvas_1",
        name = "Canvas Test Flow",
        status = WorkflowStatus.DRAFT,
        nodes = baseNodes(),
        connections = baseEdges(),
        selectedNodeId = "n_trig",
        selectedNodeIds = setOf("n_trig", "n_http"),
        isTesting = true,
        nodeRuntimeStates =
          mapOf(
            "n_trig" to NodeExecutionDebugSnapshot("n_trig", CanvasNodeRuntimeStatus.SUCCEEDED, durationMs = 14L),
            "n_http" to NodeExecutionDebugSnapshot("n_http", CanvasNodeRuntimeStatus.RUNNING),
          ),
      )

    composeRule.setContent {
      LWflowTheme {
        WorkflowEditorScreen(
          editorState = state,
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
          onCancelTestPreview = { stopped = true },
          onCopySelectedNodes = { copied = true },
          onGroupSelectedNodes = { grouped = true },
          onUngroupSelectedNodes = { ungrouped = true },
          onDeleteSelectedNodes = { deletedBatch = true },
        )
      }
    }

    composeRule.onNodeWithTag("canvas_interactive_minimap").assertIsDisplayed()
    composeRule.onNodeWithTag("canvas_zoom_reset_button").assertIsDisplayed()
    composeRule.onNodeWithTag("canvas_center_button").assertIsDisplayed()
    composeRule.onNodeWithTag("canvas_fit_button").assertIsDisplayed()
    composeRule.onNodeWithTag("canvas_select_mode_chip").assertIsDisplayed()
    composeRule.onNodeWithTag("canvas_snap_grid_chip").assertIsDisplayed()

    composeRule.onNodeWithTag("canvas_batch_action_bar").assertIsDisplayed()
    composeRule.onNodeWithTag("batch_copy_button").performClick()
    composeRule.onNodeWithTag("batch_group_button").performClick()
    composeRule.onNodeWithTag("batch_ungroup_button").performClick()
    composeRule.onNodeWithTag("batch_delete_button").performClick()
    assertTrue(copied && grouped && ungrouped && deletedBatch)

    composeRule.onNodeWithTag("editor_stop_test_button").assertIsDisplayed().performClick()
    assertTrue(stopped)
  }

  @Test
  fun buildWithAiStudioSheetAndDiffApprovalModalWorkCleanly() {
    var previewCalledWith: Triple<String, String, Boolean>? = null
    var approvedPlan = false
    var explainTriggered = false
    var optimizeTriggered = false

    val proposal =
      AiWorkflowEditResult(
        summary = "Added Slack notification node",
        nodes = baseNodes(),
        connections = baseEdges(),
        validation = WorkflowEngine.validateWorkflow(baseNodes(), baseEdges()),
        modelUsed = "Hydrogen",
        diff =
          AiWorkflowGenerator.computeWorkflowDiff(
            beforeNodes = baseNodes().take(2),
            beforeConnections = baseEdges(),
            afterNodes = baseNodes(),
            afterConnections = baseEdges(),
          ),
      )

    val stateWithPendingDiff =
      WorkflowEditorState(
        workflowId = "wf_ai_test",
        name = "AI Edit Flow",
        nodes = baseNodes().take(2),
        connections = baseEdges(),
        pendingAiEdit = PendingAiWorkflowEdit(instruction = "Add model", result = proposal),
        lastWorkflowExplanation =
          WorkflowExplanation(
            summary = "Triggers manually and calls Fetch CRM.",
            stepByStep = listOf("Manual Trigger starts flow", "Fetch CRM calls REST API"),
            risks = listOf("Add an error handler"),
            isAiGenerated = true,
            modelUsed = "Hydrogen",
          ),
        lastOptimizationReport =
          WorkflowOptimizationReport(
            summary = "1 improvement suggested",
            suggestions = listOf(WorkflowOptimizationSuggestion("Add Error Handler", "Protects HTTP step.", "high")),
            isAiGenerated = true,
            modelUsed = "Hydrogen",
          ),
      )

    var currentState by mutableStateOf(stateWithPendingDiff)
    composeRule.setContent {
      LWflowTheme {
        WorkflowEditorScreen(
          editorState = currentState,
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
          onPreviewOrApplyAiEdit = { instr, model, previewDiff, done ->
            previewCalledWith = Triple(instr, model, previewDiff)
            done(true, "Planned")
          },
          onApprovePendingAiEdit = {
            approvedPlan = true
            currentState = currentState.copy(pendingAiEdit = null)
          },
          onExplainWorkflowWithAi = { explainTriggered = true },
          onOptimizeWorkflowWithAi = { optimizeTriggered = true },
        )
      }
    }

    // Pending diff approval modal appears & approves cleanly
    composeRule.onNodeWithTag("ai_diff_approve_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    assertTrue(approvedPlan)

    // Open Build with AI Studio Sheet -> submit prompt + test Explain & Optimize tabs
    composeRule.onNodeWithTag("editor_ai_edit_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("ai_studio_prompt_input", useUnmergedTree = true).performScrollTo().performTextInput("Add Slack alert")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("ai_studio_generate_button", useUnmergedTree = true).performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals("Add Slack alert", previewCalledWith?.first)
    assertEquals(true, previewCalledWith?.third)

    composeRule.onNodeWithTag("editor_ai_edit_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("ai_studio_tab_explain", useUnmergedTree = true).performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("ai_studio_explain_button", useUnmergedTree = true).performScrollTo().performClick()
    assertTrue(explainTriggered)
    composeRule.onNodeWithTag("ai_explanation_card", useUnmergedTree = true).performScrollTo().assertIsDisplayed()

    composeRule.onNodeWithTag("ai_studio_tab_optimize", useUnmergedTree = true).performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("ai_studio_optimize_button", useUnmergedTree = true).performScrollTo().performClick()
    assertTrue(optimizeTriggered)
    composeRule.onNodeWithTag("ai_optimization_card", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
  }

  @Test
  fun inspectorDebugTabRetryAiDiagnosePatchAndLibraryFavoritesWork() {
    var toggledFavoriteId: String? = null
    var testedModelId: String? = null
    var retriedNodeId: String? = null
    var diagnosedNodeId: String? = null

    val sampleNodes = baseNodes()
    val modelNode = sampleNodes.last()
    val modelCfg =
      AiModelConfig(
        id = "cfg_claude",
        mode = AiConnectionMode.CUSTOM,
        providerId = "anthropic",
        modelName = "claude-sonnet-4",
        resolvedProviderName = "Anthropic",
        capabilities = setOf(AiCapability.CHAT),
        status = AiModelConnectionStatus.CONNECTED,
        hasKey = true,
      )
    val debugSnap =
      NodeExecutionDebugSnapshot(
        nodeId = modelNode.id,
        status = CanvasNodeRuntimeStatus.FAILED,
        startedAtEpochMs = 1700000000000L,
        finishedAtEpochMs = 1700000000450L,
        durationMs = 450L,
        retryCount = 1,
        modelUsed = "claude-sonnet-4",
        providerUsed = "anthropic",
        inputPreview = """{"prompt":"Hello"}""",
        outputPreview = "",
        errorMessage = "Rate limit exceeded (429)",
      )

    composeRule.setContent {
      LWflowTheme {
        NodeInspectorSheet(
          node = modelNode,
          allNodes = sampleNodes,
          connections = baseEdges(),
          onDismiss = {},
          onSaveNode = {},
          onDeleteNode = {},
          onAddConnection = { _, _, _ -> },
          onRemoveConnection = {},
          aiModels = listOf(modelCfg),
          debugSnapshot = debugSnap,
          onTestAiModelConnection = { testedModelId = it },
          onRetryFailedNode = { retriedNodeId = it },
          onDiagnoseNodeWithAi = { diagnosedNodeId = it.id },
        )
      }
    }

    composeRule.onNodeWithTag("model_section_toggle_6").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("model_node_test_connection_button").performScrollTo().performClick()
    assertEquals("cfg_claude", testedModelId)

    composeRule.onNodeWithTag("inspector_additional_options_toggle").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("inspector_input_mapping_input").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("inspector_notes_input").performScrollTo().assertIsDisplayed()

    composeRule.onNodeWithTag("inspector_header_execute_button").assertIsDisplayed()

    composeRule.onNodeWithTag("inspector_tab_options").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_section_toggle_1").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("inspector_always_output_data_switch").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("inspector_execute_once_switch").performScrollTo().assertIsDisplayed()

    composeRule.onNodeWithTag("settings_section_toggle_2").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("inspector_retry_on_fail_switch").performScrollTo().assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("inspector_retry_backoff_input").performScrollTo().assertIsDisplayed()

    composeRule.onNodeWithTag("settings_section_toggle_3").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("inspector_error_behavior_fallback").performScrollTo().assertIsDisplayed()

    composeRule.onNodeWithTag("settings_section_toggle_4").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("inspector_display_note_switch").performScrollTo().assertIsDisplayed()

    composeRule.onNodeWithTag("inspector_tab_results").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("inspector_execution_debug_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("inspector_retry_failed_node_button").performScrollTo().performClick()
    composeRule.onNodeWithTag("inspector_diagnose_ai_button").performScrollTo().performClick()
    assertEquals(modelNode.id, retriedNodeId)
    assertEquals(modelNode.id, diagnosedNodeId)
  }

  @Test
  fun nodeLibraryFavoritesToggleAndFiltersWork() {
    var toggledFavoriteId: String? = null
    composeRule.setContent {
      LWflowTheme {
        NodeLibraryPanelContent(
          onAddNode = {},
          recentCatalogIds = listOf("cat3_http_request"),
          favoriteCatalogIds = setOf("cat3_http_request"),
          onToggleFavorite = { toggledFavoriteId = it },
          selectedNodeLabel = "Manual Trigger",
          onAddCatalogItemWithOptions = { _, _ -> },
        )
      }
    }
    composeRule.onNodeWithTag("palette_filter_recent").assertIsDisplayed()
    composeRule.onNodeWithTag("palette_connect_selected_switch").assertIsDisplayed()
    composeRule.onNodeWithTag("palette_filter_favorites").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("palette_favorite_cat3_http_request").performClick()
    assertEquals("cat3_http_request", toggledFavoriteId)
  }

  @Test
  fun aiNodeDiagnosisPatchDialogAppliesFixCleanly() {
    var patchedApplied: AiErrorDiagnosis? = null
    val diag =
      AiErrorDiagnosis(
        executionId = "exec_1",
        workflowId = "wf_1",
        errorCategory = "AUTH_OR_RATE_LIMIT",
        plainLanguageSummary = "Model endpoint hit 429 rate limit",
        likelyRootCause = "High burst rate without fallback",
        recommendedFix = "Switch to fallback endpoint or increase timeout",
        proposedNodePatchSummary = "Update endpoint to gemini-2.5-flash",
        requiresUserReauth = false,
        safeToRetry = true,
        isAiGenerated = true,
        targetNodeId = "n_model",
        suggestedEndpoint = "gemini-2.5-flash",
      )

    composeRule.setContent {
      LWflowTheme {
        WorkflowEditorScreen(
          editorState = WorkflowEditorState(workflowId = "wf_diag", nodes = baseNodes(), connections = baseEdges()),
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
          activeNodeDiagnosis = diag,
          onApplyAiDiagnosisPatch = { patchedApplied = it },
        )
      }
    }

    composeRule.onNodeWithText("AI Node Error Diagnosis").assertIsDisplayed()
    composeRule.onNodeWithTag("ai_diagnosis_apply_patch_button").performClick()
    assertEquals("n_model", patchedApplied?.targetNodeId)
  }

  @Test
  fun n8nNodeArchetypesAndSubNodeLayoutWorkCleanly() {
    val trig = WorkflowNode("t1", WorkflowNodeType.TRIGGER_WEBHOOK, "Webhook", posX = 12f, posY = 20f)
    val agent = WorkflowNode("ag1", WorkflowNodeType.AI_AGENT, "Support Agent", posX = 100f, posY = 20f)
    val model = WorkflowNode("m1", WorkflowNodeType.AI_MODEL, "Gemini", endpointOrExpression = "gemini-2.5-flash", posX = 90f, posY = 170f)
    val mem = WorkflowNode("mem1", WorkflowNodeType.MEMORY, "Buffer Memory", posX = 200f, posY = 170f)
    val logicIf = WorkflowNode("if1", WorkflowNodeType.LOGIC_IF, "Check Status", posX = 20f, posY = 260f)

    val edges =
      listOf(
        WorkflowConnection("e1", "t1", "ag1", "main", sourcePortId = "main", targetPortId = "main", connectionType = "sequential"),
        WorkflowConnection("e2", "m1", "ag1", "ai_model", sourcePortId = "ai_model", targetPortId = "ai_model", connectionType = "ai_model"),
        WorkflowConnection("e3", "mem1", "ag1", "ai_memory", sourcePortId = "ai_memory", targetPortId = "ai_memory", connectionType = "memory"),
        WorkflowConnection("e4", "ag1", "if1", "main", sourcePortId = "main", targetPortId = "main", connectionType = "sequential"),
      )

    val laidOut = WorkflowEngine.autoLayoutNodes(listOf(trig, agent, model, mem, logicIf), edges).associateBy { it.id }
    assertTrue((laidOut["m1"]?.posY ?: 0f) > (laidOut["ag1"]?.posY ?: 0f))
    assertTrue((laidOut["mem1"]?.posY ?: 0f) > (laidOut["ag1"]?.posY ?: 0f))

    composeRule.setContent {
      LWflowTheme {
        WorkflowEditorScreen(
          editorState =
            WorkflowEditorState(
              workflowId = "wf_n8n",
              name = "n8n Node Shapes",
              nodes = listOf(trig, agent, model, mem, logicIf),
              connections = edges,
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

    composeRule.onNodeWithTag("canvas_node_t1").assertIsDisplayed()
    composeRule.onNodeWithTag("canvas_node_ag1").assertIsDisplayed()
    composeRule.onNodeWithTag("canvas_node_m1").assertIsDisplayed()
    composeRule.onNodeWithTag("canvas_node_mem1").assertIsDisplayed()
    composeRule.onNodeWithTag("canvas_node_if1").assertIsDisplayed()
    composeRule.onNodeWithTag("port_in_ag1_ai_model").assertIsDisplayed()
    composeRule.onNodeWithTag("port_in_ag1_ai_memory").assertIsDisplayed()
    composeRule.onNodeWithTag("port_out_m1_ai_model").assertIsDisplayed()
    composeRule.onNodeWithTag("port_out_mem1_ai_memory").assertIsDisplayed()
  }
}
