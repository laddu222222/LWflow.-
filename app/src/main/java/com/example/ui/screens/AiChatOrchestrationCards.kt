package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.engine.PluginCapabilityRegistry
import com.example.domain.model.ChatCardType
import com.example.domain.model.ChatOrchestrationTask
import com.example.domain.model.ChatTaskLifecycleStatus
import com.example.domain.model.OrchestrationStepState
import com.example.domain.model.PluginReadinessStatus
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AiChatTaskCard(
  task: ChatOrchestrationTask,
  isBusy: Boolean,
  onInstallPlugin: (taskId: String, pluginId: String) -> Unit,
  onConnectAccount: (taskId: String, pluginId: String) -> Unit,
  onAllowPermissions: (taskId: String, pluginId: String) -> Unit,
  onSubmitClarification: (taskId: String, inputs: Map<String, String>) -> Unit,
  onApproveProposal: (taskId: String) -> Unit,
  onEditProposalWorkflow: (taskId: String) -> Unit,
  onResolveApprovalGate: (taskId: String, approvalId: String, approve: Boolean) -> Unit,
  onRetryTask: (taskId: String) -> Unit,
  onCancelTask: (taskId: String) -> Unit,
  onOpenWorkflowEditor: (taskId: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val accentColor =
    when (task.cardType) {
      ChatCardType.PLUGIN_REQUIRED,
      ChatCardType.CONNECT_ACCOUNT,
      ChatCardType.PERMISSION_REQUIRED -> NeonCyan
      ChatCardType.APPROVAL_GATE -> Color(0xFFF59E0B)
      ChatCardType.EXECUTION_PROGRESS -> NeonViolet
      ChatCardType.EXECUTION_RESULT ->
        when (task.status) {
          ChatTaskLifecycleStatus.SUCCEEDED -> Color(0xFF10B981)
          ChatTaskLifecycleStatus.PARTIAL_SUCCESS -> Color(0xFFF59E0B)
          ChatTaskLifecycleStatus.REJECTED,
          ChatTaskLifecycleStatus.CANCELLED -> MaterialTheme.colorScheme.outline
          else -> MaterialTheme.colorScheme.error
        }
      ChatCardType.CAPABILITY_ERROR -> MaterialTheme.colorScheme.error
      else -> NeonCyan
    }

  PluginGlassCard(
    modifier = modifier.fillMaxWidth(),
    isHighlighted = true,
    highlightColor = accentColor,
    cornerRadius = 18.dp,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      when (task.cardType) {
        ChatCardType.PLUGIN_REQUIRED -> {
          val pluginId = task.targetPluginId.orEmpty()
          val cap = PluginCapabilityRegistry.getCapability(pluginId)
          val report = task.readinessReports.firstOrNull { it.pluginId == pluginId }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.testTag("chat_card_plugin_required"),
          ) {
            if (cap != null) {
              PluginIconTile(definition = cap.definition, size = 42.dp)
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Plugin Required • ${task.targetPluginName ?: pluginId}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = report?.reason ?: "Install this plugin to unlock its workflow actions.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
              onClick = { onInstallPlugin(task.taskId, pluginId) },
              enabled = !isBusy,
              modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("chat_install_$pluginId"),
            ) {
              Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Install")
            }
            OutlinedButton(
              onClick = { onCancelTask(task.taskId) },
              modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("chat_cancel_${task.taskId}"),
            ) {
              Text("Cancel")
            }
          }
        }

        ChatCardType.CONNECT_ACCOUNT -> {
          val pluginId = task.targetPluginId.orEmpty()
          val cap = PluginCapabilityRegistry.getCapability(pluginId)
          val report = task.readinessReports.firstOrNull { it.pluginId == pluginId }
          val isExpired = report?.status == PluginReadinessStatus.EXPIRED_OR_REVOKED
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.testTag("chat_card_connect_account"),
          ) {
            if (cap != null) {
              PluginIconTile(definition = cap.definition, size = 42.dp)
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "${task.targetPluginName ?: pluginId} • ${if (isExpired) "Session Expired" else "Disconnected"}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = report?.reason ?: "Connect your account via App Plugin to continue.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (cap != null) {
                Text(
                  text = "Auth: ${cap.supportedAuthMethods.joinToString(" / ")}",
                  style = MaterialTheme.typography.labelSmall,
                  color = NeonCyan,
                )
              }
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
              onClick = { onConnectAccount(task.taskId, pluginId) },
              enabled = !isBusy,
              modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("chat_connect_$pluginId"),
            ) {
              Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text(if (isExpired) "Reconnect" else "Connect Account")
            }
            OutlinedButton(
              onClick = { onCancelTask(task.taskId) },
              modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("chat_cancel_${task.taskId}"),
            ) {
              Text("Cancel")
            }
          }
        }

        ChatCardType.PERMISSION_REQUIRED -> {
          val pluginId = task.targetPluginId.orEmpty()
          val cap = PluginCapabilityRegistry.getCapability(pluginId)
          val report = task.readinessReports.firstOrNull { it.pluginId == pluginId }
          val missingScopes = report?.missingScopes.orEmpty()
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.testTag("chat_card_permission_required"),
          ) {
            if (cap != null) {
              PluginIconTile(definition = cap.definition, size = 42.dp)
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Permission Required • ${task.targetPluginName ?: pluginId}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = report?.reason ?: "Additional scoped permission is required for this workflow action.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          if (missingScopes.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              missingScopes.forEach { scope ->
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = NeonCyan.copy(alpha = 0.14f),
                  border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f)),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(12.dp), tint = NeonCyan)
                    Text(scope, style = MaterialTheme.typography.labelSmall)
                  }
                }
              }
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
              onClick = { onAllowPermissions(task.taskId, pluginId) },
              enabled = !isBusy,
              modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("chat_allow_$pluginId"),
            ) {
              Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Allow")
            }
            OutlinedButton(
              onClick = { onCancelTask(task.taskId) },
              modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("chat_cancel_${task.taskId}"),
            ) {
              Text("Cancel")
            }
          }
        }

        ChatCardType.CLARIFICATION_NEEDED -> {
          val fieldValues = remember(task.taskId, task.missingInputs) {
            mutableStateMapOf<String, String>().apply {
              task.missingInputs.forEach { put(it.key, task.collectedInputs[it.key].orEmpty()) }
            }
          }
          Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.testTag("chat_card_clarification"),
          ) {
            Text(
              text = "Details Needed",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = task.clarificationQuestion ?: "Please provide the missing inputs below:",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            task.missingInputs.forEach { field ->
              OutlinedTextField(
                value = fieldValues[field.key].orEmpty(),
                onValueChange = { fieldValues[field.key] = it },
                label = { Text(field.label) },
                placeholder = { Text(field.hint.ifBlank { field.example }) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("chat_input_${field.key}"),
              )
            }
            if (task.missingInputs.isNotEmpty()) {
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                  onClick = { onSubmitClarification(task.taskId, fieldValues.toMap()) },
                  enabled = task.missingInputs.all { !fieldValues[it.key].isNullOrBlank() },
                  modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("chat_submit_clarification"),
                ) {
                  Text("Continue")
                }
                OutlinedButton(
                  onClick = { onCancelTask(task.taskId) },
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("chat_cancel_${task.taskId}"),
                ) {
                  Text("Cancel")
                }
              }
            }
          }
        }

        ChatCardType.WORKFLOW_PROPOSAL -> {
          val proposal = task.proposal
          Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.testTag("chat_card_workflow_proposal"),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Default.Extension, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
              Text(
                text = "Plugin Action Plan",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
              )
            }
            val proposalDesc = proposal?.description
            if (!proposalDesc.isNullOrBlank()) {
              Text(
                text = proposalDesc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            task.steps.forEachIndexed { idx, step ->
              val cap = PluginCapabilityRegistry.getCapability(step.pluginId)
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                if (cap != null) {
                  PluginIconTile(definition = cap.definition, size = 28.dp, cornerRadius = 8.dp)
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "${idx + 1}. ${step.pluginName}: ${step.actionName}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = if (step.isReadOnly) "Read-only lookup" else "External action (approval checked)",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (step.requiresApproval) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
            val previewNode = proposal?.nodes?.firstOrNull { it.type == com.example.domain.model.WorkflowNodeType.ACTION_APP }
            if (previewNode != null) {
              val previewCfg = previewNode.parsedConfigObject()
              val methodLabel = previewCfg.optString("method").ifBlank { "POST" }
              val endpointLabel = previewCfg.optString("operation").ifBlank { previewNode.endpointOrExpression }
              val bodyLabel = previewCfg.optString("body").ifBlank { previewNode.payloadTemplate }.trim()
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Text(
                    text = "$methodLabel $endpointLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                  if (bodyLabel.isNotBlank() && bodyLabel != "{}") {
                    Text(
                      text = bodyLabel.take(420),
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 6,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
            if (task.collectedInputs.isNotEmpty()) {
              Text(
                text = "Inputs: ${task.collectedInputs.entries.joinToString(", ") { "${it.key}=${it.value}" }}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Button(
                onClick = { onApproveProposal(task.taskId) },
                enabled = !isBusy,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("chat_proposal_approve"),
              ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Approve & Run in Chat")
              }
              TextButton(
                onClick = { onCancelTask(task.taskId) },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("chat_proposal_cancel"),
              ) {
                Text("Cancel")
              }
            }
          }
        }

        ChatCardType.APPROVAL_GATE -> {
          val approvalId = task.pendingApprovalId.orEmpty()
          Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.testTag("chat_card_approval_gate"),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Default.Security, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(20.dp))
              Text(
                text = "Approval Gate Required",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
            }
            Text(
              text = "Action & Target: ${task.approvalSummary ?: task.approvalTarget ?: "External Mutation"}",
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
            )
            if (!task.approvalPayloadPreview.isNullOrBlank()) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = task.approvalPayloadPreview.orEmpty(),
                  style = MaterialTheme.typography.labelSmall,
                  modifier = Modifier.padding(10.dp),
                )
              }
            }
            Text(
              text = "Expected effect: Performs an external action using your connected workspace account.",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
              OutlinedButton(
                onClick = { onResolveApprovalGate(task.taskId, approvalId, false) },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("chat_gate_reject"),
              ) {
                Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reject")
              }
              Button(
                onClick = { onResolveApprovalGate(task.taskId, approvalId, true) },
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("chat_gate_approve"),
              ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Approve")
              }
            }
          }
        }

        ChatCardType.EXECUTION_PROGRESS -> {
          val completedCount = task.steps.count { it.state == OrchestrationStepState.SUCCEEDED }
          val progress = if (task.steps.isEmpty()) 0f else completedCount.toFloat() / task.steps.size.toFloat()
          Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.testTag("chat_card_execution_progress"),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
              Text(
                text = "Running Workflow ($completedCount/${task.steps.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
            }
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
            task.steps.forEach { step ->
              StepStatusRow(step)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
              OutlinedButton(
                onClick = { onOpenWorkflowEditor(task.taskId) },
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("chat_progress_view_workflow"),
              ) {
                Text("View Workflow")
              }
              TextButton(
                onClick = { onCancelTask(task.taskId) },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("chat_progress_cancel"),
              ) {
                Text("Cancel")
              }
            }
          }
        }

        ChatCardType.EXECUTION_RESULT -> {
          val statusTitle =
            when (task.status) {
              ChatTaskLifecycleStatus.SUCCEEDED -> "Workflow Succeeded"
              ChatTaskLifecycleStatus.PARTIAL_SUCCESS -> "Partial Success"
              ChatTaskLifecycleStatus.REJECTED -> "Execution Rejected"
              ChatTaskLifecycleStatus.CANCELLED -> "Execution Cancelled"
              else -> "Execution Failed"
            }
          val statusIcon =
            when (task.status) {
              ChatTaskLifecycleStatus.SUCCEEDED -> Icons.Default.CheckCircle
              ChatTaskLifecycleStatus.PARTIAL_SUCCESS -> Icons.Default.Warning
              else -> Icons.Default.ErrorOutline
            }
          Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.testTag("chat_card_execution_result"),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(statusIcon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
              Text(
                text = statusTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
            }
            if (!task.resultSummary.isNullOrBlank()) {
              Text(
                text = task.resultSummary.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
              )
            }
            if (!task.errorSummary.isNullOrBlank()) {
              Text(
                text = task.errorSummary.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
              )
            }
            task.steps.forEach { step ->
              StepStatusRow(step)
            }
            if (task.status == ChatTaskLifecycleStatus.FAILED || task.status == ChatTaskLifecycleStatus.PARTIAL_SUCCESS) {
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                  onClick = { onRetryTask(task.taskId) },
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("chat_result_retry"),
                ) {
                  Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Retry Safe")
                }
              }
            }
          }
        }

        ChatCardType.CAPABILITY_ERROR -> {
          Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.testTag("chat_card_capability_error"),
          ) {
            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text("Unsupported / Blocked Request", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Text(
                text = task.errorSummary ?: "This operation is not supported by any registered App Plugin.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
              )
            }
          }
        }

        ChatCardType.NONE -> Unit
      }
    }
  }
}

@Composable
private fun StepStatusRow(step: com.example.domain.model.OrchestrationStepProgress) {
  val cap = PluginCapabilityRegistry.getCapability(step.pluginId)
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    if (cap != null) {
      PluginIconTile(definition = cap.definition, size = 24.dp, cornerRadius = 6.dp)
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = "${step.pluginName}: ${step.actionName}",
        style = MaterialTheme.typography.labelMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (!step.errorMessage.isNullOrBlank()) {
        Text(
          text = step.errorMessage.orEmpty(),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.error,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      } else if (step.outputSummary.isNotBlank()) {
        Text(
          text = step.outputSummary,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
    Text(
      text = step.state.label,
      style = MaterialTheme.typography.labelSmall,
      color =
        when (step.state) {
          OrchestrationStepState.SUCCEEDED -> Color(0xFF10B981)
          OrchestrationStepState.FAILED -> MaterialTheme.colorScheme.error
          OrchestrationStepState.WAITING_APPROVAL -> Color(0xFFF59E0B)
          else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
    )
  }
}
