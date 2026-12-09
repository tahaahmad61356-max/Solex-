package com.example.core.database

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.solexDataStore: DataStore<Preferences> by preferencesDataStore(name = "solex_prefs")

data class AppPreferences(
    val darkTheme: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val selectedLanguage: String = "en",
    val selectedCountryIso: String = "GB",
    val backendBaseUrl: String = "https://api.solex.local/"
)

class UserPreferencesDataStore(context: Context) {
    private val dataStore = context.applicationContext.solexDataStore

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val SELECTED_LANGUAGE = stringPreferencesKey("selected_language")
        val SELECTED_COUNTRY_ISO = stringPreferencesKey("selected_country_iso")
        val BACKEND_BASE_URL = stringPreferencesKey("backend_base_url")
    }

    val preferences: Flow<AppPreferences> = dataStore.data.map { prefs ->
        AppPreferences(
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            selectedLanguage = prefs[Keys.SELECTED_LANGUAGE] ?: "en",
            selectedCountryIso = prefs[Keys.SELECTED_COUNTRY_ISO] ?: "GB",
            backendBaseUrl = prefs[Keys.BACKEND_BASE_URL] ?: "https://api.solex.local/"
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        dataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setSelectedLanguage(languageCode: String) {
        dataStore.edit { it[Keys.SELECTED_LANGUAGE] = languageCode }
    }

    suspend fun setSelectedCountryIso(isoCode: String) {
        dataStore.edit { it[Keys.SELECTED_COUNTRY_ISO] = isoCode }
    }

    suspend fun setBackendBaseUrl(url: String) {
        dataStore.edit { it[Keys.BACKEND_BASE_URL] = url }
    }
}
