package com.example.domain.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class AiConnectionMode(val wireValue: String, val label: String) {
  CUSTOM("custom", "Custom"),
  DIRECT_API("direct_api", "Direct API");

  companion object {
    fun fromWire(raw: String?): AiConnectionMode? =
      entries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) }
  }
}

enum class AiModelConnectionStatus(val wireValue: String, val label: String) {
  NOT_TESTED("not_tested", "Not Tested"),
  TESTING("testing", "Testing"),
  CONNECTED("connected", "Connected"),
  FAILED("failed", "Failed"),
  DISCONNECTED("disconnected", "Disconnected");

  companion object {
    fun fromWire(raw: String?): AiModelConnectionStatus =
      entries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) } ?: NOT_TESTED
  }
}

enum class AiProtocol(val wireValue: String, val displayLabel: String) {
  OPENAI_COMPATIBLE("openai_compatible", "OpenAI-Compatible REST"),
  ANTHROPIC_MESSAGES("anthropic_messages", "Anthropic Messages API"),
  GOOGLE_GEMINI("google_gemini", "Google Gemini REST"),
  HUGGING_FACE("hugging_face", "Hugging Face Inference API");

  companion object {
    fun fromWire(raw: String?): AiProtocol =
      entries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) } ?: OPENAI_COMPATIBLE
  }
}

data class AiModelConfig(
  val id: String = "aim_${UUID.randomUUID().toString().replace("-", "").take(12)}",
  val mode: AiConnectionMode,
  val modelName: String,
  val baseUrl: String = "",
  val resolvedProviderName: String = "",
  val resolvedProtocol: AiProtocol = AiProtocol.OPENAI_COMPATIBLE,
  val maskedKeyHint: String = "",
  val hasKey: Boolean = false,
  val isActive: Boolean = false,
  val isDefault: Boolean = false,
  val status: AiModelConnectionStatus = AiModelConnectionStatus.NOT_TESTED,
  val lastResponseTimeMs: Long? = null,
  val lastTestedEpochMs: Long = 0L,
  val lastErrorMessage: String? = null,
) {
  val isVerifiedConnected: Boolean
    get() = status == AiModelConnectionStatus.CONNECTED && hasKey

  val isUsableForInference: Boolean
    get() = isVerifiedConnected && isActive

  fun secretAlias(): String = "ai_model_$id"

  fun duplicateSignature(): String {
    val normModel = modelName.trim().lowercase()
    val normUrl =
      if (mode == AiConnectionMode.CUSTOM) {
        baseUrl.trim().trimEnd('/').lowercase()
      } else {
        ""
      }
    return "${mode.wireValue}|$normModel|$normUrl"
  }

  fun toJson(): JSONObject =
    JSONObject()
      .put("id", id)
      .put("mode", mode.wireValue)
      .put("modelName", modelName)
      .put("baseUrl", baseUrl)
      .put("resolvedProviderName", resolvedProviderName)
      .put("resolvedProtocol", resolvedProtocol.wireValue)
      .put("maskedKeyHint", maskedKeyHint)
      .put("hasKey", hasKey)
      .put("isActive", isActive)
      .put("isDefault", isDefault)
      .put("status", status.wireValue)
      .put("lastResponseTimeMs", lastResponseTimeMs ?: JSONObject.NULL)
      .put("lastTestedEpochMs", lastTestedEpochMs)
      .put("lastErrorMessage", lastErrorMessage ?: JSONObject.NULL)

  companion object {
    fun fromJson(obj: JSONObject): AiModelConfig? {
      val mode = AiConnectionMode.fromWire(obj.optString("mode")) ?: return null
      val id = obj.optString("id").trim()
      val modelName = obj.optString("modelName").trim()
      if (id.isBlank() || modelName.isBlank()) return null
      val rawStatus = AiModelConnectionStatus.fromWire(obj.optString("status"))
      val safeStatus =
        if (rawStatus == AiModelConnectionStatus.TESTING) AiModelConnectionStatus.NOT_TESTED else rawStatus
      val responseTime =
        if (obj.has("lastResponseTimeMs") && !obj.isNull("lastResponseTimeMs")) {
          obj.optLong("lastResponseTimeMs", -1L).takeIf { it >= 0L }
        } else {
          null
        }
      val errorMsg =
        if (obj.has("lastErrorMessage") && !obj.isNull("lastErrorMessage")) {
          obj.optString("lastErrorMessage").trim().takeIf { it.isNotEmpty() }
        } else {
          null
        }
      val hasKey = obj.optBoolean("hasKey", false)
      val verifiedConnected = safeStatus == AiModelConnectionStatus.CONNECTED && hasKey
      return AiModelConfig(
        id = id,
        mode = mode,
        modelName = modelName,
        baseUrl = if (mode == AiConnectionMode.CUSTOM) obj.optString("baseUrl").trim() else "",
        resolvedProviderName = obj.optString("resolvedProviderName").trim(),
        resolvedProtocol = AiProtocol.fromWire(obj.optString("resolvedProtocol")),
        maskedKeyHint = obj.optString("maskedKeyHint").trim(),
        hasKey = hasKey,
        isActive = verifiedConnected && obj.optBoolean("isActive", false),
        isDefault = verifiedConnected && obj.optBoolean("isDefault", false),
        status = safeStatus,
        lastResponseTimeMs = responseTime,
        lastTestedEpochMs = obj.optLong("lastTestedEpochMs", 0L),
        lastErrorMessage = errorMsg,
      )
    }

    fun parseList(raw: String): List<AiModelConfig> {
      if (raw.isBlank() || raw == "[]") return emptyList()
      return runCatching {
        val arr = JSONArray(raw)
        buildList {
          for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            fromJson(obj)?.let(::add)
          }
        }
      }.getOrDefault(emptyList())
    }

    fun serializeList(list: List<AiModelConfig>): String =
      JSONArray(list.map { it.toJson() }).toString()

    fun resolveDefaultModel(models: List<AiModelConfig>): AiModelConfig? =
      models.firstOrNull { it.isDefault && it.isUsableForInference }
        ?: models.firstOrNull { it.isUsableForInference }
  }
}
