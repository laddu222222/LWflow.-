package com.example.domain.engine

import android.content.Context
import android.util.Log
import com.example.data.remote.initializeFirebaseSafely
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.WorkflowConnection
import com.example.domain.model.WorkflowDocument
import com.example.domain.model.WorkflowExecution
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import com.example.domain.model.WorkflowValidationResult
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class EnhancedPromptResult(
  val originalPrompt: String,
  val structuredPrompt: String,
  val triggerSummary: String,
  val actionsSummary: String,
  val assumptions: List<String>,
  val clarificationQuestion: String? = null,
  val isAiGenerated: Boolean = false,
  val sourceNote: String = "Structured Prompt Enhancer",
)

data class GeneratedWorkflowProposal(
  val proposalId: String = UUID.randomUUID().toString(),
  val title: String,
  val description: String,
  val requestedPrompt: String,
  val modelUsed: String,
  val requiredAppIds: List<String>,
  val nodes: List<WorkflowNode>,
  val connections: List<WorkflowConnection>,
  val validation: WorkflowValidationResult,
  val testPlan: List<String> = emptyList(),
  val clarificationQuestion: String? = null,
  val isAiGenerated: Boolean = false,
  val sourceNote: String = "",
  val createdAtEpochMs: Long = System.currentTimeMillis(),
)

data class AiConversationMessage(
  val id: String = UUID.randomUUID().toString(),
  val isUser: Boolean,
  val text: String,
  val attachments: List<String> = emptyList(),
  val proposal: GeneratedWorkflowProposal? = null,
  val isError: Boolean = false,
  val isStreaming: Boolean = false,
  val failedPrompt: String? = null,
  val timestamp: Long = System.currentTimeMillis(),
)

data class AiErrorDiagnosis(
  val executionId: String,
  val workflowId: String,
  val errorCategory: String,
  val plainLanguageSummary: String,
  val likelyRootCause: String,
  val recommendedFix: String,
  val proposedNodePatchSummary: String,
  val requiresUserReauth: Boolean,
  val safeToRetry: Boolean,
  val isAiGenerated: Boolean,
)

object AiWorkflowGenerator {
  private const val TAG = "AiWorkflowGenerator"

  fun resolveGeminiModelId(displayOrWire: String): String {
    val lower = displayOrWire.lowercase()
    return when {
      lower.contains("3.5") || lower.contains("lite") -> "gemini-3.5-flash-lite"
      lower.contains("4") || lower.contains("argon") -> "gemini-4-argon"
      else -> "gemini-3.8-flash"
    }
  }

  private val enhanceSchema by lazy {
    Schema.obj(
      properties =
        mapOf(
          "structuredPrompt" to Schema.string(description = "Clean rewritten automation specification without inventing emails/secrets"),
          "triggerSummary" to Schema.string(description = "Plain-language summary of the starting trigger"),
          "actionsSummary" to Schema.string(description = "Ordered plain-language summary of workflow actions"),
          "assumptions" to Schema.array(items = Schema.string(), description = "Explicit operational assumptions or integration prerequisites"),
          "clarificationQuestion" to Schema.string(description = "Optional question if critical user info is missing", nullable = true),
        ),
      optionalProperties = listOf("clarificationQuestion"),
    )
  }

  private val workflowSchema by lazy {
    val nodeSchema =
      Schema.obj(
        properties =
          mapOf(
            "id" to Schema.string(description = "Short unique node identifier like node_1"),
            "label" to Schema.string(description = "Human-readable step title"),
            "nodeType" to
              Schema.enumeration(
                values = WorkflowNodeType.entries.map { it.wireValue },
                description = "Canonical LWflow node type wireValue",
              ),
            "integrationId" to Schema.string(description = "App/integration ID if applicable, else empty string"),
            "configSummary" to Schema.string(description = "Concise step configuration summary"),
            "endpointOrExpression" to Schema.string(description = "HTTPS endpoint, cron expression, or condition expression"),
            "payloadTemplate" to Schema.string(description = "JSON payload template or prompt instruction"),
          ),
        optionalProperties = listOf("integrationId", "endpointOrExpression", "payloadTemplate"),
      )

    Schema.obj(
      properties =
        mapOf(
          "title" to Schema.string(description = "Short descriptive workflow title"),
          "description" to Schema.string(description = "Clear summary of what this automation does"),
          "requiredAppIds" to Schema.array(items = Schema.string(), description = "Integration IDs needed e.g. gmail, telegram, slack, gemini, http"),
          "steps" to Schema.array(items = nodeSchema, description = "Ordered list of workflow nodes starting with a trigger"),
          "testPlan" to Schema.array(items = Schema.string(), description = "Safe verification steps for testing the workflow"),
          "clarificationQuestion" to Schema.string(description = "Optional missing requirement question", nullable = true),
        ),
      optionalProperties = listOf("testPlan", "clarificationQuestion"),
    )
  }

  private val diagnosisSchema by lazy {
    Schema.obj(
      properties =
        mapOf(
          "errorCategory" to Schema.string(description = "Category like Authentication Error, Timeout Error, Connection Error, Invalid Data, Workflow Logic Error"),
          "plainLanguageSummary" to Schema.string(description = "Beginner-friendly explanation of what failed"),
          "likelyRootCause" to Schema.string(description = "Technical & functional root cause without exposing secrets"),
          "recommendedFix" to Schema.string(description = "Step-by-step fix recommendation"),
          "proposedNodePatchSummary" to Schema.string(description = "Concrete safe adjustment to apply to workflow draft"),
          "requiresUserReauth" to Schema.boolean(description = "True if user must re-authorize an app or secret"),
          "safeToRetry" to Schema.boolean(description = "True if retrying with backoff is safe"),
        )
    )
  }

  suspend fun enhancePromptWithAi(
    context: Context,
    input: String,
    modelChoice: String = "gemini-3.8-flash",
  ): EnhancedPromptResult {
    val clean = input.trim()
    if (clean.isEmpty()) return enhancePrompt(clean)
    if (!initializeFirebaseSafely(context)) {
      return enhancePrompt(clean).copy(
        isAiGenerated = false,
        sourceNote = "Offline local enhancer (Firebase AI Logic unavailable)",
      )
    }

    val modelId = resolveGeminiModelId(modelChoice)
    return try {
      val model =
        Firebase.ai.generativeModel(
          modelName = modelId,
          generationConfig =
            generationConfig {
              temperature = 0.2f
              responseMimeType = "application/json"
              responseSchema = enhanceSchema
            },
          systemInstruction =
            content {
              text(
                "You are LWflow's AI Prompt Enhancer. Rewrite the user's automation idea (including multilingual or informal phrasing) into a clear, safe, structured workflow specification. Never invent email addresses, chat IDs, URLs, credentials, or permissions."
              )
            },
        )
      val response =
        withTimeout(45_000L) {
          model.generateContent(
            "Rewrite and structure this workflow request without deleting user intent:\n\"\"\"$clean\"\"\""
          )
        }
      val jsonText = response.text?.trim().orEmpty()
      parseEnhancedPromptJson(clean, jsonText, modelId)
    } catch (e: TimeoutCancellationException) {
      Log.w(TAG, "Prompt enhancement timed out", e)
      enhancePrompt(clean).copy(sourceNote = "Local fallback (AI request timed out)")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Prompt enhancement failed via Gemini", e)
      enhancePrompt(clean).copy(
        sourceNote = "Local fallback (${e.localizedMessage?.take(60) ?: "AI unavailable"})"
      )
    }
  }

  suspend fun generateWorkflowProposalWithAi(
    context: Context,
    prompt: String,
    modelChoice: String,
    connectedAccounts: List<ConnectedAccount>,
    attachments: List<String> = emptyList(),
  ): GeneratedWorkflowProposal {
    val clean = prompt.trim()
    if (!initializeFirebaseSafely(context)) {
      return generateWorkflowProposal(clean, modelChoice, connectedAccounts).copy(
        isAiGenerated = false,
        sourceNote = "Offline template builder (Firebase AI Logic unavailable)",
      )
    }

    val modelId = resolveGeminiModelId(modelChoice)
    val connectedIds = connectedAccounts.map { it.integrationId }.distinct().joinToString(", ").ifBlank { "none" }
    val attachContext =
      if (attachments.isNotEmpty()) "\nAttached references: ${attachments.joinToString(", ")}" else ""

    return try {
      val model =
        Firebase.ai.generativeModel(
          modelName = modelId,
          generationConfig =
            generationConfig {
              temperature = 0.2f
              responseMimeType = "application/json"
              responseSchema = workflowSchema
            },
          systemInstruction =
            content {
              text(
                "You are LWflow's AI Workflow Architect. Convert natural-language requests into a valid directed automation pipeline JSON. Always start step 1 with one trigger_* type. Keep endpoint URLs HTTPS-only (never fake secret tokens). Support human approval gates for external messages."
              )
            },
        )
      val response =
        withTimeout(60_000L) {
          model.generateContent(
            "User goal: $clean$attachContext\nConnected workspace apps: $connectedIds\nReturn an executable multi-step LWflow pipeline."
          )
        }
      val jsonText = response.text?.trim().orEmpty()
      parseWorkflowProposalJson(clean, modelId, jsonText, connectedAccounts)
    } catch (e: TimeoutCancellationException) {
      Log.w(TAG, "Workflow generation timed out", e)
      generateWorkflowProposal(clean, modelChoice, connectedAccounts).copy(
        sourceNote = "Offline fallback (Gemini request timed out after 60s)"
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Workflow generation failed via Gemini", e)
      generateWorkflowProposal(clean, modelChoice, connectedAccounts).copy(
        sourceNote = "Offline fallback (${e.localizedMessage?.take(60) ?: "Gemini unavailable"})"
      )
    }
  }

  suspend fun diagnoseExecutionWithAi(
    context: Context,
    execution: WorkflowExecution,
    workflow: WorkflowDocument?,
  ): AiErrorDiagnosis {
    val stepsSummary =
      execution.parsedNodeResults().joinToString("\n") { step ->
        "- ${step.nodeLabel} (${step.nodeType}): status=${step.status}, err=${step.errorMessage ?: "none"}"
      }
    if (!initializeFirebaseSafely(context)) {
      return heuristicDiagnosis(execution, workflow, isAiGenerated = false)
    }
    return try {
      val model =
        Firebase.ai.generativeModel(
          modelName = "gemini-3.8-flash",
          generationConfig =
            generationConfig {
              temperature = 0.1f
              responseMimeType = "application/json"
              responseSchema = diagnosisSchema
            },
          systemInstruction =
            content {
              text(
                "You diagnose failed LWflow workflow runs safely. Never fabricate API keys or passwords. Always prioritize safe diagnostics and recommend human re-authorization when tokens fail."
              )
            },
        )
      val response =
        withTimeout(45_000L) {
          model.generateContent(
            """
            Workflow: ${execution.workflowName} (id=${execution.workflowId})
            Execution Status: ${execution.status}
            Error Summary: ${execution.errorSummary ?: "Unknown failure"}
            Steps:
            $stepsSummary
            """.trimIndent()
          )
        }
      parseErrorDiagnosisJson(execution, response.text?.trim().orEmpty())
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "AI error diagnosis failed", e)
      heuristicDiagnosis(execution, workflow, isAiGenerated = false)
    }
  }

  internal fun parseEnhancedPromptJson(
    originalPrompt: String,
    jsonRaw: String,
    modelId: String,
  ): EnhancedPromptResult {
    val json = JSONObject(jsonRaw)
    val assumptionsArr = json.optJSONArray("assumptions")
    val assumptions =
      buildList {
        if (assumptionsArr != null) {
          for (i in 0 until assumptionsArr.length()) {
            val s = assumptionsArr.optString(i).trim()
            if (s.isNotEmpty()) add(s)
          }
        }
      }
    val clarification = json.optString("clarificationQuestion").trim().takeIf { it.isNotEmpty() && it != "null" }
    return EnhancedPromptResult(
      originalPrompt = originalPrompt,
      structuredPrompt = json.optString("structuredPrompt").ifBlank { originalPrompt },
      triggerSummary = json.optString("triggerSummary").ifBlank { "Trigger Event" },
      actionsSummary = json.optString("actionsSummary").ifBlank { "Process and deliver result" },
      assumptions = assumptions,
      clarificationQuestion = clarification,
      isAiGenerated = true,
      sourceNote = "Enhanced by $modelId (Firebase AI Logic)",
    )
  }

  internal fun parseWorkflowProposalJson(
    originalPrompt: String,
    modelId: String,
    jsonRaw: String,
    connectedAccounts: List<ConnectedAccount>,
  ): GeneratedWorkflowProposal {
    val json = JSONObject(jsonRaw)
    val title = json.optString("title").trim().ifBlank { "AI Automation Draft" }
    val description = json.optString("description").trim().ifBlank { originalPrompt }
    val reqAppsArr = json.optJSONArray("requiredAppIds")
    val requiredApps =
      buildList {
        if (reqAppsArr != null) {
          for (i in 0 until reqAppsArr.length()) {
            val id = reqAppsArr.optString(i).trim().lowercase()
            if (id.isNotEmpty()) add(id)
          }
        }
      }.distinct()

    val testPlanArr = json.optJSONArray("testPlan")
    val testPlan =
      buildList {
        if (testPlanArr != null) {
          for (i in 0 until testPlanArr.length()) {
            val t = testPlanArr.optString(i).trim()
            if (t.isNotEmpty()) add(t)
          }
        }
      }

    val stepsArr = json.optJSONArray("steps")
    val nodes = mutableListOf<WorkflowNode>()
    if (stepsArr != null) {
      for (i in 0 until stepsArr.length().coerceAtMost(20)) {
        val obj = stepsArr.optJSONObject(i) ?: continue
        val rawType = obj.optString("nodeType")
        var type = WorkflowNodeType.fromWire(rawType)
        if (i == 0 && !type.isTrigger) {
          type = WorkflowNodeType.TRIGGER_MANUAL
        }
        val id = obj.optString("id").trim().ifBlank { "node_${i + 1}" }
        val label = obj.optString("label").trim().ifBlank { type.label }
        nodes +=
          WorkflowNode(
            id = id,
            type = type,
            label = label,
            integrationId = obj.optString("integrationId").trim(),
            configSummary = obj.optString("configSummary").trim(),
            endpointOrExpression = obj.optString("endpointOrExpression").trim(),
            payloadTemplate = obj.optString("payloadTemplate").trim().ifBlank { "{}" },
            posX = 80f,
            posY = 80f + i * 130f,
          )
      }
    }

    if (nodes.isEmpty()) {
      return generateWorkflowProposal(originalPrompt, modelId, connectedAccounts)
    }

    val edges =
      (0 until nodes.lastIndex).map { idx ->
        WorkflowConnection(
          id = "edge_${idx + 1}_${idx + 2}",
          sourceId = nodes[idx].id,
          targetId = nodes[idx + 1].id,
        )
      }

    val validation = WorkflowEngine.validateWorkflow(nodes, edges)
    val clarification = json.optString("clarificationQuestion").trim().takeIf { it.isNotEmpty() && it != "null" }

    return GeneratedWorkflowProposal(
      title = title,
      description = description,
      requestedPrompt = originalPrompt,
      modelUsed = modelId,
      requiredAppIds = requiredApps.ifEmpty { listOf("gemini") },
      nodes = nodes,
      connections = edges,
      validation = validation,
      testPlan = testPlan,
      clarificationQuestion = clarification,
      isAiGenerated = true,
      sourceNote = "Generated by $modelId (Firebase AI Logic)",
    )
  }

  internal fun parseErrorDiagnosisJson(
    execution: WorkflowExecution,
    jsonRaw: String,
  ): AiErrorDiagnosis {
    val json = JSONObject(jsonRaw)
    return AiErrorDiagnosis(
      executionId = execution.executionId,
      workflowId = execution.workflowId,
      errorCategory = json.optString("errorCategory").ifBlank { "API Error" },
      plainLanguageSummary = json.optString("plainLanguageSummary").ifBlank {
        execution.errorSummary ?: "The workflow stopped on an unexpected error."
      },
      likelyRootCause = json.optString("likelyRootCause").ifBlank { "Downstream request or token check failed." },
      recommendedFix = json.optString("recommendedFix").ifBlank { "Review failing node configuration and retry." },
      proposedNodePatchSummary = json.optString("proposedNodePatchSummary").ifBlank {
        "Add an Error Handler fallback and validate connection credentials."
      },
      requiresUserReauth = json.optBoolean("requiresUserReauth", false),
      safeToRetry = json.optBoolean("safeToRetry", true),
      isAiGenerated = true,
    )
  }

  private fun heuristicDiagnosis(
    execution: WorkflowExecution,
    workflow: WorkflowDocument?,
    isAiGenerated: Boolean,
  ): AiErrorDiagnosis {
    val errLower = execution.errorSummary.orEmpty().lowercase()
    val isAuth = errLower.contains("401") || errLower.contains("403") || errLower.contains("auth") || errLower.contains("token")
    val isTimeout = errLower.contains("timeout") || errLower.contains("timed out")
    val category =
      when {
        isAuth -> "Authentication Error"
        isTimeout -> "Timeout Error"
        errLower.contains("http") -> "API Error"
        else -> "Execution Error"
      }
    return AiErrorDiagnosis(
      executionId = execution.executionId,
      workflowId = execution.workflowId,
      errorCategory = category,
      plainLanguageSummary =
        when {
          isAuth -> "LWflow could not complete '${execution.workflowName}' because a connected service authorization needs attention."
          isTimeout -> "LWflow timed out waiting for a remote response during '${execution.workflowName}'."
          else -> "LWflow encountered a step error in '${execution.workflowName}': ${execution.errorSummary ?: "Unknown error"}."
        },
      likelyRootCause = execution.errorSummary ?: "Step returned non-zero status.",
      recommendedFix =
        if (isAuth) "Open Credentials Vault or App Integration Hub to reconnect and refresh the authorized token."
        else "Attach a guarded Error Handler node and re-test '${workflow?.name ?: execution.workflowName}' in Test Preview.",
      proposedNodePatchSummary =
        if (isAuth) "Mark workflow draft for re-authorization check before activation."
        else "Append an Error Handler fallback branch for bounded error capture.",
      requiresUserReauth = isAuth,
      safeToRetry = !isAuth,
      isAiGenerated = isAiGenerated,
    )
  }

  fun enhancePrompt(input: String): EnhancedPromptResult {
    val clean = input.trim()
    val lower = clean.lowercase()

    val isEmailTelegram = (lower.contains("email") || lower.contains("gmail")) && lower.contains("telegram")
    val isSlackAlert = lower.contains("slack")
    val isSchedule = lower.contains("daily") || lower.contains("hour") || lower.contains("every") || lower.contains("schedule")

    val structured: String
    val trigger: String
    val actions: String
    val assumptions: MutableList<String> = mutableListOf()
    val clarification: String?

    if (isEmailTelegram) {
      structured = "Create an automation that detects each new incoming email from the configured Gmail account, extracts the sender, subject and message content, creates a concise 3-bullet AI summary using Gemini, and sends that summary to the connected Telegram channel. Prevent duplicate notifications, handle failed delivery with retry, and record execution results."
      trigger = "Gmail: On New Incoming Email (triggers in real-time)"
      actions = "1. Parse email metadata -> 2. Summarize with Gemini AI -> 3. Send Telegram Markdown message -> 4. Record audit trace"
      assumptions.add("Email account requires Gmail authorization in App Integration Hub.")
      assumptions.add("Telegram bot token and destination Chat ID must be configured.")
      clarification = "Which Telegram Chat ID or Channel should receive the email summaries?"
    } else if (isSlackAlert) {
      structured = "Automate incoming events and trigger a formatted Slack notification with AI analysis, structured metrics, and fallback alerts on failure."
      trigger = "App Event / Webhook trigger"
      actions = "1. Validate payload -> 2. AI assessment -> 3. Post to designated Slack channel"
      assumptions.add("Slack Bot OAuth connection required.")
      clarification = "Which Slack channel (#alerts, #general) should notifications be posted to?"
    } else if (isSchedule) {
      structured = "Execute a scheduled recurring task on a fixed cron schedule, fetch remote data via secure HTTPS/API, transform and synthesize with AI, then store and broadcast results."
      trigger = "Cron Schedule (e.g. 0 9 * * 1-5 for weekday mornings)"
      actions = "1. Schedule trigger -> 2. Fetch endpoint data -> 3. Synthesize with AI -> 4. Distribute report"
      assumptions.add("Data endpoints require HTTPS.")
      clarification = null
    } else {
      structured = "Build a robust trigger-to-action automation pipeline based on: '$clean'. Validate schema inputs, execute AI transformation with prompt guardrails, output to target endpoints, and handle errors gracefully."
      trigger = "Trigger event (Manual / Webhook / App Event)"
      actions = "1. Input capture -> 2. AI processing & data transformation -> 3. Output delivery -> 4. Audit log"
      assumptions.add("Safe test preview mode enabled.")
      clarification = if (clean.length < 15) "Could you provide more details about the starting trigger and destination app?" else null
    }

    return EnhancedPromptResult(
      originalPrompt = clean,
      structuredPrompt = structured,
      triggerSummary = trigger,
      actionsSummary = actions,
      assumptions = assumptions,
      clarificationQuestion = clarification,
      isAiGenerated = false,
      sourceNote = "Local Prompt Structure Builder",
    )
  }

  fun generateWorkflowProposal(
    prompt: String,
    modelUsed: String,
    connectedAccounts: List<ConnectedAccount>,
  ): GeneratedWorkflowProposal {
    val lower = prompt.lowercase()
    val isEmailTelegram = (lower.contains("email") || lower.contains("gmail")) && lower.contains("telegram")
    val isSlack = lower.contains("slack")
    val isPriceOrCrypto = lower.contains("price") || lower.contains("crypto") || lower.contains("bitcoin") || lower.contains("stock")

    val nodes = mutableListOf<WorkflowNode>()
    val connections = mutableListOf<WorkflowConnection>()
    val requiredApps = mutableListOf<String>()
    val title: String
    val description: String

    if (isEmailTelegram) {
      title = "Gmail to Telegram AI Summarizer"
      description = "Listens for incoming emails, generates an AI summary using Gemini, and forwards the alert to Telegram."
      requiredApps.addAll(listOf("gmail", "telegram", "gemini"))

      val n1 = WorkflowNode(
        id = "node_trigger_gmail",
        label = "New Email Trigger",
        type = WorkflowNodeType.TRIGGER_APP_EVENT,
        integrationId = "gmail",
        posX = 60f,
        posY = 60f,
        configSummary = "Gmail: on_new_message",
        endpointOrExpression = "gmail://events/inbox",
      )
      val n2 = WorkflowNode(
        id = "node_extract_body",
        label = "Extract Message Data",
        type = WorkflowNodeType.DATA_TRANSFORM,
        posX = 60f,
        posY = 180f,
        configSummary = "Extract sender, subject & text",
        payloadTemplate = "{\"sender\": \"{{input.from}}\", \"subject\": \"{{input.subject}}\", \"body\": \"{{input.body}}\"}",
      )
      val n3 = WorkflowNode(
        id = "node_ai_summarize",
        label = "Gemini AI Summarizer",
        type = WorkflowNodeType.AI_MODEL,
        integrationId = "gemini",
        posX = 60f,
        posY = 300f,
        configSummary = "Summarize email body into 3 bullet points with action items",
        payloadTemplate = "Summarize the following email concisely for a mobile alert.",
      )
      val n4 = WorkflowNode(
        id = "node_telegram_send",
        label = "Send Telegram Alert",
        type = WorkflowNodeType.ACTION_APP,
        integrationId = "telegram",
        posX = 60f,
        posY = 420f,
        configSummary = "Telegram Bot: sendMessage",
        endpointOrExpression = "https://api.telegram.org/bot/sendMessage",
        payloadTemplate = "{\"chat_id\": \"@alerts\", \"text\": \"New Email Summary\"}",
      )

      nodes.addAll(listOf(n1, n2, n3, n4))
      connections.add(WorkflowConnection("edge_1_2", n1.id, n2.id))
      connections.add(WorkflowConnection("edge_2_3", n2.id, n3.id))
      connections.add(WorkflowConnection("edge_3_4", n3.id, n4.id))
    } else if (isSlack) {
      title = "Intelligent Slack Escalation Pipeline"
      description = "Captures critical incidents, analyzes severity using AI, and routes formatted alerts to Slack."
      requiredApps.addAll(listOf("slack", "gemini"))

      val n1 = WorkflowNode(
        id = "node_webhook_in",
        label = "Incoming Alert Webhook",
        type = WorkflowNodeType.TRIGGER_WEBHOOK,
        posX = 60f,
        posY = 60f,
        configSummary = "Endpoint: /webhook/alerts",
        endpointOrExpression = "/webhook/v1/alerts",
      )
      val n2 = WorkflowNode(
        id = "node_triage_ai",
        label = "AI Incident Triage",
        type = WorkflowNodeType.AI_AGENT,
        integrationId = "gemini",
        posX = 60f,
        posY = 180f,
        configSummary = "Determine severity (P1/P2/P3) and generate resolution steps",
        payloadTemplate = "Triage incident payload: {{input.payload}}",
      )
      val n3 = WorkflowNode(
        id = "node_post_slack",
        label = "Post to Slack Channel",
        type = WorkflowNodeType.ACTION_APP,
        integrationId = "slack",
        posX = 60f,
        posY = 300f,
        configSummary = "Slack: chat.postMessage",
        endpointOrExpression = "https://slack.com/api/chat.postMessage",
        payloadTemplate = "{\"channel\": \"#incident-alerts\", \"text\": \"Incident Triage\"}",
      )
      nodes.addAll(listOf(n1, n2, n3))
      connections.add(WorkflowConnection("edge_1_2", n1.id, n2.id))
      connections.add(WorkflowConnection("edge_2_3", n2.id, n3.id))
    } else if (isPriceOrCrypto) {
      title = "Automated Price Watcher & Alert"
      description = "Polls market data periodically and triggers an alert when target threshold conditions are met."
      requiredApps.addAll(listOf("http", "gemini"))

      val n1 = WorkflowNode(
        id = "node_schedule_poll",
        label = "Hourly Schedule Trigger",
        type = WorkflowNodeType.TRIGGER_SCHEDULE,
        posX = 60f,
        posY = 60f,
        configSummary = "Every hour (0 * * * *)",
        endpointOrExpression = "0 * * * *",
      )
      val n2 = WorkflowNode(
        id = "node_fetch_ticker",
        label = "Fetch Market Price API",
        type = WorkflowNodeType.ACTION_HTTP,
        posX = 60f,
        posY = 180f,
        configSummary = "GET market price",
        endpointOrExpression = "https://api.coingecko.com/api/v3/simple/price?ids=bitcoin&vs_currencies=usd",
      )
      val n3 = WorkflowNode(
        id = "node_check_rule",
        label = "Check Threshold Rule",
        type = WorkflowNodeType.LOGIC_IF,
        posX = 60f,
        posY = 300f,
        configSummary = "IF price change > 2%",
        endpointOrExpression = "input.bitcoin.usd > 50000",
      )
      val n4 = WorkflowNode(
        id = "node_notify_summary",
        label = "AI Insight Notification",
        type = WorkflowNodeType.AI_MODEL,
        integrationId = "gemini",
        posX = 60f,
        posY = 420f,
        configSummary = "Generate market movement insight",
        payloadTemplate = "Summarize price trend for: {{price}}",
      )
      nodes.addAll(listOf(n1, n2, n3, n4))
      connections.add(WorkflowConnection("edge_1_2", n1.id, n2.id))
      connections.add(WorkflowConnection("edge_2_3", n2.id, n3.id))
      connections.add(WorkflowConnection("edge_3_4", n3.id, n4.id))
    } else {
      title = "Custom Automation: " + prompt.take(30).trim().capitalizeFirst()
      description = "AI-generated pipeline to automate: $prompt"
      requiredApps.add("gemini")

      val n1 = WorkflowNode(
        id = "node_start_trigger",
        label = "Start Automation Event",
        type = WorkflowNodeType.TRIGGER_MANUAL,
        posX = 60f,
        posY = 60f,
        configSummary = "Manual / On-Demand Trigger",
      )
      val n2 = WorkflowNode(
        id = "node_ai_process",
        label = "AI Process & Logic",
        type = WorkflowNodeType.AI_MODEL,
        integrationId = "gemini",
        posX = 60f,
        posY = 180f,
        configSummary = "Process task: " + prompt.take(40),
        payloadTemplate = prompt,
      )
      val n3 = WorkflowNode(
        id = "node_output_action",
        label = "Execute Action Task",
        type = WorkflowNodeType.ACTION_HTTP,
        posX = 60f,
        posY = 300f,
        configSummary = "Deliver result to HTTPS endpoint",
        endpointOrExpression = "https://httpbin.org/post",
      )
      nodes.addAll(listOf(n1, n2, n3))
      connections.add(WorkflowConnection("edge_1_2", n1.id, n2.id))
      connections.add(WorkflowConnection("edge_2_3", n2.id, n3.id))
    }

    val validation = WorkflowEngine.validateWorkflow(nodes, connections)

    return GeneratedWorkflowProposal(
      title = title,
      description = description,
      requestedPrompt = prompt,
      modelUsed = modelUsed,
      requiredAppIds = requiredApps,
      nodes = nodes,
      connections = connections,
      validation = validation,
      testPlan = listOf(
        "Verify starting trigger fires cleanly",
        "Check required app credentials (${requiredApps.joinToString(", ")})",
        "Run Test Preview in sandbox before activating",
      ),
      isAiGenerated = false,
      sourceNote = "Local Workflow Builder",
    )
  }

  private fun String.capitalizeFirst(): String =
    if (isEmpty()) this else this[0].uppercaseChar() + substring(1)

  data class AiFieldSuggestion(
    val fieldName: String,
    val suggestedValue: String,
    val rationale: String,
    val isAiGenerated: Boolean,
    val sourceNote: String,
  )

  data class AiProviderProbeResult(
    val ok: Boolean,
    val statusCode: Int,
    val message: String,
    val latencyMs: Long,
  )

  suspend fun generateAiFieldSuggestion(
    context: Context,
    node: WorkflowNode,
    fieldName: String,
    currentValue: String,
    modelChoice: String = "gemini-3.8-flash",
  ): AiFieldSuggestion {
    val cleanField = fieldName.trim()
    val modelId = resolveGeminiModelId(modelChoice)
    if (initializeFirebaseSafely(context)) {
      try {
        val model =
          Firebase.ai.generativeModel(
            modelName = modelId,
            generationConfig =
              generationConfig {
                temperature = 0.25f
              },
            systemInstruction =
              content {
                text(
                  "You are LWflow's Node Field Assistant. Output ONLY a single clean value for the requested node configuration field — no markdown fences or preamble. Keep URLs HTTPS, preserve {{ \$json.* }} bindings, and never invent secrets."
                )
              },
          )
        val prompt =
          """
          Node Label: ${node.label}
          Node Type: ${node.type.label} (${node.type.wireValue})
          Integration: ${node.integrationId.ifBlank { "none" }}
          Target Field: $cleanField
          Current Value: ${currentValue.ifBlank { "<empty>" }}
          Config Summary: ${node.configSummary.ifBlank { "none" }}

          Suggest the cleanest production-ready value for '$cleanField'.
          """.trimIndent()
        val resp = withTimeout(30_000L) { model.generateContent(prompt) }
        val suggested = resp.text?.trim()?.removeSurrounding("```")?.trim().orEmpty()
        if (suggested.isNotBlank()) {
          return AiFieldSuggestion(
            fieldName = cleanField,
            suggestedValue = suggested,
            rationale = "Generated by $modelId for ${node.label}",
            isAiGenerated = true,
            sourceNote = "AI Field Assistant ($modelId)",
          )
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.w(TAG, "Field suggestion fallback triggered", e)
      }
    }

    val deterministic =
      when {
        cleanField.contains("endpoint", ignoreCase = true) || cleanField.contains("url", ignoreCase = true) ->
          when (node.type) {
            WorkflowNodeType.ACTION_HTTP -> currentValue.ifBlank { "https://httpbin.org/post" }
            WorkflowNodeType.TRIGGER_SCHEDULE -> currentValue.ifBlank { "0 9 * * 1-5" }
            WorkflowNodeType.TRIGGER_WEBHOOK -> currentValue.ifBlank { "/hooks/${node.id}" }
            WorkflowNodeType.LOGIC_IF, WorkflowNodeType.DATA_FILTER ->
              currentValue.ifBlank { "{{ \$json.status }} == ok" }
            else -> currentValue.ifBlank { "gemini-3.8-flash" }
          }
        cleanField.contains("payload", ignoreCase = true) || cleanField.contains("json", ignoreCase = true) ->
          when (node.type) {
            WorkflowNodeType.ACTION_HTTP, WorkflowNodeType.ACTION_APP ->
              "{\n  \"source\": \"lwflow\",\n  \"node\": \"${node.label}\",\n  \"summary\": \"{{ \$json.n1 }}\"\n}"
            WorkflowNodeType.DATA_TRANSFORM ->
              "{\n  \"normalized\": true,\n  \"payload\": \"{{ \$json.n1 }}\"\n}"
            else -> currentValue.ifBlank { "{\n  \"input\": \"{{ \$json.n1 }}\"\n}" }
          }
        else ->
          when (node.type) {
            WorkflowNodeType.AI_MODEL, WorkflowNodeType.AI_AGENT ->
              "Analyze the incoming JSON payload, highlight risks in 3 concise bullet points, and format the summary cleanly."
            WorkflowNodeType.ACTION_HTTP ->
              "POST with JSON payload and retry once on transient 5xx responses"
            WorkflowNodeType.TRIGGER_SCHEDULE ->
              "Run every weekday at 09:00 UTC"
            else ->
              currentValue.ifBlank { "Process validated payload for ${node.label}" }
          }
      }

    return AiFieldSuggestion(
      fieldName = cleanField,
      suggestedValue = deterministic,
      rationale = "Structured template suggestion for ${node.type.label}",
      isAiGenerated = false,
      sourceNote = "Local Field Helper",
    )
  }

  private const val GENERAL_CHAT_SYSTEM_PROMPT =
    "You are a helpful, accurate, and versatile AI assistant inside LWflow. Help users with any topic—general questions, coding, writing, math, research, brainstorming, and troubleshooting—as well as LWflow automation workflows, nodes, APIs, and debugging when asked. Respond clearly, directly, and conversationally."

  private fun sanitizePromptText(raw: String, redactSecrets: Boolean): String {
    if (!redactSecrets) return raw
    return raw
      .replace(Regex("(?i)(bearer\\s+)[A-Za-z0-9._\\-+/=]{12,}"), "$1[REDACTED]")
      .replace(Regex("\\b(sk-[A-Za-z0-9_\\-]{12,}|AIza[0-9A-Za-z_\\-]{20,}|xox[baprs]-[A-Za-z0-9\\-]{10,}|ghp_[A-Za-z0-9]{16,})\\b"), "[REDACTED_SECRET]")
  }

  suspend fun streamChatMessage(
    context: Context,
    userPrompt: String,
    history: List<AiConversationMessage>,
    modelChoice: String = "gemini-3.8-flash",
    providers: List<com.example.domain.model.AiProviderConnection> = emptyList(),
    secretLookup: (providerId: String) -> String? = { null },
    streamingEnabled: Boolean = true,
    privacyRedactionEnabled: Boolean = true,
    onPartialResponse: (String) -> Unit = {},
  ): Result<String> {
    val clean = sanitizePromptText(userPrompt.trim(), privacyRedactionEnabled)
    if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Enter a message first."))

    val validHistory =
      history
        .filter { !it.isError && !it.isStreaming && it.text.isNotBlank() }
        .takeLast(20)
        .map { msg ->
          msg.isUser to sanitizePromptText(msg.text.trim(), privacyRedactionEnabled)
        }

    val chosenTrimmed = modelChoice.trim().ifBlank { "gemini-3.8-flash" }
    val matchingExternal =
      providers.firstOrNull { provider ->
        provider.providerId != "gemini" &&
          (provider.selectedModel.equals(chosenTrimmed, ignoreCase = true) ||
            provider.availableModels.any { it.equals(chosenTrimmed, ignoreCase = true) })
      }

    if (matchingExternal != null) {
      val apiKey = secretLookup(matchingExternal.providerId)?.trim().orEmpty()
      if (matchingExternal.providerId != "ollama" && apiKey.isEmpty()) {
        return Result.failure(
          IllegalStateException(
            "Configure an API key for ${matchingExternal.displayName} in AI Models & Providers to use $chosenTrimmed."
          )
        )
      }
      return callExternalProviderChat(
        provider = matchingExternal,
        modelName = chosenTrimmed,
        apiKey = apiKey,
        history = validHistory,
        userPrompt = clean,
      )
    }

    if (!initializeFirebaseSafely(context)) {
      return Result.failure(
        IllegalStateException("Firebase AI Logic is unavailable. Check network connectivity and configuration.")
      )
    }

    val geminiProviderModel =
      providers.firstOrNull { it.providerId == "gemini" }?.selectedModel?.trim().orEmpty()
    val modelId =
      when {
        chosenTrimmed.startsWith("gemini-", ignoreCase = true) -> resolveGeminiModelId(chosenTrimmed)
        geminiProviderModel.startsWith("gemini-", ignoreCase = true) -> resolveGeminiModelId(geminiProviderModel)
        else -> resolveGeminiModelId(chosenTrimmed)
      }

    return try {
      val model =
        Firebase.ai.generativeModel(
          modelName = modelId,
          generationConfig =
            generationConfig {
              temperature = 0.7f
            },
          systemInstruction =
            content {
              text(GENERAL_CHAT_SYSTEM_PROMPT)
            },
        )
      val chatHistory =
        validHistory.map { (isUser, text) ->
          content(role = if (isUser) "user" else "model") {
            text(text)
          }
        }
      val chat = model.startChat(history = chatHistory)
      val finalText =
        withTimeout(60_000L) {
          if (streamingEnabled) {
            val acc = StringBuilder()
            chat.sendMessageStream(clean).collect { chunk ->
              val piece = chunk.text.orEmpty()
              if (piece.isNotEmpty()) {
                acc.append(piece)
                onPartialResponse(acc.toString())
              }
            }
            acc.toString().trim()
          } else {
            chat.sendMessage(clean).text?.trim().orEmpty()
          }
        }
      if (finalText.isNotEmpty()) {
        Result.success(finalText)
      } else {
        Result.failure(IllegalStateException("$modelId returned an empty response."))
      }
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "AI chat timed out for $modelId", e)
      Result.failure(IllegalStateException("Request timed out after 60 seconds. Tap Retry to try again."))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Firebase AI chat failed for $modelId", e)
      Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to generate AI response."))
    }
  }

  private suspend fun callExternalProviderChat(
    provider: com.example.domain.model.AiProviderConnection,
    modelName: String,
    apiKey: String,
    history: List<Pair<Boolean, String>>,
    userPrompt: String,
  ): Result<String> =
    withContext(Dispatchers.IO) {
      val baseUrl = provider.endpointUrl.trim().trimEnd('/')
      val lower = baseUrl.lowercase()
      val validScheme =
        lower.startsWith("https://") ||
          lower.startsWith("http://10.0.2.2") ||
          lower.startsWith("http://127.0.0.1") ||
          lower.startsWith("http://localhost")
      if (!validScheme) {
        return@withContext Result.failure(
          IllegalStateException("Endpoint for ${provider.displayName} must use HTTPS.")
        )
      }

      try {
        withTimeout(60_000L) {
          val client =
            okhttp3.OkHttpClient.Builder()
              .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
              .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
              .build()
          val mediaType = "application/json; charset=utf-8".toMediaType()

          val request =
            if (provider.providerId == "anthropic") {
              val msgs = JSONArray()
              history.forEach { (isUser, text) ->
                msgs.put(JSONObject().put("role", if (isUser) "user" else "assistant").put("content", text))
              }
              msgs.put(JSONObject().put("role", "user").put("content", userPrompt))
              val payload =
                JSONObject()
                  .put("model", modelName)
                  .put("max_tokens", 2048)
                  .put("system", GENERAL_CHAT_SYSTEM_PROMPT)
                  .put("messages", msgs)
                  .toString()
              okhttp3.Request.Builder()
                .url("$baseUrl/messages")
                .post(payload.toRequestBody(mediaType))
                .header("x-api-key", apiKey)
                .header("anthropic-version", "2023-06-01")
                .header("Content-Type", "application/json")
                .build()
            } else {
              val msgs = JSONArray()
              msgs.put(JSONObject().put("role", "system").put("content", GENERAL_CHAT_SYSTEM_PROMPT))
              history.forEach { (isUser, text) ->
                msgs.put(JSONObject().put("role", if (isUser) "user" else "assistant").put("content", text))
              }
              msgs.put(JSONObject().put("role", "user").put("content", userPrompt))
              val payload =
                JSONObject()
                  .put("model", modelName)
                  .put("messages", msgs)
                  .toString()
              val chatUrl =
                when {
                  provider.providerId == "ollama" && !baseUrl.endsWith("/v1") -> "$baseUrl/v1/chat/completions"
                  else -> "$baseUrl/chat/completions"
                }
              val builder =
                okhttp3.Request.Builder()
                  .url(chatUrl)
                  .post(payload.toRequestBody(mediaType))
                  .header("Content-Type", "application/json")
              if (apiKey.isNotBlank()) {
                builder.header("Authorization", "Bearer $apiKey")
              }
              builder.build()
            }

          client.newCall(request).execute().use { resp ->
            val rawBody = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
              val apiErr =
                runCatching {
                  val obj = JSONObject(rawBody)
                  obj.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
                    ?: obj.optString("message").takeIf { it.isNotBlank() }
                }.getOrNull()
              return@withTimeout Result.failure(
                IllegalStateException(apiErr ?: "${provider.displayName} returned HTTP ${resp.code}")
              )
            }
            val parsed =
              if (provider.providerId == "anthropic") {
                val contentArr = JSONObject(rawBody).optJSONArray("content")
                buildString {
                  if (contentArr != null) {
                    for (i in 0 until contentArr.length()) {
                      val block = contentArr.optJSONObject(i) ?: continue
                      if (block.optString("type") == "text") {
                        append(block.optString("text"))
                      }
                    }
                  }
                }.trim()
              } else {
                val choices = JSONObject(rawBody).optJSONArray("choices")
                choices?.optJSONObject(0)?.optJSONObject("message")?.optString("content")?.trim().orEmpty()
              }
            if (parsed.isNotEmpty()) {
              Result.success(parsed)
            } else {
              Result.failure(IllegalStateException("${provider.displayName} returned an empty response."))
            }
          }
        }
      } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "External AI provider chat timed out", e)
        Result.failure(IllegalStateException("Request timed out after 60 seconds. Tap Retry to try again."))
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "External AI provider chat failed", e)
        Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to contact ${provider.displayName}."))
      }
    }

  suspend fun answerAutomationChat(
    context: Context,
    userPrompt: String,
    history: List<Pair<Boolean, String>>,
    modelChoice: String = "gemini-3.8-flash",
  ): Result<String> {
    val convertedHistory =
      history.map { (isUser, text) ->
        AiConversationMessage(isUser = isUser, text = text)
      }
    return streamChatMessage(
      context = context,
      userPrompt = userPrompt,
      history = convertedHistory,
      modelChoice = modelChoice,
      streamingEnabled = false,
    )
  }

  suspend fun testProviderEndpoint(
    context: Context,
    providerId: String,
    endpointUrl: String,
    apiKey: String,
  ): AiProviderProbeResult =
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
      val started = System.currentTimeMillis()
      if (providerId == "gemini") {
        val ready = initializeFirebaseSafely(context)
        val elapsed = (System.currentTimeMillis() - started).coerceAtLeast(1L)
        return@withContext if (ready) {
          AiProviderProbeResult(true, 200, "Firebase AI Logic initialized cleanly.", elapsed)
        } else {
          AiProviderProbeResult(false, 0, "Firebase AI Logic unavailable (check google-services.json).", elapsed)
        }
      }
      val cleanBase = endpointUrl.trim().trimEnd('/')
      val lower = cleanBase.lowercase()
      val validScheme =
        lower.startsWith("https://") ||
          lower.startsWith("http://10.0.2.2") ||
          lower.startsWith("http://127.0.0.1") ||
          lower.startsWith("http://localhost")
      if (!validScheme) {
        return@withContext AiProviderProbeResult(false, 0, "Endpoint must use HTTPS (or local dev tunnel).", 0L)
      }
      val probeUrl =
        when (providerId) {
          "ollama" -> "$cleanBase/api/tags"
          else -> "$cleanBase/models"
        }
      val client =
        okhttp3.OkHttpClient.Builder()
          .connectTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
          .readTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
          .build()
      val builder = okhttp3.Request.Builder().url(probeUrl).get().header("Accept", "application/json")
      if (apiKey.isNotBlank()) {
        if (providerId == "anthropic") {
          builder.header("x-api-key", apiKey.trim())
          builder.header("anthropic-version", "2023-06-01")
        } else {
          builder.header("Authorization", "Bearer ${apiKey.trim()}")
        }
      }
      return@withContext try {
        client.newCall(builder.build()).execute().use { resp ->
          val elapsed = (System.currentTimeMillis() - started).coerceAtLeast(1L)
          if (resp.isSuccessful) {
            AiProviderProbeResult(true, resp.code, "Verified HTTP ${resp.code} (${elapsed}ms)", elapsed)
          } else {
            AiProviderProbeResult(false, resp.code, "Server returned HTTP ${resp.code}", elapsed)
          }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        val elapsed = (System.currentTimeMillis() - started).coerceAtLeast(1L)
        AiProviderProbeResult(false, 0, e.localizedMessage ?: "Connection failed", elapsed)
      }
    }
}

