package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.ai.AiCatalogModel
import com.example.data.remote.ai.AiProviderRegistry
import com.example.data.remote.ai.SaveModelOutcome
import com.example.domain.model.AiAuthScheme
import com.example.domain.model.AiCapability
import com.example.domain.model.AiConnectionMode
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiProtocol
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.PillTone
import com.example.ui.components.PrimaryGradientButton
import com.example.ui.components.StatusPill
import com.example.ui.components.isDarkSurfaceTheme
import com.example.ui.theme.NeonCyan
import com.example.ui.viewmodel.DirectApiConnectionUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Popular free Hugging Face text-generation models that can be imported with one tap.
 * All IDs below are non-gated public models verifiable via the Hugging Face Inference API.
 */
private data class HfModelPreset(
  val displayName: String,
  val modelId: String,
  val size: String,
) {
  val baseUrl: String = "https://router.huggingface.co/v1"
}

private val popularHfModels =
  listOf(
    HfModelPreset("Qwen3 0.6B", "Qwen/Qwen3-0.6B", "0.6B"),
    HfModelPreset("Qwen3 4B Instruct", "Qwen/Qwen3-4B-Instruct-2507", "4B"),
    HfModelPreset("Qwen3 8B", "Qwen/Qwen3-8B", "8B"),
    HfModelPreset("Qwen2.5 7B Instruct", "Qwen/Qwen2.5-7B-Instruct", "7B"),
    HfModelPreset("DeepSeek V3.2", "deepseek-ai/DeepSeek-V3.2", "671B"),
    HfModelPreset("GPT-OSS 20B", "openai/gpt-oss-20b", "20B"),
    HfModelPreset("OPT 125M", "facebook/opt-125m", "125M"),
    HfModelPreset("GPT-2", "openai-community/gpt2", "1.5B"),
  )

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiModelsScreen(
  models: List<AiModelConfig>,
  directApiState: DirectApiConnectionUiState,
  testingModelId: String?,
  testingMode: AiConnectionMode?,
  onConnectAndFetchModels: (
    rawApiKey: String,
    rawBaseUrl: String,
    formatOverride: AiProtocol?,
    authOverride: AiAuthScheme?,
    customHeaders: Map<String, String>,
  ) -> Unit,
  onRefreshModels: () -> Unit,
  onSelectAvailableModel: (AiCatalogModel) -> Unit,
  onClearDirectConnection: () -> Unit,
  onSaveAndTest: (
    editingModelId: String?,
    mode: AiConnectionMode,
    modelName: String,
    rawApiKey: String,
    rawBaseUrl: String,
    providerId: String,
    apiFormat: AiProtocol?,
    customHeaders: Map<String, String>,
    customProviderName: String,
    authScheme: AiAuthScheme?,
    capabilities: Set<AiCapability>?,
    onCompleted: (SaveModelOutcome) -> Unit,
  ) -> Unit,
  onTestModel: (modelId: String) -> Unit,
  onSetDefaultModel: (modelId: String) -> Unit,
  onSetModelActive: (modelId: String, active: Boolean) -> Unit,
  onDisconnectModel: (modelId: String) -> Unit,
  onDeleteModel: (modelId: String) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  var apiKeyInput by rememberSaveable { mutableStateOf("") }
  var keyVisible by rememberSaveable { mutableStateOf(false) }
  var showEndpointSettings by rememberSaveable { mutableStateOf(false) }
  var baseUrlInput by rememberSaveable { mutableStateOf("") }
  var selectedFormatOverride by rememberSaveable { mutableStateOf<AiProtocol?>(null) }
  var selectedAuthOverride by rememberSaveable { mutableStateOf<AiAuthScheme?>(null) }
  val customHeaders = remember { mutableStateListOf<HeaderDraft>() }
  var manualModelIdInput by rememberSaveable { mutableStateOf("") }
  var selectedHfPresetId by rememberSaveable { mutableStateOf("") }
  var localFormError by remember { mutableStateOf<String?>(null) }

  val selectedHfPreset = remember(selectedHfPresetId) { popularHfModels.firstOrNull { it.modelId == selectedHfPresetId } }

  var modelSearchQuery by rememberSaveable { mutableStateOf("") }
  var editingModel by remember { mutableStateOf<AiModelConfig?>(null) }
  var deleteTarget by remember { mutableStateOf<AiModelConfig?>(null) }

  val totalConnectedCount = remember(models) { models.count { it.isVerifiedConnected } }
  val isBusy =
    directApiState.isFetching ||
      directApiState.selectingModelId != null ||
      testingModelId != null ||
      testingMode != null

  val filteredAvailableModels =
    remember(directApiState.availableModels, modelSearchQuery) {
      val query = modelSearchQuery.trim()
      if (query.isEmpty()) directApiState.availableModels
      else {
        directApiState.availableModels.filter { m ->
          m.displayName.contains(query, ignoreCase = true) ||
            m.id.contains(query, ignoreCase = true)
        }
      }
    }

  val canRefresh =
    !isBusy &&
      (directApiState.resolvedBaseUrl.isNotBlank() ||
        directApiState.savedKeyHint != null ||
        apiKeyInput.isNotBlank())

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        title = {
          Column {
            Text("AI Models", fontWeight = FontWeight.Bold)
            Text(
              text = "Connect your API key to fetch available models.",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("ai_models_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          StatusPill(
            label = "$totalConnectedCount connected",
            tone = if (totalConnectedCount > 0) PillTone.SUCCESS else PillTone.NEUTRAL,
            modifier = Modifier.padding(end = 12.dp).testTag("ai_models_total_connected"),
          )
        },
      )
    },
  ) { innerPadding ->
    Box(
      modifier =
        Modifier.fillMaxSize()
          .padding(innerPadding)
          .consumeWindowInsets(innerPadding)
          .imePadding(),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.widthIn(max = 900.dp).fillMaxSize().testTag("ai_models_lazy_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // 1. Direct AI API Connection Card
        item {
          LwflowGlassCard(
            highlightBorder = true,
            modifier = Modifier.fillMaxWidth().testTag("ai_direct_connection_card"),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Default.Key,
                    contentDescription = null,
                    tint = if (isDarkSurfaceTheme()) NeonCyan else MaterialTheme.colorScheme.primary,
                  )
                  Column {
                    Text(
                      text = "Direct AI API Connection",
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = "Enter an API key to auto-detect the endpoint and load verified models.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }

              // Popular Hugging Face model presets — one tap fills Model ID + Base URL
              Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = "Popular free Hugging Face models",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  popularHfModels.forEach { preset ->
                    val isSelected = selectedHfPresetId == preset.modelId
                    Surface(
                      shape = RoundedCornerShape(10.dp),
                      color = if (isSelected) NeonCyan.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
                      border = BorderStroke(
                        1.dp,
                        if (isSelected) NeonCyan else MaterialTheme.colorScheme.outlineVariant,
                      ),
                      modifier =
                        Modifier
                          .defaultMinSize(minHeight = 40.dp)
                          .clip(RoundedCornerShape(10.dp))
                          .clickable {
                            selectedHfPresetId = preset.modelId
                            manualModelIdInput = preset.modelId
                            baseUrlInput = preset.baseUrl
                            localFormError = null
                          }
                          .testTag("ai_hf_preset_${preset.modelId}"),
                    ) {
                      Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                      ) {
                        Text(
                          text = preset.displayName,
                          style = MaterialTheme.typography.labelSmall,
                          fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                          color = if (isSelected) NeonCyan else MaterialTheme.colorScheme.onSurface,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                          text = preset.size,
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          maxLines = 1,
                        )
                      }
                    }
                  }
                }
                if (selectedHfPreset != null) {
                  Text(
                    text = "Selected: ${selectedHfPreset?.modelId} — paste an hf_ key, then tap Verify & Save Model ID or Connect & Fetch Models.",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan,
                    modifier = Modifier.fillMaxWidth(),
                  )
                }
              }

              OutlinedTextField(
                value = apiKeyInput,
                onValueChange = {
                  apiKeyInput = it
                  localFormError = null
                },
                label = {
                  Text(
                    if (!directApiState.savedKeyHint.isNullOrBlank())
                      "API Key (Saved: ${directApiState.savedKeyHint})"
                    else "API Key"
                  )
                },
                placeholder = { Text("Paste your API key") },
                singleLine = true,
                visualTransformation = if (keyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                  IconButton(
                    onClick = { keyVisible = !keyVisible },
                    modifier = Modifier.testTag("ai_direct_key_visibility_toggle"),
                  ) {
                    Icon(
                      imageVector = if (keyVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                      contentDescription = if (keyVisible) "Hide API Key" else "Show API Key",
                    )
                  }
                },
                modifier = Modifier.fillMaxWidth().testTag("ai_direct_key_input"),
              )

              if (directApiState.resolvedBaseUrl.isNotBlank()) {
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  val resolvedLabel = directApiState.apiLabel.ifBlank { "Connected API" }
                  StatusPill(
                    label = resolvedLabel,
                    tone = PillTone.VIOLET,
                    modifier = Modifier.testTag("ai_direct_resolved_label"),
                  )
                  if (!directApiState.resolvedProtocol.displayLabel.equals(resolvedLabel, ignoreCase = true)) {
                    StatusPill(
                      label = directApiState.resolvedProtocol.displayLabel,
                      tone = PillTone.NEUTRAL,
                    )
                  }
                  directApiState.lastFetchedLatencyMs?.let { latency ->
                    StatusPill(label = formatLatencyHuman(latency), tone = PillTone.PRIMARY)
                  }
                }
                Text(
                  text = directApiState.resolvedBaseUrl,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showEndpointSettings = !showEndpointSettings }
                    .padding(vertical = 6.dp)
                    .testTag("ai_direct_advanced_toggle"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Endpoint Settings & Custom Headers (Optional)",
                  style = MaterialTheme.typography.labelLarge,
                  color = if (isDarkSurfaceTheme()) NeonCyan else MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.SemiBold,
                )
                Icon(
                  imageVector = if (showEndpointSettings) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                  contentDescription = if (showEndpointSettings) "Collapse settings" else "Expand settings",
                  tint = if (isDarkSurfaceTheme()) NeonCyan else MaterialTheme.colorScheme.primary,
                )
              }

              AnimatedVisibility(visible = showEndpointSettings) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  OutlinedTextField(
                    value = baseUrlInput,
                    onValueChange = {
                      baseUrlInput = it
                      localFormError = null
                    },
                    label = { Text("Base URL (Optional for non-standard keys)") },
                    placeholder = { Text("https://api.example.com/v1 or http://localhost:11434") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth().testTag("ai_direct_url_input"),
                  )

                  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                      text = "API Format",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.SemiBold,
                    )
                    FlowRow(
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                      verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      FilterChip(
                        selected = selectedFormatOverride == null,
                        onClick = {
                          selectedFormatOverride = null
                          selectedAuthOverride = null
                          localFormError = null
                        },
                        label = { Text("Auto-Detect") },
                        modifier = Modifier.testTag("ai_direct_format_auto"),
                      )
                      val formats = AiProtocol.manualFormats() + AiProtocol.GOOGLE_GEMINI
                      formats.forEach { format ->
                        FilterChip(
                          selected = selectedFormatOverride == format,
                          onClick = {
                            selectedFormatOverride = format
                            selectedAuthOverride = AiProtocol.defaultAuthSchemeFor(format)
                            localFormError = null
                          },
                          label = { Text(format.displayLabel) },
                          modifier = Modifier.testTag("ai_direct_format_${format.wireValue}"),
                        )
                      }
                    }
                  }

                  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                      text = "Authentication Scheme",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.SemiBold,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      item {
                        FilterChip(
                          selected = selectedAuthOverride == null,
                          onClick = {
                            selectedAuthOverride = null
                            localFormError = null
                          },
                          label = { Text("Auto") },
                          modifier = Modifier.testTag("ai_direct_auth_auto"),
                        )
                      }
                      items(AiAuthScheme.manualSchemes()) { scheme ->
                        FilterChip(
                          selected = selectedAuthOverride == scheme,
                          onClick = {
                            selectedAuthOverride = scheme
                            localFormError = null
                          },
                          label = { Text(scheme.displayLabel) },
                          modifier = Modifier.testTag("ai_direct_auth_${scheme.wireValue}"),
                        )
                      }
                    }
                  }

                  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = "Custom Headers (Optional)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                      )
                      TextButton(
                        onClick = { customHeaders.add(HeaderDraft()) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ai_direct_add_header_button"),
                      ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Header")
                      }
                    }
                    customHeaders.forEachIndexed { index, draft ->
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        OutlinedTextField(
                          value = draft.key,
                          onValueChange = {
                            draft.key = it
                            localFormError = null
                          },
                          label = { Text("Header") },
                          singleLine = true,
                          modifier = Modifier.weight(1f).testTag("ai_direct_header_key_$index"),
                        )
                        OutlinedTextField(
                          value = draft.value,
                          onValueChange = {
                            draft.value = it
                            localFormError = null
                          },
                          label = { Text("Value") },
                          singleLine = true,
                          modifier = Modifier.weight(1f).testTag("ai_direct_header_value_$index"),
                        )
                        IconButton(
                          onClick = { customHeaders.removeAt(index) },
                          modifier = Modifier.testTag("ai_direct_remove_header_$index"),
                        ) {
                          Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Remove header",
                            tint = MaterialTheme.colorScheme.error,
                          )
                        }
                      }
                    }
                  }

                  // Optional explicit Model ID verification for custom endpoints without /models listing
                  OutlinedTextField(
                    value = manualModelIdInput,
                    onValueChange = {
                      manualModelIdInput = it
                      selectedHfPresetId = ""
                      localFormError = null
                    },
                    label = { Text("Direct Model ID (Optional — for endpoints without model listing)") },
                    placeholder = { Text("Enter exact Model ID to verify directly") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("ai_direct_manual_model_input"),
                  )
                  if (manualModelIdInput.isNotBlank()) {
                    OutlinedButton(
                      onClick = {
                        localFormError = null
                        val headersMap = buildHeadersMap(customHeaders)
                        val detectedCaps = AiProviderRegistry.detectModelCapabilities(null, manualModelIdInput)
                        onSaveAndTest(
                          null,
                          AiConnectionMode.CUSTOM,
                          manualModelIdInput,
                          apiKeyInput,
                          baseUrlInput,
                          "",
                          selectedFormatOverride ?: AiProtocol.OPENAI_COMPATIBLE,
                          headersMap,
                          "",
                          selectedAuthOverride,
                          detectedCaps,
                        ) { outcome ->
                          val err = outcome.validationError ?: outcome.testResult?.takeIf { !it.ok }?.errorMessage
                          if (err != null) {
                            localFormError = err
                          } else {
                            localFormError = null
                            manualModelIdInput = ""
                          }
                        }
                      },
                      enabled = !isBusy,
                      modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("ai_direct_manual_save_test_button"),
                    ) {
                      Text("Verify & Save Model ID")
                    }
                  }
                }
              }

              val displayedError = localFormError ?: directApiState.errorMessage
              displayedError?.let { err ->
                ValidationErrorBanner(message = err, tag = "ai_direct_connection_error")
              }

              PrimaryGradientButton(
                onClick = {
                  localFormError = null
                  val headersMap = buildHeadersMap(customHeaders)
                  onConnectAndFetchModels(
                    apiKeyInput,
                    baseUrlInput,
                    selectedFormatOverride,
                    selectedAuthOverride,
                    headersMap,
                  )
                },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth().testTag("ai_direct_connect_fetch_button"),
              ) {
                if (directApiState.isFetching) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = Color.White,
                  )
                  Spacer(Modifier.width(8.dp))
                  Text("Connecting & Fetching Models...", fontWeight = FontWeight.Bold)
                } else {
                  Icon(Icons.Default.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(8.dp))
                  Text("Connect & Fetch Models", fontWeight = FontWeight.Bold)
                }
              }

              if (canRefresh || !directApiState.savedKeyHint.isNullOrBlank()) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  if (canRefresh) {
                    OutlinedButton(
                      onClick = {
                        localFormError = null
                        if (directApiState.resolvedBaseUrl.isNotBlank() || !directApiState.savedKeyHint.isNullOrBlank()) {
                          onRefreshModels()
                        } else {
                          onConnectAndFetchModels(
                            apiKeyInput,
                            baseUrlInput,
                            selectedFormatOverride,
                            selectedAuthOverride,
                            buildHeadersMap(customHeaders),
                          )
                        }
                      },
                      enabled = !isBusy,
                      modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("ai_direct_refresh_button"),
                    ) {
                      Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(6.dp))
                      Text("Refresh Models")
                    }
                  }
                  if (!directApiState.savedKeyHint.isNullOrBlank()) {
                    OutlinedButton(
                      onClick = {
                        apiKeyInput = ""
                        localFormError = null
                        onClearDirectConnection()
                      },
                      enabled = !isBusy,
                      colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                      modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ai_direct_clear_key_button"),
                    ) {
                      Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("Clear Key")
                    }
                  }
                }
              }
            }
          }
        }

        // 2. Complete Dynamically Fetched Available Models List
        if (directApiState.availableModels.isNotEmpty()) {
          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Available Models",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              StatusPill(
                label =
                  if (directApiState.isPartialResult) "${directApiState.availableModels.size} partial"
                  else "${directApiState.availableModels.size} available",
                tone = if (directApiState.isPartialResult) PillTone.WARNING else PillTone.PRIMARY,
                modifier = Modifier.testTag("ai_available_models_count"),
              )
            }
          }

          if (directApiState.availableModels.size > 6) {
            item {
              OutlinedTextField(
                value = modelSearchQuery,
                onValueChange = { modelSearchQuery = it },
                label = { Text("Search available models by Name or ID") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                  if (modelSearchQuery.isNotEmpty()) {
                    IconButton(onClick = { modelSearchQuery = "" }) {
                      Icon(Icons.Default.Close, contentDescription = "Clear search")
                    }
                  }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("ai_available_models_search"),
              )
            }
          }

          if (filteredAvailableModels.isEmpty()) {
            item {
              EmptyStateCard(
                icon = Icons.Default.Search,
                title = "No matching models",
                message = "No models returned by the API match \"$modelSearchQuery\".",
              )
            }
          } else {
            items(filteredAvailableModels, key = { "avail_${it.id}" }) { catalogModel ->
              val savedMatch =
                models.firstOrNull { saved ->
                  saved.modelName.equals(catalogModel.id, ignoreCase = true) &&
                    saved.baseUrl.trimEnd('/').equals(directApiState.resolvedBaseUrl.trimEnd('/'), ignoreCase = true)
                }
              val isCurrentlySelecting = directApiState.selectingModelId == catalogModel.id

              AvailableApiModelCard(
                model = catalogModel,
                savedConfig = savedMatch,
                isSelectingThis = isCurrentlySelecting,
                isBusy = isBusy,
                onSelectModel = { onSelectAvailableModel(catalogModel) },
              )
            }
          }
        }

        // 3. Connected & Selected Models List
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Selected & Connected Models",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            StatusPill(
              label = "${models.size} saved",
              tone = if (totalConnectedCount > 0) PillTone.SUCCESS else PillTone.NEUTRAL,
              modifier = Modifier.testTag("ai_saved_models_count"),
            )
          }
        }

        if (models.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Default.NetworkCheck,
              title = "No AI models selected yet",
              message = "Enter your API key above, tap Connect & Fetch Models, and select any verified model for AI Chat and AI Workflows.",
            )
          }
        } else {
          items(models, key = { it.id }) { item ->
            SavedModelItemCard(
              item = item,
              isTestingThis = testingModelId == item.id,
              isBusy = isBusy,
              onTest = { onTestModel(item.id) },
              onEdit = { editingModel = item },
              onSetDefault = { onSetDefaultModel(item.id) },
              onToggleActive = { onSetModelActive(item.id, !item.isActive) },
              onDisconnect = { onDisconnectModel(item.id) },
              onDelete = { deleteTarget = item },
            )
          }
        }
      }
    }
  }

  editingModel?.let { target ->
    EditModelSheet(
      editingConfig = target,
      isBusy = isBusy,
      isTesting = testingModelId == target.id || testingMode != null,
      onDismiss = { editingModel = null },
      onSaveAndTest = { editId, customLabel, modelName, rawApiKey, rawBaseUrl, apiFormat, chosenAuth, chosenCaps, headersMap, onCompleted ->
        onSaveAndTest(
          editId,
          AiConnectionMode.CUSTOM,
          modelName,
          rawApiKey,
          rawBaseUrl,
          "",
          apiFormat,
          headersMap,
          customLabel,
          chosenAuth,
          chosenCaps,
          onCompleted,
        )
      },
    )
  }

  deleteTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      title = { Text("Delete ${target.effectiveDisplayName}?") },
      text = {
        Text(
          "This removes '${target.modelName}' and permanently deletes its encrypted API key from Android Keystore."
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            onDeleteModel(target.id)
            deleteTarget = null
          },
          modifier = Modifier.testTag("ai_model_delete_confirm_button"),
        ) {
          Text("Delete", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteTarget = null }) {
          Text("Cancel")
        }
      },
    )
  }
}

private fun buildHeadersMap(drafts: List<HeaderDraft>): Map<String, String> =
  buildMap {
    drafts.forEach { item ->
      if (item.key.isNotBlank() || item.value.isNotBlank()) {
        put(item.key, item.value)
      }
    }
  }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AvailableApiModelCard(
  model: AiCatalogModel,
  savedConfig: AiModelConfig?,
  isSelectingThis: Boolean,
  isBusy: Boolean,
  onSelectModel: () -> Unit,
) {
  val isSelectedDefault = savedConfig?.isDefault == true && savedConfig.isUsableForInference
  val isAlreadyConnected = savedConfig?.isVerifiedConnected == true

  LwflowGlassCard(
    highlightBorder = isSelectedDefault,
    modifier = Modifier.fillMaxWidth().testTag("ai_available_model_${model.id}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Text(
            text = model.displayName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("ai_available_model_name_${model.id}"),
          )
          Text(
            text = "Model ID: ${model.id}",
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            color = if (isDarkSurfaceTheme()) NeonCyan else MaterialTheme.colorScheme.primary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("ai_available_model_id_${model.id}"),
          )
        }

        if (isSelectedDefault) {
          StatusPill(label = "Selected", tone = PillTone.SUCCESS)
        } else if (isAlreadyConnected) {
          StatusPill(label = "Verified", tone = PillTone.PRIMARY)
        }
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        model.capabilities.forEach { cap ->
          StatusPill(label = cap.label, tone = capabilityTone(cap))
        }
        if (model.ownedBy.isNotBlank()) {
          StatusPill(label = model.ownedBy, tone = PillTone.NEUTRAL)
        }
      }

      Button(
        onClick = onSelectModel,
        enabled = !isBusy && !isSelectedDefault,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        modifier =
          Modifier.fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag("ai_available_select_${model.id}"),
      ) {
        if (isSelectingThis) {
          CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary,
          )
          Spacer(Modifier.width(8.dp))
          Text("Testing & Connecting...")
        } else if (isSelectedDefault) {
          Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Active Selected Model")
        } else {
          Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Select & Verify Model")
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SavedModelItemCard(
  item: AiModelConfig,
  isTestingThis: Boolean,
  isBusy: Boolean,
  onTest: () -> Unit,
  onEdit: () -> Unit,
  onSetDefault: () -> Unit,
  onToggleActive: () -> Unit,
  onDisconnect: () -> Unit,
  onDelete: () -> Unit,
) {
  val statusTone = statusPillTone(item.status)
  val titleName = item.effectiveDisplayName

  LwflowGlassCard(
    highlightBorder = item.isDefault && item.isUsableForInference,
    modifier = Modifier.fillMaxWidth().testTag("ai_model_card_${item.id}"),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
      ) {
        ModelBadgeIcon(sizeDp = 40)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = titleName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "Model ID: ${item.modelName}",
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            color = if (isDarkSurfaceTheme()) NeonCyan else MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            if (item.resolvedProviderName.isNotBlank()) {
              StatusPill(label = item.resolvedProviderName, tone = PillTone.VIOLET)
            }
            if (!item.resolvedProtocol.displayLabel.equals(item.resolvedProviderName, ignoreCase = true)) {
              StatusPill(label = item.resolvedProtocol.displayLabel, tone = PillTone.NEUTRAL)
            }
            StatusPill(label = item.status.label, tone = statusTone)
            item.capabilities.forEach { cap ->
              StatusPill(label = cap.label, tone = capabilityTone(cap))
            }
            if (item.isVerifiedConnected) {
              StatusPill(
                label = if (item.isActive) "Active" else "Inactive",
                tone = if (item.isActive) PillTone.PRIMARY else PillTone.NEUTRAL,
              )
            }
            if (item.isDefault) {
              StatusPill(label = "Default", tone = PillTone.SUCCESS)
            }
          }
        }
      }

      val metaParts =
        buildList {
          if (item.baseUrl.isNotBlank()) add(item.baseUrl)
          if (item.maskedKeyHint.isNotBlank()) add("Key ${item.maskedKeyHint}")
          if (item.authScheme != AiProtocol.defaultAuthSchemeFor(item.resolvedProtocol)) {
            add("Auth: ${item.authScheme.displayLabel}")
          }
          if (item.customHeaders.isNotEmpty()) add("${item.customHeaders.size} custom header(s)")
        }
      if (metaParts.isNotEmpty()) {
        Text(
          text = metaParts.joinToString(" • "),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      if (item.lastResponseTimeMs != null || item.lastTestedEpochMs > 0L) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          item.lastResponseTimeMs?.let { latency ->
            Text(
              text = formatLatencyHuman(latency),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = if (isDarkSurfaceTheme()) NeonCyan else MaterialTheme.colorScheme.primary,
            )
          }
          if (item.lastTestedEpochMs > 0L) {
            Text(
              text = "Tested ${formatTestedTimestamp(item.lastTestedEpochMs)}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      if (!item.lastErrorMessage.isNullOrBlank()) {
        val displayError = remember(item.lastErrorMessage) { formatModelCardError(item.lastErrorMessage) }
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Icon(
              imageVector = Icons.Default.ErrorOutline,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(16.dp).padding(top = 1.dp),
            )
            Text(
              text = displayError,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      // Row 1: Primary action bar (Test / Retry + Edit)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val isFailed = item.status == com.example.domain.model.AiModelConnectionStatus.FAILED
        OutlinedButton(
          onClick = onTest,
          enabled = !isBusy,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("ai_model_test_${item.id}"),
        ) {
          if (isTestingThis) {
            CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(6.dp))
            Text("Testing...", maxLines = 1)
          } else {
            Icon(Icons.Default.NetworkCheck, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (isFailed) "Retry Test" else "Test Connection", maxLines = 1)
          }
        }

        OutlinedButton(
          onClick = onEdit,
          enabled = !isBusy,
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
          modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ai_model_edit_${item.id}"),
        ) {
          Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Edit", maxLines = 1)
        }
      }

      // Row 2: Secondary management actions
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        if (item.isVerifiedConnected && !item.isDefault) {
          OutlinedButton(
            onClick = onSetDefault,
            enabled = !isBusy,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ai_model_default_${item.id}"),
          ) {
            Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(5.dp))
            Text("Use Default", maxLines = 1)
          }
        }

        if (item.isVerifiedConnected) {
          OutlinedButton(
            onClick = onToggleActive,
            enabled = !isBusy,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ai_model_toggle_active_${item.id}"),
          ) {
            Icon(Icons.Default.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(5.dp))
            Text(if (item.isActive) "Deactivate" else "Activate", maxLines = 1)
          }
        }

        if (item.hasKey || item.isVerifiedConnected) {
          OutlinedButton(
            onClick = onDisconnect,
            enabled = !isBusy,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.secondary),
            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ai_model_disconnect_${item.id}"),
          ) {
            Icon(Icons.Default.LinkOff, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(5.dp))
            Text("Disconnect", maxLines = 1)
          }
        }

        OutlinedButton(
          onClick = onDelete,
          enabled = !isBusy,
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ai_model_delete_${item.id}"),
        ) {
          Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(Modifier.width(5.dp))
          Text("Delete", maxLines = 1)
        }
      }
    }
  }
}

private fun formatLatencyHuman(latencyMs: Long): String =
  if (latencyMs < 1000L) "${latencyMs} ms"
  else String.format(Locale.US, "%.1f s", latencyMs / 1000.0)

private fun formatModelCardError(rawError: String): String {
  val trimmed = rawError.trim()
  val lower = trimmed.lowercase()
  return when {
    lower == "timeout" || lower == "read timed out" || lower.contains("timed out waiting for") ->
      "Connection timed out waiting for the model to respond. Tap Retry Test to verify again."
    lower.contains("with no text candidates") ->
      "Model returned HTTP 200 without visible output (likely exhausted tokens reasoning). Tap Retry Test with thinking fallback."
    lower.contains("unable to resolve host") ->
      "Could not reach API host. Check your internet connection and Base URL."
    else -> trimmed
  }
}

private fun formatTestedTimestamp(epochMs: Long): String {
  if (epochMs <= 0L) return "Never"
  return runCatching {
    SimpleDateFormat("MMM d, HH:mm:ss", Locale.getDefault()).format(Date(epochMs))
  }.getOrDefault("Just now")
}
