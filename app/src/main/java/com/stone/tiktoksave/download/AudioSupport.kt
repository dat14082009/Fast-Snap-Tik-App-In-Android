package com.stone.tiktoksave.download

/** Pure rules for taking the audio out of a downloaded video (no Android classes, so it is unit-testable). */
object AudioSupport {
    const val AAC_MIME = "audio/mp4a-latm"

    /** Output file type: the AAC track is copied as it is into an .m4a file. */
    const val EXTENSION = "m4a"
    const val MIME = "audio/mp4"

    /** AAC can be copied into an .m4a container without re-encoding; any other codec cannot. */
    fun canCopyToM4a(mime: String?): Boolean = mime.equals(AAC_MIME, ignoreCase = true)

    /** Index of the first audio track, given the MIME type of every track; -1 when there is none. */
    fun firstAudioTrack(mimes: List<String?>): Int =
        mimes.indexOfFirst { it?.startsWith("audio/", ignoreCase = true) == true }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
