package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.ai.AiCatalogProvider
import com.example.data.remote.ai.AiProviderRegistry
import com.example.data.remote.ai.SaveModelOutcome
import com.example.domain.model.AiConnectionMode
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiModelConnectionStatus
import com.example.domain.model.AiProtocol
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.PillTone
import com.example.ui.components.PrimaryGradientButton
import com.example.ui.components.StatusPill
import com.example.ui.components.isDarkSurfaceTheme
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassMidnightMid
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet

internal fun providerIconFor(providerId: String): ImageVector =
  when (providerId.lowercase()) {
    "gemini" -> Icons.Default.AutoAwesome
    "openai" -> Icons.Default.Psychology
    "anthropic" -> Icons.Default.SmartToy
    "github_copilot" -> Icons.Default.Code
    "groq" -> Icons.Default.Bolt
    "openrouter" -> Icons.Default.Hub
    "huggingface" -> Icons.Default.Biotech
    "nvidia" -> Icons.Default.Memory
    "mistral" -> Icons.Default.Air
    "cohere" -> Icons.Default.Forum
    "ollama" -> Icons.Default.Computer
    "deepseek" -> Icons.Default.Explore
    "xai" -> Icons.Default.AutoFixHigh
    "perplexity" -> Icons.Default.TravelExplore
    else -> Icons.Default.CloudQueue
  }

internal fun providerAccentFor(providerId: String): Color =
  when (providerId.lowercase()) {
    "gemini", "perplexity", "deepseek", "cohere" -> NeonCyan
    "openai", "anthropic", "openrouter", "xai" -> NeonViolet
    else -> ElectricBlue
  }

internal fun statusForProvider(
  providerId: String,
  models: List<AiModelConfig>,
): AiModelConnectionStatus {
  val matching = models.filter { it.providerId.equals(providerId, ignoreCase = true) }
  return when {
    matching.any { it.isVerifiedConnected } -> AiModelConnectionStatus.CONNECTED
    matching.any { it.status == AiModelConnectionStatus.FAILED } -> AiModelConnectionStatus.FAILED
    matching.any { it.status == AiModelConnectionStatus.DISCONNECTED } -> AiModelConnectionStatus.DISCONNECTED
    else -> AiModelConnectionStatus.NOT_TESTED
  }
}

internal fun statusPillTone(status: AiModelConnectionStatus): PillTone =
  when (status) {
    AiModelConnectionStatus.CONNECTED -> PillTone.SUCCESS
    AiModelConnectionStatus.FAILED -> PillTone.ERROR
    AiModelConnectionStatus.TESTING -> PillTone.PRIMARY
    AiModelConnectionStatus.DISCONNECTED -> PillTone.WARNING
    AiModelConnectionStatus.NOT_TESTED -> PillTone.NEUTRAL
  }

@Composable
internal fun ProviderIconBadge(
  providerId: String,
  sizeDp: Int = 40,
) {
  val accent = providerAccentFor(providerId)
  Box(
    modifier =
      Modifier.size(sizeDp.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(
          Brush.linearGradient(
            listOf(accent.copy(alpha = 0.24f), NeonViolet.copy(alpha = 0.14f))
          )
        ),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = providerIconFor(providerId),
      contentDescription = null,
      tint = if (isDarkSurfaceTheme()) accent else MaterialTheme.colorScheme.primary,
      modifier = Modifier.size((sizeDp * 0.55f).dp),
    )
  }
}

@Composable
internal fun ValidationErrorBanner(message: String, tag: String) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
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
internal fun SaveAndTestButtonLabel(isTesting: Boolean) {
  if (isTesting) {
    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
    Spacer(Modifier.width(8.dp))
    Text("Testing Model...", fontWeight = FontWeight.Bold)
  } else {
    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
    Spacer(Modifier.width(8.dp))
    Text("Save & Test", fontWeight = FontWeight.Bold)
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun ProviderConnectSheet(
  provider: AiCatalogProvider,
  editingConfig: AiModelConfig?,
  isBusy: Boolean,
  isTesting: Boolean,
  onDismiss: () -> Unit,
  onSaveAndTest: (
    editingModelId: String?,
    modelName: String,
    rawApiKey: String,
    rawBaseUrl: String,
    onCompleted: (SaveModelOutcome) -> Unit,
  ) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var modelName by rememberSaveable(provider.id, editingConfig?.id) {
    mutableStateOf(editingConfig?.modelName ?: provider.defaultModelName)
  }
  var baseUrl by rememberSaveable(provider.id, editingConfig?.id) {
    mutableStateOf(editingConfig?.baseUrl?.takeIf { it.isNotBlank() } ?: provider.defaultBaseUrl)
  }
  var apiKey by rememberSaveable(provider.id, editingConfig?.id) { mutableStateOf("") }
  var keyVisible by rememberSaveable { mutableStateOf(false) }
  var validationError by remember(provider.id, editingConfig?.id) { mutableStateOf<String?>(null) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = if (isDarkSurfaceTheme()) GlassMidnightMid else MaterialTheme.colorScheme.surface,
    modifier = Modifier.testTag("ai_provider_connect_sheet"),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp)
          .navigationBarsPadding()
          .imePadding(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ProviderIconBadge(providerId = provider.id, sizeDp = 46)
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (editingConfig != null) "Edit ${provider.name}" else "Connect ${provider.name}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = provider.shortDescription,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        StatusPill(label = provider.protocol.displayLabel, tone = PillTone.VIOLET)
      }

      if (provider.authSetupNote.isNotBlank()) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          border = BorderStroke(1.dp, GlassBorderSubtle),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = provider.authSetupNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(12.dp),
          )
        }
      }

      if (provider.suggestedModels.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Recommended Models",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            provider.suggestedModels.forEach { suggested ->
              FilterChip(
                selected = modelName.trim().equals(suggested, ignoreCase = true),
                onClick = {
                  modelName = suggested
                  validationError = null
                },
                label = { Text(suggested, maxLines = 1, overflow = TextOverflow.Ellipsis) },
              )
            }
          }
        }
      }

      OutlinedTextField(
        value = modelName,
        onValueChange = {
          modelName = it
          validationError = null
        },
        label = { Text("Model Name") },
        placeholder = { Text(provider.defaultModelName) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("ai_provider_model_input"),
      )

      if (provider.allowCustomBaseUrl) {
        OutlinedTextField(
          value = baseUrl,
          onValueChange = {
            baseUrl = it
            validationError = null
          },
          label = { Text("Endpoint Base URL") },
          placeholder = { Text(provider.defaultBaseUrl) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
          modifier = Modifier.fillMaxWidth().testTag("ai_provider_url_input"),
        )
      } else {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
          border = BorderStroke(1.dp, GlassBorderSubtle),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Endpoint",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = provider.defaultBaseUrl,
              style = MaterialTheme.typography.labelSmall,
              color = if (isDarkSurfaceTheme()) NeonCyan else MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(start = 12.dp),
            )
          }
        }
      }

      OutlinedTextField(
        value = apiKey,
        onValueChange = {
          apiKey = it
          validationError = null
        },
        label = {
          Text(
            if (editingConfig != null && editingConfig.hasKey)
              "${provider.apiKeyLabel} (${editingConfig.maskedKeyHint} — enter to replace)"
            else provider.apiKeyLabel
          )
        },
        placeholder = { Text(provider.apiKeyHint) },
        singleLine = true,
        visualTransformation = if (keyVisible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
          IconButton(
            onClick = { keyVisible = !keyVisible },
            modifier = Modifier.testTag("ai_provider_key_visibility_toggle"),
          ) {
            Icon(
              imageVector = if (keyVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
              contentDescription = if (keyVisible) "Hide API Key" else "Show API Key",
            )
          }
        },
        modifier = Modifier.fillMaxWidth().testTag("ai_provider_key_input"),
      )

      validationError?.let { err ->
        ValidationErrorBanner(message = err, tag = "ai_provider_validation_error")
      }

      PrimaryGradientButton(
        onClick = {
          onSaveAndTest(
            editingConfig?.id,
            modelName,
            apiKey,
            baseUrl,
          ) { outcome ->
            val err = outcome.validationError ?: outcome.testResult?.takeIf { !it.ok }?.errorMessage
            if (err != null) {
              validationError = err
            } else {
              onDismiss()
            }
          }
        },
        enabled = !isBusy,
        modifier = Modifier.fillMaxWidth().testTag("ai_provider_save_test_button"),
      ) {
        SaveAndTestButtonLabel(isTesting = isTesting)
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AllProvidersBrowserSheet(
  models: List<AiModelConfig>,
  onDismiss: () -> Unit,
  onSelectProvider: (AiCatalogProvider) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var query by rememberSaveable { mutableStateOf("") }
  val filtered =
    remember(query) {
      val clean = query.trim().lowercase()
      if (clean.isEmpty()) AiProviderRegistry.allProviders
      else {
        AiProviderRegistry.allProviders.filter { p ->
          p.name.lowercase().contains(clean) ||
            p.shortDescription.lowercase().contains(clean) ||
            p.id.lowercase().contains(clean) ||
            p.suggestedModels.any { it.lowercase().contains(clean) }
        }
      }
    }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = if (isDarkSurfaceTheme()) GlassMidnightMid else MaterialTheme.colorScheme.surface,
    modifier = Modifier.testTag("ai_all_providers_sheet"),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .heightIn(max = 620.dp)
          .padding(horizontal = 20.dp)
          .navigationBarsPadding(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text("All AI Providers", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(
            "${AiProviderRegistry.allProviders.size} supported providers",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(Icons.Default.Close, contentDescription = "Close")
        }
      }

      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        placeholder = { Text("Search providers or models...") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("ai_all_providers_search_input"),
      )

      LazyColumn(
        modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(filtered, key = { it.id }) { provider ->
          val status = statusForProvider(provider.id, models)
          LwflowGlassCard(
            highlightBorder = status == AiModelConnectionStatus.CONNECTED,
            onClick = {
              onDismiss()
              onSelectProvider(provider)
            },
            modifier = Modifier.fillMaxWidth().testTag("ai_all_provider_item_${provider.id}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              ProviderIconBadge(providerId = provider.id, sizeDp = 38)
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = provider.name,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = provider.shortDescription,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              StatusPill(
                label = status.label,
                tone = statusPillTone(status),
              )
            }
          }
        }
      }
    }
  }
}

private class HeaderDraft(
  initialKey: String = "",
  initialValue: String = "",
) {
  var key by mutableStateOf(initialKey)
  var value by mutableStateOf(initialValue)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun ManualModelSheet(
  editingConfig: AiModelConfig?,
  isBusy: Boolean,
  isTesting: Boolean,
  onDismiss: () -> Unit,
  onSaveAndTest: (
    editingModelId: String?,
    modelName: String,
    rawApiKey: String,
    rawBaseUrl: String,
    apiFormat: AiProtocol,
    customHeaders: Map<String, String>,
    onCompleted: (SaveModelOutcome) -> Unit,
  ) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var apiFormat by rememberSaveable(editingConfig?.id) {
    mutableStateOf(
      editingConfig?.resolvedProtocol?.takeIf { it in AiProtocol.manualFormats() }
        ?: AiProtocol.OPENAI_COMPATIBLE
    )
  }
  var modelName by rememberSaveable(editingConfig?.id) {
    mutableStateOf(editingConfig?.modelName.orEmpty())
  }
  var baseUrl by rememberSaveable(editingConfig?.id) {
    mutableStateOf(editingConfig?.baseUrl.orEmpty())
  }
  var apiKey by rememberSaveable(editingConfig?.id) { mutableStateOf("") }
  var keyVisible by rememberSaveable { mutableStateOf(false) }
  var validationError by remember(editingConfig?.id) { mutableStateOf<String?>(null) }

  val headers = remember(editingConfig?.id) {
    mutableStateListOf<HeaderDraft>().apply {
      editingConfig?.customHeaders?.forEach { (k, v) -> add(HeaderDraft(k, v)) }
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = if (isDarkSurfaceTheme()) GlassMidnightMid else MaterialTheme.colorScheme.surface,
    modifier = Modifier.testTag("ai_manual_sheet"),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp)
          .navigationBarsPadding()
          .imePadding(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = if (editingConfig != null) "Edit Manual Provider" else "Add Manually",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = "Configure an OpenAI-Compatible, Anthropic-Compatible, or Custom REST model endpoint.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "API Format",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          AiProtocol.manualFormats().forEach { format ->
            FilterChip(
              selected = apiFormat == format,
              onClick = {
                apiFormat = format
                validationError = null
              },
              label = { Text(format.displayLabel) },
              modifier = Modifier.testTag("ai_manual_format_${format.wireValue}"),
            )
          }
        }
      }

      OutlinedTextField(
        value = modelName,
        onValueChange = {
          modelName = it
          validationError = null
        },
        label = { Text("Model Name") },
        placeholder = { Text("e.g. llama-3.3-70b, claude-3-5-sonnet-latest") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("ai_manual_model_input"),
      )

      OutlinedTextField(
        value = baseUrl,
        onValueChange = {
          baseUrl = it
          validationError = null
        },
        label = { Text("Base URL") },
        placeholder = {
          Text(
            when (apiFormat) {
              AiProtocol.OPENAI_COMPATIBLE -> "https://api.example.com/v1"
              AiProtocol.ANTHROPIC_MESSAGES -> "https://api.example.com/v1"
              AiProtocol.CUSTOM_REST -> "https://api.example.com/v1/infer"
              else -> "https://api.example.com/v1"
            }
          )
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        modifier = Modifier.fillMaxWidth().testTag("ai_manual_url_input"),
      )

      OutlinedTextField(
        value = apiKey,
        onValueChange = {
          apiKey = it
          validationError = null
        },
        label = {
          Text(
            if (editingConfig != null && editingConfig.hasKey)
              "API Key (${editingConfig.maskedKeyHint} — enter to replace)"
            else "API Key"
          )
        },
        singleLine = true,
        visualTransformation = if (keyVisible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
          IconButton(
            onClick = { keyVisible = !keyVisible },
            modifier = Modifier.testTag("ai_manual_key_visibility_toggle"),
          ) {
            Icon(
              imageVector = if (keyVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
              contentDescription = if (keyVisible) "Hide API Key" else "Show API Key",
            )
          }
        },
        modifier = Modifier.fillMaxWidth().testTag("ai_manual_key_input"),
      )

      // Optional Custom Headers
      Column(
        modifier = Modifier.fillMaxWidth().testTag("ai_manual_headers_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Custom Headers (Optional)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
          )
          TextButton(
            onClick = { headers.add(HeaderDraft()) },
            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ai_manual_add_header_button"),
          ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Add Header")
          }
        }

        headers.forEachIndexed { index, draft ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedTextField(
              value = draft.key,
              onValueChange = {
                draft.key = it
                validationError = null
              },
              label = { Text("Header") },
              placeholder = { Text("X-Custom-Header") },
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("ai_manual_header_key_$index"),
            )
            OutlinedTextField(
              value = draft.value,
              onValueChange = {
                draft.value = it
                validationError = null
              },
              label = { Text("Value") },
              placeholder = { Text("value") },
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("ai_manual_header_value_$index"),
            )
            IconButton(
              onClick = { headers.removeAt(index) },
              modifier = Modifier.testTag("ai_manual_remove_header_$index"),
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

      validationError?.let { err ->
        ValidationErrorBanner(message = err, tag = "ai_manual_validation_error")
      }

      PrimaryGradientButton(
        onClick = {
          val headersMap =
            buildMap {
              headers.forEach { item ->
                if (item.key.isNotBlank() || item.value.isNotBlank()) {
                  put(item.key, item.value)
                }
              }
            }
          onSaveAndTest(
            editingConfig?.id,
            modelName,
            apiKey,
            baseUrl,
            apiFormat,
            headersMap,
          ) { outcome ->
            val err = outcome.validationError ?: outcome.testResult?.takeIf { !it.ok }?.errorMessage
            if (err != null) {
              validationError = err
            } else {
              onDismiss()
            }
          }
        },
        enabled = !isBusy,
        modifier = Modifier.fillMaxWidth().testTag("ai_manual_save_test_button"),
      ) {
        SaveAndTestButtonLabel(isTesting = isTesting)
      }
    }
  }
}
