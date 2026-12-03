package com.example.data.remote

import android.content.Context
import android.util.Log
import com.example.data.remote.ai.extractHttpErrorMessage
import com.example.data.security.AndroidKeystoreVault
import com.example.domain.model.HttpExecutionPreview
import com.example.domain.model.McpToolSummary
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class McpDiscoveryResult(
  val ok: Boolean,
  val serverTitle: String,
  val protocolVersion: String,
  val tools: List<McpToolSummary>,
  val resourcesCount: Int,
  val promptsCount: Int,
  val errorMessage: String? = null,
)

data class McpToolCallResult(
  val ok: Boolean,
  val toolName: String,
  val output: String? = null,
  val isError: Boolean = false,
  val errorMessage: String? = null,
  val durationMs: Long = 0L,
)

class AutomationHttpClient(private val vault: AndroidKeystoreVault) {
  private val client =
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(25, TimeUnit.SECONDS)
      .writeTimeout(20, TimeUnit.SECONDS)
      .build()

  fun isAllowedEndpointUrl(url: String): Boolean {
    val clean = url.trim()
    val parsed = clean.toHttpUrlOrNull() ?: return false
    if (parsed.host.isBlank()) return false
    val lower = clean.lowercase()
    return lower.startsWith("https://") ||
      lower.startsWith("http://localhost") ||
      lower.startsWith("http://127.0.0.1") ||
      lower.startsWith("http://10.0.2.2")
  }

  suspend fun executeHttpRequest(
    url: String,
    method: String,
    headersRaw: String,
    bodyPayload: String,
    authType: String = "none",
    secretId: String? = null,
  ): HttpExecutionPreview =
    withContext(Dispatchers.IO) {
      val cleanUrl = url.trim()
      if (!isAllowedEndpointUrl(cleanUrl)) {
        return@withContext HttpExecutionPreview(
          url = cleanUrl,
          method = method,
          statusCode = 0,
          durationMs = 0L,
          responseHeaders = "",
          responseBody = "",
          succeeded = false,
          errorMessage = "Only HTTPS endpoints (or local dev hosts) are permitted.",
        )
      }

      val knownSecrets = mutableListOf<String>()
      val secretValue = secretId?.let { vault.readSecret(it) }?.also { knownSecrets += it }

      val started = System.currentTimeMillis()
      try {
        val builder = Request.Builder().url(cleanUrl)
        headersRaw.lines().forEach { line ->
          val idx = line.indexOf(':')
          if (idx > 0) {
            val k = line.substring(0, idx).trim()
            val v = line.substring(idx + 1).trim()
            if (k.isNotEmpty() && v.isNotEmpty()) {
              builder.addHeader(k, v)
            }
          }
        }
        when (authType.lowercase()) {
          "bearer", "oauth" -> if (!secretValue.isNullOrBlank()) builder.header("Authorization", "Bearer $secretValue")
          "api_key" -> if (!secretValue.isNullOrBlank()) builder.header("X-API-Key", secretValue)
        }

        val upperMethod = method.uppercase()
        val requestBody =
          if (upperMethod in listOf("POST", "PUT", "PATCH")) {
            bodyPayload.ifBlank { "{}" }.toRequestBody("application/json; charset=utf-8".toMediaType())
          } else {
            null
          }
        builder.method(upperMethod, requestBody)

        client.newCall(builder.build()).execute().use { response ->
          val elapsed = System.currentTimeMillis() - started
          val rawBody = response.body?.string().orEmpty().take(8000)
          val headersText =
            response.headers.toMultimap().entries.joinToString("\n") { (k, vals) ->
              "$k: ${vals.joinToString(", ")}"
            }
          HttpExecutionPreview(
            url = cleanUrl,
            method = upperMethod,
            statusCode = response.code,
            durationMs = elapsed,
            responseHeaders = AndroidKeystoreVault.redactSecrets(headersText, knownSecrets),
            responseBody = AndroidKeystoreVault.redactSecrets(rawBody, knownSecrets),
            succeeded = response.isSuccessful,
            errorMessage = if (response.isSuccessful) null else "HTTP ${response.code}: ${response.message}",
          )
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        val elapsed = System.currentTimeMillis() - started
        HttpExecutionPreview(
          url = cleanUrl,
          method = method.uppercase(),
          statusCode = 0,
          durationMs = elapsed,
          responseHeaders = "",
          responseBody = "",
          succeeded = false,
          errorMessage = AndroidKeystoreVault.redactSecrets(e.localizedMessage ?: "Request failed", knownSecrets),
        )
      }
    }

  suspend fun discoverMcpCapabilities(
    endpointUrl: String,
    authMode: String,
    secretId: String? = null,
  ): McpDiscoveryResult =
    withContext(Dispatchers.IO) {
      val cleanUrl = endpointUrl.trim()
      if (!isAllowedEndpointUrl(cleanUrl)) {
        return@withContext McpDiscoveryResult(
          ok = false,
          serverTitle = "",
          protocolVersion = "",
          tools = emptyList(),
          resourcesCount = 0,
          promptsCount = 0,
          errorMessage = "MCP endpoint must use HTTPS.",
        )
      }
      val secretValue = secretId?.let { vault.readSecret(it) }
      try {
        val initBody =
          JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", 1)
            put("method", "initialize")
            put(
              "params",
              JSONObject().apply {
                put("protocolVersion", "2025-03-26")
                put("capabilities", JSONObject())
                put(
                  "clientInfo",
                  JSONObject().apply {
                    put("name", "LWflow-Android")
                    put("version", "2.0.0")
                  },
                )
              },
            )
          }

        val initResponse = postJsonRpc(cleanUrl, initBody.toString(), authMode, secretValue)
        if (initResponse.first !in 200..299) {
          return@withContext McpDiscoveryResult(
            ok = false,
            serverTitle = "",
            protocolVersion = "",
            tools = emptyList(),
            resourcesCount = 0,
            promptsCount = 0,
            errorMessage = "MCP initialize failed with HTTP ${initResponse.first}",
          )
        }

        val initJson = parseJsonRpcPayload(initResponse.second)
        val initResult = initJson.optJSONObject("result") ?: JSONObject()
        val serverInfo = initResult.optJSONObject("serverInfo")
        val serverTitle = serverInfo?.optString("name").orEmpty()
        val protocolVersion = initResult.optString("protocolVersion")

        val toolsReq =
          JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", 2)
            put("method", "tools/list")
            put("params", JSONObject())
          }
        val toolsResp = postJsonRpc(cleanUrl, toolsReq.toString(), authMode, secretValue)
        val tools = mutableListOf<McpToolSummary>()
        if (toolsResp.first in 200..299) {
          val toolsJson = parseJsonRpcPayload(toolsResp.second)
          val toolsArr = toolsJson.optJSONObject("result")?.optJSONArray("tools") ?: JSONArray()
          for (i in 0 until minOf(toolsArr.length(), 50)) {
            val item = toolsArr.optJSONObject(i) ?: continue
            tools +=
              McpToolSummary(
                name = item.optString("name"),
                description = item.optString("description"),
                inputSchemaSummary = item.optJSONObject("inputSchema")?.toString() ?: "{}",
              )
          }
        }

        val resCount = countListField(cleanUrl, "resources/list", "resources", authMode, secretValue)
        val promptCount = countListField(cleanUrl, "prompts/list", "prompts", authMode, secretValue)

        McpDiscoveryResult(
          ok = true,
          serverTitle = serverTitle,
          protocolVersion = protocolVersion,
          tools = tools,
          resourcesCount = resCount,
          promptsCount = promptCount,
        )
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        McpDiscoveryResult(
          ok = false,
          serverTitle = "",
          protocolVersion = "",
          tools = emptyList(),
          resourcesCount = 0,
          promptsCount = 0,
          errorMessage = e.localizedMessage ?: "Failed connecting to MCP server.",
        )
      }
    }

  /**
   * Invoke a single tool on a connected MCP server via JSON-RPC 2.0 `tools/call`.
   * Returns the tool output (or structured error) without logging secrets.
   */
  suspend fun callMcpTool(
    endpointUrl: String,
    authMode: String,
    secretId: String?,
    toolName: String,
    arguments: Map<String, Any>?,
  ): McpToolCallResult =
    withContext(Dispatchers.IO) {
      val cleanUrl = endpointUrl.trim()
      val started = System.currentTimeMillis()
      val knownSecrets = mutableListOf<String>()
      val secretValue = secretId?.let { vault.readSecret(it)?.also { knownSecrets += it } }

      if (!isAllowedEndpointUrl(cleanUrl)) {
        return@withContext McpToolCallResult(
          ok = false,
          toolName = toolName,
          errorMessage = "MCP endpoint must use HTTPS.",
        )
      }

      try {
        val params = JSONObject().apply {
          put("name", toolName)
          put("arguments", if (arguments.isNullOrEmpty()) JSONObject() else JSONObject(arguments))
        }
        val req =
          JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", System.currentTimeMillis())
            put("method", "tools/call")
            put("params", params)
          }

        val (code, body) = postJsonRpc(cleanUrl, req.toString(), authMode, secretValue)
        val elapsed = System.currentTimeMillis() - started

        if (code !in 200..299) {
          return@withContext McpToolCallResult(
            ok = false,
            toolName = toolName,
            isError = true,
            errorMessage = extractHttpErrorMessage(code, body, knownSecrets),
            durationMs = elapsed,
          )
        }

        val result = parseJsonRpcPayload(body).optJSONObject("result") ?: JSONObject()
        val error = result.optJSONObject("error")
        if (error != null) {
          return@withContext McpToolCallResult(
            ok = false,
            toolName = toolName,
            isError = true,
            errorMessage = error.optString("message").ifBlank { "Tool call error." },
            durationMs = elapsed,
          )
        }

        val content = result.optJSONObject("content")
        val output = when {
          content != null && content.optJSONArray("text") != null ->
            content.optJSONArray("text").toString()
          result.optString("output").isNotEmpty() -> result.optString("output")
          else -> result.toString()
        }

        McpToolCallResult(
          ok = true,
          toolName = toolName,
          output = output.takeIf { it.isNotEmpty() }.orElse { result.toString() },
          durationMs = elapsed,
        )
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        val elapsed = System.currentTimeMillis() - started
        McpToolCallResult(
          ok = false,
          toolName = toolName,
          isError = true,
          errorMessage = e.localizedMessage ?: "Tool call failed.",
          durationMs = elapsed,
        )
      }
    }

  private fun countListField(
    url: String,
    rpcMethod: String,
    fieldKey: String,
    authMode: String,
    secretValue: String?,
  ): Int {
    return try {
      val req =
        JSONObject().apply {
          put("jsonrpc", "2.0")
          put("id", 3)
          put("method", rpcMethod)
          put("params", JSONObject())
        }
      val (code, body) = postJsonRpc(url, req.toString(), authMode, secretValue)
      if (code !in 200..299) 0
      else parseJsonRpcPayload(body).optJSONObject("result")?.optJSONArray(fieldKey)?.length() ?: 0
    } catch (_: Exception) {
      0
    }
  }

  private fun postJsonRpc(
    url: String,
    jsonPayload: String,
    authMode: String,
    secretValue: String?,
  ): Pair<Int, String> {
    val builder =
      Request.Builder()
        .url(url)
        .header("Accept", "application/json, text/event-stream")
        .post(jsonPayload.toRequestBody("application/json; charset=utf-8".toMediaType()))
    when (authMode.lowercase()) {
      "bearer", "oauth" -> if (!secretValue.isNullOrBlank()) builder.header("Authorization", "Bearer $secretValue")
      "api_key" -> if (!secretValue.isNullOrBlank()) builder.header("X-API-Key", secretValue)
    }
    client.newCall(builder.build()).execute().use { resp ->
      return resp.code to resp.body?.string().orEmpty()
    }
  }

  private fun parseJsonRpcPayload(raw: String): JSONObject {
    val trimmed = raw.trim()
    if (trimmed.startsWith("{")) return JSONObject(trimmed)
    // Support SSE data: lines in Streamable HTTP responses
    val dataLine =
      trimmed.lines().firstOrNull { it.startsWith("data:") }?.removePrefix("data:")?.trim()
    return if (!dataLine.isNullOrBlank() && dataLine.startsWith("{")) JSONObject(dataLine) else JSONObject()
  }
}

class AiAgentExecutor(private val context: Context) {
  companion object {
    private const val TAG = "LwflowAiExecutor"
    private val ALLOWED_GEMINI_MODELS = setOf("gemini-3.8-flash", "gemini-3.5-flash-lite", "gemini-4-argon")
    private val FALLBACK_ORDER = listOf("gemini-3.5-flash-lite", "gemini-3.8-flash", "gemini-4-argon")

    private fun isTransientCapacityError(error: Exception): Boolean {
      val msg = error.message.orEmpty().lowercase()
      return msg.contains("high demand") ||
        msg.contains("overloaded") ||
        msg.contains("503") ||
        msg.contains("unavailable") ||
        msg.contains("resource_exhausted") ||
        msg.contains("rate limit") ||
        msg.contains("try again later")
    }
  }

  private val defaultModel by lazy {
    Firebase.ai.generativeModel(modelName = "gemini-3.8-flash")
  }

  private fun buildModel(modelName: String, systemPrompt: String, temperature: Double) =
    if (modelName == "gemini-3.8-flash" && systemPrompt.isBlank()) {
      defaultModel
    } else {
      Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig =
          generationConfig {
            this.temperature = temperature.toFloat().coerceIn(0f, 2f)
          },
        systemInstruction =
          if (systemPrompt.isNotBlank()) content { text(systemPrompt) } else null,
      )
    }

  suspend fun runPrompt(
    modelId: String,
    systemPrompt: String,
    userInput: String,
    temperature: Double,
  ): Result<String> {
    if (!initializeFirebaseSafely(context)) {
      return Result.failure(
        IllegalStateException("Firebase AI Logic is unavailable (missing or placeholder google-services.json).")
      )
    }
    val selectedModelId =
      if (modelId in ALLOWED_GEMINI_MODELS) modelId else "gemini-3.8-flash"
    val promptText = userInput.ifBlank { "Summarize workspace readiness." }
    val candidates = buildList {
      add(selectedModelId)
      FALLBACK_ORDER.filter { it != selectedModelId }.forEach(::add)
    }

    return try {
      withTimeout(60_000L) {
        var lastError: Exception? = null
        for ((index, candidateModel) in candidates.withIndex()) {
          val maxAttempts = if (index == 0) 2 else 1
          for (attempt in 1..maxAttempts) {
            try {
              val model = buildModel(candidateModel, systemPrompt, temperature)
              val response = model.generateContent(promptText)
              val output = response.text?.trim()
              if (!output.isNullOrEmpty()) {
                return@withTimeout Result.success(output)
              }
              lastError = IllegalStateException("Gemini returned an empty response.")
            } catch (e: CancellationException) {
              throw e
            } catch (e: Exception) {
              lastError = e
              if (!isTransientCapacityError(e)) {
                Log.e(TAG, "Firebase AI Logic execution failed on $candidateModel", e)
                return@withTimeout Result.failure(e)
              }
              Log.w(TAG, "Transient capacity error on $candidateModel (attempt $attempt/$maxAttempts): ${e.message}")
              if (attempt < maxAttempts) {
                delay(900L)
              }
            }
          }
        }
        Result.failure(lastError ?: IllegalStateException("Gemini request failed."))
      }
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "AI execution timed out", e)
      Result.failure(IllegalStateException("AI request timed out after 60 seconds."))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Firebase AI Logic execution failed", e)
      Result.failure(e)
    }
  }
}
