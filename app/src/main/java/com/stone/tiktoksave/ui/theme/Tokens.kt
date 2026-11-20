package com.stone.tiktoksave.ui.theme

import androidx.compose.ui.graphics.Color
import com.stone.tiktoksave.data.ThemeChoice

/**
  * The single table of colour tokens of the app. Screens only use MaterialTheme.colorScheme,
  * so no colour codes are scattered through the screens.
 */
object Brand {
    /** Deep yellow used as the background of the Yellow-white theme. */
    val Yellow = Color(0xFFF9A825)

    /** Dark brown in the same tone as the yellow: used for buttons and text on white, for enough contrast. */
    val YellowInk = Color(0xFF3B2A00)
}

data class Palette(
    val isDark: Boolean,
    val darkStatusIcons: Boolean,
    val background: Color,
    val onBackground: Color,
    val surface: Color,
    val onSurface: Color,
    val primary: Color,
    val onPrimary: Color,
    val outline: Color,
    val error: Color
)

object Palettes {
    /** White: light background, dark text. */
    private val White = Palette(
        isDark = false,
        darkStatusIcons = true,
        background = Color(0xFFFFFFFF),
        onBackground = Color(0xFF1B1B1B),
        surface = Color(0xFFF3F3F3),
        onSurface = Color(0xFF1B1B1B),
        primary = Color(0xFF1B1B1B),
        onPrimary = Color(0xFFFFFFFF),
        outline = Color(0xFFC8C8C8),
        error = Color(0xFFB3261E)
    )

    /** Black: dark background, light text. */
    private val Black = Palette(
        isDark = true,
        darkStatusIcons = false,
        background = Color(0xFF000000),
        onBackground = Color(0xFFF2F2F2),
        surface = Color(0xFF1C1C1C),
        onSurface = Color(0xFFF2F2F2),
        primary = Color(0xFFF2F2F2),
        onPrimary = Color(0xFF111111),
        outline = Color(0xFF5A5A5A),
        error = Color(0xFFFF8A80)
    )

    /** Yellow-white: yellow background, white text; white content cards, dark brown buttons with white text. */
    private val YellowWhite = Palette(
        isDark = false,
        darkStatusIcons = true,
        background = Brand.Yellow,
        onBackground = Color(0xFFFFFFFF),
        surface = Color(0xFFFFFFFF),
        onSurface = Brand.YellowInk,
        primary = Brand.YellowInk,
        onPrimary = Color(0xFFFFFFFF),
        outline = Brand.YellowInk,
        error = Color(0xFFB3261E)
    )

    fun of(choice: ThemeChoice): Palette = when (choice) {
        ThemeChoice.WHITE -> White
        ThemeChoice.BLACK -> Black
        ThemeChoice.YELLOW_WHITE -> YellowWhite
    }
}
