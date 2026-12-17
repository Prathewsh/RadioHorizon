package com.mge.radiohorizon.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsManager(private val context: Context) {
    
    companion object {
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val ANALYTICS_ENABLED = booleanPreferencesKey("analytics_enabled")
        val APP_PIN = androidx.datastore.preferences.core.stringPreferencesKey("app_pin")
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val ACCOUNT_CREATED = booleanPreferencesKey("account_created")
        val USERNAME = androidx.datastore.preferences.core.stringPreferencesKey("username")
        val PASSWORD = androidx.datastore.preferences.core.stringPreferencesKey("password")
        val IS_LOGGED = booleanPreferencesKey("is_logged")
        val GLOBE_QUALITY = androidx.datastore.preferences.core.stringPreferencesKey("globe_quality")
        val PREF_LANGUAGES = stringSetPreferencesKey("pref_languages")
        val PREF_COUNTRIES = stringSetPreferencesKey("pref_countries")
        val HOP_MODE = booleanPreferencesKey("hop_mode")
        val GLOBE_GLOW = booleanPreferencesKey("globe_glow")
        val EQ_PRESET = androidx.datastore.preferences.core.stringPreferencesKey("eq_preset")
        val CUSTOM_STATIONS_JSON = androidx.datastore.preferences.core.stringPreferencesKey("custom_stations_json")
        val LISTENING_STATS_JSON = androidx.datastore.preferences.core.stringPreferencesKey("listening_stats_json")
    }

    val globeQuality: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[GLOBE_QUALITY] ?: "low"
    }

    val preferredLanguages: Flow<Set<String>> = context.dataStore.data.map { preferences ->
        preferences[PREF_LANGUAGES] ?: emptySet<String>()
    }

    val preferredCountries: Flow<Set<String>> = context.dataStore.data.map { preferences ->
        preferences[PREF_COUNTRIES] ?: emptySet<String>()
    }

    suspend fun setGlobeQuality(quality: String) {
        context.dataStore.edit { preferences ->
            preferences[GLOBE_QUALITY] = quality
        }
    }

    suspend fun toggleLanguage(language: String) {
        context.dataStore.edit { preferences ->
            val current = preferences[PREF_LANGUAGES] ?: emptySet<String>()
            preferences[PREF_LANGUAGES] = if (current.contains(language)) {
                current.filter { it != language }.toSet()
            } else {
                current + language
            }
        }
    }

    suspend fun toggleCountry(country: String) {
        context.dataStore.edit { preferences ->
            val current = preferences[PREF_COUNTRIES] ?: emptySet<String>()
            preferences[PREF_COUNTRIES] = if (current.contains(country)) {
                current.filter { it != country }.toSet()
            } else {
                current + country
            }
        }
    }

    val isLogged: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[IS_LOGGED] ?: false
    }

    suspend fun setLogged(logged: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[IS_LOGGED] = logged
        }
    }

    val accountCreated: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[ACCOUNT_CREATED] ?: false
    }

    suspend fun setAccountCreated(created: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[ACCOUNT_CREATED] = created
        }
    }

    val username: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[USERNAME]
    }

    suspend fun setUsername(name: String?) {
        context.dataStore.edit { preferences ->
            if (name == null) preferences.remove(USERNAME)
            else preferences[USERNAME] = name
        }
    }

    val password: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[PASSWORD]
    }

    suspend fun setPassword(pass: String?) {
        context.dataStore.edit { preferences ->
            if (pass == null) preferences.remove(PASSWORD)
            else preferences[PASSWORD] = pass
        }
    }

    val biometricEnabled: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[BIOMETRIC_ENABLED] ?: false
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[BIOMETRIC_ENABLED] = enabled
        }
    }

    val appPin: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[APP_PIN]
    }

    suspend fun setAppPin(pin: String?) {
        context.dataStore.edit { preferences ->
            if (pin == null) {
                preferences.remove(APP_PIN)
            } else {
                preferences[APP_PIN] = pin
            }
        }
    }

    val pinEnabled: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[PIN_ENABLED] ?: false
    }

    suspend fun setPinEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PIN_ENABLED] = enabled
        }
    }

    val analyticsEnabled: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[ANALYTICS_ENABLED] ?: true
    }

    suspend fun setAnalyticsEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[ANALYTICS_ENABLED] = enabled
        }
    }

    val hopMode: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[HOP_MODE] ?: false
    }

    suspend fun setHopMode(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[HOP_MODE] = enabled
        }
    }

    val globeGlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[GLOBE_GLOW] ?: true
    }

    suspend fun setGlobeGlow(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[GLOBE_GLOW] = enabled
        }
    }

    val eqPreset: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[EQ_PRESET] ?: "flat"
    }

    suspend fun setEqPreset(preset: String) {
        context.dataStore.edit { preferences ->
            preferences[EQ_PRESET] = preset
        }
    }

    val customStationsJson: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[CUSTOM_STATIONS_JSON] ?: "[]"
    }

    suspend fun setCustomStationsJson(json: String) {
        context.dataStore.edit { preferences ->
            preferences[CUSTOM_STATIONS_JSON] = json
        }
    }

    val listeningStatsJson: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[LISTENING_STATS_JSON] ?: "{}"
    }

    suspend fun setListeningStatsJson(json: String) {
        context.dataStore.edit { preferences ->
            preferences[LISTENING_STATS_JSON] = json
        }
    }

    suspend fun resetAllPreferences() {
        context.dataStore.edit { preferences ->
            preferences.clear()
        }
    }
}
