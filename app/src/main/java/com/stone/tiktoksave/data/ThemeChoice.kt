package com.stone.tiktoksave.data

/** The two color themes. Without a stored choice the app follows the system (light is White, dark is Black). */
enum class ThemeChoice(val key: String, val label: String) {
    WHITE("white", "White"),
    BLACK("black", "Black");

    companion object {
        /** Stored key of the Yellow-white theme, removed in 1.6.0: users who had it now get White. */
        const val REMOVED_YELLOW_WHITE_KEY = "yellow_white"

        fun fromKey(key: String?): ThemeChoice? = when (key) {
            REMOVED_YELLOW_WHITE_KEY -> WHITE
            else -> entries.firstOrNull { it.key == key }
        }
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
