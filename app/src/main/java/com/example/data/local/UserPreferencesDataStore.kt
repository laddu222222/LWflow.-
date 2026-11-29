package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.lwflowDataStore by preferencesDataStore(name = "lwflow_settings")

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
  PLUS_JAKARTA_SANS("plus_jakarta_sans", "Plus Jakarta Sans"),
  SPACE_GROTESK("space_grotesk", "Space Grotesk"),
  JETBRAINS_MONO("jetbrains_mono", "JetBrains Mono"),
  SYSTEM_DEFAULT("system_default", "System Sans");

  companion object {
    fun fromId(raw: String?): AppFontChoice =
      entries.firstOrNull { it.id == raw } ?: PLUS_JAKARTA_SANS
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

  private val sessionUidKey = stringPreferencesKey("session_uid")
  private val sessionNameKey = stringPreferencesKey("session_name")
  private val sessionEmailKey = stringPreferencesKey("session_email")
  private val sessionWorkspaceIdKey = stringPreferencesKey("session_workspace_id")
  private val sessionExpiresAtKey = longPreferencesKey("session_expires_at")
  private val sessionRefreshedAtKey = longPreferencesKey("session_refreshed_at")
  private val sessionSandboxKey = booleanPreferencesKey("session_sandbox")

  val themePreference: Flow<ThemePreference> =
    context.lwflowDataStore.data.map { prefs ->
      val raw = prefs[themeKey] ?: ThemePreference.SYSTEM.name
      ThemePreference.entries.firstOrNull { it.name == raw } ?: ThemePreference.SYSTEM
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
      (prefs[cornerRadiusKey] ?: 14).coerceIn(6, 26)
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
      prefs[themeKey] = ThemePreference.SYSTEM.name
      prefs[themePresetKey] = "signature_lwflow"
      prefs[fontChoiceKey] = AppFontChoice.PLUS_JAKARTA_SANS.id
      prefs[cornerRadiusKey] = 14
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
    val prefs = context.lwflowDataStore.data.first()
    val uid = prefs[sessionUidKey].orEmpty()
    val isSandbox = prefs[sessionSandboxKey] ?: false
    if (uid.isBlank() && !isSandbox) return null
    return PersistedSessionMetadata(
      uid = uid,
      displayName = prefs[sessionNameKey].orEmpty(),
      email = prefs[sessionEmailKey].orEmpty(),
      activeWorkspaceId = prefs[sessionWorkspaceIdKey].orEmpty().ifBlank { "ws_default" },
      expiresAtEpochMs = prefs[sessionExpiresAtKey] ?: 0L,
      lastRefreshedEpochMs = prefs[sessionRefreshedAtKey] ?: 0L,
      isLocalSandbox = isSandbox,
    )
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
}
