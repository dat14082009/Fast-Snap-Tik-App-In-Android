package com.stone.tiktoksave.ui.effects

import android.app.Activity
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/** Whether the "Advanced effects" setting is on. Provided once for the whole UI by ThemedContent. */
val LocalAdvancedEffects = staticCompositionLocalOf { true }

/**
 * False when the user turned animations off in the system settings (Remove animations / animation scale 0).
 * The effects then show a still picture instead of moving.
 */
@Composable
fun rememberSystemAnimationsEnabled(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember { Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f }
}

/**
 * Forces light (white) or dark status bar icons while this is in the composition, and puts the previous
 * choice back afterwards. The liquid screens are always dark, whatever the app theme is.
 */
@Composable
fun StatusBarIcons(light: Boolean) {
    val view = LocalView.current
    DisposableEffect(light) {
        val window = (view.context as? Activity)?.window
        if (window == null) {
            onDispose { }
        } else {
            val controller = WindowCompat.getInsetsController(window, view)
            val previous = controller.isAppearanceLightStatusBars
            controller.isAppearanceLightStatusBars = !light
            onDispose { controller.isAppearanceLightStatusBars = previous }
        }
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
