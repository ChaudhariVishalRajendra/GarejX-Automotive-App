package com.scet.garagex_application.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

val Context.dataStore by preferencesDataStore(name = "garejx_preferences")

class TokenManager(private val context: Context) {

    companion object {

        val KEY_JWT_TOKEN = stringPreferencesKey("jwt_token")
        val KEY_USER_ROLE = stringPreferencesKey("user_role")
        val KEY_USER_NAME = stringPreferencesKey("user_name")
        val KEY_SERVER_URL = stringPreferencesKey("custom_server_url")
        val KEY_NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val KEY_DARK_MODE = booleanPreferencesKey("dark_mode_enabled")
        val KEY_LAST_REMINDER_DAY = stringPreferencesKey("last_reminder_day")

        const val DEFAULT_BASE_URL = "https://garejx-automotive-app.onrender.com/api/"

    }

    suspend fun saveAuthSession(token: String, role: String, name: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_JWT_TOKEN] = token
            preferences[KEY_USER_ROLE] = role
            preferences[KEY_USER_NAME] = name
        }
    }

    fun getToken(): Flow<String?> {
        return context.dataStore.data.map { preferences ->
            preferences[KEY_JWT_TOKEN]
        }
    }

    suspend fun getStoredToken(): String? {
        return context.dataStore.data.map { it[KEY_JWT_TOKEN] }.first()
    }

    fun getUserRole(): Flow<String?> {
        return context.dataStore.data.map { preferences ->
            preferences[KEY_USER_ROLE]
        }
    }

    fun getUserName(): Flow<String?> {
        return context.dataStore.data.map { preferences ->
            preferences[KEY_USER_NAME]
        }
    }

    fun getServerUrl(): Flow<String> {
        return context.dataStore.data.map { preferences ->
            val saved = preferences[KEY_SERVER_URL]
            if (saved.isNullOrBlank() || saved.contains("10.0.2.2") || saved.contains("localhost")) {
                DEFAULT_BASE_URL
            } else {
                saved
            }
        }
    }

    suspend fun saveServerUrl(url: String) {

        val formattedUrl = if (url.endsWith("/")) url else "$url/"
        context.dataStore.edit { preferences ->
            preferences[KEY_SERVER_URL] = formattedUrl
        }
    }

    fun isNotificationsEnabled(): Flow<Boolean> {
        return context.dataStore.data.map { preferences ->
            preferences[KEY_NOTIFICATIONS_ENABLED] ?: true
        }
    }

    suspend fun getNotificationsEnabledSync(): Boolean {
        return context.dataStore.data.map { it[KEY_NOTIFICATIONS_ENABLED] ?: true }.first()
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_NOTIFICATIONS_ENABLED] = enabled
        }
    }

    fun isDarkMode(): Flow<Boolean> {
        return context.dataStore.data.map { preferences ->
            preferences[KEY_DARK_MODE] ?: false
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_DARK_MODE] = enabled
        }
    }

    suspend fun getLastReminderDay(): String? {
        return context.dataStore.data.map { it[KEY_LAST_REMINDER_DAY] }.first()
    }

    suspend fun setLastReminderDay(day: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_LAST_REMINDER_DAY] = day
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { preferences ->
            preferences.remove(KEY_JWT_TOKEN)
            preferences.remove(KEY_USER_ROLE)
            preferences.remove(KEY_USER_NAME)
        }
    }
}
