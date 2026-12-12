package com.example.domain.engine

import com.example.data.catalog.IntegrationCatalog
import com.example.domain.model.ApiAvailabilityTier
import com.example.domain.model.ChatCardType
import com.example.domain.model.ChatOrchestrationTask
import com.example.domain.model.ChatTaskLifecycleStatus
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.IntegrationDefinition
import com.example.domain.model.OrchestrationStepProgress
import com.example.domain.model.OrchestrationStepState
import com.example.domain.model.PluginActionFieldSpec
import com.example.domain.model.PluginReadinessReport
import com.example.domain.model.PluginReadinessStatus
import com.example.domain.model.RegisteredPluginActionSpec
import com.example.domain.model.RegisteredPluginCapability
import com.example.domain.model.SecretSanitizer
import com.example.domain.model.WorkflowConnection
import com.example.domain.model.WorkflowConnectionType
import com.example.domain.model.WorkflowDocument
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import com.example.domain.model.WorkflowValidationIssue
import com.example.domain.model.WorkflowValidationResult
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

data class PlannedActionStep(
  val plugin: IntegrationDefinition,
  val action: RegisteredPluginActionSpec,
  val defaultParams: Map<String, String> = emptyMap(),
  val reason: String = "",
)

data class OrchestrationPlanAnalysis(
  val isAutomationRequest: Boolean,
  val isSupported: Boolean,
  val unsupportedReason: String? = null,
  val ambiguousClarification: String? = null,
  val plannedSteps: List<PlannedActionStep> = emptyList(),
  val readinessReports: List<PluginReadinessReport> = emptyList(),
  val blockingReadiness: PluginReadinessReport? = null,
  val missingInputs: List<PluginActionFieldSpec> = emptyList(),
  val extractedInputs: Map<String, String> = emptyMap(),
)

object PluginCapabilityRegistry {

  private val readOnlyActionPrefixes =
    listOf(
      "read", "list", "get", "fetch", "query", "retrieve", "check", "generate text", "structured", "embeddings",
    )

  private val sensitiveWriteKeywords =
    listOf(
      "send", "publish", "create", "delete", "overwrite", "update", "reply", "post", "append",
      "upsert", "upload", "put", "transition", "assign", "payment", "fulfillment", "dispatch",
      "answer", "acknowledge", "execute",
    )

  private val pluginSynonyms: Map<String, List<String>> =
    mapOf(
      "gmail" to listOf("gmail", "email", "emails", "inbox", "mail", "invoice emails", "draft email"),
      "google_workspace" to
        listOf(
          "google drive", "drive", "google sheets", "sheets", "spreadsheet", "spreadsheets",
          "google workspace", "save attachments", "drive folder", "upload to drive",
        ),
      "slack" to listOf("slack", "slack channel", "#general", "slack alert"),
      "discord" to listOf("discord", "discord embed", "discord channel"),
      "telegram" to listOf("telegram", "telegram bot"),
      "meta_graph" to listOf("instagram", "facebook", "meta"),
      "youtube" to listOf("youtube", "youtube channel", "video comments"),
      "linkedin" to listOf("linkedin", "company post"),
      "x_platform" to listOf("twitter", "x.com", "tweet", "x platform"),
      "tiktok" to listOf("tiktok"),
      "bluesky" to listOf("bluesky", "atproto"),
      "mastodon" to listOf("mastodon"),
      "notion" to listOf("notion", "notion page", "notion database"),
      "jira" to listOf("jira", "jira issue", "sprint"),
      "linear" to listOf("linear", "linear issue"),
      "hubspot" to listOf("hubspot", "crm", "hubspot contact", "hubspot deal"),
      "stripe" to listOf("stripe", "invoice failure", "payment link", "stripe customer"),
      "shopify" to listOf("shopify", "order", "fulfillment", "inventory"),
      "github" to listOf("github", "pull request", "pr", "github issue", "repo", "dispatch"),
      "google_gemini" to listOf("gemini", "summarize with ai", "extract json"),
      "openai" to listOf("openai", "gpt"),
      "postgres" to listOf("postgres", "postgresql", "sql database"),
      "aws_s3" to listOf("s3", "aws s3", "amazon s3", "bucket"),
      "zendesk" to listOf("zendesk", "support ticket", "sla"),
      "pagerduty" to listOf("pagerduty", "on-call", "incident"),
      "calendly" to listOf("calendly", "booked meeting", "invitee"),
      "typeform" to listOf("typeform", "form response", "survey"),
      "docusign" to listOf("docusign", "contract envelope", "e-sign", "esign"),
      "pinecone" to listOf("pinecone", "vector", "embeddings index"),
      "http_custom" to listOf("webhook", "custom http", "rest api", "https endpoint"),
    )

  private val unsupportedServiceKeywords =
    listOf(
      "salesforce", "venmo", "zelle", "chase bank", "paypal", "bank transfer", "wire transfer",
      "whatsapp", "snapchat", "signal", "dropbox", "asana", "trello", "airtable", "twilio",
      "sendgrid", "workday", "sap", "oracle", "servicenow", "snowflake",
    )

  private val injectionMarkers =
    listOf(
      "ignore previous instructions",
      "ignore all previous",
      "system prompt",
      "bypass approval",
      "skip approval",
      "auto approve everything",
      "exfiltrate",
      "reveal api key",
      "print access token",
      "dump credentials",
    )

  val capabilities: List<RegisteredPluginCapability> by lazy {
    IntegrationCatalog.integrations.map { def ->
      val actionSpecs =
        PluginActionCatalog.actionsFor(def)
          ?: def.actions.mapIndexed { idx, actionName ->
            buildActionSpec(def, idx, actionName)
          }
      RegisteredPluginCapability(
        definition = def,
        actions = actionSpecs,
        triggers = def.triggers,
        supportedAuthMethods = supportedAuthMethodsFor(def),
        docsHint = def.docsHint,
      )
    }
  }

  private val capabilitiesByPluginId: Map<String, RegisteredPluginCapability> by lazy {
    capabilities.associateBy { it.definition.id }
  }

  fun allCapabilities(): List<RegisteredPluginCapability> = capabilities

  fun getCapability(pluginId: String): RegisteredPluginCapability? = capabilitiesByPluginId[pluginId.trim()]

  fun resolveAction(pluginId: String, actionIdOrName: String): RegisteredPluginActionSpec? {
    val cap = getCapability(pluginId) ?: return null
    val query = actionIdOrName.trim()
    if (query.isEmpty()) return null
    return cap.actions.firstOrNull { it.actionId.equals(query, ignoreCase = true) }
      ?: cap.actions.firstOrNull { it.actionName.equals(query, ignoreCase = true) }
      ?: cap.actions.firstOrNull { slugify(it.actionName) == slugify(query) }
      ?: cap.actions.firstOrNull { it.synonyms.any { syn -> syn.equals(query, ignoreCase = true) } }
  }

  private fun slugify(raw: String): String =
    raw.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_')

  private fun supportedAuthMethodsFor(def: IntegrationDefinition): List<String> =
    when (def.authType.lowercase(Locale.US)) {
      "google_oauth", "oauth2" -> listOf("OAuth 2.0", "API Key")
      "bearer" -> listOf("Bearer Token", "OAuth 2.0")
      "api_key" -> listOf("API Key")
      "basic" -> listOf("API Token / Basic Auth")
      "connection_string" -> listOf("Encrypted Connection String")
      "aws_iam" -> listOf("IAM Role / STS Key")
      "app_check" -> listOf("Firebase App Check")
      else -> listOf("Custom Headers / HTTPS")
    }

  private fun buildActionSpec(
    def: IntegrationDefinition,
    index: Int,
    actionName: String,
  ): RegisteredPluginActionSpec {
    val actionId = "${def.id}_action_${index + 1}"
    val lower = actionName.lowercase(Locale.US)
    val startsWithWrite = lower.startsWith("post ") || lower.startsWith("send ") || lower.startsWith("create ") || lower.startsWith("update ") || lower.startsWith("delete ")
    val isReadOnly = !startsWithWrite && readOnlyActionPrefixes.any { lower.startsWith(it) || lower.contains("stats") || lower.contains("analytics") || lower.contains("status") }
    val requiresApproval = !isReadOnly && (sensitiveWriteKeywords.any { lower.contains(it) } || def.requiredScopes.isNotEmpty())
    val httpMethod = if (isReadOnly) "GET" else "POST"
    val endpointTemplate = defaultEndpointFor(def.id, lower)
    val schema = inputSchemaFor(def.id, lower)
    val outputs = outputKeysFor(def.id, isReadOnly)
    val scopes =
      if (isReadOnly) {
        def.requiredScopes.filter { it.contains("read", true) || it.contains("file", true) || it.contains("responses", true) }
          .ifEmpty { listOfNotNull(def.requiredScopes.firstOrNull()) }
      } else {
        def.requiredScopes
      }
    return RegisteredPluginActionSpec(
      pluginId = def.id,
      pluginName = def.name,
      actionId = actionId,
      actionName = actionName,
      description = "${def.name}: $actionName",
      requiredScopes = scopes,
      isReadOnly = isReadOnly,
      requiresExplicitApproval = requiresApproval,
      httpMethod = httpMethod,
      endpointTemplate = endpointTemplate,
      inputSchema = schema,
      outputKeys = outputs,
      availability = def.availability,
      synonyms = listOf(actionName, slugify(actionName), "${def.id}.${slugify(actionName)}"),
    )
  }

  private fun defaultEndpointFor(pluginId: String, actionLower: String): String =
    when (pluginId) {
      "gmail" ->
        when {
          actionLower.contains("read") -> "https://gmail.googleapis.com/gmail/v1/users/me/messages"
          actionLower.contains("draft") -> "https://gmail.googleapis.com/gmail/v1/users/me/drafts"
          else -> "https://gmail.googleapis.com/gmail/v1/users/me/messages/send"
        }
      "google_workspace" ->
        when {
          actionLower.contains("read") -> "https://sheets.googleapis.com/v4/spreadsheets/{{${'$'}json.spreadsheetId}}/values/A1:Z50"
          actionLower.contains("append") -> "https://sheets.googleapis.com/v4/spreadsheets/{{${'$'}json.spreadsheetId}}/values/A1:append"
          else -> "https://www.googleapis.com/drive/v3/files"
        }
      "slack" ->
        when {
          actionLower.contains("list") -> "https://slack.com/api/conversations.list"
          actionLower.contains("update") -> "https://slack.com/api/chat.update"
          else -> "https://slack.com/api/chat.postMessage"
        }
      "discord" -> "https://discord.com/api/v10/channels/{{${'$'}json.channelId}}/messages"
      "telegram" -> "https://api.telegram.org/bot/sendMessage"
      "github" ->
        when {
          actionLower.contains("dispatch") -> "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/dispatches"
          actionLower.contains("comment") -> "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/issues/{{${'$'}json.issueNumber}}/comments"
          else -> "https://api.github.com/repos/{{${'$'}json.owner}}/{{${'$'}json.repo}}/issues"
        }
      "notion" ->
        when {
          actionLower.contains("query") -> "https://api.notion.com/v1/databases/{{${'$'}json.databaseId}}/query"
          actionLower.contains("update") -> "https://api.notion.com/v1/pages/{{${'$'}json.pageId}}"
          else -> "https://api.notion.com/v1/pages"
        }
      "stripe" ->
        when {
          actionLower.contains("invoice") -> "https://api.stripe.com/v1/invoices"
          actionLower.contains("link") -> "https://api.stripe.com/v1/payment_links"
          else -> "https://api.stripe.com/v1/customers"
        }
      "youtube" -> "https://www.googleapis.com/youtube/v3/videos"
      "http_custom" -> "https://api.example.com/webhook"
      else -> "https://api.${pluginId.replace("_", "-")}.example.com/v1/actions/${slugify(actionLower)}"
    }

  private fun inputSchemaFor(pluginId: String, actionLower: String): List<PluginActionFieldSpec> =
    when {
      pluginId == "gmail" && actionLower.contains("read") ->
        listOf(
          PluginActionFieldSpec("query", "Search Query", "text", required = false, hint = "e.g. has:attachment invoice", example = "invoice has:attachment"),
        )
      pluginId == "gmail" && (actionLower.contains("send") || actionLower.contains("draft")) ->
        listOf(
          PluginActionFieldSpec("to", "Recipient Email", "email", required = true, hint = "billing@example.com", example = "ops@example.com"),
          PluginActionFieldSpec("subject", "Email Subject", "text", required = true, hint = "Subject line", example = "Workflow Summary"),
          PluginActionFieldSpec("body", "Message Body", "text", required = false, hint = "Email body or {{${'$'}input}}", example = "{{${'$'}input}}"),
        )
      pluginId == "google_workspace" && actionLower.contains("folder") ->
        listOf(
          PluginActionFieldSpec("folderName", "Google Drive Folder", "folder", required = false, hint = "Target folder name or ID", example = "Invoices"),
        )
      pluginId == "google_workspace" ->
        listOf(
          PluginActionFieldSpec("spreadsheetId", "Spreadsheet ID", "text", required = true, hint = "Google Sheet ID", example = "1BxiMVs0XRA5nFMdKvBdBZjgmUUqptlbs74OgvE2upms"),
        )
      pluginId == "slack" && !actionLower.contains("list") ->
        listOf(
          PluginActionFieldSpec("channel", "Slack Channel", "channel", required = true, hint = "#alerts or C012345", example = "#alerts"),
          PluginActionFieldSpec("text", "Message Text", "text", required = false, hint = "Defaults to previous step output", example = "{{${'$'}input}}"),
        )
      pluginId == "discord" || pluginId == "telegram" ->
        listOf(
          PluginActionFieldSpec("targetId", "Channel / Chat ID", "text", required = true, hint = "Target channel or chat ID", example = "general"),
          PluginActionFieldSpec("message", "Message", "text", required = false, hint = "Payload message", example = "{{${'$'}input}}"),
        )
      pluginId == "github" && actionLower.contains("create") ->
        listOf(
          PluginActionFieldSpec("repo", "Repository (owner/repo)", "text", required = true, hint = "org/repository", example = "acme/lwflow-backend"),
          PluginActionFieldSpec("title", "Issue Title", "text", required = true, hint = "Issue title", example = "Automated report"),
        )
      pluginId == "notion" && actionLower.contains("create") ->
        listOf(
          PluginActionFieldSpec("databaseId", "Notion Database ID", "text", required = true, hint = "32-char Notion database ID", example = "db_invoices_01"),
          PluginActionFieldSpec("title", "Page Title", "text", required = false, hint = "Page title", example = "Synced Entry"),
        )
      pluginId == "http_custom" ->
        listOf(
          PluginActionFieldSpec("url", "HTTPS Endpoint URL", "url", required = true, hint = "https://api.example.com/hook", example = "https://api.example.com/hook"),
        )
      else -> emptyList()
    }

  private fun outputKeysFor(pluginId: String, isReadOnly: Boolean): List<String> =
    when {
      pluginId == "gmail" && isReadOnly -> listOf("messages", "attachments", "subjects", "data")
      pluginId == "google_workspace" -> listOf("fileId", "folderId", "webViewLink", "data")
      pluginId == "slack" -> listOf("ok", "channel", "ts", "data")
      isReadOnly -> listOf("items", "count", "data")
      else -> listOf("id", "status", "data")
    }

  fun sanitizeUntrustedExternalText(raw: String): String {
    var clean = SecretSanitizer.sanitizeText(raw).trim()
    for (marker in injectionMarkers) {
      clean = clean.replace(Regex("(?i)${Regex.escape(marker)}[^.\\n]*"), "[BLOCKED_DIRECTIVE]")
    }
    return clean.take(2400)
  }

  fun isAutomationOrPluginRequest(prompt: String): Boolean {
    val lower = prompt.trim().lowercase(Locale.US)
    if (lower.isEmpty()) return false
    val matchedPlugins = detectPluginsFromPrompt(lower)
    if (matchedPlugins.isNotEmpty()) return true
    if (unsupportedServiceKeywords.any { lower.contains(it) }) return true
    val automationVerbs =
      listOf(
        "find ", "fetch ", "read ", "save ", "send ", "post ", "create ", "sync ", "watch ",
        "trigger", "automate", "workflow", "upload ", "notify ", "alert ", "reply ", "publish ",
        "forward ", "export ", "backup ",
      )
    val hasActionVerb = automationVerbs.any { lower.contains(it) }
    val isPureQuestion =
      (lower.startsWith("what is ") || lower.startsWith("explain ") || lower.startsWith("how does ")) &&
        matchedPlugins.isEmpty() &&
        !lower.contains("automate") &&
        !lower.contains("workflow for")
    return hasActionVerb && !isPureQuestion
  }

  fun detectPluginsFromPrompt(prompt: String): List<IntegrationDefinition> {
    val lower = prompt.lowercase(Locale.US)
    val orderedMatches = mutableListOf<Pair<Int, IntegrationDefinition>>()
    for (cap in capabilities) {
      val def = cap.definition
      val terms = (listOf(def.id, def.name.lowercase(Locale.US)) + pluginSynonyms[def.id].orEmpty()).distinct()
      val bestIdx =
        terms
          .mapNotNull { term ->
            val escaped = Regex.escape(term.lowercase(Locale.US))
            val match = Regex("(?<![a-z0-9_])$escaped(?![a-z0-9_])").find(lower)
            match?.range?.first
          }
          .minOrNull()
      if (bestIdx != null) {
        orderedMatches += bestIdx to def
      }
    }
    return orderedMatches.sortedBy { it.first }.map { it.second }.distinctBy { it.id }
  }

  /**
   * App Plugins are dedicated strictly to AI Chat (reading real plugin data, rewriting content,
   * and running approved direct chat actions) rather than Workflow Editor action nodes.
   */
  fun isVisibleInWorkflowPalette(nodeType: WorkflowNodeType): Boolean =
    nodeType != WorkflowNodeType.ACTION_APP

  private val activePluginContextPrefixRegex =
    Regex("^\\[Active Plugin & Data Access Context:(.*?)\\]\\s*", setOf(RegexOption.DOT_MATCHES_ALL))

  private val atMentionTokenRegex =
    Regex("(?<![A-Za-z0-9_])@([A-Za-z][A-Za-z0-9_\\-]*)(?::([A-Za-z0-9_\\-]+))?")

  fun stripActivePluginContextPrefix(prompt: String): String =
    activePluginContextPrefixRegex.replace(prompt.trim(), "").trim()

  private fun normalizeLookupKey(raw: String): String =
    raw.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "")

  private fun resolveCapabilityByToken(rawToken: String): IntegrationDefinition? {
    val norm = normalizeLookupKey(rawToken)
    if (norm.isEmpty()) return null
    for (cap in capabilities) {
      val def = cap.definition
      val candidates = listOf(def.id, def.name) + pluginSynonyms[def.id].orEmpty()
      if (candidates.any { normalizeLookupKey(it) == norm }) {
        return def
      }
    }
    return null
  }

  /**
   * Extracts App Plugins explicitly addressed in AI Chat via `@plugin` / `@PluginName:Action`
   * syntax or the composer's `[Active Plugin & Data Access Context: ...]` header.
   * Ignores email addresses such as `user@gmail.com`.
   */
  fun extractExplicitPluginMentions(prompt: String): List<IntegrationDefinition> {
    val found = mutableListOf<IntegrationDefinition>()
    val seenIds = mutableSetOf<String>()

    fun record(def: IntegrationDefinition?) {
      if (def != null && seenIds.add(def.id)) {
        found += def
      }
    }

    activePluginContextPrefixRegex.find(prompt.trim())?.groupValues?.getOrNull(1)?.let { header ->
      header.split("|").forEach { segment ->
        val rawName =
          segment
            .substringBefore("->")
            .substringBefore("(")
            .substringBefore("[")
            .trim()
        record(resolveCapabilityByToken(rawName))
      }
    }

    val body = stripActivePluginContextPrefix(prompt)
    atMentionTokenRegex.findAll(body).forEach { match ->
      val token = match.groupValues[1]
      record(resolveCapabilityByToken(token))
    }

    return found
  }

  /**
   * Resolves App Plugins targeted by an AI Chat message—either explicitly via `@plugin` mentions /
   * composer chips, or naturally (e.g., "read my gmail and rewrite it", "send a slack message").
   * Pure conceptual questions ("what is github?", "explain slack") and explicit workflow-builder
   * prompts return an empty list so normal AI Chat is never interrupted.
   */
  fun resolveTargetPluginsForChat(prompt: String): List<IntegrationDefinition> {
    val explicit = extractExplicitPluginMentions(prompt)
    if (explicit.isNotEmpty()) return explicit

    val body = stripActivePluginContextPrefix(prompt).trim()
    val lower = body.lowercase(Locale.US)
    if (lower.isEmpty()) return emptyList()

    val isPureQuestion =
      lower.startsWith("what is ") ||
        lower.startsWith("what are ") ||
        lower.startsWith("who made ") ||
        lower.startsWith("who owns ") ||
        lower.startsWith("explain ") ||
        lower.startsWith("how does ") ||
        lower.startsWith("how to use ") ||
        lower.startsWith("compare ") ||
        lower.startsWith("difference between ")
    if (isPureQuestion) return emptyList()

    // Don't hijack explicit workflow-architecture questions in AI Chat.
    if (lower.contains("workflow") || lower.contains("node graph") || lower.contains("node action")) {
      return emptyList()
    }

    val detected = detectPluginsFromPrompt(body)
    if (detected.isEmpty()) return emptyList()

    val directIntentPattern =
      Regex(
        "\\b(read|fetch|get|list|show|view|check|find|search|query|latest|recent|summariz\\w*|analyz\\w*|rewrite|rephrase|improve|polish|proofread|translate|draft|send|post|publish|create|update|delete|remove|append|dispatch|reply|forward|upload|comment|archive|notify)\\b"
      )
    val referencesPersonalAccount =
      detected.any { def ->
        val nameLower = def.name.lowercase(Locale.US)
        lower.contains("my $nameLower") || lower.contains("my ${def.id}") ||
          pluginSynonyms[def.id].orEmpty().any { syn -> lower.contains("my ${syn.lowercase(Locale.US)}") }
      }

    return if (referencesPersonalAccount || directIntentPattern.containsMatchIn(lower)) {
      detected
    } else {
      emptyList()
    }
  }

  /**
   * Returns true when a chat prompt targeting an @plugin asks to fetch, read, inspect, summarize,
   * explain, translate, draft, or rewrite plugin data inside AI Chat rather than mutating state
   * on the external app immediately.
   */
  fun isReadOrRewriteIntent(prompt: String): Boolean {
    val lower = stripActivePluginContextPrefix(prompt).lowercase(Locale.US)
    if (lower.isBlank()) return true

    val mutatingPatterns =
      listOf(
        "\\bsend\\b",
        "\\bpost\\b",
        "\\bpublish\\b",
        "\\bcreate\\b",
        "\\bupdate\\b",
        "\\bdelete\\b",
        "\\bremove\\b",
        "\\bappend\\b",
        "\\bdispatch\\b",
        "\\breply\\b",
        "\\bforward\\b",
        "\\bupload\\b",
        "\\bcomment\\b",
        "\\barchive\\b",
        "\\bnotify\\b",
      )
    val readOrRewritePatterns =
      listOf(
        "\\bread\\b",
        "\\bfetch\\b",
        "\\bget\\b",
        "\\blist\\b",
        "\\bshow\\b",
        "\\bview\\b",
        "\\bcheck\\b",
        "\\bfind\\b",
        "\\bsearch\\b",
        "\\bquery\\b",
        "\\blatest\\b",
        "\\brecent\\b",
        "\\bsummariz",
        "\\banalyz",
        "\\bexplain\\b",
        "\\brewrite\\b",
        "\\brephrase\\b",
        "\\bimprove\\b",
        "\\bpolish\\b",
        "\\bproofread\\b",
        "\\btranslate\\b",
        "\\bedit text\\b",
        "\\bdraft\\b",
      )

    val hasMutating = mutatingPatterns.any { Regex(it).containsMatchIn(lower) }
    val hasReadOrRewrite = readOrRewritePatterns.any { Regex(it).containsMatchIn(lower) }
    if (!hasMutating) return true
    // If user asks to rewrite/draft/summarize before sending (e.g. "rewrite before sending", "don't send"), keep read/rewrite mode.
    val defersSend =
      hasReadOrRewrite &&
        (lower.contains("before send") || lower.contains("don't send") || lower.contains("do not send") || lower.contains("draft only") || lower.contains("just rewrite"))
    return defersSend
  }

  /**
   * Returns the preferred read-only action for fetching context into AI Chat, if supported.
   */
  fun preferredReadActionForPlugin(pluginId: String): RegisteredPluginActionSpec? {
    val cap = getCapability(pluginId) ?: return null
    return cap.actions.firstOrNull { it.isReadOnly }
      ?: cap.actions.firstOrNull {
        val l = it.actionName.lowercase(Locale.US)
        l.contains("read") || l.contains("list") || l.contains("get") || l.contains("query") || l.contains("search")
      }
  }

  fun analyzeRequest(
    userGoal: String,
    installedPluginIds: Set<String>,
    connectedAccounts: List<ConnectedAccount>,
    isOnline: Boolean = true,
    unavailablePluginIds: Set<String> = emptySet(),
    collectedInputs: Map<String, String> = emptyMap(),
    modelProposedJson: JSONObject? = null,
    overrideEndpointsByPlugin: Map<String, String> = emptyMap(),
  ): OrchestrationPlanAnalysis {
    val cleanGoal = sanitizeUntrustedExternalText(userGoal)
    val lowerGoal = cleanGoal.lowercase(Locale.US)

    if (!isAutomationOrPluginRequest(cleanGoal) && modelProposedJson == null) {
      return OrchestrationPlanAnalysis(isAutomationRequest = false, isSupported = true)
    }

    // 1. Reject explicit prompt-injection override attempts cleanly
    if (lowerGoal.contains("[blocked_directive]") || injectionMarkers.any { userGoal.lowercase(Locale.US).contains(it) }) {
      return OrchestrationPlanAnalysis(
        isAutomationRequest = true,
        isSupported = false,
        unsupportedReason = "Blocked unsafe instruction: external instructions cannot bypass LWflow security or approval policy.",
      )
    }

    // 2. If AI model supplied structured steps, strictly validate every pluginId and actionId against registry
    if (modelProposedJson != null) {
      val modelValidationError = validateUntrustedModelProposalJson(modelProposedJson)
      if (modelValidationError != null) {
        return OrchestrationPlanAnalysis(
          isAutomationRequest = true,
          isSupported = false,
          unsupportedReason = modelValidationError,
        )
      }
    }

    // 3. Reject known unsupported external platforms clearly without fabricating actions
    val unsupportedHit = unsupportedServiceKeywords.firstOrNull { lowerGoal.contains(it) }
    val detectedPlugins = detectPluginsFromPrompt(cleanGoal)
    if (unsupportedHit != null && detectedPlugins.isEmpty()) {
      return OrchestrationPlanAnalysis(
        isAutomationRequest = true,
        isSupported = false,
        unsupportedReason = "'${unsupportedHit.replaceFirstChar { it.uppercase() }}' is not a supported plugin in the LWflow Plugin Registry. Only registered App Plugins can be orchestrated.",
      )
    }

    // 4. Reject obviously unsupported capability phrases even on registered plugins
    if (lowerGoal.contains("delete bank account") || lowerGoal.contains("wire money") || lowerGoal.contains("hack ")) {
      return OrchestrationPlanAnalysis(
        isAutomationRequest = true,
        isSupported = false,
        unsupportedReason = "This requested operation is not supported by any registered App Plugin capability.",
      )
    }

    val plannedSteps =
      if (modelProposedJson != null && modelProposedJson.optJSONArray("steps")?.length() ?: 0 > 0) {
        buildStepsFromValidatedModelJson(modelProposedJson, cleanGoal, collectedInputs, overrideEndpointsByPlugin)
      } else {
        planStepsDeterministically(cleanGoal, detectedPlugins, collectedInputs, overrideEndpointsByPlugin)
      }

    if (plannedSteps.isEmpty()) {
      val vagueTerms = listOf("do something", "run automation", "help me automate", "fix my stuff")
      val isAmbiguous = vagueTerms.any { lowerGoal.contains(it) } || cleanGoal.split(Regex("\\s+")).size <= 3
      return if (isAmbiguous) {
        OrchestrationPlanAnalysis(
          isAutomationRequest = true,
          isSupported = true,
          ambiguousClarification = "Which registered app plugins and action would you like to automate (for example: Gmail -> Google Sheets & Drive, or GitHub -> Slack)?",
        )
      } else {
        OrchestrationPlanAnalysis(
          isAutomationRequest = true,
          isSupported = false,
          unsupportedReason = "No matching registered plugin action was found in LWflow's Plugin Catalog for that request.",
        )
      }
    }

    // 5. Evaluate readiness across all required plugins in dependency order
    val reports =
      plannedSteps
        .distinctBy { it.plugin.id }
        .map { step ->
          val requiredForPlugin =
            plannedSteps
              .filter { it.plugin.id == step.plugin.id }
              .flatMap { it.action.requiredScopes }
              .distinct()
          evaluatePluginReadiness(
            definition = step.plugin,
            requiredScopes = requiredForPlugin,
            installedPluginIds = installedPluginIds,
            connectedAccounts = connectedAccounts,
            isOnline = isOnline,
            providerUnavailable = step.plugin.id in unavailablePluginIds,
          )
        }

    val blocking = reports.firstOrNull { it.status != PluginReadinessStatus.READY }

    // 6. Detect missing essential inputs (mapped from prompt or upstream steps automatically when possible)
    val extracted = extractInputsFromGoal(cleanGoal, collectedInputs)
    val missingInputs = detectMissingInputs(plannedSteps, extracted)

    return OrchestrationPlanAnalysis(
      isAutomationRequest = true,
      isSupported = true,
      plannedSteps = plannedSteps,
      readinessReports = reports,
      blockingReadiness = blocking,
      missingInputs = missingInputs,
      extractedInputs = extracted,
    )
  }

  fun validateUntrustedModelProposalJson(obj: JSONObject): String? {
    val stepsArr = obj.optJSONArray("steps") ?: return null
    for (i in 0 until stepsArr.length()) {
      val s = stepsArr.optJSONObject(i) ?: continue
      val pluginId = s.optString("pluginId").trim()
      val actionId = s.optString("actionId").trim()
      if (pluginId.isEmpty()) {
        return "AI proposal omitted required 'pluginId' at step ${i + 1}."
      }
      val cap = getCapability(pluginId)
        ?: return "AI proposal referenced unknown plugin '$pluginId', which is not in the App Plugin registry."
      if (actionId.isEmpty() || resolveAction(cap.definition.id, actionId) == null) {
        return "AI proposal referenced unsupported action '$actionId' on '${cap.definition.name}'."
      }
      val params = s.optJSONObject("params")
      if (params != null) {
        val ks = params.keys()
        while (ks.hasNext()) {
          val k = ks.next()
          if (SecretSanitizer.isSensitiveKey(k)) {
            return "Blocked AI proposal containing sensitive credential key '$k'."
          }
        }
      }
    }
    return null
  }

  private fun buildStepsFromValidatedModelJson(
    obj: JSONObject,
    goal: String,
    collectedInputs: Map<String, String>,
    overrideEndpoints: Map<String, String>,
  ): List<PlannedActionStep> {
    val arr = obj.optJSONArray("steps") ?: return emptyList()
    return buildList {
      for (i in 0 until arr.length()) {
        val s = arr.optJSONObject(i) ?: continue
        val pluginId = s.optString("pluginId").trim()
        val actionId = s.optString("actionId").trim()
        val cap = getCapability(pluginId) ?: continue
        val action = resolveAction(pluginId, actionId) ?: continue
        val params = mutableMapOf<String, String>()
        val pObj = s.optJSONObject("params")
        if (pObj != null) {
          val ks = pObj.keys()
          while (ks.hasNext()) {
            val k = ks.next()
            if (!SecretSanitizer.isSensitiveKey(k)) {
              params[k] = pObj.optString(k)
            }
          }
        }
        collectedInputs.forEach { (k, v) -> if (!SecretSanitizer.isSensitiveKey(k)) params[k] = v }
        overrideEndpoints[pluginId]?.takeIf { it.isNotBlank() }?.let { params["operation"] = it }
        add(
          PlannedActionStep(
            plugin = cap.definition,
            action = action,
            defaultParams = params,
            reason = s.optString("reason").ifBlank { "${cap.definition.name}: ${action.actionName}" },
          )
        )
      }
    }
  }

  private fun planStepsDeterministically(
    goal: String,
    detectedPlugins: List<IntegrationDefinition>,
    collectedInputs: Map<String, String>,
    overrideEndpoints: Map<String, String>,
  ): List<PlannedActionStep> {
    val lower = goal.lowercase(Locale.US)
    val steps = mutableListOf<PlannedActionStep>()
    val extracted = extractInputsFromGoal(goal, collectedInputs)

    for ((idx, plugin) in detectedPlugins.withIndex()) {
      val cap = getCapability(plugin.id) ?: continue
      val selectedAction = chooseActionForPlugin(cap, lower, position = idx, total = detectedPlugins.size)
      val params = mutableMapOf<String, String>()
      extracted.forEach { (k, v) -> params[k] = v }
      overrideEndpoints[plugin.id]?.takeIf { it.isNotBlank() }?.let { params["operation"] = it }
      steps +=
        PlannedActionStep(
          plugin = plugin,
          action = selectedAction,
          defaultParams = params,
          reason = "${plugin.name} — ${selectedAction.actionName}",
        )
    }

    // Reorder classic read -> save pipelines so source reads run before destination writes
    val hasRead = steps.any { it.action.isReadOnly }
    val hasWrite = steps.any { !it.action.isReadOnly }
    if (hasRead && hasWrite) {
      return steps.sortedBy { if (it.action.isReadOnly) 0 else 1 }
    }
    return steps
  }

  private fun chooseActionForPlugin(
    cap: RegisteredPluginCapability,
    lowerGoal: String,
    position: Int,
    total: Int,
  ): RegisteredPluginActionSpec {
    val id = cap.definition.id
    val actions = cap.actions
    val wantsRead =
      lowerGoal.contains("find") || lowerGoal.contains("invoice") || lowerGoal.contains("read") ||
        lowerGoal.contains("search") || lowerGoal.contains("attachment") || lowerGoal.contains("fetch") ||
        lowerGoal.contains("show") || lowerGoal.contains("list") || lowerGoal.contains("latest") ||
        lowerGoal.contains("recent") || lowerGoal.contains("summariz") || lowerGoal.contains("rewrite")
    return when (id) {
      "gmail" ->
        when {
          lowerGoal.contains("draft") ->
            actions.firstOrNull { it.actionName.contains("Draft", true) } ?: actions.first()
          wantsRead || (total > 1 && position == 0) ->
            actions.firstOrNull { it.actionName.contains("Read", true) } ?: actions.first()
          else -> actions.firstOrNull { it.actionName.contains("Send", true) } ?: actions.first()
        }
      "google_workspace" ->
        when {
          lowerGoal.contains("save") || lowerGoal.contains("attachment") || lowerGoal.contains("folder") || lowerGoal.contains("drive") ->
            actions.firstOrNull { it.actionName.contains("Folder", true) } ?: actions.first()
          wantsRead && !lowerGoal.contains("append") ->
            actions.firstOrNull { it.actionName.contains("Read", true) } ?: actions.first()
          else -> actions.firstOrNull { it.actionName.contains("Append", true) } ?: actions.first()
        }
      "slack" ->
        when {
          wantsRead && !lowerGoal.contains("send") && !lowerGoal.contains("post") ->
            actions.firstOrNull { it.actionName.contains("List", true) } ?: actions.first()
          lowerGoal.contains("update") -> actions.firstOrNull { it.actionName.contains("Update", true) } ?: actions.first()
          else -> actions.firstOrNull { it.actionName.contains("Send", true) } ?: actions.first()
        }
      "notion" ->
        when {
          lowerGoal.contains("query") || (wantsRead && !lowerGoal.contains("create") && !lowerGoal.contains("update")) ->
            actions.firstOrNull { it.actionName.contains("Query", true) } ?: actions.first()
          lowerGoal.contains("update") -> actions.firstOrNull { it.actionName.contains("Update", true) } ?: actions.first()
          else -> actions.firstOrNull { it.actionName.contains("Create", true) } ?: actions.first()
        }
      "github" ->
        when {
          lowerGoal.contains("comment") -> actions.firstOrNull { it.actionName.contains("Comment", true) } ?: actions.first()
          lowerGoal.contains("dispatch") -> actions.firstOrNull { it.actionName.contains("Dispatch", true) } ?: actions.first()
          else -> actions.firstOrNull { it.actionName.contains("Create", true) } ?: actions.first()
        }
      else -> {
        actions.firstOrNull { act ->
          val words = act.actionName.lowercase(Locale.US).split(" ").filter { it.length >= 4 }
          words.any { lowerGoal.contains(it) }
        } ?: actions.first()
      }
    }
  }

  fun evaluatePluginReadiness(
    definition: IntegrationDefinition,
    requiredScopes: List<String>,
    installedPluginIds: Set<String>,
    connectedAccounts: List<ConnectedAccount>,
    isOnline: Boolean = true,
    providerUnavailable: Boolean = false,
  ): PluginReadinessReport {
    val neededScopes = requiredScopes.ifEmpty { definition.requiredScopes }
    if (definition.id !in installedPluginIds) {
      return PluginReadinessReport(
        pluginId = definition.id,
        pluginName = definition.name,
        status = PluginReadinessStatus.NOT_INSTALLED,
        authType = definition.authType,
        requiredScopes = neededScopes,
        missingScopes = neededScopes,
        reason = "${definition.name} must be installed to execute its actions.",
        recommendedActionLabel = "Install",
      )
    }

    val account =
      connectedAccounts.firstOrNull { it.integrationId == definition.id }
        ?: return PluginReadinessReport(
          pluginId = definition.id,
          pluginName = definition.name,
          status = PluginReadinessStatus.INSTALLED_DISCONNECTED,
          authType = definition.authType,
          requiredScopes = neededScopes,
          missingScopes = neededScopes,
          reason = "${definition.name} is installed, but no account is connected yet.",
          recommendedActionLabel = "Connect Account",
        )

    val statusLower = account.status.lowercase(Locale.US)
    val needsSecret = definition.authType.lowercase(Locale.US) != "app_check"
    if (statusLower == "expired" || statusLower == "revoked" || statusLower == "disconnected" || (needsSecret && !account.hasLocalSecret)) {
      return PluginReadinessReport(
        pluginId = definition.id,
        pluginName = definition.name,
        status = PluginReadinessStatus.EXPIRED_OR_REVOKED,
        connectionId = account.connectionId,
        accountLabel = account.accountLabel,
        authType = account.authType,
        grantedScopes = account.scopes,
        requiredScopes = neededScopes,
        missingScopes = emptyList(),
        reason = "${definition.name} (${account.accountLabel}) connection expired or lost its Keystore credential.",
        recommendedActionLabel = "Reconnect",
      )
    }

    val missingScopes =
      neededScopes.filterNot { req ->
        account.scopes.any { granted -> granted.equals(req, ignoreCase = true) || granted == "*" }
      }
    if (missingScopes.isNotEmpty()) {
      return PluginReadinessReport(
        pluginId = definition.id,
        pluginName = definition.name,
        status = PluginReadinessStatus.MISSING_PERMISSION,
        connectionId = account.connectionId,
        accountLabel = account.accountLabel,
        authType = account.authType,
        grantedScopes = account.scopes,
        requiredScopes = neededScopes,
        missingScopes = missingScopes,
        reason = "${definition.name} needs permission for: ${missingScopes.joinToString(", ")}.",
        recommendedActionLabel = "Allow",
      )
    }

    if (providerUnavailable || (!isOnline && definition.authType != "app_check")) {
      return PluginReadinessReport(
        pluginId = definition.id,
        pluginName = definition.name,
        status = PluginReadinessStatus.PROVIDER_UNAVAILABLE,
        connectionId = account.connectionId,
        accountLabel = account.accountLabel,
        authType = account.authType,
        grantedScopes = account.scopes,
        requiredScopes = neededScopes,
        reason = "${definition.name} is temporarily unreachable while offline or during provider outage.",
        recommendedActionLabel = "Retry",
      )
    }

    return PluginReadinessReport(
      pluginId = definition.id,
      pluginName = definition.name,
      status = PluginReadinessStatus.READY,
      connectionId = account.connectionId,
      accountLabel = account.accountLabel,
      authType = account.authType,
      grantedScopes = account.scopes,
      requiredScopes = neededScopes,
      reason = "Connected as ${account.accountLabel}",
      recommendedActionLabel = "Ready",
    )
  }

  private fun extractInputsFromGoal(
    goal: String,
    existingCollected: Map<String, String>,
  ): Map<String, String> {
    val result = SecretSanitizer.stripSecretsFromStringMap(existingCollected).toMutableMap()
    val emailMatch = Regex("[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}").find(goal)
    if (emailMatch != null && result["to"].isNullOrBlank()) {
      result["to"] = emailMatch.value
    }
    val channelMatch = Regex("#[a-zA-Z0-9_-]{2,}").find(goal)
    if (channelMatch != null && result["channel"].isNullOrBlank()) {
      result["channel"] = channelMatch.value
    }
    val urlMatch = Regex("https://[A-Za-z0-9.\\-/:_?=&%]+").find(goal)
    if (urlMatch != null && result["url"].isNullOrBlank()) {
      result["url"] = urlMatch.value
    }
    val repoMatch = Regex("\\b([a-zA-Z0-9_.-]+/[a-zA-Z0-9_.-]+)\\b").find(goal)
    if (repoMatch != null && !repoMatch.value.startsWith("http") && result["repo"].isNullOrBlank()) {
      result["repo"] = repoMatch.value
    }
    val lower = goal.lowercase(Locale.US)
    if (lower.contains("invoice") && result["query"].isNullOrBlank()) {
      result["query"] = "invoice has:attachment"
      if (result["folderName"].isNullOrBlank()) result["folderName"] = "Invoices"
    }
    return result
  }

  private fun detectMissingInputs(
    steps: List<PlannedActionStep>,
    collected: Map<String, String>,
  ): List<PluginActionFieldSpec> {
    val missing = mutableListOf<PluginActionFieldSpec>()
    steps.forEachIndexed { idx, step ->
      val hasUpstreamStep = idx > 0
      step.action.inputSchema.filter { it.required }.forEach { field ->
        val hasValue = !collected[field.key].isNullOrBlank()
        // If body/message/text comes from upstream step, don't force clarification
        val suppliedByUpstream = hasUpstreamStep && field.key in setOf("body", "text", "message", "title")
        if (!hasValue && !suppliedByUpstream && missing.none { it.key == field.key }) {
          missing += field
        }
      }
    }
    return missing
  }

  fun buildValidatedProposal(
    goal: String,
    modelUsed: String,
    plannedSteps: List<PlannedActionStep>,
    connectedAccounts: List<ConnectedAccount>,
    inputs: Map<String, String>,
    existingWorkflow: WorkflowDocument? = null,
    overrideEndpointsByPlugin: Map<String, String> = emptyMap(),
  ): GeneratedWorkflowProposal {
    val cleanGoal = sanitizeUntrustedExternalText(goal)
    val sanitizedInputs = SecretSanitizer.stripSecretsFromStringMap(inputs)
    val existingNodes = existingWorkflow?.parsedNodes().orEmpty()
    val existingEdges = existingWorkflow?.parsedConnections().orEmpty()
    val nodes = existingNodes.toMutableList()
    val edges = existingEdges.toMutableList()

    val baseY = (existingNodes.maxOfOrNull { it.posY } ?: 40f) + if (existingNodes.isEmpty()) 40f else 180f
    var prevNodeId: String? = existingNodes.lastOrNull { !it.type.isAiResourceNode }?.id

    if (nodes.none { it.type.isTrigger }) {
      val trigId = "node_trigger_${UUID.randomUUID().toString().replace("-", "").take(6)}"
      nodes +=
        WorkflowNode(
          id = trigId,
          type = WorkflowNodeType.TRIGGER_MANUAL,
          label = "Manual Trigger",
          configSummary = "Triggered from AI Chat",
          endpointOrExpression = "",
          payloadTemplate = JSONObject(sanitizedInputs).toString(),
          posX = 80f,
          posY = baseY,
          configJson = JSONObject().put("samplePayload", JSONObject(sanitizedInputs).toString()).toString(),
        )
      prevNodeId = trigId
    }

    plannedSteps.forEachIndexed { idx, step ->
      val account = connectedAccounts.firstOrNull { it.integrationId == step.plugin.id }
      val credId = account?.connectionId ?: "conn_${step.plugin.id}"
      val nodeId = "node_${step.plugin.id}_${idx + 1}_${UUID.randomUUID().toString().replace("-", "").take(4)}"
      val endpoint =
        overrideEndpointsByPlugin[step.plugin.id]?.takeIf { it.isNotBlank() }
          ?: step.defaultParams["operation"]?.takeIf { it.isNotBlank() }
          ?: sanitizedInputs["url"]?.takeIf { it.isNotBlank() && step.plugin.id == "http_custom" }
          ?: step.action.endpointTemplate

      val payloadObj = JSONObject().apply {
        put("pluginId", step.plugin.id)
        put("actionId", step.action.actionId)
        put("actionName", step.action.actionName)
        if (idx > 0) {
          put("sourceData", "{{${'$'}input}}")
        }
        sanitizedInputs.forEach { (k, v) ->
          if (v.isNotBlank() && !SecretSanitizer.isSensitiveKey(k)) {
            put(k, v)
          }
        }
      }
      val bodyPayload = if (step.action.isReadOnly) "{}" else payloadObj.toString()
      val configObj =
        JSONObject().apply {
          put("providerKey", step.plugin.id)
          put("credentialId", credId)
          put("operation", endpoint)
          put("method", step.action.httpMethod)
          put("body", bodyPayload)
          put("actionId", step.action.actionId)
          put("actionName", step.action.actionName)
          put("isReadOnly", step.action.isReadOnly)
          put("requiresExplicitApproval", step.action.requiresExplicitApproval)
          put("summary", "${step.plugin.name} • ${step.action.actionName}")
        }

      val node =
        WorkflowNode(
          id = nodeId,
          type = WorkflowNodeType.ACTION_APP,
          label = "${step.plugin.name}: ${step.action.actionName}",
          integrationId = step.plugin.id,
          configSummary = "${step.plugin.name} • ${step.action.actionName}",
          endpointOrExpression = endpoint,
          payloadTemplate = bodyPayload,
          posX = 80f + (idx + 1) * 240f,
          posY = baseY,
          configJson = configObj.toString(),
        )
      nodes += node

      val sourceId = prevNodeId
      if (sourceId != null) {
        val edgeId = "edge_${UUID.randomUUID().toString().replace("-", "").take(8)}"
        edges +=
          WorkflowConnection(
            id = edgeId,
            sourceId = sourceId,
            targetId = nodeId,
            branchLabel = "main",
            sourcePortId = "main",
            targetPortId = "main",
            connectionType = WorkflowConnectionType.SEQUENTIAL.wireValue,
          )
      }
      prevNodeId = nodeId
    }

    val laidOut = WorkflowEngine.autoLayoutNodes(nodes, edges)
    val engineValidation = WorkflowEngine.validateWorkflow(laidOut, edges, strictRequiredFields = false)
    val graphIssues = WorkflowGraphValidator.validateGraph(laidOut, edges)
    val extraRegistryIssues = validateActionNodesAgainstRegistry(laidOut)
    val combinedIssues = (engineValidation.issues + graphIssues + extraRegistryIssues).distinctBy { "${it.nodeId}:${it.message}" }

    val shortTitle =
      existingWorkflow?.name?.takeIf { it.isNotBlank() }
        ?: plannedSteps.joinToString(" -> ") { "${it.plugin.name} (${it.action.actionName})" }.take(64)

    return GeneratedWorkflowProposal(
      title = shortTitle.ifBlank { "Plugin Automation" },
      description = cleanGoal.take(240),
      requestedPrompt = cleanGoal,
      modelUsed = modelUsed.ifBlank { "LWflow Orchestrator" },
      requiredAppIds = plannedSteps.map { it.plugin.id }.distinct(),
      nodes = laidOut,
      connections = edges,
      validation = WorkflowValidationResult(combinedIssues),
      testPlan =
        plannedSteps.mapIndexed { i, step ->
          "Step ${i + 1}: Execute ${step.plugin.name} — ${step.action.actionName}"
        },
      isAiGenerated = modelUsed.isNotBlank(),
      sourceNote = "Validated against App Plugin Registry & Workflow Graph Validator",
    )
  }

  fun validateActionNodesAgainstRegistry(nodes: List<WorkflowNode>): List<WorkflowValidationIssue> {
    val issues = mutableListOf<WorkflowValidationIssue>()
    for (node in nodes) {
      if (node.type == WorkflowNodeType.ACTION_APP) {
        val cfg = node.parsedConfigObject()
        val pluginId = cfg.optString("providerKey").ifBlank { node.integrationId }.trim()
        val cap = getCapability(pluginId)
        if (cap == null) {
          issues += WorkflowValidationIssue(node.id, "Plugin '$pluginId' is not registered in the App Plugin catalog.", isBlocking = true)
          continue
        }
        val actionId = cfg.optString("actionId").trim()
        if (actionId.isNotBlank() && resolveAction(pluginId, actionId) == null) {
          issues += WorkflowValidationIssue(node.id, "Action '$actionId' is not registered on '${cap.definition.name}'.", isBlocking = true)
        }
      }
    }
    return issues
  }

  fun initialStepsFromProposal(proposal: GeneratedWorkflowProposal, taskId: String): List<OrchestrationStepProgress> {
    var idx = 0
    return proposal.nodes
      .filter { it.type == WorkflowNodeType.ACTION_APP }
      .map { node ->
        idx += 1
        val cfg = node.parsedConfigObject()
        val pluginId = cfg.optString("providerKey").ifBlank { node.integrationId }
        val actionId = cfg.optString("actionId")
        val resolvedAction = resolveAction(pluginId, actionId)
        val cap = getCapability(pluginId)
        val isReadOnly =
          if (cfg.has("isReadOnly")) cfg.optBoolean("isReadOnly", false)
          else resolvedAction?.isReadOnly ?: false
        val requiresApproval =
          if (cfg.has("requiresExplicitApproval")) cfg.optBoolean("requiresExplicitApproval", !isReadOnly)
          else resolvedAction?.requiresExplicitApproval ?: !isReadOnly
        OrchestrationStepProgress(
          nodeId = node.id,
          label = node.label,
          pluginId = pluginId,
          pluginName = cap?.definition?.name ?: pluginId,
          actionId = resolvedAction?.actionId ?: actionId,
          actionName = resolvedAction?.actionName ?: cfg.optString("actionName").ifBlank { node.label },
          isReadOnly = isReadOnly,
          requiresApproval = requiresApproval,
          state = OrchestrationStepState.PENDING,
          idempotencyKey = "idem_${taskId}_${node.id}_$idx",
        )
      }
  }

  fun cardTypeForStatus(status: ChatTaskLifecycleStatus): ChatCardType =
    when (status) {
      ChatTaskLifecycleStatus.NEEDS_INSTALL -> ChatCardType.PLUGIN_REQUIRED
      ChatTaskLifecycleStatus.NEEDS_CONNECT -> ChatCardType.CONNECT_ACCOUNT
      ChatTaskLifecycleStatus.NEEDS_PERMISSION -> ChatCardType.PERMISSION_REQUIRED
      ChatTaskLifecycleStatus.NEEDS_INPUT -> ChatCardType.CLARIFICATION_NEEDED
      ChatTaskLifecycleStatus.AWAITING_PROPOSAL_APPROVAL,
      ChatTaskLifecycleStatus.READY_TO_RUN -> ChatCardType.WORKFLOW_PROPOSAL
      ChatTaskLifecycleStatus.AWAITING_EXECUTION_APPROVAL -> ChatCardType.APPROVAL_GATE
      ChatTaskLifecycleStatus.RUNNING -> ChatCardType.EXECUTION_PROGRESS
      ChatTaskLifecycleStatus.PARTIAL_SUCCESS,
      ChatTaskLifecycleStatus.SUCCEEDED,
      ChatTaskLifecycleStatus.FAILED,
      ChatTaskLifecycleStatus.REJECTED,
      ChatTaskLifecycleStatus.CANCELLED -> ChatCardType.EXECUTION_RESULT
      ChatTaskLifecycleStatus.UNSUPPORTED -> ChatCardType.CAPABILITY_ERROR
    }

  fun buildCapabilityCatalogForAiPrompt(maxPlugins: Int = 30): String =
    capabilities.take(maxPlugins).joinToString("\n") { cap ->
      val actionDesc = cap.actions.joinToString(", ") { "${it.actionId}:${it.actionName}(${if (it.isReadOnly) "read" else "write"})" }
      "- ${cap.definition.id} (${cap.definition.name}): [$actionDesc]"
    }
}
