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

class SettingsRepository(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme")
    private val shareModeKey = stringPreferencesKey("share_mode")
    private val logEnabledKey = booleanPreferencesKey("log_enabled")
    private val lastSeenVersionKey = intPreferencesKey("last_seen_version_code")
    private val languageKey = stringPreferencesKey("language")
    private val effectsKey = booleanPreferencesKey("advanced_effects")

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

    /** The "Advanced effects" switch (animated background and glass on the About screen); on by default. */
    val effectsEnabled: Flow<Boolean> = data.map { it[effectsKey] ?: true }

    suspend fun setEffectsEnabled(enabled: Boolean) {
        context.settingsStore.edit { it[effectsKey] = enabled }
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

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
