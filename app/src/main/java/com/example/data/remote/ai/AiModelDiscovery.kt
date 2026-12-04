package com.example.data.remote.ai

import com.example.domain.model.AiAuthScheme
import com.example.domain.model.AiCapability
import com.example.domain.model.AiProtocol
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

data class AiModelDiscoveryResult(
  val apiLabel: String,
  val resolvedBaseUrl: String,
  val resolvedProtocol: AiProtocol,
  val resolvedAuthScheme: AiAuthScheme,
  val models: List<AiCatalogModel>,
  val usedLiveApi: Boolean,
  val errorMessage: String? = null,
  val latencyMs: Long = 0L,
  val isPartialResult: Boolean = false,
  val pagesFetched: Int = 0,
) {
  val isComplete: Boolean
    get() = usedLiveApi && !isPartialResult && errorMessage == null
}

internal data class PaginatedModelsOutcome(
  val models: List<AiCatalogModel>,
  val pagesFetched: Int = 1,
  val isPartial: Boolean = false,
  val warningOrError: String? = null,
)

internal class AiModelDiscoveryClient(
  private val httpClient: OkHttpClient,
  private val maxGooglePages: Int = DEFAULT_MAX_GOOGLE_PAGES,
  private val googlePageSize: Int = DEFAULT_GOOGLE_PAGE_SIZE,
) {
  companion object {
    internal const val DEFAULT_MAX_GOOGLE_PAGES = 50
    internal const val DEFAULT_GOOGLE_PAGE_SIZE = 1000
    internal const val GOOGLE_NONE_SUPPORTED_MARKER = "__NONE_SUPPORTED__"
  }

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

      val googlePartialAccumulator = mutableListOf<AiCatalogModel>()
      var googleCompletedPages = 0

      try {
        withTimeout(60_000L) {
          val paginatedResult: Result<PaginatedModelsOutcome> =
            when (protocol) {
              AiProtocol.OPENAI_COMPATIBLE ->
                fetchOpenAiCompatibleModels(endpointBaseUrl, cleanKey, authScheme, customHeaders, secrets)
                  .map { PaginatedModelsOutcome(it, pagesFetched = 1) }
              AiProtocol.ANTHROPIC_MESSAGES ->
                fetchAnthropicModels(endpointBaseUrl, cleanKey, customHeaders, secrets)
                  .map { PaginatedModelsOutcome(it, pagesFetched = 1) }
              AiProtocol.GOOGLE_GEMINI,
              AiProtocol.GOOGLE_AI_STUDIO ->
                fetchGoogleModels(
                  baseUrl = endpointBaseUrl,
                  apiKey = cleanKey,
                  headers = customHeaders,
                  secrets = secrets,
                  partialCollector = googlePartialAccumulator,
                  onPageCompleted = { pages -> googleCompletedPages = pages },
                )
              AiProtocol.COHERE_CHAT ->
                fetchCohereModels(endpointBaseUrl, cleanKey, customHeaders, secrets)
                  .map { PaginatedModelsOutcome(it, pagesFetched = 1) }
              AiProtocol.ELEVENLABS ->
                fetchElevenLabsModels(endpointBaseUrl, cleanKey, customHeaders, secrets)
                  .map { PaginatedModelsOutcome(it, pagesFetched = 1) }
              AiProtocol.DEEPGRAM ->
                fetchDeepgramModels(endpointBaseUrl, cleanKey, customHeaders, secrets)
                  .map { PaginatedModelsOutcome(it, pagesFetched = 1) }
              AiProtocol.REPLICATE ->
                fetchReplicateModels(endpointBaseUrl, cleanKey, customHeaders, secrets)
                  .map { PaginatedModelsOutcome(it, pagesFetched = 1) }
              else ->
                fetchOpenAiCompatibleModels(endpointBaseUrl, cleanKey, authScheme, customHeaders, secrets)
                  .map { PaginatedModelsOutcome(it, pagesFetched = 1) }
            }

          val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
          paginatedResult.fold(
            onSuccess = { outcome ->
              val deduped = dedupeLiveModels(outcome.models)
              val sanitizedNotice =
                outcome.warningOrError?.let { AiProviderRegistry.sanitizeErrorForUi(it, secrets) }
              if (deduped.isEmpty()) {
                AiModelDiscoveryResult(
                  apiLabel = apiLabel,
                  resolvedBaseUrl = endpointBaseUrl,
                  resolvedProtocol = protocol,
                  resolvedAuthScheme = authScheme,
                  models = emptyList(),
                  usedLiveApi = false,
                  errorMessage = sanitizedNotice ?: "No available models were returned for this API key.",
                  latencyMs = elapsed,
                  isPartialResult = false,
                  pagesFetched = outcome.pagesFetched,
                )
              } else {
                AiModelDiscoveryResult(
                  apiLabel = apiLabel,
                  resolvedBaseUrl = endpointBaseUrl,
                  resolvedProtocol = protocol,
                  resolvedAuthScheme = authScheme,
                  models = deduped,
                  usedLiveApi = true,
                  errorMessage = sanitizedNotice,
                  latencyMs = elapsed,
                  isPartialResult = outcome.isPartial,
                  pagesFetched = outcome.pagesFetched,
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
                isPartialResult = false,
                pagesFetched = googleCompletedPages,
              )
            },
          )
        }
      } catch (e: TimeoutCancellationException) {
        val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
        val partialDeduped = dedupeLiveModels(googlePartialAccumulator)
        if (partialDeduped.isNotEmpty() && googleCompletedPages > 0) {
          AiModelDiscoveryResult(
            apiLabel = apiLabel,
            resolvedBaseUrl = endpointBaseUrl,
            resolvedProtocol = protocol,
            resolvedAuthScheme = authScheme,
            models = partialDeduped,
            usedLiveApi = true,
            errorMessage = "Partial model list (${partialDeduped.size} models from $googleCompletedPages page(s)): Request timed out while fetching remaining pages. Tap Refresh Models to retry.",
            latencyMs = elapsed,
            isPartialResult = true,
            pagesFetched = googleCompletedPages,
          )
        } else {
          AiModelDiscoveryResult(
            apiLabel = apiLabel,
            resolvedBaseUrl = endpointBaseUrl,
            resolvedProtocol = protocol,
            resolvedAuthScheme = authScheme,
            models = emptyList(),
            usedLiveApi = false,
            errorMessage = "Request timed out while fetching available models. Tap Refresh Models to retry.",
            latencyMs = elapsed,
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
      val key = m.id.trim().lowercase()
      if (key.isEmpty()) return@forEach
      val existing = byId[key]
      if (existing == null) {
        byId[key] = m
      } else {
        val mergedMethods = (existing.supportedMethods + m.supportedMethods).distinct()
        val mergedCaps = (existing.capabilities + m.capabilities)
        val mergedDisplay =
          if (existing.displayName.isBlank() ||
            (existing.displayName == AiProviderRegistry.formatModelDisplayName(existing.id) &&
              m.displayName.isNotBlank() &&
              m.displayName != AiProviderRegistry.formatModelDisplayName(m.id))
          ) {
            m.displayName
          } else {
            existing.displayName
          }
        byId[key] =
          existing.copy(
            displayName = mergedDisplay,
            capabilities = mergedCaps,
            ownedBy = existing.ownedBy.ifBlank { m.ownedBy },
            supportedMethods = mergedMethods,
            canonicalName = existing.canonicalName.ifBlank { m.canonicalName },
            description = existing.description.ifBlank { m.description },
            inputTokenLimit = existing.inputTokenLimit ?: m.inputTokenLimit,
            outputTokenLimit = existing.outputTokenLimit ?: m.outputTokenLimit,
            hasExplicitMethodsField = existing.hasExplicitMethodsField || m.hasExplicitMethodsField,
          )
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
                val arch = item.optJSONObject("architecture")
                val extraCaps = linkedSetOf<AiCapability>().apply {
                  addAll(AiProviderRegistry.detectModelCapabilities(null, id))
                  val inMods = arch?.optJSONArray("input_modalities")
                  if (inMods != null) {
                    for (mIdx in 0 until inMods.length()) {
                      when (inMods.optString(mIdx).lowercase()) {
                        "image" -> add(AiCapability.VISION)
                        "audio" -> add(AiCapability.AUDIO)
                      }
                    }
                  }
                  val outMods = arch?.optJSONArray("output_modalities")
                  if (outMods != null) {
                    for (mIdx in 0 until outMods.length()) {
                      when (outMods.optString(mIdx).lowercase()) {
                        "image" -> add(AiCapability.IMAGE)
                        "audio" -> add(AiCapability.AUDIO)
                      }
                    }
                  }
                }
                val owner =
                  item.optString("owned_by").trim().ifBlank {
                    if (id.contains('/')) id.substringBefore('/').trim() else ""
                  }
                add(
                  AiCatalogModel(
                    id = id,
                    displayName = apiName,
                    capabilities = extraCaps,
                    ownedBy = owner,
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
    partialCollector: MutableList<AiCatalogModel> = mutableListOf(),
    onPageCompleted: (Int) -> Unit = {},
  ): Result<PaginatedModelsOutcome> {
    val cleanBaseUrl = baseUrl.trimEnd('/')
    val pageLimit = maxGooglePages.coerceAtLeast(1)
    val pageSize = googlePageSize.coerceIn(1, 1000)
    val seenPageTokens = linkedSetOf<String>()
    var pageToken: String? = null
    var completedPages = 0

    fun partialOrFail(
      reason: String,
      isAuthFailure: Boolean = false,
    ): Result<PaginatedModelsOutcome> {
      if (isAuthFailure || completedPages == 0 || partialCollector.isEmpty()) {
        return Result.failure(IllegalStateException(reason))
      }
      val uniqueCount = dedupeLiveModels(partialCollector).size
      return Result.success(
        PaginatedModelsOutcome(
          models = partialCollector.toList(),
          pagesFetched = completedPages,
          isPartial = true,
          warningOrError =
            "Partial model list ($uniqueCount model(s) from $completedPages page(s)); pagination failed on page ${completedPages + 1}: $reason. Tap Refresh Models to retry.",
        )
      )
    }

    for (pageNumber in 1..pageLimit) {
      val url =
        buildString {
          append("$cleanBaseUrl/models?pageSize=$pageSize")
          val tok = pageToken
          if (!tok.isNullOrBlank()) {
            append("&pageToken=").append(URLEncoder.encode(tok, StandardCharsets.UTF_8.name()))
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

      val responsePair: Pair<Int, String> =
        try {
          httpClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
              val httpErr = extractHttpErrorMessage(resp.code, body, secrets)
              return partialOrFail(httpErr, isAuthFailure = resp.code == 401 || resp.code == 403)
            }
            resp.code to body
          }
        } catch (e: IOException) {
          return partialOrFail(
            AiProviderRegistry.sanitizeErrorForUi(e.localizedMessage ?: "Network error while fetching page $pageNumber", secrets)
          )
        }

      val raw = responsePair.second
      extractEmbeddedJsonError(raw, secrets)?.let { embeddedErr ->
        return partialOrFail(embeddedErr)
      }

      val root =
        try {
          JSONObject(raw)
        } catch (e: JSONException) {
          return partialOrFail("Google /models returned malformed JSON on page $pageNumber.")
        }

      val hasModelsKey = root.has("models")
      val hasPublisherKey = root.has("publisherModels")
      val nextToken = root.optNonNullString("nextPageToken")
      val modelsArray = root.optJSONArray("models")
      val publisherArray = root.optJSONArray("publisherModels")

      if ((hasModelsKey && !root.isNull("models") && modelsArray == null) ||
        (hasPublisherKey && !root.isNull("publisherModels") && publisherArray == null)
      ) {
        return partialOrFail("Google /models returned a malformed models array on page $pageNumber.")
      }

      val arr =
        when {
          modelsArray != null -> modelsArray
          publisherArray != null -> publisherArray
          hasModelsKey && root.isNull("models") && nextToken.isNotEmpty() -> JSONArray()
          hasPublisherKey && root.isNull("publisherModels") && nextToken.isNotEmpty() -> JSONArray()
          nextToken.isNotEmpty() -> JSONArray()
          else -> return partialOrFail("Google /models returned an unexpected response without a models array.")
        }

      for (i in 0 until arr.length()) {
        val item = arr.optJSONObject(i) ?: continue
        val rawName = item.optNonNullString("name")
        val id = rawName.substringAfterLast('/').trim()
        if (id.isEmpty()) continue

        val hasMethodsKey = item.has("supportedGenerationMethods") || item.has("supportedActions")
        val methodsArr =
          item.optJSONArray("supportedGenerationMethods")
            ?: item.optJSONArray("supportedActions")
        val methods =
          buildList {
            if (methodsArr != null) {
              for (mIdx in 0 until methodsArr.length()) {
                val m = if (methodsArr.isNull(mIdx)) "" else methodsArr.optString(mIdx, "").trim()
                if (m.isNotEmpty()) add(m)
              }
            }
          }
        val explicitEmptyMethods = hasMethodsKey && methods.isEmpty()
        val effectiveMethods =
          if (explicitEmptyMethods) listOf(GOOGLE_NONE_SUPPORTED_MARKER) else methods

        val display =
          item.optNonNullString("displayName")
            .ifBlank { AiProviderRegistry.formatModelDisplayName(id) }
        val description = item.optNonNullString("description")
        val inputLimit =
          if (item.has("inputTokenLimit") && !item.isNull("inputTokenLimit")) {
            item.optInt("inputTokenLimit", -1).takeIf { it > 0 }
          } else {
            null
          }
        val outputLimit =
          if (item.has("outputTokenLimit") && !item.isNull("outputTokenLimit")) {
            item.optInt("outputTokenLimit", -1).takeIf { it > 0 }
          } else {
            null
          }

        partialCollector +=
          AiCatalogModel(
            id = id,
            displayName = display,
            capabilities = AiProviderRegistry.detectModelCapabilities(null, id, methods),
            isFromLiveDiscovery = true,
            supportedMethods = effectiveMethods,
            canonicalName = rawName,
            description = description,
            inputTokenLimit = inputLimit,
            outputTokenLimit = outputLimit,
            hasExplicitMethodsField = hasMethodsKey,
          )
      }

      completedPages = pageNumber
      onPageCompleted(completedPages)

      if (nextToken.isEmpty()) {
        return Result.success(
          PaginatedModelsOutcome(
            models = partialCollector.toList(),
            pagesFetched = completedPages,
            isPartial = false,
            warningOrError = null,
          )
        )
      }

      if (nextToken == pageToken || !seenPageTokens.add(nextToken)) {
        val uniqueCount = dedupeLiveModels(partialCollector).size
        return Result.success(
          PaginatedModelsOutcome(
            models = partialCollector.toList(),
            pagesFetched = completedPages,
            isPartial = true,
            warningOrError =
              "Pagination stopped safely after a repeated page token ($uniqueCount model(s) loaded across $completedPages page(s)). Tap Refresh Models to retry.",
          )
        )
      }

      if (pageNumber >= pageLimit) {
        val uniqueCount = dedupeLiveModels(partialCollector).size
        return Result.success(
          PaginatedModelsOutcome(
            models = partialCollector.toList(),
            pagesFetched = completedPages,
            isPartial = true,
            warningOrError =
              "Reached maximum pagination limit ($pageLimit pages; $uniqueCount model(s) loaded, additional pages remain). Tap Refresh Models to retry.",
          )
        )
      }

      pageToken = nextToken
    }

    return Result.success(
      PaginatedModelsOutcome(
        models = partialCollector.toList(),
        pagesFetched = completedPages,
        isPartial = false,
      )
    )
  }

  private fun JSONObject.optNonNullString(key: String): String =
    if (!has(key) || isNull(key)) "" else optString(key, "").trim()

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
