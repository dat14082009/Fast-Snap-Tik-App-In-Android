package com.stone.tiktoksave.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.stone.tiktoksave.i18n.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

enum class ThemeChoice(val key: String, val label: String) {
    WHITE("white", "White"),
    BLACK("black", "Black"),
    YELLOW_WHITE("yellow_white", "Yellow-white");

    companion object {
        fun fromKey(key: String?): ThemeChoice? = entries.firstOrNull { it.key == key }
    }
}

class SettingsRepository(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme")
    private val shareModeKey = stringPreferencesKey("share_mode")
    private val logEnabledKey = booleanPreferencesKey("log_enabled")
    private val lastSeenVersionKey = intPreferencesKey("last_seen_version_code")
    private val languageKey = stringPreferencesKey("language")

    private val data: Flow<Preferences> = context.settingsStore.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    /** null = not chosen yet, follow the system theme. */
    val theme: Flow<ThemeChoice?> = data.map { ThemeChoice.fromKey(it[themeKey]) }

    /** null = never chosen: the first share asks once and remembers the answer. */
    val shareMode: Flow<ShareMode?> = data.map { ShareMode.fromKey(it[shareModeKey]) }

    /** Logging switch, on by default. */
    val logEnabled: Flow<Boolean> = data.map { it[logEnabledKey] ?: true }

    /** Version code the user last saw the update notice for; null if never stored. */
    val lastSeenVersionCode: Flow<Int?> = data.map { it[lastSeenVersionKey] }

    /** null = first launch, not stored yet: see LanguagePolicy. */
    val language: Flow<AppLanguage?> = data.map { AppLanguage.fromCode(it[languageKey]) }

    suspend fun setLanguage(language: AppLanguage) {
        context.settingsStore.edit { it[languageKey] = language.code }
    }

    suspend fun setLogEnabled(enabled: Boolean) {
        context.settingsStore.edit { it[logEnabledKey] = enabled }
    }

    suspend fun setLastSeenVersionCode(code: Int) {
        context.settingsStore.edit { it[lastSeenVersionKey] = code }
    }

    suspend fun setTheme(choice: ThemeChoice) {
        context.settingsStore.edit { it[themeKey] = choice.key }
    }

    suspend fun setShareMode(mode: ShareMode) {
        context.settingsStore.edit { it[shareModeKey] = mode.key }
    }
}
