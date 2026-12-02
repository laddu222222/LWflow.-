package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.ai.SaveModelOutcome
import com.example.domain.model.AiConnectionMode
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiModelConnectionStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.PillTone
import com.example.ui.components.PrimaryGradientButton
import com.example.ui.components.StatusPill
import com.example.ui.components.isDarkSurfaceTheme
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassPanelTranslucentDark
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class HfModelPreset(
  val displayName: String,
  val modelId: String,
  val size: String,
  val description: String,
) {
  val baseUrl: String = "https://api-inference.huggingface.co/models/$modelId"
}

/**
 * Popular free Hugging Face models you can import with one tap.
 * All are accessible via the Hugging Face Inference API with a free HF token.
 */
private val popularHfModels = listOf(
  HfModelPreset("Qwen3 0.6B", "Qwen/Qwen3-0.6B", "0.6B", "Fast, lightweight model for simple tasks"),
  HfModelPreset("Qwen2.5 1.5B Instruct", "Qwen/Qwen2.5-1.5B-Instruct", "1.5B", "Instruction-following, good for chat"),
  HfModelPreset("Qwen2.5 7B Instruct", "Qwen/Qwen2.5-7B-Instruct", "7B", "Balanced quality and speed"),
  HfModelPreset("Qwen2.5 32B Instruct", "Qwen/Qwen2.5-32B-Instruct", "32B", "High-quality reasoning and code"),
  HfModelPreset("Llama 3.1 8B Instruct", "meta-llama/Llama-3.1-8B-Instruct", "8B", "General purpose, strong performance"),
  HfModelPreset("Llama 3.1 70B Instruct", "meta-llama/Llama-3.1-70B-Instruct", "70B", "Large, highly capable model"),
  HfModelPreset("DeepSeek V3", "deepseek-ai/DeepSeek-V3", "671B", "Mixture-of-experts, strong coding & reasoning"),
  HfModelPreset("OPT 125M", "facebook/opt-125m", "125M", "Very lightweight, good for testing"),
  HfModelPreset("GPT-2", "openai-community/gpt2", "1.5B", "Legacy model, simple text generation"),
  HfModelPreset("Mistral 7B Instruct", "mistralai/Mistral-7B-Instruct-v0.3", "7B", "Efficient, capable instruction model"),
)

private val popularDirectModels = listOf(
  HfModelPreset("GPT-4o Mini (OpenAI)", "gpt-4o-mini", "-", "OpenAI's small, fast model"),
  HfModelPreset("GPT-4o (OpenAI)", "gpt-4o", "-", "OpenAI's flagship model"),
  HfModelPreset("Claude 3.5 Sonnet (Anthropic)", "claude-3-5-sonnet-latest", "-", "Anthropic's latest model"),
  HfModelPreset("Claude 3 Haiku (Anthropic)", "claude-3-haiku-20240307", "-", "Fast, affordable Anthropic model"),
  HfModelPreset("Gemini 2.5 Flash (Google)", "gemini-2.5-flash", "-", "Google's fast multimodal model"),
  HfModelPreset("Gemini 2.5 Pro (Google)", "gemini-2.5-pro", "-", "Google's most capable model"),
)

private data class ConnectionStatusDisplay(
  val status: AiModelConnectionStatus,
  val modelName: String,
  val responseTimeMs: Long?,
  val testedAtEpochMs: Long,
  val errorMessage: String?,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiModelsScreen(
  models: List<AiModelConfig>,
  testingModelId: String?,
  testingMode: AiConnectionMode?,
  onSaveAndTest: (
    editingModelId: String?,
    mode: AiConnectionMode,
    modelName: String,
    rawApiKey: String,
    rawBaseUrl: String,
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

  var activeTab by rememberSaveable { mutableStateOf(AiConnectionMode.CUSTOM) }

  // Preserved per-tab form drafts
  var customModelName by rememberSaveable { mutableStateOf("") }
  var customApiKey by rememberSaveable { mutableStateOf("") }
  var customBaseUrl by rememberSaveable { mutableStateOf("") }
  var customKeyVisible by rememberSaveable { mutableStateOf(false) }
  var customEditingId by rememberSaveable { mutableStateOf<String?>(null) }
  var customValidationError by remember { mutableStateOf<String?>(null) }
  var customHfPreset by rememberSaveable { mutableStateOf<HfModelPreset?>(null) }

  var directModelName by rememberSaveable { mutableStateOf("") }
  var directApiKey by rememberSaveable { mutableStateOf("") }
  var directKeyVisible by rememberSaveable { mutableStateOf(false) }
  var directEditingId by rememberSaveable { mutableStateOf<String?>(null) }
  var directValidationError by remember { mutableStateOf<String?>(null) }

  var customLastOutcome by remember { mutableStateOf<SaveModelOutcome?>(null) }
  var directLastOutcome by remember { mutableStateOf<SaveModelOutcome?>(null) }
  var deleteTarget by remember { mutableStateOf<AiModelConfig?>(null) }

  val totalConnectedCount = remember(models) { models.count { it.isVerifiedConnected } }
  val tabModels = remember(models, activeTab) { models.filter { it.mode == activeTab } }
  val tabConnectedCount = remember(tabModels) { tabModels.count { it.isVerifiedConnected } }
  val isBusy = testingModelId != null || testingMode != null

  val editingTarget =
    remember(models, activeTab, customEditingId, directEditingId) {
      val targetId = if (activeTab == AiConnectionMode.CUSTOM) customEditingId else directEditingId
      targetId?.let { id -> models.firstOrNull { it.id == id && it.mode == activeTab } }
    }

  val statusDisplay =
    remember(activeTab, testingMode, models, tabModels, customLastOutcome, directLastOutcome) {
      if (testingMode == activeTab) {
        val pendingName =
          if (activeTab == AiConnectionMode.CUSTOM) customModelName.ifBlank { "Custom Model" }
          else directModelName.ifBlank { "Direct API Model" }
        ConnectionStatusDisplay(
          status = AiModelConnectionStatus.TESTING,
          modelName = pendingName,
          responseTimeMs = null,
          testedAtEpochMs = System.currentTimeMillis(),
          errorMessage = null,
        )
      } else {
        val outcome = if (activeTab == AiConnectionMode.CUSTOM) customLastOutcome else directLastOutcome
        val latestFromList = tabModels.maxByOrNull { it.lastTestedEpochMs }?.takeIf { it.lastTestedEpochMs > 0L }
        val outcomeConfig = outcome?.savedConfig
        when {
          outcome?.validationError != null ->
            ConnectionStatusDisplay(
              status = AiModelConnectionStatus.FAILED,
              modelName =
                if (activeTab == AiConnectionMode.CUSTOM) customModelName.ifBlank { "Unsaved Model" }
                else directModelName.ifBlank { "Unsaved Model" },
              responseTimeMs = null,
              testedAtEpochMs = System.currentTimeMillis(),
              errorMessage = outcome.validationError,
            )
          outcomeConfig != null && (latestFromList == null || outcomeConfig.lastTestedEpochMs >= latestFromList.lastTestedEpochMs) -> {
            val currentInList = models.firstOrNull { it.id == outcomeConfig.id } ?: outcomeConfig
            ConnectionStatusDisplay(
              status = currentInList.status,
              modelName = currentInList.modelName,
              responseTimeMs = currentInList.lastResponseTimeMs,
              testedAtEpochMs = currentInList.lastTestedEpochMs,
              errorMessage = currentInList.lastErrorMessage,
            )
          }
          latestFromList != null ->
            ConnectionStatusDisplay(
              status = latestFromList.status,
              modelName = latestFromList.modelName,
              responseTimeMs = latestFromList.lastResponseTimeMs,
              testedAtEpochMs = latestFromList.lastTestedEpochMs,
              errorMessage = latestFromList.lastErrorMessage,
            )
          else ->
            ConnectionStatusDisplay(
              status = AiModelConnectionStatus.NOT_TESTED,
              modelName = "No connection tested yet",
              responseTimeMs = null,
              testedAtEpochMs = 0L,
              errorMessage = null,
            )
        }
      }
    }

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
              text = "Manage your AI model connections.",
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
        modifier = Modifier.widthIn(max = 880.dp).fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Two-tab segmented switcher: Custom | Direct API
        item {
          TwoTabModeSelector(
            activeTab = activeTab,
            onSelectTab = { activeTab = it },
          )
        }

        // Configuration Form Card (strictly 3 fields for Custom, 2 fields for Direct API)
        item {
          LwflowGlassCard(
            highlightBorder = true,
            modifier = Modifier.fillMaxWidth().testTag("ai_models_config_card"),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text =
                    if (editingTarget != null) "Edit ${activeTab.label} Model"
                    else if (activeTab == AiConnectionMode.CUSTOM) "Custom Model Connection"
                    else "Direct API Connection",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                if (editingTarget != null) {
                  TextButton(
                    onClick = {
                      if (activeTab == AiConnectionMode.CUSTOM) {
                        customEditingId = null
                        customModelName = ""
                        customApiKey = ""
                        customBaseUrl = ""
                        customValidationError = null
                      } else {
                        directEditingId = null
                        directModelName = ""
                        directApiKey = ""
                        directValidationError = null
                      }
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                  ) {
                    Text("Cancel Edit")
                  }
                }
              }

              if (activeTab == AiConnectionMode.CUSTOM) {
                // Popular Hugging Face model presets — tap one to auto-fill Model Name and Base URL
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
                      val isSelected = customHfPreset?.modelId == preset.modelId
                      Box(
                        modifier =
                          Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                              if (isSelected) NeonViolet.copy(alpha = 0.2f) else Color.Transparent
                            )
                            .border(
                              if (isSelected) BorderStroke(1.dp, NeonViolet) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                              RoundedCornerShape(10.dp),
                            )
                            .clickable {
                              customHfPreset = preset
                              customModelName = preset.modelId
                              customBaseUrl = preset.baseUrl
                              customValidationError = null
                            },
                      ) {
                        Column(
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                          horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                          Text(
                            text = preset.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) NeonViolet else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                          Text(
                            text = preset.size,
                            style = MaterialTheme.typography.labelSmall.copy(
                              fontSize = 10.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                          )
                        }
                      }
                    }
                  }
                  if (customHfPreset != null) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                      )
                      Spacer(Modifier.width(6.dp))
                      Text(
                        text = "Selected: ${customHfPreset?.description} • Base URL: ${customHfPreset?.baseUrl}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                }

                OutlinedTextField(
                  value = customModelName,
                  onValueChange = {
                    customModelName = it
                    customValidationError = null
                    if (it.isNotBlank()) customHfPreset = null
                  },
                  label = { Text("Model Name") },
                  placeholder = { Text("e.g. gpt-4o-mini or llama-3.3-70b") },
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth().testTag("ai_custom_model_input"),
                )

                OutlinedTextField(
                  value = customApiKey,
                  onValueChange = {
                    customApiKey = it
                    customValidationError = null
                  },
                  label = {
                    Text(
                      if (editingTarget != null && editingTarget.hasKey)
                        "API Key (${editingTarget.maskedKeyHint} — enter to replace)"
                      else "API Key"
                    )
                  },
                  singleLine = true,
                  visualTransformation =
                    if (customKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                  trailingIcon = {
                    IconButton(
                      onClick = { customKeyVisible = !customKeyVisible },
                      modifier = Modifier.testTag("ai_custom_key_visibility_toggle"),
                    ) {
                      Icon(
                        imageVector = if (customKeyVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (customKeyVisible) "Hide API Key" else "Show API Key",
                      )
                    }
                  },
                  modifier = Modifier.fillMaxWidth().testTag("ai_custom_key_input"),
                )

                OutlinedTextField(
                  value = customBaseUrl,
                  onValueChange = {
                    customBaseUrl = it
                    customValidationError = null
                  },
                  label = { Text("Base URL") },
                  placeholder = { Text("https://api.example.com/v1") },
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                  modifier = Modifier.fillMaxWidth().testTag("ai_custom_url_input"),
                )

                customValidationError?.let { err ->
                  ValidationErrorBanner(message = err, tag = "ai_custom_validation_error")
                }

                PrimaryGradientButton(
                  onClick = {
                    onSaveAndTest(
                      customEditingId,
                      AiConnectionMode.CUSTOM,
                      customModelName,
                      customApiKey,
                      customBaseUrl,
                    ) { outcome ->
                      customLastOutcome = outcome
                      if (outcome.validationError != null) {
                        customValidationError = outcome.validationError
                      } else {
                        customValidationError = null
                        customApiKey = ""
                        if (outcome.testResult?.ok == true) {
                          customEditingId = null
                          customModelName = ""
                          customBaseUrl = ""
                        }
                      }
                    }
                  },
                  enabled = !isBusy,
                  modifier = Modifier.fillMaxWidth().testTag("ai_custom_save_test_button"),
                ) {
                  SaveAndTestButtonLabel(isTesting = testingMode == AiConnectionMode.CUSTOM)
                }
              } else {
                OutlinedTextField(
                  value = directModelName,
                  onValueChange = {
                    directModelName = it
                    directValidationError = null
                  },
                  label = { Text("Model Name") },
                  placeholder = { Text("e.g. gpt-4o-mini, claude-3-5-sonnet-latest, gemini-2.5-flash") },
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth().testTag("ai_direct_model_input"),
                )

                OutlinedTextField(
                  value = directApiKey,
                  onValueChange = {
                    directApiKey = it
                    directValidationError = null
                  },
                  label = {
                    Text(
                      if (editingTarget != null && editingTarget.hasKey)
                        "API Key (${editingTarget.maskedKeyHint} — enter to replace)"
                      else "API Key"
                    )
                  },
                  singleLine = true,
                  visualTransformation =
                    if (directKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                  trailingIcon = {
                    IconButton(
                      onClick = { directKeyVisible = !directKeyVisible },
                      modifier = Modifier.testTag("ai_direct_key_visibility_toggle"),
                    ) {
                      Icon(
                        imageVector = if (directKeyVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (directKeyVisible) "Hide API Key" else "Show API Key",
                      )
                    }
                  },
                  modifier = Modifier.fillMaxWidth().testTag("ai_direct_key_input"),
                )

                directValidationError?.let { err ->
                  ValidationErrorBanner(message = err, tag = "ai_direct_validation_error")
                }

                PrimaryGradientButton(
                  onClick = {
                    onSaveAndTest(
                      directEditingId,
                      AiConnectionMode.DIRECT_API,
                      directModelName,
                      directApiKey,
                      "",
                    ) { outcome ->
                      directLastOutcome = outcome
                      if (outcome.validationError != null) {
                        directValidationError = outcome.validationError
                      } else {
                        directValidationError = null
                        directApiKey = ""
                        if (outcome.testResult?.ok == true) {
                          directEditingId = null
                          directModelName = ""
                        }
                      }
                    }
                  },
                  enabled = !isBusy,
                  modifier = Modifier.fillMaxWidth().testTag("ai_direct_save_test_button"),
                ) {
                  SaveAndTestButtonLabel(isTesting = testingMode == AiConnectionMode.DIRECT_API)
                }
              }
            }
          }
        }

        // Connection Status Section
        item {
          ConnectionStatusSectionCard(status = statusDisplay)
        }

        // Tab-filtered Saved & Connected Models Header
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text =
                if (activeTab == AiConnectionMode.CUSTOM) "Custom Models"
                else "Direct API Models",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            StatusPill(
              label = "$tabConnectedCount connected",
              tone = if (tabConnectedCount > 0) PillTone.PRIMARY else PillTone.NEUTRAL,
              modifier = Modifier.testTag("ai_tab_connected_count"),
            )
          }
        }

        if (tabModels.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Default.NetworkCheck,
              title = "No ${activeTab.label} models saved",
              message =
                if (activeTab == AiConnectionMode.CUSTOM)
                  "Enter a Model Name, API Key, and HTTPS Base URL above, then tap Save & Test."
                else
                  "Enter a supported Model Name and API Key above, then tap Save & Test.",
            )
          }
        } else {
          items(tabModels, key = { it.id }) { item ->
            SavedModelItemCard(
              item = item,
              isTestingThis = testingModelId == item.id,
              isBusy = isBusy,
              onTest = { onTestModel(item.id) },
              onEdit = {
                if (item.mode == AiConnectionMode.CUSTOM) {
                  customEditingId = item.id
                  customModelName = item.modelName
                  customBaseUrl = item.baseUrl
                  customApiKey = ""
                  customValidationError = null
                } else {
                  directEditingId = item.id
                  directModelName = item.modelName
                  directApiKey = ""
                  directValidationError = null
                }
              },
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

  deleteTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      title = { Text("Delete ${target.modelName}?") },
      text = {
        Text(
          "This removes the saved ${target.mode.label} configuration and permanently deletes its encrypted API key from Android Keystore."
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            if (customEditingId == target.id) {
              customEditingId = null
              customApiKey = ""
            }
            if (directEditingId == target.id) {
              directEditingId = null
              directApiKey = ""
            }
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

@Composable
private fun TwoTabModeSelector(
  activeTab: AiConnectionMode,
  onSelectTab: (AiConnectionMode) -> Unit,
) {
  val isDark = isDarkSurfaceTheme()
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = if (isDark) GlassPanelTranslucentDark else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
    border = BorderStroke(1.dp, if (isDark) GlassBorderSubtle else MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(6.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      AiConnectionMode.entries.forEach { tab ->
        val selected = activeTab == tab
        val tabTag = if (tab == AiConnectionMode.CUSTOM) "ai_tab_custom" else "ai_tab_direct_api"
        val bgModifier =
          if (selected) {
            Modifier.background(
              Brush.horizontalGradient(listOf(NeonViolet, ElectricBlue)),
              RoundedCornerShape(14.dp),
            )
          } else {
            Modifier.background(Color.Transparent, RoundedCornerShape(14.dp))
          }
        Box(
          modifier =
            Modifier.weight(1f)
              .defaultMinSize(minHeight = 48.dp)
              .clip(RoundedCornerShape(14.dp))
              .then(bgModifier)
              .clickable { onSelectTab(tab) }
              .testTag(tabTag),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = tab.label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun SaveAndTestButtonLabel(isTesting: Boolean) {
  if (isTesting) {
    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
    Spacer(Modifier.width(8.dp))
    Text("Testing Connection...", fontWeight = FontWeight.Bold)
  } else {
    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
    Spacer(Modifier.width(8.dp))
    Text("Save & Test", fontWeight = FontWeight.Bold)
  }
}

@Composable
private fun ValidationErrorBanner(message: String, tag: String) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
    modifier = Modifier.fillMaxWidth().testTag(tag),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Default.ErrorOutline,
        contentDescription = "Validation error",
        tint = MaterialTheme.colorScheme.error,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = message,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onErrorContainer,
      )
    }
  }
}

@Composable
private fun ConnectionStatusSectionCard(status: ConnectionStatusDisplay) {
  val tone =
    when (status.status) {
      AiModelConnectionStatus.CONNECTED -> PillTone.SUCCESS
      AiModelConnectionStatus.FAILED -> PillTone.ERROR
      AiModelConnectionStatus.TESTING -> PillTone.PRIMARY
      AiModelConnectionStatus.DISCONNECTED -> PillTone.WARNING
      AiModelConnectionStatus.NOT_TESTED -> PillTone.NEUTRAL
    }
  LwflowGlassCard(
    highlightBorder = status.status == AiModelConnectionStatus.CONNECTED,
    modifier = Modifier.fillMaxWidth().testTag("ai_connection_status_card"),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Connection Status", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        StatusPill(label = status.status.label, tone = tone)
      }
      Text(
        text = status.modelName,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
        color = if (isDarkSurfaceTheme()) NeonCyan else MaterialTheme.colorScheme.primary,
      )
      if (status.responseTimeMs != null || status.testedAtEpochMs > 0L) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          status.responseTimeMs?.let { latency ->
            Text(
              text = "Response: ${latency}ms",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (status.testedAtEpochMs > 0L) {
            Text(
              text = "Last tested: ${formatTestedTimestamp(status.testedAtEpochMs)}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
      if (!status.errorMessage.isNullOrBlank()) {
        Text(
          text = status.errorMessage,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
        )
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
  val statusTone =
    when (item.status) {
      AiModelConnectionStatus.CONNECTED -> PillTone.SUCCESS
      AiModelConnectionStatus.FAILED -> PillTone.ERROR
      AiModelConnectionStatus.DISCONNECTED -> PillTone.WARNING
      AiModelConnectionStatus.TESTING -> PillTone.PRIMARY
      AiModelConnectionStatus.NOT_TESTED -> PillTone.NEUTRAL
    }

  LwflowGlassCard(
    highlightBorder = item.isDefault && item.isUsableForInference,
    modifier = Modifier.fillMaxWidth().testTag("ai_model_card_${item.id}"),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = item.modelName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            StatusPill(label = item.mode.label, tone = PillTone.VIOLET)
            StatusPill(label = item.status.label, tone = statusTone)
            StatusPill(
              label = if (item.isActive) "Active" else "Inactive",
              tone = if (item.isActive) PillTone.PRIMARY else PillTone.NEUTRAL,
            )
            if (item.isDefault) {
              StatusPill(label = "Default", tone = PillTone.SUCCESS)
            }
          }
        }
      }

      val metaParts =
        buildList {
          if (item.resolvedProviderName.isNotBlank()) add(item.resolvedProviderName)
          if (item.mode == AiConnectionMode.CUSTOM && item.baseUrl.isNotBlank()) add(item.baseUrl)
          if (item.maskedKeyHint.isNotBlank()) add("Key ${item.maskedKeyHint}")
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
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          item.lastResponseTimeMs?.let { latency ->
            Text(
              text = "${latency}ms",
              style = MaterialTheme.typography.labelSmall,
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
        Text(
          text = item.lastErrorMessage,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
        )
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onTest,
          enabled = !isBusy,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ai_model_test_${item.id}"),
        ) {
          if (isTestingThis) {
            CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(6.dp))
            Text("Testing...")
          } else {
            Icon(Icons.Default.NetworkCheck, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Test Model")
          }
        }

        OutlinedButton(
          onClick = onEdit,
          enabled = !isBusy,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ai_model_edit_${item.id}"),
        ) {
          Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Edit")
        }

        if (item.isVerifiedConnected && !item.isDefault) {
          OutlinedButton(
            onClick = onSetDefault,
            enabled = !isBusy,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ai_model_default_${item.id}"),
          ) {
            Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Set Default")
          }
        }

        if (item.isVerifiedConnected) {
          OutlinedButton(
            onClick = onToggleActive,
            enabled = !isBusy,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ai_model_toggle_active_${item.id}"),
          ) {
            Icon(Icons.Default.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (item.isActive) "Deactivate" else "Activate")
          }
        }

        if (item.hasKey || item.isVerifiedConnected) {
          OutlinedButton(
            onClick = onDisconnect,
            enabled = !isBusy,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.secondary),
            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ai_model_disconnect_${item.id}"),
          ) {
            Icon(Icons.Default.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Disconnect")
          }
        }

        OutlinedButton(
          onClick = onDelete,
          enabled = !isBusy,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ai_model_delete_${item.id}"),
        ) {
          Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Delete")
        }
      }
    }
  }
}

private fun formatTestedTimestamp(epochMs: Long): String {
  if (epochMs <= 0L) return "Never"
  return runCatching {
    SimpleDateFormat("MMM d, HH:mm:ss", Locale.getDefault()).format(Date(epochMs))
  }.getOrDefault("Just now")
}
