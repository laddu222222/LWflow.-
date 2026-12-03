package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.ai.AiCatalogModel
import com.example.data.remote.ai.AiCatalogProvider
import com.example.data.remote.ai.AiProviderRegistry
import com.example.data.remote.ai.SaveModelOutcome
import com.example.domain.model.AiAuthScheme
import com.example.domain.model.AiCapability
import com.example.domain.model.AiConnectionMode
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiModelConnectionStatus
import com.example.domain.model.AiProtocol
import com.example.domain.model.AiProviderCategory
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.components.isDarkSurfaceTheme
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private sealed interface ConnectFilterMode {
  data object Popular : ConnectFilterMode
  data object AllProviders : ConnectFilterMode
  data class Category(val category: AiProviderCategory) : ConnectFilterMode
}

@OptIn(ExperimentalMaterial3Api::class)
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
    providerId: String,
    apiFormat: AiProtocol?,
    customHeaders: Map<String, String>,
    onCompleted: (SaveModelOutcome) -> Unit,
  ) -> Unit,
  onTestModel: (modelId: String) -> Unit,
  onSetDefaultModel: (modelId: String) -> Unit,
  onSetModelActive: (modelId: String, active: Boolean) -> Unit,
  onDisconnectModel: (modelId: String) -> Unit,
  onDeleteModel: (modelId: String) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
  discoveredModelsByProvider: Map<String, List<AiCatalogModel>> = emptyMap(),
  fetchingModelsProviderId: String? = null,
  discoveryErrorByProvider: Map<String, String> = emptyMap(),
  onFetchProviderModels: (
    providerId: String,
    rawBaseUrl: String,
    rawApiKey: String,
    editingModelId: String?,
    authScheme: AiAuthScheme,
  ) -> Unit = { _, _, _, _, _ -> },
  onSaveAndTestConfigured: ((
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
  ) -> Unit)? = null,
) {
  BackHandler(onBack = onBack)

  var activeProviderSheet by remember { mutableStateOf<AiCatalogProvider?>(null) }
  var editingProviderModel by remember { mutableStateOf<AiModelConfig?>(null) }
  var showAllProvidersSheet by remember { mutableStateOf(false) }
  var showManualSheet by remember { mutableStateOf(false) }
  var editingManualModel by remember { mutableStateOf<AiModelConfig?>(null) }
  var deleteTarget by remember { mutableStateOf<AiModelConfig?>(null) }
  var selectedFilterWire by rememberSaveable { mutableStateOf("popular") }

  val totalConnectedCount = remember(models) { models.count { it.isVerifiedConnected } }
  val selectedFilterMode =
    remember(selectedFilterWire) {
      when (selectedFilterWire) {
        "popular" -> ConnectFilterMode.Popular
        "all" -> ConnectFilterMode.AllProviders
        else ->
          AiProviderCategory.entries
            .firstOrNull { it.wireValue == selectedFilterWire }
            ?.let { ConnectFilterMode.Category(it) }
            ?: ConnectFilterMode.Popular
      }
    }

  val displayedProviders =
    remember(selectedFilterMode) {
      when (selectedFilterMode) {
        ConnectFilterMode.Popular -> {
          // Always show both Google Gemini and Google AI Studio at the top under Google,
          // alongside the popular provider roster.
          val googleStudio = AiProviderRegistry.findProviderById("google_ai_studio")
          val popular = AiProviderRegistry.popularProviders
          if (googleStudio != null && popular.none { it.id == googleStudio.id }) {
            buildList {
              popular.firstOrNull { it.id == "gemini" }?.let { add(it) }
              add(googleStudio)
              popular.filterNot { it.id == "gemini" }.forEach { add(it) }
            }
          } else {
            popular
          }
        }
        ConnectFilterMode.AllProviders -> AiProviderRegistry.allProviders
        is ConnectFilterMode.Category -> AiProviderRegistry.providersByCategory(selectedFilterMode.category)
      }
    }

  val providerRows = remember(displayedProviders) { displayedProviders.chunked(2) }
  val isBusy = testingModelId != null || testingMode != null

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
              text = "40 verified providers across 7 capabilities",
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
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // SECTION 1: CONNECT
        item {
          Row(
            modifier = Modifier.fillMaxWidth().testTag("ai_section_connect_header"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "CONNECT",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (isDarkSurfaceTheme()) NeonCyan else MaterialTheme.colorScheme.primary,
              )
              Text(
                text = "Tap any provider to view verified models & configure API auth",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            OutlinedButton(
              onClick = { showAllProvidersSheet = true },
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.55f)),
              modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ai_all_providers_button"),
            ) {
              Icon(Icons.Default.Apps, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("All AI Providers", maxLines = 1)
            }
          }
        }

        // Category Filter Row (Popular | All 40 | 7 Categories)
        item {
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().testTag("ai_provider_category_row"),
          ) {
            item {
              FilterChip(
                selected = selectedFilterWire == "popular",
                onClick = { selectedFilterWire = "popular" },
                label = { Text("Popular") },
                modifier = Modifier.testTag("ai_category_chip_popular"),
              )
            }
            item {
              FilterChip(
                selected = selectedFilterWire == "all",
                onClick = { selectedFilterWire = "all" },
                label = { Text("All (${AiProviderRegistry.allProviders.size})") },
                modifier = Modifier.testTag("ai_category_chip_all"),
              )
            }
            items(AiProviderRegistry.categories) { category ->
              val count = AiProviderRegistry.providersByCategory(category).size
              FilterChip(
                selected = selectedFilterWire == category.wireValue,
                onClick = { selectedFilterWire = category.wireValue },
                label = { Text("${category.displayLabel} ($count)") },
                modifier = Modifier.testTag("ai_category_chip_${category.wireValue}"),
              )
            }
          }
        }

        items(providerRows, key = { row -> row.joinToString("_") { it.id } }) { rowProviders ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            rowProviders.forEach { provider ->
              val status = statusForProvider(provider.id, models)
              val liveCount =
                discoveredModelsByProvider[provider.id]?.size?.takeIf { it > 0 }
                  ?: provider.verifiedModels.size
              PopularProviderCard(
                provider = provider,
                modelCount = liveCount,
                status = status,
                onClick = {
                  editingProviderModel = models.firstOrNull { it.providerId.equals(provider.id, ignoreCase = true) }
                  activeProviderSheet = provider
                },
                modifier = Modifier.weight(1f),
              )
            }
            if (rowProviders.size == 1) {
              Spacer(modifier = Modifier.weight(1f))
            }
          }
        }

        // SECTION 2: MANUAL
        item {
          Spacer(Modifier.height(4.dp))
          Text(
            text = "MANUAL",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = if (isDarkSurfaceTheme()) NeonCyan else MaterialTheme.colorScheme.primary,
            modifier = Modifier.testTag("ai_section_manual_header"),
          )
        }

        item {
          LwflowGlassCard(
            highlightBorder = true,
            onClick = {
              editingManualModel = null
              showManualSheet = true
            },
            modifier = Modifier.fillMaxWidth().testTag("ai_add_manually_button"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              horizontalArrangement = Arrangement.spacedBy(14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier =
                  Modifier.size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                      Brush.linearGradient(
                        listOf(NeonViolet.copy(alpha = 0.25f), ElectricBlue.copy(alpha = 0.2f))
                      )
                    ),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Default.Tune,
                  contentDescription = null,
                  tint = if (isDarkSurfaceTheme()) NeonCyan else MaterialTheme.colorScheme.primary,
                )
              }
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                  text = "Add Manually",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "Custom Provider Name, OpenAI/Anthropic/REST format, auth scheme & capabilities",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = NeonViolet.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.45f)),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = if (isDarkSurfaceTheme()) NeonCyan else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = "Add",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
          }
        }

        // SECTION 3: CONNECTED & CONFIGURED MODELS
        item {
          Spacer(Modifier.height(4.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Configured Models",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            StatusPill(
              label = "${models.size} saved",
              tone = if (totalConnectedCount > 0) PillTone.PRIMARY else PillTone.NEUTRAL,
              modifier = Modifier.testTag("ai_saved_models_count"),
            )
          }
        }

        if (models.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Default.NetworkCheck,
              title = "No AI models connected yet",
              message = "Select any of the 40 providers in Connect or choose Add Manually to validate a live model response.",
            )
          }
        } else {
          items(models, key = { it.id }) { item ->
            SavedModelItemCard(
              item = item,
              isTestingThis = testingModelId == item.id,
              isBusy = isBusy,
              onTest = { onTestModel(item.id) },
              onEdit = {
                val matchedProvider = AiProviderRegistry.findProviderById(item.providerId)
                if (matchedProvider != null) {
                  editingProviderModel = item
                  activeProviderSheet = matchedProvider
                } else {
                  editingManualModel = item
                  showManualSheet = true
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

  activeProviderSheet?.let { provider ->
    ProviderConnectSheet(
      provider = provider,
      editingConfig = editingProviderModel,
      discoveredModels = discoveredModelsByProvider[provider.id].orEmpty(),
      isFetchingModels = fetchingModelsProviderId == provider.id,
      discoveryError = discoveryErrorByProvider[provider.id],
      isBusy = isBusy,
      isTesting = testingModelId == "pending_${provider.id}" || (editingProviderModel != null && testingModelId == editingProviderModel?.id),
      onFetchModels = { rawUrl, rawKey, editId, chosenAuth ->
        onFetchProviderModels(provider.id, rawUrl, rawKey, editId, chosenAuth)
      },
      onDismiss = {
        activeProviderSheet = null
        editingProviderModel = null
      },
      onSaveAndTest = { editId, modelName, rawApiKey, rawBaseUrl, chosenAuth, chosenCaps, customHeaders, onCompleted ->
        if (onSaveAndTestConfigured != null) {
          onSaveAndTestConfigured(
            editId,
            AiConnectionMode.DIRECT_API,
            modelName,
            rawApiKey,
            rawBaseUrl,
            provider.id,
            provider.protocol,
            customHeaders,
            provider.name,
            chosenAuth,
            chosenCaps,
            onCompleted,
          )
        } else {
          onSaveAndTest(
            editId,
            AiConnectionMode.DIRECT_API,
            modelName,
            rawApiKey,
            rawBaseUrl,
            provider.id,
            provider.protocol,
            customHeaders,
            onCompleted,
          )
        }
      },
    )
  }

  if (showAllProvidersSheet) {
    AllProvidersBrowserSheet(
      models = models,
      onDismiss = { showAllProvidersSheet = false },
      onSelectProvider = { chosen ->
        editingProviderModel = models.firstOrNull { it.providerId.equals(chosen.id, ignoreCase = true) }
        activeProviderSheet = chosen
      },
    )
  }

  if (showManualSheet) {
    ManualModelSheet(
      editingConfig = editingManualModel,
      isBusy = isBusy,
      isTesting = testingMode == AiConnectionMode.CUSTOM,
      onDismiss = {
        showManualSheet = false
        editingManualModel = null
      },
      onSaveAndTest = { editId, customProviderName, modelName, rawApiKey, rawBaseUrl, apiFormat, chosenAuth, chosenCaps, customHeaders, onCompleted ->
        if (onSaveAndTestConfigured != null) {
          onSaveAndTestConfigured(
            editId,
            AiConnectionMode.CUSTOM,
            modelName,
            rawApiKey,
            rawBaseUrl,
            "",
            apiFormat,
            customHeaders,
            customProviderName,
            chosenAuth,
            chosenCaps,
            onCompleted,
          )
        } else {
          onSaveAndTest(
            editId,
            AiConnectionMode.CUSTOM,
            modelName,
            rawApiKey,
            rawBaseUrl,
            "",
            apiFormat,
            customHeaders,
            onCompleted,
          )
        }
      },
    )
  }

  deleteTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      title = { Text("Delete ${target.modelName}?") },
      text = {
        Text(
          "This removes the saved ${target.resolvedProviderName.ifBlank { target.mode.label }} configuration and permanently deletes its encrypted API key from Android Keystore."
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PopularProviderCard(
  provider: AiCatalogProvider,
  modelCount: Int,
  status: AiModelConnectionStatus,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  LwflowGlassCard(
    highlightBorder = status == AiModelConnectionStatus.CONNECTED,
    onClick = onClick,
    modifier = modifier.defaultMinSize(minHeight = 136.dp).testTag("ai_provider_card_${provider.id}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        ProviderIconBadge(providerId = provider.id, sizeDp = 34)
        StatusPill(
          label = status.label,
          tone = statusPillTone(status),
        )
      }
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
          minLines = 2,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        StatusPill(label = "$modelCount models", tone = PillTone.NEUTRAL)
        provider.capabilities.firstOrNull()?.let { primaryCap ->
          StatusPill(label = primaryCap.label, tone = capabilityTone(primaryCap))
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
        if (item.providerId.isNotBlank()) {
          ProviderIconBadge(providerId = item.providerId, sizeDp = 40)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
            StatusPill(
              label = item.resolvedProviderName.ifBlank { item.mode.label },
              tone = PillTone.VIOLET,
            )
            StatusPill(label = item.resolvedProtocol.displayLabel, tone = PillTone.NEUTRAL)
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
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = item.lastErrorMessage,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(10.dp),
          )
        }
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
