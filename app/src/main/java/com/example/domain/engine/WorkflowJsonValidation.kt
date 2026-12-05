package com.example.domain.engine

import com.example.data.catalog.IntegrationCatalog
import com.example.data.remote.ai.AiCatalogModel
import com.example.data.remote.ai.AiChatTurn
import com.example.data.remote.ai.AiModelDiscoveryClient
import com.example.data.remote.ai.AiModelService
import com.example.data.remote.ai.AiProviderRegistry
import com.example.data.remote.ai.NoConnectedAiModelException
import com.example.domain.model.AiCapability
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiProtocol
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.NodeCategoryCatalog
import com.example.domain.model.NodeImplementationStatus
import com.example.domain.model.WorkflowNodeType
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.json.JSONTokener

class SafeWorkflowAiException(
  val userMessage: String,
  val diagnosticReason: String = userMessage,
  cause: Throwable? = null,
) : IllegalStateException(userMessage, cause)

internal sealed interface JsonObjectInspection {
  data class Complete(
    val json: JSONObject,
    val rawSlice: String,
  ) : JsonObjectInspection

  data class Truncated(
    val partialSlice: String,
    val reason: String,
  ) : JsonObjectInspection

  data class Invalid(
    val reason: String,
  ) : JsonObjectInspection
}

internal object WorkflowJsonValidation {
  private const val MAX_CONTINUATIONS = 2
  private const val MAX_SCHEMA_RETRIES = 1

  private val builtinIntegrationIds: Set<String> =
    setOf("gemini", "http", "mcp", "custom_http")

  private val nodeTypeWireAliases: Map<String, WorkflowNodeType> =
    mapOf(
      "control_error_handler" to WorkflowNodeType.ERROR_HANDLER,
    )

  private val implementedNodeTypes: Set<WorkflowNodeType> by lazy {
    NodeCategoryCatalog.items
      .filter { it.status == NodeImplementationStatus.IMPLEMENTED }
      .map { it.nodeType }
      .toSet()
      .ifEmpty { WorkflowNodeType.entries.toSet() }
  }

  private val plannedCatalogItemIds: Set<String> by lazy {
    NodeCategoryCatalog.items
      .filter { it.status == NodeImplementationStatus.PLANNED }
      .map { it.id.trim().lowercase() }
      .toSet()
  }

  fun supportedIntegrationIds(connectedAccounts: List<ConnectedAccount>): Set<String> =
    buildSet {
      addAll(builtinIntegrationIds)
      IntegrationCatalog.integrations.forEach { def ->
        val id = def.id.trim().lowercase()
        if (id.isNotEmpty()) add(id)
      }
      NodeCategoryCatalog.items.forEach { item ->
        val id = item.integrationId.trim().lowercase()
        if (id.isNotEmpty()) add(id)
      }
      connectedAccounts.forEach { account ->
        val id = account.integrationId.trim().lowercase()
        if (id.isNotEmpty()) add(id)
      }
    }

  fun resolveRegisteredNodeType(
    rawNodeType: String?,
    rawCatalogId: String? = null,
  ): WorkflowNodeType {
    val cleanCatalogId = rawCatalogId?.trim()?.lowercase().orEmpty()
    if (cleanCatalogId.isNotEmpty() && cleanCatalogId in plannedCatalogItemIds) {
      throw SafeWorkflowAiException(
        "The generated workflow used a planned/unimplemented node ('$cleanCatalogId') that cannot run yet. Please try generating again."
      )
    }
    val clean = rawNodeType?.trim()?.lowercase().orEmpty()
    if (clean.isEmpty()) {
      throw SafeWorkflowAiException(
        "The generated workflow omitted a node type for one of its steps. Please try again."
      )
    }
    val resolved =
      WorkflowNodeType.entries.firstOrNull { it.wireValue.equals(clean, ignoreCase = true) }
        ?: nodeTypeWireAliases[clean]
        ?: throw SafeWorkflowAiException(
          "The generated workflow included an unsupported node type ('$clean')."
        )
    if (resolved !in implementedNodeTypes) {
      throw SafeWorkflowAiException(
        "Node type '${resolved.wireValue}' is not runnable in this version of LWflow."
      )
    }
    return resolved
  }

  fun normalizeAndValidateIntegrationId(
    rawIntegrationId: String?,
    supportedIds: Set<String>,
    contextLabel: String,
  ): String {
    val clean = rawIntegrationId?.trim()?.lowercase().orEmpty()
    if (clean.isEmpty() || clean == "none" || clean == "null") {
      return ""
    }
    if (clean !in supportedIds) {
      throw SafeWorkflowAiException(
        "The generated workflow referenced an unsupported integration ('$clean') in $contextLabel. Supported apps include Gmail, Slack, Telegram, GitHub, Jira, HubSpot, Notion, and HTTP."
      )
    }
    return clean
  }

  fun normalizeModelKey(raw: String): String {
    val trimmed = raw.trim()
    return if (trimmed.startsWith("models/", ignoreCase = true) || trimmed.contains("/models/", ignoreCase = true)) {
      trimmed.substringAfterLast('/').trim()
    } else {
      trimmed
    }
  }

  fun verifyChatModelForWorkflow(
    aiModelService: AiModelService,
    models: List<AiModelConfig>,
    preferredModel: String? = null,
    liveCatalog: List<AiCatalogModel> = emptyList(),
    liveCatalogBaseUrl: String = "",
    liveCatalogProtocol: AiProtocol? = null,
  ): Result<AiModelConfig> {
    val chatCapableModels = models.filter { it.isUsableForInference && it.isChatCapable }
    if (chatCapableModels.isEmpty()) {
      val anyUsable = models.filter { it.isUsableForInference }
      val reason =
        if (anyUsable.isEmpty()) {
          "No connected AI model configured. Open AI Models to connect your API key and select a verified model."
        } else {
          "Connected model '${anyUsable.first().modelName}' does not support chat/workflow generation. Open AI Models to select a chat-capable model."
        }
      return Result.failure(NoConnectedAiModelException(reason))
    }

    val cleanPref = preferredModel?.trim().orEmpty()
    val resolved =
      aiModelService.resolveUsableModel(
        models = chatCapableModels,
        preferredIdOrName = cleanPref.ifBlank { null },
        requiredCapability = AiCapability.CHAT,
        strictCapabilityMatch = true,
        strictPreferenceMatch = cleanPref.isNotEmpty(),
      ).getOrElse { return Result.failure(it) }

    val catalogApplies =
      liveCatalog.isNotEmpty() &&
        (liveCatalogProtocol == null || resolved.resolvedProtocol == liveCatalogProtocol) &&
        (liveCatalogBaseUrl.isBlank() ||
          resolved.baseUrl.isBlank() ||
          resolved.baseUrl.trimEnd('/').equals(liveCatalogBaseUrl.trimEnd('/'), ignoreCase = true))

    if (catalogApplies) {
      val resolvedKey = normalizeModelKey(resolved.modelName)
      val match =
        liveCatalog.firstOrNull { cat ->
          normalizeModelKey(cat.id).equals(resolvedKey, ignoreCase = true) ||
            normalizeModelKey(cat.canonicalName).equals(resolvedKey, ignoreCase = true)
        }
      if (match == null) {
        return Result.failure(
          NoConnectedAiModelException(
            "Model '${resolved.modelName}' is not listed in the connected provider's live model catalog. Open AI Models, refresh models, and select an available model."
          )
        )
      }
      if (AiCapability.CHAT !in match.capabilities) {
        return Result.failure(
          NoConnectedAiModelException(
            "Model '${resolved.modelName}' does not support chat/text generation in the provider catalog."
          )
        )
      }
      val methodsLower = match.supportedMethods.map { it.lowercase() }.toSet()
      if ((resolved.resolvedProtocol == AiProtocol.GOOGLE_GEMINI || resolved.resolvedProtocol == AiProtocol.GOOGLE_AI_STUDIO) &&
        (match.hasExplicitMethodsField || methodsLower.isNotEmpty())
      ) {
        if (AiModelDiscoveryClient.GOOGLE_NONE_SUPPORTED_MARKER.lowercase() in methodsLower ||
          ("generatecontent" !in methodsLower && "streamgeneratecontent" !in methodsLower)
        ) {
          return Result.failure(
            NoConnectedAiModelException(
              "Model '${resolved.modelName}' does not support generateContent on the connected Gemini API."
            )
          )
        }
      }
    }

    return Result.success(resolved)
  }

  fun stripMarkdownCodeFences(raw: String): String {
    var text = raw.trim()
    if (text.startsWith("```")) {
      val firstNewline = text.indexOf('\n')
      text =
        if (firstNewline >= 0) {
          text.substring(firstNewline + 1)
        } else {
          text.removePrefix("```json").removePrefix("```JSON").removePrefix("```")
        }
    }
    text = text.trim()
    if (text.endsWith("```")) {
      text = text.removeSuffix("```").trim()
    }
    return text
  }

  fun inspectJsonObject(
    raw: String,
    responseWasTruncated: Boolean = false,
  ): JsonObjectInspection {
    val cleaned = stripMarkdownCodeFences(raw)
    if (cleaned.isEmpty()) {
      return if (responseWasTruncated) {
        JsonObjectInspection.Truncated("", "empty truncated response")
      } else {
        JsonObjectInspection.Invalid("The AI model returned an empty response.")
      }
    }

    val startIdx = cleaned.indexOf('{')
    if (startIdx < 0) {
      return JsonObjectInspection.Invalid("The AI model did not return a structured JSON object.")
    }

    var inString = false
    var escaped = false
    val stack = ArrayDeque<Char>()
    var endIdx = -1

    for (i in startIdx until cleaned.length) {
      val ch = cleaned[i]
      if (escaped) {
        escaped = false
        continue
      }
      if (inString) {
        when (ch) {
          '\\' -> escaped = true
          '"' -> inString = false
        }
        continue
      }
      when (ch) {
        '"' -> inString = true
        '{', '[' -> stack.addLast(ch)
        '}' -> {
          if (stack.isEmpty() || stack.last() != '{') {
            return JsonObjectInspection.Invalid("Mismatched closing brace in AI JSON output.")
          }
          stack.removeLast()
          if (stack.isEmpty()) {
            endIdx = i
            break
          }
        }
        ']' -> {
          if (stack.isEmpty() || stack.last() != '[') {
            return JsonObjectInspection.Invalid("Mismatched closing bracket in AI JSON output.")
          }
          stack.removeLast()
        }
      }
    }

    if (endIdx < 0) {
      val partialSlice = cleaned.substring(startIdx)
      val reason =
        when {
          inString -> "unterminated string literal"
          stack.isNotEmpty() -> "unclosed ${if (stack.last() == '[') "array" else "object"} (depth ${stack.size})"
          else -> "incomplete JSON object"
        }
      return JsonObjectInspection.Truncated(partialSlice, reason)
    }

    val candidateSlice = cleaned.substring(startIdx, endIdx + 1)
    val parsed =
      try {
        val value = JSONTokener(candidateSlice).nextValue()
        value as? JSONObject
          ?: return JsonObjectInspection.Invalid("Expected top-level JSON object.")
      } catch (e: JSONException) {
        return if (responseWasTruncated) {
          JsonObjectInspection.Truncated(candidateSlice, "truncated JSON syntax")
        } else {
          JsonObjectInspection.Invalid(formatSafeUserError(e))
        }
      }

    return JsonObjectInspection.Complete(parsed, candidateSlice)
  }

  fun mergeContinuationFragment(
    accumulated: String,
    fragment: String,
  ): String {
    val cleanAccumulated = stripMarkdownCodeFences(accumulated)
    val cleanFragment = stripMarkdownCodeFences(fragment)
    if (cleanFragment.isEmpty()) return cleanAccumulated
    if (cleanAccumulated.isEmpty()) return cleanFragment

    // If the model restarted the whole JSON cleanly on continuation, prefer the complete restarted JSON
    if (cleanFragment.trimStart().startsWith("{")) {
      if (inspectJsonObject(cleanFragment) is JsonObjectInspection.Complete) {
        return cleanFragment
      }
    }

    val maxOverlap = minOf(80, cleanAccumulated.length, cleanFragment.length)
    var overlapLen = 0
    for (len in maxOverlap downTo 3) {
      if (cleanAccumulated.regionMatches(cleanAccumulated.length - len, cleanFragment, 0, len)) {
        overlapLen = len
        break
      }
    }
    return cleanAccumulated + cleanFragment.substring(overlapLen)
  }

  suspend fun <T> generateValidatedJsonWithRecovery(
    aiModelService: AiModelService,
    models: List<AiModelConfig>,
    resolvedModel: AiModelConfig,
    systemPrompt: String,
    userPrompt: String,
    responseJsonSchema: JSONObject?,
    initialMaxTokens: Int,
    temperature: Float,
    parser: (String) -> T,
  ): Result<Pair<String, T>> {
    var accumulatedText = ""
    var modelUsed = resolvedModel.modelName
    var continuationsUsed = 0
    var retriesUsed = 0

    var currentTurns = listOf(AiChatTurn(isUser = true, text = userPrompt))

    while (true) {
      val response =
        aiModelService.generateWithConfiguredModel(
          models = models,
          preferredIdOrName = resolvedModel.id,
          systemPrompt = systemPrompt,
          messages = currentTurns,
          temperature = temperature,
          maxTokens = initialMaxTokens,
          expectJson = true,
          responseJsonSchema = responseJsonSchema,
          strictModelMatch = true,
        ).getOrElse { err ->
          return Result.failure(
            if (err is NoConnectedAiModelException) err
            else SafeWorkflowAiException(formatSafeUserError(err), err.localizedMessage.orEmpty(), err)
          )
        }

      modelUsed = response.modelUsed.ifBlank { modelUsed }
      accumulatedText =
        if (accumulatedText.isEmpty()) response.text
        else mergeContinuationFragment(accumulatedText, response.text)

      when (val inspection = inspectJsonObject(accumulatedText, responseWasTruncated = response.isTruncated)) {
        is JsonObjectInspection.Truncated -> {
          if (continuationsUsed < MAX_CONTINUATIONS) {
            continuationsUsed++
            val tailWindow = inspection.partialSlice.takeLast(320)
            currentTurns =
              listOf(
                AiChatTurn(isUser = true, text = userPrompt),
                AiChatTurn(isUser = false, text = inspection.partialSlice),
                AiChatTurn(
                  isUser = true,
                  text =
                    "Your JSON response was cut off (${inspection.reason}). Continue ONLY the remaining JSON starting immediately after the exact tail shown below. Do not restart from '{' and do not add markdown fences or commentary.\nTail:\n$tailWindow",
                ),
              )
            continue
          }
          if (retriesUsed < MAX_SCHEMA_RETRIES) {
            retriesUsed++
            continuationsUsed = 0
            accumulatedText = ""
            currentTurns =
              listOf(
                AiChatTurn(
                  isUser = true,
                  text =
                    "$userPrompt\n\nIMPORTANT: Keep descriptions concise (<= 6 steps, short config summaries) so the complete JSON object fits within a single response without truncation.",
                )
              )
            continue
          }
          return Result.failure(
            SafeWorkflowAiException(
              "The AI response was cut off before completing the workflow JSON. Please try again with a slightly shorter prompt or higher-capacity model."
            )
          )
        }

        is JsonObjectInspection.Invalid -> {
          if (retriesUsed < MAX_SCHEMA_RETRIES) {
            retriesUsed++
            accumulatedText = ""
            currentTurns =
              listOf(
                AiChatTurn(
                  isUser = true,
                  text =
                    "$userPrompt\n\nPrevious response was invalid (${inspection.reason}). Return ONLY one valid, complete JSON object matching the exact schema with no extra text.",
                )
              )
            continue
          }
          return Result.failure(SafeWorkflowAiException(inspection.reason))
        }

        is JsonObjectInspection.Complete -> {
          val parsedAttempt = runCatching { parser(inspection.rawSlice) }
          if (parsedAttempt.isSuccess) {
            return Result.success(modelUsed to parsedAttempt.getOrThrow())
          }
          val parseErr = parsedAttempt.exceptionOrNull()
          val safeReason = formatSafeUserError(parseErr)
          if (retriesUsed < MAX_SCHEMA_RETRIES) {
            retriesUsed++
            accumulatedText = ""
            currentTurns =
              listOf(
                AiChatTurn(
                  isUser = true,
                  text =
                    "$userPrompt\n\nFix the JSON output to resolve this validation issue: $safeReason\nReturn ONLY a valid complete JSON object matching all allowed nodeType values and supported integrations.",
                )
              )
            continue
          }
          return Result.failure(SafeWorkflowAiException(safeReason, parseErr?.localizedMessage.orEmpty(), parseErr))
        }
      }
    }
  }

  fun formatSafeUserError(throwable: Throwable?): String {
    if (throwable == null) {
      return "Unable to generate workflow right now. Please try again."
    }
    if (throwable is SafeWorkflowAiException) {
      return throwable.userMessage
    }
    if (throwable is NoConnectedAiModelException) {
      return throwable.message ?: "No connected AI model configured."
    }
    val rawMsg = throwable.localizedMessage ?: throwable.message.orEmpty()
    val lower = rawMsg.lowercase()
    if (throwable is JSONException ||
      lower.contains("unterminated array") ||
      lower.contains("unterminated object") ||
      lower.contains("unterminated string") ||
      lower.contains("end of input at character") ||
      lower.contains("org.json.json") ||
      lower.contains("expected literal")
    ) {
      return "The AI response could not be parsed cleanly because the structured output was incomplete or invalid. Please try again."
    }
    val sanitized = AiProviderRegistry.sanitizeErrorForUi(rawMsg.ifBlank { "Workflow request failed. Please try again." })
    return sanitized
  }

  fun workflowProposalResponseSchema(): JSONObject {
    val allowedNodeTypesArr = JSONArray(WorkflowNodeType.entries.map { it.wireValue })
    return JSONObject()
      .put("type", "OBJECT")
      .put(
        "properties",
        JSONObject()
          .put("title", JSONObject().put("type", "STRING"))
          .put("description", JSONObject().put("type", "STRING"))
          .put(
            "requiredAppIds",
            JSONObject()
              .put("type", "ARRAY")
              .put("items", JSONObject().put("type", "STRING")),
          )
          .put(
            "steps",
            JSONObject()
              .put("type", "ARRAY")
              .put(
                "items",
                JSONObject()
                  .put("type", "OBJECT")
                  .put(
                    "properties",
                    JSONObject()
                      .put("id", JSONObject().put("type", "STRING"))
                      .put("label", JSONObject().put("type", "STRING"))
                      .put("nodeType", JSONObject().put("type", "STRING").put("enum", allowedNodeTypesArr))
                      .put("integrationId", JSONObject().put("type", "STRING"))
                      .put("configSummary", JSONObject().put("type", "STRING"))
                      .put("endpointOrExpression", JSONObject().put("type", "STRING"))
                      .put("payloadTemplate", JSONObject().put("type", "STRING")),
                  )
                  .put("required", JSONArray(listOf("id", "label", "nodeType"))),
              ),
          )
          .put(
            "connections",
            JSONObject()
              .put("type", "ARRAY")
              .put(
                "items",
                JSONObject()
                  .put("type", "OBJECT")
                  .put(
                    "properties",
                    JSONObject()
                      .put("id", JSONObject().put("type", "STRING"))
                      .put("sourceId", JSONObject().put("type", "STRING"))
                      .put("targetId", JSONObject().put("type", "STRING"))
                      .put("sourcePortId", JSONObject().put("type", "STRING"))
                      .put("targetPortId", JSONObject().put("type", "STRING"))
                      .put("connectionType", JSONObject().put("type", "STRING"))
                      .put("branchLabel", JSONObject().put("type", "STRING")),
                  )
                  .put("required", JSONArray(listOf("sourceId", "targetId"))),
              ),
          )
          .put(
            "testPlan",
            JSONObject()
              .put("type", "ARRAY")
              .put("items", JSONObject().put("type", "STRING")),
          )
          .put("clarificationQuestion", JSONObject().put("type", "STRING").put("nullable", true)),
      )
      .put("required", JSONArray(listOf("title", "description", "steps")))
  }

  fun workflowEditResponseSchema(): JSONObject {
    val allowedNodeTypesArr = JSONArray(WorkflowNodeType.entries.map { it.wireValue })
    return JSONObject()
      .put("type", "OBJECT")
      .put(
        "properties",
        JSONObject()
          .put("summary", JSONObject().put("type", "STRING"))
          .put(
            "nodes",
            JSONObject()
              .put("type", "ARRAY")
              .put(
                "items",
                JSONObject()
                  .put("type", "OBJECT")
                  .put(
                    "properties",
                    JSONObject()
                      .put("id", JSONObject().put("type", "STRING"))
                      .put("label", JSONObject().put("type", "STRING"))
                      .put("nodeType", JSONObject().put("type", "STRING").put("enum", allowedNodeTypesArr))
                      .put("integrationId", JSONObject().put("type", "STRING"))
                      .put("configSummary", JSONObject().put("type", "STRING"))
                      .put("endpointOrExpression", JSONObject().put("type", "STRING"))
                      .put("payloadTemplate", JSONObject().put("type", "STRING")),
                  )
                  .put("required", JSONArray(listOf("id", "label", "nodeType"))),
              ),
          )
          .put(
            "connections",
            JSONObject()
              .put("type", "ARRAY")
              .put(
                "items",
                JSONObject()
                  .put("type", "OBJECT")
                  .put(
                    "properties",
                    JSONObject()
                      .put("id", JSONObject().put("type", "STRING"))
                      .put("sourceId", JSONObject().put("type", "STRING"))
                      .put("targetId", JSONObject().put("type", "STRING"))
                      .put("sourcePortId", JSONObject().put("type", "STRING"))
                      .put("targetPortId", JSONObject().put("type", "STRING"))
                      .put("connectionType", JSONObject().put("type", "STRING"))
                      .put("branchLabel", JSONObject().put("type", "STRING")),
                  )
                  .put("required", JSONArray(listOf("sourceId", "targetId"))),
              ),
          ),
      )
      .put("required", JSONArray(listOf("summary", "nodes", "connections")))
  }

  fun promptEnhanceResponseSchema(): JSONObject =
    JSONObject()
      .put("type", "OBJECT")
      .put(
        "properties",
        JSONObject()
          .put("structuredPrompt", JSONObject().put("type", "STRING"))
          .put("triggerSummary", JSONObject().put("type", "STRING"))
          .put("actionsSummary", JSONObject().put("type", "STRING"))
          .put(
            "assumptions",
            JSONObject()
              .put("type", "ARRAY")
              .put("items", JSONObject().put("type", "STRING")),
          )
          .put("clarificationQuestion", JSONObject().put("type", "STRING").put("nullable", true)),
      )
      .put("required", JSONArray(listOf("structuredPrompt", "triggerSummary", "actionsSummary")))

  fun errorDiagnosisResponseSchema(): JSONObject =
    JSONObject()
      .put("type", "OBJECT")
      .put(
        "properties",
        JSONObject()
          .put("errorCategory", JSONObject().put("type", "STRING"))
          .put("plainLanguageSummary", JSONObject().put("type", "STRING"))
          .put("likelyRootCause", JSONObject().put("type", "STRING"))
          .put("recommendedFix", JSONObject().put("type", "STRING"))
          .put("proposedNodePatchSummary", JSONObject().put("type", "STRING"))
          .put("targetNodeId", JSONObject().put("type", "STRING").put("nullable", true))
          .put("suggestedEndpoint", JSONObject().put("type", "STRING").put("nullable", true))
          .put("suggestedPayloadTemplate", JSONObject().put("type", "STRING").put("nullable", true))
          .put("suggestedConfigSummary", JSONObject().put("type", "STRING").put("nullable", true))
          .put("requiresUserReauth", JSONObject().put("type", "BOOLEAN"))
          .put("safeToRetry", JSONObject().put("type", "BOOLEAN")),
      )
      .put(
        "required",
        JSONArray(
          listOf(
            "errorCategory",
            "plainLanguageSummary",
            "likelyRootCause",
            "recommendedFix",
            "proposedNodePatchSummary",
            "requiresUserReauth",
            "safeToRetry",
          )
        ),
      )
}
