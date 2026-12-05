Warning: truncated output (original token count: 17863)
Total output lines: 1827

package com.example.domain.engine

import com.example.domain.model.HttpMethodType
import com.example.domain.model.NodeCatalogItem
import com.example.domain.model.NodeCategoryCatalog
import com.example.domain.model.NodeConfigValidationError
import com.example.domain.model.NodeImplementationStatus
import com.example.domain.model.NodeLegacyTarget
import com.example.domain.model.NodeParameterSpec
import com.example.domain.model.NodeParameterType
import com.example.domain.model.NodeRuntimeSettingsValues
import com.example.domain.model.NodeSchemaDefinition
import com.example.domain.model.NodeSelectOption
import com.example.domain.model.NodeSettingsCapabilities
import com.example.domain.model.NodeValidationRule
import com.example.domain.model.NodeVisibilityCondition
import com.example.domain.model.ResolvedNodeConfigSnapshot
import com.example.domain.model.SecretSanitizer
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import org.json.JSONArray
import org.json.JSONObject

/**
 * Central Universal n8n-style Configuration Engine for all 21 WorkflowNodeTypes
 * and all 40 NodeCategoryCatalog entries.
 *
 * Maintains bidirectional compatibility with both:
 *  - Legacy top-level WorkflowNode fields (`endpointOrExpression`, `configSummary`,
 *    `payloadTemplate`, `integrationId`)
 *  - Backend-compatible `WorkflowNode.configJson` (`config` keys in lwflow-backend)
 */
object NodeConfigurationEngine {

  private fun methodOptions(): List<NodeSelectOption> =
    HttpMethodType.entries.map { NodeSelectOption(it.wireValue, it.wireValue) }

  private val timezoneOptions =
    listOf(
      NodeSelectOption("UTC", "UTC"),
      NodeSelectOption("America/New_York", "America/New_York"),
      NodeSelectOption("America/Los_Angeles", "America/Los_Angeles"),
      NodeSelectOption("Europe/London", "Europe/London"),
      NodeSelectOption("Asia/Kolkata", "Asia/Kolkata"),
      NodeSelectOption("Asia/Tokyo", "Asia/Tokyo"),
    )

  private fun commonInputMappingParam(): NodeParameterSpec =
    NodeParameterSpec(
      key = "inputMapping",
      label = "Input Mapping",
      type = NodeParameterType.TEXT,
      required = false,
      placeholder = "{{ \$json.payload }}",
      helperText = "Optional expression selecting the upstream object passed into this step.",
      supportsExpressions = true,
      isAdvanced = true,
      testTagOverride = "inspector_input_mapping_input",
    )

  private fun commonNotesParam(): NodeParameterSpec =
    NodeParameterSpec(
      key = "notes",
      label = "Node Notes (optional)",
      type = NodeParameterType.MULTILINE,
      required = false,
      placeholder = "Document what this node configures or validates...",
      isAdvanced = true,
      testTagOverride = "inspector_notes_input",
    )

  private val schemasByType: Map<WorkflowNodeType, NodeSchemaDefinition> =
    listOf(
      // 1. TRIGGER_MANUAL
      NodeSchemaDefinition(
        schemaId = "schema_trigger_manual_v1",
        nodeType = WorkflowNodeType.TRIGGER_MANUAL,
        displayName = "Manual Trigger",
        subtitle = "Starts execution on operator demand or test trigger.",
        defaultTimeoutMs = 5000,
        parameters =
          listOf(
            NodeParameterSpec(
              key = "samplePayload",
              label = "Default Trigger Payload (JSON)",
              type = NodeParameterType.JSON,
              required = false,
              defaultValue = "{}",
              placeholder = "{\"source\":\"manual\",\"env\":\"sandbox\"}",
              helperText = "Initial JSON passed to downstream steps when triggered manually.",
              validationRule = NodeValidationRule.VALID_JSON,
              legacyTarget = NodeLegacyTarget.PAYLOAD_TEMPLATE,
              aiAssistField = "payload",
            ),
            commonInputMappingParam(),
            commonNotesParam(),
          ),
        settingsCapabilities =
          NodeSettingsCapabilities(
            supportsAlwaysOutputData = true,
            supportsExecuteOnce = false,
            supportsRetryOnFail = false,
            supportsErrorBehavior = false,
            supportsTimeout = false,
            supportsNotes = true,
          ),
      ),

      // 2. TRIGGER_WEBHOOK
      NodeSchemaDefinition(
        schemaId = "schema_trigger_webhook_v1",
        nodeType = WorkflowNodeType.TRIGGER_WEBHOOK,
        displayName = "Webhook Trigger",
        subtitle = "Receives inbound JSON requests at a workspace webhook path.",
        defaultTimeoutMs = 5000,
        parameters =
          listOf(
            NodeParameterSpec(
              key = "httpMethod",
              label = "HTTP Method",
              type = NodeParameterType.SELECT,
              required = true,
              defaultValue = "POST",
              options =
                listOf(
                  NodeSelectOption("POST", "POST"),
                  NodeSelectOption("GET", "GET"),
                  NodeSelectOption("PUT", "PUT"),
                ),
              legacyTarget = NodeLegacyTarget.CONFIG_SUMMARY,
            ),
            NodeParameterSpec(
              key = "webhookPath",
              label = "Webhook Path",
              type = NodeParameterType.TEXT,
              required = true,
              defaultValue = "/hooks/incoming",
              placeholder = "/hooks/orders",
              helperText = "Relative path starting with '/' for incoming webhook deliveries.",
              validationRule = NodeValidationRule.WEBHOOK_PATH,
              legacyTarget = NodeLegacyTarget.ENDPOINT_OR_EXPRESSION,
              aiAssistField = "endpoint",
              testTagOverride = "inspector_endpoint_input",
            ),
            NodeParameterSpec(
              key = "authentication",
              label = "Authentication",
              type = NodeParameterType.SELECT,
              required = false,
              defaultValue = "none",
              options =
                listOf(
                  NodeSelectOption("none", "None"),
                  NodeSelectOption("header_auth", "Header Auth"),
                  NodeSelectOption("hmac_signature", "HMAC Signature"),
                ),
            ),
            NodeParameterSpec(
              key = "credentialId",
              label = "Webhook Verification Credential",
              type = NodeParameterType.CREDENTIAL,
              required = true,
              visibleWhen =
                NodeVisibilityCondition(
                  dependsOnKey = "authentication",
                  equalsValues = setOf("header_auth", "hmac_signature"),
                ),
            ),
            NodeParameterSpec(
              key = "headerName",
              label = "Auth Header Name",
              type = NodeParameterType.TEXT,
              required = true,
              defaultValue = "X-Webhook-Secret",
              visibleWhen =
                NodeVisibilityCondition(
                  dependsOnKey = "authentication",
                  equalsValues = setOf("header_auth"),
                ),
            ),
            NodeParameterSpec(
              key = "respondMode",
              label = "Respond Mode",
              type = NodeParameterType.SELECT,
              defaultValue = "immediately",
              options =
                listOf(
                  NodeSelectOption("immediately", "Immediately (202 Accepted)"),
                  NodeSelectOption("last_node", "When Last Node Finishes"),
                ),
              isAdvanced = true,
            ),
            NodeParameterSpec(
              key = "samplePayload",
              label = "Sample Webhook Body (JSON)",
              type = NodeParameterType.JSON,
              defaultValue = "{}",
              validationRule = NodeValidationRule.VALID_JSON,
              legacyTarget = NodeLegacyTarget.PAYLOAD_TEMPLATE,
              aiAssistField = "payload",
              isAdvanced = true,
            ),
            commonNotesParam(),
          ),
        settingsCapabilities =
          NodeSettingsCapabilities(
            supportsAlwaysOutputData = true,
            supportsExecuteOnce = false,
            supportsRetryOnFail = false,
            supportsErrorBehavior = true,
            supportsTimeout = false,
            supportsNotes = true,
          ),
      ),

      // 3. TRIGGER_SCHEDULE
      NodeSchemaDefinition(
        schemaId = "schema_trigger_schedule_v1",
        nodeType = WorkflowNodeType.TRIGGER_SCHEDULE,
        displayName = "Schedule / Cron",
        subtitle = "Runs workflow automatically on a 5-field cron schedule.",
        defaultTimeoutMs = 5000,
        parameters =
          listOf(
            NodeParameterSpec(
              key = "cronExpression",
              label = "Cron Expression",
              type = NodeParameterType.TEXT,
              required = true,
              defaultValue = "0 9 * * *",
              placeholder = "0 9 * * *",
              helperText = "Standard 5-field cron: minute hour day-of-month month day-of-week.",
              validationRule = NodeValidationRule.CRON_5_FIELD,
              legacyTarget = NodeLegacyTarget.ENDPOINT_OR_EXPRESSION,
              aiAssistField = "endpoint",
              testTagOverride = "inspector_endpoint_input",
            ),
            NodeParameterSpec(
              key = "timezone",
              label = "Timezone",
              type = NodeParameterType.SELECT,
              required = true,
              defaultValue = "UTC",
              options = timezoneOptions,
            ),
            NodeParameterSpec(
              key = "summary",
              label = "Schedule Description",
              type = NodeParameterType.TEXT,
              required = false,
              placeholder = "Daily morning sync",
              legacyTarget = NodeLegacyTarget.CONFIG_SUMMARY,
              isAdvanced = true,
            ),
            NodeParameterSpec(
              key = "samplePayload",
              label = "Tick Payload (JSON)",
              type = NodeParameterType.JSON,
              defaultValue = "{}",
              validationRule = NodeValidationRule.VALID_JSON,
              legacyTarget = NodeLegacyTarget.PAYLOAD_TEMPLATE,
              isAdvanced = true,
            ),
            commonNotesParam(),
          ),
        settingsCapabilities =
          NodeSettingsCapabilities(
            supportsAlwaysOutputData = true,
            supportsExecuteOnce = false,
            supportsRetryOnFail = false,
            supportsErrorBehavior = false,
            supportsTimeout = false,
            supportsNotes = true,
          ),
      ),

      // 4. TRIGGER_APP_EVENT
      NodeSchemaDefinition(
        schemaId = "schema_trigger_app_event_v1",
        nodeType = WorkflowNodeType.TRIGGER_APP_EVENT,
        displayName = "App Event Trigger",
        subtitle = "Starts when a connected app emits a subscribed event.",
        requiresCredential = true,
        defaultTimeoutMs = 10000,
        parameters =
          listOf(
            NodeParameterSpec(
              key = "providerKey",
              label = "App Provider ID",
              type = NodeParameterType.TEXT,
              required = true,
              placeholder = "github, gmail, slack, stripe",
              validationRule = NodeValidationRule.NON_EMPTY,
              legacyTarget = NodeLegacyTarget.INTEGRATION_ID,
            ),
            NodeParameterSpec(
              key = "credentialId",
              label = "Connected Account",
              type = NodeParameterType.CREDENTIAL,
              required = true,
              helperText = "Select a verified workspace credential stored in Android Keystore.",
            ),
            NodeParameterSpec(
              key = "eventType",
              label = "Event Name",
              type = NodeParameterType.TEXT,
              required = true,
              placeholder = "pull_request.opened or new_message",
              validationRule = NodeValidationRule.NON_EMPTY,
              legacyTarget = NodeLegacyTarget.ENDPOINT_OR_EXPRESSION,
              aiAssistField = "endpoint",
              testTagOverride = "inspector_endpoint_input",
            ),
            NodeParameterSpec(
              key = "summary",
              label = "Event Filter Summary",
              type = NodeParameterType.TEXT,
              legacyTarget = NodeLegacyTarget.CONFIG_SUMMARY,
              isAdvanced = true,
            ),
            NodeParameterSpec(
              key = "samplePayload",
              label = "Sample Event JSON",
              type = NodeParameterType.JSON,
              defaultValue = "{}",
              validationRule = NodeValidationRule.VALID_JSON,
              legacyTarget = NodeLegacyTarget.PAYLOAD_TEMPLATE,
              isAdvanced = true,
            ),
            commonNotesParam(),
          ),
      ),

      // 5. TRIGGER_POLLING
      NodeSchemaDefinition(
        schemaId = "schema_trigger_polling_v1",
        nodeType = WorkflowNodeType.TRIGGER_POLLING,
        displayName = "Polling Trigger",
        subtitle = "Periodically polls an HTTPS endpoint for newly created items.",
        defaultTimeoutMs = 15000,
        defaultMaxRetries = 1,
        parameters =
          listOf(
            NodeParameterSpec(
              key = "pollUrl",
              label = "Polling HTTPS URL",
              type = NodeParameterType.TEXT,
              required = true,
              defaultValue = "https://httpbin.org/json",
              placeholder = "https://api.example.com/events?since={{ \$json.cursor }}",
              supportsExpressions = true,
              validationRule = NodeValidationRule.HTTPS_OR_LOCAL_URL,
              legacyTarget = NodeLegacyTarget.ENDPOINT_OR_EXPRESSION,
              aiAssistField = "endpoint",
              testTagOverride = "inspector_endpoint_input",
            ),
            NodeParameterSpec(
              key = "intervalSeconds",
              label = "Poll Interval (seconds)",
              type = NodeParameterType.NUMBER,
              required = true,
              defaultValue = "300",
              validationRule = NodeValidationRule.POSITIVE_INT,
            ),
            NodeParameterSpec(
              key = "credentialId",
              label = "Credential (optional)",
              type = NodeParameterType.CREDENTIAL,
              required = false,
            ),
            NodeParameterSpec(
              key = "cursorField",
              label = "Deduplication Cursor Key",
              type = NodeParameterType.TEXT,
              defaultValue = "id",
              isAdvanced = true,
            ),
            NodeParameterSpec(
              key = "headers",
              label = "Headers JSON",
              type = NodeParameterType.JSON,
              defaultValue = "{}",
              validationRule = NodeValidationRule.VALID_JSON,
              isAdvanced = true,
            ),
            NodeParameterSpec(
              key = "samplePayload",
              label = "Fallback Sample JSON",
              type = NodeParameterType.JSON,
              defaultValue = "{}",
              validationRule = NodeValidationRule.VALID_JSON,
              legacyTarget = NodeLegacyTarget.PAYLOAD_TEMPLATE,
              isAdvanced = true,
            ),
            commonNotesParam(),
          ),
      ),

      // 6. ACTION_HTTP
      NodeSchemaDefinition(
        schemaId = "schema_action_http_v1",
        nodeType = WorkflowNodeType.ACTION_HTTP,
        displayName = "HTTP Request",
        subtitle = "Executes an HTTPS call with expression bindings and Keystore auth.",
        defaultTimeoutMs = 25000,
        defaultMaxRetries = 2,
        parameters =
          listOf(
            NodeParameterSpec(
              key = "method",
              label = "Method",
              type = NodeParameterType.SELECT,
              required = true,
              defaultValue = "GET",
   …9863 tokens truncated… = linkedMapOf<String, String>()

    for (param in schema.parameters) {
      val fromConfig =
        when {
          cfg == null || !cfg.has(param.key) -> null
          param.type == NodeParameterType.JSON -> {
            when (val raw = cfg.opt(param.key)) {
              is JSONObject -> raw.toString(2)
              is JSONArray -> raw.toString(2)
              else -> raw?.toString()?.takeIf { it != "null" }
            }
          }
          param.type == NodeParameterType.BOOLEAN -> cfg.opt(param.key)?.toString()
          else -> cfg.optString(param.key).takeIf { it.isNotBlank() || cfg.opt(param.key) == "" }
        }

      val fromLegacy =
        when (param.legacyTarget) {
          NodeLegacyTarget.ENDPOINT_OR_EXPRESSION -> node.endpointOrExpression
          NodeLegacyTarget.CONFIG_SUMMARY -> node.configSummary
          NodeLegacyTarget.PAYLOAD_TEMPLATE -> node.payloadTemplate
          NodeLegacyTarget.INTEGRATION_ID -> node.integrationId
          NodeLegacyTarget.NONE -> ""
        }

      var resolved =
        when {
          !fromConfig.isNullOrBlank() -> fromConfig
          fromLegacy.isNotBlank() && param.legacyTarget != NodeLegacyTarget.NONE -> fromLegacy
          else -> param.defaultValue
        }

      // Normalize legacy summaries like "POST ..." into clean select values
      if (node.type == WorkflowNodeType.ACTION_HTTP && param.key == "method") {
        val candidate = (fromConfig ?: fromLegacy).trim().uppercase()
        resolved =
          HttpMethodType.entries.firstOrNull { candidate.startsWith(it.wireValue) }?.wireValue
            ?: if (node.payloadTemplate.trim().let { it.isNotEmpty() && it != "{}" }) "POST" else param.defaultValue
      }
      if (node.type == WorkflowNodeType.ACTION_HTTP && param.key == "authentication") {
        val credId = cfg?.optString("credentialId").orEmpty().ifBlank { node.integrationId }
        resolved = fromConfig?.takeIf { it.isNotBlank() } ?: if (credId.isNotBlank()) "predefined_credential" else "none"
      }
      if (node.type == WorkflowNodeType.ERROR_HANDLER && param.key == "handlerMode") {
        val raw = (fromConfig ?: fromLegacy).lowercase()
        resolved = if (raw.contains("approval")) "approval_gate" else if (raw == "catch_and_recover") "catch_and_recover" else param.defaultValue
      }
      if (node.type == WorkflowNodeType.TRIGGER_WEBHOOK && param.key == "httpMethod") {
        val raw = (fromConfig ?: fromLegacy).trim().uppercase()
        resolved = listOf("POST", "GET", "PUT").firstOrNull { raw.startsWith(it) } ?: "POST"
      }
      if (node.type == WorkflowNodeType.LOGIC_MERGE && param.key == "mergeMode") {
        val raw = (fromConfig ?: fromLegacy).lowercase()
        resolved = listOf("append", "combine_by_key", "keep_primary").firstOrNull { it == raw } ?: "append"
      }

      values[param.key] = resolved
    }

    val retryFlag = cfg?.optBoolean("retryOnFail", node.retryCount > 0) ?: (node.retryCount > 0)
    val errBeh =
      cfg?.optString("errorBehavior").orEmpty().ifBlank {
        if (node.continueOnError) "continue" else "fail"
      }

    val settings =
      NodeRuntimeSettingsValues(
        alwaysOutputData = cfg?.optBoolean("alwaysOutputData", false) ?: false,
        executeOnce = cfg?.optBoolean("executeOnce", false) ?: false,
        retryOnFail = retryFlag,
        retryCount = node.retryCount.coerceIn(0, 5),
        retryBackoffMs = (cfg?.optInt("retryBackoffMs", 500) ?: 500).coerceIn(0, 60000),
        errorBehavior = errBeh,
        timeoutMs = node.timeoutMs.coerceIn(1000, 120000),
        enabled = node.enabled,
        notes = cfg?.optString("notes").orEmpty(),
        displayNoteInFlow = cfg?.optBoolean("displayNoteInFlow", false) ?: false,
      )

    return ResolvedNodeConfigSnapshot(
      schema = schema,
      catalogItem = catalogItem,
      effectiveStatus = effectiveStatus,
      values = values,
      settings = settings,
    )
  }

  fun visibleParameters(schema: NodeSchemaDefinition, values: Map<String, String>): List<NodeParameterSpec> =
    schema.parameters.filter { param -> param.visibleWhen?.isVisible(values) != false }

  fun basicParameters(schema: NodeSchemaDefinition, values: Map<String, String>): List<NodeParameterSpec> =
    visibleParameters(schema, values).filterNot { it.isAdvanced }

  fun advancedParameters(schema: NodeSchemaDefinition, values: Map<String, String>): List<NodeParameterSpec> =
    visibleParameters(schema, values).filter { it.isAdvanced }

  fun applyToNode(
    baseNode: WorkflowNode,
    values: Map<String, String>,
    settings: NodeRuntimeSettingsValues,
    labelOverride: String? = null,
    preserveExistingConfigKeys: Boolean = true,
  ): WorkflowNode {
    val schema = schemaFor(baseNode.type)
    val cfgObj =
      if (preserveExistingConfigKeys) SecretSanitizer.stripSecretsFromJsonObject(baseNode.parsedConfigObject())
      else JSONObject()

    var nextEndpoint = baseNode.endpointOrExpression
    var nextConfigSummary = baseNode.configSummary
    var nextPayload = baseNode.payloadTemplate
    var nextIntegrationId = baseNode.integrationId

    for (param in schema.parameters) {
      if (param.type == NodeParameterType.AI_MODEL_BINDING || param.type == NodeParameterType.AI_AGENT_BINDING) continue
      val raw = values[param.key] ?: param.defaultValue
      val trimmed = raw.trim()

      // Store in configJson using structured JSON type where appropriate
      if (trimmed.isEmpty() && param.key != "samplePayload" && param.key != "body" && param.key != "mapping") {
        cfgObj.remove(param.key)
      } else {
        when (param.type) {
          NodeParameterType.BOOLEAN -> cfgObj.put(param.key, trimmed.equals("true", ignoreCase = true))
          NodeParameterType.NUMBER -> {
            trimmed.toLongOrNull()?.let { cfgObj.put(param.key, it) }
              ?: trimmed.toDoubleOrNull()?.let { cfgObj.put(param.key, it) }
              ?: cfgObj.put(param.key, trimmed)
          }
          NodeParameterType.JSON -> {
            if (trimmed.isEmpty()) {
              cfgObj.remove(param.key)
            } else {
              val parsedObj = runCatching { JSONObject(trimmed) }.getOrNull()
              val parsedArr = if (parsedObj == null) runCatching { JSONArray(trimmed) }.getOrNull() else null
              when {
                parsedObj != null -> cfgObj.put(param.key, SecretSanitizer.stripSecretsFromJsonObject(parsedObj))
                parsedArr != null -> cfgObj.put(param.key, parsedArr)
                else -> cfgObj.put(param.key, raw)
              }
            }
          }
          else -> {
            if (trimmed.isNotEmpty()) cfgObj.put(param.key, raw) else cfgObj.remove(param.key)
          }
        }
      }

      // Sync legacy top-level columns when visible (or always for primary targets)
      val isVisible = param.visibleWhen?.isVisible(values) != false
      when (param.legacyTarget) {
        NodeLegacyTarget.ENDPOINT_OR_EXPRESSION -> if (isVisible) nextEndpoint = trimmed
        NodeLegacyTarget.CONFIG_SUMMARY -> if (isVisible) nextConfigSummary = trimmed
        NodeLegacyTarget.PAYLOAD_TEMPLATE -> if (isVisible) nextPayload = raw.ifBlank { "{}" }
        NodeLegacyTarget.INTEGRATION_ID -> if (isVisible) nextIntegrationId = trimmed
        NodeLegacyTarget.NONE -> Unit
      }
    }

    // Write n8n runtime settings into configJson
    cfgObj.put("alwaysOutputData", settings.alwaysOutputData)
    cfgObj.put("executeOnce", settings.executeOnce)
    cfgObj.put("retryOnFail", settings.retryOnFail)
    cfgObj.put("retryBackoffMs", settings.retryBackoffMs.coerceIn(0, 60000))
    cfgObj.put("errorBehavior", settings.errorBehavior)
    cfgObj.put("displayNoteInFlow", settings.displayNoteInFlow)
    if (settings.notes.isNotBlank()) {
      cfgObj.put("notes", settings.notes.trim())
    } else {
      cfgObj.remove("notes")
    }

    val effectiveRetries = if (!settings.retryOnFail) 0 else settings.retryCount.coerceIn(0, 5)
    val sanitizedConfig = SecretSanitizer.stripSecretsFromJsonObject(cfgObj).toString()

    return baseNode.copy(
      label = labelOverride?.trim()?.ifBlank { schema.displayName } ?: baseNode.label,
      integrationId = nextIntegrationId,
      configSummary = nextConfigSummary,
      endpointOrExpression = nextEndpoint,
      payloadTemplate = nextPayload.ifBlank { "{}" },
      timeoutMs = settings.timeoutMs.coerceIn(1000, 120000),
      retryCount = effectiveRetries,
      continueOnError = settings.errorBehavior != "fail",
      enabled = settings.enabled,
      configJson = sanitizedConfig,
    )
  }

  fun validateParameter(
    spec: NodeParameterSpec,
    rawValue: String,
    allValues: Map<String, String>,
  ): NodeConfigValidationError? {
    if (spec.visibleWhen?.isVisible(allValues) == false) return null
    if (spec.type == NodeParameterType.AI_MODEL_BINDING || spec.type == NodeParameterType.AI_AGENT_BINDING) return null

    val trimmed = rawValue.trim()
    if (spec.required && trimmed.isEmpty()) {
      return NodeConfigValidationError(
        key = spec.key,
        label = spec.label,
        message = "${spec.label} is required.",
        isBlocking = true,
      )
    }
    if (trimmed.isEmpty()) return null

    // Allow expressions like {{ $json.url }} to defer literal URL/JSON syntax checks cleanly
    val hasExpr = trimmed.contains("{{") && trimmed.contains("}}")

    return when (spec.validationRule) {
      NodeValidationRule.NONE -> null
      NodeValidationRule.NON_EMPTY -> null
      NodeValidationRule.HTTPS_OR_LOCAL_URL -> {
        if (hasExpr) return null
        val lower = trimmed.lowercase()
        val ok =
          lower.startsWith("https://") ||
            lower.startsWith("http://localhost") ||
            lower.startsWith("http://127.0.0.1") ||
            lower.startsWith("http://10.0.2.2")
        if (!ok) {
          NodeConfigValidationError(
            key = spec.key,
            label = spec.label,
            message = "${spec.label} must use https:// (or localhost/10.0.2.2 for local dev).",
            isBlocking = true,
          )
        } else {
          null
        }
      }
      NodeValidationRule.CRON_5_FIELD -> {
        if (hasExpr) return null
        val parts = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (parts.size != 5) {
          NodeConfigValidationError(
            key = spec.key,
            label = spec.label,
            message = "Cron expression must have 5 space-separated fields (e.g. 0 9 * * *).",
            isBlocking = true,
          )
        } else {
          null
        }
      }
      NodeValidationRule.WEBHOOK_PATH -> {
        val lower = trimmed.lowercase()
        val ok =
          trimmed.startsWith("/") ||
            lower.startsWith("https://") ||
            lower.startsWith("http://localhost") ||
            lower.startsWith("http://127.0.0.1") ||
            lower.startsWith("http://10.0.2.2")
        if (!ok) {
          NodeConfigValidationError(
            key = spec.key,
            label = spec.label,
            message = "Webhook path must start with '/' or use https://.",
            isBlocking = true,
          )
        } else {
          null
        }
      }
      NodeValidationRule.POSITIVE_INT -> {
        val parsed = trimmed.toIntOrNull()
        if (parsed == null || parsed <= 0) {
          NodeConfigValidationError(
            key = spec.key,
            label = spec.label,
            message = "${spec.label} must be a positive integer (> 0).",
            isBlocking = true,
          )
        } else {
          null
        }
      }
      NodeValidationRule.NON_NEGATIVE_INT -> {
        val parsed = trimmed.toIntOrNull()
        if (parsed == null || parsed < 0) {
          NodeConfigValidationError(
            key = spec.key,
            label = spec.label,
            message = "${spec.label} must be 0 or a positive integer.",
            isBlocking = true,
          )
        } else {
          null
        }
      }
      NodeValidationRule.NUMBER_RANGE -> {
        val parsed = trimmed.toDoubleOrNull()
        val min = spec.minNumber ?: Double.NEGATIVE_INFINITY
        val max = spec.maxNumber ?: Double.POSITIVE_INFINITY
        if (parsed == null || parsed < min || parsed > max) {
          NodeConfigValidationError(
            key = spec.key,
            label = spec.label,
            message = "${spec.label} must be between ${min.toInt()} and ${max.toInt()}.",
            isBlocking = true,
          )
        } else {
          null
        }
      }
      NodeValidationRule.VALID_JSON -> {
        // Pure expression value or valid JSON object/array
        if (trimmed.startsWith("{{") && trimmed.endsWith("}}")) return null
        val valid =
          if (hasJsonRuntime) {
            runCatching {
              when {
                trimmed.startsWith("{") -> JSONObject(trimmed)
                trimmed.startsWith("[") -> JSONArray(trimmed)
                else -> error("Must be a JSON object {...} or array [...]")
              }
            }.isSuccess
          } else {
            (trimmed.startsWith("{") && trimmed.endsWith("}")) ||
              (trimmed.startsWith("[") && trimmed.endsWith("]"))
          }
        if (!valid) {
          NodeConfigValidationError(
            key = spec.key,
            label = spec.label,
            message = "${spec.label} must be valid JSON.",
            isBlocking = true,
          )
        } else {
          null
        }
      }
    }
  }

  fun validateNode(
    node: WorkflowNode,
    snapshot: ResolvedNodeConfigSnapshot = readSnapshot(node),
  ): List<NodeConfigValidationError> {
    val errors = mutableListOf<NodeConfigValidationError>()
    if (node.label.isBlank()) {
      errors += NodeConfigValidationError("label", "Node Name", "Node label cannot be blank.", isBlocking = true)
    }
    if (snapshot.effectiveStatus == NodeImplementationStatus.PLANNED) {
      errors +=
        NodeConfigValidationError(
          key = "_catalogStatus",
          label = snapshot.catalogItem?.name ?: node.label,
          message = "'${node.label}' is a Planned / Future integration and cannot execute live yet.",
          isBlocking = true,
        )
    }
    for (param in visibleParameters(snapshot.schema, snapshot.values)) {
      val v = snapshot.values[param.key].orEmpty()
      validateParameter(param, v, snapshot.values)?.let { errors += it }
    }
    if (node.type == WorkflowNodeType.SUB_WORKFLOW) {
      val targetWf = snapshot.values["targetWorkflowId"].orEmpty().trim()
      val currentWf = safeConfigObject(node)?.optString("ownerWorkflowId").orEmpty().trim()
      if (targetWf.isNotBlank() && currentWf.isNotBlank() && targetWf == currentWf) {
        errors +=
          NodeConfigValidationError(
            key = "targetWorkflowId",
            label = "Target Workflow",
            message = "Sub-Workflow cannot reference its own parent workflow.",
            isBlocking = true,
          )
      }
    }
    return errors
  }

  fun nodeWithCatalogDefaults(
    id: String,
    catalogItem: NodeCatalogItem,
    posX: Float = 80f,
    posY: Float = 80f,
  ): WorkflowNode {
    val cfg =
      JSONObject().apply {
        put("catalogId", catalogItem.id)
        put("catalogStatus", catalogItem.status.name.lowercase())
      }
    val base =
      WorkflowNode(
        id = id,
        type = catalogItem.nodeType,
        label = catalogItem.name,
        integrationId = catalogItem.integrationId,
        configSummary = catalogItem.defaultConfigSummary,
        endpointOrExpression = catalogItem.defaultEndpoint,
        payloadTemplate = catalogItem.defaultPayload.ifBlank { "{}" },
        posX = posX,
        posY = posY,
        configJson = cfg.toString(),
      )
    val snap = readSnapshot(base)
    return applyToNode(base, snap.values, snap.settings, labelOverride = base.label, preserveExistingConfigKeys = true)
  }
}
