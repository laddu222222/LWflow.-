package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import com.example.ui.components.PluginMentionData
import com.example.ui.components.PluginMentionSelectorPopup
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.AutomationRepository
import com.example.data.remote.ai.AiCatalogModel
import com.example.domain.engine.NodeConfigurationEngine
import com.example.domain.engine.WorkflowGraphValidator
import com.example.domain.model.AiAgentRoutingPolicy
import com.example.domain.model.AiAuthScheme
import com.example.domain.model.AiCapability
import com.example.domain.model.AiConnectionMode
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiModelConnectionSettings
import com.example.domain.model.AiModelConnectionStatus
import com.example.domain.model.AiModelParameters
import com.example.domain.model.AiModelRole
import com.example.domain.model.AiProtocol
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.McpServerConnection
import com.example.domain.model.McpServerStatus
import com.example.domain.model.ModelParameterSupport
import com.example.domain.model.NodeConfigValidationError
import com.example.domain.model.NodeSchemaDefinition
import com.example.domain.model.SubAgentConfig
import com.example.domain.model.WorkflowConnection
import com.example.domain.model.WorkflowConnectionType
import com.example.domain.model.WorkflowDocument
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.DirectApiConnectionUiState
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiModelNodeInspectorSection(
  modelNode: WorkflowNode,
  schema: NodeSchemaDefinition,
  values: Map<String, String>,
  validationErrors: List<NodeConfigValidationError>,
  ownerWorkflowId: String,
  connectedAccounts: List<ConnectedAccount>,
  availableWorkflows: List<WorkflowDocument>,
  allNodes: List<WorkflowNode>,
  connections: List<WorkflowConnection>,
  aiModels: List<AiModelConfig>,
  mcpServers: List<McpServerConnection>,
  selectedConfigId: String,
  parameters: AiModelParameters,
  loadingAiField: String?,
  directApiState: DirectApiConnectionUiState = DirectApiConnectionUiState(),
  onValueChange: (String, String) -> Unit,
  onTriggerAiSuggest: (String, String) -> Unit,
  onSelectAiModelConfig: (AiModelConfig) -> Unit,
  onParametersChange: (AiModelParameters) -> Unit,
  onOpenAgentNode: (WorkflowNode) -> Unit,
  testingAiModelId: String? = null,
  onTestAiModelConnection: ((String) -> Unit)? = null,
  onTestNodeStep: (() -> Unit)? = null,
  lastNodeTestResult: AutomationRepository.SingleNodeTestResult? = null,
  onConnectAndFetchDirectModels: (
    rawApiKey: String,
    rawBaseUrl: String,
    formatOverride: AiProtocol?,
    authOverride: AiAuthScheme?,
    customHeaders: Map<String, String>,
    useStoredKeyIfBlank: Boolean,
  ) -> Unit = { _, _, _, _, _, _ -> },
  onSelectDirectCatalogModel: (AiCatalogModel, onSelected: (AiModelConfig?) -> Unit) -> Unit = { _, _ -> },
  onSaveAndTestCustomModel: (
    modelName: String,
    rawApiKey: String,
    rawBaseUrl: String,
    apiFormat: AiProtocol?,
    onSaved: (AiModelConfig?) -> Unit,
  ) -> Unit = { _, _, _, _, _ -> },
) {
  val byId = remember(allNodes) { allNodes.associateBy { it.id } }
  val errorsByKey = remember(validationErrors) { validationErrors.associateBy { it.key } }
  val paramsByKey = remember(schema) { schema.parameters.associateBy { it.key } }

  val selectedConfig =
    aiModels.firstOrNull { selectedConfigId.isNotBlank() && it.id == selectedConfigId }
      ?: aiModels.firstOrNull {
        modelNode.endpointOrExpression.isNotBlank() &&
          (it.id == modelNode.endpointOrExpression || it.modelName.equals(modelNode.endpointOrExpression, ignoreCase = true))
      }

  val paramSupport: ModelParameterSupport =
    selectedConfig?.supportedParameters() ?: ModelParameterSupport()

  val consumerAgentEdges =
    remember(connections, modelNode.id) {
      connections.filter {
        it.sourceId == modelNode.id &&
          (it.parsedConnectionType() == WorkflowConnectionType.AI_MODEL ||
            WorkflowGraphValidator.canonicalPortId(it.effectiveSourcePort) == "ai_model")
      }
    }

  val connectionMethod = values["connectionMethod"]?.ifBlank { "model" } ?: "model"

  // Expand/collapse state for the 7 sections (all collapsed by default for clean scanning)
  var expandConnection by remember(modelNode.id) { mutableStateOf(false) }
  var expandPrompts by remember(modelNode.id) { mutableStateOf(false) }
  var expandModelParams by remember(modelNode.id) { mutableStateOf(false) }
  var expandAdvanced by remember(modelNode.id) { mutableStateOf(false) }
  var expandCapabilities by remember(modelNode.id) { mutableStateOf(false) }
  var expandConnectionTest by remember(modelNode.id) { mutableStateOf(false) }
  var expandAdditional by remember(modelNode.id) { mutableStateOf(false) }

  // Direct API & Custom Model local transient input buffers (secrets passed only to Android Keystore handlers)
  var directApiKeyInput by remember(modelNode.id) { mutableStateOf("") }
  var directBaseUrlInput by remember(modelNode.id) { mutableStateOf(directApiState.resolvedBaseUrl) }
  var customModelNameInput by remember(modelNode.id) { mutableStateOf(values["modelName"].orEmpty()) }
  var customBaseUrlInput by remember(modelNode.id) { mutableStateOf("") }
  var customApiKeyInput by remember(modelNode.id) { mutableStateOf("") }
  var customProtocol by remember(modelNode.id) { mutableStateOf(AiProtocol.OPENAI_COMPATIBLE) }

  @Composable
  fun RenderSchemaField(key: String) {
    val spec = paramsByKey[key] ?: return
    UniversalParameterField(
      spec = spec,
      value = values[spec.key] ?: spec.defaultValue,
      allValues = values,
      ownerWorkflowId = ownerWorkflowId,
      error = errorsByKey[spec.key],
      connectedAccounts = connectedAccounts,
      mcpServers = mcpServers,
      availableWorkflows = availableWorkflows,
      loadingAiField = loadingAiField,
      onValueChange = { onValueChange(spec.key, it) },
      onMultiValueUpdate = onValueChange,
      onTriggerAiSuggest = onTriggerAiSuggest,
    )
  }

  // ---- 1. Model Connection ----
  val connErrors = listOfNotNull(errorsByKey["connectionMethod"], errorsByKey["modelName"]).size
  UniversalExpandableSectionCard(
    sectionNumber = 1,
    title = "Model Connection",
    subtitle = "Connect via Model, Direct API, Custom AI Model, or MCP Tool",
    expanded = expandConnection,
    onToggle = { expandConnection = !expandConnection },
    errorCount = connErrors,
    toggleTestTag = "model_section_toggle_1",
    badgeText =
      when (connectionMethod) {
        "direct_api" -> "Direct API"
        "custom_model" -> "Custom AI"
        "mcp_tool" -> "MCP Tool"
        else -> "Model"
      },
  ) {
    FieldLabelHeader(label = "Connection Method", required = true)
    LazyRow(
      modifier = Modifier.fillMaxWidth().clipToBounds(),
      contentPadding = PaddingValues(horizontal = 2.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      val methodItems =
        listOf(
          "model" to "Model",
          "direct_api" to "Direct API",
          "custom_model" to "Custom AI Model",
          "mcp_tool" to "MCP Tool",
        )
      items(methodItems, key = { it.first }) { (methodKey, methodLabel) ->
        FilterChip(
          selected = connectionMethod == methodKey,
          onClick = { onValueChange("connectionMethod", methodKey) },
          label = { Text(methodLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
          modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("model_conn_method_$methodKey"),
        )
      }
    }

    when (connectionMethod) {
      "model" -> {
        FieldLabelHeader(label = "Saved Keystore Models", required = false)
        if (aiModels.isEmpty()) {
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            shape = MaterialTheme.shapes.small,
          ) {
            Text(
              text = "No AI Provider Models configured yet. Switch to 'Direct API' or 'Custom AI Model' above, or add one in AI -> AI Models.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.fillMaxWidth().padding(10.dp),
            )
          }
        } else {
          LazyRow(
            modifier = Modifier.fillMaxWidth().clipToBounds(),
            contentPadding = PaddingValues(horizontal = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(aiModels, key = { it.id }) { cfg ->
              FilterChip(
                selected = selectedConfig?.id == cfg.id,
                onClick = { onSelectAiModelConfig(cfg) },
                label = {
                  Text(
                    text = "${cfg.effectiveDisplayName} (${cfg.resolvedProviderName})",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                },
                modifier = Modifier.widthIn(max = 260.dp).defaultMinSize(minHeight = 48.dp).testTag("model_node_pick_cfg_${cfg.id}"),
              )
            }
          }
        }
      }

      "direct_api" -> {
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
          shape = MaterialTheme.shapes.small,
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Direct Provider API Connection (Keystore Encrypted)",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
            )
            FieldLabelHeader(label = "Provider API Key", required = true)
            OutlinedTextField(
              value = directApiKeyInput,
              onValueChange = { directApiKeyInput = it },
              label = { Text("API Key (leave blank to reuse stored key)") },
              placeholder = { Text(directApiState.savedKeyHint ?: "AIza..., sk-..., gsk_...") },
              visualTransformation = PasswordVisualTransformation(),
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("model_direct_api_key_input"),
            )
            FieldLabelHeader(label = "Custom Base URL (if non-standard)", required = false)
            OutlinedTextField(
              value = directBaseUrlInput,
              onValueChange = { directBaseUrlInput = it },
              label = { Text("Provider Base URL (optional)") },
              placeholder = { Text("Auto-detected from key prefix") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            Button(
              onClick = {
                onConnectAndFetchDirectModels(
                  directApiKeyInput,
                  directBaseUrlInput,
                  null,
                  null,
                  emptyMap(),
                  true,
                )
              },
              enabled = !directApiState.isFetching,
              modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("model_direct_fetch_button"),
            ) {
              if (directApiState.isFetching) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                Spacer(Modifier.width(8.dp))
                Text("Fetching Models...")
              } else {
                Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Fetch Models")
              }
            }
            if (!directApiState.errorMessage.isNullOrBlank()) {
              Text(
                text = directApiState.errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
              )
            }
            if (directApiState.availableModels.isNotEmpty()) {
              Text(
                text = "Available Models (${directApiState.availableModels.size}) — tap to verify & bind:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
              )
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                directApiState.availableModels.take(18).forEach { catModel ->
                  FilterChip(
                    selected = values["modelName"].equals(catModel.id, ignoreCase = true),
                    enabled = directApiState.selectingModelId == null,
                    onClick = {
                      onSelectDirectCatalogModel(catModel) { savedCfg ->
                        if (savedCfg != null) {
                          onSelectAiModelConfig(savedCfg)
                        } else {
                          onValueChange("modelName", catModel.id)
                        }
                      }
                    },
                    label = {
                      Text(
                        if (directApiState.selectingModelId == catModel.id) "Verifying ${catModel.displayName}..."
                        else catModel.displayName,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                  )
                }
              }
            }
          }
        }
      }

      "custom_model" -> {
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
          shape = MaterialTheme.shapes.small,
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Custom OpenAI / Anthropic / Local HTTPS Endpoint",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
            )
            FieldLabelHeader(label = "Endpoint URL", required = true)
            OutlinedTextField(
              value = customBaseUrlInput,
              onValueChange = { customBaseUrlInput = it },
              label = { Text("HTTPS Base URL *") },
              placeholder = { Text("https://openrouter.ai/api/v1 or http://10.0.2.2:11434/v1") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            FieldLabelHeader(label = "Model ID", required = true)
            OutlinedTextField(
              value = customModelNameInput,
              onValueChange = {
                customModelNameInput = it
                onValueChange("modelName", it)
              },
              label = { Text("Custom Model Name *") },
              placeholder = { Text("llama-3.3-70b-versatile") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            FieldLabelHeader(label = "API Key (encrypted in Keystore)", required = false)
            OutlinedTextField(
              value = customApiKeyInput,
              onValueChange = { customApiKeyInput = it },
              label = { Text("API Key (optional for Ollama/local)") },
              visualTransformation = PasswordVisualTransformation(),
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            FieldLabelHeader(label = "API Format", required = false)
            LazyRow(
              modifier = Modifier.fillMaxWidth().clipToBounds(),
              contentPadding = PaddingValues(horizontal = 2.dp),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              items(AiProtocol.manualFormats(), key = { it.wireValue }) { proto ->
                FilterChip(
                  selected = customProtocol == proto,
                  onClick = { customProtocol = proto },
                  label = { Text(proto.displayLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                )
              }
            }
            Button(
              onClick = {
                onSaveAndTestCustomModel(
                  customModelNameInput,
                  customApiKeyInput,
                  customBaseUrlInput,
                  customProtocol,
                ) { savedCfg ->
                  if (savedCfg != null) {
                    onSelectAiModelConfig(savedCfg)
                  }
                }
              },
              enabled = customModelNameInput.isNotBlank() && customBaseUrlInput.isNotBlank(),
              modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("model_custom_save_button"),
            ) {
              Text("Save & Connect Custom Model")
            }
          }
        }
      }

      "mcp_tool" -> {
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
          shape = MaterialTheme.shapes.small,
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Default.Hub, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
              Text("MCP Tool Server Binding", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            }
            Text(
              text = "Bind discovered MCP server tools for tool-enabled runs. Standard LLM inference still requires a configured AI Model.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (mcpServers.isEmpty()) {
              Text(
                text = "No MCP Servers connected yet. Configure one in MCP -> Servers.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              val currentSrvId = values["mcpServerId"].orEmpty()
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                mcpServers.forEach { srv ->
                  FilterChip(
                    selected = currentSrvId == srv.serverId,
                    onClick = {
                      onValueChange("mcpServerId", srv.serverId)
                      onValueChange("integrationId", srv.serverId)
                    },
                    label = { Text("${srv.name} (${srv.parsedTools().size} tools)") },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("inspector_mcp_server_${srv.serverId}"),
                  )
                }
              }
              val activeSrv = mcpServers.firstOrNull { it.serverId == currentSrvId }
              if (activeSrv != null && activeSrv.parsedTools().isNotEmpty()) {
                val curTool = values["mcpToolName"].orEmpty()
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  activeSrv.parsedTools().forEach { tool ->
                    FilterChip(
                      selected = curTool == tool.name,
                      onClick = { onValueChange("mcpToolName", tool.name) },
                      label = { Text(tool.name) },
                      modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    if (selectedConfig != null) {
      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        shape = MaterialTheme.shapes.small,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Column {
              Text(
                text = "${selectedConfig.resolvedProviderName} • ${selectedConfig.resolvedProtocol.displayLabel}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text =
                  if (selectedConfig.hasKey) "Keystore Credential: ${selectedConfig.maskedKeyHint.ifBlank { "Encrypted" }}"
                  else if (!selectedConfig.requiresApiKey) "Local endpoint (no key required)"
                  else "Missing Keystore Credential",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          StatusPill(
            label = selectedConfig.status.label,
            tone =
              when (selectedConfig.status) {
                AiModelConnectionStatus.CONNECTED -> PillTone.SUCCESS
                AiModelConnectionStatus.FAILED -> PillTone.ERROR
                AiModelConnectionStatus.TESTING -> PillTone.PRIMARY
                else -> PillTone.NEUTRAL
              },
          )
        }
      }
    }

    RenderSchemaField("modelName")
  }

  // ---- 2. Prompt Configuration ----
  val promptErrors = listOfNotNull(errorsByKey["systemPrompt"], errorsByKey["prompt"], errorsByKey["promptVariables"], errorsByKey["payloadTemplate"]).size
  UniversalExpandableSectionCard(
    sectionNumber = 2,
    title = "Prompt Configuration",
    subtitle = "System prompt, user prompt, prompt variables & structured input",
    expanded = expandPrompts,
    onToggle = { expandPrompts = !expandPrompts },
    errorCount = promptErrors,
    toggleTestTag = "model_section_toggle_2",
  ) {
    RenderSchemaField("systemPrompt")
    RenderSchemaField("prompt")
    RenderSchemaField("promptVariables")
    RenderSchemaField("payloadTemplate")
  }

  // ---- 3. Model Parameters ----
  UniversalExpandableSectionCard(
    sectionNumber = 3,
    title = "Model Parameters",
    subtitle = "Sampling, token limits, penalties & streaming supported by this model",
    expanded = expandModelParams,
    onToggle = { expandModelParams = !expandModelParams },
    toggleTestTag = "model_section_toggle_3",
  ) {
    ModelParametersEditorBlock(
      title = "Sampling & Generation Controls",
      support = paramSupport,
      params = parameters,
      onChange = onParametersChange,
    )
  }

  // ---- 4. Advanced Options (collapsed by default) ----
  val advErrors = listOfNotNull(errorsByKey["responseFormat"], errorsByKey["customHeaders"], errorsByKey["customParams"]).size
  UniversalExpandableSectionCard(
    sectionNumber = 4,
    title = "Advanced Options",
    subtitle = if (expandAdvanced) "Response format, custom headers & provider overrides" else "Collapsed by default (3 optional settings)",
    expanded = expandAdvanced,
    onToggle = { expandAdvanced = !expandAdvanced },
    errorCount = advErrors,
    badgeText = "Optional",
    toggleTestTag = "model_section_toggle_4",
  ) {
    RenderSchemaField("responseFormat")
    RenderSchemaField("customHeaders")
    RenderSchemaField("customParams")
  }

  // ---- 5. Model Capabilities ----
  UniversalExpandableSectionCard(
    sectionNumber = 5,
    title = "Model Capabilities",
    subtitle = "Supported modalities & features detected for this model",
    expanded = expandCapabilities,
    onToggle = { expandCapabilities = !expandCapabilities },
    toggleTestTag = "model_section_toggle_5",
  ) {
    val activeCaps = selectedConfig?.capabilities ?: setOf(AiCapability.CHAT)
    val capabilityRows =
      listOf(
        "Text / Chat" to (AiCapability.CHAT in activeCaps || AiCapability.CODING in activeCaps),
        "Vision / Image Input" to (AiCapability.VISION in activeCaps || AiCapability.IMAGE in activeCaps),
        "Audio Input / Output" to (AiCapability.AUDIO in activeCaps),
        "Embeddings / Rerank" to (AiCapability.EMBEDDING in activeCaps || AiCapability.RERANK in activeCaps),
        "Structured Output (JSON)" to paramSupport.jsonMode,
        "Streaming Responses" to paramSupport.streaming,
        "Coding / Tool Calling" to (AiCapability.CODING in activeCaps || AiCapability.CHAT in activeCaps),
      )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      capabilityRows.forEach { (capLabel, enabled) ->
        StatusPill(
          label = if (enabled) "✓ $capLabel" else capLabel,
          tone = if (enabled) PillTone.VIOLET else PillTone.NEUTRAL,
        )
      }
    }
  }

  // ---- 6. Connection Test ----
  UniversalExpandableSectionCard(
    sectionNumber = 6,
    title = "Connection Test",
    subtitle = "Verify live provider authentication, latency & prompt response",
    expanded = expandConnectionTest,
    onToggle = { expandConnectionTest = !expandConnectionTest },
    toggleTestTag = "model_section_toggle_6",
  ) {
    if (selectedConfig != null) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "${selectedConfig.effectiveDisplayName} (${selectedConfig.resolvedProviderName})",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )
          val latencyStr = selectedConfig.lastResponseTimeMs?.let { "${it} ms" } ?: "Not measured"
          Text(
            text = "Latency: $latencyStr • Protocol: ${selectedConfig.resolvedProtocol.displayLabel}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        StatusPill(
          label = selectedConfig.status.label,
          tone =
            when (selectedConfig.status) {
              AiModelConnectionStatus.CONNECTED -> PillTone.SUCCESS
              AiModelConnectionStatus.FAILED -> PillTone.ERROR
              else -> PillTone.NEUTRAL
            },
        )
      }
      if (!selectedConfig.lastErrorMessage.isNullOrBlank()) {
        Text(
          text = "Error Details: ${selectedConfig.lastErrorMessage}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
        )
      }
      if (onTestAiModelConnection != null) {
        val isTestingThis = testingAiModelId == selectedConfig.id
        OutlinedButton(
          onClick = { onTestAiModelConnection(selectedConfig.id) },
          enabled = testingAiModelId == null,
          modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("model_node_test_connection_button"),
        ) {
          if (isTestingThis) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
            Text("Testing Provider Connection...")
          } else {
            Text("Test Provider Connection (${selectedConfig.resolvedProviderName})")
          }
        }
      }
    } else {
      Text(
        text = "Select or connect an AI Model in Section 1 to verify provider authentication directly, or run a prompt step test below.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    if (onTestNodeStep != null) {
      OutlinedButton(
        onClick = onTestNodeStep,
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("model_node_run_prompt_test_button"),
      ) {
        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Run Test Prompt Against Node")
      }
    }

    lastNodeTestResult?.let { res ->
      Surface(
        color =
          if (res.succeeded) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
          else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
        shape = MaterialTheme.shapes.small,
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = if (res.succeeded) "Step Test Passed (${res.durationMs}ms)" else "Step Test Failed",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
          )
          val text = res.errorMessage?.takeIf { it.isNotBlank() } ?: res.outputPreview.take(400)
          if (text.isNotBlank()) {
            Text(text = text, style = MaterialTheme.typography.bodySmall)
          }
        }
      }
    }
  }

  // ---- 7. Additional Options (collapsed by default; keeps inspector_additional_options_toggle) ----
  val addOptErrors = listOfNotNull(errorsByKey["integrationId"], errorsByKey["outputMapping"], errorsByKey["tags"], errorsByKey["metadata"], errorsByKey["inputMapping"], errorsByKey["notes"]).size
  UniversalExpandableSectionCard(
    sectionNumber = 7,
    title = "Additional Options",
    subtitle = if (expandAdditional) "Provider ID, tags, metadata, mappings, notes & consumer agents" else "Optional metadata, mappings & consumer agents",
    expanded = expandAdditional,
    onToggle = { expandAdditional = !expandAdditional },
    errorCount = addOptErrors,
    toggleTestTag = "inspector_additional_options_toggle",
  ) {
    RenderSchemaField("integrationId")
    RenderSchemaField("outputMapping")
    RenderSchemaField("inputMapping")
    RenderSchemaField("tags")
    RenderSchemaField("metadata")
    RenderSchemaField("notes")

    Text("Connected Consumer Agents (${consumerAgentEdges.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    if (consumerAgentEdges.isEmpty()) {
      Text(
        text = "Connect this AI Model's purple 'AI Model' port to any number of AI Agent nodes on the Canvas.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    } else {
      consumerAgentEdges.forEach { edge ->
        val agent = byId[edge.targetId]
        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(agent?.label ?: edge.targetId, style = MaterialTheme.typography.titleSmall)
              Text(
                text = "Role: ${edge.settings.role.label} • Order #${edge.displayOrder + 1}${if (!edge.enabled) " (Disabled)" else ""}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            if (agent != null) {
              TextButton(onClick = { onOpenAgentNode(agent) }) {
                Text("Open Agent")
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiAgentInspectorSetupSection(
  agentNode: WorkflowNode,
  schema: NodeSchemaDefinition,
  values: Map<String, String>,
  validationErrors: List<NodeConfigValidationError>,
  ownerWorkflowId: String,
  connectedAccounts: List<ConnectedAccount>,
  availableWorkflows: List<WorkflowDocument>,
  loadingAiField: String?,
  allNodes: List<WorkflowNode>,
  connections: List<WorkflowConnection>,
  aiModels: List<AiModelConfig>,
  mcpServers: List<McpServerConnection>,
  selectedMcpToolIds: Set<String>,
  routingPolicy: AiAgentRoutingPolicy,
  subAgents: List<SubAgentConfig>,
  onValueChange: (String, String) -> Unit,
  onTriggerAiSuggest: (String, String) -> Unit,
  onTriggerCustomAiEnhance: (fieldKey: String, currentValue: String, onApply: (String) -> Unit) -> Unit,
  onRoutingPolicyChange: (AiAgentRoutingPolicy) -> Unit,
  onSubAgentsChange: (List<SubAgentConfig>) -> Unit,
  onAddTypedConnection: (sourceId: String, sourcePortId: String, targetId: String, targetPortId: String, settings: AiModelConnectionSettings) -> Unit,
  onUpdateConnection: (String, (WorkflowConnection) -> WorkflowConnection) -> Unit,
  onToggleConnectionEnabled: (String) -> Unit,
  onReorderConnection: (String, Int) -> Unit,
  onRemoveConnection: (String) -> Unit,
  onCreateConnectedResourceNode: (consumerNodeId: String, resourceType: WorkflowNodeType, aiModelConfig: AiModelConfig?, role: AiModelRole, mcpServer: McpServerConnection?) -> Unit,
  onOpenNode: (WorkflowNode) -> Unit,
  onEditConnectionOverrides: (WorkflowConnection) -> Unit,
) {
  val errorsByKey = remember(validationErrors) { validationErrors.associateBy { it.key } }
  val paramsByKey = remember(schema) { schema.parameters.associateBy { it.key } }
  val byId = remember(allNodes) { allNodes.associateBy { it.id } }

  // Main Agent expand states (all collapsed by default)
  var expMainIdentity by remember(agentNode.id) { mutableStateOf(false) }
  var expMainInstructions by remember(agentNode.id) { mutableStateOf(false) }
  var expMainResources by remember(agentNode.id) { mutableStateOf(false) }
  var selectedResourceTab by remember(agentNode.id) { mutableStateOf("model") }
  var expMainExecution by remember(agentNode.id) { mutableStateOf(false) }

  // Sub AI Agents expand states & active index (all collapsed by default)
  var selectedSubAgentId by remember(agentNode.id) { mutableStateOf(subAgents.firstOrNull()?.id) }
  var expSubMgmt by remember(agentNode.id) { mutableStateOf(false) }
  var expSubInstructions by remember(agentNode.id) { mutableStateOf(false) }
  var expSubModel by remember(agentNode.id) { mutableStateOf(false) }
  var expSubMemory by remember(agentNode.id) { mutableStateOf(false) }
  var expSubTools by remember(agentNode.id) { mutableStateOf(false) }
  var expSubExecution by remember(agentNode.id) { mutableStateOf(false) }

  // Additional options (collapsed by default)
  var expAdditional by remember(agentNode.id) { mutableStateOf(false) }

  var showAddExistingModel by remember { mutableStateOf(false) }
  var showCreateNewModelNode by remember { mutableStateOf(false) }
  var showAddToolOrMcp by remember { mutableStateOf(false) }
  var showPluginMentionPicker by remember { mutableStateOf(false) }
  var showCreateNewMemoryNode by remember { mutableStateOf(false) }

  val visibleKeys = remember(schema, values) {
    NodeConfigurationEngine.visibleParameters(schema, values).map { it.key }.toSet()
  }

  @Composable
  fun RenderAgentField(key: String) {
    if (key !in visibleKeys) return
    val spec = paramsByKey[key] ?: return
    UniversalParameterField(
      spec = spec,
      value = values[spec.key] ?: spec.defaultValue,
      allValues = values,
      ownerWorkflowId = ownerWorkflowId,
      error = errorsByKey[spec.key],
      connectedAccounts = connectedAccounts,
      mcpServers = mcpServers,
      availableWorkflows = availableWorkflows,
      loadingAiField = loadingAiField,
      onValueChange = { onValueChange(spec.key, it) },
      onMultiValueUpdate = onValueChange,
      onTriggerAiSuggest = onTriggerAiSuggest,
    )
  }

  val modelConnections =
    remember(connections, agentNode.id) {
      connections
        .filter {
          it.targetId == agentNode.id &&
            (it.parsedConnectionType() == WorkflowConnectionType.AI_MODEL ||
              WorkflowGraphValidator.canonicalPortId(it.effectiveTargetPort) == "ai_model")
        }
        .sortedWith(compareBy<WorkflowConnection> { it.displayOrder }.thenBy { it.settings.priority })
    }

  val toolConnections =
    remember(connections, agentNode.id) {
      connections
        .filter {
          it.targetId == agentNode.id &&
            (it.parsedConnectionType() in setOf(WorkflowConnectionType.AI_TOOL, WorkflowConnectionType.MCP_TOOL) ||
              WorkflowGraphValidator.canonicalPortId(it.effectiveTargetPort) in setOf("ai_tool", "mcp_tool"))
        }
        .sortedWith(compareBy<WorkflowConnection> { it.displayOrder }.thenBy { it.settings.priority })
    }

  val memoryConnections =
    remember(connections, agentNode.id) {
      connections
        .filter {
          it.targetId == agentNode.id &&
            (it.parsedConnectionType() == WorkflowConnectionType.MEMORY ||
              WorkflowGraphValidator.canonicalPortId(it.effectiveTargetPort) == "ai_memory")
        }
        .sortedBy { it.displayOrder }
    }

  val existingUnlinkedModelNodes =
    allNodes.filter { candidate ->
      candidate.id != agentNode.id &&
        candidate.type == WorkflowNodeType.AI_MODEL &&
        modelConnections.none { it.sourceId == candidate.id }
    }

  val existingUnlinkedToolNodes =
    allNodes.filter { candidate ->
      candidate.id != agentNode.id &&
        candidate.type in setOf(
          WorkflowNodeType.MCP_TOOL,
          WorkflowNodeType.ACTION_HTTP,
          WorkflowNodeType.ACTION_APP,
          WorkflowNodeType.CUSTOM_CODE,
          WorkflowNodeType.DATA_TRANSFORM,
          WorkflowNodeType.SUB_WORKFLOW,
        ) &&
        toolConnections.none { it.sourceId == candidate.id }
    }

  val existingUnlinkedMemoryNodes =
    allNodes.filter { candidate ->
      candidate.id != agentNode.id &&
        candidate.type == WorkflowNodeType.MEMORY &&
        memoryConnections.none { it.sourceId == candidate.id }
    }

  // ======================== A. MAIN AGENT CONFIGURATION ========================
  Text(
    text = "Main Agent Configuration",
    style = MaterialTheme.typography.titleSmall,
    fontWeight = FontWeight.Bold,
    color = MaterialTheme.colorScheme.primary,
  )

  // 1. Identity
  UniversalExpandableSectionCard(
    sectionNumber = 1,
    title = "Identity",
    subtitle = "Main agent role, specialization & summary",
    expanded = expMainIdentity,
    onToggle = { expMainIdentity = !expMainIdentity },
    toggleTestTag = "agent_section_toggle_1",
  ) {
    RenderAgentField("agentRole")
    RenderAgentField("agentDescription")
  }

  // 2. Instructions
  val instrErrors = listOfNotNull(errorsByKey["promptSource"], errorsByKey["systemMessage"], errorsByKey["prompt"], errorsByKey["constraints"]).size
  UniversalExpandableSectionCard(
    sectionNumber = 2,
    title = "Instructions",
    subtitle = "Prompt source, system instructions, task goal & guardrails",
    expanded = expMainInstructions,
    onToggle = { expMainInstructions = !expMainInstructions },
    errorCount = instrErrors,
    toggleTestTag = "agent_section_toggle_2",
  ) {
    RenderAgentField("promptSource")
    RenderAgentField("systemMessage")
    RenderAgentField("prompt")
    RenderAgentField("constraints")
  }

  // 3. Model, Tool & Memory (single horizontal equal-size selector row)
  val totalResourceLinks = modelConnections.size + toolConnections.size + memoryConnections.size
  UniversalExpandableSectionCard(
    sectionNumber = 3,
    title = "Model, Tool & Memory",
    subtitle = "${modelConnections.size} models • ${toolConnections.size} tools • ${memoryConnections.size} memory",
    expanded = expMainResources,
    onToggle = { expMainResources = !expMainResources },
    badgeText = "$totalResourceLinks",
    toggleTestTag = "agent_section_toggle_3",
  ) {
    FieldLabelHeader(label = "Create & Connect", required = false)
    val resourceOptions =
      listOf(
        Triple("model", "Model", modelConnections.size to Icons.Default.AutoAwesome),
        Triple("tool", "Tool", toolConnections.size to Icons.Default.Build),
        Triple("memory", "Memory", memoryConnections.size to Icons.Default.Storage),
      )

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
      val useEqualWeight = maxWidth >= 270.dp
      val rowModifier =
        if (useEqualWeight) {
          Modifier.fillMaxWidth()
        } else {
          Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        }

      Row(
        modifier = rowModifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        resourceOptions.forEach { (tabKey, label, meta) ->
          val (count, icon) = meta
          val selected = selectedResourceTab == tabKey
          val cardModifier =
            (if (useEqualWeight) Modifier.weight(1f) else Modifier.width(96.dp))
              .height(66.dp)
              .testTag("agent_selector_$tabKey")

          Surface(
            onClick = { selectedResourceTab = tabKey },
            shape = RoundedCornerShape(14.dp),
            color =
              if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
              else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            border =
              BorderStroke(
                width = if (selected) 1.5.dp else 1.dp,
                color =
                  if (selected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.outlineVariant,
              ),
            modifier = cardModifier,
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              Icon(
                imageVector = icon,
                contentDescription = "$label configuration",
                tint =
                  if (selected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.height(4.dp))
              Text(
                text = if (count > 0) "$label ($count)" else label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color =
                  if (selected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    when (selectedResourceTab) {
      "model" -> {
        if (modelConnections.isEmpty()) {
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            shape = MaterialTheme.shapes.small,
          ) {
            Text(
              text = "No AI Model nodes wired to this agent yet. Connect an existing model node or create one below.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.fillMaxWidth().padding(12.dp),
            )
          }
        } else {
          modelConnections.forEachIndexed { idx, edge ->
            val modelNode = byId[edge.sourceId]
            val nodeCfg = modelNode?.parsedConfigObject()
            val cfgId = nodeCfg?.optString("aiModelConfigId").orEmpty()
            val linkedConfig =
              aiModels.firstOrNull { cfgId.isNotEmpty() && it.id == cfgId }
                ?: aiModels.firstOrNull {
                  val ref = modelNode?.endpointOrExpression.orEmpty()
                  ref.isNotEmpty() && (it.id == ref || it.modelName.equals(ref, ignoreCase = true))
                }

            LwflowGlassCard(
              modifier = Modifier.fillMaxWidth().testTag("agent_model_binding_${edge.id}"),
              highlightBorder = edge.enabled && idx == 0,
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Row(
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      StatusPill(
                        label = "#${idx + 1}",
                        tone = if (idx == 0 && edge.enabled) PillTone.SUCCESS else PillTone.NEUTRAL,
                      )
                      Text(
                        text = modelNode?.label ?: edge.sourceId,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    Text(
                      text =
                        buildString {
                          append(linkedConfig?.resolvedProviderName ?: modelNode?.configSummary?.ifBlank { "AI Model" } ?: "AI Model")
                          val mName = linkedConfig?.modelName ?: modelNode?.endpointOrExpression.orEmpty()
                          if (mName.isNotBlank()) append(" • $mName")
                        },
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  Switch(
                    checked = edge.enabled,
                    onCheckedChange = { onToggleConnectionEnabled(edge.id) },
                    modifier = Modifier.testTag("agent_model_toggle_${edge.id}"),
                  )
                }

                LazyRow(
                  modifier = Modifier.fillMaxWidth().clipToBounds(),
                  contentPadding = PaddingValues(horizontal = 2.dp),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  items(AiModelRole.entries) { role ->
                    FilterChip(
                      selected = edge.settings.role == role,
                      onClick = {
                        onUpdateConnection(edge.id) { cur ->
                          cur.copy(settings = cur.settings.copy(role = role))
                        }
                      },
                      label = { Text(role.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                      modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    )
                  }
                }

                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  IconButton(
                    onClick = { onReorderConnection(edge.id, -1) },
                    enabled = idx > 0,
                    modifier = Modifier.size(48.dp).testTag("agent_model_up_${edge.id}"),
                  ) {
                    Icon(Icons.Default.ArrowUpward, contentDescription = "Move model up")
                  }
                  IconButton(
                    onClick = { onReorderConnection(edge.id, 1) },
                    enabled = idx < modelConnections.lastIndex,
                    modifier = Modifier.size(48.dp).testTag("agent_model_down_${edge.id}"),
                  ) {
                    Icon(Icons.Default.ArrowDownward, contentDescription = "Move model down")
                  }
                  OutlinedButton(
                    onClick = { onEditConnectionOverrides(edge) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("agent_model_overrides_${edge.id}"),
                  ) {
                    Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (edge.settings.parameterOverrides != null) "Overrides *" else "Overrides")
                  }
                  if (modelNode != null) {
                    OutlinedButton(
                      onClick = { onOpenNode(modelNode) },
                      modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("agent_model_open_${edge.id}"),
                    ) {
                      Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("Open")
                    }
                  }
                  IconButton(
                    onClick = { onRemoveConnection(edge.id) },
                    modifier = Modifier.size(48.dp).testTag("agent_model_disconnect_${edge.id}"),
                  ) {
                    Icon(Icons.Default.LinkOff, contentDescription = "Disconnect model", tint = MaterialTheme.colorScheme.error)
                  }
                }
              }
            }
          }
        }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (existingUnlinkedModelNodes.isNotEmpty()) {
            OutlinedButton(
              onClick = { showAddExistingModel = !showAddExistingModel },
              modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("agent_link_existing_model_button"),
            ) {
              Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Link Existing Model Node")
            }
          }
          OutlinedButton(
            onClick = { showCreateNewModelNode = !showCreateNewModelNode },
            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("agent_create_model_node_button"),
          ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Create & Connect Model Node")
          }
        }

        AnimatedVisibility(visible = showAddExistingModel && existingUnlinkedModelNodes.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            existingUnlinkedModelNodes.forEach { mNode ->
              OutlinedButton(
                onClick = {
                  val nextRole = if (modelConnections.isEmpty()) AiModelRole.PRIMARY else AiModelRole.FALLBACK
                  onAddTypedConnection(
                    mNode.id,
                    "ai_model",
                    agentNode.id,
                    "ai_model",
                    AiModelConnectionSettings(role = nextRole),
                  )
                  showAddExistingModel = false
                },
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("agent_pick_model_${mNode.id}"),
              ) {
                Text("Connect ${mNode.label} (${mNode.endpointOrExpression.ifBlank { "AI Model" }})")
              }
            }
          }
        }

        AnimatedVisibility(visible = showCreateNewModelNode) {
          val usable = remember(aiModels) { aiModels.filter { it.isUsableForInference }.ifEmpty { aiModels } }
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Select a Provider Model for the New Node:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            if (usable.isEmpty()) {
              OutlinedButton(
                onClick = {
                  val role = if (modelConnections.isEmpty()) AiModelRole.PRIMARY else AiModelRole.FALLBACK
                  onCreateConnectedResourceNode(agentNode.id, WorkflowNodeType.AI_MODEL, null, role, null)
                  showCreateNewModelNode = false
                },
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
              ) {
                Text("Create Blank AI Model Node & Connect")
              }
            } else {
              usable.forEach { cfg ->
                OutlinedButton(
                  onClick = {
                    val role = if (modelConnections.isEmpty()) AiModelRole.PRIMARY else AiModelRole.FALLBACK
                    onCreateConnectedResourceNode(agentNode.id, WorkflowNodeType.AI_MODEL, cfg, role, null)
                    showCreateNewModelNode = false
                  },
                  modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("agent_create_from_cfg_${cfg.id}"),
                ) {
                  Text("+ ${cfg.effectiveDisplayName} (${cfg.resolvedProviderName})")
                }
              }
            }
          }
        }

        N8nSettingToggleCard(
          title = "Fallback on Retryable Errors",
          description = "Switches to next enabled model on timeout, rate-limit, or 5xx errors.",
          checked = routingPolicy.fallbackEnabled,
          onCheckedChange = { onRoutingPolicyChange(routingPolicy.copy(fallbackEnabled = it)) },
          switchTestTag = "agent_fallback_switch",
        )
        N8nSettingToggleCard(
          title = "Auto-Select Best Model",
          description = "Prioritizes role/capability matches (Vision, JSON, Fast) over manual order.",
          checked = routingPolicy.autoSelectModel,
          onCheckedChange = { onRoutingPolicyChange(routingPolicy.copy(autoSelectModel = it)) },
          switchTestTag = "agent_autoselect_switch",
        )
        FieldLabelHeader(label = "Preferred Routing Role", required = false)
        LazyRow(
          modifier = Modifier.fillMaxWidth().clipToBounds().testTag("agent_main_preferred_role_row"),
          contentPadding = PaddingValues(horizontal = 2.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          item(key = "auto_role") {
            FilterChip(
              selected = routingPolicy.preferredRole == null,
              onClick = { onRoutingPolicyChange(routingPolicy.copy(preferredRole = null)) },
              label = { Text("Auto", maxLines = 1, overflow = TextOverflow.Ellipsis) },
              modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            )
          }
          items(AiModelRole.entries, key = { it.wireValue }) { role ->
            FilterChip(
              selected = routingPolicy.preferredRole == role,
              onClick = { onRoutingPolicyChange(routingPolicy.copy(preferredRole = role)) },
              label = { Text(role.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
              modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("agent_main_role_${role.wireValue}"),
            )
          }
        }
      }

      "tool" -> {
        if (toolConnections.isEmpty()) {
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            shape = MaterialTheme.shapes.small,
          ) {
            Text(
              text = "No Tool or MCP Server nodes linked to this agent yet. Attach a workflow tool or MCP server below.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.fillMaxWidth().padding(12.dp),
            )
          }
        } else {
          toolConnections.forEach { edge ->
            val srcNode = byId[edge.sourceId]
            val isMcp = srcNode?.type == WorkflowNodeType.MCP_TOOL || edge.parsedConnectionType() == WorkflowConnectionType.MCP_TOOL
            LwflowGlassCard(modifier = Modifier.fillMaxWidth().testTag("agent_tool_binding_${edge.id}")) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(
                      label = if (isMcp) "MCP" else "Tool",
                      tone = if (edge.enabled) PillTone.PRIMARY else PillTone.NEUTRAL,
                    )
                    Text(srcNode?.label ?: edge.sourceId, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                  Text(
                    text = "Scope: ${edge.settings.permissionScope} • ${if (edge.settings.requiresApproval) "Approval Required" else "Auto-allowed"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(checked = edge.enabled, onCheckedChange = { onToggleConnectionEnabled(edge.id) })
                IconButton(onClick = { onEditConnectionOverrides(edge) }, modifier = Modifier.size(48.dp)) {
                  Icon(Icons.Default.Tune, contentDescription = "Tool connection settings")
                }
                IconButton(onClick = { onRemoveConnection(edge.id) }, modifier = Modifier.size(48.dp)) {
                  Icon(Icons.Default.LinkOff, contentDescription = "Disconnect tool", tint = MaterialTheme.colorScheme.error)
                }
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = { showAddToolOrMcp = !showAddToolOrMcp },
            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 44.dp).testTag("agent_add_tool_button"),
          ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (showAddToolOrMcp) "Hide Sources" else "Attach Node / MCP", maxLines = 1)
          }

          OutlinedButton(
            onClick = { showPluginMentionPicker = true },
            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 44.dp).testTag("agent_mention_plugin_tool_button"),
          ) {
            Icon(Icons.Default.Extension, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("@ Plugin Tool", maxLines = 1)
          }
        }

        if (showPluginMentionPicker) {
          PluginMentionSelectorPopup(
            onDismiss = { showPluginMentionPicker = false },
            onSelectPlugin = { mention ->
              val candidate = existingUnlinkedToolNodes.firstOrNull {
                it.type == WorkflowNodeType.ACTION_APP &&
                  it.integrationId.equals(mention.pluginId, ignoreCase = true)
              }
              if (candidate != null) {
                onAddTypedConnection(
                  candidate.id,
                  "ai_tool",
                  agentNode.id,
                  "ai_tool",
                  AiModelConnectionSettings(requiresApproval = mention.requiresApproval),
                )
              } else {
                onCreateConnectedResourceNode(agentNode.id, WorkflowNodeType.ACTION_APP, null, AiModelRole.PRIMARY, null)
              }
              showPluginMentionPicker = false
            },
            installedPluginIds = connectedAccounts.map { it.providerKey }.toSet(),
            connectedAccounts = connectedAccounts,
          )
        }

        AnimatedVisibility(visible = showAddToolOrMcp) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            existingUnlinkedToolNodes.forEach { tNode ->
              OutlinedButton(
                onClick = {
                  val isMcp = tNode.type == WorkflowNodeType.MCP_TOOL
                  onAddTypedConnection(
                    tNode.id,
                    if (isMcp) "mcp_tool" else "ai_tool",
                    agentNode.id,
                    if (isMcp) "mcp_tool" else "ai_tool",
                    AiModelConnectionSettings(requiresApproval = true),
                  )
                  showAddToolOrMcp = false
                },
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
              ) {
                Text("Link ${tNode.label} (${tNode.type.label})")
              }
            }
            val connectedMcp = mcpServers.filter { it.parsedStatus() == McpServerStatus.CONNECTED }
            connectedMcp.forEach { srv ->
              val enabledCount =
                srv.parsedTools().count { selectedMcpToolIds.isEmpty() || "${srv.serverId}::${it.name}" in selectedMcpToolIds }
              OutlinedButton(
                onClick = {
                  onCreateConnectedResourceNode(agentNode.id, WorkflowNodeType.MCP_TOOL, null, AiModelRole.PRIMARY, srv)
                  showAddToolOrMcp = false
                },
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("agent_attach_mcp_${srv.serverId}"),
              ) {
                Text("+ Create MCP Node: ${srv.name} ($enabledCount tools ready)")
              }
            }
          }
        }
      }

      else -> {
        if (memoryConnections.isEmpty()) {
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            shape = MaterialTheme.shapes.small,
          ) {
            Text(
              text = "No Memory stores connected yet. Link an existing Memory node or create one below.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.fillMaxWidth().padding(12.dp),
            )
          }
        } else {
          memoryConnections.forEach { edge ->
            val memNode = byId[edge.sourceId]
            LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(memNode?.label ?: edge.sourceId, style = MaterialTheme.typography.titleSmall)
                  Text(
                    text = "Namespace: ${edge.settings.memoryNamespace} • Mode: ${edge.settings.memoryMode} • Limit: ${edge.settings.retrievalLimit}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(checked = edge.enabled, onCheckedChange = { onToggleConnectionEnabled(edge.id) })
                if (memNode != null) {
                  IconButton(onClick = { onOpenNode(memNode) }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.OpenInNew, contentDescription = "Open memory node")
                  }
                }
                IconButton(onClick = { onRemoveConnection(edge.id) }, modifier = Modifier.size(48.dp)) {
                  Icon(Icons.Default.DeleteOutline, contentDescription = "Disconnect memory", tint = MaterialTheme.colorScheme.error)
                }
              }
            }
          }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          existingUnlinkedMemoryNodes.forEach { memNode ->
            OutlinedButton(
              onClick = {
                onAddTypedConnection(memNode.id, "ai_memory", agentNode.id, "ai_memory", AiModelConnectionSettings())
              },
              modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
              Text("Link ${memNode.label}")
            }
          }
          OutlinedButton(
            onClick = { showCreateNewMemoryNode = !showCreateNewMemoryNode },
            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("agent_create_memory_node_button"),
          ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (showCreateNewMemoryNode) "Hide Memory Options" else "Create & Connect Memory Node")
          }
        }

        AnimatedVisibility(visible = showCreateNewMemoryNode) {
          OutlinedButton(
            onClick = {
              onCreateConnectedResourceNode(agentNode.id, WorkflowNodeType.MEMORY, null, AiModelRole.PRIMARY, null)
              showCreateNewMemoryNode = false
            },
            modifier =
              Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                .testTag("agent_create_memory_confirm_button"),
          ) {
            Text("Create Blank Memory Node & Connect")
          }
        }
      }
    }

    // One horizontal Create & Connect row (Model / Tool / Memory): equal-size buttons on
    // normal widths, horizontally scrollable when the inspector is too narrow for all three.
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
      val useEqualWeight = maxWidth >= 320.dp
      Row(
        modifier =
          if (useEqualWeight) Modifier.fillMaxWidth()
          else Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf(
          Triple("Model", "agent_create_connect_model") {
            selectedResourceTab = "model"
            showCreateNewModelNode = true
          },
          Triple("Tool", "agent_create_connect_tool") {
            selectedResourceTab = "tool"
            showAddToolOrMcp = true
          },
          Triple("Memory", "agent_create_connect_memory") {
            selectedResourceTab = "memory"
            showCreateNewMemoryNode = true
          },
        ).forEach { (label, tag, action) ->
          OutlinedButton(
            onClick = action,
            modifier =
              (if (useEqualWeight) Modifier.weight(1f) else Modifier.width(132.dp))
                .defaultMinSize(minHeight = 48.dp)
                .testTag(tag),
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
          ) {
            Text(
              text = "Create & Connect\n$label",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              textAlign = TextAlign.Center,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }

  // 4. Execution
  UniversalExpandableSectionCard(
    sectionNumber = 4,
    title = "Execution",
    subtitle = "Iterations, tool limits, JSON output & human approval gate",
    expanded = expMainExecution,
    onToggle = { expMainExecution = !expMainExecution },
    toggleTestTag = "agent_advanced_toggle",
  ) {
    N8nSettingToggleCard(
      title = "Structured JSON Output",
      description = "Instructs compatible models to emit strict JSON.",
      checked = routingPolicy.structuredOutput,
      onCheckedChange = { onRoutingPolicyChange(routingPolicy.copy(structuredOutput = it)) },
      switchTestTag = "agent_structured_output_switch",
    )
    N8nSettingToggleCard(
      title = "Require Human Approval Gate",
      description = "Pauses in WAITING_APPROVAL before side-effect tool execution.",
      checked = routingPolicy.requireApproval,
      onCheckedChange = { onRoutingPolicyChange(routingPolicy.copy(requireApproval = it)) },
      switchTestTag = "agent_require_approval_switch",
    )
    FieldLabelHeader(label = "Iteration & Tool Call Limits", required = false)
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedTextField(
        value = routingPolicy.maxIterations.toString(),
        onValueChange = { v ->
          onRoutingPolicyChange(routingPolicy.copy(maxIterations = v.filter(Char::isDigit).toIntOrNull()?.coerceIn(1, 30) ?: 5))
        },
        label = { Text("Max Iterations") },
        singleLine = true,
        modifier = Modifier.weight(1f),
      )
      OutlinedTextField(
        value = routingPolicy.maxToolCalls.toString(),
        onValueChange = { v ->
          onRoutingPolicyChange(routingPolicy.copy(maxToolCalls = v.filter(Char::isDigit).toIntOrNull()?.coerceIn(0, 50) ?: 8))
        },
        label = { Text("Max Tool Calls") },
        singleLine = true,
        modifier = Modifier.weight(1f),
      )
    }
    FieldLabelHeader(label = "Agent Execution Timeout (ms)", required = false)
    OutlinedTextField(
      value = routingPolicy.executionTimeoutMs.toString(),
      onValueChange = { v ->
        onRoutingPolicyChange(routingPolicy.copy(executionTimeoutMs = v.filter(Char::isDigit).toIntOrNull()?.coerceIn(1000, 300000) ?: 45000))
      },
      label = { Text("Timeout (ms)") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
  }

  // ======================== B. SUB AI AGENTS CONFIGURATION ========================
  Text(
    text = "Sub AI Agents Configuration",
    style = MaterialTheme.typography.titleSmall,
    fontWeight = FontWeight.Bold,
    color = MaterialTheme.colorScheme.primary,
  )

  val activeSubAgent =
    subAgents.firstOrNull { it.id == selectedSubAgentId } ?: subAgents.firstOrNull()

  fun updateSubAgent(id: String, transform: (SubAgentConfig) -> SubAgentConfig) {
    onSubAgentsChange(subAgents.map { if (it.id == id) transform(it) else it })
  }

  // Sub-Agent 1. Agent Management
  UniversalExpandableSectionCard(
    sectionNumber = 1,
    title = "Agent Management",
    subtitle = "Add, enable, reorder & manage specialized Sub AI Agents (${subAgents.size})",
    expanded = expSubMgmt,
    onToggle = { expSubMgmt = !expSubMgmt },
    badgeText = "${subAgents.size}",
  ) {
    OutlinedButton(
      onClick = {
        val nextNum = subAgents.size + 1
        val created =
          SubAgentConfig(
            id = "sub_${UUID.randomUUID().toString().replace("-", "").take(8)}",
            name = "Specialist Agent $nextNum",
            role = "Domain Specialist",
            enabled = true,
            priority = subAgents.size,
            aiModelConfigId = aiModels.firstOrNull()?.id.orEmpty(),
          )
        onSubAgentsChange(subAgents + created)
        selectedSubAgentId = created.id
        expSubInstructions = true
      },
      modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("sub_agent_add_button"),
    ) {
      Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
      Spacer(Modifier.width(6.dp))
      Text("Add Sub AI Agent")
    }

    if (subAgents.isEmpty()) {
      Text(
        text = "No Sub AI Agents attached yet. Tap 'Add Sub AI Agent' to delegate subtasks to specialized sub-agents.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    } else {
      subAgents.forEachIndexed { idx, sub ->
        val isSelected = activeSubAgent?.id == sub.id
        LwflowGlassCard(
          onClick = { selectedSubAgentId = sub.id },
          highlightBorder = isSelected,
          modifier = Modifier.fillMaxWidth().testTag("sub_agent_card_${sub.id}"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusPill(label = "#${idx + 1}", tone = if (isSelected) PillTone.PRIMARY else PillTone.NEUTRAL)
                Text(sub.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
              Text(
                text = "${sub.role} • ${if (sub.enabled) "Active" else "Disabled"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = sub.enabled,
              onCheckedChange = { en -> updateSubAgent(sub.id) { it.copy(enabled = en) } },
            )
            IconButton(
              onClick = {
                if (idx > 0) {
                  val mutable = subAgents.toMutableList()
                  val moved = mutable.removeAt(idx)
                  mutable.add(idx - 1, moved)
                  onSubAgentsChange(mutable.mapIndexed { i, item -> item.copy(priority = i) })
                }
              },
              enabled = idx > 0,
              modifier = Modifier.size(48.dp),
            ) {
              Icon(Icons.Default.ArrowUpward, contentDescription = "Move sub-agent up")
            }
            IconButton(
              onClick = {
                val remaining = subAgents.filterNot { it.id == sub.id }.mapIndexed { i, item -> item.copy(priority = i) }
                onSubAgentsChange(remaining)
                if (selectedSubAgentId == sub.id) selectedSubAgentId = remaining.firstOrNull()?.id
              },
              modifier = Modifier.size(48.dp),
            ) {
              Icon(Icons.Default.DeleteOutline, contentDescription = "Delete sub-agent", tint = MaterialTheme.colorScheme.error)
            }
          }
        }
      }
    }
  }

  if (activeSubAgent != null) {
    // Sub-Agent 2. Agent Instructions
    UniversalExpandableSectionCard(
      sectionNumber = 2,
      title = "Agent Instructions",
      subtitle = "Sub-agent '${activeSubAgent.name}' prompts, role & delegation",
      expanded = expSubInstructions,
      onToggle = { expSubInstructions = !expSubInstructions },
      errorCount = if (activeSubAgent.name.isBlank()) 1 else 0,
    ) {
      FieldLabelHeader(label = "Sub-Agent Name", required = true)
      OutlinedTextField(
        value = activeSubAgent.name,
        onValueChange = { next -> updateSubAgent(activeSubAgent.id) { it.copy(name = next) } },
        label = { Text("Sub-Agent Name *") },
        singleLine = true,
        isError = activeSubAgent.name.isBlank(),
        supportingText =
          if (activeSubAgent.name.isBlank()) {
            { Text("Sub-Agent Name is required.", color = MaterialTheme.colorScheme.error) }
          } else {
            null
          },
        modifier = Modifier.fillMaxWidth().testTag("sub_agent_name_input"),
      )
      FieldLabelHeader(label = "Agent Description", required = false)
      OutlinedTextField(
        value = activeSubAgent.description,
        onValueChange = { next -> updateSubAgent(activeSubAgent.id) { it.copy(description = next) } },
        label = { Text("Agent Description") },
        placeholder = { Text("Summarize what subtasks this specialized agent handles") },
        minLines = 2,
        maxLines = 4,
        trailingIcon = {
          AiPromptEnhanceIconButton(
            fieldKey = "sub_${activeSubAgent.id}_description",
            fieldLabel = "Sub-Agent Description",
            loadingAiField = loadingAiField,
            onClick = {
              onTriggerCustomAiEnhance("agentDescription", activeSubAgent.description) { enhanced ->
                updateSubAgent(activeSubAgent.id) { it.copy(description = enhanced) }
              }
            },
          )
        },
        modifier = Modifier.fillMaxWidth().testTag("sub_agent_description_input"),
      )
      FieldLabelHeader(label = "Sub-Agent Role", required = false)
      OutlinedTextField(
        value = activeSubAgent.role,
        onValueChange = { next -> updateSubAgent(activeSubAgent.id) { it.copy(role = next) } },
        label = { Text("Role / Specialization") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      FieldLabelHeader(label = "Delegation Trigger / Condition", required = false)
      OutlinedTextField(
        value = activeSubAgent.delegationCondition,
        onValueChange = { next -> updateSubAgent(activeSubAgent.id) { it.copy(delegationCondition = next) } },
        label = { Text("When Main Agent Should Delegate") },
        placeholder = { Text("Delegate billing or invoice lookup questions") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      FieldLabelHeader(label = "Sub-Agent System Prompt", required = false)
      OutlinedTextField(
        value = activeSubAgent.systemPrompt,
        onValueChange = { next -> updateSubAgent(activeSubAgent.id) { it.copy(systemPrompt = next) } },
        label = { Text("Sub-Agent System Prompt") },
        minLines = 2,
        maxLines = 5,
        trailingIcon = {
          AiPromptEnhanceIconButton(
            fieldKey = "sub_${activeSubAgent.id}_systemPrompt",
            fieldLabel = "Sub-Agent System Prompt",
            loadingAiField = loadingAiField,
            onClick = {
              onTriggerCustomAiEnhance("systemPrompt", activeSubAgent.systemPrompt) { enhanced ->
                updateSubAgent(activeSubAgent.id) { it.copy(systemPrompt = enhanced) }
              }
            },
          )
        },
        modifier = Modifier.fillMaxWidth(),
      )
      FieldLabelHeader(label = "Sub-Agent Task Instruction", required = false)
      OutlinedTextField(
        value = activeSubAgent.taskInstruction,
        onValueChange = { next -> updateSubAgent(activeSubAgent.id) { it.copy(taskInstruction = next) } },
        label = { Text("Task Instruction") },
        minLines = 2,
        maxLines = 5,
        trailingIcon = {
          AiPromptEnhanceIconButton(
            fieldKey = "sub_${activeSubAgent.id}_taskInstruction",
            fieldLabel = "Sub-Agent Task Instruction",
            loadingAiField = loadingAiField,
            onClick = {
              onTriggerCustomAiEnhance("prompt", activeSubAgent.taskInstruction) { enhanced ->
                updateSubAgent(activeSubAgent.id) { it.copy(taskInstruction = enhanced) }
              }
            },
          )
        },
        modifier = Modifier.fillMaxWidth(),
      )
    }

    // Sub-Agent 3, 4, 5. Model Connection, Tool & Memory (Single Horizontal Layout Selector Row)
    var selectedSubResourceTab by remember(activeSubAgent.id) { mutableStateOf("model") }
    var expSubResources by remember(activeSubAgent.id) { mutableStateOf(false) }

    UniversalExpandableSectionCard(
      sectionNumber = 3,
      title = "Model, Tool & Memory",
      subtitle = "Model connection, permitted tools & memory scope for '${activeSubAgent.name}'",
      expanded = expSubResources,
      onToggle = { expSubResources = !expSubResources },
      toggleTestTag = "sub_agent_section_toggle_resources",
    ) {
      FieldLabelHeader(label = "Sub-Agent Resource", required = false)
      val subResourceOptions =
        listOf(
          Triple("model", "Model Connection", Icons.Default.AutoAwesome),
          Triple("tool", "Tool", Icons.Default.Build),
          Triple("memory", "Memory", Icons.Default.Storage),
        )

      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val useEqualWeight = maxWidth >= 270.dp
        val rowModifier =
          if (useEqualWeight) {
            Modifier.fillMaxWidth()
          } else {
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
          }

        Row(
          modifier = rowModifier,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          subResourceOptions.forEach { (tabKey, label, icon) ->
            val selected = selectedSubResourceTab == tabKey
            val cardModifier =
              (if (useEqualWeight) Modifier.weight(1f) else Modifier.width(106.dp))
                .height(66.dp)
                .testTag("sub_agent_selector_$tabKey")

            Surface(
              onClick = { selectedSubResourceTab = tabKey },
              shape = RoundedCornerShape(14.dp),
              color =
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              border =
                BorderStroke(
                  width = if (selected) 1.5.dp else 1.dp,
                  color =
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant,
                ),
              modifier = cardModifier,
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
              ) {
                Icon(
                  imageVector = icon,
                  contentDescription = "$label configuration",
                  tint =
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  color =
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }

      Spacer(Modifier.height(4.dp))

      when (selectedSubResourceTab) {
        "model" -> {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FieldLabelHeader(label = "Sub-Agent Model", required = false)
            LazyRow(
              modifier = Modifier.fillMaxWidth().clipToBounds().testTag("sub_agent_model_row"),
              contentPadding = PaddingValues(horizontal = 2.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              item(key = "inherit_main") {
                FilterChip(
                  selected = activeSubAgent.aiModelConfigId.isBlank(),
                  onClick = { updateSubAgent(activeSubAgent.id) { it.copy(aiModelConfigId = "") } },
                  label = { Text("Inherit Main", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("sub_agent_model_inherit"),
                )
              }
              items(aiModels, key = { it.id }) { cfg ->
                FilterChip(
                  selected = activeSubAgent.aiModelConfigId == cfg.id,
                  onClick = { updateSubAgent(activeSubAgent.id) { it.copy(aiModelConfigId = cfg.id) } },
                  label = {
                    Text(
                      text = "${cfg.effectiveDisplayName} (${cfg.resolvedProviderName})",
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  },
                  modifier = Modifier.widthIn(max = 260.dp).defaultMinSize(minHeight = 48.dp).testTag("sub_agent_model_${cfg.id}"),
                )
              }
            }
            if (aiModels.isEmpty()) {
              Text(
                text = "Inherits Main Agent's connected model (no standalone models in vault yet).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            FieldLabelHeader(label = "Preferred Role", required = false)
            LazyRow(
              modifier = Modifier.fillMaxWidth().clipToBounds().testTag("sub_agent_preferred_role_row"),
              contentPadding = PaddingValues(horizontal = 2.dp),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              items(AiModelRole.entries, key = { it.wireValue }) { role ->
                FilterChip(
                  selected = activeSubAgent.modelRole == role,
                  onClick = { updateSubAgent(activeSubAgent.id) { it.copy(modelRole = role) } },
                  label = { Text(role.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("sub_agent_role_${role.wireValue}"),
                )
              }
            }
            FieldLabelHeader(label = "Sampling Overrides", required = false)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedTextField(
                value = activeSubAgent.temperature?.toString().orEmpty(),
                onValueChange = { raw ->
                  updateSubAgent(activeSubAgent.id) { it.copy(temperature = raw.toFloatOrNull()?.coerceIn(0f, 2f)) }
                },
                label = { Text("Temperature") },
                placeholder = { Text("0.2") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
              OutlinedTextField(
                value = activeSubAgent.maxTokens?.toString().orEmpty(),
                onValueChange = { raw ->
                  updateSubAgent(activeSubAgent.id) { it.copy(maxTokens = raw.filter(Char::isDigit).toIntOrNull()) }
                },
                label = { Text("Max Tokens") },
                placeholder = { Text("1024") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }

        "tool" -> {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (mcpServers.isEmpty()) {
              Text(
                text = "No MCP Servers registered yet. Connect MCP servers to assign scoped tool access.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              FieldLabelHeader(label = "Allowed MCP Servers", required = false)
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                mcpServers.forEach { srv ->
                  val checked = srv.serverId in activeSubAgent.allowedMcpServerIds
                  FilterChip(
                    selected = checked,
                    onClick = {
                      val nextIds =
                        if (checked) activeSubAgent.allowedMcpServerIds - srv.serverId
                        else activeSubAgent.allowedMcpServerIds + srv.serverId
                      updateSubAgent(activeSubAgent.id) { it.copy(allowedMcpServerIds = nextIds) }
                    },
                    label = { Text(srv.name) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                  )
                }
              }
            }
          }
        }

        else -> {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FieldLabelHeader(label = "Memory Scope", required = false)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf("shared" to "Shared with Main Agent", "isolated" to "Isolated Namespace").forEach { (key, lbl) ->
                FilterChip(
                  selected = activeSubAgent.memoryScope == key,
                  onClick = { updateSubAgent(activeSubAgent.id) { it.copy(memoryScope = key) } },
                  label = { Text(lbl) },
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                )
              }
            }
            FieldLabelHeader(label = "Namespace", required = false)
            OutlinedTextField(
              value = activeSubAgent.memoryNamespace,
              onValueChange = { v -> updateSubAgent(activeSubAgent.id) { it.copy(memoryNamespace = v) } },
              label = { Text("Namespace") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            FieldLabelHeader(label = "Retrieval Limit", required = false)
            OutlinedTextField(
              value = activeSubAgent.retrievalLimit.toString(),
              onValueChange = { v ->
                updateSubAgent(activeSubAgent.id) { it.copy(retrievalLimit = v.filter(Char::isDigit).toIntOrNull()?.coerceIn(1, 200) ?: 10) }
              },
              label = { Text("Retrieval Limit") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }
      }
    }

    // Sub-Agent 6. Execution
    UniversalExpandableSectionCard(
      sectionNumber = 6,
      title = "Execution",
      subtitle = "Iteration limits, timeout & output format for '${activeSubAgent.name}'",
      expanded = expSubExecution,
      onToggle = { expSubExecution = !expSubExecution },
      toggleTestTag = "sub_agent_section_toggle_6",
    ) {
      FieldLabelHeader(label = "Sub-Agent Limits", required = false)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = activeSubAgent.maxIterations.toString(),
          onValueChange = { v ->
            updateSubAgent(activeSubAgent.id) { it.copy(maxIterations = v.filter(Char::isDigit).toIntOrNull()?.coerceIn(1, 20) ?: 4) }
          },
          label = { Text("Max Iterations") },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = activeSubAgent.timeoutMs.toString(),
          onValueChange = { v ->
            updateSubAgent(activeSubAgent.id) { it.copy(timeoutMs = v.filter(Char::isDigit).toIntOrNull()?.coerceIn(1000, 120000) ?: 30000) }
          },
          label = { Text("Timeout (ms)") },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
      }
      FieldLabelHeader(label = "Output Format", required = false)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("text" to "Plain Text", "json_object" to "Structured JSON").forEach { (fmt, lbl) ->
          FilterChip(
            selected = activeSubAgent.outputFormat == fmt,
            onClick = { updateSubAgent(activeSubAgent.id) { it.copy(outputFormat = fmt) } },
            label = { Text(lbl) },
            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
          )
        }
      }
      FieldLabelHeader(label = "On Sub-Agent Failure", required = false)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("continue" to "Continue Main Agent", "retry" to "Retry Sub-Agent", "fail" to "Abort Agent").forEach { (fb, lbl) ->
          FilterChip(
            selected = activeSubAgent.fallbackBehavior == fb,
            onClick = { updateSubAgent(activeSubAgent.id) { it.copy(fallbackBehavior = fb) } },
            label = { Text(lbl) },
            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
          )
        }
      }
    }
  }

  // ======================== C. ADDITIONAL OPTIONS ========================
  val addErrors = listOfNotNull(errorsByKey["modelOverride"], errorsByKey["payloadTemplate"], errorsByKey["outputMapping"], errorsByKey["inputMapping"], errorsByKey["notes"]).size
  UniversalExpandableSectionCard(
    sectionNumber = 1,
    title = "Additional Options",
    subtitle = if (expAdditional) "Fallback model reference, context JSON, mappings & notes" else "Optional mappings, context JSON & notes (collapsed)",
    expanded = expAdditional,
    onToggle = { expAdditional = !expAdditional },
    errorCount = addErrors,
    toggleTestTag = "inspector_additional_options_toggle",
  ) {
    RenderAgentField("modelOverride")
    RenderAgentField("payloadTemplate")
    RenderAgentField("outputMapping")
    RenderAgentField("inputMapping")
    RenderAgentField("notes")
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ModelParametersEditorBlock(
  title: String,
  support: ModelParameterSupport,
  params: AiModelParameters,
  onChange: (AiModelParameters) -> Unit,
) {
  var stopSequencesInput by remember(params.stopSequences) {
    mutableStateOf(params.stopSequences.joinToString(", "))
  }

  Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
  if (support.temperature) {
    FieldLabelHeader(label = "Temperature (0.0 - 2.0)", required = false)
    OutlinedTextField(
      value = params.temperature?.toString() ?: "",
      onValueChange = { onChange(params.copy(temperature = it.toFloatOrNull()?.coerceIn(0f, 2f))) },
      label = { Text("Temperature") },
      placeholder = { Text("0.3") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
  }
  if (support.maxTokens) {
    FieldLabelHeader(label = "Max Tokens", required = false)
    OutlinedTextField(
      value = params.maxTokens?.toString() ?: "",
      onValueChange = { onChange(params.copy(maxTokens = it.filter(Char::isDigit).toIntOrNull())) },
      label = { Text("Max Tokens") },
      placeholder = { Text("1400") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
  }
  if (support.topP) {
    FieldLabelHeader(label = "Top P (0.0 - 1.0)", required = false)
    OutlinedTextField(
      value = params.topP?.toString() ?: "",
      onValueChange = { onChange(params.copy(topP = it.toFloatOrNull()?.coerceIn(0f, 1f))) },
      label = { Text("Top P") },
      placeholder = { Text("1.0") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
  }
  if (support.topK) {
    FieldLabelHeader(label = "Top K", required = false)
    OutlinedTextField(
      value = params.topK?.toString() ?: "",
      onValueChange = { onChange(params.copy(topK = it.filter(Char::isDigit).toIntOrNull())) },
      label = { Text("Top K") },
      placeholder = { Text("40") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
  }
  if (support.frequencyPenalty) {
    FieldLabelHeader(label = "Frequency Penalty (-2.0 - 2.0)", required = false)
    OutlinedTextField(
      value = params.frequencyPenalty?.toString() ?: "",
      onValueChange = { onChange(params.copy(frequencyPenalty = it.toFloatOrNull()?.coerceIn(-2f, 2f))) },
      label = { Text("Frequency Penalty") },
      placeholder = { Text("0.0") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
  }
  if (support.presencePenalty) {
    FieldLabelHeader(label = "Presence Penalty (-2.0 - 2.0)", required = false)
    OutlinedTextField(
      value = params.presencePenalty?.toString() ?: "",
      onValueChange = { onChange(params.copy(presencePenalty = it.toFloatOrNull()?.coerceIn(-2f, 2f))) },
      label = { Text("Presence Penalty") },
      placeholder = { Text("0.0") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
  }
  if (support.repetitionPenalty) {
    FieldLabelHeader(label = "Repetition Penalty (0.0 - 2.0)", required = false)
    OutlinedTextField(
      value = params.repetitionPenalty?.toString() ?: "",
      onValueChange = { onChange(params.copy(repetitionPenalty = it.toFloatOrNull()?.coerceIn(0f, 2f))) },
      label = { Text("Repetition Penalty") },
      placeholder = { Text("1.0") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
  }
  if (support.stopSequences) {
    FieldLabelHeader(label = "Stop Sequences (comma-separated)", required = false)
    OutlinedTextField(
      value = stopSequencesInput,
      onValueChange = { raw ->
        stopSequencesInput = raw
        val list = raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(8)
        onChange(params.copy(stopSequences = list))
      },
      label = { Text("Stop Sequences") },
      placeholder = { Text("END, ###") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
  }
  if (support.seed) {
    FieldLabelHeader(label = "Deterministic Seed", required = false)
    OutlinedTextField(
      value = params.seed?.toString() ?: "",
      onValueChange = { onChange(params.copy(seed = it.filter(Char::isDigit).toIntOrNull())) },
      label = { Text("Seed") },
      placeholder = { Text("42") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
  }
  if (support.streaming) {
    N8nSettingToggleCard(
      title = "Streaming Output",
      description = "Stream incremental response chunks when supported by the provider.",
      checked = params.streaming ?: false,
      onCheckedChange = { onChange(params.copy(streaming = it)) },
      switchTestTag = "model_param_streaming_switch",
    )
  }
  if (support.jsonMode) {
    N8nSettingToggleCard(
      title = "JSON Response Mode",
      description = "Instructs compatible models to emit valid JSON output.",
      checked = params.jsonMode == true,
      onCheckedChange = { onChange(params.copy(jsonMode = it)) },
      switchTestTag = "model_param_json_mode_switch",
    )
  }
}

@Composable
fun ConnectionOverridesDialog(
  connection: WorkflowConnection,
  sourceNode: WorkflowNode?,
  targetNode: WorkflowNode?,
  support: ModelParameterSupport = ModelParameterSupport(),
  onDismiss: () -> Unit,
  onSave: (WorkflowConnection) -> Unit,
) {
  var enabled by remember(connection.id) { mutableStateOf(connection.enabled) }
  var role by remember(connection.id) { mutableStateOf(connection.settings.role) }
  var timeoutText by remember(connection.id) { mutableStateOf(connection.settings.timeoutMs?.toString().orEmpty()) }
  var requiresApproval by remember(connection.id) { mutableStateOf(connection.settings.requiresApproval) }
  var permissionScope by remember(connection.id) { mutableStateOf(connection.settings.permissionScope) }
  var params by remember(connection.id) { mutableStateOf(connection.settings.parameterOverrides ?: AiModelParameters()) }

  val isModelEdge = connection.parsedConnectionType() == WorkflowConnectionType.AI_MODEL

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text("${sourceNode?.label ?: connection.sourceId} -> ${targetNode?.label ?: connection.targetId}")
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Connection Enabled", style = MaterialTheme.typography.titleSmall)
          Switch(checked = enabled, onCheckedChange = { enabled = it })
        }

        if (isModelEdge) {
          Text("Model Role", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
          LazyRow(
            modifier = Modifier.fillMaxWidth().clipToBounds(),
            contentPadding = PaddingValues(horizontal = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            items(AiModelRole.entries) { r ->
              FilterChip(
                selected = role == r,
                onClick = { role = r },
                label = { Text(r.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
              )
            }
          }
          ModelParametersEditorBlock(
            title = "Per-Connection Parameter Overrides (does not mutate shared node)",
            support = support,
            params = params,
            onChange = { params = it },
          )
        } else {
          OutlinedTextField(
            value = permissionScope,
            onValueChange = { permissionScope = it },
            label = { Text("Permission Scope (e.g. workspace_default, read_only, denied)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Require Human Approval", style = MaterialTheme.typography.bodySmall)
            Switch(checked = requiresApproval, onCheckedChange = { requiresApproval = it })
          }
        }

        OutlinedTextField(
          value = timeoutText,
          onValueChange = { timeoutText = it.filter(Char::isDigit) },
          label = { Text("Connection Timeout Override (ms)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val hasAnyOverride =
            params.temperature != null ||
              params.maxTokens != null ||
              params.topP != null ||
              params.topK != null ||
              params.frequencyPenalty != null ||
              params.presencePenalty != null ||
              params.repetitionPenalty != null ||
              params.stopSequences.isNotEmpty() ||
              params.seed != null ||
              params.streaming != null ||
              params.jsonMode != null
          onSave(
            connection.copy(
              enabled = enabled,
              settings =
                connection.settings.copy(
                  role = role,
                  timeoutMs = timeoutText.toIntOrNull()?.coerceIn(1000, 300000),
                  requiresApproval = requiresApproval,
                  permissionScope = permissionScope.trim().ifBlank { "workspace_default" },
                  parameterOverrides = if (isModelEdge && hasAnyOverride) params else null,
                ),
            )
          )
          onDismiss()
        },
        modifier = Modifier.testTag("edge_overrides_save_button"),
      ) {
        Text("Save Edge")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
