package com.example.data.remote.ai

import com.example.domain.model.AiAuthScheme
import com.example.domain.model.AiCapability
import com.example.domain.model.AiProtocol
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

data class AiModelDiscoveryResult(
  val providerId: String,
  val models: List<AiCatalogModel>,
  val usedLiveApi: Boolean,
  val errorMessage: String? = null,
)

internal class AiModelDiscoveryClient(
  private val httpClient: OkHttpClient,
) {
  suspend fun fetchAvailableModels(
    provider: AiCatalogProvider,
    endpointBaseUrl: String,
    apiKey: String,
    authScheme: AiAuthScheme = provider.authScheme,
    customHeaders: Map<String, String> = provider.defaultHeaders,
  ): AiModelDiscoveryResult =
    withContext(Dispatchers.IO) {
      val cleanKey = apiKey.trim()
      val secrets = listOfNotNull(cleanKey.takeIf { it.isNotBlank() })
      if (!provider.supportsDynamicDiscovery) {
        return@withContext AiModelDiscoveryResult(
          providerId = provider.id,
          models = provider.verifiedModels,
          usedLiveApi = false,
          errorMessage = null,
        )
      }
      if (provider.requiresApiKey && cleanKey.isEmpty()) {
        return@withContext AiModelDiscoveryResult(
          providerId = provider.id,
          models = provider.verifiedModels,
          usedLiveApi = false,
          errorMessage = "Enter your ${provider.apiKeyLabel} to load live models from ${provider.name}.",
        )
      }

      val allowLocal = provider.id == "ollama" || provider.allowCustomBaseUrl
      val validBaseUrl =
        AiProviderRegistry.validateCustomEndpointUrl(
          rawUrl = endpointBaseUrl.ifBlank { provider.defaultBaseUrl },
          allowLocalHttp = allowLocal,
          stripOpenAiSuffix = provider.protocol == AiProtocol.OPENAI_COMPATIBLE,
        ).getOrElse { err ->
          return@withContext AiModelDiscoveryResult(
            providerId = provider.id,
            models = provider.verifiedModels,
            usedLiveApi = false,
            errorMessage = AiProviderRegistry.sanitizeErrorForUi(err.message ?: "Invalid Base URL", secrets),
          )
        }

      try {
        withTimeout(18_000L) {
          val mergedHeaders = buildMap {
            putAll(provider.defaultHeaders)
            putAll(customHeaders)
          }
          val liveModelsResult =
            when (provider.protocol) {
              AiProtocol.OPENAI_COMPATIBLE ->
                fetchOpenAiCompatibleModels(provider, validBaseUrl, cleanKey, authScheme, mergedHeaders, secrets)
              AiProtocol.ANTHROPIC_MESSAGES ->
                fetchAnthropicModels(provider, validBaseUrl, cleanKey, mergedHeaders, secrets)
              AiProtocol.GOOGLE_GEMINI,
              AiProtocol.GOOGLE_AI_STUDIO ->
                fetchGoogleModels(provider, validBaseUrl, cleanKey, mergedHeaders, secrets)
              AiProtocol.COHERE_CHAT ->
                fetchCohereModels(provider, validBaseUrl, cleanKey, mergedHeaders, secrets)
              AiProtocol.ELEVENLABS ->
                fetchElevenLabsModels(provider, validBaseUrl, cleanKey, mergedHeaders, secrets)
              AiProtocol.DEEPGRAM ->
                fetchDeepgramModels(provider, validBaseUrl, cleanKey, mergedHeaders, secrets)
              AiProtocol.REPLICATE ->
                fetchReplicateModels(provider, validBaseUrl, cleanKey, mergedHeaders, secrets)
              AiProtocol.CARTESIA ->
                fetchCartesiaModels(provider, validBaseUrl, cleanKey, mergedHeaders, secrets)
              else -> Result.success(provider.verifiedModels)
            }

          liveModelsResult.fold(
            onSuccess = { fetched ->
              val deduped = mergeVerifiedAndDiscovered(provider, fetched)
              AiModelDiscoveryResult(
                providerId = provider.id,
                models = deduped,
                usedLiveApi = true,
              )
            },
            onFailure = { err ->
              AiModelDiscoveryResult(
                providerId = provider.id,
                models = provider.verifiedModels,
                usedLiveApi = false,
                errorMessage = AiProviderRegistry.sanitizeErrorForUi(err.message ?: "Unable to fetch models", secrets),
              )
            },
          )
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        AiModelDiscoveryResult(
          providerId = provider.id,
          models = provider.verifiedModels,
          usedLiveApi = false,
          errorMessage = AiProviderRegistry.sanitizeErrorForUi(e.localizedMessage ?: "Failed fetching model catalog", secrets),
        )
      }
    }

  private fun mergeVerifiedAndDiscovered(
    provider: AiCatalogProvider,
    discovered: List<AiCatalogModel>,
  ): List<AiCatalogModel> {
    if (discovered.isEmpty()) return provider.verifiedModels
    val byId = linkedMapOf<String, AiCatalogModel>()
    discovered.forEach { m ->
      if (m.id.isNotBlank()) byId.putIfAbsent(m.id.lowercase(), m)
    }
    return byId.values.toList()
  }

  private fun fetchOpenAiCompatibleModels(
    provider: AiCatalogProvider,
    baseUrl: String,
    apiKey: String,
    scheme: AiAuthScheme,
    headers: Map<String, String>,
    secrets: List<String>,
  ): Result<List<AiCatalogModel>> {
    val req =
      Request.Builder()
        .url("$baseUrl/models")
        .get()
        .header("Accept", "application/json")
        .applyAuthScheme(scheme, apiKey, headers)
        .applyExtraHeaders(headers)
        .build()
    httpClient.newCall(req).execute().use { resp ->
      val raw = resp.body?.string().orEmpty()
      if (resp.isSuccessful) {
        extractEmbeddedJsonError(raw, secrets)?.let { return Result.failure(IllegalStateException(it)) }
        val root = runCatching { JSONObject(raw) }.getOrNull()
        val data = root?.optJSONArray("data") ?: root?.optJSONArray("models")
        if (data != null && data.length() > 0) {
          val parsed =
            buildList {
              for (i in 0 until data.length()) {
                val item = data.optJSONObject(i) ?: continue
                val id = item.optString("id").ifBlank { item.optString("name") }.trim()
                if (id.isEmpty() || isDeprecatedOrNoiseModel(provider.id, id)) continue
                add(
                  AiCatalogModel(
                    id = id,
                    displayName = id,
                    capabilities = AiProviderRegistry.detectModelCapabilities(provider.id, id),
                    isFromLiveDiscovery = true,
                  )
                )
              }
            }
          if (parsed.isNotEmpty()) return Result.success(parsed)
        }
        if (raw.trim().startsWith("[")) {
          val arr = runCatching { JSONArray(raw.trim()) }.getOrNull()
          if (arr != null && arr.length() > 0) {
            val parsed =
              buildList {
                for (i in 0 until arr.length()) {
                  val item = arr.optJSONObject(i) ?: continue
                  val id = item.optString("id").trim()
                  if (id.isEmpty() || isDeprecatedOrNoiseModel(provider.id, id)) continue
                  add(
                    AiCatalogModel(
                      id = id,
                      displayName = id,
                      capabilities = AiProviderRegistry.detectModelCapabilities(provider.id, id),
                      isFromLiveDiscovery = true,
                    )
                  )
                }
              }
            if (parsed.isNotEmpty()) return Result.success(parsed)
          }
        }
      } else if (!provider.id.equals("ollama", ignoreCase = true)) {
        return Result.failure(IllegalStateException(extractHttpErrorMessage(resp.code, raw, secrets)))
      }
    }

    // Ollama native /api/tags fallback
    if (provider.id.equals("ollama", ignoreCase = true)) {
      val rootBase = baseUrl.removeSuffix("/v1")
      val tagsReq = Request.Builder().url("$rootBase/api/tags").get().header("Accept", "application/json").build()
      httpClient.newCall(tagsReq).execute().use { resp ->
        val raw = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          return Result.failure(IllegalStateException(extractHttpErrorMessage(resp.code, raw, secrets)))
        }
        val modelsArr = JSONObject(raw).optJSONArray("models") ?: JSONArray()
        val parsed =
          buildList {
            for (i in 0 until modelsArr.length()) {
              val item = modelsArr.optJSONObject(i) ?: continue
              val name = item.optString("name").trim()
              if (name.isNotEmpty()) {
                add(
                  AiCatalogModel(
                    id = name,
                    displayName = name,
                    capabilities = AiProviderRegistry.detectModelCapabilities(provider.id, name),
                    isFromLiveDiscovery = true,
                  )
                )
              }
            }
          }
        return Result.success(parsed)
      }
    }

    return Result.failure(IllegalStateException("${provider.name} returned no models from /models."))
  }

  private fun fetchAnthropicModels(
    provider: AiCatalogProvider,
    baseUrl: String,
    apiKey: String,
    headers: Map<String, String>,
    secrets: List<String>,
  ): Result<List<AiCatalogModel>> {
    val req =
      Request.Builder()
        .url("$baseUrl/models?limit=50")
        .get()
        .header("Accept", "application/json")
        .header("x-api-key", apiKey)
        .header("anthropic-version", "2023-06-01")
        .applyExtraHeaders(headers)
        .build()
    return httpClient.newCall(req).execute().use { resp ->
      val raw = resp.body?.string().orEmpty()
      if (!resp.isSuccessful) {
        return Result.failure(IllegalStateException(extractHttpErrorMessage(resp.code, raw, secrets)))
      }
      extractEmbeddedJsonError(raw, secrets)?.let { return Result.failure(IllegalStateException(it)) }
      val data = JSONObject(raw).optJSONArray("data")
        ?: return Result.failure(IllegalStateException("Anthropic /models returned no data array."))
      val parsed =
        buildList {
          for (i in 0 until data.length()) {
            val item = data.optJSONObject(i) ?: continue
            val id = item.optString("id").trim()
            if (id.isEmpty() || isDeprecatedOrNoiseModel(provider.id, id)) continue
            val display = item.optString("display_name").trim().ifBlank { id }
            add(
              AiCatalogModel(
                id = id,
                displayName = display,
                capabilities = AiProviderRegistry.detectModelCapabilities(provider.id, id),
                isFromLiveDiscovery = true,
              )
            )
          }
        }
      Result.success(parsed)
    }
  }

  private fun fetchGoogleModels(
    provider: AiCatalogProvider,
    baseUrl: String,
    apiKey: String,
    headers: Map<String, String>,
    secrets: List<String>,
  ): Result<List<AiCatalogModel>> {
    val req =
      Request.Builder()
        .url("$baseUrl/models?pageSize=100")
        .get()
        .header("Accept", "application/json")
        .header("x-goog-api-key", apiKey)
        .applyExtraHeaders(headers)
        .build()
    return httpClient.newCall(req).execute().use { resp ->
      val raw = resp.body?.string().orEmpty()
      if (!resp.isSuccessful) {
        return Result.failure(IllegalStateException(extractHttpErrorMessage(resp.code, raw, secrets)))
      }
      extractEmbeddedJsonError(raw, secrets)?.let { return Result.failure(IllegalStateException(it)) }
      val models = JSONObject(raw).optJSONArray("models")
        ?: return Result.failure(IllegalStateException("Google /models returned no models array."))
      val parsed =
        buildList {
          for (i in 0 until models.length()) {
            val item = models.optJSONObject(i) ?: continue
            val rawName = item.optString("name").trim()
            val id = rawName.removePrefix("models/")
            if (id.isEmpty() || isDeprecatedOrNoiseModel(provider.id, id)) continue
            val methodsArr = item.optJSONArray("supportedGenerationMethods")
            val methods =
              buildList {
                if (methodsArr != null) {
                  for (mIdx in 0 until methodsArr.length()) {
                    add(methodsArr.optString(mIdx))
                  }
                }
              }
            if (methods.isEmpty()) continue
            val display = item.optString("displayName").trim().ifBlank { id }
            add(
              AiCatalogModel(
                id = id,
                displayName = display,
                capabilities = AiProviderRegistry.detectModelCapabilities(provider.id, id, methods),
                isFromLiveDiscovery = true,
              )
            )
          }
        }
      Result.success(parsed)
    }
  }

  private fun fetchCohereModels(
    provider: AiCatalogProvider,
    baseUrl: String,
    apiKey: String,
    headers: Map<String, String>,
    secrets: List<String>,
  ): Result<List<AiCatalogModel>> {
    val listBase = baseUrl.replace(Regex("/v2$"), "/v1")
    val req =
      Request.Builder()
        .url("$listBase/models?page_size=100")
        .get()
        .header("Accept", "application/json")
        .header("Authorization", "Bearer $apiKey")
        .applyExtraHeaders(headers)
        .build()
    return httpClient.newCall(req).execute().use { resp ->
      val raw = resp.body?.string().orEmpty()
      if (!resp.isSuccessful) {
        return Result.failure(IllegalStateException(extractHttpErrorMessage(resp.code, raw, secrets)))
      }
      val arr = JSONObject(raw).optJSONArray("models")
        ?: return Result.failure(IllegalStateException("Cohere /models returned no models array."))
      val parsed =
        buildList {
          for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val id = item.optString("name").trim()
            if (id.isEmpty() || isDeprecatedOrNoiseModel(provider.id, id)) continue
            val endpointsArr = item.optJSONArray("endpoints")
            val endpoints =
              buildList {
                if (endpointsArr != null) {
                  for (eIdx in 0 until endpointsArr.length()) add(endpointsArr.optString(eIdx))
                }
              }
            val caps = AiProviderRegistry.detectModelCapabilities(provider.id, id, endpoints)
            add(AiCatalogModel(id = id, displayName = id, capabilities = caps, isFromLiveDiscovery = true))
          }
        }
      Result.success(parsed)
    }
  }

  private fun fetchElevenLabsModels(
    provider: AiCatalogProvider,
    baseUrl: String,
    apiKey: String,
    headers: Map<String, String>,
    secrets: List<String>,
  ): Result<List<AiCatalogModel>> {
    val req =
      Request.Builder()
        .url("$baseUrl/models")
        .get()
        .header("Accept", "application/json")
        .header("xi-api-key", apiKey)
        .applyExtraHeaders(headers)
        .build()
    return httpClient.newCall(req).execute().use { resp ->
      val raw = resp.body?.string().orEmpty()
      if (!resp.isSuccessful) {
        return Result.failure(IllegalStateException(extractHttpErrorMessage(resp.code, raw, secrets)))
      }
      val arr = runCatching { JSONArray(raw.trim()) }.getOrNull()
        ?: return Result.failure(IllegalStateException("ElevenLabs /models did not return a JSON array."))
      val parsed =
        buildList {
          for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val id = item.optString("model_id").trim()
            if (id.isEmpty()) continue
            val label = item.optString("name").trim().ifBlank { id }
            add(AiCatalogModel(id = id, displayName = label, capabilities = setOf(AiCapability.AUDIO), isFromLiveDiscovery = true))
          }
        }
      Result.success(parsed)
    }
  }

  private fun fetchDeepgramModels(
    provider: AiCatalogProvider,
    baseUrl: String,
    apiKey: String,
    headers: Map<String, String>,
    secrets: List<String>,
  ): Result<List<AiCatalogModel>> {
    val req =
      Request.Builder()
        .url("$baseUrl/models")
        .get()
        .header("Accept", "application/json")
        .header("Authorization", "Token $apiKey")
        .applyExtraHeaders(headers)
        .build()
    return httpClient.newCall(req).execute().use { resp ->
      val raw = resp.body?.string().orEmpty()
      if (!resp.isSuccessful) {
        return Result.failure(IllegalStateException(extractHttpErrorMessage(resp.code, raw, secrets)))
      }
      val root = JSONObject(raw)
      val seen = linkedSetOf<String>()
      val parsed = mutableListOf<AiCatalogModel>()
      listOf("stt", "tts").forEach { key ->
        val arr = root.optJSONArray(key) ?: return@forEach
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val id = obj.optString("canonical_name").ifBlank { obj.optString("name") }.trim()
          if (id.isNotEmpty() && seen.add(id)) {
            parsed += AiCatalogModel(id = id, displayName = id, capabilities = setOf(AiCapability.AUDIO), isFromLiveDiscovery = true)
          }
        }
      }
      if (parsed.isEmpty()) Result.success(provider.verifiedModels) else Result.success(parsed)
    }
  }

  private fun fetchReplicateModels(
    provider: AiCatalogProvider,
    baseUrl: String,
    apiKey: String,
    headers: Map<String, String>,
    secrets: List<String>,
  ): Result<List<AiCatalogModel>> {
    val req =
      Request.Builder()
        .url("$baseUrl/models")
        .get()
        .header("Accept", "application/json")
        .header("Authorization", "Bearer $apiKey")
        .applyExtraHeaders(headers)
        .build()
    return httpClient.newCall(req).execute().use { resp ->
      val raw = resp.body?.string().orEmpty()
      if (!resp.isSuccessful) {
        return Result.failure(IllegalStateException(extractHttpErrorMessage(resp.code, raw, secrets)))
      }
      val arr = JSONObject(raw).optJSONArray("results") ?: JSONArray()
      val parsed =
        buildList {
          for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val owner = item.optString("owner").trim()
            val name = item.optString("name").trim()
            if (owner.isNotEmpty() && name.isNotEmpty()) {
              val fullId = "$owner/$name"
              add(
                AiCatalogModel(
                  id = fullId,
                  displayName = fullId,
                  capabilities = AiProviderRegistry.detectModelCapabilities(provider.id, fullId),
                  isFromLiveDiscovery = true,
                )
              )
            }
          }
        }
      Result.success(if (parsed.isEmpty()) provider.verifiedModels else parsed)
    }
  }

  private fun fetchCartesiaModels(
    provider: AiCatalogProvider,
    baseUrl: String,
    apiKey: String,
    headers: Map<String, String>,
    secrets: List<String>,
  ): Result<List<AiCatalogModel>> {
    // Verify API key against /voices and return verified Cartesia Sonic models
    val req =
      Request.Builder()
        .url("$baseUrl/voices")
        .get()
        .header("Accept", "application/json")
        .header("x-api-key", apiKey)
        .applyExtraHeaders(headers)
        .build()
    return httpClient.newCall(req).execute().use { resp ->
      val raw = resp.body?.string().orEmpty()
      if (!resp.isSuccessful) {
        return Result.failure(IllegalStateException(extractHttpErrorMessage(resp.code, raw, secrets)))
      }
      Result.success(provider.verifiedModels.map { it.copy(isFromLiveDiscovery = true) })
    }
  }

  private fun isDeprecatedOrNoiseModel(providerId: String, modelId: String): Boolean {
    val lower = modelId.lowercase()
    if (lower.startsWith("ft:") || lower.contains("realtime") || lower.contains("audio-preview")) {
      return false
    }
    return when (providerId.lowercase()) {
      "openai" ->
        lower.contains("davinci") || lower.contains("babbage") || lower.contains("curie") ||
          lower.contains("ada") || lower == "dall-e-2" || lower == "dall-e-3" || lower.contains("moderation")
      "gemini", "google_ai_studio" ->
        lower.startsWith("gemini-1.0") || lower.startsWith("chat-bison") || lower.startsWith("text-bison") ||
          lower == "aqa" || lower == "embedding-001"
      "anthropic" ->
        lower.startsWith("claude-2") || lower.startsWith("claude-instant") ||
          lower.startsWith("claude-3-opus-2024") || lower.endsWith("-latest")
      else -> false
    }
  }
}
