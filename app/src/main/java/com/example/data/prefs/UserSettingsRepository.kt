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
    val activeUserUid: String = "",
    val skippedAuthOffline: Boolean = false,
    val userName: String = "",
    val language: AppLanguage = AppLanguage.EN,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val habitDiscreteMode: Boolean = false,
    val habitPinCode: String = "",
    val googleAccountEmail: String = "",
    val googleAccountName: String = "",
    val lastSyncTimestamp: Long = 0L,
    val syncStatus: String = "OFFLINE", // SYNCED, SYNCING, OFFLINE, ERROR
    val yenToEgpRate: Double = 0.33,
    val targetWeightKg: Double = 70.0,
    val defaultCurrency: String = "EGP",
    val customHabitTypesJson: String = DEFAULT_CUSTOM_HABIT_TYPES_JSON,
    val hiddenBuiltinTrackersJson: String = "[]"
) {
    fun customHabitTypes(): List<String> = parseJsonStringList(customHabitTypesJson)
        .ifEmpty { DEFAULT_CUSTOM_HABIT_TYPES }

    fun hiddenBuiltinTrackers(): Set<String> = parseJsonStringList(hiddenBuiltinTrackersJson).toSet()

    companion object {
        val DEFAULT_CUSTOM_HABIT_TYPES = listOf("Hentai", "Regular Porn", "Masturbation")
        const val DEFAULT_CUSTOM_HABIT_TYPES_JSON = "[\"Hentai\",\"Regular Porn\",\"Masturbation\"]"

        fun parseJsonStringList(json: String): List<String> {
            return runCatching {
                val arr = org.json.JSONArray(json)
                buildList {
                    for (i in 0 until arr.length()) {
                        val v = arr.optString(i).trim()
                        if (v.isNotBlank() && !contains(v)) add(v)
                    }
                }
            }.getOrDefault(emptyList())
        }

        fun encodeJsonStringList(items: List<String>): String {
            val arr = org.json.JSONArray()
            items.map { it.trim() }.filter { it.isNotBlank() }.distinct().forEach { arr.put(it) }
            return arr.toString()
        }
    }
}

class UserSettingsRepository(private val context: Context) {
    private object Keys {
        val ACTIVE_USER_UID = stringPreferencesKey("active_user_uid")
        val SKIPPED_AUTH_OFFLINE = booleanPreferencesKey("skipped_auth_offline")
        val USER_NAME = stringPreferencesKey("user_name")
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HABIT_DISCRETE = booleanPreferencesKey("habit_discrete")
        val HABIT_PIN = stringPreferencesKey("habit_pin")
        val GOOGLE_EMAIL = stringPreferencesKey("google_email")
        val GOOGLE_NAME = stringPreferencesKey("google_name")
        val LAST_SYNC = longPreferencesKey("last_sync")
        val SYNC_STATUS = stringPreferencesKey("sync_status")
        val YEN_RATE = doublePreferencesKey("yen_rate")
        val TARGET_WEIGHT = doublePreferencesKey("target_weight")
        val DEFAULT_CURRENCY = stringPreferencesKey("default_currency")
        val CUSTOM_HABIT_TYPES = stringPreferencesKey("custom_habit_types")
        val HIDDEN_BUILTIN_TRACKERS = stringPreferencesKey("hidden_builtin_trackers")
    }

    val settings: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            activeUserUid = prefs[Keys.ACTIVE_USER_UID] ?: "",
            skippedAuthOffline = prefs[Keys.SKIPPED_AUTH_OFFLINE] ?: false,
            userName = prefs[Keys.USER_NAME] ?: "",
            language = AppLanguage.entries.firstOrNull { it.code == prefs[Keys.LANGUAGE] } ?: AppLanguage.EN,
            themeMode = AppThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] } ?: AppThemeMode.SYSTEM,
            habitDiscreteMode = prefs[Keys.HABIT_DISCRETE] ?: false,
            habitPinCode = prefs[Keys.HABIT_PIN] ?: "",
            googleAccountEmail = prefs[Keys.GOOGLE_EMAIL] ?: "",
            googleAccountName = prefs[Keys.GOOGLE_NAME] ?: "",
            lastSyncTimestamp = prefs[Keys.LAST_SYNC] ?: 0L,
            syncStatus = prefs[Keys.SYNC_STATUS] ?: if ((prefs[Keys.ACTIVE_USER_UID] ?: "").isBlank()) "OFFLINE" else "SYNCED",
            yenToEgpRate = prefs[Keys.YEN_RATE] ?: 0.33,
            targetWeightKg = prefs[Keys.TARGET_WEIGHT] ?: 70.0,
            defaultCurrency = prefs[Keys.DEFAULT_CURRENCY]?.takeIf { it.isNotBlank() } ?: "EGP",
            customHabitTypesJson = prefs[Keys.CUSTOM_HABIT_TYPES] ?: UserSettings.DEFAULT_CUSTOM_HABIT_TYPES_JSON,
            hiddenBuiltinTrackersJson = prefs[Keys.HIDDEN_BUILTIN_TRACKERS] ?: "[]"
        )
    }

    suspend fun setSkippedAuthOffline(skipped: Boolean) {
        context.dataStore.edit {
            it[Keys.SKIPPED_AUTH_OFFLINE] = skipped
            if (skipped && (it[Keys.ACTIVE_USER_UID] ?: "").isBlank()) {
                it[Keys.SYNC_STATUS] = "OFFLINE"
            }
        }
    }

    suspend fun setActiveUserProfile(uid: String, email: String, displayName: String) {
        context.dataStore.edit {
            val previousUid = it[Keys.ACTIVE_USER_UID] ?: ""
            it[Keys.ACTIVE_USER_UID] = uid
            it[Keys.SKIPPED_AUTH_OFFLINE] = false
            it[Keys.GOOGLE_EMAIL] = email
            it[Keys.GOOGLE_NAME] = displayName
            val switchingAccounts = previousUid.isNotBlank() && previousUid != uid
            if (switchingAccounts || (it[Keys.USER_NAME].isNullOrBlank() && (displayName.isNotBlank() || email.isNotBlank()))) {
                it[Keys.USER_NAME] = displayName.ifBlank { email.substringBefore("@") }
            }
            if (switchingAccounts) {
                it[Keys.HABIT_PIN] = ""
                it[Keys.HABIT_DISCRETE] = false
                it[Keys.LAST_SYNC] = 0L
            }
            it[Keys.SYNC_STATUS] = "SYNCED"
        }
    }

    suspend fun clearSessionOnSignOut() {
        context.dataStore.edit {
            it[Keys.ACTIVE_USER_UID] = ""
            it[Keys.SKIPPED_AUTH_OFFLINE] = false
            it[Keys.GOOGLE_EMAIL] = ""
            it[Keys.GOOGLE_NAME] = ""
            it[Keys.LAST_SYNC] = 0L
            it[Keys.SYNC_STATUS] = "OFFLINE"
        }
    }

    suspend fun setUserName(name: String) {
        context.dataStore.edit { it[Keys.USER_NAME] = name }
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

    suspend fun setDefaultCurrency(currency: String) {
        context.dataStore.edit { it[Keys.DEFAULT_CURRENCY] = currency.trim().ifBlank { "EGP" } }
    }

    suspend fun setCustomHabitTypes(types: List<String>) {
        context.dataStore.edit { it[Keys.CUSTOM_HABIT_TYPES] = UserSettings.encodeJsonStringList(types) }
    }

    suspend fun setHiddenBuiltinTrackers(trackerIds: List<String>) {
        context.dataStore.edit { it[Keys.HIDDEN_BUILTIN_TRACKERS] = UserSettings.encodeJsonStringList(trackerIds) }
    }
}
