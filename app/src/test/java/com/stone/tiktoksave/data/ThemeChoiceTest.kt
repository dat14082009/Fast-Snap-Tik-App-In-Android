package com.stone.tiktoksave.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ThemeChoiceTest {

    @Test
    fun onlyWhiteAndBlackRemain() {
        assertEquals(listOf(ThemeChoice.WHITE, ThemeChoice.BLACK), ThemeChoice.entries)
        assertEquals(listOf("white", "black"), ThemeChoice.entries.map { it.key })
    }

    @Test
    fun storedKeysMapBackToTheirTheme() {
        assertEquals(ThemeChoice.WHITE, ThemeChoice.fromKey("white"))
        assertEquals(ThemeChoice.BLACK, ThemeChoice.fromKey("black"))
    }

    @Test
    fun usersOfTheRemovedYellowWhiteThemeGetWhite() {
        assertEquals(ThemeChoice.WHITE, ThemeChoice.fromKey("yellow_white"))
        assertEquals("yellow_white", ThemeChoice.REMOVED_YELLOW_WHITE_KEY)
    }

    @Test
    fun missingOrUnknownKeysMeanFollowTheSystem() {
        assertNull(ThemeChoice.fromKey(null))
        assertNull(ThemeChoice.fromKey(""))
        assertNull(ThemeChoice.fromKey("pink"))
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
