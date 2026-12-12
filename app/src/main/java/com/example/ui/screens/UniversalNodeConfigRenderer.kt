package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import com.example.domain.engine.PluginCapabilityRegistry
import com.example.ui.components.PluginMentionSelectorPopup
import org.json.JSONObject
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.NodeConfigurationEngine
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.McpServerConnection
import com.example.domain.model.NodeConfigValidationError
import com.example.domain.model.NodeImplementationStatus
import com.example.domain.model.NodeParameterSpec
import com.example.domain.model.NodeParameterType
import com.example.domain.model.NodeRuntimeSettingsValues
import com.example.domain.model.NodeSchemaDefinition
import com.example.domain.model.WorkflowDocument
import com.example.domain.model.WorkflowNodeType
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill

internal class TopOverscrollCollapseConnection(
  private val scrollState: ScrollState,
  private val thresholdPx: Float,
  private val isExpanded: () -> Boolean,
  private val onCollapse: () -> Unit,
) : NestedScrollConnection {
  var topOverscrollPx: Float = 0f
    private set
  var collapsedInCurrentGesture: Boolean = false
    private set

  fun reset() {
    topOverscrollPx = 0f
    collapsedInCurrentGesture = false
  }

  override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
    // Scrolling upward (available.y < 0 moves content toward bottom items) cancels any pending top overscroll
    if (available.y < 0f) {
      topOverscrollPx = 0f
      collapsedInCurrentGesture = false
    }
    return Offset.Zero
  }

  override fun onPostScroll(
    consumed: Offset,
    available: Offset,
    source: NestedScrollSource,
  ): Offset {
    if (!isExpanded()) return Offset.Zero

    if (available.y > 0f) {
      if (source != NestedScrollSource.UserInput) {
        // Momentum flings at the top boundary must never collapse the section
        // and are consumed at value == 0 so they cannot dismiss parent ModalBottomSheets.
        topOverscrollPx = 0f
        return if (scrollState.value == 0) Offset(0f, available.y) else Offset.Zero
      }

      if (scrollState.value > 0 || consumed.y > 0f) {
        // Normal scroll returning toward first item OR the frame that reaches value == 0:
        // hitting the top item never closes the section immediately.
        topOverscrollPx = 0f
        return if (scrollState.value == 0) Offset(0f, available.y) else Offset.Zero
      }

      // Already at top boundary (value == 0) and user continues dragging downward
      if (!collapsedInCurrentGesture) {
        topOverscrollPx += available.y
        if (topOverscrollPx >= thresholdPx) {
          collapsedInCurrentGesture = true
          topOverscrollPx = 0f
          onCollapse()
        }
      }
      return Offset(0f, available.y)
    }

    if (available.y < 0f) {
      topOverscrollPx = 0f
    }
    return Offset.Zero
  }

  override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
    topOverscrollPx = 0f
    collapsedInCurrentGesture = false
    return if (scrollState.value == 0 && available.y > 0f) Velocity(0f, available.y) else Velocity.Zero
  }
}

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
internal fun UniversalExpandableSectionCard(
  sectionNumber: Int,
  title: String,
  subtitle: String = "",
  expanded: Boolean,
  onToggle: () -> Unit,
  errorCount: Int = 0,
  badgeText: String? = null,
  toggleTestTag: String? = null,
  highlightBorder: Boolean = false,
  scrollMaxHeight: Dp = 360.dp,
  collapseThreshold: Dp = 72.dp,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val sectionScrollState = rememberScrollState()
  val density = LocalDensity.current
  val thresholdPx = with(density) { collapseThreshold.toPx() }
  val currentExpanded by rememberUpdatedState(expanded)
  val currentOnToggle by rememberUpdatedState(onToggle)
  val collapseConnection =
    remember(sectionScrollState, thresholdPx) {
      TopOverscrollCollapseConnection(
        scrollState = sectionScrollState,
        thresholdPx = thresholdPx,
        isExpanded = { currentExpanded },
        onCollapse = { if (currentExpanded) currentOnToggle() },
      )
    }

  LaunchedEffect(expanded) {
    collapseConnection.reset()
    if (!expanded && sectionScrollState.value != 0) {
      sectionScrollState.scrollTo(0)
    }
  }

  LwflowGlassCard(
    modifier = modifier.fillMaxWidth(),
    highlightBorder = highlightBorder || errorCount > 0,
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Surface(
        onClick = onToggle,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0f),
        modifier =
          Modifier.fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .let { if (toggleTestTag != null) it.testTag(toggleTestTag) else it },
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color =
              if (errorCount > 0) MaterialTheme.colorScheme.errorContainer
              else if (expanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
              else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            border =
              BorderStroke(
                width = 1.dp,
                color =
                  if (errorCount > 0) MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
                  else if (expanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                  else MaterialTheme.colorScheme.outlineVariant,
              ),
          ) {
            Box(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "$sectionNumber.",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color =
                  if (errorCount > 0) MaterialTheme.colorScheme.error
                  else if (expanded) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color =
                  if (errorCount > 0) MaterialTheme.colorScheme.error
                  else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
              )
              if (errorCount > 0) {
                StatusPill(label = "$errorCount issue", tone = PillTone.ERROR)
              } else if (!badgeText.isNullOrBlank()) {
                StatusPill(label = badgeText, tone = PillTone.NEUTRAL)
              }
            }
            if (subtitle.isNotBlank()) {
              Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Icon(
            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
            contentDescription = if (expanded) "Collapse $title" else "Expand $title",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      AnimatedVisibility(visible = expanded) {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .heightIn(max = scrollMaxHeight)
              .nestedScroll(collapseConnection)
              .verticalScroll(sectionScrollState)
              .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
              .let { if (toggleTestTag != null) it.testTag("${toggleTestTag}_scroll_content") else it },
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          content()
        }
      }
    }
  }
}

@Composable
internal fun FieldRequirementBadge(
  required: Boolean,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(999.dp),
    color =
      if (required) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    border =
      BorderStroke(
        width = 0.8.dp,
        color =
          if (required) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
          else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
      ),
  ) {
    Text(
      text = if (required) "Required *" else "Optional",
      style = MaterialTheme.typography.labelSmall,
      fontWeight = if (required) FontWeight.Bold else FontWeight.Medium,
      color =
        if (required) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
    )
  }
}

@Composable
internal fun AiPromptEnhanceIconButton(
  fieldKey: String,
  fieldLabel: String,
  loadingAiField: String?,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  IconButton(
    onClick = onClick,
    enabled = loadingAiField == null,
    modifier = modifier.size(48.dp).testTag("ai_suggest_${fieldKey}_button"),
  ) {
    if (loadingAiField == fieldKey) {
      CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
    } else {
      Icon(
        imageVector = Icons.Default.AutoAwesome,
        contentDescription = "Enhance $fieldLabel with AI",
        tint = MaterialTheme.colorScheme.primary,
      )
    }
  }
}

private fun defaultSectionTitleFor(nodeType: WorkflowNodeType): String =
  when {
    nodeType.isTrigger -> "Trigger Configuration"
    nodeType == WorkflowNodeType.ACTION_HTTP || nodeType == WorkflowNodeType.ACTION_APP -> "Endpoint & Authentication"
    nodeType == WorkflowNodeType.MCP_TOOL -> "MCP Server & Tool Selection"
    nodeType == WorkflowNodeType.MEMORY -> "Memory Store Configuration"
    nodeType == WorkflowNodeType.SUB_WORKFLOW -> "Sub-Workflow Target"
    else -> "Core Configuration"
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
  val expandedSections = remember(schema.schemaId) { mutableStateMapOf<String, Boolean>() }

  val basicParams = remember(schema, values) { NodeConfigurationEngine.basicParameters(schema, values) }
  val advancedParams = remember(schema, values) { NodeConfigurationEngine.advancedParameters(schema, values) }
  val errorsByKey = remember(validationErrors) { validationErrors.associateBy { it.key } }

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

    // Specialized 7-section AI Model Inspector and Main/Sub AI Agent Inspector
    when (schema.nodeType) {
      WorkflowNodeType.AI_MODEL -> {
        aiModelBindingContent()
        return@Column
      }
      WorkflowNodeType.AI_AGENT -> {
        aiAgentBindingContent()
        return@Column
      }
      else -> Unit
    }

    // Group basic parameters into numbered single-column expandable sections
    val groupedBasic =
      remember(basicParams, schema.nodeType) {
        basicParams.groupBy { param ->
          param.sectionTitle.ifBlank { defaultSectionTitleFor(schema.nodeType) }
        }
      }

    var sectionIndex = 1
    groupedBasic.forEach { (sectionTitle, sectionParams) ->
      val currentNumber = sectionIndex++
      val sectionErrors = sectionParams.count { errorsByKey.containsKey(it.key) }
      val isExpanded = expandedSections[sectionTitle] ?: false
      UniversalExpandableSectionCard(
        sectionNumber = currentNumber,
        title = sectionTitle,
        subtitle = "${sectionParams.size} field(s) • Fill Required * fields",
        expanded = isExpanded,
        onToggle = { expandedSections[sectionTitle] = !isExpanded },
        errorCount = sectionErrors,
        toggleTestTag = "inspector_section_toggle_$currentNumber",
      ) {
        sectionParams.forEach { param ->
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
      }
    }

    if (advancedParams.isNotEmpty()) {
      val advancedErrorCount = advancedParams.count { errorsByKey.containsKey(it.key) }
      UniversalExpandableSectionCard(
        sectionNumber = sectionIndex,
        title = "Additional Options",
        subtitle = if (showAdditionalOptions) "Optional headers, mappings & notes" else "${advancedParams.size} optional field(s) (collapsed)",
        expanded = showAdditionalOptions,
        onToggle = { showAdditionalOptions = !showAdditionalOptions },
        errorCount = advancedErrorCount,
        badgeText = "${advancedParams.size}",
        toggleTestTag = "inspector_additional_options_toggle",
      ) {
        advancedParams.forEach { param ->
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
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun UniversalParameterField(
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
  aiModelBindingContent: @Composable () -> Unit = {},
  aiAgentBindingContent: @Composable () -> Unit = {},
) {
  val fieldTag = spec.testTagOverride ?: "inspector_param_${spec.key}"
  val isExpr = value.contains("{{")

  when (spec.type) {
    NodeParameterType.AI_MODEL_BINDING -> aiModelBindingContent()
    NodeParameterType.AI_AGENT_BINDING -> aiAgentBindingContent()

    NodeParameterType.BOOLEAN -> {
      val checked = value.equals("true", ignoreCase = true)
      N8nSettingToggleCard(
        title = spec.label,
        description = spec.helperText.ifBlank { "Toggle parameter value." },
        checked = checked,
        onCheckedChange = { onValueChange(if (it) "true" else "false") },
        switchTestTag = fieldTag,
        required = spec.required,
      )
    }

    NodeParameterType.SELECT -> {
      val allowCustomValue =
        spec.supportsExpressions ||
          spec.testTagOverride == "inspector_endpoint_input" ||
          spec.key == "eventType" ||
          spec.key == "operation"
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FieldLabelHeader(label = spec.label, required = spec.required)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          spec.options.forEach { opt ->
            FilterChip(
              selected = value.equals(opt.value, ignoreCase = true),
              onClick = { onValueChange(opt.value) },
              label = { Text(opt.label) },
              modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("${fieldTag}_${opt.value}"),
            )
          }
        }
        if (allowCustomValue) {
          OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = if (spec.placeholder.isNotBlank()) ({ Text(spec.placeholder) }) else null,
            singleLine = true,
            isError = error != null,
            modifier = Modifier.fillMaxWidth().testTag(fieldTag),
          )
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
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(
              imageVector = Icons.Default.Lock,
              contentDescription = "Android Keystore encrypted credential",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = spec.label,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
            )
          }
          FieldRequirementBadge(required = spec.required)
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
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("inspector_cred_${acct.connectionId}"),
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
          label = { Text("Credential Connection ID${if (spec.required) " *" else ""}") },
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
        FieldLabelHeader(label = spec.label, required = spec.required)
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
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("inspector_mcp_server_${server.serverId}"),
              )
            }
          }
        }
        OutlinedTextField(
          value = value,
          onValueChange = onValueChange,
          label = { Text("${spec.label}${if (spec.required) " *" else ""}") },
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
        FieldLabelHeader(label = spec.label, required = spec.required)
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
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
              )
            }
          }
        }
        OutlinedTextField(
          value = value,
          onValueChange = onValueChange,
          label = { Text("${spec.label}${if (spec.required) " *" else ""}") },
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
        FieldLabelHeader(label = spec.label, required = spec.required)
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
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("inspector_wf_ref_${wf.workflowId}"),
              )
            }
          }
        }
        OutlinedTextField(
          value = value,
          onValueChange = onValueChange,
          label = { Text("${spec.label}${if (spec.required) " *" else ""}") },
          placeholder = { Text("wf_target_id") },
          singleLine = true,
          isError = error != null,
          supportingText = error?.let { { Text(it.message, color = MaterialTheme.colorScheme.error) } },
          modifier = Modifier.fillMaxWidth().testTag(fieldTag),
        )
      }
    }

    NodeParameterType.NUMBER -> {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FieldLabelHeader(label = spec.label, required = spec.required)
        OutlinedTextField(
          value = value,
          onValueChange = { raw -> onValueChange(raw.filter { it.isDigit() || it == '.' || it == '-' }) },
          label = { Text("${spec.label}${if (spec.required) " *" else ""}") },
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
    }

    NodeParameterType.TEXT,
    NodeParameterType.MULTILINE,
    NodeParameterType.JSON -> {
      val multiline = spec.type != NodeParameterType.TEXT
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (spec.supportsExpressions) {
          N8nParameterModeHeader(
            title = spec.label,
            required = spec.required,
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
        } else {
          FieldLabelHeader(label = spec.label, required = spec.required)
        }
        if (spec.key == "providerKey") {
          var showActionPicker by remember { mutableStateOf(false) }
          OutlinedButton(
            onClick = { showActionPicker = true },
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp).testTag("select_plugin_action_button"),
          ) {
            Icon(Icons.Default.Extension, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Select Plugin Action (@ Catalog)", fontSize = 12.sp)
          }
          if (showActionPicker) {
            PluginMentionSelectorPopup(
              onDismiss = { showActionPicker = false },
              onSelectPlugin = { mention ->
                onValueChange(mention.pluginId)
                val matchingAccount = connectedAccounts.firstOrNull { it.providerKey.equals(mention.pluginId, ignoreCase = true) }
                if (matchingAccount != null) {
                  onMultiValueUpdate("credentialId", matchingAccount.id)
                }
                if (!mention.actionId.isNullOrBlank()) {
                  val act = PluginCapabilityRegistry.resolveAction(mention.pluginId, mention.actionId)
                  if (act != null) {
                    onMultiValueUpdate("operation", act.endpointTemplate)
                    if (act.inputSchema.isNotEmpty()) {
                      val jsonMap = JSONObject()
                      act.inputSchema.forEach { f ->
                        jsonMap.put(f.key, f.example.ifBlank { "{{ \$json.${f.key} }}" })
                      }
                      onMultiValueUpdate("body", jsonMap.toString(2))
                    }
                  }
                }
                showActionPicker = false
              },
              installedPluginIds = connectedAccounts.map { it.providerKey }.toSet(),
              connectedAccounts = connectedAccounts,
            )
          }
        }
        OutlinedTextField(
          value = value,
          onValueChange = onValueChange,
          label = { Text("${spec.label}${if (spec.required) " *" else ""}") },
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
                AiPromptEnhanceIconButton(
                  fieldKey = aiField,
                  fieldLabel = spec.label,
                  loadingAiField = loadingAiField,
                  onClick = { onTriggerAiSuggest(aiField, value) },
                )
              }
            },
          modifier = Modifier.fillMaxWidth().testTag(fieldTag),
        )
      }
    }
  }
}

@Composable
internal fun FieldLabelHeader(
  label: String,
  required: Boolean,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.weight(1f),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Spacer(Modifier.width(8.dp))
    FieldRequirementBadge(required = required)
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

  var expandExecution by remember(schema.schemaId) { mutableStateOf(false) }
  var expandRetry by remember(schema.schemaId) { mutableStateOf(false) }
  var expandError by remember(schema.schemaId) { mutableStateOf(false) }
  var expandNotes by remember(schema.schemaId) { mutableStateOf(false) }

  var sectionCounter = 1

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Text(
      text = "Node Runtime Settings",
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
    )

    UniversalExpandableSectionCard(
      sectionNumber = sectionCounter++,
      title = "Execution & Output",
      subtitle = "Node enabled state & item emission controls",
      expanded = expandExecution,
      onToggle = { expandExecution = !expandExecution },
      toggleTestTag = "settings_section_toggle_1",
    ) {
      N8nSettingToggleCard(
        title = "Node Enabled",
        description = "Disabled nodes and their attached bindings are skipped during execution.",
        checked = settings.enabled,
        onCheckedChange = { onSettingsChange(settings.copy(enabled = it)) },
        switchTestTag = "inspector_node_enabled_switch",
        required = false,
      )

      if (caps.supportsAlwaysOutputData) {
        N8nSettingToggleCard(
          title = "Always Output Data",
          description = "If active, emits a single empty item when output would otherwise be empty so downstream steps keep running.",
          checked = settings.alwaysOutputData,
          onCheckedChange = { onSettingsChange(settings.copy(alwaysOutputData = it)) },
          switchTestTag = "inspector_always_output_data_switch",
          required = false,
        )
      }

      if (caps.supportsExecuteOnce) {
        N8nSettingToggleCard(
          title = "Execute Once",
          description = "If active, the node executes only once using data from the first received item.",
          checked = settings.executeOnce,
          onCheckedChange = { onSettingsChange(settings.copy(executeOnce = it)) },
          switchTestTag = "inspector_execute_once_switch",
          required = false,
        )
      }
    }

    if (caps.supportsRetryOnFail || caps.supportsTimeout) {
      UniversalExpandableSectionCard(
        sectionNumber = sectionCounter++,
        title = "Retry & Timeout",
        subtitle = "Transient failure recovery and per-step timeout guard",
        expanded = expandRetry,
        onToggle = { expandRetry = !expandRetry },
        toggleTestTag = "settings_section_toggle_2",
      ) {
        if (caps.supportsRetryOnFail) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              FieldLabelHeader(label = "Retry On Fail", required = false)
              Text(
                "Automatically retry node execution when transient failures occur.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(Modifier.width(8.dp))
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

        if (caps.supportsTimeout) {
          val parsedTimeout = timeoutInput.toIntOrNull()
          val timeoutInvalid = timeoutInput.isBlank() || parsedTimeout == null || parsedTimeout !in 1000..120000
          FieldLabelHeader(label = "Step Timeout (ms)", required = false)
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
              } else {
                Text("Valid range: 1,000 - 120,000 ms")
              }
            },
            modifier = Modifier.fillMaxWidth().testTag("inspector_timeout_input"),
          )
        }
      }
    }

    if (caps.supportsErrorBehavior) {
      UniversalExpandableSectionCard(
        sectionNumber = sectionCounter++,
        title = "On Error Behavior",
        subtitle = "Control workflow routing if this node fails",
        expanded = expandError,
        onToggle = { expandError = !expandError },
        toggleTestTag = "settings_section_toggle_3",
      ) {
        FieldLabelHeader(label = "Failure Handling Strategy", required = false)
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
              modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("inspector_error_behavior_$key"),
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

    if (caps.supportsNotes) {
      UniversalExpandableSectionCard(
        sectionNumber = sectionCounter,
        title = "Notes & Canvas Display",
        subtitle = "Document behavior and show subtitle on canvas",
        expanded = expandNotes,
        onToggle = { expandNotes = !expandNotes },
        toggleTestTag = "settings_section_toggle_4",
      ) {
        FieldLabelHeader(label = "Documentation Note", required = false)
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

@Composable
internal fun N8nSettingToggleCard(
  title: String,
  description: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  switchTestTag: String,
  required: Boolean = false,
) {
  LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f, fill = false),
          )
          FieldRequirementBadge(required = required)
        }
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
  required: Boolean = false,
  isExpression: Boolean,
  onSwitchFixed: () -> Unit,
  onSwitchExpression: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      modifier = Modifier.weight(1f),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f, fill = false),
      )
      FieldRequirementBadge(required = required)
    }
    Spacer(Modifier.width(6.dp))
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
