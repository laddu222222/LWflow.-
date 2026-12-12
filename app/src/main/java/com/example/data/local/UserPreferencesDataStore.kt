package com.example.data.local

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.ThemePreference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.lwflowDataStore by preferencesDataStore(
  name = "lwflow_settings",
  corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

data class PersistedSessionMetadata(
  val uid: String = "",
  val displayName: String = "",
  val email: String = "",
  val activeWorkspaceId: String = "ws_default",
  val expiresAtEpochMs: Long = 0L,
  val lastRefreshedEpochMs: Long = 0L,
  val isLocalSandbox: Boolean = false,
)

enum class AppFontChoice(val id: String, val label: String) {
  TIMES_NEW_ROMAN("times_new_roman", "Times New Roman"),
  INTER("inter", "Inter"),
  PLUS_JAKARTA_SANS("plus_jakarta_sans", "Plus Jakarta Sans"),
  SPACE_GROTESK("space_grotesk", "Space Grotesk"),
  JETBRAINS_MONO("jetbrains_mono", "JetBrains Mono"),
  SYSTEM_DEFAULT("system_default", "System Sans");

  companion object {
    fun fromId(raw: String?): AppFontChoice =
      entries.firstOrNull { it.id == raw } ?: TIMES_NEW_ROMAN
  }
}

class UserPreferencesDataStore(private val context: Context) {
  private val themeKey = stringPreferencesKey("theme_preference")
  private val themePresetKey = stringPreferencesKey("theme_preset_id")
  private val fontChoiceKey = stringPreferencesKey("font_choice_id")
  private val cornerRadiusKey = intPreferencesKey("theme_corner_radius_dp")
  private val notificationsEnabledKey = booleanPreferencesKey("notifications_enabled")
  private val failureAlertsEnabledKey = booleanPreferencesKey("failure_alerts_enabled")
  private val onboardingCompletedKey = booleanPreferencesKey("onboarding_completed")
  private val favoriteWorkflowsKey = stringSetPreferencesKey("favorite_workflow_ids")
  private val workflowFoldersKey = stringPreferencesKey("workflow_folders_json")
  private val envVariablesKey = stringPreferencesKey("workspace_env_variables_json")
  private val activeEnvKey = stringPreferencesKey("workspace_active_env")
  private val pluginPermissionModesKey = stringPreferencesKey("plugin_permission_modes_json")

  // AI workspace preferences & truthful usage tracking
  private val aiDefaultModelKey = stringPreferencesKey("ai_default_model_id")
  private val aiFallbackModelKey = stringPreferencesKey("ai_fallback_model_id")
  private val aiStreamingKey = booleanPreferencesKey("ai_streaming_enabled")
  private val aiPrivacyModeKey = booleanPreferencesKey("ai_privacy_mode")
  private val aiAutoSuggestKey = booleanPreferencesKey("ai_auto_suggest")
  private val aiProvidersJsonKey = stringPreferencesKey("ai_providers_json")
  private val aiUsageJsonKey = stringPreferencesKey("ai_usage_metrics_json")
  private val defaultAiKeyDismissedKey = booleanPreferencesKey("default_ai_key_dismissed")
  private val chromeBookmarksJsonKey = stringPreferencesKey("chrome_bookmarks_json")
  private val chromeHistoryJsonKey = stringPreferencesKey("chrome_history_json")
  private val chromeShortcutsJsonKey = stringPreferencesKey("chrome_shortcuts_json")
  private val chromeDownloadsJsonKey = stringPreferencesKey("chrome_downloads_json")
  private val chromeDiscoverTopicsKey = stringSetPreferencesKey("chrome_discover_topics")
  private val approvalRulesJsonKey = stringPreferencesKey("approval_rules_json")
  private val backendBaseUrlKey = stringPreferencesKey("backend_base_url")
  private val backendWorkspaceIdKey = stringPreferencesKey("backend_workspace_id")
  private val installedPluginsKey = stringSetPreferencesKey("installed_plugin_ids")

  private val sessionUidKey = stringPreferencesKey("session_uid")
  private val sessionNameKey = stringPreferencesKey("session_name")
  private val sessionEmailKey = stringPreferencesKey("session_email")
  private val sessionWorkspaceIdKey = stringPreferencesKey("session_workspace_id")
  private val sessionExpiresAtKey = longPreferencesKey("session_expires_at")
  private val sessionRefreshedAtKey = longPreferencesKey("session_refreshed_at")
  private val sessionSandboxKey = booleanPreferencesKey("session_sandbox")
  private val lastWorkflowConversationIdKey = stringPreferencesKey("last_workflow_conversation_id")
  private val lastChatConversationIdKey = stringPreferencesKey("last_chat_conversation_id")
  private val workflowDraftLinksJsonKey = stringPreferencesKey("workflow_draft_links_json")
  private val selectedMcpToolIdsKey = stringSetPreferencesKey("selected_mcp_tool_ids")

  val themePreference: Flow<ThemePreference> =
    context.lwflowDataStore.data.map { prefs ->
      val raw = prefs[themeKey] ?: ThemePreference.DARK.name
      ThemePreference.entries.firstOrNull { it.name == raw } ?: ThemePreference.DARK
    }

  val themePresetId: Flow<String> =
    context.lwflowDataStore.data.map { prefs ->
      prefs[themePresetKey] ?: "signature_lwflow"
    }

  val fontChoice: Flow<AppFontChoice> =
    context.lwflowDataStore.data.map { prefs ->
      AppFontChoice.fromId(prefs[fontChoiceKey])
    }

  val cornerRadiusDp: Flow<Int> =
    context.lwflowDataStore.data.map { prefs ->
      (prefs[cornerRadiusKey] ?: 16).coerceIn(6, 26)
    }

  val notificationsEnabled: Flow<Boolean> =
    context.lwflowDataStore.data.map { prefs -> prefs[notificationsEnabledKey] ?: true }

  val failureAlertsEnabled: Flow<Boolean> =
    context.lwflowDataStore.data.map { prefs -> prefs[failureAlertsEnabledKey] ?: true }

  val onboardingCompleted: Flow<Boolean> =
    context.lwflowDataStore.data.map { prefs -> prefs[onboardingCompletedKey] ?: false }

  val favoriteWorkflowIds: Flow<Set<String>> =
    context.lwflowDataStore.data.map { prefs -> prefs[favoriteWorkflowsKey] ?: emptySet() }

  val activeEnvironment: Flow<String> =
    context.lwflowDataStore.data.map { prefs -> prefs[activeEnvKey] ?: "sandbox" }

  val aiDefaultModelId: Flow<String> =
    context.lwflowDataStore.data.map { prefs -> prefs[aiDefaultModelKey] ?: "" }

  val aiFallbackModelId: Flow<String> =
    context.lwflowDataStore.data.map { prefs -> prefs[aiFallbackModelKey] ?: "" }

  val aiStreamingEnabled: Flow<Boolean> =
    context.lwflowDataStore.data.map { prefs -> prefs[aiStreamingKey] ?: true }

  val aiPrivacyMode: Flow<Boolean> =
    context.lwflowDataStore.data.map { prefs -> prefs[aiPrivacyModeKey] ?: true }

  val aiAutoSuggest: Flow<Boolean> =
    context.lwflowDataStore.data.map { prefs -> prefs[aiAutoSuggestKey] ?: true }

  val aiProvidersRaw: Flow<String> =
    context.lwflowDataStore.data.map { prefs -> prefs[aiProvidersJsonKey] ?: "[]" }

  val aiUsageRaw: Flow<String> =
    context.lwflowDataStore.data.map { prefs -> prefs[aiUsageJsonKey] ?: "{}" }

  val defaultAiKeyDismissed: Flow<Boolean> =
    context.lwflowDataStore.data.map { prefs -> prefs[defaultAiKeyDismissedKey] ?: false }

  val chromeBookmarksRaw: Flow<String> =
    context.lwflowDataStore.data.map { prefs -> prefs[chromeBookmarksJsonKey] ?: "[]" }

  val chromeHistoryRaw: Flow<String> =
    context.lwflowDataStore.data.map { prefs -> prefs[chromeHistoryJsonKey] ?: "[]" }

  val chromeShortcutsRaw: Flow<String> =
    context.lwflowDataStore.data.map { prefs -> prefs[chromeShortcutsJsonKey] ?: "[]" }

  val chromeDownloadsRaw: Flow<String> =
    context.lwflowDataStore.data.map { prefs -> prefs[chromeDownloadsJsonKey] ?: "[]" }

  val chromeDiscoverTopics: Flow<Set<String>> =
    context.lwflowDataStore.data.map { prefs ->
      prefs[chromeDiscoverTopicsKey] ?: setOf("Technology", "AI", "Android & Dev")
    }

  val approvalRulesRaw: Flow<String> =
    context.lwflowDataStore.data.map { prefs -> prefs[approvalRulesJsonKey] ?: "{}" }

  val backendBaseUrl: Flow<String> =
    context.lwflowDataStore.data.map { prefs -> prefs[backendBaseUrlKey] ?: "" }

  val backendWorkspaceId: Flow<String> =
    context.lwflowDataStore.data.map { prefs -> prefs[backendWorkspaceIdKey] ?: "ws_default" }

  val installedPluginIds: Flow<Set<String>> =
    context.lwflowDataStore.data.map { prefs -> prefs[installedPluginsKey] ?: emptySet() }

  val pluginPermissionModes: Flow<Map<String, String>> =
    context.lwflowDataStore.data.map { prefs ->
      val raw = prefs[pluginPermissionModesKey].orEmpty()
      if (raw.isBlank()) {
        emptyMap()
      } else {
        runCatching {
          val obj = org.json.JSONObject(raw)
          buildMap {
            val keys = obj.keys()
            while (keys.hasNext()) {
              val k = keys.next()
              put(k, obj.optString(k))
            }
          }
        }.getOrDefault(emptyMap())
      }
    }

  suspend fun setPluginPermissionMode(pluginId: String, modeWireValue: String) {
    val cleanId = pluginId.trim()
    if (cleanId.isEmpty()) return
    context.lwflowDataStore.edit { prefs ->
      val obj =
        runCatching { org.json.JSONObject(prefs[pluginPermissionModesKey].orEmpty()) }
          .getOrElse { org.json.JSONObject() }
      obj.put(cleanId, modeWireValue.trim())
      prefs[pluginPermissionModesKey] = obj.toString()
    }
  }

  suspend fun setThemePreference(preference: ThemePreference) {
    context.lwflowDataStore.edit { prefs -> prefs[themeKey] = preference.name }
  }

  suspend fun setThemePresetId(presetId: String) {
    context.lwflowDataStore.edit { prefs -> prefs[themePresetKey] = presetId }
  }

  suspend fun setFontChoice(choice: AppFontChoice) {
    context.lwflowDataStore.edit { prefs -> prefs[fontChoiceKey] = choice.id }
  }

  suspend fun setCornerRadiusDp(dp: Int) {
    context.lwflowDataStore.edit { prefs -> prefs[cornerRadiusKey] = dp.coerceIn(6, 26) }
  }

  suspend fun resetThemeDefaults() {
    context.lwflowDataStore.edit { prefs ->
      prefs[themeKey] = ThemePreference.DARK.name
      prefs[themePresetKey] = "signature_lwflow"
      prefs[fontChoiceKey] = AppFontChoice.TIMES_NEW_ROMAN.id
      prefs[cornerRadiusKey] = 16
    }
  }

  suspend fun setNotificationsEnabled(enabled: Boolean) {
    context.lwflowDataStore.edit { prefs -> prefs[notificationsEnabledKey] = enabled }
  }

  suspend fun setFailureAlertsEnabled(enabled: Boolean) {
    context.lwflowDataStore.edit { prefs -> prefs[failureAlertsEnabledKey] = enabled }
  }

  suspend fun setOnboardingCompleted(completed: Boolean) {
    context.lwflowDataStore.edit { prefs -> prefs[onboardingCompletedKey] = completed }
  }

  suspend fun toggleFavoriteWorkflow(workflowId: String) {
    context.lwflowDataStore.edit { prefs ->
      val current = prefs[favoriteWorkflowsKey] ?: emptySet()
      prefs[favoriteWorkflowsKey] =
        if (workflowId in current) current - workflowId else current + workflowId
    }
  }

  suspend fun setActiveEnvironment(env: String) {
    context.lwflowDataStore.edit { prefs -> prefs[activeEnvKey] = env }
  }

  suspend fun setAiPreferences(
    defaultModelId: String,
    fallbackModelId: String,
    streaming: Boolean,
    privacyMode: Boolean,
    autoSuggest: Boolean,
  ) {
    context.lwflowDataStore.edit { prefs ->
      prefs[aiDefaultModelKey] = defaultModelId
      prefs[aiFallbackModelKey] = fallbackModelId
      prefs[aiStreamingKey] = streaming
      prefs[aiPrivacyModeKey] = privacyMode
      prefs[aiAutoSuggestKey] = autoSuggest
    }
  }

  suspend fun setAiDefaultModelId(modelId: String) {
    val clean = modelId.trim()
    context.lwflowDataStore.edit { prefs -> prefs[aiDefaultModelKey] = clean }
  }

  suspend fun saveAiProvidersRaw(json: String) {
    context.lwflowDataStore.edit { prefs -> prefs[aiProvidersJsonKey] = json }
  }

  suspend fun saveAiUsageRaw(json: String) {
    context.lwflowDataStore.edit { prefs -> prefs[aiUsageJsonKey] = json }
  }

  suspend fun setDefaultAiKeyDismissed(dismissed: Boolean) {
    context.lwflowDataStore.edit { prefs -> prefs[defaultAiKeyDismissedKey] = dismissed }
  }

  suspend fun saveChromeBookmarksRaw(json: String) {
    context.lwflowDataStore.edit { prefs -> prefs[chromeBookmarksJsonKey] = json }
  }

  suspend fun saveChromeHistoryRaw(json: String) {
    context.lwflowDataStore.edit { prefs -> prefs[chromeHistoryJsonKey] = json }
  }

  suspend fun saveChromeShortcutsRaw(json: String) {
    context.lwflowDataStore.edit { prefs -> prefs[chromeShortcutsJsonKey] = json }
  }

  suspend fun saveChromeDownloadsRaw(json: String) {
    context.lwflowDataStore.edit { prefs -> prefs[chromeDownloadsJsonKey] = json }
  }

  suspend fun saveChromeDiscoverTopics(topics: Set<String>) {
    context.lwflowDataStore.edit { prefs -> prefs[chromeDiscoverTopicsKey] = topics }
  }

  suspend fun saveApprovalRulesRaw(json: String) {
    context.lwflowDataStore.edit { prefs -> prefs[approvalRulesJsonKey] = json }
  }

  suspend fun saveBackendConnection(baseUrl: String, workspaceId: String = "ws_default") {
    context.lwflowDataStore.edit { prefs ->
      prefs[backendBaseUrlKey] = baseUrl.trim().trimEnd('/')
      prefs[backendWorkspaceIdKey] = workspaceId.trim().ifBlank { "ws_default" }
    }
  }

  suspend fun installPlugin(pluginId: String) {
    val clean = pluginId.trim()
    if (clean.isEmpty()) return
    context.lwflowDataStore.edit { prefs ->
      val current = prefs[installedPluginsKey] ?: emptySet()
      prefs[installedPluginsKey] = current + clean
    }
  }

  suspend fun uninstallPlugin(pluginId: String) {
    val clean = pluginId.trim()
    context.lwflowDataStore.edit { prefs ->
      val current = prefs[installedPluginsKey] ?: emptySet()
      prefs[installedPluginsKey] = current - clean
    }
  }

  val workflowFoldersRaw: Flow<String> =
    context.lwflowDataStore.data.map { prefs -> prefs[workflowFoldersKey] ?: "{}" }

  suspend fun saveWorkflowFoldersRaw(json: String) {
    context.lwflowDataStore.edit { prefs -> prefs[workflowFoldersKey] = json }
  }

  val envVariablesRaw: Flow<String> =
    context.lwflowDataStore.data.map { prefs -> prefs[envVariablesKey] ?: "{}" }

  suspend fun saveEnvVariablesRaw(json: String) {
    context.lwflowDataStore.edit { prefs -> prefs[envVariablesKey] = json }
  }

  suspend fun saveSessionMetadata(metadata: PersistedSessionMetadata) {
    context.lwflowDataStore.edit { prefs ->
      prefs[sessionUidKey] = metadata.uid
      prefs[sessionNameKey] = metadata.displayName
      prefs[sessionEmailKey] = metadata.email
      prefs[sessionWorkspaceIdKey] = metadata.activeWorkspaceId
      prefs[sessionExpiresAtKey] = metadata.expiresAtEpochMs
      prefs[sessionRefreshedAtKey] = metadata.lastRefreshedEpochMs
      prefs[sessionSandboxKey] = metadata.isLocalSandbox
    }
  }

  suspend fun readSessionMetadata(): PersistedSessionMetadata? {
    return try {
      val prefs = context.lwflowDataStore.data.first()
      val uid = prefs[sessionUidKey].orEmpty()
      val isSandbox = prefs[sessionSandboxKey] ?: false
      if (uid.isBlank() && !isSandbox) return null
      PersistedSessionMetadata(
        uid = uid,
        displayName = prefs[sessionNameKey].orEmpty(),
        email = prefs[sessionEmailKey].orEmpty(),
        activeWorkspaceId = prefs[sessionWorkspaceIdKey].orEmpty().ifBlank { "ws_default" },
        expiresAtEpochMs = prefs[sessionExpiresAtKey] ?: 0L,
        lastRefreshedEpochMs = prefs[sessionRefreshedAtKey] ?: 0L,
        isLocalSandbox = isSandbox,
      )
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      null
    }
  }

  suspend fun clearSessionMetadata() {
    context.lwflowDataStore.edit { prefs ->
      prefs.remove(sessionUidKey)
      prefs.remove(sessionNameKey)
      prefs.remove(sessionEmailKey)
      prefs.remove(sessionWorkspaceIdKey)
      prefs.remove(sessionExpiresAtKey)
      prefs.remove(sessionRefreshedAtKey)
      prefs.remove(sessionSandboxKey)
    }
  }

  val lastWorkflowConversationId: Flow<String?> =
    context.lwflowDataStore.data.map { prefs -> prefs[lastWorkflowConversationIdKey]?.takeIf { it.isNotBlank() } }

  suspend fun setLastWorkflowConversationId(conversationId: String?) {
    context.lwflowDataStore.edit { prefs ->
      if (conversationId.isNullOrBlank()) prefs.remove(lastWorkflowConversationIdKey)
      else prefs[lastWorkflowConversationIdKey] = conversationId.trim()
    }
  }

  val lastChatConversationId: Flow<String?> =
    context.lwflowDataStore.data.map { prefs -> prefs[lastChatConversationIdKey]?.takeIf { it.isNotBlank() } }

  suspend fun setLastChatConversationId(conversationId: String?) {
    context.lwflowDataStore.edit { prefs ->
      if (conversationId.isNullOrBlank()) prefs.remove(lastChatConversationIdKey)
      else prefs[lastChatConversationIdKey] = conversationId.trim()
    }
  }

  val workflowDraftLinksRaw: Flow<String> =
    context.lwflowDataStore.data.map { prefs -> prefs[workflowDraftLinksJsonKey] ?: "{}" }

  suspend fun saveWorkflowDraftLinksRaw(json: String) {
    context.lwflowDataStore.edit { prefs -> prefs[workflowDraftLinksJsonKey] = json }
  }

  val selectedMcpToolIds: Flow<Set<String>> =
    context.lwflowDataStore.data.map { prefs -> prefs[selectedMcpToolIdsKey] ?: emptySet() }

  suspend fun saveSelectedMcpToolIds(ids: Set<String>) {
    context.lwflowDataStore.edit { prefs -> prefs[selectedMcpToolIdsKey] = ids }
  }
}
