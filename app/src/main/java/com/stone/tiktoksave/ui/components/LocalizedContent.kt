package com.stone.tiktoksave.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.stone.tiktoksave.data.SettingsRepository
import com.stone.tiktoksave.i18n.AppLanguage
import com.stone.tiktoksave.i18n.LanguagePolicy
import com.stone.tiktoksave.i18n.LocaleSupport
import kotlinx.coroutines.flow.map

/** The language currently applied to the UI. */
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.VI }

private data class LanguageState(val stored: AppLanguage?)

/**
 * Applies the chosen language to everything inside, instantly and without restarting: all
 * stringResource() calls below read from a context that uses that language. On the very first launch
 * the language follows the system (Vietnamese, otherwise English) and is then remembered.
 */
@Composable
fun LocalizedContent(settings: SettingsRepository, content: @Composable () -> Unit) {
    val base = LocalContext.current
    val flow = remember(settings) { settings.language.map { LanguageState(it) } }
    val state by flow.collectAsState(initial = null)
    val loaded = state
    if (loaded != null) {
        val systemCode = remember(base) { LocaleSupport.systemLanguageCode(base) }
        val language = LanguagePolicy.resolve(loaded.stored?.code, systemCode)
        LaunchedEffect(loaded.stored) {
            if (loaded.stored == null) settings.setLanguage(language)
        }
        val localized = remember(base, language) { LocaleSupport.wrap(base, language) }
        CompositionLocalProvider(
            LocalContext provides localized,
            LocalConfiguration provides localized.resources.configuration,
            LocalAppLanguage provides language,
            content = content
        )
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
