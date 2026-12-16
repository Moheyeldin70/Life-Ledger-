package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "life_ledger_prefs")

enum class AppLanguage(val code: String, val nativeLabel: String) {
    EN("en", "English"),
    AR("ar", "العربية"),
    JA("ja", "日本語")
}

enum class AppThemeMode { SYSTEM, LIGHT, DARK }

data class UserSettings(
    val userName: String = "Moheyeldin Emad",
    val language: AppLanguage = AppLanguage.EN,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val habitDiscreteMode: Boolean = false,
    val habitPinCode: String = "",
    val googleClientId: String = "",
    val googleAccountEmail: String = "",
    val googleAccountName: String = "",
    val lastSyncTimestamp: Long = 0L,
    val syncStatus: String = "OFFLINE_READY", // OFFLINE_READY, NEEDS_CLIENT_ID, SIGNED_IN, SYNCED, ERROR
    val yenToEgpRate: Double = 0.33,
    val targetWeightKg: Double = 72.0
)

class UserSettingsRepository(private val context: Context) {
    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HABIT_DISCRETE = booleanPreferencesKey("habit_discrete")
        val HABIT_PIN = stringPreferencesKey("habit_pin")
        val GOOGLE_CLIENT_ID = stringPreferencesKey("google_client_id")
        val GOOGLE_EMAIL = stringPreferencesKey("google_email")
        val GOOGLE_NAME = stringPreferencesKey("google_name")
        val LAST_SYNC = longPreferencesKey("last_sync")
        val SYNC_STATUS = stringPreferencesKey("sync_status")
        val YEN_RATE = doublePreferencesKey("yen_rate")
        val TARGET_WEIGHT = doublePreferencesKey("target_weight")
    }

    val settings: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            userName = prefs[Keys.USER_NAME] ?: "Moheyeldin Emad",
            language = AppLanguage.entries.firstOrNull { it.code == prefs[Keys.LANGUAGE] } ?: AppLanguage.EN,
            themeMode = AppThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] } ?: AppThemeMode.SYSTEM,
            habitDiscreteMode = prefs[Keys.HABIT_DISCRETE] ?: false,
            habitPinCode = prefs[Keys.HABIT_PIN] ?: "",
            googleClientId = prefs[Keys.GOOGLE_CLIENT_ID] ?: "",
            googleAccountEmail = prefs[Keys.GOOGLE_EMAIL] ?: "",
            googleAccountName = prefs[Keys.GOOGLE_NAME] ?: "",
            lastSyncTimestamp = prefs[Keys.LAST_SYNC] ?: 0L,
            syncStatus = prefs[Keys.SYNC_STATUS] ?: "OFFLINE_READY",
            yenToEgpRate = prefs[Keys.YEN_RATE] ?: 0.33,
            targetWeightKg = prefs[Keys.TARGET_WEIGHT] ?: 72.0
        )
    }

    suspend fun setUserName(name: String) {
        context.dataStore.edit { it[Keys.USER_NAME] = name.ifBlank { "User" } }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setHabitDiscreteMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HABIT_DISCRETE] = enabled }
    }

    suspend fun setHabitPinCode(pin: String) {
        context.dataStore.edit { it[Keys.HABIT_PIN] = pin }
    }

    suspend fun setGoogleClientId(clientId: String) {
        context.dataStore.edit {
            it[Keys.GOOGLE_CLIENT_ID] = clientId.trim()
            if (clientId.isBlank()) {
                it[Keys.SYNC_STATUS] = "OFFLINE_READY"
            }
        }
    }

    suspend fun setGoogleAccount(email: String, name: String) {
        context.dataStore.edit {
            it[Keys.GOOGLE_EMAIL] = email
            it[Keys.GOOGLE_NAME] = name
            it[Keys.SYNC_STATUS] = if (email.isNotBlank()) "SIGNED_IN" else "OFFLINE_READY"
        }
    }

    suspend fun updateSyncState(timestamp: Long, status: String) {
        context.dataStore.edit {
            it[Keys.LAST_SYNC] = timestamp
            it[Keys.SYNC_STATUS] = status
        }
    }

    suspend fun setYenToEgpRate(rate: Double) {
        context.dataStore.edit { it[Keys.YEN_RATE] = rate }
    }

    suspend fun setTargetWeightKg(weight: Double) {
        context.dataStore.edit { it[Keys.TARGET_WEIGHT] = weight }
    }
}
