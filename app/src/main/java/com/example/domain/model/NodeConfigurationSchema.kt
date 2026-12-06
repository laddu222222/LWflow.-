package com.example.domain.model

enum class NodeParameterType {
  TEXT,
  MULTILINE,
  NUMBER,
  BOOLEAN,
  SELECT,
  JSON,
  CREDENTIAL,
  MCP_SERVER,
  MCP_TOOL,
  WORKFLOW_REF,
  AI_MODEL_BINDING,
  AI_AGENT_BINDING,
}

enum class NodeLegacyTarget {
  NONE,
  ENDPOINT_OR_EXPRESSION,
  CONFIG_SUMMARY,
  PAYLOAD_TEMPLATE,
  INTEGRATION_ID,
}

enum class NodeValidationRule {
  NONE,
  NON_EMPTY,
  HTTPS_OR_LOCAL_URL,
  CRON_5_FIELD,
  POSITIVE_INT,
  NON_NEGATIVE_INT,
  NUMBER_RANGE,
  VALID_JSON,
  WEBHOOK_PATH,
}

data class NodeSelectOption(
  val value: String,
  val label: String,
  val description: String = "",
)

data class NodeVisibilityCondition(
  val dependsOnKey: String,
  val equalsValues: Set<String> = emptySet(),
  val notEqualsValues: Set<String> = emptySet(),
) {
  fun isVisible(values: Map<String, String>): Boolean {
    val current = values[dependsOnKey].orEmpty().trim()
    if (equalsValues.isNotEmpty() && equalsValues.none { it.equals(current, ignoreCase = true) }) {
      return false
    }
    if (notEqualsValues.isNotEmpty() && notEqualsValues.any { it.equals(current, ignoreCase = true) }) {
      return false
    }
    return true
  }
}

data class NodeParameterSpec(
  val key: String,
  val label: String,
  val type: NodeParameterType,
  val required: Boolean = false,
  val defaultValue: String = "",
  val placeholder: String = "",
  val helperText: String = "",
  val options: List<NodeSelectOption> = emptyList(),
  val supportsExpressions: Boolean = false,
  val isAdvanced: Boolean = false,
  val validationRule: NodeValidationRule = NodeValidationRule.NONE,
  val minNumber: Double? = null,
  val maxNumber: Double? = null,
  val legacyTarget: NodeLegacyTarget = NodeLegacyTarget.NONE,
  val aiAssistField: String? = null,
  val visibleWhen: NodeVisibilityCondition? = null,
  val testTagOverride: String? = null,
  val sectionTitle: String = "",
)

data class NodeSettingsCapabilities(
  val supportsAlwaysOutputData: Boolean = true,
  val supportsExecuteOnce: Boolean = true,
  val supportsRetryOnFail: Boolean = true,
  val supportsErrorBehavior: Boolean = true,
  val supportsTimeout: Boolean = true,
  val supportsNotes: Boolean = true,
)

data class NodeSchemaDefinition(
  val schemaId: String,
  val nodeType: WorkflowNodeType,
  val displayName: String,
  val subtitle: String,
  val requiresCredential: Boolean = false,
  val defaultTimeoutMs: Int = 30000,
  val defaultMaxRetries: Int = 0,
  val parameters: List<NodeParameterSpec>,
  val settingsCapabilities: NodeSettingsCapabilities = NodeSettingsCapabilities(),
  val runtimeHandlerStatus: NodeImplementationStatus = NodeImplementationStatus.IMPLEMENTED,
  val connectionMethods: List<String> = emptyList(),
)

data class NodeConfigValidationError(
  val key: String,
  val label: String,
  val message: String,
  val isBlocking: Boolean = true,
)

data class NodeRuntimeSettingsValues(
  val alwaysOutputData: Boolean = false,
  val executeOnce: Boolean = false,
  val retryOnFail: Boolean = false,
  val retryCount: Int = 0,
  val retryBackoffMs: Int = 500,
  val errorBehavior: String = "fail",
  val timeoutMs: Int = 30000,
  val enabled: Boolean = true,
  val notes: String = "",
  val displayNoteInFlow: Boolean = false,
)

data class ResolvedNodeConfigSnapshot(
  val schema: NodeSchemaDefinition,
  val catalogItem: NodeCatalogItem?,
  val effectiveStatus: NodeImplementationStatus,
  val values: Map<String, String>,
  val settings: NodeRuntimeSettingsValues,
)
