package com.example.data.remote.ai

import android.util.Base64
import com.example.domain.model.AiAuthScheme
import com.example.domain.model.AiCapability
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiProtocol
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

/**
 * Dedicated provider adapters for Embeddings/Reranking, Audio/Voice, Image Generation,
 * and Video Generation APIs that do not share the OpenAI/Anthropic/Gemini wire format.
 */
internal class SpecializedProviderAdapter(
  private val httpClient: OkHttpClient,
) : AiProviderAdapter {
  private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

  override suspend fun testConnection(
    config: AiModelConfig,
    endpointBaseUrl: String,
    apiKey: String,
  ): AiConnectionTestResult =
    withContext(Dispatchers.IO) {
      val startedAt = System.currentTimeMillis()
      val secrets = listOfNotNull(apiKey.takeIf { it.isNotBlank() })
      val headers = effectiveHeadersFor(config)
      val scheme = config.authScheme
      val modelName = config.modelName.trim()

      try {
        withTimeout(25_000L) {
          val outcome: Result<Int> =
            when (config.resolvedProtocol) {
              AiProtocol.VOYAGE_AI -> testVoyage(endpointBaseUrl, modelName, apiKey, scheme, headers, secrets)
              AiProtocol.JINA_AI -> testJina(endpointBaseUrl, modelName, apiKey, scheme, headers, secrets)
              AiProtocol.ELEVENLABS -> testElevenLabs(endpointBaseUrl, modelName, apiKey, scheme, headers, secrets)
              AiProtocol.DEEPGRAM -> testDeepgram(endpointBaseUrl, apiKey, scheme, headers, secrets)
              AiProtocol.ASSEMBLYAI -> testAssemblyAi(endpointBaseUrl, apiKey, scheme, headers, secrets)
              AiProtocol.CARTESIA -> testCartesia(endpointBaseUrl, apiKey, scheme, headers, secrets)
              AiProtocol.STABILITY_AI -> testJsonAccountGet("$endpointBaseUrl/user/account", apiKey, scheme, headers, secrets, requiredKeys = listOf("email", "id"))
              AiProtocol.BFL_FLUX -> testBfl(endpointBaseUrl, apiKey, scheme, headers, secrets)
              AiProtocol.IDEOGRAM -> testIdeogram(endpointBaseUrl, modelName, apiKey, scheme, headers, secrets)
              AiProtocol.FAL_AI -> testFal(endpointBaseUrl, modelName, apiKey, scheme, headers, secrets)
              AiProtocol.RUNWAY -> testJsonAccountGet("$endpointBaseUrl/organization", apiKey, scheme, headers, secrets, requiredKeys = listOf("tier", "creditBalance", "usage"))
              AiProtocol.LUMA -> testJsonAccountGet("$endpointBaseUrl/generations?limit=1", apiKey, scheme, headers, secrets, requiredKeys = listOf("generations", "has_more"))
              AiProtocol.KLING -> testJsonAccountGet("$endpointBaseUrl/videos/text2video?pageNum=1&pageSize=1", apiKey, scheme, headers, secrets, requiredKeys = listOf("data", "code"))
              AiProtocol.REPLICATE -> testReplicate(endpointBaseUrl, modelName, apiKey, scheme, headers, secrets)
              else -> Result.failure(IllegalStateException("Unsupported specialized protocol: ${config.resolvedProtocol.displayLabel}"))
            }

          val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
          outcome.fold(
            onSuccess = { code ->
              AiConnectionTestResult(
                ok = true,
                httpStatusCode = code,
                responseTimeMs = elapsed,
                testedAtEpochMs = System.currentTimeMillis(),
              )
            },
            onFailure = { err ->
              AiConnectionTestResult(
                ok = false,
                httpStatusCode = (err as? SpecializedHttpStatusException)?.statusCode ?: 0,
                responseTimeMs = elapsed,
                testedAtEpochMs = System.currentTimeMillis(),
                errorMessage = AiProviderRegistry.sanitizeErrorForUi(err.message ?: "Connection check failed", secrets),
              )
            },
          )
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
        AiConnectionTestResult(
          ok = false,
          httpStatusCode = 0,
          responseTimeMs = elapsed,
          testedAtEpochMs = System.currentTimeMillis(),
          errorMessage = AiProviderRegistry.sanitizeErrorForUi(e.localizedMessage ?: "Network error", secrets),
        )
      }
    }

  override suspend fun generateText(
    config: AiModelConfig,
    endpointBaseUrl: String,
    apiKey: String,
    systemPrompt: String,
    messages: List<AiChatTurn>,
    temperature: Float,
    maxTokens: Int,
    expectJson: Boolean,
    responseJsonSchema: org.json.JSONObject?,
    options: AiGenerationOptions,
  ): Result<AiGenerationResponse> {
    val userPrompt = messages.lastOrNull { it.isUser }?.text.orEmpty().trim()
    val startedAt = System.currentTimeMillis()
    val secrets = listOfNotNull(apiKey.takeIf { it.isNotBlank() })
    val headers = effectiveHeadersFor(config)
    val modelName = config.modelName.trim()

    return withContext(Dispatchers.IO) {
      when (config.resolvedProtocol) {
        AiProtocol.VOYAGE_AI -> {
          if (modelName.contains("rerank", ignoreCase = true)) {
            executeRerank("$endpointBaseUrl/rerank", modelName, userPrompt.ifBlank { "query" }, apiKey, config.authScheme, headers, secrets, startedAt)
          } else {
            executeEmbeddings("$endpointBaseUrl/embeddings", modelName, userPrompt.ifBlank { "LWflow" }, apiKey, config.authScheme, headers, secrets, startedAt)
          }
        }
        AiProtocol.JINA_AI -> {
          if (modelName.contains("rerank", ignoreCase = true)) {
            executeRerank("$endpointBaseUrl/rerank", modelName, userPrompt.ifBlank { "query" }, apiKey, config.authScheme, headers, secrets, startedAt)
          } else {
            executeEmbeddings("$endpointBaseUrl/embeddings", modelName, userPrompt.ifBlank { "LWflow" }, apiKey, config.authScheme, headers, secrets, startedAt)
          }
        }
        AiProtocol.REPLICATE -> {
          runReplicatePredictionText(endpointBaseUrl, modelName, systemPrompt, userPrompt, apiKey, config.authScheme, headers, secrets, startedAt)
        }
        else -> {
          Result.failure(
            IllegalStateException(
              "${config.resolvedProviderName.ifBlank { config.resolvedProtocol.displayLabel }} is a ${config.capabilities.joinToString("/") { it.label }} provider and does not provide text chat completions."
            )
          )
        }
      }
    }
  }

  suspend fun generateImage(
    config: AiModelConfig,
    endpointBaseUrl: String,
    apiKey: String,
    modelName: String,
    prompt: String,
    aspectRatio: String,
  ): Result<AiGeneratedImageResult> =
    withContext(Dispatchers.IO) {
      val startedAt = System.currentTimeMillis()
      val secrets = listOfNotNull(apiKey.takeIf { it.isNotBlank() })
      val headers = effectiveHeadersFor(config)
      try {
        withTimeout(95_000L) {
          when (config.resolvedProtocol) {
            AiProtocol.STABILITY_AI -> {
              val multipart =
                MultipartBody.Builder()
                  .setType(MultipartBody.FORM)
                  .addFormDataPart("prompt", prompt)
                  .addFormDataPart("aspect_ratio", aspectRatio.ifBlank { "1:1" })
                  .addFormDataPart("output_format", "png")
                  .build()
              val path =
                when {
                  modelName.contains("ultra", true) -> "stable-image/generate/ultra"
                  modelName.contains("sd3", true) -> "stable-image/generate/sd3"
                  else -> "stable-image/generate/core"
                }
              val req =
                Request.Builder()
                  .url("$endpointBaseUrl/$path")
                  .post(multipart)
                  .header("Accept", "application/json")
                  .applyAuthScheme(config.authScheme, apiKey, headers)
                  .applyExtraHeaders(headers)
                  .build()
              httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                  return@withTimeout Result.failure(IllegalStateException(extractHttpErrorMessage(resp.code, raw, secrets)))
                }
                val b64 = JSONObject(raw).optString("image").trim()
                if (b64.isEmpty()) {
                  Result.failure(IllegalStateException("Stability AI returned HTTP ${resp.code} without image data."))
                } else {
                  Result.success(AiGeneratedImageResult(modelName, "image/png", b64, System.currentTimeMillis() - startedAt))
                }
              }
            }
            AiProtocol.IDEOGRAM -> {
              val payload =
                JSONObject()
                  .put("prompt", prompt)
                  .put("rendering_speed", "DEFAULT")
              val req =
                Request.Builder()
                  .url("$endpointBaseUrl/ideogram-v3/generate")
                  .post(payload.toString().toRequestBody(jsonMediaType))
                  .header("Accept", "application/json")
                  .header("Content-Type", "application/json")
                  .applyAuthScheme(config.authScheme, apiKey, headers)
                  .applyExtraHeaders(headers)
                  .build()
              httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                  return@withTimeout Result.failure(IllegalStateException(extractHttpErrorMessage(resp.code, raw, secrets)))
                }
                val imageUrl = JSONObject(raw).optJSONArray("data")?.optJSONObject(0)?.optString("url").orEmpty().trim()
                val b64 = downloadHttpsImageBase64(imageUrl)
                if (b64.isEmpty()) {
                  Result.failure(IllegalStateException("Ideogram returned no downloadable image URL."))
                } else {
                  Result.success(AiGeneratedImageResult(modelName, "image/png", b64, System.currentTimeMillis() - startedAt))
                }
              }
            }
            AiProtocol.BFL_FLUX -> {
              val reqPayload = JSONObject().put("prompt", prompt)
              val createReq =
                Request.Builder()
                  .url("$endpointBaseUrl/$modelName")
                  .post(reqPayload.toString().toRequestBody(jsonMediaType))
                  .header("Accept", "application/json")
                  .header("Content-Type", "application/json")
                  .applyAuthScheme(config.authScheme, apiKey, headers)
                  .applyExtraHeaders(headers)
                  .build()
              val pollingUrl =
                httpClient.newCall(createReq).execute().use { resp ->
                  val raw = resp.body?.string().orEmpty()
                  if (!resp.isSuccessful) {
                    return@withTimeout Result.failure(IllegalStateException(extractHttpErrorMessage(resp.code, raw, secrets)))
                  }
                  val obj = JSONObject(raw)
                  obj.optString("polling_url").ifBlank { "$endpointBaseUrl/get_result?id=${obj.optString("id")}" }
                }
              repeat(25) {
                delay(1500L)
                val pollReq =
                  Request.Builder()
                    .url(pollingUrl)
                    .get()
                    .applyAuthScheme(config.authScheme, apiKey, headers)
                    .applyExtraHeaders(headers)
                    .build()
                httpClient.newCall(pollReq).execute().use { pResp ->
                  val pRaw = pResp.body?.string().orEmpty()
                  if (!pResp.isSuccessful) {
                    return@withTimeout Result.failure(IllegalStateException(extractHttpErrorMessage(pResp.code, pRaw, secrets)))
                  }
                  val obj = JSONObject(pRaw)
                  when (obj.optString("status")) {
                    "Ready" -> {
                      val sampleUrl = obj.optJSONObject("result")?.optString("sample").orEmpty()
                      val b64 = downloadHttpsImageBase64(sampleUrl)
                      if (b64.isEmpty()) {
                        return@withTimeout Result.failure(IllegalStateException("FLUX completed without an image URL."))
                      }
                      return@withTimeout Result.success(
                        AiGeneratedImageResult(modelName, "image/png", b64, System.currentTimeMillis() - startedAt)
                      )
                    }
                    "Error", "Failed" ->
                      return@withTimeout Result.failure(IllegalStateException("FLUX image generation failed."))
                  }
                }
              }
              Result.failure(IllegalStateException("FLUX image generation timed out."))
            }
            AiProtocol.FAL_AI -> {
              val reqPayload = JSONObject().put("prompt", prompt)
              val req =
                Request.Builder()
                  .url("$endpointBaseUrl/${modelName.trimStart('/')}")
                  .post(reqPayload.toString().toRequestBody(jsonMediaType))
                  .header("Accept", "application/json")
                  .header("Content-Type", "application/json")
                  .applyAuthScheme(config.authScheme, apiKey, headers)
                  .applyExtraHeaders(headers)
                  .build()
              httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                  return@withTimeout Result.failure(IllegalStateException(extractHttpErrorMessage(resp.code, raw, secrets)))
                }
                val root = JSONObject(raw)
                val url =
                  root.optJSONArray("images")?.optJSONObject(0)?.optString("url")
                    ?: root.optJSONObject("image")?.optString("url").orEmpty()
                val b64 = downloadHttpsImageBase64(url)
                if (b64.isEmpty()) {
                  Result.failure(IllegalStateException("fal.ai returned no downloadable image."))
                } else {
                  Result.success(AiGeneratedImageResult(modelName, "image/png", b64, System.currentTimeMillis() - startedAt))
                }
              }
            }
            else ->
              Result.failure(IllegalStateException("${config.resolvedProviderName} image generation requires using its video/image workflow endpoint."))
          }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Result.failure(IllegalStateException(AiProviderRegistry.sanitizeErrorForUi(e.localizedMessage ?: "Image generation failed", secrets)))
      }
    }

  suspend fun startVideoGeneration(
    config: AiModelConfig,
    endpointBaseUrl: String,
    apiKey: String,
    modelName: String,
    prompt: String,
    aspectRatio: String,
    durationSeconds: Int,
  ): Result<AiVideoJobResult> =
    withContext(Dispatchers.IO) {
      val secrets = listOfNotNull(apiKey.takeIf { it.isNotBlank() })
      val headers = effectiveHeadersFor(config)
      try {
        withTimeout(60_000L) {
          when (config.resolvedProtocol) {
            AiProtocol.RUNWAY -> {
              val payload =
                JSONObject()
                  .put("model", modelName.ifBlank { "gen4_turbo" })
                  .put("promptText", prompt)
                  .put("ratio", if (aspectRatio == "9:16") "720:1280" else "1280:720")
                  .put("duration", durationSeconds.coerceIn(5, 10))
              val req =
                Request.Builder()
                  .url("$endpointBaseUrl/image_to_video")
                  .post(payload.toString().toRequestBody(jsonMediaType))
                  .header("Accept", "application/json")
                  .header("Content-Type", "application/json")
                  .applyAuthScheme(config.authScheme, apiKey, headers)
                  .applyExtraHeaders(headers)
                  .build()
              httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                  return@withTimeout Result.failure(IllegalStateException(extractHttpErrorMessage(resp.code, raw, secrets)))
                }
                val id = JSONObject(raw).optString("id").trim()
                if (id.isEmpty()) Result.failure(IllegalStateException("Runway did not return a task id."))
                else Result.success(AiVideoJobResult(operationName = id, status = "PROCESSING", modelUsed = modelName))
              }
            }
            AiProtocol.LUMA -> {
              val payload =
                JSONObject()
                  .put("model", modelName.ifBlank { "ray-2" })
                  .put("prompt", prompt)
                  .put("aspect_ratio", aspectRatio.ifBlank { "16:9" })
              val req =
                Request.Builder()
                  .url("$endpointBaseUrl/generations")
                  .post(payload.toString().toRequestBody(jsonMediaType))
                  .header("Accept", "application/json")
                  .header("Content-Type", "application/json")
                  .applyAuthScheme(config.authScheme, apiKey, headers)
                  .applyExtraHeaders(headers)
                  .build()
              httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                  return@withTimeout Result.failure(IllegalStateException(extractHttpErrorMessage(resp.code, raw, secrets)))
                }
                val id = JSONObject(raw).optString("id").trim()
                if (id.isEmpty()) Result.failure(IllegalStateException("Luma AI did not return a generation id."))
                else Result.success(AiVideoJobResult(operationName = id, status = "PROCESSING", modelUsed = modelName))
              }
            }
            AiProtocol.REPLICATE -> {
              val parts = modelName.split('/', limit = 2)
              if (parts.size != 2) {
                return@withTimeout Result.failure(IllegalStateException("Replicate model ID must use owner/name format."))
              }
              val owner = URLEncoder.encode(parts[0], "UTF-8")
              val name = URLEncoder.encode(parts[1], "UTF-8")
              val payload =
                JSONObject()
                  .put("input", JSONObject().put("prompt", prompt))
              val req =
                Request.Builder()
                  .url("$endpointBaseUrl/models/$owner/$name/predictions")
                  .post(payload.toString().toRequestBody(jsonMediaType))
                  .header("Accept", "application/json")
                  .header("Content-Type", "application/json")
                  .applyAuthScheme(config.authScheme, apiKey, headers)
                  .applyExtraHeaders(headers)
                  .build()
              httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                  return@withTimeout Result.failure(IllegalStateException(extractHttpErrorMessage(resp.code, raw, secrets)))
                }
                val obj = JSONObject(raw)
                val id = obj.optString("id").trim()
                if (id.isEmpty()) Result.failure(IllegalStateException("Replicate did not return a prediction id."))
                else Result.success(AiVideoJobResult(operationName = id, status = "PROCESSING", modelUsed = modelName))
              }
            }
            else ->
              Result.failure(
                IllegalStateException("Direct video job execution for ${config.resolvedProviderName} is supported via workflow nodes.")
              )
          }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Result.failure(IllegalStateException(AiProviderRegistry.sanitizeErrorForUi(e.localizedMessage ?: "Video generation failed", secrets)))
      }
    }

  suspend fun pollVideoOperation(
    config: AiModelConfig,
    endpointBaseUrl: String,
    apiKey: String,
    operationName: String,
  ): Result<AiVideoJobResult> =
    withContext(Dispatchers.IO) {
      val secrets = listOfNotNull(apiKey.takeIf { it.isNotBlank() })
      val headers = effectiveHeadersFor(config)
      val cleanOp = operationName.trim().trimStart('/')
      try {
        withTimeout(30_000L) {
          val url =
            when (config.resolvedProtocol) {
              AiProtocol.RUNWAY -> "$endpointBaseUrl/tasks/$cleanOp"
              AiProtocol.LUMA -> "$endpointBaseUrl/generations/$cleanOp"
              AiProtocol.REPLICATE -> "$endpointBaseUrl/predictions/$cleanOp"
              else -> return@withTimeout Result.failure(IllegalStateException("Polling not supported for ${config.resolvedProviderName}."))
            }
          val req =
            Request.Builder()
              .url(url)
              .get()
              .header("Accept", "application/json")
              .applyAuthScheme(config.authScheme, apiKey, headers)
              .applyExtraHeaders(headers)
              .build()
          httpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
              return@withTimeout Result.failure(IllegalStateException(extractHttpErrorMessage(resp.code, raw, secrets)))
            }
            val root = JSONObject(raw)
            val statusRaw = (root.optString("status").ifBlank { root.optString("state") }).uppercase()
            val mappedStatus =
              when (statusRaw) {
                "SUCCEEDED", "COMPLETED" -> "DONE"
                "FAILED", "CANCELED", "ERROR" -> "FAILED"
                else -> "PROCESSING"
              }
            val videoUri =
              root.optJSONArray("output")?.optString(0)?.takeIf { it.startsWith("http") }
                ?: root.optJSONObject("assets")?.optString("video")?.takeIf { it.startsWith("http") }
                ?: root.optString("output").takeIf { it.startsWith("http") }
            val errMsg =
              root.optString("failure").takeIf { it.isNotBlank() }
                ?: root.optString("failure_reason").takeIf { it.isNotBlank() }
                ?: root.optString("error").takeIf { it.isNotBlank() }
            Result.success(
              AiVideoJobResult(
                operationName = cleanOp,
                status = mappedStatus,
                videoUri = videoUri,
                errorMessage = errMsg?.let { AiProviderRegistry.sanitizeErrorForUi(it, secrets) },
                modelUsed = config.modelName,
              )
            )
          }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Result.failure(IllegalStateException(AiProviderRegistry.sanitizeErrorForUi(e.localizedMessage ?: "Failed polling status", secrets)))
      }
    }

  private fun testVoyage(
    endpointBaseUrl: String,
    modelName: String,
    apiKey: String,
    scheme: AiAuthScheme,
    headers: Map<String, String>,
    secrets: List<String>,
  ): Result<Int> {
    return if (modelName.contains("rerank", ignoreCase = true)) {
      val payload =
        JSONObject()
          .put("model", modelName)
          .put("query", "LWflow automation test")
          .put("documents", JSONArray().put("Workflow engine verification document."))
      postAndValidateJson(
        url = "$endpointBaseUrl/rerank",
        payload = payload,
        apiKey = apiKey,
        scheme = scheme,
        headers = headers,
        secrets = secrets,
      ) { obj ->
        val data = obj.optJSONArray("data") ?: obj.optJSONArray("results")
        data != null && data.length() > 0 && data.optJSONObject(0)?.has("relevance_score") == true
      }
    } else {
      val payload =
        JSONObject()
          .put("model", modelName)
          .put("input", JSONArray().put("LWflow connection verification"))
      postAndValidateJson(
        url = "$endpointBaseUrl/embeddings",
        payload = payload,
        apiKey = apiKey,
        scheme = scheme,
        headers = headers,
        secrets = secrets,
      ) { obj ->
        val emb = obj.optJSONArray("data")?.optJSONObject(0)?.optJSONArray("embedding")
        emb != null && emb.length() > 0
      }
    }
  }

  private fun testJina(
    endpointBaseUrl: String,
    modelName: String,
    apiKey: String,
    scheme: AiAuthScheme,
    headers: Map<String, String>,
    secrets: List<String>,
  ): Result<Int> {
    return if (modelName.contains("rerank", ignoreCase = true)) {
      val payload =
        JSONObject()
          .put("model", modelName)
          .put("query", "LWflow test")
          .put("documents", JSONArray().put("LWflow reranker validation document."))
          .put("top_n", 1)
      postAndValidateJson(
        url = "$endpointBaseUrl/rerank",
        payload = payload,
        apiKey = apiKey,
        scheme = scheme,
        headers = headers,
        secrets = secrets,
      ) { obj ->
        val results = obj.optJSONArray("results")
        results != null && results.length() > 0 && results.optJSONObject(0)?.has("relevance_score") == true
      }
    } else {
      val inputArr =
        if (modelName.contains("clip", ignoreCase = true)) {
          JSONArray().put(JSONObject().put("text", "LWflow connection verification"))
        } else {
          JSONArray().put("LWflow connection verification")
        }
      val payload =
        JSONObject()
          .put("model", modelName)
          .put("input", inputArr)
      postAndValidateJson(
        url = "$endpointBaseUrl/embeddings",
        payload = payload,
        apiKey = apiKey,
        scheme = scheme,
        headers = headers,
        secrets = secrets,
      ) { obj ->
        val emb = obj.optJSONArray("data")?.optJSONObject(0)?.optJSONArray("embedding")
        emb != null && emb.length() > 0
      }
    }
  }

  private fun testElevenLabs(
    endpointBaseUrl: String,
    modelName: String,
    apiKey: String,
    scheme: AiAuthScheme,
    headers: Map<String, String>,
    secrets: List<String>,
  ): Result<Int> {
    val req =
      Request.Builder()
        .url("$endpointBaseUrl/models")
        .get()
        .header("Accept", "application/json")
        .applyAuthScheme(scheme, apiKey, headers)
        .applyExtraHeaders(headers)
        .build()
    return httpClient.newCall(req).execute().use { resp ->
      val raw = resp.body?.string().orEmpty()
      if (!resp.isSuccessful) {
        return Result.failure(SpecializedHttpStatusException(resp.code, extractHttpErrorMessage(resp.code, raw, secrets)))
      }
      val arr = runCatching { JSONArray(raw.trim()) }.getOrNull()
        ?: return Result.failure(IllegalStateException("ElevenLabs returned HTTP ${resp.code} without a model catalog array."))
      if (arr.length() == 0) {
        return Result.failure(IllegalStateException("ElevenLabs returned an empty model list."))
      }
      val hasTarget =
        (0 until arr.length()).any { i ->
          arr.optJSONObject(i)?.optString("model_id").equals(modelName, ignoreCase = true)
        }
      if (!hasTarget && modelName.isNotBlank() && !modelName.contains("scribe", ignoreCase = true)) {
        Result.failure(IllegalStateException("Model '$modelName' was not found in your ElevenLabs account models."))
      } else {
        Result.success(resp.code)
      }
    }
  }

  private fun testDeepgram(
    endpointBaseUrl: String,
    apiKey: String,
    scheme: AiAuthScheme,
    headers: Map<String, String>,
    secrets: List<String>,
  ): Result<Int> =
    testJsonAccountGet("$endpointBaseUrl/projects", apiKey, scheme, headers, secrets, requiredKeys = listOf("projects"))

  private fun testAssemblyAi(
    endpointBaseUrl: String,
    apiKey: String,
    scheme: AiAuthScheme,
    headers: Map<String, String>,
    secrets: List<String>,
  ): Result<Int> =
    testJsonAccountGet("$endpointBaseUrl/transcript?limit=1", apiKey, scheme, headers, secrets, requiredKeys = listOf("transcripts", "page_details"))

  private fun testCartesia(
    endpointBaseUrl: String,
    apiKey: String,
    scheme: AiAuthScheme,
    headers: Map<String, String>,
    secrets: List<String>,
  ): Result<Int> {
    val req =
      Request.Builder()
        .url("$endpointBaseUrl/voices")
        .get()
        .header("Accept", "application/json")
        .applyAuthScheme(scheme, apiKey, headers)
        .applyExtraHeaders(headers)
        .build()
    return httpClient.newCall(req).execute().use { resp ->
      val raw = resp.body?.string().orEmpty()
      if (!resp.isSuccessful) {
        return Result.failure(SpecializedHttpStatusException(resp.code, extractHttpErrorMessage(resp.code, raw, secrets)))
      }
      val trimmed = raw.trim()
      val valid =
        runCatching {
          when {
            trimmed.startsWith("[") -> JSONArray(trimmed).length() > 0
            trimmed.startsWith("{") -> JSONObject(trimmed).has("data")
            else -> false
          }
        }.getOrDefault(false)
      if (!valid) Result.failure(IllegalStateException("Cartesia returned HTTP ${resp.code} without valid voice catalog JSON."))
      else Result.success(resp.code)
    }
  }

  private fun testBfl(
    endpointBaseUrl: String,
    apiKey: String,
    scheme: AiAuthScheme,
    headers: Map<String, String>,
    secrets: List<String>,
  ): Result<Int> {
    val req =
      Request.Builder()
        .url("$endpointBaseUrl/get_result?id=00000000-0000-0000-0000-000000000000")
        .get()
        .header("Accept", "application/json")
        .applyAuthScheme(scheme, apiKey, headers)
        .applyExtraHeaders(headers)
        .build()
    return httpClient.newCall(req).execute().use { resp ->
      val raw = resp.body?.string().orEmpty()
      // BFL returns 404/422 "Task not found" for valid x-key, vs 401/403 for bad key.
      if (resp.code == 401 || resp.code == 403) {
        Result.failure(SpecializedHttpStatusException(resp.code, extractHttpErrorMessage(resp.code, raw, secrets)))
      } else if (resp.code == 404 || resp.code == 422 || resp.isSuccessful) {
        val obj = runCatching { JSONObject(raw) }.getOrNull()
        if (obj != null) Result.success(resp.code)
        else Result.failure(IllegalStateException("Unexpected non-JSON response from Black Forest Labs."))
      } else {
        Result.failure(SpecializedHttpStatusException(resp.code, extractHttpErrorMessage(resp.code, raw, secrets)))
      }
    }
  }

  private fun testIdeogram(
    endpointBaseUrl: String,
    modelName: String,
    apiKey: String,
    scheme: AiAuthScheme,
    headers: Map<String, String>,
    secrets: List<String>,
  ): Result<Int> {
    // Minimal validation against Ideogram REST describe/auth endpoint (invalid payload returns 400 vs 401 for bad key)
    val payload = JSONObject().put("model", modelName)
    val req =
      Request.Builder()
        .url("$endpointBaseUrl/ideogram-v3/generate")
        .post(payload.toString().toRequestBody(jsonMediaType))
        .header("Accept", "application/json")
        .header("Content-Type", "application/json")
        .applyAuthScheme(scheme, apiKey, headers)
        .applyExtraHeaders(headers)
        .build()
    return httpClient.newCall(req).execute().use { resp ->
      val raw = resp.body?.string().orEmpty()
      if (resp.code == 401 || resp.code == 403) {
        Result.failure(SpecializedHttpStatusException(resp.code, extractHttpErrorMessage(resp.code, raw, secrets)))
      } else if (resp.isSuccessful) {
        Result.success(resp.code)
      } else if (resp.code in setOf(400, 422)) {
        val obj = runCatching { JSONObject(raw) }.getOrNull()
        if (obj != null) Result.success(resp.code)
        else Result.failure(IllegalStateException("Unexpected response from Ideogram API."))
      } else {
        Result.failure(SpecializedHttpStatusException(resp.code, extractHttpErrorMessage(resp.code, raw, secrets)))
      }
    }
  }

  private fun testFal(
    endpointBaseUrl: String,
    modelName: String,
    apiKey: String,
    scheme: AiAuthScheme,
    headers: Map<String, String>,
    secrets: List<String>,
  ): Result<Int> {
    val targetUrl = "$endpointBaseUrl/${modelName.trimStart('/')}"
    val req =
      Request.Builder()
        .url(targetUrl)
        .post("{}".toRequestBody(jsonMediaType))
        .header("Accept", "application/json")
        .header("Content-Type", "application/json")
        .applyAuthScheme(scheme, apiKey, headers)
        .applyExtraHeaders(headers)
        .build()
    return httpClient.newCall(req).execute().use { resp ->
      val raw = resp.body?.string().orEmpty()
      if (resp.code == 401 || resp.code == 403) {
        Result.failure(SpecializedHttpStatusException(resp.code, extractHttpErrorMessage(resp.code, raw, secrets)))
      } else if (resp.isSuccessful || resp.code == 422) {
        val obj = runCatching { JSONObject(raw) }.getOrNull()
        if (obj != null) Result.success(resp.code)
        else Result.failure(IllegalStateException("fal.ai endpoint did not return valid JSON."))
      } else {
        Result.failure(SpecializedHttpStatusException(resp.code, extractHttpErrorMessage(resp.code, raw, secrets)))
      }
    }
  }

  private fun testReplicate(
    endpointBaseUrl: String,
    modelName: String,
    apiKey: String,
    scheme: AiAuthScheme,
    headers: Map<String, String>,
    secrets: List<String>,
  ): Result<Int> {
    val parts = modelName.split('/', limit = 2)
    val url =
      if (parts.size == 2) {
        "$endpointBaseUrl/models/${URLEncoder.encode(parts[0], "UTF-8")}/${URLEncoder.encode(parts[1], "UTF-8")}"
      } else {
        "$endpointBaseUrl/account"
      }
    return testJsonAccountGet(url, apiKey, scheme, headers, secrets, requiredKeys = listOf("name", "username", "owner"))
  }

  private fun testJsonAccountGet(
    url: String,
    apiKey: String,
    scheme: AiAuthScheme,
    headers: Map<String, String>,
    secrets: List<String>,
    requiredKeys: List<String>,
  ): Result<Int> {
    val req =
      Request.Builder()
        .url(url)
        .get()
        .header("Accept", "application/json")
        .applyAuthScheme(scheme, apiKey, headers)
        .applyExtraHeaders(headers)
        .build()
    return httpClient.newCall(req).execute().use { resp ->
      val raw = resp.body?.string().orEmpty()
      if (!resp.isSuccessful) {
        return Result.failure(SpecializedHttpStatusException(resp.code, extractHttpErrorMessage(resp.code, raw, secrets)))
      }
      extractEmbeddedJsonError(raw, secrets)?.let { err ->
        return Result.failure(SpecializedHttpStatusException(resp.code, err))
      }
      val obj = runCatching { JSONObject(raw.trim()) }.getOrNull()
        ?: return Result.failure(IllegalStateException("Endpoint returned HTTP ${resp.code} without valid JSON."))
      if (requiredKeys.isNotEmpty() && requiredKeys.none { obj.has(it) }) {
        return Result.failure(IllegalStateException("Endpoint returned HTTP ${resp.code} without expected provider fields."))
      }
      Result.success(resp.code)
    }
  }

  private fun postAndValidateJson(
    url: String,
    payload: JSONObject,
    apiKey: String,
    scheme: AiAuthScheme,
    headers: Map<String, String>,
    secrets: List<String>,
    validator: (JSONObject) -> Boolean,
  ): Result<Int> {
    val req =
      Request.Builder()
        .url(url)
        .post(payload.toString().toRequestBody(jsonMediaType))
        .header("Accept", "application/json")
        .header("Content-Type", "application/json")
        .applyAuthScheme(scheme, apiKey, headers)
        .applyExtraHeaders(headers)
        .build()
    return httpClient.newCall(req).execute().use { resp ->
      val raw = resp.body?.string().orEmpty()
      if (!resp.isSuccessful) {
        return Result.failure(SpecializedHttpStatusException(resp.code, extractHttpErrorMessage(resp.code, raw, secrets)))
      }
      extractEmbeddedJsonError(raw, secrets)?.let { err ->
        return Result.failure(SpecializedHttpStatusException(resp.code, err))
      }
      val obj = runCatching { JSONObject(raw.trim()) }.getOrNull()
        ?: return Result.failure(IllegalStateException("Endpoint returned HTTP ${resp.code} without valid JSON."))
      if (!validator(obj)) {
        return Result.failure(IllegalStateException("Endpoint returned HTTP ${resp.code} without a valid model output."))
      }
      Result.success(resp.code)
    }
  }

  private fun executeEmbeddings(
    url: String,
    modelName: String,
    input: String,
    apiKey: String,
    scheme: AiAuthScheme,
    headers: Map<String, String>,
    secrets: List<String>,
    startedAt: Long,
  ): Result<AiGenerationResponse> {
    val payload =
      JSONObject()
        .put("model", modelName)
        .put("input", JSONArray().put(input))
    val req =
      Request.Builder()
        .url(url)
        .post(payload.toString().toRequestBody(jsonMediaType))
        .header("Accept", "application/json")
        .header("Content-Type", "application/json")
        .applyAuthScheme(scheme, apiKey, headers)
        .applyExtraHeaders(headers)
        .build()
    return httpClient.newCall(req).execute().use { resp ->
      val raw = resp.body?.string().orEmpty()
      if (!resp.isSuccessful) {
        Result.failure(IllegalStateException(extractHttpErrorMessage(resp.code, raw, secrets)))
      } else {
        val vec = JSONObject(raw).optJSONArray("data")?.optJSONObject(0)?.optJSONArray("embedding")
        if (vec == null || vec.length() == 0) {
          Result.failure(IllegalStateException("Embeddings endpoint returned empty vector."))
        } else {
          Result.success(
            AiGenerationResponse(
              text = "Generated ${vec.length()}-dim embedding vector with $modelName.",
              modelUsed = modelName,
              latencyMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L),
            )
          )
        }
      }
    }
  }

  private fun executeRerank(
    url: String,
    modelName: String,
    query: String,
    apiKey: String,
    scheme: AiAuthScheme,
    headers: Map<String, String>,
    secrets: List<String>,
    startedAt: Long,
  ): Result<AiGenerationResponse> {
    val payload =
      JSONObject()
        .put("model", modelName)
        .put("query", query)
        .put("documents", JSONArray().put(query))
    val req =
      Request.Builder()
        .url(url)
        .post(payload.toString().toRequestBody(jsonMediaType))
        .header("Accept", "application/json")
        .header("Content-Type", "application/json")
        .applyAuthScheme(scheme, apiKey, headers)
        .applyExtraHeaders(headers)
        .build()
    return httpClient.newCall(req).execute().use { resp ->
      val raw = resp.body?.string().orEmpty()
      if (!resp.isSuccessful) {
        Result.failure(IllegalStateException(extractHttpErrorMessage(resp.code, raw, secrets)))
      } else {
        val arr = JSONObject(raw).let { it.optJSONArray("results") ?: it.optJSONArray("data") }
        val score = arr?.optJSONObject(0)?.optDouble("relevance_score", Double.NaN) ?: Double.NaN
        if (score.isNaN()) {
          Result.failure(IllegalStateException("Rerank endpoint returned no relevance scores."))
        } else {
          Result.success(
            AiGenerationResponse(
              text = "Rerank relevance_score=$score ($modelName).",
              modelUsed = modelName,
              latencyMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L),
            )
          )
        }
      }
    }
  }

  private fun runReplicatePredictionText(
    endpointBaseUrl: String,
    modelName: String,
    systemPrompt: String,
    userPrompt: String,
    apiKey: String,
    scheme: AiAuthScheme,
    headers: Map<String, String>,
    secrets: List<String>,
    startedAt: Long,
  ): Result<AiGenerationResponse> {
    val parts = modelName.split('/', limit = 2)
    if (parts.size != 2) {
      return Result.failure(IllegalStateException("Replicate model ID must be owner/name."))
    }
    val payload =
      JSONObject()
        .put(
          "input",
          JSONObject()
            .put("prompt", userPrompt)
            .apply { if (systemPrompt.isNotBlank()) put("system_prompt", systemPrompt) },
        )
    val req =
      Request.Builder()
        .url("$endpointBaseUrl/models/${URLEncoder.encode(parts[0], "UTF-8")}/${URLEncoder.encode(parts[1], "UTF-8")}/predictions")
        .post(payload.toString().toRequestBody(jsonMediaType))
        .header("Accept", "application/json")
        .header("Content-Type", "application/json")
        .header("Prefer", "wait=30")
        .applyAuthScheme(scheme, apiKey, headers)
        .applyExtraHeaders(headers)
        .build()
    return httpClient.newCall(req).execute().use { resp ->
      val raw = resp.body?.string().orEmpty()
      if (!resp.isSuccessful) {
        Result.failure(IllegalStateException(extractHttpErrorMessage(resp.code, raw, secrets)))
      } else {
        val obj = JSONObject(raw)
        val outArr = obj.optJSONArray("output")
        val text =
          if (outArr != null) {
            (0 until outArr.length()).joinToString("") { outArr.optString(it) }.trim()
          } else {
            obj.optString("output").trim()
          }
        if (text.isEmpty()) {
          Result.failure(IllegalStateException("Replicate prediction status=${obj.optString("status")} without text output."))
        } else {
          Result.success(AiGenerationResponse(text, modelName, System.currentTimeMillis() - startedAt))
        }
      }
    }
  }

  private fun downloadHttpsImageBase64(url: String): String {
    if (!url.startsWith("https://")) return ""
    val imgReq = Request.Builder().url(url).get().build()
    return httpClient.newCall(imgReq).execute().use { resp ->
      if (!resp.isSuccessful) ""
      else resp.body?.bytes()?.takeIf { it.isNotEmpty() }?.let { Base64.encodeToString(it, Base64.NO_WRAP) }.orEmpty()
    }
  }
}

private class SpecializedHttpStatusException(
  val statusCode: Int,
  override val message: String,
) : Exception(message)

internal fun Request.Builder.applyAuthScheme(
  scheme: AiAuthScheme,
  apiKey: String,
  extraHeaders: Map<String, String>,
): Request.Builder {
  val hasExplicitAuth =
    extraHeaders.keys.any {
      it.equals("Authorization", ignoreCase = true) ||
        it.equals("x-api-key", ignoreCase = true) ||
        it.equals("x-goog-api-key", ignoreCase = true) ||
        it.equals("xi-api-key", ignoreCase = true) ||
        it.equals("x-key", ignoreCase = true) ||
        it.equals("Api-Key", ignoreCase = true)
    }
  if (apiKey.isBlank() || hasExplicitAuth || scheme == AiAuthScheme.NONE) return this
  when (scheme) {
    AiAuthScheme.BEARER -> header("Authorization", "Bearer $apiKey")
    AiAuthScheme.X_API_KEY -> header("x-api-key", apiKey)
    AiAuthScheme.X_GOOG_API_KEY -> header("x-goog-api-key", apiKey)
    AiAuthScheme.XI_API_KEY -> header("xi-api-key", apiKey)
    AiAuthScheme.TOKEN -> header("Authorization", "Token $apiKey")
    AiAuthScheme.RAW_AUTHORIZATION -> header("Authorization", apiKey)
    AiAuthScheme.KEY_PREFIX -> header("Authorization", "Key $apiKey")
    AiAuthScheme.X_KEY -> header("x-key", apiKey)
    AiAuthScheme.API_KEY_HEADER -> header("Api-Key", apiKey)
    AiAuthScheme.NONE -> Unit
  }
  return this
}
