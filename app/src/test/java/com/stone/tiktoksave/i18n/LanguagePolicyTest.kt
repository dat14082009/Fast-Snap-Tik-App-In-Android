package com.stone.tiktoksave.i18n

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LanguagePolicyTest {

    @Test
    fun theAppOffersExactlyVietnameseAndEnglish() {
        assertEquals(listOf(AppLanguage.VI, AppLanguage.EN), AppLanguage.entries)
        assertEquals("vi", AppLanguage.VI.code)
        assertEquals("en", AppLanguage.EN.code)
        assertEquals("Tiếng Việt", AppLanguage.VI.nativeName)
        assertEquals("English", AppLanguage.EN.nativeName)
    }

    @Test
    fun aStoredChoiceAlwaysWinsOverTheSystemLanguage() {
        assertEquals(AppLanguage.VI, LanguagePolicy.resolve("vi", "en"))
        assertEquals(AppLanguage.EN, LanguagePolicy.resolve("en", "vi"))
        assertEquals(AppLanguage.EN, LanguagePolicy.resolve("en", "fr"))
    }

    @Test
    fun theFirstLaunchFollowsTheSystemWhenItIsVietnamese() {
        assertEquals(AppLanguage.VI, LanguagePolicy.resolve(null, "vi"))
        assertEquals(AppLanguage.VI, LanguagePolicy.resolve(null, "VI"))
    }

    @Test
    fun theFirstLaunchDefaultsToEnglishForAnyOtherSystemLanguage() {
        for (system in listOf("en", "fr", "ja", "zh", "de", "es", "th", "")) {
            assertEquals("system language '$system'", AppLanguage.EN, LanguagePolicy.resolve(null, system))
        }
    }

    @Test
    fun anUnknownStoredCodeIsTreatedLikeNothingStored() {
        assertNull(AppLanguage.fromCode("fr"))
        assertNull(AppLanguage.fromCode(null))
        assertEquals(AppLanguage.EN, LanguagePolicy.resolve("fr", "en"))
        assertEquals(AppLanguage.VI, LanguagePolicy.resolve("fr", "vi"))
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
