package com.stone.tiktoksave.ui.effects

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.runtime.State
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer

/** CSS "ease-in-out": cubic-bezier(0.42, 0, 0.58, 1). */
private val EaseInOutCss = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)

/**
 * The liquid mesh gradient: four big soft colour blobs on a dark violet base, blended with Screen so the
 * places where they overlap glow. The blobs drift back and forth (alternate), each with its own period.
 * [animate] = false draws one still frame (used when system animations are off).
 */
@Composable
fun LiquidBackground(modifier: Modifier = Modifier, animate: Boolean = true) {
    val transition = rememberInfiniteTransition(label = "liquid")
    val progress: List<State<Float>> = BlobGeometry.SPECS.mapIndexed { index, spec ->
        if (animate) {
            transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = spec.periodMillis, easing = EaseInOutCss),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "blob$index"
            )
        } else {
            remember { mutableStateOf(0.35f) }
        }
    }
    // Offscreen layer: the Screen blend mixes the blobs with the base colour drawn just before them.
    Canvas(modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
        drawRect(Color(BlobGeometry.BASE_COLOR_ARGB))
        BlobGeometry.SPECS.forEachIndexed { index, spec ->
            val box = BlobGeometry.box(spec, size.width, size.height, progress[index].value)
            val color = Color(spec.colorArgb)
            val center = Offset(box.centerX, box.centerY)
            val radius = box.width / 2
            // A circle drawn in a vertically stretched space is an ellipse with a smooth, elliptical gradient.
            withTransform({ scale(scaleX = 1f, scaleY = box.height / box.width, pivot = center) }) {
                drawCircle(
                    brush = Brush.radialGradient(
                        // Every stop keeps the blob's hue and only changes the opacity (fading to black would darken the edge).
                        colorStops = BlobGeometry.FALLOFF
                            .map { (position, opacity) -> position to color.copy(alpha = opacity * BlobGeometry.BLOB_OPACITY) }
                            .toTypedArray(),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center,
                    blendMode = BlendMode.Screen
                )
            }
        }
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
