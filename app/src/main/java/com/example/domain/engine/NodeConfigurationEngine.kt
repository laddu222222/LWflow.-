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
      sectionTitle = "Additional Options",
    )

  private fun commonNotesParam(): NodeParameterSpec =
    NodeParameterSpec(
      key = "notes",
      label = "Node Notes",
      type = NodeParameterType.MULTILINE,
      required = false,
      placeholder = "Document what this node configures or validates...",
      isAdvanced = true,
      testTagOverride = "inspector_notes_input",
      sectionTitle = "Additional Options",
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
        displayName = "Schedule Trigger",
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
              options = methodOptions(),
              legacyTarget = NodeLegacyTarget.CONFIG_SUMMARY,
            ),
            NodeParameterSpec(
              key = "url",
              label = "URL",
              type = NodeParameterType.TEXT,
              required = true,
              placeholder = "https://httpbin.org/post",
              helperText = "HTTPS URL or local dev endpoint. Supports {{ \$json.* }} bindings.",
              supportsExpressions = true,
              validationRule = NodeValidationRule.HTTPS_OR_LOCAL_URL,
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
                  NodeSelectOption("predefined_credential", "Predefined Credential"),
                ),
            ),
            NodeParameterSpec(
              key = "credentialId",
              label = "Credential for Auth",
              type = NodeParameterType.CREDENTIAL,
              required = true,
              legacyTarget = NodeLegacyTarget.INTEGRATION_ID,
              visibleWhen =
                NodeVisibilityCondition(
                  dependsOnKey = "authentication",
                  equalsValues = setOf("predefined_credential"),
                ),
            ),
            NodeParameterSpec(
              key = "body",
              label = "JSON Body",
              type = NodeParameterType.JSON,
              required = false,
              defaultValue = "{}",
              placeholder = "{\"event\":\"{{ \$json.status }}\"}",
              supportsExpressions = true,
              validationRule = NodeValidationRule.VALID_JSON,
              legacyTarget = NodeLegacyTarget.PAYLOAD_TEMPLATE,
              aiAssistField = "payload",
              visibleWhen =
                NodeVisibilityCondition(
                  dependsOnKey = "method",
                  equalsValues = setOf("POST", "PUT", "PATCH"),
                ),
            ),
            NodeParameterSpec(
              key = "headers",
              label = "Headers JSON",
              type = NodeParameterType.JSON,
              required = false,
              defaultValue = "{}",
              placeholder = "{\"X-Custom-Header\":\"value\"}",
              supportsExpressions = true,
              validationRule = NodeValidationRule.VALID_JSON,
              isAdvanced = true,
            ),
            NodeParameterSpec(
              key = "queryParams",
              label = "Query Parameters JSON",
              type = NodeParameterType.JSON,
              required = false,
              defaultValue = "{}",
              placeholder = "{\"limit\":\"20\"}",
              supportsExpressions = true,
              validationRule = NodeValidationRule.VALID_JSON,
              isAdvanced = true,
            ),
            commonInputMappingParam(),
            commonNotesParam(),
          ),
      ),

      // 7. ACTION_APP
      NodeSchemaDefinition(
        schemaId = "schema_action_app_v1",
        nodeType = WorkflowNodeType.ACTION_APP,
        displayName = "App Action",
        subtitle = "Dispatches an authenticated action for a connected workspace integration.",
        requiresCredential = true,
        defaultTimeoutMs = 25000,
        defaultMaxRetries = 1,
        parameters =
          listOf(
            NodeParameterSpec(
              key = "providerKey",
              label = "Integration ID",
              type = NodeParameterType.TEXT,
              required = true,
              placeholder = "slack, gmail, github, stripe, notion",
              validationRule = NodeValidationRule.NON_EMPTY,
              legacyTarget = NodeLegacyTarget.INTEGRATION_ID,
            ),
            NodeParameterSpec(
              key = "credentialId",
              label = "Credential Account",
              type = NodeParameterType.CREDENTIAL,
              required = true,
              helperText = "Uses encrypted secret stored in Android Keystore for this integration.",
            ),
            NodeParameterSpec(
              key = "operation",
              label = "Operation / Endpoint",
              type = NodeParameterType.TEXT,
              required = true,
              placeholder = "https://slack.com/api/chat.postMessage",
              helperText = "Target HTTPS endpoint or operation path for this connected app.",
              supportsExpressions = true,
              validationRule = NodeValidationRule.NON_EMPTY,
              legacyTarget = NodeLegacyTarget.ENDPOINT_OR_EXPRESSION,
              aiAssistField = "endpoint",
              testTagOverride = "inspector_endpoint_input",
            ),
            NodeParameterSpec(
              key = "body",
              label = "Action Parameters (JSON)",
              type = NodeParameterType.JSON,
              required = false,
              defaultValue = "{}",
              supportsExpressions = true,
              validationRule = NodeValidationRule.VALID_JSON,
              legacyTarget = NodeLegacyTarget.PAYLOAD_TEMPLATE,
              aiAssistField = "payload",
            ),
            NodeParameterSpec(
              key = "summary",
              label = "Action Summary",
              type = NodeParameterType.TEXT,
              legacyTarget = NodeLegacyTarget.CONFIG_SUMMARY,
              isAdvanced = true,
            ),
            NodeParameterSpec(
              key = "headers",
              label = "Custom Headers JSON",
              type = NodeParameterType.JSON,
              defaultValue = "{}",
              validationRule = NodeValidationRule.VALID_JSON,
              isAdvanced = true,
            ),
            commonInputMappingParam(),
            commonNotesParam(),
          ),
      ),

      // 8. LOGIC_IF
      NodeSchemaDefinition(
        schemaId = "schema_logic_if_v1",
        nodeType = WorkflowNodeType.LOGIC_IF,
        displayName = "IF Condition",
        subtitle = "Routes execution to 'true' or 'false' branch based on condition expression.",
        defaultTimeoutMs = 5000,
        parameters =
          listOf(
            NodeParameterSpec(
              key = "expression",
              label = "Condition Expression",
              type = NodeParameterType.TEXT,
              required = true,
              defaultValue = "{{ \$json.status }} == ok",
              placeholder = "{{ \$json.status }} == ok",
              helperText = "Supports ==, !=, >, >=, <, <=, contains, and {{ \$json.* }} tokens.",
              supportsExpressions = true,
              validationRule = NodeValidationRule.NON_EMPTY,
              legacyTarget = NodeLegacyTarget.ENDPOINT_OR_EXPRESSION,
              aiAssistField = "endpoint",
              testTagOverride = "inspector_endpoint_input",
            ),
            NodeParameterSpec(
              key = "summary",
              label = "Rule Description",
              type = NodeParameterType.TEXT,
              legacyTarget = NodeLegacyTarget.CONFIG_SUMMARY,
              isAdvanced = true,
            ),
            commonInputMappingParam(),
            commonNotesParam(),
          ),
        settingsCapabilities =
          NodeSettingsCapabilities(
            supportsAlwaysOutputData = true,
            supportsExecuteOnce = true,
            supportsRetryOnFail = false,
            supportsErrorBehavior = true,
            supportsTimeout = false,
            supportsNotes = true,
          ),
      ),

      // 9. LOGIC_SWITCH
      NodeSchemaDefinition(
        schemaId = "schema_logic_switch_v1",
        nodeType = WorkflowNodeType.LOGIC_SWITCH,
        displayName = "Switch",
        subtitle = "Routes items into case_0, case_1, ... or default branch.",
        defaultTimeoutMs = 5000,
        parameters =
          listOf(
            NodeParameterSpec(
              key = "field",
              label = "Value / Expression to Match",
              type = NodeParameterType.TEXT,
              required = true,
              defaultValue = "{{ \$json.priority }}",
              placeholder = "{{ \$json.priority }}",
              supportsExpressions = true,
              validationRule = NodeValidationRule.NON_EMPTY,
              legacyTarget = NodeLegacyTarget.ENDPOINT_OR_EXPRESSION,
              aiAssistField = "endpoint",
              testTagOverride = "inspector_endpoint_input",
            ),
            NodeParameterSpec(
              key = "cases",
              label = "Cases (JSON Array)",
              type = NodeParameterType.JSON,
              required = true,
              defaultValue = "[\"urgent\", \"normal\"]",
              placeholder = "[\"urgent\", \"normal\"]",
              helperText = "Ordered JSON array mapped to output branches case_0, case_1, ...",
              validationRule = NodeValidationRule.VALID_JSON,
              legacyTarget = NodeLegacyTarget.PAYLOAD_TEMPLATE,
              aiAssistField = "payload",
            ),
            NodeParameterSpec(
              key = "fallbackPort",
              label = "Fallback Handling",
              type = NodeParameterType.SELECT,
              defaultValue = "default",
              options =
                listOf(
                  NodeSelectOption("default", "Route to 'default' branch"),
                  NodeSelectOption("drop", "Drop unmatched item"),
                ),
            ),
            commonInputMappingParam(),
            commonNotesParam(),
          ),
        settingsCapabilities =
          NodeSettingsCapabilities(
            supportsAlwaysOutputData = true,
            supportsExecuteOnce = true,
            supportsRetryOnFail = false,
            supportsErrorBehavior = true,
            supportsTimeout = false,
            supportsNotes = true,
          ),
      ),

      // 10. LOGIC_MERGE
      NodeSchemaDefinition(
        schemaId = "schema_logic_merge_v1",
        nodeType = WorkflowNodeType.LOGIC_MERGE,
        displayName = "Merge",
        subtitle = "Combines upstream parallel or conditional branch payloads.",
        defaultTimeoutMs = 5000,
        parameters =
          listOf(
            NodeParameterSpec(
              key = "mergeMode",
              label = "Merge Mode",
              type = NodeParameterType.SELECT,
              required = true,
              defaultValue = "append",
              options =
                listOf(
                  NodeSelectOption("append", "Append all branch payloads"),
                  NodeSelectOption("combine_by_key", "Combine by matching field"),
                  NodeSelectOption("keep_primary", "Wait & Keep Primary"),
                ),
              legacyTarget = NodeLegacyTarget.CONFIG_SUMMARY,
            ),
            NodeParameterSpec(
              key = "joinField",
              label = "Join Field Key",
              type = NodeParameterType.TEXT,
              required = true,
              defaultValue = "id",
              placeholder = "userId",
              validationRule = NodeValidationRule.NON_EMPTY,
              legacyTarget = NodeLegacyTarget.ENDPOINT_OR_EXPRESSION,
              visibleWhen =
                NodeVisibilityCondition(
                  dependsOnKey = "mergeMode",
                  equalsValues = setOf("combine_by_key"),
                ),
            ),
            commonInputMappingParam(),
            commonNotesParam(),
          ),
        settingsCapabilities =
          NodeSettingsCapabilities(
            supportsAlwaysOutputData = true,
            supportsExecuteOnce = true,
            supportsRetryOnFail = false,
            supportsErrorBehavior = true,
            supportsTimeout = false,
            supportsNotes = true,
          ),
      ),

      // 11. LOGIC_LOOP
      NodeSchemaDefinition(
        schemaId = "schema_logic_loop_v1",
        nodeType = WorkflowNodeType.LOGIC_LOOP,
        displayName = "Loop",
        subtitle = "Iterates cleanly over array items with safety iteration limits.",
        defaultTimeoutMs = 10000,
        parameters =
          listOf(
            NodeParameterSpec(
              key = "itemsKey",
              label = "Items Array Key / Expression",
              type = NodeParameterType.TEXT,
              required = true,
              defaultValue = "items",
              placeholder = "items or {{ \$json.records }}",
              supportsExpressions = true,
              validationRule = NodeValidationRule.NON_EMPTY,
              legacyTarget = NodeLegacyTarget.ENDPOINT_OR_EXPRESSION,
              testTagOverride = "inspector_endpoint_input",
            ),
            NodeParameterSpec(
              key = "maxIterations",
              label = "Max Iterations",
              type = NodeParameterType.NUMBER,
              required = true,
              defaultValue = "50",
              validationRule = NodeValidationRule.NUMBER_RANGE,
              minNumber = 1.0,
              maxNumber = 500.0,
            ),
            NodeParameterSpec(
              key = "batchSize",
              label = "Batch Size",
              type = NodeParameterType.NUMBER,
              defaultValue = "1",
              validationRule = NodeValidationRule.POSITIVE_INT,
              isAdvanced = true,
            ),
            commonInputMappingParam(),
            commonNotesParam(),
          ),
        settingsCapabilities =
          NodeSettingsCapabilities(
            supportsAlwaysOutputData = true,
            supportsExecuteOnce = false,
            supportsRetryOnFail = false,
            supportsErrorBehavior = true,
            supportsTimeout = true,
            supportsNotes = true,
          ),
      ),

      // 12. LOGIC_WAIT
      NodeSchemaDefinition(
        schemaId = "schema_logic_wait_v1",
        nodeType = WorkflowNodeType.LOGIC_WAIT,
        displayName = "Wait",
        subtitle = "Pauses flow execution cleanly before continuing downstream.",
        defaultTimeoutMs = 30000,
        parameters =
          listOf(
            NodeParameterSpec(
              key = "resumeMode",
              label = "Resume After",
              type = NodeParameterType.SELECT,
              required = true,
              defaultValue = "delay_ms",
              options =
                listOf(
                  NodeSelectOption("delay_ms", "Fixed Duration (ms)"),
                  NodeSelectOption("condition", "Condition Becomes True"),
                ),
            ),
            NodeParameterSpec(
              key = "delayMs",
              label = "Wait Duration (ms)",
              type = NodeParameterType.NUMBER,
              required = true,
              defaultValue = "2000",
              validationRule = NodeValidationRule.NON_NEGATIVE_INT,
              legacyTarget = NodeLegacyTarget.ENDPOINT_OR_EXPRESSION,
              testTagOverride = "inspector_endpoint_input",
              visibleWhen = NodeVisibilityCondition("resumeMode", equalsValues = setOf("delay_ms")),
            ),
            NodeParameterSpec(
              key = "resumeCondition",
              label = "Resume Condition",
              type = NodeParameterType.TEXT,
              required = true,
              placeholder = "{{ \$json.ready }} == true",
              supportsExpressions = true,
              validationRule = NodeValidationRule.NON_EMPTY,
              visibleWhen = NodeVisibilityCondition("resumeMode", equalsValues = setOf("condition")),
            ),
            commonInputMappingParam(),
            commonNotesParam(),
          ),
        settingsCapabilities =
          NodeSettingsCapabilities(
            supportsAlwaysOutputData = true,
            supportsExecuteOnce = true,
            supportsRetryOnFail = false,
            supportsErrorBehavior = true,
            supportsTimeout = true,
            supportsNotes = true,
          ),
      ),

      // 13. DATA_FILTER
      NodeSchemaDefinition(
        schemaId = "schema_data_filter_v1",
        nodeType = WorkflowNodeType.DATA_FILTER,
        displayName = "Filter",
        subtitle = "Passes matching payloads through and routes rejected items away.",
        defaultTimeoutMs = 5000,
        parameters =
          listOf(
            NodeParameterSpec(
              key = "predicate",
              label = "Filter Predicate",
              type = NodeParameterType.TEXT,
              required = true,
              defaultValue = "{{ \$json.status }} == ok",
              placeholder = "{{ \$json.amount }} >= 100",
              supportsExpressions = true,
              validationRule = NodeValidationRule.NON_EMPTY,
              legacyTarget = NodeLegacyTarget.ENDPOINT_OR_EXPRESSION,
              aiAssistField = "endpoint",
              testTagOverride = "inspector_endpoint_input",
            ),
            NodeParameterSpec(
              key = "onReject",
              label = "When Item Fails Filter",
              type = NodeParameterType.SELECT,
              defaultValue = "drop_to_rejected_port",
              options =
                listOf(
                  NodeSelectOption("drop_to_rejected_port", "Stop branch / route 'false'"),
                  NodeSelectOption("keep_empty", "Emit rejected status object"),
                ),
            ),
            commonInputMappingParam(),
            commonNotesParam(),
          ),
        settingsCapabilities =
          NodeSettingsCapabilities(
            supportsAlwaysOutputData = true,
            supportsExecuteOnce = true,
            supportsRetryOnFail = false,
            supportsErrorBehavior = true,
            supportsTimeout = false,
            supportsNotes = true,
          ),
      ),

      // 14. DATA_TRANSFORM
      NodeSchemaDefinition(
        schemaId = "schema_data_transform_v1",
        nodeType = WorkflowNodeType.DATA_TRANSFORM,
        displayName = "Transform JSON",
        subtitle = "Projects and interpolates JSON fields with {{ \$json.* }} bindings.",
        defaultTimeoutMs = 5000,
        parameters =
          listOf(
            NodeParameterSpec(
              key = "mapping",
              label = "Field Mapping (JSON)",
              type = NodeParameterType.JSON,
              required = true,
              defaultValue = "{\n  \"summary\": \"{{ \$json.n1 }}\"\n}",
              helperText = "Define key-value templates using {{ \$json.<key> }} expressions.",
              supportsExpressions = true,
              validationRule = NodeValidationRule.VALID_JSON,
              legacyTarget = NodeLegacyTarget.PAYLOAD_TEMPLATE,
              aiAssistField = "payload",
            ),
            NodeParameterSpec(
              key = "keepOriginalFields",
              label = "Include Upstream Input Fields",
              type = NodeParameterType.BOOLEAN,
              defaultValue = "true",
            ),
            NodeParameterSpec(
              key = "summary",
              label = "Transform Label",
              type = NodeParameterType.TEXT,
              legacyTarget = NodeLegacyTarget.CONFIG_SUMMARY,
              isAdvanced = true,
            ),
            commonInputMappingParam(),
            commonNotesParam(),
          ),
        settingsCapabilities =
          NodeSettingsCapabilities(
            supportsAlwaysOutputData = true,
            supportsExecuteOnce = true,
            supportsRetryOnFail = false,
            supportsErrorBehavior = true,
            supportsTimeout = false,
            supportsNotes = true,
          ),
      ),

      // 15. AI_MODEL
      NodeSchemaDefinition(
        schemaId = "schema_ai_model_v1",
        nodeType = WorkflowNodeType.AI_MODEL,
        displayName = "AI Model",
        subtitle = "Configure model connection, prompt template, parameters, capabilities & connection tests.",
        defaultTimeoutMs = 60000,
        defaultMaxRetries = 1,
        connectionMethods = listOf("Model", "Direct API", "Custom AI Model", "MCP Tool"),
        parameters =
          listOf(
            NodeParameterSpec(
              key = "aiModelBinding",
              label = "AI Model Configuration",
              type = NodeParameterType.AI_MODEL_BINDING,
            ),
            NodeParameterSpec(
              key = "connectionMethod",
              label = "Connection Method",
              type = NodeParameterType.SELECT,
              required = true,
              defaultValue = "model",
              options =
                listOf(
                  NodeSelectOption("model", "Model"),
                  NodeSelectOption("direct_api", "Direct API"),
                  NodeSelectOption("custom_model", "Custom AI Model"),
                  NodeSelectOption("mcp_tool", "MCP Tool"),
                ),
              sectionTitle = "Model Connection",
            ),
            NodeParameterSpec(
              key = "modelName",
              label = "Connected Model Name or ID",
              type = NodeParameterType.TEXT,
              required = true,
              placeholder = "gemini-2.5-flash",
              helperText = "Model identifier bound from Connected Model, Direct API, or Custom AI Model.",
              validationRule = NodeValidationRule.NON_EMPTY,
              legacyTarget = NodeLegacyTarget.ENDPOINT_OR_EXPRESSION,
              aiAssistField = "endpoint",
              testTagOverride = "inspector_endpoint_input",
              sectionTitle = "Model Connection",
            ),
            NodeParameterSpec(
              key = "systemPrompt",
              label = "System Prompt",
              type = NodeParameterType.MULTILINE,
              required = false,
              placeholder = "You are a concise, accurate automation assistant.",
              helperText = "System instructions defining persona, constraints, and formatting.",
              supportsExpressions = true,
              aiAssistField = "systemPrompt",
              sectionTitle = "Prompt Configuration",
            ),
            NodeParameterSpec(
              key = "prompt",
              label = "User Prompt",
              type = NodeParameterType.MULTILINE,
              required = false,
              placeholder = "Summarize incoming payload in 3 concise bullet points: {{ \$json.input }}",
              helperText = "Primary instruction sent to the AI model for each execution item.",
              supportsExpressions = true,
              legacyTarget = NodeLegacyTarget.CONFIG_SUMMARY,
              aiAssistField = "prompt",
              sectionTitle = "Prompt Configuration",
            ),
            NodeParameterSpec(
              key = "promptVariables",
              label = "Prompt Variables (JSON)",
              type = NodeParameterType.JSON,
              required = false,
              defaultValue = "{}",
              placeholder = "{\"tone\":\"concise\",\"language\":\"en\"}",
              helperText = "Key-value variables injected into prompt templates.",
              supportsExpressions = true,
              validationRule = NodeValidationRule.VALID_JSON,
              sectionTitle = "Prompt Configuration",
            ),
            NodeParameterSpec(
              key = "payloadTemplate",
              label = "Structured Input Mapping",
              type = NodeParameterType.MULTILINE,
              defaultValue = "{}",
              placeholder = "{\"format\":\"markdown\"} or {{ \$json.payload }}",
              supportsExpressions = true,
              validationRule = NodeValidationRule.NONE,
              legacyTarget = NodeLegacyTarget.PAYLOAD_TEMPLATE,
              aiAssistField = "payload",
              sectionTitle = "Prompt Configuration",
            ),
            NodeParameterSpec(
              key = "responseFormat",
              label = "Response Format",
              type = NodeParameterType.SELECT,
              defaultValue = "text",
              options =
                listOf(
                  NodeSelectOption("text", "Plain Text / Markdown"),
                  NodeSelectOption("json_object", "Structured JSON Object"),
                ),
              isAdvanced = true,
              sectionTitle = "Advanced Options",
            ),
            NodeParameterSpec(
              key = "customHeaders",
              label = "Custom Headers (JSON)",
              type = NodeParameterType.JSON,
              defaultValue = "{}",
              placeholder = "{\"X-Workspace-Tier\":\"pro\"}",
              validationRule = NodeValidationRule.VALID_JSON,
              isAdvanced = true,
              sectionTitle = "Advanced Options",
            ),
            NodeParameterSpec(
              key = "customParams",
              label = "Custom Provider Parameters (JSON)",
              type = NodeParameterType.JSON,
              defaultValue = "{}",
              placeholder = "{\"reasoning_effort\":\"medium\"}",
              validationRule = NodeValidationRule.VALID_JSON,
              isAdvanced = true,
              sectionTitle = "Advanced Options",
            ),
            NodeParameterSpec(
              key = "integrationId",
              label = "Provider ID",
              type = NodeParameterType.TEXT,
              legacyTarget = NodeLegacyTarget.INTEGRATION_ID,
              isAdvanced = true,
              sectionTitle = "Additional Options",
            ),
            NodeParameterSpec(
              key = "outputMapping",
              label = "Output Mapping",
              type = NodeParameterType.TEXT,
              placeholder = "{{ \$json.output }}",
              helperText = "Optional expression selecting or reshaping the model response field.",
              supportsExpressions = true,
              isAdvanced = true,
              sectionTitle = "Additional Options",
            ),
            NodeParameterSpec(
              key = "tags",
              label = "Tags",
              type = NodeParameterType.TEXT,
              placeholder = "triage, production, llm",
              isAdvanced = true,
              sectionTitle = "Additional Options",
            ),
            NodeParameterSpec(
              key = "metadata",
              label = "Metadata (JSON)",
              type = NodeParameterType.JSON,
              defaultValue = "{}",
              validationRule = NodeValidationRule.VALID_JSON,
              isAdvanced = true,
              sectionTitle = "Additional Options",
            ),
            commonInputMappingParam(),
            commonNotesParam(),
          ),
      ),

      // 16. AI_AGENT
      NodeSchemaDefinition(
        schemaId = "schema_ai_agent_v1",
        nodeType = WorkflowNodeType.AI_AGENT,
        displayName = "AI Agent",
        subtitle = "Autonomous main agent & orchestrated sub-agents with connected models, memory, tools & guardrails.",
        defaultTimeoutMs = 60000,
        connectionMethods = listOf("AI Models", "MCP & Tools", "Memory", "Sub AI Agents"),
        parameters =
          listOf(
            NodeParameterSpec(
              key = "agentRole",
              label = "Agent Role",
              type = NodeParameterType.TEXT,
              required = false,
              defaultValue = "Autonomous Workflow Specialist",
              placeholder = "Support Triage Coordinator",
              helperText = "Defines this agent's primary specialization in multi-agent orchestration.",
              sectionTitle = "Identity",
            ),
            NodeParameterSpec(
              key = "agentDescription",
              label = "Agent Description",
              type = NodeParameterType.MULTILINE,
              required = false,
              placeholder = "Handles customer triage, lookups via MCP tools, and escalation routing.",
              helperText = "Human-readable description of responsibilities and boundaries.",
              aiAssistField = "agentDescription",
              sectionTitle = "Identity",
            ),
            NodeParameterSpec(
              key = "promptSource",
              label = "Source for Prompt (User Message)",
              type = NodeParameterType.SELECT,
              required = true,
              defaultValue = "define",
              options =
                listOf(
                  NodeSelectOption("define", "Define below"),
                  NodeSelectOption("trigger", "Connected Chat Trigger"),
                ),
              sectionTitle = "Instructions",
            ),
            NodeParameterSpec(
              key = "systemMessage",
              label = "System Prompt",
              type = NodeParameterType.MULTILINE,
              placeholder = "You are a helpful, deterministic workflow agent...",
              helperText = "Core system instructions and safety constraints for the Main Agent.",
              supportsExpressions = true,
              aiAssistField = "systemMessage",
              testTagOverride = "agent_system_message_input",
              sectionTitle = "Instructions",
            ),
            NodeParameterSpec(
              key = "prompt",
              label = "Task / User Instruction",
              type = NodeParameterType.MULTILINE,
              required = true,
              placeholder = "Triage request and prepare safe structured response.",
              helperText = "Primary goal or prompt executed by the agent.",
              supportsExpressions = true,
              validationRule = NodeValidationRule.NON_EMPTY,
              legacyTarget = NodeLegacyTarget.CONFIG_SUMMARY,
              aiAssistField = "prompt",
              visibleWhen = NodeVisibilityCondition("promptSource", notEqualsValues = setOf("trigger")),
              sectionTitle = "Instructions",
            ),
            NodeParameterSpec(
              key = "constraints",
              label = "Guardrails & Constraints",
              type = NodeParameterType.MULTILINE,
              required = false,
              placeholder = "Never fabricate tool results; cite verified IDs only.",
              supportsExpressions = true,
              aiAssistField = "constraints",
              sectionTitle = "Instructions",
            ),
            NodeParameterSpec(
              key = "aiAgentBinding",
              label = "Connected Models, Tools, Memory & Sub-Agents",
              type = NodeParameterType.AI_AGENT_BINDING,
            ),
            NodeParameterSpec(
              key = "modelOverride",
              label = "Fallback Model Reference",
              type = NodeParameterType.TEXT,
              legacyTarget = NodeLegacyTarget.ENDPOINT_OR_EXPRESSION,
              aiAssistField = "endpoint",
              isAdvanced = true,
              testTagOverride = "inspector_endpoint_input",
              sectionTitle = "Additional Options",
            ),
            NodeParameterSpec(
              key = "payloadTemplate",
              label = "Agent Context JSON",
              type = NodeParameterType.JSON,
              defaultValue = "{}",
              validationRule = NodeValidationRule.VALID_JSON,
              legacyTarget = NodeLegacyTarget.PAYLOAD_TEMPLATE,
              aiAssistField = "payload",
              isAdvanced = true,
              sectionTitle = "Additional Options",
            ),
            NodeParameterSpec(
              key = "outputMapping",
              label = "Output Mapping",
              type = NodeParameterType.TEXT,
              placeholder = "{{ \$json.answer }}",
              supportsExpressions = true,
              isAdvanced = true,
              sectionTitle = "Additional Options",
            ),
            NodeParameterSpec(
              key = "tags",
              label = "Tags",
              type = NodeParameterType.TEXT,
              placeholder = "agent, triage, autonomous",
              isAdvanced = true,
              sectionTitle = "Additional Options",
            ),
            NodeParameterSpec(
              key = "metadata",
              label = "Metadata (JSON)",
              type = NodeParameterType.JSON,
              defaultValue = "{}",
              validationRule = NodeValidationRule.VALID_JSON,
              isAdvanced = true,
              sectionTitle = "Additional Options",
            ),
            commonInputMappingParam(),
            commonNotesParam(),
          ),
      ),

      // 17. MEMORY
      NodeSchemaDefinition(
        schemaId = "schema_ai_memory_v1",
        nodeType = WorkflowNodeType.MEMORY,
        displayName = "Memory",
        subtitle = "Workspace- & user-isolated memory store attached to AI Agent nodes.",
        defaultTimeoutMs = 5000,
        parameters =
          listOf(
            NodeParameterSpec(
              key = "namespace",
              label = "Memory Namespace",
              type = NodeParameterType.TEXT,
              required = true,
              defaultValue = "default",
              placeholder = "support_triage",
              validationRule = NodeValidationRule.NON_EMPTY,
              legacyTarget = NodeLegacyTarget.ENDPOINT_OR_EXPRESSION,
              testTagOverride = "memory_namespace_input",
            ),
            NodeParameterSpec(
              key = "memoryMode",
              label = "Memory Access Mode",
              type = NodeParameterType.SELECT,
              required = true,
              defaultValue = "read_write",
              options =
                listOf(
                  NodeSelectOption("read_write", "Read / Write"),
                  NodeSelectOption("read_only", "Read-Only"),
                ),
            ),
            NodeParameterSpec(
              key = "retrievalLimit",
              label = "Retrieval Window (entries)",
              type = NodeParameterType.NUMBER,
              required = true,
              defaultValue = "10",
              validationRule = NodeValidationRule.NUMBER_RANGE,
              minNumber = 1.0,
              maxNumber = 200.0,
            ),
            NodeParameterSpec(
              key = "retentionDays",
              label = "Retention Window (days)",
              type = NodeParameterType.NUMBER,
              defaultValue = "30",
              validationRule = NodeValidationRule.NUMBER_RANGE,
              minNumber = 1.0,
              maxNumber = 365.0,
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

      // 18. MCP_TOOL
      NodeSchemaDefinition(
        schemaId = "schema_mcp_tool_v1",
        nodeType = WorkflowNodeType.MCP_TOOL,
        displayName = "MCP Tool",
        subtitle = "Executes a discovered tool on a connected MCP server.",
        requiresCredential = true,
        defaultTimeoutMs = 20000,
        defaultMaxRetries = 1,
        parameters =
          listOf(
            NodeParameterSpec(
              key = "mcpServerId",
              label = "MCP Server",
              type = NodeParameterType.MCP_SERVER,
              required = true,
              validationRule = NodeValidationRule.NON_EMPTY,
              legacyTarget = NodeLegacyTarget.INTEGRATION_ID,
            ),
            NodeParameterSpec(
              key = "toolName",
              label = "MCP Tool Name",
              type = NodeParameterType.MCP_TOOL,
              required = true,
              validationRule = NodeValidationRule.NON_EMPTY,
              legacyTarget = NodeLegacyTarget.ENDPOINT_OR_EXPRESSION,
              testTagOverride = "inspector_endpoint_input",
            ),
            NodeParameterSpec(
              key = "argumentsJson",
              label = "Tool Arguments (JSON)",
              type = NodeParameterType.JSON,
              defaultValue = "{}",
              supportsExpressions = true,
              validationRule = NodeValidationRule.VALID_JSON,
              legacyTarget = NodeLegacyTarget.PAYLOAD_TEMPLATE,
              aiAssistField = "payload",
            ),
            NodeParameterSpec(
              key = "requiresApproval",
              label = "Require Approval Before Execution",
              type = NodeParameterType.BOOLEAN,
              defaultValue = "true",
              isAdvanced = true,
            ),
            commonInputMappingParam(),
            commonNotesParam(),
          ),
      ),

      // 19. CUSTOM_CODE
      NodeSchemaDefinition(
        schemaId = "schema_custom_code_v1",
        nodeType = WorkflowNodeType.CUSTOM_CODE,
        displayName = "Custom Code",
        subtitle = "Evaluates safe JSON templates & expression rules deterministically.",
        defaultTimeoutMs = 5000,
        parameters =
          listOf(
            NodeParameterSpec(
              key = "executionMode",
              label = "Evaluation Mode",
              type = NodeParameterType.SELECT,
              required = true,
              defaultValue = "json_template",
              options =
                listOf(
                  NodeSelectOption("json_template", "JSON Template Interpolation"),
                  NodeSelectOption("expression_eval", "Boolean Expression Check"),
                ),
            ),
            NodeParameterSpec(
              key = "expressionScript",
              label = "Template / Expression Body",
              type = NodeParameterType.MULTILINE,
              required = true,
              defaultValue = "{\n  \"processed\": \"{{ \$json.n1 }}\"\n}",
              supportsExpressions = true,
              validationRule = NodeValidationRule.NON_EMPTY,
              legacyTarget = NodeLegacyTarget.PAYLOAD_TEMPLATE,
              aiAssistField = "payload",
            ),
            NodeParameterSpec(
              key = "outputKey",
              label = "Output Key",
              type = NodeParameterType.TEXT,
              defaultValue = "result",
              legacyTarget = NodeLegacyTarget.ENDPOINT_OR_EXPRESSION,
            ),
            NodeParameterSpec(
              key = "summary",
              label = "Block Description",
              type = NodeParameterType.TEXT,
              legacyTarget = NodeLegacyTarget.CONFIG_SUMMARY,
              isAdvanced = true,
            ),
            commonInputMappingParam(),
            commonNotesParam(),
          ),
        settingsCapabilities =
          NodeSettingsCapabilities(
            supportsAlwaysOutputData = true,
            supportsExecuteOnce = true,
            supportsRetryOnFail = false,
            supportsErrorBehavior = true,
            supportsTimeout = true,
            supportsNotes = true,
          ),
      ),

      // 20. SUB_WORKFLOW
      NodeSchemaDefinition(
        schemaId = "schema_sub_workflow_v1",
        nodeType = WorkflowNodeType.SUB_WORKFLOW,
        displayName = "Sub-Workflow",
        subtitle = "Invokes another saved workspace workflow cleanly with cycle protection.",
        defaultTimeoutMs = 60000,
        parameters =
          listOf(
            NodeParameterSpec(
              key = "targetWorkflowId",
              label = "Target Workflow",
              type = NodeParameterType.WORKFLOW_REF,
              required = true,
              validationRule = NodeValidationRule.NON_EMPTY,
              legacyTarget = NodeLegacyTarget.ENDPOINT_OR_EXPRESSION,
              testTagOverride = "inspector_endpoint_input",
            ),
            NodeParameterSpec(
              key = "passInputPayload",
              label = "Pass Current Payload as Trigger Input",
              type = NodeParameterType.BOOLEAN,
              defaultValue = "true",
            ),
            NodeParameterSpec(
              key = "waitForCompletion",
              label = "Wait for Sub-Workflow Completion",
              type = NodeParameterType.BOOLEAN,
              defaultValue = "true",
            ),
            NodeParameterSpec(
              key = "inputOverrides",
              label = "Override Input JSON",
              type = NodeParameterType.JSON,
              defaultValue = "{}",
              supportsExpressions = true,
              validationRule = NodeValidationRule.VALID_JSON,
              legacyTarget = NodeLegacyTarget.PAYLOAD_TEMPLATE,
              isAdvanced = true,
            ),
            commonInputMappingParam(),
            commonNotesParam(),
          ),
      ),

      // 21. ERROR_HANDLER
      NodeSchemaDefinition(
        schemaId = "schema_error_handler_v1",
        nodeType = WorkflowNodeType.ERROR_HANDLER,
        displayName = "Error Handler",
        subtitle = "Recovers failed upstream branches or acts as an approval policy gate.",
        defaultTimeoutMs = 5000,
        parameters =
          listOf(
            NodeParameterSpec(
              key = "handlerMode",
              label = "Guard Mode",
              type = NodeParameterType.SELECT,
              required = true,
              defaultValue = "catch_and_recover",
              options =
                listOf(
                  NodeSelectOption("catch_and_recover", "Catch Error & Recover"),
                  NodeSelectOption("approval_gate", "Approval Policy Gate"),
                ),
              legacyTarget = NodeLegacyTarget.CONFIG_SUMMARY,
            ),
            NodeParameterSpec(
              key = "actionSummary",
              label = "Action / Alert Summary",
              type = NodeParameterType.TEXT,
              required = true,
              defaultValue = "Handle upstream failure",
              validationRule = NodeValidationRule.NON_EMPTY,
              legacyTarget = NodeLegacyTarget.ENDPOINT_OR_EXPRESSION,
              testTagOverride = "inspector_endpoint_input",
            ),
            NodeParameterSpec(
              key = "fallbackPayload",
              label = "Fallback Recovery JSON",
              type = NodeParameterType.JSON,
              defaultValue = "{\"recovered\":true}",
              supportsExpressions = true,
              validationRule = NodeValidationRule.VALID_JSON,
              legacyTarget = NodeLegacyTarget.PAYLOAD_TEMPLATE,
              visibleWhen = NodeVisibilityCondition("handlerMode", equalsValues = setOf("catch_and_recover")),
            ),
            NodeParameterSpec(
              key = "riskLevel",
              label = "Gate Risk Level",
              type = NodeParameterType.SELECT,
              defaultValue = "medium",
              options =
                listOf(
                  NodeSelectOption("low", "Low"),
                  NodeSelectOption("medium", "Medium"),
                  NodeSelectOption("high", "High"),
                  NodeSelectOption("critical", "Critical"),
                ),
              visibleWhen = NodeVisibilityCondition("handlerMode", equalsValues = setOf("approval_gate")),
            ),
            NodeParameterSpec(
              key = "notifyOnTrigger",
              label = "Record Workspace Alert on Trigger",
              type = NodeParameterType.BOOLEAN,
              defaultValue = "true",
              isAdvanced = true,
            ),
            commonNotesParam(),
          ),
      ),
    ).associateBy { it.nodeType }

  fun schemaFor(type: WorkflowNodeType): NodeSchemaDefinition =
    schemasByType[type] ?: error("Missing configuration schema for $type")

  fun schemaFor(node: WorkflowNode): NodeSchemaDefinition =
    IntegrationNodeSchemaRegistry.customizeSchema(
      base = schemaFor(node.type),
      node = node,
      catalogItem = catalogItemFor(node),
    )

  fun schemaFor(
    node: WorkflowNode,
    liveValues: Map<String, String>,
    catalogItem: NodeCatalogItem? = catalogItemFor(node),
  ): NodeSchemaDefinition =
    IntegrationNodeSchemaRegistry.customizeSchema(
      base = schemaFor(node.type),
      node = node,
      providerOverride = liveValues["providerKey"],
      catalogItem = catalogItem,
    )

  fun allSchemas(): List<NodeSchemaDefinition> = WorkflowNodeType.entries.map { schemaFor(it) }

  private val hasJsonRuntime: Boolean by lazy {
    runCatching {
      val o = org.json.JSONObject("{}")
      o.optString("_k")
      o.optBoolean("_b", false)
      true
    }.getOrDefault(false)
  }

  private fun safeConfigObject(node: WorkflowNode): JSONObject? {
    if (!hasJsonRuntime) return null
    val clean = node.configJson.trim()
    if (clean.isBlank() || clean == "{}") return null
    return runCatching { JSONObject(clean) }.getOrNull()
  }

  fun catalogItemFor(node: WorkflowNode): NodeCatalogItem? {
    val cfg = safeConfigObject(node) ?: return null
    val catId = cfg.optString("catalogId").trim()
    if (catId.isNotEmpty()) {
      NodeCategoryCatalog.items.firstOrNull { it.id == catId }?.let { return it }
    }
    return null
  }

  fun effectiveImplementationStatus(node: WorkflowNode): NodeImplementationStatus {
    val cfg = safeConfigObject(node)
    val rawStatus = cfg?.optString("catalogStatus").orEmpty().trim()
    if (rawStatus.equals("planned", ignoreCase = true) ||
      rawStatus.equals(NodeImplementationStatus.PLANNED.name, ignoreCase = true)
    ) {
      return NodeImplementationStatus.PLANNED
    }
    catalogItemFor(node)?.let { return it.status }
    return schemaFor(node.type).runtimeHandlerStatus
  }

  fun readSnapshot(node: WorkflowNode): ResolvedNodeConfigSnapshot {
    val catalogItem = catalogItemFor(node)
    val schema = IntegrationNodeSchemaRegistry.customizeSchema(schemaFor(node.type), node, catalogItem = catalogItem)
    val cfg = safeConfigObject(node)
    val effectiveStatus = effectiveImplementationStatus(node)
    val values = linkedMapOf<String, String>()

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
    val schema = schemaFor(baseNode, values)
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
