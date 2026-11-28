package com.stone.tiktoksave.i18n

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import java.util.Locale

/** Helpers to read string resources in the app's own language instead of the system one. */
object LocaleSupport {

    /**
     * A context whose resources use [language]. It is a [ContextWrapper], so everything else still
     * delegates to [base] (and it can still be unwrapped to the Activity, which Compose relies on).
     */
    fun wrap(base: Context, language: AppLanguage): Context {
        val locale = locale(language)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        val localizedResources = base.createConfigurationContext(config).resources
        return object : ContextWrapper(base) {
            override fun getResources(): Resources = localizedResources
        }
    }

    fun locale(language: AppLanguage): Locale = Locale.forLanguageTag(language.code)

    /** Language code of the device (not of the app), for example "vi" or "en". */
    fun systemLanguageCode(base: Context): String = base.resources.configuration.locales[0].language
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
