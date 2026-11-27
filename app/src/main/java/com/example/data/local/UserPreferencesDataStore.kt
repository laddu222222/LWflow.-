package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.lwflowDataStore by preferencesDataStore(name = "lwflow_settings")

class UserPreferencesDataStore(private val context: Context) {
  private val themeKey = stringPreferencesKey("theme_preference")
  private val notificationsEnabledKey = booleanPreferencesKey("notifications_enabled")
  private val failureAlertsEnabledKey = booleanPreferencesKey("failure_alerts_enabled")
  private val onboardingCompletedKey = booleanPreferencesKey("onboarding_completed")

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
}
