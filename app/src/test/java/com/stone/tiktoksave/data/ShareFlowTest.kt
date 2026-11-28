package com.stone.tiktoksave.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareFlowTest {

    @Test
    fun storedKeysMapToTheModes() {
        assertEquals(ShareMode.OPEN_APP, ShareMode.fromKey("A"))
        assertEquals(ShareMode.BACKGROUND, ShareMode.fromKey("B"))
        assertEquals(ShareMode.ASK, ShareMode.fromKey("ASK"))
    }

    @Test
    fun keysFromEarlierVersionsAreUnchanged() {
        // Existing installs keep their saved choice, so these keys must never change.
        assertEquals("A", ShareMode.OPEN_APP.key)
        assertEquals("B", ShareMode.BACKGROUND.key)
    }

    @Test
    fun missingOrUnknownKeysMeanNeverChosen() {
        assertNull(ShareMode.fromKey(null))
        assertNull(ShareMode.fromKey(""))
        assertNull(ShareMode.fromKey("X"))
    }

    @Test
    fun theFirstShareAsksOnceAndRemembers() {
        assertEquals(ShareFlow.Step.AskAndRemember, ShareFlow.next(null))
    }

    @Test
    fun askAgainAsksEveryTime() {
        assertEquals(ShareFlow.Step.AskOnly, ShareFlow.next(ShareMode.ASK))
    }

    @Test
    fun aSavedDefaultRunsWithoutAsking() {
        assertEquals(ShareFlow.Step.Run(ShareMode.OPEN_APP), ShareFlow.next(ShareMode.OPEN_APP))
        assertEquals(ShareFlow.Step.Run(ShareMode.BACKGROUND), ShareFlow.next(ShareMode.BACKGROUND))
    }

    @Test
    fun onlyTheVeryFirstAnswerIsSavedAsTheDefault() {
        assertTrue(ShareFlow.remembers(ShareFlow.Step.AskAndRemember))
        assertFalse(ShareFlow.remembers(ShareFlow.Step.AskOnly))
        assertFalse(ShareFlow.remembers(ShareFlow.Step.Run(ShareMode.OPEN_APP)))
    }

    @Test
    fun exactlyThreeModesExist() {
        assertEquals(3, ShareMode.entries.size)
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
