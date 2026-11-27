package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "lwflow_preferences")

class UserPreferencesDataStore(private val context: Context) {
  private val themeKey = stringPreferencesKey("theme_preference")
  private val onboardingKey = booleanPreferencesKey("onboarding_seen")

  val themePreference: Flow<ThemePreference> =
    context.dataStore.data.map { prefs ->
      val raw = prefs[themeKey]
      ThemePreference.entries.firstOrNull { it.name == raw } ?: ThemePreference.SYSTEM
    }

  val onboardingSeen: Flow<Boolean> =
    context.dataStore.data.map { prefs -> prefs[onboardingKey] ?: false }

  suspend fun setThemePreference(preference: ThemePreference) {
    context.dataStore.edit { prefs -> prefs[themeKey] = preference.name }
  }

  suspend fun setOnboardingSeen(seen: Boolean) {
    context.dataStore.edit { prefs -> prefs[onboardingKey] = seen }
  }
}
