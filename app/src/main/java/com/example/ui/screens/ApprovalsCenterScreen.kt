package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Approval
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.ApprovalMode
import com.example.domain.model.ApprovalPolicyConfig
import com.example.domain.model.ApprovalRequestStatus
import com.example.domain.model.PendingApprovalRequest
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.JsonCodeBlock
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.PillTone
import com.example.ui.components.PrimaryGradientButton
import com.example.ui.components.StatusPill

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ApprovalsCenterScreen(
  policy: ApprovalPolicyConfig,
  requests: List<PendingApprovalRequest>,
  onSavePolicy: (ApprovalPolicyConfig) -> Unit,
  onResolveRequest: (requestId: String, approve: Boolean) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  var mode by remember(policy) { mutableStateOf(policy.mode) }
  var autoApproveReadOnly by remember(policy) { mutableStateOf(policy.autoApproveReadOnly) }
  var autoApproveTrustedHttps by remember(policy) { mutableStateOf(policy.autoApproveTrustedHttps) }
  var pauseOnMutations by remember(policy) { mutableStateOf(policy.pauseOnMutations) }
  var conditionalExpression by remember(policy) { mutableStateOf(policy.conditionalExpression) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        title = { Text("Approvals & Safety Gates", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding).imePadding(),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.widthIn(max = 880.dp).fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        item {
          LwflowGlassCard(modifier = Modifier.fillMaxWidth(), highlightBorder = true) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Execution Approval Policy", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ApprovalMode.entries.forEach { candidate ->
                  FilterChip(
                    selected = mode == candidate,
                    onClick = { mode = candidate },
                    label = { Text(candidate.label) },
                    modifier = Modifier.testTag("approval_mode_${candidate.name}"),
                  )
                }
              }
              Text(
                text = mode.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("Auto-approve read-only HTTP GET steps", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Switch(checked = autoApproveReadOnly, onCheckedChange = { autoApproveReadOnly = it })
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("Auto-approve verified HTTPS webhook calls", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Switch(checked = autoApproveTrustedHttps, onCheckedChange = { autoApproveTrustedHttps = it })
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("Pause write & external app mutations", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Switch(checked = pauseOnMutations, onCheckedChange = { pauseOnMutations = it })
              }

              if (mode == ApprovalMode.CONDITIONAL) {
                OutlinedTextField(
                  value = conditionalExpression,
                  onValueChange = { conditionalExpression = it },
                  label = { Text("Conditional Auto-Approve Rule") },
                  supportingText = { Text("Variables: risk (low|medium), nodeType, label. Example: risk == low") },
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth().testTag("conditional_approval_rule_input"),
                )
              }

              PrimaryGradientButton(
                onClick = {
                  onSavePolicy(
                    ApprovalPolicyConfig(
                      mode = mode,
                      autoApproveReadOnly = autoApproveReadOnly,
                      autoApproveTrustedHttps = autoApproveTrustedHttps,
                      conditionalExpression = conditionalExpression.ifBlank { "risk == low" },
                      pauseOnMutations = pauseOnMutations,
                    )
                  )
                },
                modifier = Modifier.fillMaxWidth().testTag("save_approval_policy_button"),
              ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save Approval Policy", fontWeight = FontWeight.SemiBold)
              }
            }
          }
        }

        item {
          Text(
            text = "Approval Queue (${requests.count { it.status == ApprovalRequestStatus.PENDING }} Pending)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }

        if (requests.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Default.Approval,
              title = "No approval requests yet",
              message = "When a workflow hits an external mutation or Human/Conditional gate during execution, pause checkpoints appear here to approve or reject.",
            )
          }
        } else {
          items(requests, key = { it.id }) { req ->
            val tone =
              when (req.status) {
                ApprovalRequestStatus.PENDING -> PillTone.WARNING
                ApprovalRequestStatus.APPROVED -> PillTone.SUCCESS
                ApprovalRequestStatus.REJECTED -> PillTone.ERROR
              }
            LwflowGlassCard(
              modifier = Modifier.fillMaxWidth(),
              highlightBorder = req.status == ApprovalRequestStatus.PENDING,
            ) {
              Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(req.workflowName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Step: ${req.nodeLabel}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                  }
                  StatusPill(label = req.status.label, tone = tone)
                }
                Text(req.actionSummary, style = MaterialTheme.typography.bodySmall)
                Text(req.policyReason, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                if (req.payloadPreview.isNotBlank() && req.payloadPreview != "{}") {
                  JsonCodeBlock(title = "Payload Preview", code = req.payloadPreview, onCopied = {})
                }
                if (req.status == ApprovalRequestStatus.PENDING) {
                  Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                      onClick = { onResolveRequest(req.id, false) },
                      colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                      modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("reject_request_${req.id}"),
                    ) {
                      Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(Modifier.width(6.dp))
                      Text("Reject")
                    }
                    Button(
                      onClick = { onResolveRequest(req.id, true) },
                      modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("approve_request_${req.id}"),
                    ) {
                      Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(Modifier.width(6.dp))
                      Text("Approve & Resume")
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
