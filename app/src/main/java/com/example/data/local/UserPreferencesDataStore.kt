package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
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

class UserPreferencesDataStore(private val context: Context) {
  private val themeKey = stringPreferencesKey("theme_preference")
  private val notificationsEnabledKey = booleanPreferencesKey("notifications_enabled")
  private val failureAlertsEnabledKey = booleanPreferencesKey("failure_alerts_enabled")
  private val onboardingCompletedKey = booleanPreferencesKey("onboarding_completed")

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

  val notificationsEnabled: Flow<Boolean> =
    context.lwflowDataStore.data.map { prefs -> prefs[notificationsEnabledKey] ?: true }

  val failureAlertsEnabled: Flow<Boolean> =
    context.lwflowDataStore.data.map { prefs -> prefs[failureAlertsEnabledKey] ?: true }

  val onboardingCompleted: Flow<Boolean> =
    context.lwflowDataStore.data.map { prefs -> prefs[onboardingCompletedKey] ?: false }

  suspend fun setThemePreference(preference: ThemePreference) {
    context.lwflowDataStore.edit { prefs -> prefs[themeKey] = preference.name }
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
