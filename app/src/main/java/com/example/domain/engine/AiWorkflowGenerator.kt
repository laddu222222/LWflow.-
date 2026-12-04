package com.example.domain.engine

import android.util.Log
import com.example.data.remote.ai.AiAttachmentPayload
import com.example.data.remote.ai.AiCatalogModel
import com.example.data.remote.ai.AiChatTurn
import com.example.data.remote.ai.AiModelService
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiProtocol
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.WorkflowConnection
import com.example.domain.model.WorkflowDocument
import com.example.domain.model.WorkflowExecution
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import com.example.domain.model.WorkflowValidationResult
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class EnhancedPromptResult(
  val originalPrompt: String,
  val structuredPrompt: String,
  val triggerSummary: String,
  val actionsSummary: String,
  val assumptions: List<String>,
  val clarificationQuestion: String? = null,
  val isAiGenerated: Boolean = false,
  val sourceNote: String = "Structured Prompt Enhancer",
)

data class GeneratedWorkflowProposal(
  val proposalId: String = UUID.randomUUID().toString(),
  val title: String,
  val description: String,
  val requestedPrompt: String,
  val modelUsed: String,
  val requiredAppIds: List<String>,
  val nodes: List<WorkflowNode>,
  val connections: List<WorkflowConnection>,
  val validation: WorkflowValidationResult,
  val testPlan: List<String> = emptyList(),
  val clarificationQuestion: String? = null,
  val isAiGenerated: Boolean = false,
  val sourceNote: String = "",
  val createdAtEpochMs: Long = System.currentTimeMillis(),
) {
  fun toJson(): JSONObject =
    JSONObject().apply {
      put("proposalId", proposalId)
      put("title", title)
      put("description", description)
      put("requestedPrompt", requestedPrompt)
      put("modelUsed", modelUsed)
      put("requiredAppIds", JSONArray(requiredAppIds))
      put(
        "nodes",
        JSONArray().apply {
          nodes.forEach { n ->
            put(
              JSONObject()
                .put("id", n.id)
                .put("type", n.type.wireValue)
                .put("label", n.label)
                .put("integrationId", n.integrationId)
                .put("configSummary", n.configSummary)
                .put("endpointOrExpression", n.endpointOrExpression)
                .put("payloadTemplate", n.payloadTemplate)
                .put("posX", n.posX.toDouble())
                .put("posY", n.posY.toDouble())
                .put("timeoutMs", n.timeoutMs)
                .put("retryCount", n.retryCount)
                .put("continueOnError", n.continueOnError)
            )
          }
        },
      )
      put(
        "connections",
        JSONArray().apply {
          connections.forEach { e ->
            put(
              JSONObject()
                .put("id", e.id)
                .put("sourceId", e.sourceId)
                .put("targetId", e.targetId)
                .put("branchLabel", e.branchLabel)
            )
          }
        },
      )
      put(
        "validationIssues",
        JSONArray().apply {
          validation.issues.forEach { issue ->
            put(
              JSONObject()
                .put("nodeId", issue.nodeId ?: JSONObject.NULL)
                .put("message", issue.message)
                .put("isBlocking", issue.isBlocking)
            )
          }
        },
      )
      put("testPlan", JSONArray(testPlan))
      if (!clarificationQuestion.isNullOrBlank()) put("clarificationQuestion", clarificationQuestion)
      put("isAiGenerated", isAiGenerated)
      put("sourceNote", sourceNote)
      put("createdAtEpochMs", createdAtEpochMs)
    }

  companion object {
    fun fromJson(obj: JSONObject): GeneratedWorkflowProposal {
      val appIdsArr = obj.optJSONArray("requiredAppIds") ?: JSONArray()
      val requiredAppIds = buildList {
        for (i in 0 until appIdsArr.length()) {
          appIdsArr.optString(i).takeIf { it.isNotBlank() }?.let { add(it) }
        }
      }
      val nodesArr = obj.optJSONArray("nodes") ?: JSONArray()
      val nodes = buildList {
        for (i in 0 until nodesArr.length()) {
          val n = nodesArr.optJSONObject(i) ?: continue
          add(
            WorkflowNode(
              id = n.optString("id").ifBlank { "node_${i + 1}" },
              type = WorkflowNodeType.fromWire(n.optString("type")),
              label = n.optString("label").ifBlank { "Step ${i + 1}" },
              integrationId = n.optString("integrationId"),
              configSummary = n.optString("configSummary"),
              endpointOrExpression = n.optString("endpointOrExpression"),
              payloadTemplate = n.optString("payloadTemplate").ifBlank { "{}" },
              posX = n.optDouble("posX", 80.0).toFloat(),
              posY = n.optDouble("posY", 80.0 + i * 140.0).toFloat(),
              timeoutMs = n.optInt("timeoutMs", 30000),
              retryCount = n.optInt("retryCount", 0),
              continueOnError = n.optBoolean("continueOnError", false),
            )
          )
        }
      }
      val edgesArr = obj.optJSONArray("connections") ?: JSONArray()
      val connections = buildList {
        for (i in 0 until edgesArr.length()) {
          val e = edgesArr.optJSONObject(i) ?: continue
          add(
            WorkflowConnection(
              id = e.optString("id").ifBlank { "edge_${i + 1}" },
              sourceId = e.optString("sourceId"),
              targetId = e.optString("targetId"),
              branchLabel = e.optString("branchLabel").ifBlank { "main" },
            )
          )
        }
      }
      val issuesArr = obj.optJSONArray("validationIssues") ?: JSONArray()
      val issues = buildList {
        for (i in 0 until issuesArr.length()) {
          val iss = issuesArr.optJSONObject(i) ?: continue
          add(
            com.example.domain.model.WorkflowValidationIssue(
              nodeId = iss.optString("nodeId").takeIf { it.isNotBlank() && it != "null" },
              message = iss.optString("message"),
              isBlocking = iss.optBoolean("isBlocking", true),
            )
          )
        }
      }
      val testPlanArr = obj.optJSONArray("testPlan") ?: JSONArray()
      val testPlan = buildList {
        for (i in 0 until testPlanArr.length()) {
          testPlanArr.optString(i).takeIf { it.isNotBlank() }?.let { add(it) }
        }
      }
      return GeneratedWorkflowProposal(
        proposalId = obj.optString("proposalId").ifBlank { UUID.randomUUID().toString() },
        title = obj.optString("title").ifBlank { "AI Workflow" },
        description = obj.optString("description"),
        requestedPrompt = obj.optString("requestedPrompt"),
        modelUsed = obj.optString("modelUsed"),
        requiredAppIds = requiredAppIds,
        nodes = nodes,
        connections = connections,
        validation = WorkflowValidationResult(issues = issues),
        testPlan = testPlan,
        clarificationQuestion = obj.optString("clarificationQuestion").takeIf { it.isNotBlank() && it != "null" },
        isAiGenerated = obj.optBoolean("isAiGenerated", false),
        sourceNote = obj.optString("sourceNote"),
        createdAtEpochMs = obj.optLong("createdAtEpochMs", System.currentTimeMillis()),
      )
    }

    fun fromJsonStringOrNull(raw: String?): GeneratedWorkflowProposal? =
      raw?.takeIf { it.isNotBlank() }?.let { runCatching { fromJson(JSONObject(it)) }.getOrNull() }
  }
}

data class AiConversationMessage(
  val id: String = UUID.randomUUID().toString(),
  val isUser: Boolean,
  val text: String,
  val attachments: List<String> = emptyList(),
  val attachmentPayloads: List<AiAttachmentPayload> = emptyList(),
  val proposal: GeneratedWorkflowProposal? = null,
  val isError: Boolean = false,
  val isStreaming: Boolean = false,
  val failedPrompt: String? = null,
  val timestamp: Long = System.currentTimeMillis(),
)

data class AiErrorDiagnosis(
  val executionId: String,
  val workflowId: String,
  val errorCategory: String,
  val plainLanguageSummary: String,
  val likelyRootCause: String,
  val recommendedFix: String,
  val proposedNodePatchSummary: String,
  val requiresUserReauth: Boolean,
  val safeToRetry: Boolean,
  val isAiGenerated: Boolean,
  val targetNodeId: String? = null,
  val suggestedEndpoint: String? = null,
  val suggestedPayloadTemplate: String? = null,
  val suggestedConfigSummary: String? = null,
)

data class AiWorkflowEditResult(
  val summary: String,
  val nodes: List<WorkflowNode>,
  val connections: List<WorkflowConnection>,
  val validation: WorkflowValidationResult,
  val modelUsed: String,
)

object AiWorkflowGenerator {
  private const val TAG = "AiWorkflowGenerator"

  private fun extractJsonObject(raw: String): JSONObject =
    when (val inspection = WorkflowJsonValidation.inspectJsonObject(raw)) {
      is JsonObjectInspection.Complete -> inspection.json
      is JsonObjectInspection.Truncated ->
        throw SafeWorkflowAiException(
          userMessage = "The AI response was cut off before completing the workflow JSON. Please try again.",
          diagnosticReason = "Truncated JSON: ${inspection.reason}",
        )
      is JsonObjectInspection.Invalid ->
        throw SafeWorkflowAiException(inspection.reason)
    }

  suspend fun enhancePromptWithAi(
    aiModelService: AiModelService,
    models: List<AiModelConfig>,
    input: String,
    preferredModel: String? = null,
    privacyRedactionEnabled: Boolean = true,
    liveCatalog: List<AiCatalogModel> = emptyList(),
    liveCatalogBaseUrl: String = "",
    liveCatalogProtocol: AiProtocol? = null,
  ): Result<EnhancedPromptResult> {
    val clean = sanitizePromptText(input.trim(), privacyRedactionEnabled)
    if (clean.isEmpty()) {
      return Result.failure(IllegalArgumentException("Enter a prompt draft before enhancing."))
    }
    val resolvedModel =
      WorkflowJsonValidation.verifyChatModelForWorkflow(
        aiModelService = aiModelService,
        models = models,
        preferredModel = preferredModel,
        liveCatalog = liveCatalog,
        liveCatalogBaseUrl = liveCatalogBaseUrl,
        liveCatalogProtocol = liveCatalogProtocol,
      ).getOrElse { return Result.failure(it) }

    val systemPrompt =
      """
      You are LWflow's AI Prompt Enhancer. Rewrite the user's automation idea into a clear, safe, structured workflow specification.
      Never invent email addresses, chat IDs, URLs, credentials, or permissions.
      Return ONLY valid JSON with keys:
      {
        "structuredPrompt": "string",
        "triggerSummary": "string",
        "actionsSummary": "string",
        "assumptions": ["string"],
        "clarificationQuestion": "string or null"
      }
      """.trimIndent()

    return try {
      val (modelUsed, enhanced) =
        WorkflowJsonValidation.generateValidatedJsonWithRecovery(
          aiModelService = aiModelService,
          models = models,
          resolvedModel = resolvedModel,
          systemPrompt = systemPrompt,
          userPrompt = "Rewrite and structure this workflow request without deleting user intent:\n\"\"\"$clean\"\"\"",
          responseJsonSchema = WorkflowJsonValidation.promptEnhanceResponseSchema(),
          initialMaxTokens = 1800,
          temperature = 0.2f,
        ) { jsonSlice ->
          parseEnhancedPromptJson(clean, jsonSlice, resolvedModel.modelName)
        }.getOrElse { return Result.failure(it) }

      Result.success(enhanced.copy(sourceNote = "Enhanced by $modelUsed"))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Prompt enhancement failed for ${resolvedModel.modelName}", e)
      Result.failure(
        SafeWorkflowAiException(WorkflowJsonValidation.formatSafeUserError(e), e.localizedMessage.orEmpty(), e)
      )
    }
  }

  suspend fun generateWorkflowProposalWithAi(
    aiModelService: AiModelService,
    models: List<AiModelConfig>,
    prompt: String,
    preferredModel: String? = null,
    connectedAccounts: List<ConnectedAccount>,
    attachments: List<String> = emptyList(),
    privacyRedactionEnabled: Boolean = true,
    liveCatalog: List<AiCatalogModel> = emptyList(),
    liveCatalogBaseUrl: String = "",
    liveCatalogProtocol: AiProtocol? = null,
  ): Result<GeneratedWorkflowProposal> {
    val clean = sanitizePromptText(prompt.trim(), privacyRedactionEnabled)
    if (clean.isEmpty()) {
      return Result.failure(IllegalArgumentException("Describe a workflow first."))
    }
    val resolvedModel =
      WorkflowJsonValidation.verifyChatModelForWorkflow(
        aiModelService = aiModelService,
        models = models,
        preferredModel = preferredModel,
        liveCatalog = liveCatalog,
        liveCatalogBaseUrl = liveCatalogBaseUrl,
        liveCatalogProtocol = liveCatalogProtocol,
      ).getOrElse { return Result.failure(it) }

    val connectedIds = connectedAccounts.map { it.integrationId }.distinct().joinToString(", ").ifBlank { "none" }
    val supportedIntegrationIds =
      WorkflowJsonValidation.supportedIntegrationIds(connectedAccounts).sorted().joinToString(", ")
    val attachContext =
      if (attachments.isNotEmpty()) "\nAttached references: ${attachments.joinToString(", ")}" else ""
    val allowedNodeTypes = WorkflowNodeType.entries.joinToString(", ") { it.wireValue }
    val systemPrompt =
      """
      You are LWflow's AI Workflow Architect. Convert natural-language requests into a valid directed automation pipeline JSON.
      Always start step 1 with a trigger_* type. Keep endpoint URLs HTTPS-only and never fabricate secret tokens.
      Allowed nodeType values: $allowedNodeTypes
      Supported integrationId values (or "" for built-in logic/transform/trigger steps): $supportedIntegrationIds
      Return ONLY one complete, valid JSON object matching:
      {
        "title": "string",
        "description": "string",
        "requiredAppIds": ["string"],
        "steps": [
          {
            "id": "node_1",
            "label": "string",
            "nodeType": "trigger_manual",
            "integrationId": "",
            "configSummary": "string",
            "endpointOrExpression": "string",
            "payloadTemplate": "{}"
          }
        ],
        "testPlan": ["string"],
        "clarificationQuestion": "string or null"
      }
      """.trimIndent()

    return try {
      val (modelUsed, parsedProposal) =
        WorkflowJsonValidation.generateValidatedJsonWithRecovery(
          aiModelService = aiModelService,
          models = models,
          resolvedModel = resolvedModel,
          systemPrompt = systemPrompt,
          userPrompt = "User goal: $clean$attachContext\nConnected workspace apps: $connectedIds\nReturn an executable multi-step LWflow pipeline JSON.",
          responseJsonSchema = WorkflowJsonValidation.workflowProposalResponseSchema(),
          initialMaxTokens = 4096,
          temperature = 0.2f,
        ) { jsonSlice ->
          parseWorkflowProposalJson(
            originalPrompt = clean,
            modelId = resolvedModel.modelName,
            jsonRaw = jsonSlice,
            connectedAccounts = connectedAccounts,
          )
        }.getOrElse { return Result.failure(it) }

      Result.success(
        parsedProposal.copy(
          modelUsed = modelUsed,
          sourceNote = "Generated by $modelUsed",
        )
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Workflow generation failed for ${resolvedModel.modelName}", e)
      Result.failure(
        SafeWorkflowAiException(WorkflowJsonValidation.formatSafeUserError(e), e.localizedMessage.orEmpty(), e)
      )
    }
  }

  suspend fun diagnoseExecutionWithAi(
    aiModelService: AiModelService,
    models: List<AiModelConfig>,
    execution: WorkflowExecution,
    workflow: WorkflowDocument?,
    preferredModel: String? = null,
    privacyRedactionEnabled: Boolean = true,
    liveCatalog: List<AiCatalogModel> = emptyList(),
    liveCatalogBaseUrl: String = "",
    liveCatalogProtocol: AiProtocol? = null,
  ): Result<AiErrorDiagnosis> {
    val resolvedModel =
      WorkflowJsonValidation.verifyChatModelForWorkflow(
        aiModelService = aiModelService,
        models = models,
        preferredModel = preferredModel,
        liveCatalog = liveCatalog,
        liveCatalogBaseUrl = liveCatalogBaseUrl,
        liveCatalogProtocol = liveCatalogProtocol,
      ).getOrElse { return Result.failure(it) }
    val stepsSummary =
      execution.parsedNodeResults().joinToString("\n") { step ->
        val err = sanitizePromptText(step.errorMessage ?: "none", privacyRedactionEnabled)
        "- ${step.nodeLabel} (${step.nodeType}): status=${step.status}, err=$err"
      }
    val errSummary = sanitizePromptText(execution.errorSummary ?: "Unknown failure", privacyRedactionEnabled)
    val systemPrompt =
      """
      You diagnose failed LWflow workflow runs safely. Never fabricate API keys or passwords.
      Return ONLY valid JSON with keys:
      {
        "errorCategory": "string",
        "plainLanguageSummary": "string",
        "likelyRootCause": "string",
        "recommendedFix": "string",
        "proposedNodePatchSummary": "string",
        "targetNodeId": "string or null",
        "suggestedEndpoint": "string or null",
        "suggestedPayloadTemplate": "string or null",
        "suggestedConfigSummary": "string or null",
        "requiresUserReauth": false,
        "safeToRetry": true
      }
      """.trimIndent()

    return try {
      val (_, diagnosis) =
        WorkflowJsonValidation.generateValidatedJsonWithRecovery(
          aiModelService = aiModelService,
          models = models,
          resolvedModel = resolvedModel,
          systemPrompt = systemPrompt,
          userPrompt =
            """
            Workflow: ${execution.workflowName} (id=${execution.workflowId}, version=${workflow?.version ?: 1})
            Execution Status: ${execution.status}
            Error Summary: $errSummary
            Steps:
            $stepsSummary
            """.trimIndent(),
          responseJsonSchema = WorkflowJsonValidation.errorDiagnosisResponseSchema(),
          initialMaxTokens = 1800,
          temperature = 0.1f,
        ) { jsonSlice ->
          parseErrorDiagnosisJson(execution, jsonSlice)
        }.getOrElse { return Result.failure(it) }

      Result.success(diagnosis)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "AI error diagnosis failed for ${resolvedModel.modelName}", e)
      Result.failure(
        SafeWorkflowAiException(WorkflowJsonValidation.formatSafeUserError(e), e.localizedMessage.orEmpty(), e)
      )
    }
  }

  internal fun parseEnhancedPromptJson(
    originalPrompt: String,
    jsonRaw: String,
    modelId: String,
  ): EnhancedPromptResult {
    val json = extractJsonObject(jsonRaw)
    val assumptionsArr = json.optJSONArray("assumptions")
    val assumptions =
      buildList {
        if (assumptionsArr != null) {
          for (i in 0 until assumptionsArr.length()) {
            val s = assumptionsArr.optString(i).trim()
            if (s.isNotEmpty()) add(s)
          }
        }
      }
    val clarification = json.optString("clarificationQuestion").trim().takeIf { it.isNotEmpty() && it != "null" }
    return EnhancedPromptResult(
      originalPrompt = originalPrompt,
      structuredPrompt = json.optString("structuredPrompt").ifBlank { originalPrompt },
      triggerSummary = json.optString("triggerSummary").ifBlank { "Trigger Event" },
      actionsSummary = json.optString("actionsSummary").ifBlank { "Process and deliver result" },
      assumptions = assumptions,
      clarificationQuestion = clarification,
      isAiGenerated = true,
      sourceNote = "Enhanced by $modelId",
    )
  }

  internal fun parseWorkflowProposalJson(
    originalPrompt: String,
    modelId: String,
    jsonRaw: String,
    connectedAccounts: List<ConnectedAccount>,
  ): GeneratedWorkflowProposal {
    val json = extractJsonObject(jsonRaw)
    val title = json.optString("title").trim().ifBlank { "AI Automation Draft" }
    val description = json.optString("description").trim().ifBlank { originalPrompt }
    val supportedIntegrations = WorkflowJsonValidation.supportedIntegrationIds(connectedAccounts)
    val reqAppsArr = json.optJSONArray("requiredAppIds")
    val requiredApps =
      buildList {
        if (reqAppsArr != null) {
          for (i in 0 until reqAppsArr.length()) {
            val normalized =
              WorkflowJsonValidation.normalizeAndValidateIntegrationId(
                rawIntegrationId = reqAppsArr.optString(i),
                supportedIds = supportedIntegrations,
                contextLabel = "requiredAppIds",
              )
            if (normalized.isNotEmpty()) add(normalized)
          }
        }
      }.distinct()

    val testPlanArr = json.optJSONArray("testPlan")
    val testPlan =
      buildList {
        if (testPlanArr != null) {
          for (i in 0 until testPlanArr.length()) {
            val t = testPlanArr.optString(i).trim()
            if (t.isNotEmpty()) add(t)
          }
        }
      }

    val stepsArr = json.optJSONArray("steps")
    val nodes = mutableListOf<WorkflowNode>()
    val seenNodeIds = mutableSetOf<String>()
    if (stepsArr != null) {
      for (i in 0 until stepsArr.length().coerceAtMost(20)) {
        val obj = stepsArr.optJSONObject(i) ?: continue
        var type =
          WorkflowJsonValidation.resolveRegisteredNodeType(
            rawNodeType = obj.optString("nodeType"),
            rawCatalogId = obj.optString("catalogId"),
          )
        if (i == 0 && !type.isTrigger) {
          type = WorkflowNodeType.TRIGGER_MANUAL
        }
        val baseId = obj.optString("id").trim().ifBlank { "node_${i + 1}" }
        val id = if (seenNodeIds.add(baseId)) baseId else "${baseId}_${i + 1}".also { seenNodeIds.add(it) }
        val label = obj.optString("label").trim().ifBlank { type.label }
        val integrationId =
          WorkflowJsonValidation.normalizeAndValidateIntegrationId(
            rawIntegrationId = obj.optString("integrationId"),
            supportedIds = supportedIntegrations,
            contextLabel = "step '$label'",
          )
        nodes +=
          WorkflowNode(
            id = id,
            type = type,
            label = label,
            integrationId = integrationId,
            configSummary = obj.optString("configSummary").trim(),
            endpointOrExpression = obj.optString("endpointOrExpression").trim(),
            payloadTemplate = obj.optString("payloadTemplate").trim().ifBlank { "{}" },
            posX = 80f,
            posY = 80f + i * 130f,
          )
      }
    }

    if (nodes.isEmpty()) {
      throw SafeWorkflowAiException("The AI model returned a workflow without valid executable steps. Please try again.")
    }

    val edges =
      (0 until nodes.lastIndex).map { idx ->
        WorkflowConnection(
          id = "edge_${idx + 1}_${idx + 2}",
          sourceId = nodes[idx].id,
          targetId = nodes[idx + 1].id,
        )
      }

    val validation = WorkflowEngine.validateWorkflow(nodes, edges)
    val clarification = json.optString("clarificationQuestion").trim().takeIf { it.isNotEmpty() && it != "null" }

    return GeneratedWorkflowProposal(
      title = title,
      description = description,
      requestedPrompt = originalPrompt,
      modelUsed = modelId,
      requiredAppIds = requiredApps,
      nodes = nodes,
      connections = edges,
      validation = validation,
      testPlan = testPlan,
      clarificationQuestion = clarification,
      isAiGenerated = true,
      sourceNote = "Generated by $modelId",
    )
  }

  internal fun parseErrorDiagnosisJson(
    execution: WorkflowExecution,
    jsonRaw: String,
  ): AiErrorDiagnosis {
    val json = extractJsonObject(jsonRaw)
    return AiErrorDiagnosis(
      executionId = execution.executionId,
      workflowId = execution.workflowId,
      errorCategory = json.optString("errorCategory").ifBlank { "API Error" },
      plainLanguageSummary = json.optString("plainLanguageSummary").ifBlank {
        execution.errorSummary ?: "The workflow stopped on an unexpected error."
      },
      likelyRootCause = json.optString("likelyRootCause").ifBlank { "Downstream request or token check failed." },
      recommendedFix = json.optString("recommendedFix").ifBlank { "Review failing node configuration and retry." },
      proposedNodePatchSummary = json.optString("proposedNodePatchSummary").ifBlank {
        "Add an Error Handler fallback and validate connection credentials."
      },
      requiresUserReauth = json.optBoolean("requiresUserReauth", false),
      safeToRetry = json.optBoolean("safeToRetry", true),
      isAiGenerated = true,
      targetNodeId = json.optString("targetNodeId").trim().takeIf { it.isNotEmpty() && it != "null" },
      suggestedEndpoint = json.optString("suggestedEndpoint").trim().takeIf { it.isNotEmpty() && it != "null" },
      suggestedPayloadTemplate = json.optString("suggestedPayloadTemplate").trim().takeIf { it.isNotEmpty() && it != "null" },
      suggestedConfigSummary = json.optString("suggestedConfigSummary").trim().takeIf { it.isNotEmpty() && it != "null" },
    )
  }

  private fun heuristicDiagnosis(
    execution: WorkflowExecution,
    workflow: WorkflowDocument?,
    isAiGenerated: Boolean,
  ): AiErrorDiagnosis {
    val errLower = execution.errorSummary.orEmpty().lowercase()
    val isAuth = errLower.contains("401") || errLower.contains("403") || errLower.contains("auth") || errLower.contains("token")
    val isTimeout = errLower.contains("timeout") || errLower.contains("timed out")
    val category =
      when {
        isAuth -> "Authentication Error"
        isTimeout -> "Timeout Error"
        errLower.contains("http") -> "API Error"
        else -> "Execution Error"
      }
    return AiErrorDiagnosis(
      executionId = execution.executionId,
      workflowId = execution.workflowId,
      errorCategory = category,
      plainLanguageSummary =
        when {
          isAuth -> "LWflow could not complete '${execution.workflowName}' because a connected service authorization needs attention."
          isTimeout -> "LWflow timed out waiting for a remote response during '${execution.workflowName}'."
          else -> "LWflow encountered a step error in '${execution.workflowName}': ${execution.errorSummary ?: "Unknown error"}."
        },
      likelyRootCause = execution.errorSummary ?: "Step returned non-zero status.",
      recommendedFix =
        if (isAuth) "Open Credentials Vault or App Integration Hub to reconnect and refresh the authorized token."
        else "Attach a guarded Error Handler node and re-test '${workflow?.name ?: execution.workflowName}' in Test Preview.",
      proposedNodePatchSummary =
        if (isAuth) "Mark workflow draft for re-authorization check before activation."
        else "Append an Error Handler fallback branch for bounded error capture.",
      requiresUserReauth = isAuth,
      safeToRetry = !isAuth,
      isAiGenerated = isAiGenerated,
    )
  }

  fun enhancePrompt(input: String): EnhancedPromptResult {
    val clean = input.trim()
    val lower = clean.lowercase()

    val isEmailTelegram = (lower.contains("email") || lower.contains("gmail")) && lower.contains("telegram")
    val isSlackAlert = lower.contains("slack")
    val isSchedule = lower.contains("daily") || lower.contains("hour") || lower.contains("every") || lower.contains("schedule")

    val structured: String
    val trigger: String
    val actions: String
    val assumptions: MutableList<String> = mutableListOf()
    val clarification: String?

    if (isEmailTelegram) {
      structured = "Create an automation that detects each new incoming email from the configured Gmail account, extracts the sender, subject and message content, creates a concise 3-bullet AI summary using Gemini, and sends that summary to the connected Telegram channel. Prevent duplicate notifications, handle failed delivery with retry, and record execution results."
      trigger = "Gmail: On New Incoming Email (triggers in real-time)"
      actions = "1. Parse email metadata -> 2. Summarize with Gemini AI -> 3. Send Telegram Markdown message -> 4. Record audit trace"
      assumptions.add("Email account requires Gmail authorization in App Integration Hub.")
      assumptions.add("Telegram bot token and destination Chat ID must be configured.")
      clarification = "Which Telegram Chat ID or Channel should receive the email summaries?"
    } else if (isSlackAlert) {
      structured = "Automate incoming events and trigger a formatted Slack notification with AI analysis, structured metrics, and fallback alerts on failure."
      trigger = "App Event / Webhook trigger"
      actions = "1. Validate payload -> 2. AI assessment -> 3. Post to designated Slack channel"
      assumptions.add("Slack Bot OAuth connection required.")
      clarification = "Which Slack channel (#alerts, #general) should notifications be posted to?"
    } else if (isSchedule) {
      structured = "Execute a scheduled recurring task on a fixed cron schedule, fetch remote data via secure HTTPS/API, transform and synthesize with AI, then store and broadcast results."
      trigger = "Cron Schedule (e.g. 0 9 * * 1-5 for weekday mornings)"
      actions = "1. Schedule trigger -> 2. Fetch endpoint data -> 3. Synthesize with AI -> 4. Distribute report"
      assumptions.add("Data endpoints require HTTPS.")
      clarification = null
    } else {
      structured = "Build a robust trigger-to-action automation pipeline based on: '$clean'. Validate schema inputs, execute AI transformation with prompt guardrails, output to target endpoints, and handle errors gracefully."
      trigger = "Trigger event (Manual / Webhook / App Event)"
      actions = "1. Input capture -> 2. AI processing & data transformation -> 3. Output delivery -> 4. Audit log"
      assumptions.add("Safe test preview mode enabled.")
      clarification = if (clean.length < 15) "Could you provide more details about the starting trigger and destination app?" else null
    }

    return EnhancedPromptResult(
      originalPrompt = clean,
      structuredPrompt = structured,
      triggerSummary = trigger,
      actionsSummary = actions,
      assumptions = assumptions,
      clarificationQuestion = clarification,
      isAiGenerated = false,
      sourceNote = "Local Prompt Structure Builder",
    )
  }

  fun generateWorkflowProposal(
    prompt: String,
    modelUsed: String,
    connectedAccounts: List<ConnectedAccount>,
  ): GeneratedWorkflowProposal {
    val lower = prompt.lowercase()
    val isEmailTelegram = (lower.contains("email") || lower.contains("gmail")) && lower.contains("telegram")
    val isSlack = lower.contains("slack")
    val isPriceOrCrypto = lower.contains("price") || lower.contains("crypto") || lower.contains("bitcoin") || lower.contains("stock")

    val nodes = mutableListOf<WorkflowNode>()
    val connections = mutableListOf<WorkflowConnection>()
    val requiredApps = mutableListOf<String>()
    val title: String
    val description: String

    if (isEmailTelegram) {
      title = "Gmail to Telegram AI Summarizer"
      description = "Listens for incoming emails, generates an AI summary using Gemini, and forwards the alert to Telegram."
      requiredApps.addAll(listOf("gmail", "telegram", "gemini"))

      val n1 = WorkflowNode(
        id = "node_trigger_gmail",
        label = "New Email Trigger",
        type = WorkflowNodeType.TRIGGER_APP_EVENT,
        integrationId = "gmail",
        posX = 60f,
        posY = 60f,
        configSummary = "Gmail: on_new_message",
        endpointOrExpression = "gmail://events/inbox",
      )
      val n2 = WorkflowNode(
        id = "node_extract_body",
        label = "Extract Message Data",
        type = WorkflowNodeType.DATA_TRANSFORM,
        posX = 60f,
        posY = 180f,
        configSummary = "Extract sender, subject & text",
        payloadTemplate = "{\"sender\": \"{{input.from}}\", \"subject\": \"{{input.subject}}\", \"body\": \"{{input.body}}\"}",
      )
      val n3 = WorkflowNode(
        id = "node_ai_summarize",
        label = "Gemini AI Summarizer",
        type = WorkflowNodeType.AI_MODEL,
        integrationId = "gemini",
        posX = 60f,
        posY = 300f,
        configSummary = "Summarize email body into 3 bullet points with action items",
        payloadTemplate = "Summarize the following email concisely for a mobile alert.",
      )
      val n4 = WorkflowNode(
        id = "node_telegram_send",
        label = "Send Telegram Alert",
        type = WorkflowNodeType.ACTION_APP,
        integrationId = "telegram",
        posX = 60f,
        posY = 420f,
        configSummary = "Telegram Bot: sendMessage",
        endpointOrExpression = "https://api.telegram.org/bot/sendMessage",
        payloadTemplate = "{\"chat_id\": \"@alerts\", \"text\": \"New Email Summary\"}",
      )

      nodes.addAll(listOf(n1, n2, n3, n4))
      connections.add(WorkflowConnection("edge_1_2", n1.id, n2.id))
      connections.add(WorkflowConnection("edge_2_3", n2.id, n3.id))
      connections.add(WorkflowConnection("edge_3_4", n3.id, n4.id))
    } else if (isSlack) {
      title = "Intelligent Slack Escalation Pipeline"
      description = "Captures critical incidents, analyzes severity using AI, and routes formatted alerts to Slack."
      requiredApps.addAll(listOf("slack", "gemini"))

      val n1 = WorkflowNode(
        id = "node_webhook_in",
        label = "Incoming Alert Webhook",
        type = WorkflowNodeType.TRIGGER_WEBHOOK,
        posX = 60f,
        posY = 60f,
        configSummary = "Endpoint: /webhook/alerts",
        endpointOrExpression = "/webhook/v1/alerts",
      )
      val n2 = WorkflowNode(
        id = "node_triage_ai",
        label = "AI Incident Triage",
        type = WorkflowNodeType.AI_AGENT,
        integrationId = "gemini",
        posX = 60f,
        posY = 180f,
        configSummary = "Determine severity (P1/P2/P3) and generate resolution steps",
        payloadTemplate = "Triage incident payload: {{input.payload}}",
      )
      val n3 = WorkflowNode(
        id = "node_post_slack",
        label = "Post to Slack Channel",
        type = WorkflowNodeType.ACTION_APP,
        integrationId = "slack",
        posX = 60f,
        posY = 300f,
        configSummary = "Slack: chat.postMessage",
        endpointOrExpression = "https://slack.com/api/chat.postMessage",
        payloadTemplate = "{\"channel\": \"#incident-alerts\", \"text\": \"Incident Triage\"}",
      )
      nodes.addAll(listOf(n1, n2, n3))
      connections.add(WorkflowConnection("edge_1_2", n1.id, n2.id))
      connections.add(WorkflowConnection("edge_2_3", n2.id, n3.id))
    } else if (isPriceOrCrypto) {
      title = "Automated Price Watcher & Alert"
      description = "Polls market data periodically and triggers an alert when target threshold conditions are met."
      requiredApps.addAll(listOf("http", "gemini"))

      val n1 = WorkflowNode(
        id = "node_schedule_poll",
        label = "Hourly Schedule Trigger",
        type = WorkflowNodeType.TRIGGER_SCHEDULE,
        posX = 60f,
        posY = 60f,
        configSummary = "Every hour (0 * * * *)",
        endpointOrExpression = "0 * * * *",
      )
      val n2 = WorkflowNode(
        id = "node_fetch_ticker",
        label = "Fetch Market Price API",
        type = WorkflowNodeType.ACTION_HTTP,
        posX = 60f,
        posY = 180f,
        configSummary = "GET market price",
        endpointOrExpression = "https://api.coingecko.com/api/v3/simple/price?ids=bitcoin&vs_currencies=usd",
      )
      val n3 = WorkflowNode(
        id = "node_check_rule",
        label = "Check Threshold Rule",
        type = WorkflowNodeType.LOGIC_IF,
        posX = 60f,
        posY = 300f,
        configSummary = "IF price change > 2%",
        endpointOrExpression = "input.bitcoin.usd > 50000",
      )
      val n4 = WorkflowNode(
        id = "node_notify_summary",
        label = "AI Insight Notification",
        type = WorkflowNodeType.AI_MODEL,
        integrationId = "gemini",
        posX = 60f,
        posY = 420f,
        configSummary = "Generate market movement insight",
        payloadTemplate = "Summarize price trend for: {{price}}",
      )
      nodes.addAll(listOf(n1, n2, n3, n4))
      connections.add(WorkflowConnection("edge_1_2", n1.id, n2.id))
      connections.add(WorkflowConnection("edge_2_3", n2.id, n3.id))
      connections.add(WorkflowConnection("edge_3_4", n3.id, n4.id))
    } else {
      title = "Custom Automation: " + prompt.take(30).trim().capitalizeFirst()
      description = "AI-generated pipeline to automate: $prompt"
      requiredApps.add("gemini")

      val n1 = WorkflowNode(
        id = "node_start_trigger",
        label = "Start Automation Event",
        type = WorkflowNodeType.TRIGGER_MANUAL,
        posX = 60f,
        posY = 60f,
        configSummary = "Manual / On-Demand Trigger",
      )
      val n2 = WorkflowNode(
        id = "node_ai_process",
        label = "AI Process & Logic",
        type = WorkflowNodeType.AI_MODEL,
        integrationId = "gemini",
        posX = 60f,
        posY = 180f,
        configSummary = "Process task: " + prompt.take(40),
        payloadTemplate = prompt,
      )
      val n3 = WorkflowNode(
        id = "node_output_action",
        label = "Execute Action Task",
        type = WorkflowNodeType.ACTION_HTTP,
        posX = 60f,
        posY = 300f,
        configSummary = "Deliver result to HTTPS endpoint",
        endpointOrExpression = "https://httpbin.org/post",
      )
      nodes.addAll(listOf(n1, n2, n3))
      connections.add(WorkflowConnection("edge_1_2", n1.id, n2.id))
      connections.add(WorkflowConnection("edge_2_3", n2.id, n3.id))
    }

    val validation = WorkflowEngine.validateWorkflow(nodes, connections)

    return GeneratedWorkflowProposal(
      title = title,
      description = description,
      requestedPrompt = prompt,
      modelUsed = modelUsed,
      requiredAppIds = requiredApps,
      nodes = nodes,
      connections = connections,
      validation = validation,
      testPlan = listOf(
        "Verify starting trigger fires cleanly",
        "Check required app credentials (${requiredApps.joinToString(", ")})",
        "Run Test Preview in sandbox before activating",
      ),
      isAiGenerated = false,
      sourceNote = "Local Workflow Builder",
    )
  }

  private fun String.capitalizeFirst(): String =
    if (isEmpty()) this else this[0].uppercaseChar() + substring(1)

  data class AiFieldSuggestion(
    val fieldName: String,
    val suggestedValue: String,
    val rationale: String,
    val isAiGenerated: Boolean,
    val sourceNote: String,
  )

  suspend fun generateAiFieldSuggestion(
    aiModelService: AiModelService,
    models: List<AiModelConfig>,
    node: WorkflowNode,
    fieldName: String,
    currentValue: String,
    preferredModel: String? = null,
    privacyRedactionEnabled: Boolean = true,
  ): Result<AiFieldSuggestion> {
    val cleanField = fieldName.trim()
    val resolved =
      aiModelService.resolveUsableModel(models, preferredModel).getOrElse { return Result.failure(it) }
    val systemPrompt =
      "You are LWflow's Node Field Assistant. Output ONLY a single clean value for the requested node configuration field — no markdown fences or preamble. Keep URLs HTTPS, preserve {{ \$json.* }} bindings, and never invent secrets."
    val prompt =
      sanitizePromptText(
        """
        Node Label: ${node.label}
        Node Type: ${node.type.label} (${node.type.wireValue})
        Integration: ${node.integrationId.ifBlank { "none" }}
        Target Field: $cleanField
        Current Value: ${currentValue.ifBlank { "<empty>" }}
        Config Summary: ${node.configSummary.ifBlank { "none" }}

        Suggest the cleanest production-ready value for '$cleanField'.
        """.trimIndent(),
        privacyRedactionEnabled,
      )

    val resp =
      aiModelService.generateWithConfiguredModel(
        models = models,
        preferredIdOrName = resolved.id,
        systemPrompt = systemPrompt,
        messages = listOf(AiChatTurn(isUser = true, text = prompt)),
        temperature = 0.25f,
        maxTokens = 800,
      ).getOrElse { return Result.failure(it) }

    val suggested =
      resp.text.trim()
        .removePrefix("```json")
        .removePrefix("```")
        .removeSuffix("```")
        .trim()
    if (suggested.isEmpty()) {
      return Result.failure(IllegalStateException("${resolved.modelName} returned an empty field suggestion."))
    }
    return Result.success(
      AiFieldSuggestion(
        fieldName = cleanField,
        suggestedValue = suggested,
        rationale = "Generated by ${responseModelLabel(resolved)} for ${node.label}",
        isAiGenerated = true,
        sourceNote = "AI Field Assistant (${resolved.modelName})",
      )
    )
  }

  private fun responseModelLabel(config: AiModelConfig): String = config.modelName

  private const val GENERAL_CHAT_SYSTEM_PROMPT =
    "You are a helpful, accurate, and versatile AI assistant inside LWflow. Help users with any topic—general questions, coding, writing, math, research, brainstorming, and troubleshooting—as well as LWflow automation workflows, nodes, APIs, and debugging when asked. Respond clearly, directly, and conversationally."

  private fun sanitizePromptText(raw: String, redactSecrets: Boolean): String {
    if (!redactSecrets) return raw
    return raw
      .replace(Regex("(?i)(bearer\\s+)[A-Za-z0-9._\\-+/=]{12,}"), "$1[REDACTED]")
      .replace(
        Regex("\\b(sk-ant-[A-Za-z0-9_\\-]{8,}|sk-[A-Za-z0-9_\\-]{8,}|AIza[0-9A-Za-z_\\-]{12,}|xox[baprs]-[A-Za-z0-9\\-]{10,}|ghp_[A-Za-z0-9]{16,})\\b"),
        "[REDACTED_SECRET]",
      )
  }

  suspend fun editWorkflowWithAi(
    aiModelService: AiModelService,
    models: List<AiModelConfig>,
    instruction: String,
    currentNodes: List<WorkflowNode>,
    currentConnections: List<WorkflowConnection>,
    preferredModel: String? = null,
    privacyRedactionEnabled: Boolean = true,
    connectedAccounts: List<ConnectedAccount> = emptyList(),
    liveCatalog: List<AiCatalogModel> = emptyList(),
    liveCatalogBaseUrl: String = "",
    liveCatalogProtocol: AiProtocol? = null,
  ): Result<AiWorkflowEditResult> {
    val cleanInstruction = sanitizePromptText(instruction.trim(), privacyRedactionEnabled)
    if (cleanInstruction.isEmpty()) {
      return Result.failure(IllegalArgumentException("Describe how you want to modify this workflow."))
    }
    val resolved =
      WorkflowJsonValidation.verifyChatModelForWorkflow(
        aiModelService = aiModelService,
        models = models,
        preferredModel = preferredModel,
        liveCatalog = liveCatalog,
        liveCatalogBaseUrl = liveCatalogBaseUrl,
        liveCatalogProtocol = liveCatalogProtocol,
      ).getOrElse { return Result.failure(it) }

    val nodesJson =
      JSONArray().apply {
        currentNodes.forEach { n ->
          put(
            JSONObject()
              .put("id", n.id)
              .put("label", n.label)
              .put("nodeType", n.type.wireValue)
              .put("integrationId", n.integrationId)
              .put("configSummary", sanitizePromptText(n.configSummary, privacyRedactionEnabled))
              .put("endpointOrExpression", sanitizePromptText(n.endpointOrExpression, privacyRedactionEnabled))
              .put("payloadTemplate", sanitizePromptText(n.payloadTemplate, privacyRedactionEnabled))
          )
        }
      }
    val edgesJson =
      JSONArray().apply {
        currentConnections.forEach { e ->
          put(
            JSONObject()
              .put("id", e.id)
              .put("sourceId", e.sourceId)
              .put("targetId", e.targetId)
              .put("branchLabel", e.branchLabel)
          )
        }
      }
    val allowedNodeTypes = WorkflowNodeType.entries.joinToString(", ") { it.wireValue }
    val supportedIntegrationIds =
      WorkflowJsonValidation.supportedIntegrationIds(connectedAccounts).sorted().joinToString(", ")
    val systemPrompt =
      """
      You edit an existing LWflow workflow graph safely according to user instructions.
      Preserve existing node IDs and working nodes unless asked to remove or replace them.
      Node 1 MUST remain or start with a trigger_* nodeType. Never invent secrets; keep URLs HTTPS-only.
      Allowed nodeType values: $allowedNodeTypes
      Supported integrationId values (or "" for built-in logic/transform/trigger nodes): $supportedIntegrationIds
      Return ONLY one valid JSON object:
      {
        "summary": "Brief description of changes applied",
        "nodes": [
          {
            "id": "node_1",
            "label": "string",
            "nodeType": "trigger_manual",
            "integrationId": "",
            "configSummary": "string",
            "endpointOrExpression": "string",
            "payloadTemplate": "{}"
          }
        ],
        "connections": [
          { "id": "edge_1_2", "sourceId": "node_1", "targetId": "node_2", "branchLabel": "main" }
        ]
      }
      """.trimIndent()

    return try {
      val (modelUsed, editResult) =
        WorkflowJsonValidation.generateValidatedJsonWithRecovery(
          aiModelService = aiModelService,
          models = models,
          resolvedModel = resolved,
          systemPrompt = systemPrompt,
          userPrompt = "Instruction: $cleanInstruction\n\nCurrent nodes JSON:\n$nodesJson\n\nCurrent connections JSON:\n$edgesJson",
          responseJsonSchema = WorkflowJsonValidation.workflowEditResponseSchema(),
          initialMaxTokens = 4096,
          temperature = 0.2f,
        ) { jsonSlice ->
          parseEditedWorkflowJson(
            jsonRaw = jsonSlice,
            modelId = resolved.modelName,
            existingNodes = currentNodes,
            connectedAccounts = connectedAccounts,
          )
        }.getOrElse { return Result.failure(it) }

      Result.success(editResult.copy(modelUsed = modelUsed))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "AI workflow edit failed for ${resolved.modelName}", e)
      Result.failure(
        SafeWorkflowAiException(WorkflowJsonValidation.formatSafeUserError(e), e.localizedMessage.orEmpty(), e)
      )
    }
  }

  internal fun parseEditedWorkflowJson(
    jsonRaw: String,
    modelId: String,
    existingNodes: List<WorkflowNode>,
    connectedAccounts: List<ConnectedAccount> = emptyList(),
  ): AiWorkflowEditResult {
    val json = extractJsonObject(jsonRaw)
    val summary = json.optString("summary").trim().ifBlank { "Workflow updated by $modelId" }
    val rawNodes =
      json.optJSONArray("nodes")
        ?: throw SafeWorkflowAiException("The AI workflow edit response did not include workflow nodes. Please try again.")
    val existingById = existingNodes.associateBy { it.id }
    val supportedIntegrations = WorkflowJsonValidation.supportedIntegrationIds(connectedAccounts)

    val updatedNodes = mutableListOf<WorkflowNode>()
    for (i in 0 until rawNodes.length().coerceAtMost(24)) {
      val obj = rawNodes.optJSONObject(i) ?: continue
      val id = obj.optString("id").trim().ifBlank { "node_${i + 1}" }
      val prev = existingById[id]
      var type =
        WorkflowJsonValidation.resolveRegisteredNodeType(
          rawNodeType = obj.optString("nodeType"),
          rawCatalogId = obj.optString("catalogId"),
        )
      if (i == 0 && !type.isTrigger) {
        type = if (prev?.type?.isTrigger == true) prev.type else WorkflowNodeType.TRIGGER_MANUAL
      }
      val label = obj.optString("label").trim().ifBlank { prev?.label ?: type.label }
      val integrationId =
        WorkflowJsonValidation.normalizeAndValidateIntegrationId(
          rawIntegrationId = obj.optString("integrationId"),
          supportedIds = supportedIntegrations,
          contextLabel = "node '$label'",
        )
      updatedNodes +=
        WorkflowNode(
          id = id,
          type = type,
          label = label,
          integrationId = integrationId,
          configSummary = obj.optString("configSummary").trim(),
          endpointOrExpression = obj.optString("endpointOrExpression").trim(),
          payloadTemplate = obj.optString("payloadTemplate").trim().ifBlank { "{}" },
          posX = prev?.posX ?: 80f,
          posY = prev?.posY ?: (80f + i * 130f),
        )
    }
    if (updatedNodes.isEmpty()) {
      throw SafeWorkflowAiException("The AI workflow edit returned an empty graph. Your existing workflow was kept unchanged.")
    }

    val validNodeIds = updatedNodes.map { it.id }.toSet()
    val rawEdges = json.optJSONArray("connections")
    val parsedEdges =
      buildList {
        if (rawEdges != null) {
          for (i in 0 until rawEdges.length()) {
            val eObj = rawEdges.optJSONObject(i) ?: continue
            val src = eObj.optString("sourceId").trim()
            val tgt = eObj.optString("targetId").trim()
            if (src in validNodeIds && tgt in validNodeIds && src != tgt) {
              add(
                WorkflowConnection(
                  id = eObj.optString("id").trim().ifBlank { "edge_${i + 1}" },
                  sourceId = src,
                  targetId = tgt,
                  branchLabel =
                    eObj.optString("branchLabel")
                      .ifBlank { eObj.optString("conditionLabel") }
                      .ifBlank { "main" }
                      .trim(),
                )
              )
            }
          }
        }
      }.ifEmpty {
        (0 until updatedNodes.lastIndex).map { idx ->
          WorkflowConnection(
            id = "edge_${idx + 1}_${idx + 2}",
            sourceId = updatedNodes[idx].id,
            targetId = updatedNodes[idx + 1].id,
          )
        }
      }

    val laidOut = WorkflowEngine.autoLayoutNodes(updatedNodes, parsedEdges)
    val validation = WorkflowEngine.validateWorkflow(laidOut, parsedEdges)
    return AiWorkflowEditResult(
      summary = summary,
      nodes = laidOut,
      connections = parsedEdges,
      validation = validation,
      modelUsed = modelId,
    )
  }

  suspend fun streamChatMessage(
    aiModelService: AiModelService,
    models: List<AiModelConfig>,
    userPrompt: String,
    history: List<AiConversationMessage>,
    preferredModel: String? = null,
    privacyRedactionEnabled: Boolean = true,
    attachments: List<AiAttachmentPayload> = emptyList(),
    liveCatalog: List<AiCatalogModel> = emptyList(),
    liveCatalogBaseUrl: String = "",
    liveCatalogProtocol: AiProtocol? = null,
  ): Result<String> {
    val clean = sanitizePromptText(userPrompt.trim(), privacyRedactionEnabled)
    if (clean.isEmpty() && attachments.isEmpty()) {
      return Result.failure(IllegalArgumentException("Enter a message or attach a file first."))
    }
    val verified =
      WorkflowJsonValidation.verifyChatModelForWorkflow(
        aiModelService = aiModelService,
        models = models,
        preferredModel = preferredModel,
        liveCatalog = liveCatalog,
        liveCatalogBaseUrl = liveCatalogBaseUrl,
        liveCatalogProtocol = liveCatalogProtocol,
      ).getOrElse { return Result.failure(it) }
    val effectivePrompt = clean.ifBlank { "Please inspect the attached file(s) and summarize or help based on their contents." }

    val validHistory =
      history
        .filter { !it.isError && !it.isStreaming && (it.text.isNotBlank() || it.attachmentPayloads.isNotEmpty()) }
        .takeLast(20)
        .map { msg ->
          AiChatTurn(
            isUser = msg.isUser,
            text = sanitizePromptText(msg.text.trim(), privacyRedactionEnabled),
            attachments = if (msg.isUser) msg.attachmentPayloads else emptyList(),
          )
        }

    return aiModelService.generateWithConfiguredModel(
      models = models,
      preferredIdOrName = verified.id,
      systemPrompt = GENERAL_CHAT_SYSTEM_PROMPT,
      messages = validHistory + AiChatTurn(isUser = true, text = effectivePrompt, attachments = attachments),
      temperature = 0.7f,
      maxTokens = 2048,
      strictModelMatch = true,
    ).map { it.text }
  }
}

