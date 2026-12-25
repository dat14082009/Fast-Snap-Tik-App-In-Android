package com.stone.tiktoksave.ui.effects

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser

/**
 * The falling decorations behind the loading animation: golden wings in the light design, comet streaks in the dark
 * one. [seconds] is the animation clock, [fade] (0 to 1) fades the whole field in and out. Both are read only while
 * drawing, so the screen is never recomposed per frame. The numbers are in [FallingModel].
 */
@Composable
fun FallingParticles(light: Boolean, seconds: () -> Float, fade: State<Float>, modifier: Modifier = Modifier) {
    val particles = remember(light) { if (light) FallingModel.wings() else FallingModel.meteors() }
    val wing = remember { PathParser().parsePathString(FallingModel.WING_PATH).toPath() }
    val highlight = remember { PathParser().parsePathString(FallingModel.WING_HIGHLIGHT_PATH).toPath() }
    Canvas(modifier = modifier) {
        val strength = fade.value
        if (strength <= 0.01f) return@Canvas
        val t = seconds()
        val widthDp = size.width / density
        val heightDp = size.height / density
        particles.forEach { p ->
            val opacity = FallingModel.opacity(FallingModel.progress(p, t)) * strength
            if (opacity <= 0.01f) return@forEach
            if (light) {
                val (cx, cy) = FallingModel.wingCenter(p, widthDp, heightDp, t)
                drawWing(p, cx * density, cy * density, opacity, wing, highlight)
            } else {
                val (cx, cy) = FallingModel.meteorCenter(p, widthDp, heightDp, t)
                drawMeteor(p, cx * density, cy * density, opacity)
            }
        }
    }
}

/** A wing: its 32 x 32 drawing is moved to the centre, tilted and scaled to the wing's size. */
private fun DrawScope.drawWing(p: Particle, centerX: Float, centerY: Float, opacity: Float, wing: Path, highlight: Path) {
    val scale = p.size * density / FallingModel.WING_VIEWBOX
    withTransform({
        translate(centerX, centerY)
        rotate(FallingModel.ANGLE_DEGREES + p.tiltDegrees, pivot = Offset.Zero)
        scale(scale, scale, pivot = Offset.Zero)
        translate(-FallingModel.WING_VIEWBOX / 2, -FallingModel.WING_VIEWBOX / 2)
    }) {
        val outline = Color(FallingModel.WING_OUTLINE_ARGB)
        // A soft golden glow under the wing (the design's drop shadow).
        drawPath(wing, outline, alpha = opacity * 0.18f, style = Stroke(width = 5f, join = StrokeJoin.Round))
        val gradient = FallingModel.WING_GRADIENT_ARGB.map { Color(it) }
        drawPath(
            wing,
            Brush.linearGradient(
                colorStops = arrayOf(0f to gradient[0], 0.5f to gradient[1], 1f to gradient[2]),
                start = Offset(4f, 4f),
                end = Offset(28f, 28f)
            ),
            alpha = opacity,
            style = Fill
        )
        drawPath(wing, outline, alpha = opacity, style = Stroke(width = 0.8f))
        drawPath(
            highlight,
            Color(FallingModel.WING_HIGHLIGHT_ARGB),
            alpha = opacity,
            style = Stroke(width = 1.1f, cap = StrokeCap.Round)
        )
    }
}

/** A comet streak: clear at the tail, light blue in the middle, white at the head, with a soft glow around it. */
private fun DrawScope.drawMeteor(p: Particle, centerX: Float, centerY: Float, opacity: Float) {
    val half = p.size * density / 2f
    val tail = Offset(centerX - FallingModel.DIRECTION_X * half, centerY - FallingModel.DIRECTION_Y * half)
    val head = Offset(centerX + FallingModel.DIRECTION_X * half, centerY + FallingModel.DIRECTION_Y * half)
    val middle = Color(FallingModel.METEOR_MIDDLE_ARGB)
    drawLine(middle.copy(alpha = 0.3f), tail, head, strokeWidth = 4f * FallingModel.METEOR_WIDTH * density, cap = StrokeCap.Round, alpha = opacity)
    drawLine(
        brush = Brush.linearGradient(
            colorStops = arrayOf(0f to middle.copy(alpha = 0f), 0.55f to middle.copy(alpha = 0.85f), 1f to Color.White),
            start = tail,
            end = head
        ),
        start = tail,
        end = head,
        strokeWidth = FallingModel.METEOR_WIDTH * density,
        cap = StrokeCap.Round,
        alpha = opacity
    )
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
