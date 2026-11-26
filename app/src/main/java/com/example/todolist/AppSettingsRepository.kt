package com.example.todolist

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appSettingsDataStore by preferencesDataStore(name = "app_settings")

data class AppSettings(
    val darkMode: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val language: String = DEFAULT_LANGUAGE,
    val showCompleted: Boolean = true
) {
    companion object {
        const val DEFAULT_LANGUAGE = "es"
    }
}

class AppSettingsRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dataStore = appContext.appSettingsDataStore

    val settings: Flow<AppSettings> = dataStore.data.map { preferences ->
        AppSettings(
            darkMode = preferences[DARK_MODE] ?: LocalPreferences.isDarkMode(appContext),
            notificationsEnabled = preferences[NOTIFICATIONS_ENABLED] ?: true,
            language = preferences[LANGUAGE] ?: AppSettings.DEFAULT_LANGUAGE,
            showCompleted = preferences[SHOW_COMPLETED] ?: LocalPreferences.showCompleted(appContext)
        )
    }

    suspend fun setDarkMode(enabled: Boolean) {
        dataStore.edit { it[DARK_MODE] = enabled }
        LocalPreferences.setDarkMode(appContext, enabled)
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { it[NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setLanguage(language: String) {
        require(language == "es" || language == "en") { "Idioma no compatible: $language" }
        dataStore.edit { it[LANGUAGE] = language }
    }

    suspend fun setShowCompleted(enabled: Boolean) {
        dataStore.edit { it[SHOW_COMPLETED] = enabled }
        LocalPreferences.setShowCompleted(appContext, enabled)
    }

    suspend fun resetToDefaults() {
        dataStore.edit { it.clear() }
        LocalPreferences.resetSettingsCache(appContext)
    }

    private companion object {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val LANGUAGE = stringPreferencesKey("language")
        val SHOW_COMPLETED = booleanPreferencesKey("show_completed")
    }
}
