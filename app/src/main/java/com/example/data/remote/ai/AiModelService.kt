package com.example.data.remote.ai

import com.example.data.security.AndroidKeystoreVault
import com.example.domain.model.AiAuthScheme
import com.example.domain.model.AiCapability
import com.example.domain.model.AiConnectionMode
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiModelConnectionStatus
import com.example.domain.model.AiProtocol
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

class NoConnectedAiModelException(
  message: String = "No connected AI model configured. Open AI Models to connect your API key and select a verified model.",
) : IllegalStateException(message)

interface AiSecretStore {
  fun storeSecret(alias: String, rawSecret: String): Boolean
  fun readSecret(alias: String): String?
  fun deleteSecret(alias: String)
}

class KeystoreAiSecretStore(
  private val vault: AndroidKeystoreVault,
) : AiSecretStore {
  override fun storeSecret(alias: String, rawSecret: String): Boolean = vault.storeSecret(alias, rawSecret)
  override fun readSecret(alias: String): String? = vault.readSecret(alias)
  override fun deleteSecret(alias: String) = vault.deleteSecret(alias)
}

data class SaveModelOutcome(
  val updatedModels: List<AiModelConfig>,
  val savedConfig: AiModelConfig?,
  val testResult: AiConnectionTestResult?,
  val validationError: String? = null,
)

class AiModelService(
  private val secretStore: AiSecretStore,
  private val adapterRouter: AiAdapterRouter = AiAdapterRouter(),
) {
  companion object {
    const val DIRECT_CONNECTION_SECRET_ALIAS = "ai_direct_connection_key"
  }

  fun readDirectConnectionKeyHint(): String? {
    val raw = secretStore.readSecret(DIRECT_CONNECTION_SECRET_ALIAS)?.trim().orEmpty()
    if (raw.isEmpty()) return null
    return AndroidKeystoreVault.maskSecret(raw)
  }

  fun clearDirectConnectionKey() {
    secretStore.deleteSecret(DIRECT_CONNECTION_SECRET_ALIAS)
  }

  suspend fun connectAndFetchDirectModels(
    rawApiKey: String,
    rawBaseUrl: String = "",
    formatOverride: AiProtocol? = null,
    authOverride: AiAuthScheme? = null,
    customHeaders: Map<String, String> = emptyMap(),
    useStoredKeyIfBlank: Boolean = true,
  ): AiModelDiscoveryResult {
    val enteredKey = rawApiKey.trim()
    val effectiveKey =
      enteredKey.ifBlank {
        if (useStoredKeyIfBlank) secretStore.readSecret(DIRECT_CONNECTION_SECRET_ALIAS)?.trim().orEmpty()
        else ""
      }
    val headersCheck = AiProviderRegistry.validateCustomHeaders(customHeaders)
    if (headersCheck.isFailure) {
      return AiModelDiscoveryResult(
        apiLabel = "Direct AI API",
        resolvedBaseUrl = rawBaseUrl.trim(),
        resolvedProtocol = formatOverride ?: AiProtocol.OPENAI_COMPATIBLE,
        resolvedAuthScheme = authOverride ?: AiAuthScheme.BEARER,
        models = emptyList(),
        usedLiveApi = false,
        errorMessage = headersCheck.exceptionOrNull()?.message ?: "Invalid custom headers.",
      )
    }
    val resolved =
      AiProviderRegistry.resolveDirectConnection(
        rawApiKey = effectiveKey,
        rawBaseUrl = rawBaseUrl,
        formatOverride = formatOverride,
        authOverride = authOverride,
      ).getOrElse { err ->
        return AiModelDiscoveryResult(
          apiLabel = "Direct AI API",
          resolvedBaseUrl = rawBaseUrl.trim(),
          resolvedProtocol = formatOverride ?: AiProtocol.OPENAI_COMPATIBLE,
          resolvedAuthScheme = authOverride ?: AiAuthScheme.BEARER,
          models = emptyList(),
          usedLiveApi = false,
          errorMessage = AiProviderRegistry.sanitizeErrorForUi(err.message ?: "Invalid API configuration.", listOfNotNull(effectiveKey.takeIf { it.isNotBlank() })),
        )
      }

    val mergedHeaders = resolved.defaultHeaders + headersCheck.getOrThrow()
    val result =
      adapterRouter.fetchAvailableModels(
        apiLabel = resolved.apiLabel,
        endpointBaseUrl = resolved.baseUrl,
        protocol = resolved.protocol,
        apiKey = effectiveKey,
        authScheme = resolved.authScheme,
        customHeaders = mergedHeaders,
      )

    if (result.usedLiveApi && result.models.isNotEmpty() && effectiveKey.isNotEmpty()) {
      secretStore.storeSecret(DIRECT_CONNECTION_SECRET_ALIAS, effectiveKey)
    }
    return result
  }

  suspend fun selectAndVerifyDirectModel(
    existingModels: List<AiModelConfig>,
    selectedModel: AiCatalogModel,
    endpointBaseUrl: String,
    protocol: AiProtocol,
    authScheme: AiAuthScheme,
    apiLabel: String,
    rawApiKey: String = "",
    customHeaders: Map<String, String> = emptyMap(),
  ): SaveModelOutcome {
    val cleanKey =
      rawApiKey.trim().ifBlank {
        secretStore.readSecret(DIRECT_CONNECTION_SECRET_ALIAS)?.trim().orEmpty()
      }
    val existingTarget =
      existingModels.firstOrNull {
        it.modelName.equals(selectedModel.id, ignoreCase = true) &&
          it.baseUrl.trimEnd('/').equals(endpointBaseUrl.trimEnd('/'), ignoreCase = true)
      }
    val outcome =
      saveAndTestModel(
        existingModels = existingModels,
        editingModelId = existingTarget?.id,
        mode = AiConnectionMode.CUSTOM,
        modelName = selectedModel.id,
        displayName = selectedModel.displayName,
        rawApiKey = cleanKey,
        rawBaseUrl = endpointBaseUrl,
        providerId = "",
        apiFormat = protocol,
        customHeaders = customHeaders,
        customProviderName = apiLabel,
        authScheme = authScheme,
        capabilities = selectedModel.capabilities,
        supportedMethods = selectedModel.supportedMethods,
      )
    if (outcome.savedConfig != null && outcome.testResult?.ok == true) {
      val savedId = outcome.savedConfig.id
      val selectedAsDefault = setDefaultModel(outcome.updatedModels, savedId).getOrElse { outcome.updatedModels }
      val updatedSaved = selectedAsDefault.firstOrNull { it.id == savedId } ?: outcome.savedConfig
      return outcome.copy(
        updatedModels = selectedAsDefault,
        savedConfig = updatedSaved,
      )
    }
    return outcome
  }

  suspend fun saveAndTestModel(
    existingModels: List<AiModelConfig>,
    editingModelId: String?,
    mode: AiConnectionMode,
    modelName: String,
    rawApiKey: String,
    rawBaseUrl: String,
    providerId: String = "",
    apiFormat: AiProtocol? = null,
    customHeaders: Map<String, String> = emptyMap(),
    customProviderName: String = "",
    authScheme: AiAuthScheme? = null,
    capabilities: Set<AiCapability>? = null,
    displayName: String = "",
    supportedMethods: List<String>? = null,
  ): SaveModelOutcome {
    val cleanModel = modelName.trim()
    val cleanDisplayName = displayName.trim().ifBlank { AiProviderRegistry.formatModelDisplayName(cleanModel) }
    val cleanKey = rawApiKey.trim()
    val cleanProviderId = providerId.trim()
    val cleanProviderLabel = customProviderName.trim()
    if (cleanModel.isEmpty()) {
      return SaveModelOutcome(
        updatedModels = existingModels,
        savedConfig = null,
        testResult = null,
        validationError = "Model ID is required.",
      )
    }

    val headersCheck = AiProviderRegistry.validateCustomHeaders(customHeaders)
    if (headersCheck.isFailure) {
      return SaveModelOutcome(
        updatedModels = existingModels,
        savedConfig = null,
        testResult = null,
        validationError = headersCheck.exceptionOrNull()?.message ?: "Invalid custom headers.",
      )
    }
    val validHeaders = headersCheck.getOrThrow()

    val existingTarget = editingModelId?.let { id -> existingModels.firstOrNull { it.id == id } }
    val chosenProtocolFallback = apiFormat ?: existingTarget?.resolvedProtocol ?: AiProtocol.OPENAI_COMPATIBLE
    val chosenAuthScheme =
      authScheme ?: existingTarget?.authScheme ?: AiProtocol.defaultAuthSchemeFor(chosenProtocolFallback)
    val requiresKey = chosenAuthScheme != AiAuthScheme.NONE

    if (requiresKey && cleanKey.isEmpty() && (existingTarget == null || !existingTarget.hasKey)) {
      return SaveModelOutcome(
        updatedModels = existingModels,
        savedConfig = null,
        testResult = null,
        validationError = "API Key is required.",
      )
    }

    val normalizedUrl: String
    val providerName: String
    val protocol: AiProtocol

    when {
      rawBaseUrl.trim().isNotEmpty() || mode == AiConnectionMode.CUSTOM -> {
        val chosenFormat = apiFormat ?: AiProtocol.OPENAI_COMPATIBLE
        val host = rawBaseUrl.trim().toHttpUrlOrNull()?.host.orEmpty()
        val allowLocal = !requiresKey || AiProviderRegistry.isLocalOrPrivateHost(host)
        val urlCheck =
          AiProviderRegistry.validateCustomEndpointUrl(
            rawUrl = rawBaseUrl,
            allowLocalHttp = allowLocal,
            stripOpenAiSuffix = chosenFormat == AiProtocol.OPENAI_COMPATIBLE,
          )
        if (urlCheck.isFailure) {
          return SaveModelOutcome(
            updatedModels = existingModels,
            savedConfig = null,
            testResult = null,
            validationError = urlCheck.exceptionOrNull()?.message ?: "Invalid Base URL.",
          )
        }
        normalizedUrl = urlCheck.getOrThrow()
        providerName = cleanProviderLabel.ifBlank { AiProviderRegistry.deriveEndpointLabel(normalizedUrl, chosenFormat) }
        protocol = chosenFormat
      }

      else -> {
        val resolved = AiProviderRegistry.resolveDirectApiProvider(cleanModel)
        if (resolved.isFailure) {
          return SaveModelOutcome(
            updatedModels = existingModels,
            savedConfig = null,
            testResult = null,
            validationError = resolved.exceptionOrNull()?.message ?: "Unsupported Direct API model.",
          )
        }
        val spec = resolved.getOrThrow()
        normalizedUrl = spec.baseUrl
        providerName = cleanProviderLabel.ifBlank { spec.providerName }
        protocol = spec.protocol
      }
    }

    val detectedCapabilities =
      capabilities?.takeIf { it.isNotEmpty() }
        ?: AiProviderRegistry.detectModelCapabilities(cleanProviderId, cleanModel)

    val effectiveSupportedMethods =
      supportedMethods
        ?: if (existingTarget != null && existingTarget.modelName.equals(cleanModel, ignoreCase = true)) {
          existingTarget.supportedMethods
        } else {
          emptyList()
        }

    val candidateDraft =
      (existingTarget ?: AiModelConfig(mode = mode, modelName = cleanModel)).copy(
        mode = mode,
        providerId = cleanProviderId,
        modelName = cleanModel,
        displayName = cleanDisplayName,
        baseUrl = normalizedUrl,
        resolvedProviderName = providerName,
        resolvedProtocol = protocol,
        authScheme = chosenAuthScheme,
        capabilities = detectedCapabilities,
        supportedMethods = effectiveSupportedMethods,
        customHeaders = validHeaders,
      )

    val duplicate =
      existingModels.firstOrNull {
        it.id != candidateDraft.id && it.duplicateSignature() == candidateDraft.duplicateSignature()
      }
    if (duplicate != null) {
      return SaveModelOutcome(
        updatedModels = existingModels,
        savedConfig = null,
        testResult = null,
        validationError = "A configuration for '$cleanModel' on $normalizedUrl already exists.",
      )
    }

    val effectiveKey: String
    val hasStoredKey: Boolean
    if (cleanKey.isNotEmpty()) {
      if (!secretStore.storeSecret(candidateDraft.secretAlias(), cleanKey)) {
        return SaveModelOutcome(
          updatedModels = existingModels,
          savedConfig = null,
          testResult = null,
          validationError = "Unable to store API Key securely in Android Keystore.",
        )
      }
      effectiveKey = cleanKey
      hasStoredKey = true
    } else if (!requiresKey) {
      val prev = secretStore.readSecret(candidateDraft.secretAlias())?.trim().orEmpty()
      effectiveKey = prev
      hasStoredKey = prev.isNotEmpty()
    } else {
      effectiveKey = secretStore.readSecret(candidateDraft.secretAlias())?.trim().orEmpty()
      hasStoredKey = effectiveKey.isNotEmpty()
    }

    if (requiresKey && effectiveKey.isEmpty()) {
      return SaveModelOutcome(
        updatedModels = existingModels,
        savedConfig = null,
        testResult = null,
        validationError = "Stored API Key is unavailable. Please re-enter your API Key.",
      )
    }

    val testResult = adapterRouter.testConnection(candidateDraft, effectiveKey)
    val shouldBeActive = testResult.ok
    val hasOtherDefault = existingModels.any { it.id != candidateDraft.id && it.isDefault && it.isUsableForInference }
    val shouldBeDefault =
      when {
        !testResult.ok -> false
        existingTarget?.isDefault == true -> true
        !hasOtherDefault -> true
        else -> false
      }

    val finalConfig =
      candidateDraft.copy(
        hasKey = hasStoredKey,
        maskedKeyHint = if (effectiveKey.isNotEmpty()) AndroidKeystoreVault.maskSecret(effectiveKey) else "",
        status = if (testResult.ok) AiModelConnectionStatus.CONNECTED else AiModelConnectionStatus.FAILED,
        isActive = shouldBeActive,
        isDefault = shouldBeDefault,
        lastResponseTimeMs = testResult.responseTimeMs,
        lastTestedEpochMs = testResult.testedAtEpochMs,
        lastErrorMessage = if (testResult.ok) null else testResult.errorMessage,
      )

    val nextList =
      if (existingTarget != null) {
        existingModels.map { item ->
          when {
            item.id == finalConfig.id -> finalConfig
            shouldBeDefault -> item.copy(isDefault = false)
            else -> item
          }
        }
      } else {
        val base =
          if (shouldBeDefault) existingModels.map { it.copy(isDefault = false) }
          else existingModels
        listOf(finalConfig) + base
      }

    return SaveModelOutcome(
      updatedModels = normalizeDefaultSelection(nextList),
      savedConfig = finalConfig,
      testResult = testResult,
    )
  }

  suspend fun testExistingModel(
    existingModels: List<AiModelConfig>,
    modelId: String,
  ): SaveModelOutcome {
    val target =
      existingModels.firstOrNull { it.id == modelId }
        ?: return SaveModelOutcome(existingModels, null, null, "Model configuration not found.")

    val key = secretStore.readSecret(target.secretAlias())?.trim().orEmpty()
    if (target.requiresApiKey && key.isEmpty()) {
      val failed =
        target.copy(
          hasKey = false,
          maskedKeyHint = "",
          status = AiModelConnectionStatus.FAILED,
          isActive = false,
          isDefault = false,
          lastErrorMessage = "No API Key found in Keystore. Reconnect your API key to restore credentials.",
          lastTestedEpochMs = System.currentTimeMillis(),
        )
      return SaveModelOutcome(
        updatedModels = normalizeDefaultSelection(existingModels.map { if (it.id == modelId) failed else it }),
        savedConfig = failed,
        testResult =
          AiConnectionTestResult(
            ok = false,
            httpStatusCode = 0,
            responseTimeMs = 0L,
            testedAtEpochMs = failed.lastTestedEpochMs,
            errorMessage = failed.lastErrorMessage,
          ),
      )
    }

    val testResult = adapterRouter.testConnection(target, key)
    val hasOtherDefault = existingModels.any { it.id != target.id && it.isDefault && it.isUsableForInference }
    val nextActive = testResult.ok
    val nextDefault = if (testResult.ok) (target.isDefault || !hasOtherDefault) else false

    val updatedTarget =
      target.copy(
        hasKey = key.isNotEmpty(),
        maskedKeyHint = if (key.isNotEmpty()) AndroidKeystoreVault.maskSecret(key) else "",
        status = if (testResult.ok) AiModelConnectionStatus.CONNECTED else AiModelConnectionStatus.FAILED,
        isActive = nextActive,
        isDefault = nextDefault,
        lastResponseTimeMs = testResult.responseTimeMs,
        lastTestedEpochMs = testResult.testedAtEpochMs,
        lastErrorMessage = if (testResult.ok) null else testResult.errorMessage,
      )

    val nextList =
      existingModels.map { item ->
        when {
          item.id == updatedTarget.id -> updatedTarget
          nextDefault -> item.copy(isDefault = false)
          else -> item
        }
      }
    return SaveModelOutcome(
      updatedModels = normalizeDefaultSelection(nextList),
      savedConfig = updatedTarget,
      testResult = testResult,
    )
  }

  fun disconnectModel(
    existingModels: List<AiModelConfig>,
    modelId: String,
  ): List<AiModelConfig> {
    val target = existingModels.firstOrNull { it.id == modelId } ?: return existingModels
    secretStore.deleteSecret(target.secretAlias())
    val updated =
      existingModels.map { item ->
        if (item.id == modelId) {
          item.copy(
            hasKey = false,
            maskedKeyHint = "",
            isActive = false,
            isDefault = false,
            status = AiModelConnectionStatus.DISCONNECTED,
            lastErrorMessage = null,
          )
        } else {
          item
        }
      }
    return normalizeDefaultSelection(updated)
  }

  fun deleteModel(
    existingModels: List<AiModelConfig>,
    modelId: String,
  ): List<AiModelConfig> {
    val target = existingModels.firstOrNull { it.id == modelId } ?: return existingModels
    secretStore.deleteSecret(target.secretAlias())
    return normalizeDefaultSelection(existingModels.filterNot { it.id == modelId })
  }

  fun setDefaultModel(
    existingModels: List<AiModelConfig>,
    modelId: String,
  ): Result<List<AiModelConfig>> {
    val target =
      existingModels.firstOrNull { it.id == modelId }
        ?: return Result.failure(IllegalArgumentException("Model not found."))
    if (!target.isVerifiedConnected) {
      return Result.failure(IllegalStateException("Test and connect '${target.effectiveDisplayName}' before setting it as default."))
    }
    val updated =
      existingModels.map { item ->
        if (item.id == modelId) item.copy(isDefault = true, isActive = true)
        else item.copy(isDefault = false)
      }
    return Result.success(updated)
  }

  fun setModelActive(
    existingModels: List<AiModelConfig>,
    modelId: String,
    active: Boolean,
  ): Result<List<AiModelConfig>> {
    val target =
      existingModels.firstOrNull { it.id == modelId }
        ?: return Result.failure(IllegalArgumentException("Model not found."))
    if (active && !target.isVerifiedConnected) {
      return Result.failure(IllegalStateException("Verify '${target.effectiveDisplayName}' via connection test before activating."))
    }
    val updated =
      existingModels.map { item ->
        if (item.id == modelId) {
          item.copy(
            isActive = active,
            isDefault = if (active) item.isDefault else false,
          )
        } else {
          item
        }
      }
    return Result.success(normalizeDefaultSelection(updated))
  }

  fun resolveUsableModel(
    models: List<AiModelConfig>,
    preferredIdOrName: String? = null,
    requiredCapability: AiCapability? = null,
    strictCapabilityMatch: Boolean = false,
    strictPreferenceMatch: Boolean = false,
  ): Result<AiModelConfig> {
    val cleanPref = preferredIdOrName?.trim().orEmpty()
    val usable = models.filter { it.isUsableForInference }
    if (usable.isEmpty()) {
      return Result.failure(NoConnectedAiModelException())
    }
    val hasExplicitCapable =
      requiredCapability?.let { capability ->
        usable.any { it.supports(capability) }
      } == true
    val capabilityFiltered =
      if (requiredCapability != null && usable.any { it.supports(requiredCapability) }) {
        usable.filter { it.supports(requiredCapability) }
      } else {
        usable
      }
    val matched =
      if (cleanPref.isNotEmpty()) {
        capabilityFiltered.firstOrNull { it.id == cleanPref }
          ?: capabilityFiltered.firstOrNull { it.modelName.equals(cleanPref, ignoreCase = true) }
          ?: if (!strictCapabilityMatch || !hasExplicitCapable) {
            usable.firstOrNull { it.id == cleanPref }
              ?: usable.firstOrNull { it.modelName.equals(cleanPref, ignoreCase = true) }
          } else {
            null
          }
      } else {
        null
      }
    if (strictPreferenceMatch && cleanPref.isNotEmpty() && matched == null) {
      return Result.failure(
        NoConnectedAiModelException(
          "Selected model '$cleanPref' is not connected or verified for this task. Open AI Models to select a verified model."
        )
      )
    }
    return Result.success(
      matched
        ?: capabilityFiltered.firstOrNull { it.isDefault }
        ?: capabilityFiltered.first()
    )
  }

  fun hasStoredSecret(config: AiModelConfig): Boolean {
    if (!config.requiresApiKey) return true
    return !secretStore.readSecret(config.secretAlias())?.trim().isNullOrEmpty()
  }

  fun readMaskedSecretHint(config: AiModelConfig): String {
    val raw = secretStore.readSecret(config.secretAlias())?.trim().orEmpty()
    return if (raw.isEmpty()) config.maskedKeyHint else AndroidKeystoreVault.maskSecret(raw)
  }

  suspend fun generateWithConfiguredModel(
    models: List<AiModelConfig>,
    preferredIdOrName: String? = null,
    systemPrompt: String,
    messages: List<AiChatTurn>,
    temperature: Float = 0.7f,
    maxTokens: Int = 2048,
    expectJson: Boolean = false,
    responseJsonSchema: org.json.JSONObject? = null,
    strictModelMatch: Boolean = false,
    options: AiGenerationOptions = AiGenerationOptions(),
    requiredCapability: AiCapability = AiCapability.CHAT,
  ): Result<AiGenerationResponse> {
    val capable =
      models.filter {
        it.isUsableForInference &&
          (if (requiredCapability == AiCapability.CHAT) it.isChatCapable else it.supports(requiredCapability))
      }.ifEmpty { models }
    val resolved =
      resolveUsableModel(
        models = capable,
        preferredIdOrName = preferredIdOrName,
        requiredCapability = requiredCapability,
        strictCapabilityMatch = true,
        strictPreferenceMatch = strictModelMatch,
      ).getOrElse { return Result.failure(it) }
    if (!resolved.supports(requiredCapability) && !(requiredCapability == AiCapability.CHAT && resolved.isChatCapable)) {
      return Result.failure(
        NoConnectedAiModelException(
          "Selected model '${resolved.modelName}' does not support ${requiredCapability.label}."
        )
      )
    }
    val apiKey = secretStore.readSecret(resolved.secretAlias())?.trim().orEmpty()
    if (resolved.requiresApiKey && apiKey.isEmpty()) {
      return Result.failure(
        NoConnectedAiModelException("API Key for '${resolved.modelName}' is missing. Reconnect it in AI Models.")
      )
    }
    return adapterRouter.generateText(
      config = resolved,
      apiKey = apiKey,
      systemPrompt = systemPrompt,
      messages = messages,
      temperature = temperature,
      maxTokens = maxTokens,
      expectJson = expectJson,
      responseJsonSchema = responseJsonSchema,
      options = options,
    )
  }

  suspend fun generateImageWithConfiguredModel(
    models: List<AiModelConfig>,
    preferredIdOrName: String? = null,
    prompt: String,
    aspectRatio: String = "1:1",
    size: String = "1024x1024",
    modelOverride: String? = null,
  ): Result<AiGeneratedImageResult> {
    val imageCandidates =
      models.filter {
        it.isUsableForInference &&
          (it.supports(AiCapability.IMAGE) ||
            it.resolvedProtocol in setOf(AiProtocol.GOOGLE_GEMINI, AiProtocol.GOOGLE_AI_STUDIO, AiProtocol.OPENAI_COMPATIBLE))
      }.ifEmpty { models }
    val resolved =
      resolveUsableModel(
        models = imageCandidates,
        preferredIdOrName = preferredIdOrName,
        requiredCapability = AiCapability.IMAGE,
        strictCapabilityMatch = true,
      ).getOrElse { return Result.failure(it) }
    val apiKey = secretStore.readSecret(resolved.secretAlias())?.trim().orEmpty()
    if (resolved.requiresApiKey && apiKey.isEmpty()) {
      return Result.failure(
        NoConnectedAiModelException("API Key for '${resolved.modelName}' is missing. Reconnect it in AI Models.")
      )
    }
    return adapterRouter.generateImage(
      config = resolved,
      apiKey = apiKey,
      prompt = prompt,
      aspectRatio = aspectRatio,
      size = size,
      modelOverride = modelOverride,
    )
  }

  suspend fun startVideoWithConfiguredModel(
    models: List<AiModelConfig>,
    preferredIdOrName: String? = null,
    prompt: String,
    aspectRatio: String = "16:9",
    durationSeconds: Int = 5,
    modelOverride: String? = null,
  ): Result<AiVideoJobResult> {
    val videoCandidates =
      models.filter {
        it.isUsableForInference &&
          (it.supports(AiCapability.VIDEO) ||
            it.resolvedProtocol in setOf(AiProtocol.GOOGLE_GEMINI, AiProtocol.GOOGLE_AI_STUDIO))
      }.ifEmpty { models }
    val resolved =
      resolveUsableModel(
        models = videoCandidates,
        preferredIdOrName = preferredIdOrName,
        requiredCapability = AiCapability.VIDEO,
        strictCapabilityMatch = true,
      ).getOrElse { return Result.failure(it) }
    val apiKey = secretStore.readSecret(resolved.secretAlias())?.trim().orEmpty()
    if (resolved.requiresApiKey && apiKey.isEmpty()) {
      return Result.failure(
        NoConnectedAiModelException("API Key for '${resolved.modelName}' is missing. Reconnect it in AI Models.")
      )
    }
    return adapterRouter.startVideoGeneration(
      config = resolved,
      apiKey = apiKey,
      prompt = prompt,
      aspectRatio = aspectRatio,
      durationSeconds = durationSeconds,
      modelOverride = modelOverride,
    )
  }

  suspend fun pollVideoWithConfiguredModel(
    models: List<AiModelConfig>,
    preferredIdOrName: String? = null,
    operationName: String,
  ): Result<AiVideoJobResult> {
    val resolved =
      resolveUsableModel(
        models = models,
        preferredIdOrName = preferredIdOrName,
        requiredCapability = AiCapability.VIDEO,
        strictCapabilityMatch = true,
      ).getOrElse { return Result.failure(it) }
    val apiKey = secretStore.readSecret(resolved.secretAlias())?.trim().orEmpty()
    return adapterRouter.pollVideoGeneration(
      config = resolved,
      apiKey = apiKey,
      operationName = operationName,
    )
  }

  private fun normalizeDefaultSelection(list: List<AiModelConfig>): List<AiModelConfig> {
    val usableIds = list.filter { it.isUsableForInference }.map { it.id }
    if (usableIds.isEmpty()) {
      return list.map { if (it.isDefault) it.copy(isDefault = false) else it }
    }
    val currentDefaultId = list.firstOrNull { it.isDefault && it.isUsableForInference }?.id ?: usableIds.first()
    return list.map { item ->
      val shouldBeDefault = item.id == currentDefaultId
      if (item.isDefault != shouldBeDefault) item.copy(isDefault = shouldBeDefault) else item
    }
  }
}
