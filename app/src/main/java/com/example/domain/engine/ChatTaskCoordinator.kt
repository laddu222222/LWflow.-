package com.example.domain.engine

import com.example.domain.model.ChatCardType
import com.example.domain.model.ChatOrchestrationTask
import com.example.domain.model.ChatTaskLifecycleStatus
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.ExecutionNodeResult
import com.example.domain.model.ExecutionStatus
import com.example.domain.model.OrchestrationStepProgress
import com.example.domain.model.OrchestrationStepState
import com.example.domain.model.PendingApprovalRequest
import com.example.domain.model.PluginReadinessStatus
import com.example.domain.model.SecretSanitizer
import com.example.domain.model.WorkflowDocument
import com.example.domain.model.WorkflowExecution
import org.json.JSONObject

object ChatTaskCoordinator {

  fun evaluateAndAdvanceTask(
    task: ChatOrchestrationTask,
    installedPluginIds: Set<String>,
    connectedAccounts: List<ConnectedAccount>,
    isOnline: Boolean = true,
    unavailablePluginIds: Set<String> = emptySet(),
    existingWorkflow: WorkflowDocument? = null,
    overrideEndpointsByPlugin: Map<String, String> = emptyMap(),
    modelProposedJson: JSONObject? = null,
  ): ChatOrchestrationTask {
    val now = System.currentTimeMillis()
    val analysis =
      PluginCapabilityRegistry.analyzeRequest(
        userGoal = task.userGoal,
        installedPluginIds = installedPluginIds,
        connectedAccounts = connectedAccounts,
        isOnline = isOnline,
        unavailablePluginIds = unavailablePluginIds,
        collectedInputs = task.collectedInputs,
        modelProposedJson = modelProposedJson,
        overrideEndpointsByPlugin = overrideEndpointsByPlugin,
      )

    if (!analysis.isSupported) {
      return task.copy(
        status = ChatTaskLifecycleStatus.UNSUPPORTED,
        cardType = ChatCardType.CAPABILITY_ERROR,
        errorSummary = SecretSanitizer.sanitizeText(analysis.unsupportedReason ?: "Unsupported plugin capability."),
        updatedAtEpochMs = now,
      )
    }

    if (!analysis.ambiguousClarification.isNullOrBlank()) {
      return task.copy(
        status = ChatTaskLifecycleStatus.NEEDS_INPUT,
        cardType = ChatCardType.CLARIFICATION_NEEDED,
        clarificationQuestion = analysis.ambiguousClarification,
        collectedInputs = analysis.extractedInputs,
        updatedAtEpochMs = now,
      )
    }

    val requiredIds = analysis.plannedSteps.map { it.plugin.id }.distinct()
    val actionIds = analysis.plannedSteps.map { it.action.actionId }
    val blocking = analysis.blockingReadiness

    if (blocking != null) {
      if (task.setupAttempts >= 6 && task.lastSetupPluginId == blocking.pluginId) {
        return task.copy(
          status = ChatTaskLifecycleStatus.FAILED,
          cardType = ChatCardType.CAPABILITY_ERROR,
          requiredPluginIds = requiredIds,
          plannedActionIds = actionIds,
          readinessReports = analysis.readinessReports,
          errorSummary = "Setup retry limit reached for ${blocking.pluginName}. Check account credentials in App Plugin Hub.",
          updatedAtEpochMs = now,
        )
      }

      val nextStatus =
        when (blocking.status) {
          PluginReadinessStatus.NOT_INSTALLED -> ChatTaskLifecycleStatus.NEEDS_INSTALL
          PluginReadinessStatus.INSTALLED_DISCONNECTED,
          PluginReadinessStatus.EXPIRED_OR_REVOKED -> ChatTaskLifecycleStatus.NEEDS_CONNECT
          PluginReadinessStatus.MISSING_PERMISSION -> ChatTaskLifecycleStatus.NEEDS_PERMISSION
          PluginReadinessStatus.PROVIDER_UNAVAILABLE -> ChatTaskLifecycleStatus.FAILED
          PluginReadinessStatus.UNSUPPORTED_CAPABILITY -> ChatTaskLifecycleStatus.UNSUPPORTED
          PluginReadinessStatus.READY -> ChatTaskLifecycleStatus.AWAITING_PROPOSAL_APPROVAL
        }

      val isSamePluginRepeat = task.lastSetupPluginId == blocking.pluginId && task.status == nextStatus
      return task.copy(
        status = nextStatus,
        cardType = PluginCapabilityRegistry.cardTypeForStatus(nextStatus),
        targetPluginId = blocking.pluginId,
        targetPluginName = blocking.pluginName,
        targetPluginAuthType = blocking.authType,
        requiredPluginIds = requiredIds,
        plannedActionIds = actionIds,
        readinessReports = analysis.readinessReports,
        collectedInputs = analysis.extractedInputs,
        clarificationQuestion = null,
        errorSummary = if (blocking.status == PluginReadinessStatus.PROVIDER_UNAVAILABLE) blocking.reason else null,
        setupAttempts = if (isSamePluginRepeat) task.setupAttempts + 1 else task.setupAttempts,
        lastSetupPluginId = blocking.pluginId,
        updatedAtEpochMs = now,
      )
    }

    if (analysis.missingInputs.isNotEmpty()) {
      return task.copy(
        status = ChatTaskLifecycleStatus.NEEDS_INPUT,
        cardType = ChatCardType.CLARIFICATION_NEEDED,
        targetPluginId = analysis.plannedSteps.firstOrNull()?.plugin?.id,
        targetPluginName = analysis.plannedSteps.firstOrNull()?.plugin?.name,
        requiredPluginIds = requiredIds,
        plannedActionIds = actionIds,
        readinessReports = analysis.readinessReports,
        missingInputs = analysis.missingInputs,
        collectedInputs = analysis.extractedInputs,
        clarificationQuestion =
          "Please provide the missing details to prepare ${analysis.plannedSteps.joinToString(" + ") { it.plugin.name }}:",
        updatedAtEpochMs = now,
      )
    }

    val proposal =
      PluginCapabilityRegistry.buildValidatedProposal(
        goal = task.userGoal,
        modelUsed = task.modelUsed,
        plannedSteps = analysis.plannedSteps,
        connectedAccounts = connectedAccounts,
        inputs = analysis.extractedInputs,
        existingWorkflow = existingWorkflow,
        overrideEndpointsByPlugin = overrideEndpointsByPlugin,
      )

    if (!proposal.validation.passed) {
      val blockerMsg = proposal.validation.issues.filter { it.isBlocking }.joinToString("; ") { it.message }
      return task.copy(
        status = ChatTaskLifecycleStatus.FAILED,
        cardType = ChatCardType.CAPABILITY_ERROR,
        requiredPluginIds = requiredIds,
        plannedActionIds = actionIds,
        readinessReports = analysis.readinessReports,
        proposal = proposal,
        errorSummary = "Workflow validation failed: $blockerMsg",
        updatedAtEpochMs = now,
      )
    }

    val steps = PluginCapabilityRegistry.initialStepsFromProposal(proposal, task.taskId)
    return task.copy(
      status = ChatTaskLifecycleStatus.AWAITING_PROPOSAL_APPROVAL,
      cardType = ChatCardType.WORKFLOW_PROPOSAL,
      targetPluginId = null,
      targetPluginName = null,
      targetPluginAuthType = null,
      requiredPluginIds = requiredIds,
      plannedActionIds = actionIds,
      readinessReports = analysis.readinessReports,
      missingInputs = emptyList(),
      collectedInputs = analysis.extractedInputs,
      clarificationQuestion = null,
      proposal = proposal,
      steps = steps,
      errorSummary = null,
      updatedAtEpochMs = now,
    )
  }

  fun applyStepProgress(
    task: ChatOrchestrationTask,
    nodeResult: ExecutionNodeResult,
    rawOutput: String,
    idempotencyKey: String,
  ): ChatOrchestrationTask {
    val sanitizedRaw = SecretSanitizer.sanitizeText(rawOutput)
    val sanitizedPreview = SecretSanitizer.sanitizeText(nodeResult.outputPreview)
    val sanitizedErr = nodeResult.errorMessage?.let { SecretSanitizer.sanitizeText(it) }
    val nextState =
      when (ExecutionStatus.fromWire(nodeResult.status)) {
        ExecutionStatus.SUCCEEDED -> OrchestrationStepState.SUCCEEDED
        ExecutionStatus.WAITING -> OrchestrationStepState.WAITING_APPROVAL
        ExecutionStatus.FAILED -> OrchestrationStepState.FAILED
        ExecutionStatus.CANCELLED -> OrchestrationStepState.CANCELLED
        ExecutionStatus.RUNNING -> OrchestrationStepState.RUNNING
      }
    val nextSteps =
      task.steps.map { step ->
        if (step.nodeId == nodeResult.nodeId) {
          step.copy(
            state = nextState,
            durationMs = nodeResult.durationMs,
            outputSummary = sanitizedPreview.take(400),
            errorMessage = sanitizedErr,
          )
        } else {
          step
        }
      }
    val nextOutputs =
      if (nextState == OrchestrationStepState.SUCCEEDED) {
        task.completedNodeOutputs + (nodeResult.nodeId to sanitizedRaw.take(1500))
      } else {
        task.completedNodeOutputs
      }
    val nextKeys =
      if (nextState == OrchestrationStepState.SUCCEEDED && idempotencyKey.isNotBlank()) {
        task.completedIdempotencyKeys + idempotencyKey
      } else {
        task.completedIdempotencyKeys
      }
    return task.copy(
      steps = nextSteps,
      completedNodeOutputs = nextOutputs,
      completedIdempotencyKeys = nextKeys,
      updatedAtEpochMs = System.currentTimeMillis(),
    )
  }

  fun finalizeExecutionOutcome(
    task: ChatOrchestrationTask,
    execution: WorkflowExecution,
    pendingApproval: PendingApprovalRequest?,
  ): ChatOrchestrationTask {
    val now = System.currentTimeMillis()
    val execStatus = execution.parsedStatus()
    val resultsById = execution.parsedNodeResults().associateBy { it.nodeId }
    val updatedSteps: List<OrchestrationStepProgress> =
      task.steps.map { step ->
        val nr = resultsById[step.nodeId]
        if (nr != null) {
          val st =
            when (ExecutionStatus.fromWire(nr.status)) {
              ExecutionStatus.SUCCEEDED -> OrchestrationStepState.SUCCEEDED
              ExecutionStatus.WAITING -> OrchestrationStepState.WAITING_APPROVAL
              ExecutionStatus.FAILED -> OrchestrationStepState.FAILED
              ExecutionStatus.CANCELLED -> OrchestrationStepState.CANCELLED
              ExecutionStatus.RUNNING -> OrchestrationStepState.RUNNING
            }
          step.copy(
            state = st,
            durationMs = nr.durationMs,
            outputSummary = SecretSanitizer.sanitizeText(nr.outputPreview).take(400),
            errorMessage = nr.errorMessage?.let { SecretSanitizer.sanitizeText(it) },
          )
        } else {
          step
        }
      }

    if (pendingApproval != null || execStatus == ExecutionStatus.WAITING) {
      val pausedStep = updatedSteps.firstOrNull { it.nodeId == pendingApproval?.nodeId }
      return task.copy(
        status = ChatTaskLifecycleStatus.AWAITING_EXECUTION_APPROVAL,
        cardType = ChatCardType.APPROVAL_GATE,
        executionId = execution.executionId,
        pendingApprovalId = pendingApproval?.id,
        approvalSummary = SecretSanitizer.sanitizeText(pendingApproval?.actionSummary ?: pausedStep?.actionName ?: "Approve external action"),
        approvalTarget = pausedStep?.pluginName ?: pendingApproval?.nodeLabel,
        approvalPayloadPreview = SecretSanitizer.sanitizeText(pendingApproval?.payloadPreview ?: "{}"),
        steps = updatedSteps,
        errorSummary = null,
        updatedAtEpochMs = now,
      )
    }

    val succeededCount = updatedSteps.count { it.state == OrchestrationStepState.SUCCEEDED }
    val failedCount = updatedSteps.count { it.state == OrchestrationStepState.FAILED }

    return when {
      execStatus == ExecutionStatus.SUCCEEDED && failedCount == 0 ->
        task.copy(
          status = ChatTaskLifecycleStatus.SUCCEEDED,
          cardType = ChatCardType.EXECUTION_RESULT,
          executionId = execution.executionId,
          pendingApprovalId = null,
          steps = updatedSteps,
          resultSummary =
            updatedSteps
              .filter { it.state == OrchestrationStepState.SUCCEEDED && it.outputSummary.isNotBlank() }
              .joinToString("\n") { "${it.pluginName} (${it.actionName}): ${it.outputSummary.take(180)}" }
              .ifBlank { "Completed ${updatedSteps.size} plugin step(s) successfully." },
          errorSummary = null,
          updatedAtEpochMs = now,
        )

      succeededCount > 0 ->
        task.copy(
          status = ChatTaskLifecycleStatus.PARTIAL_SUCCESS,
          cardType = ChatCardType.EXECUTION_RESULT,
          executionId = execution.executionId,
          pendingApprovalId = null,
          steps = updatedSteps,
          resultSummary = "$succeededCount of ${updatedSteps.size} step(s) succeeded before a failure occurred.",
          errorSummary =
            SecretSanitizer.sanitizeText(
              execution.errorSummary
                ?: updatedSteps.firstOrNull { it.state == OrchestrationStepState.FAILED }?.errorMessage
                ?: "A downstream step failed."
            ),
          updatedAtEpochMs = now,
        )

      else ->
        task.copy(
          status = ChatTaskLifecycleStatus.FAILED,
          cardType = ChatCardType.EXECUTION_RESULT,
          executionId = execution.executionId,
          pendingApprovalId = null,
          steps = updatedSteps,
          resultSummary = null,
          errorSummary = SecretSanitizer.sanitizeText(execution.errorSummary ?: "Workflow execution failed."),
          updatedAtEpochMs = now,
        )
    }
  }

  fun buildMessageTextForTask(task: ChatOrchestrationTask): String =
    when (task.status) {
      ChatTaskLifecycleStatus.NEEDS_INSTALL ->
        "${task.targetPluginName ?: "Required plugin"} is not installed yet. Install it to continue preparing your workflow."
      ChatTaskLifecycleStatus.NEEDS_CONNECT -> {
        val report = task.readinessReports.firstOrNull { it.pluginId == task.targetPluginId }
        if (report?.status == PluginReadinessStatus.EXPIRED_OR_REVOKED) {
          "${task.targetPluginName ?: "Account"} connection expired or lost credentials. Reconnect to resume."
        } else {
          "Connect your ${task.targetPluginName ?: "plugin"} account so LWflow can run this action."
        }
      }
      ChatTaskLifecycleStatus.NEEDS_PERMISSION -> {
        val report = task.readinessReports.firstOrNull { it.pluginId == task.targetPluginId }
        "Additional permission needed on ${task.targetPluginName ?: "plugin"}: ${report?.missingScopes?.joinToString(", ").orEmpty()}."
      }
      ChatTaskLifecycleStatus.NEEDS_INPUT ->
        task.clarificationQuestion ?: "Please fill in the required inputs to finish building your workflow."
      ChatTaskLifecycleStatus.AWAITING_PROPOSAL_APPROVAL,
      ChatTaskLifecycleStatus.READY_TO_RUN ->
        "Validated workflow ready: ${task.proposal?.title ?: "Automation"} (${task.steps.size} plugin steps)."
      ChatTaskLifecycleStatus.AWAITING_EXECUTION_APPROVAL ->
        "Approval required before running external action: ${task.approvalSummary ?: "Sensitive step"}."
      ChatTaskLifecycleStatus.RUNNING ->
        "Executing ${task.proposal?.title ?: "workflow"} through LWflow Workflow Engine..."
      ChatTaskLifecycleStatus.PARTIAL_SUCCESS ->
        task.resultSummary ?: "Workflow partially completed with a step error."
      ChatTaskLifecycleStatus.SUCCEEDED ->
        task.resultSummary ?: "Workflow completed successfully."
      ChatTaskLifecycleStatus.FAILED ->
        task.errorSummary ?: "Workflow execution failed."
      ChatTaskLifecycleStatus.REJECTED ->
        "Execution rejected by user. No further external actions will run."
      ChatTaskLifecycleStatus.CANCELLED ->
        "Workflow task cancelled."
      ChatTaskLifecycleStatus.UNSUPPORTED ->
        task.errorSummary ?: "This capability is not supported in the App Plugin registry."
    }.let { SecretSanitizer.sanitizeText(it) }
}
