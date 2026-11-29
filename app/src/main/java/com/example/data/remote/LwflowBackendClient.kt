package com.example.data.remote

import com.example.data.security.AndroidKeystoreVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class BackendHealthSnapshot(
  val reachable: Boolean,
  val status: String,
  val storageDetail: String,
  val redisDetail: String,
  val temporalDetail: String,
  val errorMessage: String? = null,
)

data class BackendApiResponse(
  val ok: Boolean,
  val statusCode: Int,
  val payload: JSONObject?,
  val errorMessage: String? = null,
)

/**
 * Typed REST client connecting the LWflow Android app to the `lwflow-backend` NestJS API (`/api/v1`).
 * Never fakes backend connectivity: returns explicit failure states when no server is configured or reachable.
 */
class LwflowBackendClient {
  private val http =
    OkHttpClient.Builder()
      .connectTimeout(10, TimeUnit.SECONDS)
      .readTimeout(25, TimeUnit.SECONDS)
      .writeTimeout(20, TimeUnit.SECONDS)
      .build()

  fun isValidBackendUrl(baseUrl: String): Boolean {
    val clean = baseUrl.trim().trimEnd('/')
    val parsed = clean.toHttpUrlOrNull() ?: return false
    if (parsed.host.isBlank()) return false
    val lower = clean.lowercase()
    return lower.startsWith("https://") ||
      lower.startsWith("http://10.0.2.2") ||
      lower.startsWith("http://127.0.0.1") ||
      lower.startsWith("http://localhost")
  }

  suspend fun checkHealthReady(baseUrl: String): BackendHealthSnapshot =
    withContext(Dispatchers.IO) {
      val cleanBase = baseUrl.trim().trimEnd('/')
      if (!isValidBackendUrl(cleanBase)) {
        return@withContext BackendHealthSnapshot(
          reachable = false,
          status = "invalid_url",
          storageDetail = "unconfigured",
          redisDetail = "unconfigured",
          temporalDetail = "unconfigured",
          errorMessage = "Backend URL must use HTTPS (or http://10.0.2.2 / http://localhost for local dev).",
        )
      }
      val req = Request.Builder().url("$cleanBase/api/v1/health/ready").get().build()
      try {
        http.newCall(req).execute().use { res ->
          val raw = res.body?.string().orEmpty()
          if (!res.isSuccessful) {
            return@withContext BackendHealthSnapshot(
              reachable = false,
              status = "http_${res.code}",
              storageDetail = "unknown",
              redisDetail = "unknown",
              temporalDetail = "unknown",
              errorMessage = "Backend health probe returned HTTP ${res.code}",
            )
          }
          val root = JSONObject(raw)
          val data = root.optJSONObject("data") ?: root
          val deps = data.optJSONObject("dependencies") ?: JSONObject()
          BackendHealthSnapshot(
            reachable = true,
            status = data.optString("status", "ready"),
            storageDetail = deps.optString("storage", "unknown"),
            redisDetail = deps.optString("redis", "unknown"),
            temporalDetail = deps.optString("temporal", "unknown"),
          )
        }
      } catch (e: Exception) {
        BackendHealthSnapshot(
          reachable = false,
          status = "unreachable",
          storageDetail = "unreachable",
          redisDetail = "unreachable",
          temporalDetail = "unreachable",
          errorMessage = e.localizedMessage ?: "Failed reaching LWflow backend",
        )
      }
    }

  suspend fun postJson(
    baseUrl: String,
    apiPath: String,
    body: JSONObject,
    bearerToken: String? = null,
    workspaceId: String? = null,
  ): BackendApiResponse =
    withContext(Dispatchers.IO) {
      val cleanBase = baseUrl.trim().trimEnd('/')
      if (!isValidBackendUrl(cleanBase)) {
        return@withContext BackendApiResponse(
          ok = false,
          statusCode = 0,
          payload = null,
          errorMessage = "Invalid backend base URL.",
        )
      }
      val normalizedPath = if (apiPath.startsWith("/")) apiPath else "/$apiPath"
      val secrets = listOfNotNull(bearerToken?.takeIf { it.isNotBlank() })
      val reqBuilder =
        Request.Builder()
          .url("$cleanBase/api/v1$normalizedPath")
          .post(body.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
          .header("Accept", "application/json")
      if (!bearerToken.isNullOrBlank()) {
        reqBuilder.header("Authorization", "Bearer $bearerToken")
      }
      if (!workspaceId.isNullOrBlank()) {
        reqBuilder.header("x-workspace-id", workspaceId)
      }
      try {
        http.newCall(reqBuilder.build()).execute().use { res ->
          val text = AndroidKeystoreVault.redactSecrets(res.body?.string().orEmpty(), secrets)
          val parsed = runCatching { JSONObject(text) }.getOrNull()
          BackendApiResponse(
            ok = res.isSuccessful,
            statusCode = res.code,
            payload = parsed,
            errorMessage = if (res.isSuccessful) null else parsed?.optJSONObject("error")?.optString("message") ?: "HTTP ${res.code}",
          )
        }
      } catch (e: Exception) {
        BackendApiResponse(
          ok = false,
          statusCode = 0,
          payload = null,
          errorMessage = AndroidKeystoreVault.redactSecrets(e.localizedMessage ?: "Network request failed", secrets),
        )
      }
    }

  suspend fun getJson(
    baseUrl: String,
    apiPath: String,
    bearerToken: String? = null,
    workspaceId: String? = null,
  ): BackendApiResponse =
    withContext(Dispatchers.IO) {
      val cleanBase = baseUrl.trim().trimEnd('/')
      if (!isValidBackendUrl(cleanBase)) {
        return@withContext BackendApiResponse(false, 0, null, "Invalid backend base URL.")
      }
      val normalizedPath = if (apiPath.startsWith("/")) apiPath else "/$apiPath"
      val secrets = listOfNotNull(bearerToken?.takeIf { it.isNotBlank() })
      val reqBuilder =
        Request.Builder()
          .url("$cleanBase/api/v1$normalizedPath")
          .get()
          .header("Accept", "application/json")
      if (!bearerToken.isNullOrBlank()) reqBuilder.header("Authorization", "Bearer $bearerToken")
      if (!workspaceId.isNullOrBlank()) reqBuilder.header("x-workspace-id", workspaceId)
      try {
        http.newCall(reqBuilder.build()).execute().use { res ->
          val text = AndroidKeystoreVault.redactSecrets(res.body?.string().orEmpty(), secrets)
          val parsed = runCatching { JSONObject(text) }.getOrNull()
          BackendApiResponse(
            ok = res.isSuccessful,
            statusCode = res.code,
            payload = parsed,
            errorMessage = if (res.isSuccessful) null else "HTTP ${res.code}",
          )
        }
      } catch (e: Exception) {
        BackendApiResponse(
          ok = false,
          statusCode = 0,
          payload = null,
          errorMessage = AndroidKeystoreVault.redactSecrets(e.localizedMessage ?: "Network request failed", secrets),
        )
      }
    }
}
