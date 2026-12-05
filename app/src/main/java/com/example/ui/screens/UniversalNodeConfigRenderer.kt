package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.engine.NodeConfigurationEngine
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.McpServerConnection
import com.example.domain.model.NodeConfigValidationError
import com.example.domain.model.NodeImplementationStatus
import com.example.domain.model.NodeParameterSpec
import com.example.domain.model.NodeParameterType
import com.example.domain.model.NodeRuntimeSettingsValues
import com.example.domain.model.NodeSchemaDefinition
import com.example.domain.model.WorkflowNodeType
import com.example.domain.model.WorkflowDocument
import com.example.ui.components.LwflowGlassCard

@Composable
fun PlannedNodeStatusBanner(
  nodeLabel: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth().testTag("inspector_planned_node_banner"),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Default.WarningAmber,
        contentDescription = "Planned node warning",
        tint = MaterialTheme.colorScheme.error,
        modifier = Modifier.size(20.dp),
      )
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = "Planned / Future Integration",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onErrorContainer,
        )
        Text(
          text = "'$nodeLabel' is previewed in the catalog for planning only. Its live execution handler is not yet implemented.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onErrorContainer,
        )
      }
    }
  }
}

@Composable
fun UniversalNodeParametersSection(
  schema: NodeSchemaDefinition,
  effectiveStatus: NodeImplementationStatus,
  nodeLabel: String,
  ownerWorkflowId: String,
  values: Map<String, String>,
  validationErrors: List<NodeConfigValidationError>,
  connectedAccounts: List<ConnectedAccount>,
  mcpServers: List<McpServerConnection>,
  availableWorkflows: List<WorkflowDocument>,
  loadingAiField: String?,
  onValueChange: (key: String, newValue: String) -> Unit,
  onTriggerAiSuggest: (aiFieldKey: String, currentValue: String) -> Unit,
  aiModelBindingContent: @Composable () -> Unit = {},
  aiAgentBindingContent: @Composable () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  var showAdditionalOptions by remember(schema.schemaId) { mutableStateOf(false) }

  val basicParams = remember(schema, values) { NodeConfigurationEngine.basicParameters(schema, values) }
  val advancedParams = remember(schema, values) { NodeConfigurationEngine.advancedParameters(schema, values) }
  val errorsByKey = remember(validationErrors) { validationErrors.associateBy { it.key } }

  @Composable
  fun renderParameter(param: NodeParameterSpec) {
    UniversalParameterField(
      spec = param,
      value = values[param.key] ?: param.defaultValue,
      allValues = values,
      ownerWorkflowId = ownerWorkflowId,
      error = errorsByKey[param.key],
      connectedAccounts = connectedAccounts,
      mcpServers = mcpServers,
      availableWorkflows = availableWorkflows,
      loadingAiField = loadingAiField,
      onValueChange = { next -> onValueChange(param.key, next) },
      onMultiValueUpdate = { key, next -> onValueChange(key, next) },
      onTriggerAiSuggest = onTriggerAiSuggest,
      aiModelBindingContent = aiModelBindingContent,
      aiAgentBindingContent = aiAgentBindingContent,
    )
  }

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    if (effectiveStatus == NodeImplementationStatus.PLANNED) {
      PlannedNodeStatusBanner(nodeLabel = nodeLabel)
    }

    if (schema.subtitle.isNotBlank()) {
      Text(
        text = schema.subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    if (schema.nodeType == WorkflowNodeType.AI_AGENT) {
      ExpandableInspectorSection(
        title = "AI Agent",
        description = "Instructions, connected resources, routing, and execution limits.",
        initiallyExpanded = true,
        testTag = "inspector_agent_category_main",
      ) {
        val identity = basicParams.filter { it.key in setOf("agentDescription", "agentRole") }
        val instructions = basicParams.filter { it.key in setOf("promptSource", "systemMessage", "prompt") }
        val resources = basicParams.filter { it.type == NodeParameterType.AI_AGENT_BINDING }
        val remaining = basicParams - identity.toSet() - instructions.toSet() - resources.toSet()
        if (identity.isNotEmpty()) {
          ExpandableInspectorSection(
            title = "Identity",
            description = "Describe the agent and the role it should take.",
            initiallyExpanded = true,
            testTag = "inspector_agent_identity_section",
          ) { identity.forEach { renderParameter(it) } }
        }
        if (instructions.isNotEmpty()) {
          ExpandableInspectorSection(
            title = "Instructions",
            description = "Set the system instructions and task prompt sent to the connected model.",
            initiallyExpanded = true,
            testTag = "inspector_agent_instructions_section",
          ) { instructions.forEach { renderParameter(it) } }
        }
        resources.forEach { renderParameter(it) }
        remaining.forEach { renderParameter(it) }
      }
      ExpandableInspectorSection(
        title = "Sub AI Agents",
        description = "Nested agent execution is not available in the current workflow runtime.",
        initiallyExpanded = false,
        testTag = "inspector_agent_category_subagents",
      ) {
        Text(
          "The graph can display agent nodes, but there is no runtime contract for delegating from one agent to another yet. No sub-agent controls are shown until execution and persistence support are added.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      ExpandableInspectorSection(
        title = "Additional Options",
        description = "Advanced fields supported by this node schema.",
        initiallyExpanded = advancedParams.any { errorsByKey.containsKey(it.key) },
        testTag = "inspector_agent_category_additional",
      ) {
        advancedParams.forEach { param -> renderParameter(param) }
      }
    } else {
      ExpandableInspectorSection(
        title = "Parameters",
        description = schema.subtitle,
        initiallyExpanded = true,
        testTag = "inspector_node_parameters_section",
      ) { basicParams.forEach { param -> renderParameter(param) } }
    }

    if (advancedParams.isNotEmpty() && schema.nodeType != WorkflowNodeType.AI_AGENT) {
      val advancedErrorCount = advancedParams.count { errorsByKey.containsKey(it.key) }
      LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Surface(
            onClick = { showAdditionalOptions = !showAdditionalOptions },
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0f),
            modifier = Modifier.fillMaxWidth().testTag("inspector_additional_options_toggle"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text =
                    if (advancedErrorCount > 0) "Additional Options ($advancedErrorCount issue)"
                    else "Additional Options (${advancedParams.size})",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                  color =
                    if (advancedErrorCount > 0) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = if (showAdditionalOptions) "Hide advanced parameters" else "Headers, system prompt, input mapping & notes",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Icon(
                imageVector = if (showAdditionalOptions) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (showAdditionalOptions) "Collapse additional options" else "Expand additional options",
              )
            }
          }

          AnimatedVisibility(visible = showAdditionalOptions) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              advancedParams.forEach { param -> renderParameter(param) }
            }
          }
        }
      }
    }
  }
}

@Composable
fun ExpandableInspectorSection(
  title: String,
  description: String,
  initiallyExpanded: Boolean,
  testTag: String,
  content: @Composable () -> Unit,
) {
  var expanded by remember(testTag) { mutableStateOf(initiallyExpanded) }
  LwflowGlassCard(modifier = Modifier.fillMaxWidth().testTag(testTag)) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Surface(
        onClick = { expanded = !expanded },
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Icon(
            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
            contentDescription = if (expanded) "Collapse $title" else "Expand $title",
          )
        }
      }
      AnimatedVisibility(visible = expanded) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) { content() }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UniversalParameterField(
  spec: NodeParameterSpec,
  value: String,
  allValues: Map<String, String>,
  ownerWorkflowId: String,
  error: NodeConfigValidationError?,
  connectedAccounts: List<ConnectedAccount>,
  mcpServers: List<McpServerConnection>,
  availableWorkflows: List<WorkflowDocument>,
  loadingAiField: String?,
  onValueChange: (String) -> Unit,
  onMultiValueUpdate: (String, String) -> Unit,
  onTriggerAiSuggest: (aiFieldKey: String, currentValue: String) -> Unit,
  aiModelBindingContent: @Composable () -> Unit,
  aiAgentBindingContent: @Composable () -> Unit,
) {
  val fieldTag = spec.testTagOverride ?: "inspector_param_${spec.key}"
  val labelText = if (spec.required) "${spec.label} *" else "${spec.label} (Optional)"
  val isExpr = value.contains("{{")

  when (spec.type) {
    NodeParameterType.AI_MODEL_BINDING -> {
      Text(labelText, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
      ExpandableInspectorSection(
        title = "Model Connection",
        description = "Choose a model connection already configured and stored securely in AI Models.",
        initiallyExpanded = true,
        testTag = "inspector_model_connection_section",
      ) { aiModelBindingContent() }
    }
    NodeParameterType.AI_AGENT_BINDING -> {
      Text(labelText, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
      ExpandableInspectorSection(
        title = "Model, Memory & Tools",
        description = "Connect compatible model, memory, and tool nodes to this agent.",
        initiallyExpanded = true,
        testTag = "inspector_agent_resources_section",
      ) { aiAgentBindingContent() }
    }

    NodeParameterType.BOOLEAN -> {
      val checked = value.equals("true", ignoreCase = true)
      N8nSettingToggleCard(
        title = labelText,
        description = spec.helperText.ifBlank { "Toggle parameter value." },
        checked = checked,
        onCheckedChange = { onValueChange(if (it) "true" else "false") },
        switchTestTag = fieldTag,
      )
    }

    NodeParameterType.SELECT -> {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = labelText,
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          spec.options.forEach { opt ->
            FilterChip(
              selected = value.equals(opt.value, ignoreCase = true),
              onClick = { onValueChange(opt.value) },
              label = { Text(opt.label) },
              modifier = Modifier.testTag("${fieldTag}_${opt.value}"),
            )
          }
        }
        if (error != null) {
          Text(
            text = error.message,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
          )
        } else if (spec.helperText.isNotBlank()) {
          Text(
            text = spec.helperText,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    NodeParameterType.CREDENTIAL -> {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = "Android Keystore encrypted credential",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = labelText,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
          )
        }
        if (connectedAccounts.isNotEmpty()) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            connectedAccounts.forEach { acct ->
              val selected = value == acct.connectionId
              FilterChip(
                selected = selected,
                onClick = { onValueChange(acct.connectionId) },
                label = {
                  Text(
                    "${acct.integrationName} • ${acct.accountLabel} (${acct.maskedSecretHint})",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                },
                modifier = Modifier.testTag("inspector_cred_${acct.connectionId}"),
              )
            }
          }
        } else {
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            shape = MaterialTheme.shapes.small,
          ) {
            Text(
              text = "No connected accounts yet. Add credentials in Integrations Hub (stored in Android Keystore) or enter a valid connection ID.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.fillMaxWidth().padding(10.dp),
            )
          }
        }
        OutlinedTextField(
          value = value,
          onValueChange = onValueChange,
          label = { Text("Credential Connection ID") },
          placeholder = { Text("conn_slack_ws_default") },
          singleLine = true,
          isError = error != null,
          supportingText = {
            if (error != null) {
              Text(error.message, color = MaterialTheme.colorScheme.error)
            } else if (spec.helperText.isNotBlank()) {
              Text(spec.helperText)
            }
          },
          modifier = Modifier.fillMaxWidth().testTag(fieldTag),
        )
      }
    }

    NodeParameterType.MCP_SERVER -> {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(labelText, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        if (mcpServers.isNotEmpty()) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            mcpServers.forEach { server ->
              FilterChip(
                selected = value == server.serverId,
                onClick = {
                  onValueChange(server.serverId)
                  val curTool = allValues["toolName"].orEmpty()
                  val firstTool = server.parsedTools().firstOrNull()?.name.orEmpty()
                  if (curTool.isBlank() && firstTool.isNotBlank()) {
                    onMultiValueUpdate("toolName", firstTool)
                  }
                },
                label = { Text("${server.name} (${server.parsedTools().size} tools)") },
                modifier = Modifier.testTag("inspector_mcp_server_${server.serverId}"),
              )
            }
          }
        }
        OutlinedTextField(
          value = value,
          onValueChange = onValueChange,
          label = { Text(labelText) },
          singleLine = true,
          isError = error != null,
          supportingText = error?.let { { Text(it.message, color = MaterialTheme.colorScheme.error) } },
          modifier = Modifier.fillMaxWidth().testTag(fieldTag),
        )
      }
    }

    NodeParameterType.MCP_TOOL -> {
      val selectedServerId = allValues["mcpServerId"].orEmpty()
      val discoveredTools =
        remember(selectedServerId, mcpServers) {
          mcpServers.firstOrNull { it.serverId == selectedServerId }?.parsedTools().orEmpty()
        }
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(labelText, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        if (discoveredTools.isNotEmpty()) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            discoveredTools.forEach { tool ->
              FilterChip(
                selected = value == tool.name,
                onClick = { onValueChange(tool.name) },
                label = { Text(tool.name) },
              )
            }
          }
        }
        OutlinedTextField(
          value = value,
          onValueChange = onValueChange,
          label = { Text(labelText) },
          placeholder = { Text("search_issues") },
          singleLine = true,
          isError = error != null,
          supportingText = error?.let { { Text(it.message, color = MaterialTheme.colorScheme.error) } },
          modifier = Modifier.fillMaxWidth().testTag(fieldTag),
        )
      }
    }

    NodeParameterType.WORKFLOW_REF -> {
      val candidates =
        remember(availableWorkflows, ownerWorkflowId) {
          availableWorkflows.filter { it.workflowId.isNotBlank() && it.workflowId != ownerWorkflowId }
        }
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(labelText, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        if (candidates.isNotEmpty()) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            candidates.take(8).forEach { wf ->
              FilterChip(
                selected = value == wf.workflowId,
                onClick = { onValueChange(wf.workflowId) },
                label = { Text(wf.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("inspector_wf_ref_${wf.workflowId}"),
              )
            }
          }
        }
        OutlinedTextField(
          value = value,
          onValueChange = onValueChange,
          label = { Text(labelText) },
          placeholder = { Text("wf_target_id") },
          singleLine = true,
          isError = error != null,
          supportingText = error?.let { { Text(it.message, color = MaterialTheme.colorScheme.error) } },
          modifier = Modifier.fillMaxWidth().testTag(fieldTag),
        )
      }
    }

    NodeParameterType.NUMBER -> {
      OutlinedTextField(
        value = value,
        onValueChange = { raw -> onValueChange(raw.filter { it.isDigit() || it == '.' || it == '-' }) },
        label = { Text(labelText) },
        placeholder = spec.placeholder.takeIf { it.isNotBlank() }?.let { { Text(it) } },
        singleLine = true,
        isError = error != null,
        supportingText = {
          if (error != null) {
            Text(error.message, color = MaterialTheme.colorScheme.error)
          } else if (spec.helperText.isNotBlank()) {
            Text(spec.helperText)
          }
        },
        modifier = Modifier.fillMaxWidth().testTag(fieldTag),
      )
    }

    NodeParameterType.TEXT,
    NodeParameterType.MULTILINE,
    NodeParameterType.JSON -> {
      val multiline = spec.type != NodeParameterType.TEXT
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (spec.supportsExpressions) {
          N8nParameterModeHeader(
            title = labelText,
            isExpression = isExpr,
            onSwitchFixed = {
              onValueChange(value.removePrefix("{{").removeSuffix("}}").trim())
            },
            onSwitchExpression = {
              if (!value.contains("{{")) {
                onValueChange(if (value.isBlank()) "{{ \$json.value }}" else "{{ $value }}")
              }
            },
          )
        }
        OutlinedTextField(
          value = value,
          onValueChange = onValueChange,
          label = { Text(labelText) },
          placeholder = spec.placeholder.takeIf { it.isNotBlank() }?.let { { Text(it) } },
          singleLine = !multiline,
          minLines = if (spec.type == NodeParameterType.JSON) 3 else if (multiline) 2 else 1,
          maxLines = if (spec.type == NodeParameterType.JSON) 6 else if (multiline) 5 else 1,
          isError = error != null,
          supportingText = {
            if (error != null) {
              Text(error.message, color = MaterialTheme.colorScheme.error)
            } else if (spec.helperText.isNotBlank()) {
              Text(spec.helperText)
            }
          },
          trailingIcon =
            spec.aiAssistField?.let { aiField ->
              {
                IconButton(
                  onClick = { onTriggerAiSuggest(aiField, value) },
                  enabled = loadingAiField == null,
                  modifier = Modifier.testTag("ai_suggest_${aiField}_button"),
                ) {
                  if (loadingAiField == aiField) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                  } else {
                    Icon(
                      imageVector = Icons.Default.AutoAwesome,
                      contentDescription = "AI suggest ${spec.label}",
                      tint = MaterialTheme.colorScheme.primary,
                    )
                  }
                }
              }
            },
          modifier = Modifier.fillMaxWidth().testTag(fieldTag),
        )
      }
    }
  }
}

@Composable
fun UniversalNodeSettingsTab(
  schema: NodeSchemaDefinition,
  settings: NodeRuntimeSettingsValues,
  onSettingsChange: (NodeRuntimeSettingsValues) -> Unit,
  modifier: Modifier = Modifier,
) {
  val caps = schema.settingsCapabilities
  var retryCountInput by remember(schema.schemaId, settings.retryOnFail) {
    mutableStateOf(settings.retryCount.toString())
  }
  var retryBackoffInput by remember(schema.schemaId) {
    mutableStateOf(settings.retryBackoffMs.toString())
  }
  var timeoutInput by remember(schema.schemaId) {
    mutableStateOf(settings.timeoutMs.toString())
  }

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Text("Node Settings", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

    if (caps.supportsAlwaysOutputData) {
      N8nSettingToggleCard(
        title = "Always Output Data",
        description = "If active, emits a single empty item when output would otherwise be empty so downstream steps keep running.",
        checked = settings.alwaysOutputData,
        onCheckedChange = { onSettingsChange(settings.copy(alwaysOutputData = it)) },
        switchTestTag = "inspector_always_output_data_switch",
      )
    }

    if (caps.supportsExecuteOnce) {
      N8nSettingToggleCard(
        title = "Execute Once",
        description = "If active, the node executes only once using data from the first received item.",
        checked = settings.executeOnce,
        onCheckedChange = { onSettingsChange(settings.copy(executeOnce = it)) },
        switchTestTag = "inspector_execute_once_switch",
      )
    }

    if (caps.supportsRetryOnFail) {
      LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Retry On Fail", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
              Text(
                "Automatically retry node execution when transient failures occur.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = settings.retryOnFail,
              onCheckedChange = { enabled ->
                val nextCount = if (enabled && settings.retryCount == 0) 3 else if (!enabled) 0 else settings.retryCount
                retryCountInput = nextCount.toString()
                onSettingsChange(settings.copy(retryOnFail = enabled, retryCount = nextCount))
              },
              modifier = Modifier.testTag("inspector_retry_on_fail_switch"),
            )
          }

          AnimatedVisibility(visible = settings.retryOnFail) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(
                value = retryCountInput,
                onValueChange = { raw ->
                  val clean = raw.filter(Char::isDigit)
                  retryCountInput = clean
                  val count = clean.toIntOrNull()?.coerceIn(0, 5) ?: 0
                  onSettingsChange(settings.copy(retryOnFail = count > 0, retryCount = count))
                },
                label = { Text("Max. Tries") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("inspector_retry_input"),
              )
              OutlinedTextField(
                value = retryBackoffInput,
                onValueChange = { raw ->
                  val clean = raw.filter(Char::isDigit)
                  retryBackoffInput = clean
                  val ms = clean.toIntOrNull()?.coerceIn(0, 60000) ?: 500
                  onSettingsChange(settings.copy(retryBackoffMs = ms))
                },
                label = { Text("Wait Between Tries (ms)") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("inspector_retry_backoff_input"),
              )
            }
          }
        }
      }
    }

    if (caps.supportsErrorBehavior) {
      LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("On Error", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
          Text(
            "Action to take when the node execution fails.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
              Triple("fail", "Stop Workflow", "Halt execution and raise failure"),
              Triple("continue", "Continue", "Pass error JSON on main output branch"),
              Triple("fallback", "Continue (using error output)", "Route failed execution to error branch"),
            ).forEach { (key, title, desc) ->
              val selected = settings.errorBehavior == key
              Surface(
                onClick = { onSettingsChange(settings.copy(errorBehavior = key)) },
                shape = MaterialTheme.shapes.small,
                color =
                  if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                  else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border =
                  BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                  ),
                modifier = Modifier.fillMaxWidth().testTag("inspector_error_behavior_$key"),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                  if (selected) {
                    Icon(
                      Icons.Default.Check,
                      contentDescription = "Selected",
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    if (caps.supportsTimeout) {
      val parsedTimeout = timeoutInput.toIntOrNull()
      val timeoutInvalid = timeoutInput.isBlank() || parsedTimeout == null || parsedTimeout !in 1000..120000
      OutlinedTextField(
        value = timeoutInput,
        onValueChange = { raw ->
          val clean = raw.filter(Char::isDigit)
          timeoutInput = clean
          val ms = clean.toIntOrNull()?.coerceIn(1000, 120000)
          if (ms != null) {
            onSettingsChange(settings.copy(timeoutMs = ms))
          }
        },
        label = { Text("Timeout (ms)") },
        singleLine = true,
        isError = timeoutInvalid,
        supportingText = {
          if (timeoutInvalid) {
            Text("Timeout must be between 1,000 and 120,000 ms", color = MaterialTheme.colorScheme.error)
          }
        },
        modifier = Modifier.fillMaxWidth().testTag("inspector_timeout_input"),
      )
    }

    N8nSettingToggleCard(
      title = "Node Enabled",
      description = "Disabled nodes and their attached bindings are skipped during execution.",
      checked = settings.enabled,
      onCheckedChange = { onSettingsChange(settings.copy(enabled = it)) },
      switchTestTag = "inspector_node_enabled_switch",
    )

    if (caps.supportsNotes) {
      LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = settings.notes,
            onValueChange = { onSettingsChange(settings.copy(notes = it)) },
            label = { Text("Notes") },
            placeholder = { Text("Add a note to document what this node does...") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth().testTag("inspector_settings_notes_input"),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Display Note in Flow?", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
              Text(
                "Show note subtitle beneath this node on the canvas.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = settings.displayNoteInFlow,
              onCheckedChange = { onSettingsChange(settings.copy(displayNoteInFlow = it)) },
              modifier = Modifier.testTag("inspector_display_note_switch"),
            )
          }
        }
      }
    }
  }
}

@Composable
internal fun N8nSettingToggleCard(
  title: String,
  description: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  switchTestTag: String,
) {
  LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Spacer(Modifier.width(12.dp))
      Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = Modifier.testTag(switchTestTag),
      )
    }
  }
}

@Composable
internal fun N8nParameterModeHeader(
  title: String,
  isExpression: Boolean,
  onSwitchFixed: () -> Unit,
  onSwitchExpression: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
      Surface(
        onClick = onSwitchFixed,
        shape = MaterialTheme.shapes.extraSmall,
        color = if (!isExpression) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
      ) {
        Text(
          text = "Fixed",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = if (!isExpression) FontWeight.Bold else FontWeight.Normal,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
      }
      Surface(
        onClick = onSwitchExpression,
        shape = MaterialTheme.shapes.extraSmall,
        color = if (isExpression) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
      ) {
        Text(
          text = "Expression",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = if (isExpression) FontWeight.Bold else FontWeight.Normal,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
      }
    }
  }
}
