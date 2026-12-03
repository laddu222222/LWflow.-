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
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

data class AiModelDiscoveryResult(
  val apiLabel: String,
  val resolvedBaseUrl: String,
  val resolvedProtocol: AiProtocol,
  val resolvedAuthScheme: AiAuthScheme,
  val models: List<AiCatalogModel>,
  val usedLiveApi: Boolean,
  val errorMessage: String? = null,
  val latencyMs: Long = 0L,
)

internal class AiModelDiscoveryClient(
  private val httpClient: OkHttpClient,
) {
  /**
   * Connects directly to the resolved live API endpoint and fetches the complete
   * list of available models accessible through that API key.
   * Never falls back to hardcoded models and never displays unavailable/unverified models.
   */
  suspend fun fetchModelsDirect(
    apiLabel: String,
    endpointBaseUrl: String,
    protocol: AiProtocol,
    apiKey: String,
    authScheme: AiAuthScheme,
    customHeaders: Map<String, String> = emptyMap(),
  ): AiModelDiscoveryResult =
    withContext(Dispatchers.IO) {
      val startedAt = System.currentTimeMillis()
      val cleanKey = apiKey.trim()
      val secrets = listOfNotNull(cleanKey.takeIf { it.isNotBlank() })

      if (authScheme != AiAuthScheme.NONE && cleanKey.isEmpty()) {
        return@withContext AiModelDiscoveryResult(
          apiLabel = apiLabel,
          resolvedBaseUrl = endpointBaseUrl,
          resolvedProtocol = protocol,
          resolvedAuthScheme = authScheme,
          models = emptyList(),
          usedLiveApi = false,
          errorMessage = "API Key is required.",
        )
      }

      try {
        withTimeout(25_000L) {
          val liveModelsResult =
            when (protocol) {
              AiProtocol.OPENAI_COMPATIBLE ->
                fetchOpenAiCompatibleModels(endpointBaseUrl, cleanKey, authScheme, customHeaders, secrets)
              AiProtocol.ANTHROPIC_MESSAGES ->
                fetchAnthropicModels(endpointBaseUrl, cleanKey, customHeaders, secrets)
              AiProtocol.GOOGLE_GEMINI,
              AiProtocol.GOOGLE_AI_STUDIO ->
                fetchGoogleModels(endpointBaseUrl, cleanKey, customHeaders, secrets)
              AiProtocol.COHERE_CHAT ->
                fetchCohereModels(endpointBaseUrl, cleanKey, customHeaders, secrets)
              AiProtocol.ELEVENLABS ->
                fetchElevenLabsModels(endpointBaseUrl, cleanKey, customHeaders, secrets)
              AiProtocol.DEEPGRAM ->
                fetchDeepgramModels(endpointBaseUrl, cleanKey, customHeaders, secrets)
              AiProtocol.REPLICATE ->
                fetchReplicateModels(endpointBaseUrl, cleanKey, customHeaders, secrets)
              else ->
                fetchOpenAiCompatibleModels(endpointBaseUrl, cleanKey, authScheme, customHeaders, secrets)
            }

          val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
          liveModelsResult.fold(
            onSuccess = { fetched ->
              val deduped = dedupeLiveModels(fetched)
              if (deduped.isEmpty()) {
                AiModelDiscoveryResult(
                  apiLabel = apiLabel,
                  resolvedBaseUrl = endpointBaseUrl,
                  resolvedProtocol = protocol,
                  resolvedAuthScheme = authScheme,
                  models = emptyList(),
                  usedLiveApi = false,
                  errorMessage = "No available models were returned for this API key.",
                  latencyMs = elapsed,
                )
              } else {
                AiModelDiscoveryResult(
                  apiLabel = apiLabel,
                  resolvedBaseUrl = endpointBaseUrl,
                  resolvedProtocol = protocol,
                  resolvedAuthScheme = authScheme,
                  models = deduped,
                  usedLiveApi = true,
                  errorMessage = null,
                  latencyMs = elapsed,
                )
              }
            },
            onFailure = { err ->
              AiModelDiscoveryResult(
                apiLabel = apiLabel,
                resolvedBaseUrl = endpointBaseUrl,
                resolvedProtocol = protocol,
                resolvedAuthScheme = authScheme,
                models = emptyList(),
                usedLiveApi = false,
                errorMessage = AiProviderRegistry.sanitizeErrorForUi(err.message ?: "Unable to fetch available models.", secrets),
                latencyMs = elapsed,
              )
            },
          )
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
        AiModelDiscoveryResult(
          apiLabel = apiLabel,
          resolvedBaseUrl = endpointBaseUrl,
          resolvedProtocol = protocol,
          resolvedAuthScheme = authScheme,
          models = emptyList(),
          usedLiveApi = false,
          errorMessage = AiProviderRegistry.sanitizeErrorForUi(e.localizedMessage ?: "Connection failed while fetching models.", secrets),
          latencyMs = elapsed,
        )
      }
    }

  private fun dedupeLiveModels(fetched: List<AiCatalogModel>): List<AiCatalogModel> {
    val byId = linkedMapOf<String, AiCatalogModel>()
    fetched.forEach { m ->
      if (m.id.isNotBlank()) {
        byId.putIfAbsent(m.id.lowercase(), m)
      }
    }
    return byId.values.toList()
  }

  private fun fetchOpenAiCompatibleModels(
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
    var primaryFailure: String? = null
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
                if (id.isEmpty()) continue
                val apiName =
                  item.optString("display_name")
                    .ifBlank { item.optString("displayName") }
                    .ifBlank {
                      item.optString("name").takeIf { it.isNotBlank() && it != id }.orEmpty()
                    }
                    .trim()
                    .ifBlank { AiProviderRegistry.formatModelDisplayName(id) }
                add(
                  AiCatalogModel(
                    id = id,
                    displayName = apiName,
                    capabilities = AiProviderRegistry.detectModelCapabilities(null, id),
                    ownedBy = item.optString("owned_by").trim(),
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
                  val id = item.optString("id").ifBlank { item.optString("name") }.trim()
                  if (id.isEmpty()) continue
                  val apiName =
                    item.optString("display_name")
                      .ifBlank { item.optString("name").takeIf { it.isNotBlank() && it != id }.orEmpty() }
                      .trim()
                      .ifBlank { AiProviderRegistry.formatModelDisplayName(id) }
                  add(
                    AiCatalogModel(
                      id = id,
                      displayName = apiName,
                      capabilities = AiProviderRegistry.detectModelCapabilities(null, id),
                      isFromLiveDiscovery = true,
                    )
                  )
                }
              }
            if (parsed.isNotEmpty()) return Result.success(parsed)
          }
        }
        primaryFailure = "Endpoint returned HTTP ${resp.code} with no model entries."
      } else {
        primaryFailure = extractHttpErrorMessage(resp.code, raw, secrets)
      }
    }

    // Local Ollama /api/tags fallback only when pointing to a local host
    val host = baseUrl.toHttpUrlOrNull()?.host.orEmpty()
    if (AiProviderRegistry.isLocalOrPrivateHost(host) || baseUrl.contains(":11434")) {
      val rootBase = baseUrl.removeSuffix("/v1")
      val tagsReq = Request.Builder().url("$rootBase/api/tags").get().header("Accept", "application/json").build()
      runCatching {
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
                val id = item.optString("name").ifBlank { item.optString("model") }.trim()
                if (id.isNotEmpty()) {
                  add(
                    AiCatalogModel(
                      id = id,
                      displayName = AiProviderRegistry.formatModelDisplayName(id),
                      capabilities = AiProviderRegistry.detectModelCapabilities(null, id),
                      isFromLiveDiscovery = true,
                    )
                  )
                }
              }
            }
          return Result.success(parsed)
        }
      }
    }

    return Result.failure(IllegalStateException(primaryFailure ?: "Unable to retrieve models from $baseUrl/models."))
  }

  private fun fetchAnthropicModels(
    baseUrl: String,
    apiKey: String,
    headers: Map<String, String>,
    secrets: List<String>,
  ): Result<List<AiCatalogModel>> {
    val allModels = mutableListOf<AiCatalogModel>()
    var afterId: String? = null
    for (page in 0 until 5) {
      val url =
        buildString {
          append("$baseUrl/models?limit=1000")
          if (!afterId.isNullOrBlank()) {
            append("&after_id=").append(URLEncoder.encode(afterId, "UTF-8"))
          }
        }
      val req =
        Request.Builder()
          .url(url)
          .get()
          .header("Accept", "application/json")
          .header("x-api-key", apiKey)
          .header("anthropic-version", "2023-06-01")
          .applyExtraHeaders(headers)
          .build()
      httpClient.newCall(req).execute().use { resp ->
        val raw = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          return Result.failure(IllegalStateException(extractHttpErrorMessage(resp.code, raw, secrets)))
        }
        extractEmbeddedJsonError(raw, secrets)?.let { return Result.failure(IllegalStateException(it)) }
        val root = JSONObject(raw)
        val data = root.optJSONArray("data")
          ?: return Result.failure(IllegalStateException("Anthropic /models returned an unexpected format."))
        for (i in 0 until data.length()) {
          val item = data.optJSONObject(i) ?: continue
          val id = item.optString("id").trim()
          if (id.isEmpty()) continue
          val display = item.optString("display_name").trim().ifBlank { AiProviderRegistry.formatModelDisplayName(id) }
          allModels +=
            AiCatalogModel(
              id = id,
              displayName = display,
              capabilities = AiProviderRegistry.detectModelCapabilities(null, id),
              isFromLiveDiscovery = true,
            )
        }
        val hasMore = root.optBoolean("has_more", false)
        val nextAfter = root.optString("last_id").trim()
        if (!hasMore || nextAfter.isEmpty()) return Result.success(allModels)
        afterId = nextAfter
      }
    }
    return Result.success(allModels)
  }

  private fun fetchGoogleModels(
    baseUrl: String,
    apiKey: String,
    headers: Map<String, String>,
    secrets: List<String>,
  ): Result<List<AiCatalogModel>> {
    val allModels = mutableListOf<AiCatalogModel>()
    var pageToken: String? = null
    for (page in 0 until 5) {
      val url =
        buildString {
          append("$baseUrl/models?pageSize=1000")
          if (!pageToken.isNullOrBlank()) {
            append("&pageToken=").append(URLEncoder.encode(pageToken, "UTF-8"))
          }
        }
      val req =
        Request.Builder()
          .url(url)
          .get()
          .header("Accept", "application/json")
          .header("x-goog-api-key", apiKey)
          .applyExtraHeaders(headers)
          .build()
      httpClient.newCall(req).execute().use { resp ->
        val raw = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          return Result.failure(IllegalStateException(extractHttpErrorMessage(resp.code, raw, secrets)))
        }
        extractEmbeddedJsonError(raw, secrets)?.let { return Result.failure(IllegalStateException(it)) }
        val root = JSONObject(raw)
        val isPublisherList = !root.has("models") && root.has("publisherModels")
        val models =
          root.optJSONArray("models")
            ?: root.optJSONArray("publisherModels")
            ?: return Result.failure(IllegalStateException("Google /models returned no models array."))
        for (i in 0 until models.length()) {
          val item = models.optJSONObject(i) ?: continue
          val rawName = item.optString("name").trim()
          val id = rawName.substringAfterLast('/').trim()
          if (id.isEmpty()) continue
          val methodsArr =
            item.optJSONArray("supportedGenerationMethods")
              ?: item.optJSONArray("supportedActions")
          val methods =
            buildList {
              if (methodsArr != null) {
                for (mIdx in 0 until methodsArr.length()) {
                  add(methodsArr.optString(mIdx))
                }
              }
            }
          if (!isPublisherList && methods.isEmpty()) continue
          val display =
            item.optString("displayName")
              .ifBlank { item.optString("versionId").takeIf { false }.orEmpty() }
              .trim()
              .ifBlank { AiProviderRegistry.formatModelDisplayName(id) }
          allModels +=
            AiCatalogModel(
              id = id,
              displayName = display,
              capabilities = AiProviderRegistry.detectModelCapabilities(null, id, methods),
              isFromLiveDiscovery = true,
            )
        }
        val nextToken = root.optString("nextPageToken").trim()
        if (nextToken.isEmpty()) return Result.success(allModels)
        pageToken = nextToken
      }
    }
    return Result.success(allModels)
  }

  private fun fetchCohereModels(
    baseUrl: String,
    apiKey: String,
    headers: Map<String, String>,
    secrets: List<String>,
  ): Result<List<AiCatalogModel>> {
    val listBase = baseUrl.replace(Regex("/v2$"), "/v1")
    val req =
      Request.Builder()
        .url("$listBase/models?page_size=1000")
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
            if (id.isEmpty()) continue
            val endpointsArr = item.optJSONArray("endpoints")
            val endpoints =
              buildList {
                if (endpointsArr != null) {
                  for (eIdx in 0 until endpointsArr.length()) add(endpointsArr.optString(eIdx))
                }
              }
            add(
              AiCatalogModel(
                id = id,
                displayName = AiProviderRegistry.formatModelDisplayName(id),
                capabilities = AiProviderRegistry.detectModelCapabilities(null, id, endpoints),
                isFromLiveDiscovery = true,
              )
            )
          }
        }
      Result.success(parsed)
    }
  }

  private fun fetchElevenLabsModels(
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
            val label = item.optString("name").trim().ifBlank { AiProviderRegistry.formatModelDisplayName(id) }
            add(AiCatalogModel(id = id, displayName = label, capabilities = setOf(AiCapability.AUDIO), isFromLiveDiscovery = true))
          }
        }
      Result.success(parsed)
    }
  }

  private fun fetchDeepgramModels(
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
          val display = obj.optString("name").trim().ifBlank { AiProviderRegistry.formatModelDisplayName(id) }
          if (id.isNotEmpty() && seen.add(id)) {
            parsed += AiCatalogModel(id = id, displayName = display, capabilities = setOf(AiCapability.AUDIO), isFromLiveDiscovery = true)
          }
        }
      }
      Result.success(parsed)
    }
  }

  private fun fetchReplicateModels(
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
                  displayName = AiProviderRegistry.formatModelDisplayName(name),
                  capabilities = AiProviderRegistry.detectModelCapabilities(null, fullId),
                  ownedBy = owner,
                  isFromLiveDiscovery = true,
                )
              )
            }
          }
        }
      Result.success(parsed)
    }
  }
}
