package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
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
import com.example.data.remote.ai.AiCatalogModel
import com.example.data.remote.ai.AiCatalogProvider
import com.example.data.remote.ai.AiProviderRegistry
import com.example.data.remote.ai.SaveModelOutcome
import com.example.domain.model.AiAuthScheme
import com.example.domain.model.AiCapability
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiModelConnectionStatus
import com.example.domain.model.AiProtocol
import com.example.domain.model.AiProviderCategory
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
    "gemini", "google_ai_studio" -> Icons.Default.AutoAwesome
    "openai" -> Icons.Default.Psychology
    "anthropic" -> Icons.Default.SmartToy
    "github_copilot", "dashscope", "zhipu", "minimax", "moonshot" -> Icons.Default.Code
    "groq", "cerebras", "sambanova" -> Icons.Default.Bolt
    "openrouter" -> Icons.Default.Hub
    "huggingface" -> Icons.Default.Biotech
    "nvidia" -> Icons.Default.Memory
    "mistral" -> Icons.Default.Air
    "cohere", "voyage", "jina" -> Icons.Default.Forum
    "ollama" -> Icons.Default.Computer
    "deepseek" -> Icons.Default.Explore
    "xai" -> Icons.Default.AutoFixHigh
    "perplexity" -> Icons.Default.TravelExplore
    "bfl", "stability", "ideogram", "recraft", "fal" -> Icons.Default.Brush
    "runway", "luma", "kling", "replicate" -> Icons.Default.Movie
    "elevenlabs", "deepgram", "assemblyai", "cartesia" -> Icons.Default.GraphicEq
    else -> Icons.Default.CloudQueue
  }

internal fun providerAccentFor(providerId: String): Color =
  when (providerId.lowercase()) {
    "gemini", "google_ai_studio", "perplexity", "deepseek", "cohere", "voyage", "jina" -> NeonCyan
    "openai", "anthropic", "openrouter", "xai", "bfl", "stability", "runway", "luma" -> NeonViolet
    else -> ElectricBlue
  }

internal fun capabilityTone(capability: AiCapability): PillTone =
  when (capability) {
    AiCapability.CHAT -> PillTone.PRIMARY
    AiCapability.CODING -> PillTone.VIOLET
    AiCapability.VISION -> PillTone.PRIMARY
    AiCapability.IMAGE -> PillTone.VIOLET
    AiCapability.VIDEO -> PillTone.WARNING
    AiCapability.AUDIO -> PillTone.SUCCESS
    AiCapability.EMBEDDING -> PillTone.NEUTRAL
    AiCapability.RERANK -> PillTone.NEUTRAL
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
  discoveredModels: List<AiCatalogModel> = emptyList(),
  isFetchingModels: Boolean = false,
  discoveryError: String? = null,
  isBusy: Boolean,
  isTesting: Boolean,
  onFetchModels: (rawBaseUrl: String, rawApiKey: String, editingModelId: String?, authScheme: AiAuthScheme) -> Unit = { _, _, _, _ -> },
  onDismiss: () -> Unit,
  onSaveAndTest: (
    editingModelId: String?,
    modelName: String,
    rawApiKey: String,
    rawBaseUrl: String,
    authScheme: AiAuthScheme,
    capabilities: Set<AiCapability>,
    customHeaders: Map<String, String>,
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
  var authScheme by rememberSaveable(provider.id, editingConfig?.id) {
    mutableStateOf(editingConfig?.authScheme ?: provider.authScheme)
  }
  var apiKey by rememberSaveable(provider.id, editingConfig?.id) { mutableStateOf("") }
  var keyVisible by rememberSaveable { mutableStateOf(false) }
  var validationError by remember(provider.id, editingConfig?.id) { mutableStateOf<String?>(null) }
  var selectedCapFilter by remember(provider.id) { mutableStateOf<AiCapability?>(null) }

  val profileModels =
    remember(provider.id, discoveredModels) {
      if (discoveredModels.isNotEmpty()) discoveredModels else provider.verifiedModels
    }
  val displayedModels =
    remember(profileModels, selectedCapFilter) {
      val filtered =
        if (selectedCapFilter == null) profileModels
        else profileModels.filter { selectedCapFilter in it.capabilities }
      filtered.take(28)
    }
  val detectedCapabilities =
    remember(provider.id, modelName, profileModels) {
      val matched = profileModels.firstOrNull { it.id.equals(modelName.trim(), ignoreCase = true) }
      matched?.capabilities ?: AiProviderRegistry.detectModelCapabilities(provider.id, modelName)
    }

  val authChoices =
    remember(provider.id) {
      listOf(
        provider.authScheme,
        AiAuthScheme.BEARER,
        AiAuthScheme.X_API_KEY,
        AiAuthScheme.X_GOOG_API_KEY,
        AiAuthScheme.NONE,
      ).distinct()
    }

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
            text = "${provider.companyGroup} • ${provider.category.displayLabel}",
            style = MaterialTheme.typography.labelSmall,
            color = if (isDarkSurfaceTheme()) NeonCyan else MaterialTheme.colorScheme.primary,
          )
          Text(
            text = provider.shortDescription,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        StatusPill(label = provider.protocol.displayLabel, tone = PillTone.VIOLET)
        provider.capabilities.forEach { cap ->
          StatusPill(label = cap.label, tone = capabilityTone(cap))
        }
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

      // Provider Profile Models + Live Discovery
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text =
              if (discoveredModels.any { it.isFromLiveDiscovery })
                "Live Models (${profileModels.size})"
              else "Verified Models (${profileModels.size})",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
          if (provider.supportsDynamicDiscovery) {
            OutlinedButton(
              onClick = { onFetchModels(baseUrl, apiKey, editingConfig?.id, authScheme) },
              enabled = !isFetchingModels,
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
              modifier = Modifier.defaultMinSize(minHeight = 40.dp).testTag("ai_provider_fetch_models_button"),
            ) {
              if (isFetchingModels) {
                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(6.dp))
                Text("Fetching...")
              } else {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text("Fetch Live Models")
              }
            }
          }
        }

        if (!discoveryError.isNullOrBlank()) {
          Text(
            text = discoveryError,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }

        if (provider.capabilities.size > 1) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
              FilterChip(
                selected = selectedCapFilter == null,
                onClick = { selectedCapFilter = null },
                label = { Text("All (${profileModels.size})") },
              )
            }
            items(provider.capabilities.toList()) { cap ->
              val count = profileModels.count { cap in it.capabilities }
              FilterChip(
                selected = selectedCapFilter == cap,
                onClick = { selectedCapFilter = if (selectedCapFilter == cap) null else cap },
                label = { Text("${cap.label} ($count)") },
              )
            }
          }
        }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          displayedModels.forEach { catalogModel ->
            val capTag = catalogModel.capabilities.firstOrNull()?.label.orEmpty()
            FilterChip(
              selected = modelName.trim().equals(catalogModel.id, ignoreCase = true),
              onClick = {
                modelName = catalogModel.id
                validationError = null
              },
              label = {
                Text(
                  text = if (capTag.isNotBlank()) "${catalogModel.id} · $capTag" else catalogModel.id,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              modifier = Modifier.testTag("ai_provider_model_chip_${catalogModel.id}"),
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
        label = { Text("Model ID / Custom Model Name") },
        placeholder = { Text(provider.defaultModelName) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("ai_provider_model_input"),
      )

      if (detectedCapabilities.isNotEmpty()) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = "Detected Capabilities:",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterVertically),
          )
          detectedCapabilities.forEach { cap ->
            StatusPill(label = cap.label, tone = capabilityTone(cap))
          }
        }
      }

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

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = "Authentication Method",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(authChoices) { scheme ->
            FilterChip(
              selected = authScheme == scheme,
              onClick = {
                authScheme = scheme
                validationError = null
              },
              label = { Text(scheme.displayLabel) },
              modifier = Modifier.testTag("ai_provider_auth_${scheme.wireValue}"),
            )
          }
        }
      }

      if (authScheme != AiAuthScheme.NONE) {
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
      }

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
            authScheme,
            detectedCapabilities,
            emptyMap(),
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun AllProvidersBrowserSheet(
  models: List<AiModelConfig>,
  onDismiss: () -> Unit,
  onSelectProvider: (AiCatalogProvider) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var query by rememberSaveable { mutableStateOf("") }
  var selectedCategory by rememberSaveable { mutableStateOf<AiProviderCategory?>(null) }

  val filteredByCategory =
    remember(query, selectedCategory) {
      val clean = query.trim().lowercase()
      val baseList =
        AiProviderRegistry.allProviders.filter { p ->
          val matchesCategory = selectedCategory == null || p.category == selectedCategory
          val matchesQuery =
            clean.isEmpty() ||
              p.name.lowercase().contains(clean) ||
              p.companyGroup.lowercase().contains(clean) ||
              p.category.displayLabel.lowercase().contains(clean) ||
              p.shortDescription.lowercase().contains(clean) ||
              p.id.lowercase().contains(clean) ||
              p.suggestedModels.any { it.lowercase().contains(clean) } ||
              p.capabilities.any { it.label.lowercase().contains(clean) }
          matchesCategory && matchesQuery
        }
      AiProviderRegistry.categories.mapNotNull { cat ->
        val catProviders = baseList.filter { it.category == cat }
        if (catProviders.isEmpty()) null else cat to catProviders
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
          .heightIn(max = 680.dp)
          .padding(horizontal = 20.dp)
          .navigationBarsPadding(),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text("All AI Providers", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(
            "${AiProviderRegistry.allProviders.size} providers across ${AiProviderRegistry.categories.size} categories",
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
        placeholder = { Text("Search 40 providers, categories, or models...") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("ai_all_providers_search_input"),
      )

      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
          FilterChip(
            selected = selectedCategory == null,
            onClick = { selectedCategory = null },
            label = { Text("All (${AiProviderRegistry.allProviders.size})") },
          )
        }
        items(AiProviderRegistry.categories) { cat ->
          val count = AiProviderRegistry.providersByCategory(cat).size
          FilterChip(
            selected = selectedCategory == cat,
            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
            label = { Text("${cat.displayLabel} ($count)") },
            modifier = Modifier.testTag("ai_browser_category_${cat.wireValue}"),
          )
        }
      }

      LazyColumn(
        modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        filteredByCategory.forEach { (category, catProviders) ->
          item(key = "cat_header_${category.wireValue}") {
            Text(
              text = "${category.displayLabel} (${catProviders.size})",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = if (isDarkSurfaceTheme()) NeonCyan else MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
            )
          }
          items(catProviders, key = { it.id }) { provider ->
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
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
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
                  FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    StatusPill(label = "${provider.verifiedModels.size} models", tone = PillTone.NEUTRAL)
                    provider.capabilities.take(2).forEach { cap ->
                      StatusPill(label = cap.label, tone = capabilityTone(cap))
                    }
                  }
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
    customProviderName: String,
    modelName: String,
    rawApiKey: String,
    rawBaseUrl: String,
    apiFormat: AiProtocol,
    authScheme: AiAuthScheme,
    capabilities: Set<AiCapability>,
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
  var authScheme by rememberSaveable(editingConfig?.id) {
    mutableStateOf(
      editingConfig?.authScheme ?: AiProtocol.defaultAuthSchemeFor(apiFormat)
    )
  }
  var customProviderName by rememberSaveable(editingConfig?.id) {
    mutableStateOf(editingConfig?.resolvedProviderName.orEmpty())
  }
  var modelName by rememberSaveable(editingConfig?.id) {
    mutableStateOf(editingConfig?.modelName.orEmpty())
  }
  var baseUrl by rememberSaveable(editingConfig?.id) {
    mutableStateOf(editingConfig?.baseUrl.orEmpty())
  }
  var selectedCaps by remember(editingConfig?.id) {
    mutableStateOf(editingConfig?.capabilities ?: setOf(AiCapability.CHAT))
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
        text = if (editingConfig != null) "Edit Custom Provider" else "Add Manually",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = "Configure any custom OpenAI-Compatible, Anthropic-Compatible, or Custom REST provider and model ID.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      OutlinedTextField(
        value = customProviderName,
        onValueChange = { customProviderName = it },
        label = { Text("Custom Provider Name (Optional)") },
        placeholder = { Text("e.g. Local vLLM, Azure OpenAI, Corporate Gateway") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("ai_manual_provider_name_input"),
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
                authScheme = AiProtocol.defaultAuthSchemeFor(format)
                validationError = null
              },
              label = { Text(format.displayLabel) },
              modifier = Modifier.testTag("ai_manual_format_${format.wireValue}"),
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
          items(AiAuthScheme.manualSchemes()) { scheme ->
            FilterChip(
              selected = authScheme == scheme,
              onClick = {
                authScheme = scheme
                validationError = null
              },
              label = { Text(scheme.displayLabel) },
              modifier = Modifier.testTag("ai_manual_auth_${scheme.wireValue}"),
            )
          }
        }
      }

      OutlinedTextField(
        value = modelName,
        onValueChange = {
          modelName = it
          validationError = null
          selectedCaps = AiProviderRegistry.detectModelCapabilities(null, it)
        },
        label = { Text("Model Name / Model ID") },
        placeholder = { Text("e.g. llama-3.3-70b, claude-sonnet-4-20250514") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("ai_manual_model_input"),
      )

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Model Capabilities",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          AiCapability.entries.forEach { cap ->
            val selected = cap in selectedCaps
            FilterChip(
              selected = selected,
              onClick = {
                selectedCaps =
                  if (selected && selectedCaps.size > 1) selectedCaps - cap
                  else selectedCaps + cap
              },
              label = { Text(cap.label) },
              modifier = Modifier.testTag("ai_manual_cap_${cap.wireValue}"),
            )
          }
        }
      }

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

      if (authScheme != AiAuthScheme.NONE) {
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
      }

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
            customProviderName,
            modelName,
            apiKey,
            baseUrl,
            apiFormat,
            authScheme,
            selectedCaps,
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
