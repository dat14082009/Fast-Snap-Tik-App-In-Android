package com.stone.tiktoksave.download

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioSupportTest {

    @Test
    fun onlyAacCanBeCopiedIntoAnM4aFile() {
        assertTrue(AudioSupport.canCopyToM4a("audio/mp4a-latm"))
        assertTrue(AudioSupport.canCopyToM4a("AUDIO/MP4A-LATM"))
        assertFalse(AudioSupport.canCopyToM4a("audio/mpeg"))
        assertFalse(AudioSupport.canCopyToM4a("audio/opus"))
        assertFalse(AudioSupport.canCopyToM4a(null))
    }

    @Test
    fun theFirstAudioTrackIsFound() {
        assertEquals(1, AudioSupport.firstAudioTrack(listOf("video/avc", "audio/mp4a-latm")))
        assertEquals(0, AudioSupport.firstAudioTrack(listOf("audio/mpeg", "audio/mp4a-latm")))
        assertEquals(2, AudioSupport.firstAudioTrack(listOf(null, "video/hevc", "audio/mp4a-latm")))
    }

    @Test
    fun aVideoWithoutAudioHasNoTrack() {
        assertEquals(-1, AudioSupport.firstAudioTrack(listOf("video/avc")))
        assertEquals(-1, AudioSupport.firstAudioTrack(emptyList()))
    }

    @Test
    fun theOutputIsAnM4aFile() {
        assertEquals("m4a", AudioSupport.EXTENSION)
        assertEquals("audio/mp4", AudioSupport.MIME)
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
