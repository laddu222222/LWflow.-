package com.example

import com.example.data.remote.McpToolCallResult
import com.example.data.remote.ai.AiChatTurn
import com.example.data.remote.ai.AiGenerationResponse
import com.example.data.remote.ai.AiProviderRegistry
import com.example.domain.engine.AgentMemoryStore
import com.example.domain.engine.AiAgentExecutionRuntime
import com.example.domain.engine.AiAgentModelDelegate
import com.example.domain.engine.AiAgentToolDelegate
import com.example.domain.engine.WorkflowEngine
import com.example.domain.engine.WorkflowGraphValidator
import com.example.domain.model.AiAgentRoutingPolicy
import com.example.domain.model.AiCapability
import com.example.domain.model.AiConnectionMode
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiModelConnectionSettings
import com.example.domain.model.AiModelConnectionStatus
import com.example.domain.model.AiModelParameters
import com.example.domain.model.AiModelRole
import com.example.domain.model.AiProtocol
import com.example.domain.model.ApprovalMode
import com.example.domain.model.ApprovalPolicyConfig
import com.example.domain.model.ExecutionStatus
import com.example.domain.model.HttpExecutionPreview
import com.example.domain.model.McpServerConnection
import com.example.domain.model.McpServerStatus
import com.example.domain.model.WorkflowConnection
import com.example.domain.model.WorkflowConnectionType
import com.example.domain.model.WorkflowDocument
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import kotlinx.coroutines.test.runTest
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.SocketTimeoutException

private class FakeModelDelegate(
  private val secretsAvailable: Set<String> = emptySet(),
  private val knownSecrets: List<String> = emptyList(),
  private val responder: suspend (
    config: AiModelConfig,
    parameters: AiModelParameters,
    messages: List<AiChatTurn>,
    systemPrompt: String,
    timeoutMs: Int,
  ) -> Result<AiGenerationResponse>,
) : AiAgentModelDelegate {
  val recordedCalls = mutableListOf<Triple<AiModelConfig, AiModelParameters, Int>>()

  override fun hasSecret(config: AiModelConfig): Boolean =
    !config.requiresApiKey || config.id in secretsAvailable || config.hasKey

  override fun knownSecretsSnapshot(): List<String> = knownSecrets

  override suspend fun generate(
    config: AiModelConfig,
    systemPrompt: String,
    messages: List<AiChatTurn>,
    parameters: AiModelParameters,
    expectJson: Boolean,
    requiredCapability: AiCapability,
    timeoutMs: Int,
  ): Result<AiGenerationResponse> {
    recordedCalls += Triple(config, parameters, timeoutMs)
    return responder(config, parameters, messages, systemPrompt, timeoutMs)
  }
}

private class FakeToolDelegate(
  private val mcpResponder: suspend (String, Map<String, Any>) -> McpToolCallResult = { name, args ->
    McpToolCallResult(ok = true, toolName = name, output = "mcp:$name:${args["customerId"] ?: "ok"}")
  },
  private val httpResponder: suspend (WorkflowNode, String) -> HttpExecutionPreview = { _, url ->
    HttpExecutionPreview(url = url, method = "POST", statusCode = 200, durationMs = 1L, responseHeaders = "", responseBody = "{\"ok\":true}", succeeded = true)
  },
) : AiAgentToolDelegate {
  val mcpCalls = mutableListOf<Pair<String, Map<String, Any>>>()
  val httpCalls = mutableListOf<String>()

  override suspend fun callMcpTool(
    server: McpServerConnection,
    toolName: String,
    arguments: Map<String, Any>,
    timeoutMs: Int,
  ): McpToolCallResult {
    mcpCalls += toolName to arguments
    return mcpResponder(toolName, arguments)
  }

  override suspend fun callHttpToolNode(
    node: WorkflowNode,
    resolvedUrl: String,
    method: String,
    body: String,
    timeoutMs: Int,
  ): HttpExecutionPreview {
    httpCalls += resolvedUrl
    return httpResponder(node, resolvedUrl)
  }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiAgentModelMultiConnectionTest {

  @Before
  fun resetMemory() {
    AgentMemoryStore.clearAllForTests()
  }

  @Test
  fun test1_legacySingleModelWorkflowMigrationPreservesNodesAndUnknownFields() {
    val trig = WorkflowNode("t1", WorkflowNodeType.TRIGGER_MANUAL, "Start", extraFields = mapOf("legacyTag" to "keep_trigger"))
    val legacyModel =
      WorkflowNode(
        id = "m1",
        type = WorkflowNodeType.AI_MODEL,
        label = "Gemini Node",
        endpointOrExpression = "gemini-2.5-flash",
      )
    val legacyAgent =
      WorkflowNode(
        id = "ag1",
        type = WorkflowNodeType.AI_AGENT,
        label = "Support Agent",
        endpointOrExpression = "m1",
        configJson = JSONObject().put("rawApiKey", "sk-secret-should-strip").put("customKey", "stay").toString(),
        extraFields = mapOf("xVendorFlag" to 7),
      )
    val flowEdge =
      WorkflowConnection(
        id = "e_flow",
        sourceId = "t1",
        targetId = "ag1",
        extraFields = mapOf("edgeVendorNote" to "preserve-me"),
      )

    val (migratedNodes, migratedConns) =
      WorkflowGraphValidator.migrateLegacyWorkflow(
        workflowId = "wf_legacy",
        nodes = listOf(trig, legacyModel, legacyAgent),
        connections = listOf(flowEdge),
      )

    assertEquals(3, migratedNodes.size)
    assertEquals("keep_trigger", migratedNodes.first { it.id == "t1" }.extraFields["legacyTag"])
    val migratedAgent = migratedNodes.first { it.id == "ag1" }
    assertEquals(7, migratedAgent.extraFields["xVendorFlag"])
    assertFalse(migratedAgent.configJson.contains("sk-secret-should-strip"))
    assertEquals("stay", migratedAgent.parsedConfigObject().optString("customKey"))

    val modelEdge =
      migratedConns.firstOrNull { it.sourceId == "m1" && it.targetId == "ag1" && it.parsedConnectionType() == WorkflowConnectionType.AI_MODEL }
    assertNotNull(modelEdge)
    assertEquals("ai_model", modelEdge!!.sourcePortId)
    assertEquals("ai_model", modelEdge.targetPortId)
    assertEquals("preserve-me", migratedConns.first { it.id == "e_flow" }.extraFields["edgeVendorNote"])
  }

  @Test
  fun test2_agentWithMultipleModelsOrderedByPriorityAndReorderedCorrectly() {
    val trig = WorkflowNode("t1", WorkflowNodeType.TRIGGER_MANUAL, "Trigger")
    val agent = WorkflowNode("ag1", WorkflowNodeType.AI_AGENT, "Router Agent")
    val mFast = WorkflowNode("m_fast", WorkflowNodeType.AI_MODEL, "Fast Model", configJson = """{"aiModelConfigId":"cfg_fast"}""")
    val mReason = WorkflowNode("m_reason", WorkflowNodeType.AI_MODEL, "Reasoning Model", configJson = """{"aiModelConfigId":"cfg_reason"}""")
    val mBackup = WorkflowNode("m_backup", WorkflowNodeType.AI_MODEL, "Backup Model", configJson = """{"aiModelConfigId":"cfg_backup"}""")

    val cfgFast = AiModelConfig(id = "cfg_fast", mode = AiConnectionMode.CUSTOM, providerId = "groq", modelName = "llama-3.3-70b", resolvedProviderName = "Groq", hasKey = true, status = AiModelConnectionStatus.CONNECTED)
    val cfgReason = AiModelConfig(id = "cfg_reason", mode = AiConnectionMode.CUSTOM, providerId = "openai", modelName = "gpt-4o", resolvedProviderName = "OpenAI", hasKey = true, status = AiModelConnectionStatus.CONNECTED)
    val cfgBackup = AiModelConfig(id = "cfg_backup", mode = AiConnectionMode.CUSTOM, providerId = "gemini", modelName = "gemini-2.5-flash", resolvedProviderName = "Gemini", hasKey = true, status = AiModelConnectionStatus.CONNECTED)

    val conns =
      listOf(
        WorkflowConnection("f1", "t1", "ag1", "main", sourcePortId = "main", targetPortId = "main", connectionType = "sequential"),
        WorkflowConnection("e_b", "m_backup", "ag1", "ai_model", sourcePortId = "ai_model", targetPortId = "ai_model", connectionType = "ai_model", displayOrder = 2, settings = AiModelConnectionSettings(role = AiModelRole.FALLBACK, priority = 2)),
        WorkflowConnection("e_f", "m_fast", "ag1", "ai_model", sourcePortId = "ai_model", targetPortId = "ai_model", connectionType = "ai_model", displayOrder = 0, settings = AiModelConnectionSettings(role = AiModelRole.PRIMARY, priority = 0)),
        WorkflowConnection("e_r", "m_reason", "ag1", "ai_model", sourcePortId = "ai_model", targetPortId = "ai_model", connectionType = "ai_model", displayOrder = 1, settings = AiModelConnectionSettings(role = AiModelRole.REASONING, priority = 1)),
      )

    val (candidates, skipped) =
      AiAgentExecutionRuntime.resolveModelCandidates(
        agentNode = agent,
        nodes = listOf(trig, agent, mFast, mReason, mBackup),
        connections = conns,
        configuredModels = listOf(cfgFast, cfgReason, cfgBackup),
        routingPolicy = AiAgentRoutingPolicy(autoSelectModel = false),
      )

    assertTrue(skipped.isEmpty())
    assertEquals(listOf("cfg_fast", "cfg_reason", "cfg_backup"), candidates.map { it.config.id })
  }

  @Test
  fun test3_and_test4_manyToManyAndNoArbitraryFixedModelCap() {
    val trig = WorkflowNode("t1", WorkflowNodeType.TRIGGER_MANUAL, "Trigger")
    val agent1 = WorkflowNode("ag1", WorkflowNodeType.AI_AGENT, "Agent 1")
    val agent2 = WorkflowNode("ag2", WorkflowNodeType.AI_AGENT, "Agent 2")
    val sharedModel = WorkflowNode("m_shared", WorkflowNodeType.AI_MODEL, "Shared GPT")

    val extraModels = (1..12).map { i -> WorkflowNode("m_$i", WorkflowNodeType.AI_MODEL, "Model $i") }
    val nodes = listOf(trig, agent1, agent2, sharedModel) + extraModels
    val conns =
      mutableListOf(
        WorkflowConnection("f1", "t1", "ag1", "main", sourcePortId = "main", targetPortId = "main", connectionType = "sequential"),
        WorkflowConnection("f2", "ag1", "ag2", "main", sourcePortId = "main", targetPortId = "main", connectionType = "sequential"),
        // 1 AI_MODEL -> 2 AI_AGENTS simultaneously
        WorkflowConnection("shared_1", "m_shared", "ag1", "ai_model", sourcePortId = "ai_model", targetPortId = "ai_model", connectionType = "ai_model", displayOrder = 0),
        WorkflowConnection("shared_2", "m_shared", "ag2", "ai_model", sourcePortId = "ai_model", targetPortId = "ai_model", connectionType = "ai_model", displayOrder = 0),
      )

    // Attach all 12 additional AI_MODEL nodes to agent1 (proves >10 works with zero fixed cap)
    extraModels.forEachIndexed { idx, m ->
      val check = WorkflowGraphValidator.canAddConnection(nodes, conns, m.id, "ai_model", agent1.id, "ai_model")
      assertTrue("Expected no arbitrary cap on index $idx: ${check.exceptionOrNull()?.message}", check.isSuccess)
      conns += WorkflowConnection(
        "em_$idx",
        m.id,
        agent1.id,
        "ai_model",
        sourcePortId = "ai_model",
        targetPortId = "ai_model",
        connectionType = "ai_model",
        displayOrder = idx + 1,
        settings = AiModelConnectionSettings(role = AiModelRole.FALLBACK, priority = idx + 1),
      )
    }

    val validation = WorkflowEngine.validateWorkflow(nodes, conns)
    assertTrue(validation.issues.joinToString { it.message }, validation.passed)
  }

  @Test
  fun test5_and_test6_rejectsInvalidDuplicatesCyclesAndSafeNodeDeletionReindexes() {
    val trig = WorkflowNode("t1", WorkflowNodeType.TRIGGER_MANUAL, "Trigger")
    val mem = WorkflowNode("mem1", WorkflowNodeType.MEMORY, "Memory")
    val m1 = WorkflowNode("m1", WorkflowNodeType.AI_MODEL, "M1")
    val m2 = WorkflowNode("m2", WorkflowNodeType.AI_MODEL, "M2")
    val agent = WorkflowNode("ag1", WorkflowNodeType.AI_AGENT, "Agent")
    val nodes = listOf(trig, mem, m1, m2, agent)

    // Incompatible ports: Memory cannot wire into AI Model input port on Agent
    val badPort = WorkflowGraphValidator.canAddConnection(nodes, emptyList(), mem.id, "ai_memory", agent.id, "ai_model")
    assertTrue(badPort.isFailure)

    // Self loop rejected
    val selfLoop = WorkflowGraphValidator.canAddConnection(nodes, emptyList(), m1.id, "ai_model", m1.id, "ai_model")
    assertTrue(selfLoop.isFailure)

    val existing =
      listOf(
        WorkflowConnection("f1", "t1", "ag1", "main", sourcePortId = "main", targetPortId = "main", connectionType = "sequential"),
        WorkflowConnection("c1", "m1", "ag1", "ai_model", sourcePortId = "ai_model", targetPortId = "ai_model", connectionType = "ai_model", displayOrder = 0),
        WorkflowConnection("c2", "m2", "ag1", "ai_model", sourcePortId = "ai_model", targetPortId = "ai_model", connectionType = "ai_model", displayOrder = 1),
      )

    // Duplicate port-pair rejected
    val dupCheck = WorkflowGraphValidator.canAddConnection(nodes, existing, "m1", "ai_model", "ag1", "ai_model")
    assertTrue(dupCheck.isFailure)

    // Cycle rejected
    val cycleCheck = WorkflowGraphValidator.canAddConnection(nodes, existing, "ag1", "main", "t1", "main")
    assertTrue(cycleCheck.isFailure)

    // Safe delete removes m1 edge cleanly and reindexes m2 -> displayOrder 0
    val (remNodes, remConns) = WorkflowGraphValidator.removeNodeSafely("m1", nodes, existing)
    assertFalse(remNodes.any { it.id == "m1" })
    val m2Edge = remConns.first { it.sourceId == "m2" && it.targetId == "ag1" }
    assertEquals(0, m2Edge.displayOrder)
  }

  @Test
  fun subAgentTypedEdgeCanConnectAndAgentDelegationUsesChildModel() = runTest {
    val parent = WorkflowNode("parent", WorkflowNodeType.AI_AGENT, "Coordinator", configSummary = "Delegate this task")
    val child = WorkflowNode("child", WorkflowNodeType.AI_AGENT, "Researcher", configSummary = "Independent task")
    val parentModel = WorkflowNode("pm", WorkflowNodeType.AI_MODEL, "Coordinator Model", configJson = """{"aiModelConfigId":"cfg_parent"}""")
    val childModel = WorkflowNode("cm", WorkflowNodeType.AI_MODEL, "Research Model", configJson = """{"aiModelConfigId":"cfg_child"}""")
    val subAgentCompatibility = WorkflowGraphValidator.canAddConnection(
      nodes = listOf(parent, child, parentModel, childModel),
      existingConnections = emptyList(),
      sourceId = child.id,
      sourcePortId = "ai_agent",
      targetId = parent.id,
      targetPortId = "ai_agent",
    )
    assertTrue(subAgentCompatibility.exceptionOrNull()?.message.orEmpty(), subAgentCompatibility.isSuccess)
    val edges = listOf(
      WorkflowConnection("pm-edge", parentModel.id, parent.id, "ai_model", sourcePortId = "ai_model", targetPortId = "ai_model", connectionType = "ai_model"),
      WorkflowConnection("cm-edge", childModel.id, child.id, "ai_model", sourcePortId = "ai_model", targetPortId = "ai_model", connectionType = "ai_model"),
      WorkflowConnection("agent-edge", child.id, parent.id, "ai_agent", sourcePortId = "ai_agent", targetPortId = "ai_agent", connectionType = "ai_agent"),
    )
    val models = listOf(
      AiModelConfig(id = "cfg_parent", mode = AiConnectionMode.CUSTOM, providerId = "openai", modelName = "parent-model", hasKey = true, status = AiModelConnectionStatus.CONNECTED),
      AiModelConfig(id = "cfg_child", mode = AiConnectionMode.CUSTOM, providerId = "openai", modelName = "child-model", hasKey = true, status = AiModelConnectionStatus.CONNECTED),
    )
    var parentDelegated = false
    val delegate = FakeModelDelegate { cfg, _, _, _, _ ->
      Result.success(AiGenerationResponse(
        text = when (cfg.id) {
          "cfg_child" -> "Research complete"
          "cfg_parent" -> if (!parentDelegated) {
            parentDelegated = true
            """{"agentCall":{"name":"Researcher","task":"Find the key facts"}}"""
          } else "Coordinator complete"
          else -> "Unexpected model"
        },
        modelUsed = cfg.modelName,
        latencyMs = 1L,
      ))
    }
    val result = AiAgentExecutionRuntime.executeAgentNode(
      agentNode = parent,
      nodes = listOf(parent, child, parentModel, childModel),
      connections = edges,
      configuredModels = models,
      mcpServers = emptyList(),
      selectedMcpToolIds = emptySet(),
      workspaceId = "ws-subagent",
      userId = "user-subagent",
      contextValues = emptyMap(),
      approvalPolicy = ApprovalPolicyConfig(mode = ApprovalMode.AUTO),
      approvedNodeIds = emptySet(),
      modelDelegate = delegate,
      toolDelegate = FakeToolDelegate(),
      enforceApprovalGate = false,
    )
    assertEquals(ExecutionStatus.SUCCEEDED, result.status)
    assertEquals("Coordinator complete", result.outputText)
    assertEquals(listOf("cfg_parent", "cfg_child", "cfg_parent"), delegate.recordedCalls.map { it.first.id })
  }

  @Test
  fun test7_perConnectionParameterOverridesDoNotMutateSharedNodeOrSiblings() = runTest {
    val trig = WorkflowNode("t1", WorkflowNodeType.TRIGGER_MANUAL, "Start")
    val sharedModel =
      WorkflowNode(
        id = "m_shared",
        type = WorkflowNodeType.AI_MODEL,
        label = "Shared Model",
        configJson = JSONObject().put("aiModelConfigId", "cfg_shared").put("parameters", AiModelParameters(temperature = 0.5f, maxTokens = 1000).toJson()).toString(),
      )
    val agentA = WorkflowNode("ag_a", WorkflowNodeType.AI_AGENT, "Deterministic Agent", configSummary = "Extract JSON")
    val agentB = WorkflowNode("ag_b", WorkflowNodeType.AI_AGENT, "Creative Agent", configSummary = "Write copy")
    val cfgShared = AiModelConfig(id = "cfg_shared", mode = AiConnectionMode.CUSTOM, providerId = "openai", modelName = "gpt-4o", resolvedProviderName = "OpenAI", hasKey = true, status = AiModelConnectionStatus.CONNECTED)

    val edgeA =
      WorkflowConnection(
        id = "e_a",
        sourceId = "m_shared",
        targetId = "ag_a",
        sourcePortId = "ai_model",
        targetPortId = "ai_model",
        connectionType = "ai_model",
        settings = AiModelConnectionSettings(parameterOverrides = AiModelParameters(temperature = 0.05f, jsonMode = true)),
      )
    val edgeB =
      WorkflowConnection(
        id = "e_b",
        sourceId = "m_shared",
        targetId = "ag_b",
        sourcePortId = "ai_model",
        targetPortId = "ai_model",
        connectionType = "ai_model",
        settings = AiModelConnectionSettings(parameterOverrides = AiModelParameters(temperature = 1.2f, jsonMode = false)),
      )

    val delegate =
      FakeModelDelegate(secretsAvailable = setOf("cfg_shared")) { cfg, _, _, _, _ ->
        Result.success(AiGenerationResponse(text = "ok", modelUsed = cfg.modelName, latencyMs = 1L))
      }

    AiAgentExecutionRuntime.executeAgentNode(
      agentNode = agentA,
      nodes = listOf(trig, sharedModel, agentA, agentB),
      connections = listOf(edgeA, edgeB),
      configuredModels = listOf(cfgShared),
      mcpServers = emptyList(),
      selectedMcpToolIds = emptySet(),
      workspaceId = "ws1",
      userId = "u1",
      contextValues = emptyMap(),
      approvalPolicy = ApprovalPolicyConfig(mode = ApprovalMode.AUTO),
      approvedNodeIds = setOf("ag_a", "ag_b"),
      modelDelegate = delegate,
      toolDelegate = FakeToolDelegate(),
      enforceApprovalGate = false,
    )
    AiAgentExecutionRuntime.executeAgentNode(
      agentNode = agentB,
      nodes = listOf(trig, sharedModel, agentA, agentB),
      connections = listOf(edgeA, edgeB),
      configuredModels = listOf(cfgShared),
      mcpServers = emptyList(),
      selectedMcpToolIds = emptySet(),
      workspaceId = "ws1",
      userId = "u1",
      contextValues = emptyMap(),
      approvalPolicy = ApprovalPolicyConfig(mode = ApprovalMode.AUTO),
      approvedNodeIds = setOf("ag_a", "ag_b"),
      modelDelegate = delegate,
      toolDelegate = FakeToolDelegate(),
      enforceApprovalGate = false,
    )

    assertEquals(0.05f, delegate.recordedCalls[0].second.temperature)
    assertEquals(true, delegate.recordedCalls[0].second.jsonMode)
    assertEquals(1.2f, delegate.recordedCalls[1].second.temperature)
    assertEquals(false, delegate.recordedCalls[1].second.jsonMode)
    assertEquals(0.5f, sharedModel.parsedModelParameters().temperature)
  }

  @Test
  fun test8_test9_test10_fallbackRetryableOnly_autoSelect_and_disabledSkipping() = runTest {
    val agent = WorkflowNode("ag1", WorkflowNodeType.AI_AGENT, "Agent", configSummary = "Respond", configJson = """{"routingPolicy":{"fallbackEnabled":true,"autoSelectModel":false,"requireApproval":false}}""")
    val mOff = WorkflowNode("m_off", WorkflowNodeType.AI_MODEL, "Disabled Model", enabled = false, configJson = """{"aiModelConfigId":"c0"}""")
    val m1 = WorkflowNode("m1", WorkflowNodeType.AI_MODEL, "Primary Model", configJson = """{"aiModelConfigId":"c1"}""")
    val m2 = WorkflowNode("m2", WorkflowNodeType.AI_MODEL, "Fallback Model", configJson = """{"aiModelConfigId":"c2"}""")

    val c0 = AiModelConfig(id = "c0", mode = AiConnectionMode.CUSTOM, providerId = "openai", modelName = "gpt-off", resolvedProviderName = "OpenAI", hasKey = true, status = AiModelConnectionStatus.CONNECTED)
    val c1 = AiModelConfig(id = "c1", mode = AiConnectionMode.CUSTOM, providerId = "openai", modelName = "gpt-primary", resolvedProviderName = "OpenAI", hasKey = true, status = AiModelConnectionStatus.CONNECTED, capabilities = setOf(AiCapability.CHAT))
    val c2 = AiModelConfig(id = "c2", mode = AiConnectionMode.CUSTOM, providerId = "gemini", modelName = "gemini-vision", resolvedProviderName = "Gemini", hasKey = true, status = AiModelConnectionStatus.CONNECTED, capabilities = setOf(AiCapability.CHAT, AiCapability.VISION))

    val edges =
      listOf(
        WorkflowConnection("e0", "m_off", "ag1", "ai_model", sourcePortId = "ai_model", targetPortId = "ai_model", connectionType = "ai_model", displayOrder = 0, enabled = true),
        WorkflowConnection("e1", "m1", "ag1", "ai_model", sourcePortId = "ai_model", targetPortId = "ai_model", connectionType = "ai_model", displayOrder = 1, enabled = true, settings = AiModelConnectionSettings(role = AiModelRole.PRIMARY)),
        WorkflowConnection("e2", "m2", "ag1", "ai_model", sourcePortId = "ai_model", targetPortId = "ai_model", connectionType = "ai_model", displayOrder = 2, enabled = true, settings = AiModelConnectionSettings(role = AiModelRole.VISION)),
      )

    // Retryable SocketTimeoutException triggers fallback to c2; m_off is skipped
    val retryDelegate =
      FakeModelDelegate(secretsAvailable = setOf("c0", "c1", "c2")) { cfg, _, _, _, _ ->
        if (cfg.id == "c1") Result.failure(SocketTimeoutException("Request timeout on c1"))
        else Result.success(AiGenerationResponse("Fallback answer", cfg.modelName, latencyMs = 1L))
      }
    val resRetry =
      AiAgentExecutionRuntime.executeAgentNode(
        agentNode = agent,
        nodes = listOf(agent, mOff, m1, m2),
        connections = edges,
        configuredModels = listOf(c0, c1, c2),
        mcpServers = emptyList(),
        selectedMcpToolIds = emptySet(),
        workspaceId = "ws",
        userId = "u",
        contextValues = emptyMap(),
        approvalPolicy = ApprovalPolicyConfig(mode = ApprovalMode.AUTO),
        approvedNodeIds = setOf("ag1"),
        modelDelegate = retryDelegate,
        toolDelegate = FakeToolDelegate(),
        enforceApprovalGate = false,
      )
    assertEquals(ExecutionStatus.SUCCEEDED, resRetry.status)
    assertEquals(listOf("c1", "c2"), retryDelegate.recordedCalls.map { it.first.id })
    assertTrue(resRetry.diagnostic?.fallbackUsed == true)
    assertEquals(listOf("Disabled Model"), resRetry.skippedDisabledConnections)

    // Non-retryable 401 stops immediately without fallback
    val authDelegate =
      FakeModelDelegate(secretsAvailable = setOf("c1", "c2")) { _, _, _, _, _ ->
        Result.failure(IllegalStateException("HTTP 401 invalid api key"))
      }
    val resAuthFail =
      AiAgentExecutionRuntime.executeAgentNode(
        agentNode = agent,
        nodes = listOf(agent, mOff, m1, m2),
        connections = edges,
        configuredModels = listOf(c0, c1, c2),
        mcpServers = emptyList(),
        selectedMcpToolIds = emptySet(),
        workspaceId = "ws",
        userId = "u",
        contextValues = emptyMap(),
        approvalPolicy = ApprovalPolicyConfig(mode = ApprovalMode.AUTO),
        approvedNodeIds = setOf("ag1"),
        modelDelegate = authDelegate,
        toolDelegate = FakeToolDelegate(),
        enforceApprovalGate = false,
      )
    assertEquals(ExecutionStatus.FAILED, resAuthFail.status)
    assertEquals(listOf("c1"), authDelegate.recordedCalls.map { it.first.id })

    // Opt-in autoSelectModel prioritizes VISION-capable model when VISION is required
    val autoAgent = agent.copy(configJson = """{"routingPolicy":{"autoSelectModel":true,"preferredRole":"vision","requireApproval":false}}""")
    val (autoCandidates, _) =
      AiAgentExecutionRuntime.resolveModelCandidates(
        agentNode = autoAgent,
        nodes = listOf(autoAgent, mOff, m1, m2),
        connections = edges,
        configuredModels = listOf(c0, c1, c2),
        routingPolicy = autoAgent.parsedAgentRoutingPolicy(),
        requiredCapability = AiCapability.VISION,
      )
    assertEquals("c2", autoCandidates.first().config.id)
  }

  @Test
  fun test11_test12_test13_test14_mcpValidation_memoryIsolation_approvalGate_and_secretRedaction() = runTest {
    val modelNode = WorkflowNode("m1", WorkflowNodeType.AI_MODEL, "Gemini", configJson = """{"aiModelConfigId":"c1"}""")
    val memNode = WorkflowNode("mem1", WorkflowNodeType.MEMORY, "Conv Memory", configJson = """{"namespace":"tickets","memoryMode":"read_write","retrievalLimit":5}""")
    val mcpNode = WorkflowNode("mcp1", WorkflowNodeType.MCP_TOOL, "CRM Lookup", integrationId = "srv1", endpointOrExpression = "crm_lookup")
    val agent = WorkflowNode("ag1", WorkflowNodeType.AI_AGENT, "Support Agent", configSummary = "Find customer", configJson = """{"routingPolicy":{"requireApproval":true,"fallbackEnabled":false}}""")
    val cfg = AiModelConfig(id = "c1", mode = AiConnectionMode.CUSTOM, providerId = "gemini", modelName = "gemini-2.5-flash", resolvedProviderName = "Gemini", hasKey = true, status = AiModelConnectionStatus.CONNECTED)

    val discoveredToolsList =
      listOf(
        mapOf<String, Any>(
          "name" to "crm_lookup",
          "description" to "Lookup CRM customer",
          "inputSchemaSummary" to """{"required":["customerId"]}""",
        )
      )
    val connectedMcp = McpServerConnection(serverId = "srv1", name = "CRM MCP", status = McpServerStatus.CONNECTED.wireValue, discoveredTools = discoveredToolsList, requiresApproval = true)
    val disconnectedMcp = connectedMcp.copy(status = McpServerStatus.ERROR.wireValue)

    val conns =
      listOf(
        WorkflowConnection("em", "m1", "ag1", "ai_model", sourcePortId = "ai_model", targetPortId = "ai_model", connectionType = "ai_model"),
        WorkflowConnection("emem", "mem1", "ag1", "ai_memory", sourcePortId = "ai_memory", targetPortId = "ai_memory", connectionType = "ai_memory"),
        WorkflowConnection("emcp", "mcp1", "ag1", "mcp_tool", sourcePortId = "mcp_tool", targetPortId = "mcp_tool", connectionType = "mcp_tool", settings = AiModelConnectionSettings(requiresApproval = true)),
      )

    // 1) Rejects DISCONNECTED MCP server
    val (_, disconnectedErrs) = AiAgentExecutionRuntime.resolveToolBindings(agent, listOf(agent, mcpNode), conns, listOf(disconnectedMcp), setOf("srv1::crm_lookup"))
    assertTrue(disconnectedErrs.first().contains("ERROR", ignoreCase = true))

    // 2) Rejects unselected MCP tool
    val (_, unselectedErrs) = AiAgentExecutionRuntime.resolveToolBindings(agent, listOf(agent, mcpNode), conns, listOf(connectedMcp), setOf("srv1::other_tool"))
    assertTrue(unselectedErrs.first().contains("not enabled", ignoreCase = true))

    // 3) Approval gate blocks before execution when not yet approved
    val modelDelegate =
      FakeModelDelegate(secretsAvailable = setOf("c1"), knownSecrets = listOf("sk-ant-topsecret-9999")) { config, _, turns, _, _ ->
        val txt =
          if (turns.size == 1) """{"toolCall":{"name":"crm_lookup","arguments":{"customerId":"cust_42"}}}"""
          else "Completed using CRM output"
        Result.success(AiGenerationResponse(txt, config.modelName, latencyMs = 1L))
      }
    val toolDelegate = FakeToolDelegate()

    val paused =
      AiAgentExecutionRuntime.executeAgentNode(
        agentNode = agent,
        nodes = listOf(agent, modelNode, memNode, mcpNode),
        connections = conns,
        configuredModels = listOf(cfg),
        mcpServers = listOf(connectedMcp),
        selectedMcpToolIds = setOf("srv1::crm_lookup"),
        workspaceId = "ws_a",
        userId = "user_1",
        contextValues = emptyMap(),
        approvalPolicy = ApprovalPolicyConfig(mode = ApprovalMode.AUTO),
        approvedNodeIds = emptySet(),
        modelDelegate = modelDelegate,
        toolDelegate = toolDelegate,
        enforceApprovalGate = true,
      )
    assertEquals(ExecutionStatus.WAITING, paused.status)
    assertTrue(modelDelegate.recordedCalls.isEmpty())

    // 4) Resuming with approval executes tool, writes workspace+user isolated memory
    val okRes =
      AiAgentExecutionRuntime.executeAgentNode(
        agentNode = agent,
        nodes = listOf(agent, modelNode, memNode, mcpNode),
        connections = conns,
        configuredModels = listOf(cfg),
        mcpServers = listOf(connectedMcp),
        selectedMcpToolIds = setOf("srv1::crm_lookup"),
        workspaceId = "ws_a",
        userId = "user_1",
        contextValues = emptyMap(),
        approvalPolicy = ApprovalPolicyConfig(mode = ApprovalMode.AUTO),
        approvedNodeIds = setOf("ag1"),
        modelDelegate = modelDelegate,
        toolDelegate = toolDelegate,
        enforceApprovalGate = true,
      )
    assertEquals(ExecutionStatus.SUCCEEDED, okRes.status)
    assertEquals(1, toolDelegate.mcpCalls.size)
    assertTrue(AgentMemoryStore.readEntries("ws_a", "user_1", "tickets", 10, 30).isNotEmpty())
    assertTrue(AgentMemoryStore.readEntries("ws_a", "user_2", "tickets", 10, 30).isEmpty())
    assertTrue(AgentMemoryStore.readEntries("ws_b", "user_1", "tickets", 10, 30).isEmpty())

    // 5) Secret redaction strips raw keys from UI errors and exported WorkflowDocument JSON
    val sanitizedErr = AiProviderRegistry.sanitizeErrorForUi("Failed Authorization: Bearer sk-ant-topsecret-9999", listOf("sk-ant-topsecret-9999"))
    assertFalse(sanitizedErr.contains("sk-ant-topsecret-9999"))
    val doc =
      WorkflowDocument(
        workflowId = "wf_sec",
        name = "Secret Test",
        nodes = listOf(agent.copy(extraFields = mapOf("apiKey" to "AIzaSyLeak123456789012345")).toFirestoreMap()),
        connections = listOf(conns.first().copy(extraFields = mapOf("accessToken" to "tok_leak_999")).toFirestoreMap()),
      )
    val rawExport = doc.toJson().toString()
    assertFalse(rawExport.contains("AIzaSyLeak123456789012345"))
    assertFalse(rawExport.contains("tok_leak_999"))
  }
}
