package com.stone.tiktoksave.i18n

/** Languages the app UI supports. [nativeName] is always shown in its own language. */
enum class AppLanguage(val code: String, val nativeName: String) {
    VI("vi", "Tiếng Việt"),
    EN("en", "English");

    companion object {
        fun fromCode(code: String?): AppLanguage? = entries.firstOrNull { it.code == code }
    }
}

object LanguagePolicy {
    /**
     * The language to use. A stored choice always wins. On the very first launch (nothing stored) the
     * system language is followed when it is Vietnamese; any other system language falls back to English.
     */
    fun resolve(storedCode: String?, systemLanguageCode: String): AppLanguage =
        AppLanguage.fromCode(storedCode)
            ?: if (systemLanguageCode.equals("vi", ignoreCase = true)) AppLanguage.VI else AppLanguage.EN
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
