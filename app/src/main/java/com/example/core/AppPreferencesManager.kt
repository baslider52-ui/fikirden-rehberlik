package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

enum class AppThemeMode(val label: String, val description: String) {
    LIGHT("Açık Tema", "Aydınlık ve ferah görünüm"),
    DARK("Koyu Tema", "Düşük ışıkta göz yormayan görünüm"),
    SYSTEM("Sistem Varsayılanı", "Cihaz ayarını otomatik takip eder");

    companion object {
        fun fromRaw(raw: String?): AppThemeMode =
            entries.firstOrNull { it.name == raw } ?: LIGHT
    }
}

data class AppPreferences(
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val examRemindersEnabled: Boolean = true,
    val aiConsentGranted: Boolean = false,
    val diagnosticLogsEnabled: Boolean = false,
    val languageCode: String = "tr"
)

private val Context.appPrefsStore by preferencesDataStore(name = "fikirden_app_prefs")
private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
private val KEY_EXAM_REMINDERS = booleanPreferencesKey("exam_reminders_enabled")
private val KEY_AI_CONSENT = booleanPreferencesKey("ai_explicit_consent_granted")
private val KEY_DIAGNOSTIC_LOGS = booleanPreferencesKey("diagnostic_logs_enabled")
private val KEY_LANGUAGE = stringPreferencesKey("language_code")

/**
 * Local DataStore manager for non-sensitive UI, reminder, and consent mirror preferences.
 * Never stores tokens, passwords, or raw personal records.
 */
object AppPreferencesManager {

    fun observe(context: Context): Flow<AppPreferences> =
        context.applicationContext.appPrefsStore.data.map { prefs ->
            AppPreferences(
                themeMode = AppThemeMode.fromRaw(prefs[KEY_THEME_MODE]),
                examRemindersEnabled = prefs[KEY_EXAM_REMINDERS] ?: true,
                aiConsentGranted = prefs[KEY_AI_CONSENT] ?: false,
                diagnosticLogsEnabled = prefs[KEY_DIAGNOSTIC_LOGS] ?: false,
                languageCode = prefs[KEY_LANGUAGE]?.takeIf { it == "tr" } ?: "tr"
            )
        }

    suspend fun current(context: Context): AppPreferences = observe(context).first()

    suspend fun setThemeMode(context: Context, mode: AppThemeMode) {
        context.applicationContext.appPrefsStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.name
        }
    }

    suspend fun setExamRemindersEnabled(context: Context, enabled: Boolean) {
        context.applicationContext.appPrefsStore.edit { prefs ->
            prefs[KEY_EXAM_REMINDERS] = enabled
        }
    }

    suspend fun setAiConsentGranted(context: Context, granted: Boolean) {
        context.applicationContext.appPrefsStore.edit { prefs ->
            prefs[KEY_AI_CONSENT] = granted
        }
    }

    suspend fun setDiagnosticLogsEnabled(context: Context, enabled: Boolean) {
        context.applicationContext.appPrefsStore.edit { prefs ->
            prefs[KEY_DIAGNOSTIC_LOGS] = enabled
        }
    }

    suspend fun clearAll(context: Context) {
        context.applicationContext.appPrefsStore.edit { it.clear() }
    }
}
