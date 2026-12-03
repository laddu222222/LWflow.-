package com.example.data.remote.ai

import com.example.data.security.AndroidKeystoreVault
import com.example.domain.model.AiAuthScheme
import com.example.domain.model.AiCapability
import com.example.domain.model.AiConnectionMode
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiModelConnectionStatus
import com.example.domain.model.AiProtocol

class NoConnectedAiModelException(
  message: String = "No connected AI model configured. Open AI Models to connect and test a model.",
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
  suspend fun fetchProviderModels(
    providerId: String,
    rawBaseUrl: String = "",
    rawApiKey: String = "",
    editingModelId: String? = null,
    existingModels: List<AiModelConfig> = emptyList(),
    authScheme: AiAuthScheme? = null,
    customHeaders: Map<String, String> = emptyMap(),
  ): AiModelDiscoveryResult {
    val provider =
      AiProviderRegistry.findProviderById(providerId)
        ?: return AiModelDiscoveryResult(providerId = providerId, models = emptyList(), usedLiveApi = false, errorMessage = "Unknown provider.")
    val cleanKey =
      rawApiKey.trim().ifBlank {
        editingModelId?.let { id ->
          existingModels.firstOrNull { it.id == id }?.let { secretStore.readSecret(it.secretAlias())?.trim() }
        }.orEmpty()
      }
    val validHeaders = AiProviderRegistry.validateCustomHeaders(customHeaders).getOrElse { emptyMap() }
    return adapterRouter.fetchAvailableModels(
      provider = provider,
      endpointBaseUrl = rawBaseUrl.trim().ifBlank { provider.defaultBaseUrl },
      apiKey = cleanKey,
      authScheme = authScheme ?: provider.authScheme,
      customHeaders = provider.defaultHeaders + validHeaders,
    )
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
  ): SaveModelOutcome {
    val cleanModel = modelName.trim()
    val cleanKey = rawApiKey.trim()
    val cleanProviderId = providerId.trim()
    val cleanProviderLabel = customProviderName.trim()
    if (cleanModel.isEmpty()) {
      return SaveModelOutcome(
        updatedModels = existingModels,
        savedConfig = null,
        testResult = null,
        validationError = "Model Name is required.",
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
    val catalogProvider = AiProviderRegistry.findProviderById(cleanProviderId)
    val chosenAuthScheme =
      authScheme ?: catalogProvider?.authScheme ?: AiProtocol.defaultAuthSchemeFor(apiFormat ?: AiProtocol.OPENAI_COMPATIBLE)
    val requiresKey =
      when {
        chosenAuthScheme == AiAuthScheme.NONE -> false
        catalogProvider != null -> catalogProvider.requiresApiKey
        else -> true
      }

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
      catalogProvider != null -> {
        val candidateUrl = rawBaseUrl.trim().ifBlank { catalogProvider.defaultBaseUrl }
        val urlCheck =
          AiProviderRegistry.validateCustomEndpointUrl(
            rawUrl = candidateUrl,
            allowLocalHttp = catalogProvider.id == "ollama" || catalogProvider.allowCustomBaseUrl || !requiresKey,
            stripOpenAiSuffix = catalogProvider.protocol == AiProtocol.OPENAI_COMPATIBLE,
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
        providerName = catalogProvider.name
        protocol = catalogProvider.protocol
      }

      mode == AiConnectionMode.CUSTOM -> {
        val chosenFormat = apiFormat ?: AiProtocol.OPENAI_COMPATIBLE
        val urlCheck =
          AiProviderRegistry.validateCustomEndpointUrl(
            rawUrl = rawBaseUrl,
            allowLocalHttp = !requiresKey,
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
        providerName =
          cleanProviderLabel.ifBlank {
            when (chosenFormat) {
              AiProtocol.OPENAI_COMPATIBLE -> "Manual OpenAI-Compatible"
              AiProtocol.ANTHROPIC_MESSAGES -> "Manual Anthropic-Compatible"
              AiProtocol.CUSTOM_REST -> "Manual Custom REST"
              else -> chosenFormat.displayLabel
            }
          }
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
        providerName = spec.providerName
        protocol = spec.protocol
      }
    }

    val detectedCapabilities =
      capabilities?.takeIf { it.isNotEmpty() }
        ?: AiProviderRegistry.detectModelCapabilities(catalogProvider?.id ?: cleanProviderId, cleanModel)

    val candidateDraft =
      (existingTarget ?: AiModelConfig(mode = mode, modelName = cleanModel)).copy(
        mode = mode,
        providerId = catalogProvider?.id ?: cleanProviderId,
        modelName = cleanModel,
        baseUrl = normalizedUrl,
        resolvedProviderName = providerName,
        resolvedProtocol = protocol,
        authScheme = chosenAuthScheme,
        capabilities = detectedCapabilities,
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
        validationError = "A configuration for '$cleanModel' on $providerName already exists.",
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
          lastErrorMessage = "No API Key found in Keystore. Edit or reconnect to provide an API Key.",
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
      return Result.failure(IllegalStateException("Test and connect '${target.modelName}' before setting it as default."))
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
      return Result.failure(IllegalStateException("Connect '${target.modelName}' via Save & Test before activating."))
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
  ): Result<AiModelConfig> {
    val cleanPref = preferredIdOrName?.trim().orEmpty()
    val usable = models.filter { it.isUsableForInference }
    if (usable.isEmpty()) {
      return Result.failure(NoConnectedAiModelException())
    }
    val hasExplicitCapable = requiredCapability != null && usable.any { it.supports(requiredCapability) }
    val capabilityFiltered =
      if (hasExplicitCapable) {
        usable.filter { it.supports(requiredCapability!!) }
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
    return Result.success(
      matched
        ?: capabilityFiltered.firstOrNull { it.isDefault }
        ?: capabilityFiltered.first()
    )
  }

  suspend fun generateWithConfiguredModel(
    models: List<AiModelConfig>,
    preferredIdOrName: String? = null,
    systemPrompt: String,
    messages: List<AiChatTurn>,
    temperature: Float = 0.7f,
    maxTokens: Int = 2048,
    expectJson: Boolean = false,
  ): Result<AiGenerationResponse> {
    val chatUsable = models.filter { it.isUsableForInference && it.isChatCapable }.ifEmpty { models }
    val resolved = resolveUsableModel(chatUsable, preferredIdOrName, AiCapability.CHAT).getOrElse { return Result.failure(it) }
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
