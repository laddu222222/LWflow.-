package com.example.domain.model

import com.example.domain.engine.GeneratedWorkflowProposal
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class PluginReadinessStatus(val wireValue: String, val label: String) {
  NOT_INSTALLED("not_installed", "Not Installed"),
  INSTALLED_DISCONNECTED("installed_disconnected", "Account Disconnected"),
  EXPIRED_OR_REVOKED("expired_or_revoked", "Session Expired"),
  MISSING_PERMISSION("missing_permission", "Permission Required"),
  PROVIDER_UNAVAILABLE("provider_unavailable", "Provider Unavailable"),
  UNSUPPORTED_CAPABILITY("unsupported_capability", "Unsupported Capability"),
  READY("ready", "Connected & Ready");

  companion object {
    fun fromWire(raw: String?): PluginReadinessStatus =
      entries.firstOrNull { it.wireValue == raw?.lowercase() } ?: INSTALLED_DISCONNECTED
  }
}

enum class ChatCardType(val wireValue: String) {
  NONE("none"),
  PLUGIN_REQUIRED("plugin_required"),
  CONNECT_ACCOUNT("connect_account"),
  PERMISSION_REQUIRED("permission_required"),
  CLARIFICATION_NEEDED("clarification_needed"),
  WORKFLOW_PROPOSAL("workflow_proposal"),
  APPROVAL_GATE("approval_gate"),
  EXECUTION_PROGRESS("execution_progress"),
  EXECUTION_RESULT("execution_result"),
  CAPABILITY_ERROR("capability_error");

  companion object {
    fun fromWire(raw: String?): ChatCardType =
      entries.firstOrNull { it.wireValue == raw?.lowercase() } ?: NONE
  }
}

enum class OrchestrationStepState(val wireValue: String, val label: String) {
  PENDING("pending", "Waiting"),
  RUNNING("running", "Running"),
  WAITING_APPROVAL("waiting_approval", "Approval Required"),
  SUCCEEDED("succeeded", "Completed"),
  FAILED("failed", "Failed"),
  SKIPPED("skipped", "Skipped"),
  CANCELLED("cancelled", "Cancelled");

  companion object {
    fun fromWire(raw: String?): OrchestrationStepState =
      entries.firstOrNull { it.wireValue == raw?.lowercase() } ?: PENDING
  }
}

enum class ChatTaskLifecycleStatus(val wireValue: String, val label: String) {
  NEEDS_INSTALL("needs_install", "Plugin Install Required"),
  NEEDS_CONNECT("needs_connect", "Account Connection Required"),
  NEEDS_PERMISSION("needs_permission", "Permission Required"),
  NEEDS_INPUT("needs_input", "Missing Required Input"),
  AWAITING_PROPOSAL_APPROVAL("awaiting_proposal_approval", "Review Workflow Proposal"),
  READY_TO_RUN("ready_to_run", "Ready to Run"),
  AWAITING_EXECUTION_APPROVAL("awaiting_execution_approval", "Waiting for Approval"),
  RUNNING("running", "Running Workflow"),
  PARTIAL_SUCCESS("partial_success", "Partially Completed"),
  SUCCEEDED("succeeded", "Completed"),
  FAILED("failed", "Failed"),
  REJECTED("rejected", "Approval Rejected"),
  CANCELLED("cancelled", "Cancelled"),
  UNSUPPORTED("unsupported", "Unsupported Capability");

  val isTerminal: Boolean
    get() = this == SUCCEEDED || this == FAILED || this == REJECTED || this == CANCELLED || this == UNSUPPORTED

  companion object {
    fun fromWire(raw: String?): ChatTaskLifecycleStatus =
      entries.firstOrNull { it.wireValue == raw?.lowercase() } ?: AWAITING_PROPOSAL_APPROVAL
  }
}

data class PluginActionFieldSpec(
  val key: String,
  val label: String,
  val type: String = "text",
  val required: Boolean = true,
  val hint: String = "",
  val example: String = "",
  val isSensitive: Boolean = false,
) {
  fun toJson(): JSONObject =
    JSONObject().apply {
      put("key", key)
      put("label", label)
      put("type", type)
      put("required", required)
      put("hint", hint)
      put("example", example)
      put("isSensitive", isSensitive)
    }

  companion object {
    fun fromJson(obj: JSONObject): PluginActionFieldSpec =
      PluginActionFieldSpec(
        key = obj.optString("key"),
        label = obj.optString("label"),
        type = obj.optString("type").ifBlank { "text" },
        required = obj.optBoolean("required", true),
        hint = obj.optString("hint"),
        example = obj.optString("example"),
        isSensitive = obj.optBoolean("isSensitive", false),
      )
  }
}

data class RegisteredPluginActionSpec(
  val pluginId: String,
  val pluginName: String,
  val actionId: String,
  val actionName: String,
  val description: String,
  val requiredScopes: List<String>,
  val isReadOnly: Boolean,
  val requiresExplicitApproval: Boolean,
  val httpMethod: String,
  val endpointTemplate: String,
  val inputSchema: List<PluginActionFieldSpec>,
  val outputKeys: List<String>,
  val availability: ApiAvailabilityTier,
  val synonyms: List<String> = emptyList(),
)

data class RegisteredPluginCapability(
  val definition: IntegrationDefinition,
  val actions: List<RegisteredPluginActionSpec>,
  val triggers: List<String>,
  val supportedAuthMethods: List<String>,
  val docsHint: String,
)

data class PluginReadinessReport(
  val pluginId: String,
  val pluginName: String,
  val status: PluginReadinessStatus,
  val connectionId: String? = null,
  val accountLabel: String? = null,
  val authType: String = "",
  val grantedScopes: List<String> = emptyList(),
  val requiredScopes: List<String> = emptyList(),
  val missingScopes: List<String> = emptyList(),
  val reason: String = "",
  val recommendedActionLabel: String = "",
) {
  fun toJson(): JSONObject =
    JSONObject().apply {
      put("pluginId", pluginId)
      put("pluginName", pluginName)
      put("status", status.wireValue)
      if (!connectionId.isNullOrBlank()) put("connectionId", connectionId)
      if (!accountLabel.isNullOrBlank()) put("accountLabel", SecretSanitizer.sanitizeText(accountLabel))
      put("authType", authType)
      put("grantedScopes", JSONArray(grantedScopes))
      put("requiredScopes", JSONArray(requiredScopes))
      put("missingScopes", JSONArray(missingScopes))
      put("reason", SecretSanitizer.sanitizeText(reason))
      put("recommendedActionLabel", recommendedActionLabel)
    }

  companion object {
    fun fromJson(obj: JSONObject): PluginReadinessReport =
      PluginReadinessReport(
        pluginId = obj.optString("pluginId"),
        pluginName = obj.optString("pluginName"),
        status = PluginReadinessStatus.fromWire(obj.optString("status")),
        connectionId = obj.optString("connectionId").takeIf { it.isNotBlank() && it != "null" },
        accountLabel = obj.optString("accountLabel").takeIf { it.isNotBlank() && it != "null" },
        authType = obj.optString("authType"),
        grantedScopes = obj.optJSONArray("grantedScopes").toStringList(),
        requiredScopes = obj.optJSONArray("requiredScopes").toStringList(),
        missingScopes = obj.optJSONArray("missingScopes").toStringList(),
        reason = obj.optString("reason"),
        recommendedActionLabel = obj.optString("recommendedActionLabel"),
      )
  }
}

data class OrchestrationStepProgress(
  val nodeId: String,
  val label: String,
  val pluginId: String,
  val pluginName: String,
  val actionId: String,
  val actionName: String,
  val isReadOnly: Boolean,
  val requiresApproval: Boolean,
  val state: OrchestrationStepState = OrchestrationStepState.PENDING,
  val durationMs: Long = 0L,
  val outputSummary: String = "",
  val errorMessage: String? = null,
  val idempotencyKey: String = "",
) {
  fun toJson(): JSONObject =
    JSONObject().apply {
      put("nodeId", nodeId)
      put("label", label)
      put("pluginId", pluginId)
      put("pluginName", pluginName)
      put("actionId", actionId)
      put("actionName", actionName)
      put("isReadOnly", isReadOnly)
      put("requiresApproval", requiresApproval)
      put("state", state.wireValue)
      put("durationMs", durationMs)
      put("outputSummary", SecretSanitizer.sanitizeText(outputSummary).take(600))
      if (!errorMessage.isNullOrBlank()) {
        put("errorMessage", SecretSanitizer.sanitizeText(errorMessage).take(400))
      }
      put("idempotencyKey", idempotencyKey)
    }

  companion object {
    fun fromJson(obj: JSONObject): OrchestrationStepProgress =
      OrchestrationStepProgress(
        nodeId = obj.optString("nodeId"),
        label = obj.optString("label"),
        pluginId = obj.optString("pluginId"),
        pluginName = obj.optString("pluginName"),
        actionId = obj.optString("actionId"),
        actionName = obj.optString("actionName"),
        isReadOnly = obj.optBoolean("isReadOnly", false),
        requiresApproval = obj.optBoolean("requiresApproval", true),
        state = OrchestrationStepState.fromWire(obj.optString("state")),
        durationMs = obj.optLong("durationMs", 0L),
        outputSummary = obj.optString("outputSummary"),
        errorMessage = obj.optString("errorMessage").takeIf { it.isNotBlank() && it != "null" },
        idempotencyKey = obj.optString("idempotencyKey"),
      )
  }
}

data class ChatOrchestrationTask(
  val taskId: String = "task_${UUID.randomUUID().toString().replace("-", "").take(12)}",
  val conversationId: String,
  val userGoal: String,
  val modelUsed: String = "",
  val status: ChatTaskLifecycleStatus = ChatTaskLifecycleStatus.NEEDS_INSTALL,
  val cardType: ChatCardType = ChatCardType.PLUGIN_REQUIRED,
  val targetPluginId: String? = null,
  val targetPluginName: String? = null,
  val targetPluginAuthType: String? = null,
  val requiredPluginIds: List<String> = emptyList(),
  val plannedActionIds: List<String> = emptyList(),
  val readinessReports: List<PluginReadinessReport> = emptyList(),
  val missingInputs: List<PluginActionFieldSpec> = emptyList(),
  val collectedInputs: Map<String, String> = emptyMap(),
  val clarificationQuestion: String? = null,
  val proposal: GeneratedWorkflowProposal? = null,
  val workflowId: String? = null,
  val executionId: String? = null,
  val pendingApprovalId: String? = null,
  val approvalSummary: String? = null,
  val approvalTarget: String? = null,
  val approvalPayloadPreview: String? = null,
  val steps: List<OrchestrationStepProgress> = emptyList(),
  val completedNodeOutputs: Map<String, String> = emptyMap(),
  val completedIdempotencyKeys: Set<String> = emptySet(),
  val approvedNodeIds: Set<String> = emptySet(),
  val resultSummary: String? = null,
  val errorSummary: String? = null,
  val setupAttempts: Int = 0,
  val lastSetupPluginId: String? = null,
  val createdAtEpochMs: Long = System.currentTimeMillis(),
  val updatedAtEpochMs: Long = System.currentTimeMillis(),
) {
  fun toJson(): JSONObject =
    JSONObject().apply {
      put("taskId", taskId)
      put("conversationId", conversationId)
      put("userGoal", SecretSanitizer.sanitizeText(userGoal))
      put("modelUsed", modelUsed)
      put("status", status.wireValue)
      put("cardType", cardType.wireValue)
      if (!targetPluginId.isNullOrBlank()) put("targetPluginId", targetPluginId)
      if (!targetPluginName.isNullOrBlank()) put("targetPluginName", targetPluginName)
      if (!targetPluginAuthType.isNullOrBlank()) put("targetPluginAuthType", targetPluginAuthType)
      put("requiredPluginIds", JSONArray(requiredPluginIds))
      put("plannedActionIds", JSONArray(plannedActionIds))
      put("readinessReports", JSONArray().apply { readinessReports.forEach { put(it.toJson()) } })
      put("missingInputs", JSONArray().apply { missingInputs.forEach { put(it.toJson()) } })
      put(
        "collectedInputs",
        JSONObject().apply {
          SecretSanitizer.stripSecretsFromStringMap(collectedInputs).forEach { (k, v) ->
            put(k, SecretSanitizer.sanitizeText(v))
          }
        },
      )
      if (!clarificationQuestion.isNullOrBlank()) {
        put("clarificationQuestion", SecretSanitizer.sanitizeText(clarificationQuestion))
      }
      if (proposal != null) put("proposal", proposal.toJson())
      if (!workflowId.isNullOrBlank()) put("workflowId", workflowId)
      if (!executionId.isNullOrBlank()) put("executionId", executionId)
      if (!pendingApprovalId.isNullOrBlank()) put("pendingApprovalId", pendingApprovalId)
      if (!approvalSummary.isNullOrBlank()) put("approvalSummary", SecretSanitizer.sanitizeText(approvalSummary))
      if (!approvalTarget.isNullOrBlank()) put("approvalTarget", SecretSanitizer.sanitizeText(approvalTarget))
      if (!approvalPayloadPreview.isNullOrBlank()) {
        put("approvalPayloadPreview", SecretSanitizer.sanitizeText(approvalPayloadPreview).take(600))
      }
      put("steps", JSONArray().apply { steps.forEach { put(it.toJson()) } })
      put(
        "completedNodeOutputs",
        JSONObject().apply {
          completedNodeOutputs.forEach { (k, v) ->
            put(k, SecretSanitizer.sanitizeText(v).take(1200))
          }
        },
      )
      put("completedIdempotencyKeys", JSONArray(completedIdempotencyKeys.toList()))
      put("approvedNodeIds", JSONArray(approvedNodeIds.toList()))
      if (!resultSummary.isNullOrBlank()) put("resultSummary", SecretSanitizer.sanitizeText(resultSummary))
      if (!errorSummary.isNullOrBlank()) put("errorSummary", SecretSanitizer.sanitizeText(errorSummary))
      put("setupAttempts", setupAttempts)
      if (!lastSetupPluginId.isNullOrBlank()) put("lastSetupPluginId", lastSetupPluginId)
      put("createdAtEpochMs", createdAtEpochMs)
      put("updatedAtEpochMs", updatedAtEpochMs)
    }

  fun toJsonString(): String = toJson().toString()

  companion object {
    fun fromJson(obj: JSONObject): ChatOrchestrationTask {
      val reportsArr = obj.optJSONArray("readinessReports") ?: JSONArray()
      val reports = buildList {
        for (i in 0 until reportsArr.length()) {
          reportsArr.optJSONObject(i)?.let { add(PluginReadinessReport.fromJson(it)) }
        }
      }
      val missingArr = obj.optJSONArray("missingInputs") ?: JSONArray()
      val missing = buildList {
        for (i in 0 until missingArr.length()) {
          missingArr.optJSONObject(i)?.let { add(PluginActionFieldSpec.fromJson(it)) }
        }
      }
      val collectedObj = obj.optJSONObject("collectedInputs") ?: JSONObject()
      val collected = buildMap<String, String> {
        val ks = collectedObj.keys()
        while (ks.hasNext()) {
          val k = ks.next()
          if (!SecretSanitizer.isSensitiveKey(k)) {
            put(k, collectedObj.optString(k))
          }
        }
      }
      val stepsArr = obj.optJSONArray("steps") ?: JSONArray()
      val steps = buildList {
        for (i in 0 until stepsArr.length()) {
          stepsArr.optJSONObject(i)?.let { add(OrchestrationStepProgress.fromJson(it)) }
        }
      }
      val outputsObj = obj.optJSONObject("completedNodeOutputs") ?: JSONObject()
      val outputs = buildMap<String, String> {
        val ks = outputsObj.keys()
        while (ks.hasNext()) {
          val k = ks.next()
          put(k, outputsObj.optString(k))
        }
      }
      val proposal = obj.optJSONObject("proposal")?.let { GeneratedWorkflowProposal.fromJson(it) }
      return ChatOrchestrationTask(
        taskId = obj.optString("taskId").ifBlank { "task_${UUID.randomUUID().toString().replace("-", "").take(12)}" },
        conversationId = obj.optString("conversationId"),
        userGoal = obj.optString("userGoal"),
        modelUsed = obj.optString("modelUsed"),
        status = ChatTaskLifecycleStatus.fromWire(obj.optString("status")),
        cardType = ChatCardType.fromWire(obj.optString("cardType")),
        targetPluginId = obj.optString("targetPluginId").takeIf { it.isNotBlank() && it != "null" },
        targetPluginName = obj.optString("targetPluginName").takeIf { it.isNotBlank() && it != "null" },
        targetPluginAuthType = obj.optString("targetPluginAuthType").takeIf { it.isNotBlank() && it != "null" },
        requiredPluginIds = obj.optJSONArray("requiredPluginIds").toStringList(),
        plannedActionIds = obj.optJSONArray("plannedActionIds").toStringList(),
        readinessReports = reports,
        missingInputs = missing,
        collectedInputs = collected,
        clarificationQuestion = obj.optString("clarificationQuestion").takeIf { it.isNotBlank() && it != "null" },
        proposal = proposal,
        workflowId = obj.optString("workflowId").takeIf { it.isNotBlank() && it != "null" },
        executionId = obj.optString("executionId").takeIf { it.isNotBlank() && it != "null" },
        pendingApprovalId = obj.optString("pendingApprovalId").takeIf { it.isNotBlank() && it != "null" },
        approvalSummary = obj.optString("approvalSummary").takeIf { it.isNotBlank() && it != "null" },
        approvalTarget = obj.optString("approvalTarget").takeIf { it.isNotBlank() && it != "null" },
        approvalPayloadPreview = obj.optString("approvalPayloadPreview").takeIf { it.isNotBlank() && it != "null" },
        steps = steps,
        completedNodeOutputs = outputs,
        completedIdempotencyKeys = obj.optJSONArray("completedIdempotencyKeys").toStringList().toSet(),
        approvedNodeIds = obj.optJSONArray("approvedNodeIds").toStringList().toSet(),
        resultSummary = obj.optString("resultSummary").takeIf { it.isNotBlank() && it != "null" },
        errorSummary = obj.optString("errorSummary").takeIf { it.isNotBlank() && it != "null" },
        setupAttempts = obj.optInt("setupAttempts", 0),
        lastSetupPluginId = obj.optString("lastSetupPluginId").takeIf { it.isNotBlank() && it != "null" },
        createdAtEpochMs = obj.optLong("createdAtEpochMs", System.currentTimeMillis()),
        updatedAtEpochMs = obj.optLong("updatedAtEpochMs", System.currentTimeMillis()),
      )
    }

    fun fromJsonStringOrNull(raw: String?): ChatOrchestrationTask? =
      raw?.takeIf { it.isNotBlank() }?.let { runCatching { fromJson(JSONObject(it)) }.getOrNull() }
  }
}

private fun JSONArray?.toStringList(): List<String> {
  if (this == null) return emptyList()
  return buildList {
    for (i in 0 until length()) {
      optString(i).takeIf { it.isNotBlank() && it != "null" }?.let { add(it) }
    }
  }
}
