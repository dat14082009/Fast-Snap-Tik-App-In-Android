package com.stone.tiktoksave.data

/**
 * What happens when a link is shared to the app.
 * OPEN_APP (A): open the app and paste the link. BACKGROUND (B): download in the background.
 * ASK: ask on every share. The stored keys "A" and "B" are kept from earlier versions.
 */
enum class ShareMode(val key: String) {
    OPEN_APP("A"),
    BACKGROUND("B"),
    ASK("ASK");

    companion object {
        fun fromKey(key: String?): ShareMode? = entries.firstOrNull { it.key == key }
    }
}

/** Decides what a share does, from the stored setting. Pure logic so it can be unit-tested. */
object ShareFlow {

    sealed interface Step {
        /** Never chosen before: ask once and remember the answer as the default. */
        data object AskAndRemember : Step

        /** "Ask again" is selected: ask on every share and leave the setting untouched. */
        data object AskOnly : Step

        /** A default exists: run it without asking. */
        data class Run(val mode: ShareMode) : Step
    }

    fun next(stored: ShareMode?): Step = when (stored) {
        null -> Step.AskAndRemember
        ShareMode.ASK -> Step.AskOnly
        else -> Step.Run(stored)
    }

    /** Whether the answer given in the dialog becomes the new default. */
    fun remembers(step: Step): Boolean = step is Step.AskAndRemember
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
