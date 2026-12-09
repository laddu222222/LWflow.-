package com.example.data.remote

import com.example.data.security.AndroidKeystoreVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.URLEncoder
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

data class BackendHealthSnapshot(
  val reachable: Boolean,
  val status: String,
  val storageDetail: String,
  val redisDetail: String,
  val temporalDetail: String,
  val errorMessage: String? = null,
  val latencyMs: Long = 0L,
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
      .readTimeout(45, TimeUnit.SECONDS)
      .writeTimeout(30, TimeUnit.SECONDS)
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
          errorMessage = "Server URL must start with https:// (or http://10.0.2.2 / http://localhost for local testing).",
        )
      }
      val startedAt = System.currentTimeMillis()
      val req = Request.Builder().url("$cleanBase/api/v1/health/ready").get().build()
      try {
        http.newCall(req).execute().use { res ->
          val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
          val raw = res.body?.string().orEmpty()
          if (!res.isSuccessful) {
            val friendlyHttp =
              when (res.code) {
                404 -> "Health endpoint (/api/v1/health/ready) not found. Verify this is an LWflow Server URL."
                401, 403 -> "Server rejected health check (HTTP ${res.code}). Check access settings."
                in 500..599 -> "LWflow Server is unavailable or still starting up (HTTP ${res.code})."
                else -> "Server health check failed with HTTP ${res.code}."
              }
            return@withContext BackendHealthSnapshot(
              reachable = false,
              status = "http_${res.code}",
              storageDetail = "unknown",
              redisDetail = "unknown",
              temporalDetail = "unknown",
              errorMessage = friendlyHttp,
              latencyMs = elapsed,
            )
          }
          val root = JSONObject(raw)
          val data = root.optJSONObject("data") ?: root
          val deps = data.optJSONObject("dependencies") ?: JSONObject()
          BackendHealthSnapshot(
            reachable = true,
            status = data.optString("status", "ready"),
            storageDetail = deps.optString("storage", "ready"),
            redisDetail = deps.optString("redis", "ready"),
            temporalDetail = deps.optString("temporal", "ready"),
            latencyMs = elapsed,
          )
        }
      } catch (e: Exception) {
        val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
        BackendHealthSnapshot(
          reachable = false,
          status = "unreachable",
          storageDetail = "unreachable",
          redisDetail = "unreachable",
          temporalDetail = "unreachable",
          errorMessage = formatBackendException(e, fallback = "Unable to reach your LWflow Server."),
          latencyMs = elapsed,
        )
      }
    }

  private fun formatBackendException(
    err: Exception,
    secrets: Collection<String> = emptyList(),
    fallback: String = "Network request failed.",
  ): String {
    val msgLower = err.localizedMessage.orEmpty().lowercase()
    return when {
      err is SocketTimeoutException || err is InterruptedIOException || msgLower.contains("timed out") || msgLower == "timeout" ->
        "Connection timed out reaching your LWflow Server. Verify the server is running and reachable."
      err is UnknownHostException || msgLower.contains("unable to resolve host") ->
        "Server host not found. Check the URL spelling and your internet connection."
      err is ConnectException || msgLower.contains("failed to connect") ->
        "Could not connect to the LWflow Server. Make sure the server is running and the port is accessible."
      err is SSLException ->
        "Secure HTTPS/TLS handshake failed with the server."
      else ->
        AndroidKeystoreVault.redactSecrets(err.localizedMessage ?: fallback, secrets)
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
          val errMsg =
            parsed?.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
              ?: parsed?.optString("message")?.takeIf { it.isNotBlank() }
              ?: "HTTP ${res.code}"
          BackendApiResponse(
            ok = res.isSuccessful,
            statusCode = res.code,
            payload = parsed,
            errorMessage = if (res.isSuccessful) null else errMsg,
          )
        }
      } catch (e: Exception) {
        BackendApiResponse(
          ok = false,
          statusCode = 0,
          payload = null,
          errorMessage = formatBackendException(e, secrets),
        )
      }
    }

  suspend fun patchJson(
    baseUrl: String,
    apiPath: String,
    body: JSONObject,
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
          .patch(body.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
          .header("Accept", "application/json")
      if (!bearerToken.isNullOrBlank()) reqBuilder.header("Authorization", "Bearer $bearerToken")
      if (!workspaceId.isNullOrBlank()) reqBuilder.header("x-workspace-id", workspaceId)
      try {
        http.newCall(reqBuilder.build()).execute().use { res ->
          val text = AndroidKeystoreVault.redactSecrets(res.body?.string().orEmpty(), secrets)
          val parsed = runCatching { JSONObject(text) }.getOrNull()
          val errMsg =
            parsed?.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
              ?: parsed?.optString("message")?.takeIf { it.isNotBlank() }
              ?: "HTTP ${res.code}"
          BackendApiResponse(
            ok = res.isSuccessful,
            statusCode = res.code,
            payload = parsed,
            errorMessage = if (res.isSuccessful) null else errMsg,
          )
        }
      } catch (e: Exception) {
        BackendApiResponse(
          ok = false,
          statusCode = 0,
          payload = null,
          errorMessage = formatBackendException(e, secrets),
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
          val errMsg =
            parsed?.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
              ?: parsed?.optString("message")?.takeIf { it.isNotBlank() }
              ?: "HTTP ${res.code}"
          BackendApiResponse(
            ok = res.isSuccessful,
            statusCode = res.code,
            payload = parsed,
            errorMessage = if (res.isSuccessful) null else errMsg,
          )
        }
      } catch (e: Exception) {
        BackendApiResponse(
          ok = false,
          statusCode = 0,
          payload = null,
          errorMessage = formatBackendException(e, secrets),
        )
      }
    }

  suspend fun deleteJson(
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
          .delete()
          .header("Accept", "application/json")
      if (!bearerToken.isNullOrBlank()) reqBuilder.header("Authorization", "Bearer $bearerToken")
      if (!workspaceId.isNullOrBlank()) reqBuilder.header("x-workspace-id", workspaceId)
      try {
        http.newCall(reqBuilder.build()).execute().use { res ->
          val text = AndroidKeystoreVault.redactSecrets(res.body?.string().orEmpty(), secrets)
          val parsed = runCatching { JSONObject(text) }.getOrNull()
          val errMsg =
            parsed?.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
              ?: parsed?.optString("message")?.takeIf { it.isNotBlank() }
              ?: "HTTP ${res.code}"
          BackendApiResponse(
            ok = res.isSuccessful,
            statusCode = res.code,
            payload = parsed,
            errorMessage = if (res.isSuccessful) null else errMsg,
          )
        }
      } catch (e: Exception) {
        BackendApiResponse(
          ok = false,
          statusCode = 0,
          payload = null,
          errorMessage = formatBackendException(e, secrets),
        )
      }
    }

  suspend fun login(
    baseUrl: String,
    email: String,
    password: String,
    mfaCode: String? = null,
  ): BackendApiResponse {
    val body =
      JSONObject()
        .put("email", email.trim())
        .put("password", password)
    if (!mfaCode.isNullOrBlank()) body.put("mfaCode", mfaCode.trim())
    return postJson(baseUrl, "/auth/login", body)
  }

  suspend fun register(
    baseUrl: String,
    email: String,
    password: String,
    displayName: String,
    workspaceName: String = "LWflow Workspace",
  ): BackendApiResponse {
    val body =
      JSONObject()
        .put("email", email.trim())
        .put("password", password)
        .put("displayName", displayName.trim().ifBlank { "LWflow Operator" })
        .put("workspaceName", workspaceName.trim().ifBlank { "LWflow Workspace" })
    return postJson(baseUrl, "/auth/register", body)
  }

  suspend fun getTerminalInfo(
    baseUrl: String,
    bearerToken: String,
    workspaceId: String,
  ): BackendApiResponse =
    getJson(baseUrl, "/terminal/info", bearerToken, workspaceId)

  suspend fun execTerminalCommand(
    baseUrl: String,
    bearerToken: String,
    workspaceId: String,
    command: String,
    cwd: String = "",
    timeoutMs: Int = 15000,
  ): BackendApiResponse {
    val body =
      JSONObject()
        .put("command", command)
        .put("timeoutMs", timeoutMs)
    if (cwd.isNotBlank()) body.put("cwd", cwd)
    return postJson(baseUrl, "/terminal/exec", body, bearerToken, workspaceId)
  }

  suspend fun listTerminalFiles(
    baseUrl: String,
    bearerToken: String,
    workspaceId: String,
    relPath: String = "",
  ): BackendApiResponse {
    val encoded = URLEncoder.encode(relPath, "UTF-8")
    return getJson(baseUrl, "/terminal/files?path=$encoded", bearerToken, workspaceId)
  }

  suspend fun readTerminalFile(
    baseUrl: String,
    bearerToken: String,
    workspaceId: String,
    relPath: String,
  ): BackendApiResponse {
    val encoded = URLEncoder.encode(relPath, "UTF-8")
    return getJson(baseUrl, "/terminal/file?path=$encoded", bearerToken, workspaceId)
  }

  suspend fun writeTerminalFile(
    baseUrl: String,
    bearerToken: String,
    workspaceId: String,
    relPath: String,
    content: String,
  ): BackendApiResponse {
    val body = JSONObject().put("path", relPath).put("content", content)
    return postJson(baseUrl, "/terminal/file", body, bearerToken, workspaceId)
  }

  suspend fun deleteTerminalFile(
    baseUrl: String,
    bearerToken: String,
    workspaceId: String,
    relPath: String,
  ): BackendApiResponse {
    val encoded = URLEncoder.encode(relPath, "UTF-8")
    return deleteJson(baseUrl, "/terminal/file?path=$encoded", bearerToken, workspaceId)
  }

  suspend fun runTerminalGit(
    baseUrl: String,
    bearerToken: String,
    workspaceId: String,
    action: String,
    message: String? = null,
    branch: String? = null,
    files: List<String> = emptyList(),
  ): BackendApiResponse {
    val body = JSONObject().put("action", action)
    if (!message.isNullOrBlank()) body.put("message", message)
    if (!branch.isNullOrBlank()) body.put("branch", branch)
    if (files.isNotEmpty()) body.put("files", JSONArray(files))
    return postJson(baseUrl, "/terminal/git", body, bearerToken, workspaceId)
  }

  suspend fun requestTerminalAiAssist(
    baseUrl: String,
    bearerToken: String,
    workspaceId: String,
    goal: String,
    recentOutput: String = "",
    cwd: String = "",
  ): BackendApiResponse {
    val body = JSONObject().put("goal", goal)
    if (recentOutput.isNotBlank()) body.put("recentOutput", recentOutput.take(3800))
    if (cwd.isNotBlank()) body.put("cwd", cwd)
    return postJson(baseUrl, "/terminal/ai-assist", body, bearerToken, workspaceId)
  }

  suspend fun generateImageViaBackend(
    baseUrl: String,
    bearerToken: String,
    workspaceId: String,
    providerKey: String,
    modelKey: String?,
    prompt: String,
    aspectRatio: String? = null,
    size: String? = null,
  ): BackendApiResponse {
    val body =
      JSONObject()
        .put("providerKey", providerKey)
        .put("prompt", prompt)
    if (!modelKey.isNullOrBlank()) body.put("modelKey", modelKey)
    if (!aspectRatio.isNullOrBlank()) body.put("aspectRatio", aspectRatio)
    if (!size.isNullOrBlank()) body.put("size", size)
    return postJson(baseUrl, "/ai/generate-image", body, bearerToken, workspaceId)
  }

  suspend fun generateVideoViaBackend(
    baseUrl: String,
    bearerToken: String,
    workspaceId: String,
    providerKey: String,
    modelKey: String?,
    prompt: String,
    aspectRatio: String? = null,
    durationSeconds: Int? = null,
  ): BackendApiResponse {
    val body =
      JSONObject()
        .put("providerKey", providerKey)
        .put("prompt", prompt)
    if (!modelKey.isNullOrBlank()) body.put("modelKey", modelKey)
    if (!aspectRatio.isNullOrBlank()) body.put("aspectRatio", aspectRatio)
    if (durationSeconds != null) body.put("durationSeconds", durationSeconds)
    return postJson(baseUrl, "/ai/generate-video", body, bearerToken, workspaceId)
  }

  suspend fun getMediaJobStatus(
    baseUrl: String,
    bearerToken: String,
    workspaceId: String,
    jobId: String,
  ): BackendApiResponse =
    getJson(baseUrl, "/ai/jobs/${URLEncoder.encode(jobId, "UTF-8")}", bearerToken, workspaceId)

  suspend fun createBrowserAutomationTask(
    baseUrl: String,
    bearerToken: String,
    workspaceId: String,
    title: String,
    targetUrl: String,
    steps: JSONArray,
  ): BackendApiResponse {
    val body =
      JSONObject()
        .put("title", title)
        .put("targetUrl", targetUrl)
        .put("steps", steps)
    return postJson(baseUrl, "/browser/tasks", body, bearerToken, workspaceId)
  }

  suspend fun listAiChatSessions(
    baseUrl: String,
    bearerToken: String,
    workspaceId: String,
    q: String? = null,
    isPinned: Boolean? = null,
    isArchived: Boolean? = null,
  ): BackendApiResponse {
    val sb = StringBuilder("/ai/chat/sessions?")
    if (!q.isNullOrBlank()) sb.append("q=${URLEncoder.encode(q, "UTF-8")}&")
    if (isPinned != null) sb.append("isPinned=$isPinned&")
    if (isArchived != null) sb.append("isArchived=$isArchived&")
    return getJson(baseUrl, sb.toString(), bearerToken, workspaceId)
  }

  suspend fun createAiChatSession(
    baseUrl: String,
    bearerToken: String,
    workspaceId: String,
    title: String? = null,
    initialMessage: String? = null,
  ): BackendApiResponse {
    val body = JSONObject()
    if (!title.isNullOrBlank()) body.put("title", title)
    if (!initialMessage.isNullOrBlank()) body.put("initialMessage", initialMessage)
    return postJson(baseUrl, "/ai/chat/sessions", body, bearerToken, workspaceId)
  }

  suspend fun getAiChatSession(
    baseUrl: String,
    bearerToken: String,
    workspaceId: String,
    sessionId: String,
  ): BackendApiResponse =
    getJson(baseUrl, "/ai/chat/sessions/$sessionId", bearerToken, workspaceId)

  suspend fun updateAiChatSession(
    baseUrl: String,
    bearerToken: String,
    workspaceId: String,
    sessionId: String,
    title: String? = null,
    isPinned: Boolean? = null,
    isArchived: Boolean? = null,
  ): BackendApiResponse {
    val body = JSONObject()
    if (title != null) body.put("title", title)
    if (isPinned != null) body.put("isPinned", isPinned)
    if (isArchived != null) body.put("isArchived", isArchived)
    return patchJson(baseUrl, "/ai/chat/sessions/$sessionId", body, bearerToken, workspaceId)
  }

  suspend fun deleteAiChatSession(
    baseUrl: String,
    bearerToken: String,
    workspaceId: String,
    sessionId: String,
  ): BackendApiResponse =
    deleteJson(baseUrl, "/ai/chat/sessions/$sessionId", bearerToken, workspaceId)

  suspend fun addAiChatMessage(
    baseUrl: String,
    bearerToken: String,
    workspaceId: String,
    sessionId: String,
    role: String,
    content: String,
  ): BackendApiResponse {
    val body = JSONObject().put("role", role).put("content", content)
    return postJson(baseUrl, "/ai/chat/sessions/$sessionId/messages", body, bearerToken, workspaceId)
  }

  suspend fun listAiWorkflowHistory(
    baseUrl: String,
    bearerToken: String,
    workspaceId: String,
    q: String? = null,
    isArchived: Boolean? = null,
  ): BackendApiResponse {
    val sb = StringBuilder("/ai/workflow/history?")
    if (!q.isNullOrBlank()) sb.append("q=${URLEncoder.encode(q, "UTF-8")}&")
    if (isArchived != null) sb.append("isArchived=$isArchived&")
    return getJson(baseUrl, sb.toString(), bearerToken, workspaceId)
  }

  suspend fun saveAiWorkflowHistory(
    baseUrl: String,
    bearerToken: String,
    workspaceId: String,
    title: String,
    prompt: String,
    workflowSnapshotJson: JSONObject,
    versionNumber: Int = 1,
  ): BackendApiResponse {
    val body = JSONObject()
      .put("title", title)
      .put("prompt", prompt)
      .put("workflowSnapshotJson", workflowSnapshotJson)
      .put("versionNumber", versionNumber)
    return postJson(baseUrl, "/ai/workflow/history", body, bearerToken, workspaceId)
  }

  suspend fun updateAiWorkflowHistory(
    baseUrl: String,
    bearerToken: String,
    workspaceId: String,
    historyId: String,
    title: String? = null,
    isArchived: Boolean? = null,
  ): BackendApiResponse {
    val body = JSONObject()
    if (title != null) body.put("title", title)
    if (isArchived != null) body.put("isArchived", isArchived)
    return patchJson(baseUrl, "/ai/workflow/history/$historyId", body, bearerToken, workspaceId)
  }

  suspend fun deleteAiWorkflowHistory(
    baseUrl: String,
    bearerToken: String,
    workspaceId: String,
    historyId: String,
  ): BackendApiResponse =
    deleteJson(baseUrl, "/ai/workflow/history/$historyId", bearerToken, workspaceId)

  suspend fun listPluginCapabilities(
    baseUrl: String,
    bearerToken: String,
    workspaceId: String,
  ): BackendApiResponse =
    getJson(baseUrl, "/plugins/capabilities", bearerToken, workspaceId)

  suspend fun validateWorkflowProposal(
    baseUrl: String,
    bearerToken: String,
    workspaceId: String,
    nodes: JSONArray,
    connections: JSONArray,
  ): BackendApiResponse {
    val body =
      JSONObject()
        .put("nodes", nodes)
        .put("connections", connections)
    return postJson(baseUrl, "/workflows/validate", body, bearerToken, workspaceId)
  }

  suspend fun requestExecutionApproval(
    baseUrl: String,
    bearerToken: String,
    workspaceId: String,
    workflowId: String,
    executionId: String,
    nodeId: String,
    actionSummary: String,
    policyReason: String,
    idempotencyKey: String,
  ): BackendApiResponse {
    val body =
      JSONObject()
        .put("workflowId", workflowId)
        .put("executionId", executionId)
        .put("nodeId", nodeId)
        .put("actionSummary", actionSummary)
        .put("policyReason", policyReason)
        .put("idempotencyKey", idempotencyKey)
    return postJson(baseUrl, "/approvals/request", body, bearerToken, workspaceId)
  }

  suspend fun resolveExecutionApproval(
    baseUrl: String,
    bearerToken: String,
    workspaceId: String,
    approvalId: String,
    approve: Boolean,
  ): BackendApiResponse {
    val body = JSONObject().put("decision", if (approve) "approved" else "rejected")
    return postJson(baseUrl, "/approvals/${URLEncoder.encode(approvalId, "UTF-8")}/resolve", body, bearerToken, workspaceId)
  }

  suspend fun startWorkflowRun(
    baseUrl: String,
    bearerToken: String,
    workspaceId: String,
    workflowId: String,
    idempotencyKey: String,
    triggerInputs: JSONObject = JSONObject(),
  ): BackendApiResponse {
    val body =
      JSONObject()
        .put("workflowId", workflowId)
        .put("idempotencyKey", idempotencyKey)
        .put("triggerInputs", triggerInputs)
    return postJson(baseUrl, "/executions/run", body, bearerToken, workspaceId)
  }

  suspend fun cancelWorkflowRun(
    baseUrl: String,
    bearerToken: String,
    workspaceId: String,
    executionId: String,
  ): BackendApiResponse =
    postJson(baseUrl, "/executions/${URLEncoder.encode(executionId, "UTF-8")}/cancel", JSONObject(), bearerToken, workspaceId)
}
