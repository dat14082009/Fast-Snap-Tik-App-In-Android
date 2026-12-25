package com.stone.tiktoksave.ui.effects

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** The five steps of a download, in order. Each one is a ball that orbits and lights up when its step starts. */
enum class LoadingStep { PREPARING, EXTRACTING, DOWNLOADING, PROCESSING, DONE }

/** One orbiting ball: its colour, direction, speed (radians per second), start angle and orbit ring. */
data class BallSpec(
    val colorArgb: Long,
    val clockwise: Boolean,
    val speed: Float,
    val phase: Float,
    val outerRing: Boolean,
    val pillWidth: Float
)

/** Size and text of a ball while it morphs from a circle into a rounded label. */
data class PillShape(val width: Float, val height: Float, val radius: Float, val textAlpha: Float, val textScale: Float)

/**
 * The numbers of the loading animation, from the design spec (loading_animation_doc). Pure Kotlin with no Android or
 * Compose classes, so everything here is unit-tested. Lengths are in dp; time in seconds.
 *
 * The design has six steps; the app has five real stages, so five balls: three on the outer ring (clockwise) and two on
 * the inner ring (counter-clockwise).
 */
object LoadingModel {
    /**
     * What differs between the light and the dark design (loading_animation, light_mode and dark_mode specs): the
     * colour of a step that has not started, the core and its halo, and whether the balls glow in their own colour
     * (dark: neon) or throw a soft dark shadow (light).
     */
    data class Look(
        val neutralArgb: Long,
        val coreArgb: Long,
        val coreDoneArgb: Long,
        val coreGlowArgb: Long,
        val coreDoneGlowArgb: Long,
        val coreTextArgb: Long,
        val neonGlow: Boolean,
        val glowOffsetY: Float
    )

    /** Light: grey balls and core; the core turns gold when the job is done. Soft shadows, no neon. */
    val LIGHT = Look(
        neutralArgb = 0xFF94A3B8L,
        coreArgb = 0xFF94A3B8L,
        coreDoneArgb = 0xFFEAB308L,
        coreGlowArgb = 0x7364748BL,      // rgba(100, 116, 139, 0.45)
        coreDoneGlowArgb = 0x99EAB308L,  // rgba(234, 179, 8, 0.6)
        coreTextArgb = 0xFF0F172AL,
        neonGlow = false,
        glowOffsetY = 4f
    )

    /** Dark: a white core with a white halo, pale balls, and a neon glow in each ball's own colour. */
    val DARK = Look(
        neutralArgb = 0xFFE2E8F0L,
        coreArgb = 0xFFFFFFFFL,
        coreDoneArgb = 0xFFFFFFFFL,
        coreGlowArgb = 0xD9FFFFFFL,      // rgba(255, 255, 255, 0.85)
        coreDoneGlowArgb = 0xD9FFFFFFL,
        coreTextArgb = 0xFF0F172AL,
        neonGlow = true,
        glowOffsetY = 0f
    )

    /** A surface brighter than half is the light design (White theme); otherwise the dark one (Black theme). */
    fun lookFor(surfaceLuminance: Float): Look = if (surfaceLuminance > 0.5f) LIGHT else DARK

    /**
     * A halo is drawn as a few stacked, slightly larger copies that fade out: (extra size in dp, opacity). It looks like
     * a blurred glow or shadow and works on every Android version, unlike a real blur.
     */
    val HALO_LAYERS: List<Pair<Float, Float>> = listOf(3f to 0.18f, 6f to 0.12f, 9f to 0.07f, 12f to 0.03f)
    const val BALL_SIZE = 30f
    const val CORE_SIZE = 39f   // exactly 30% larger than a ball
    const val OUTER_RADIUS = 118f
    const val INNER_RADIUS = 66f

    val BALLS: List<BallSpec> = listOf(
        BallSpec(0xFFFF3B30L, clockwise = true, speed = 2.65f, phase = 0f, outerRing = true, pillWidth = 102f),
        BallSpec(0xFF34C759L, clockwise = true, speed = 2.65f, phase = (2 * PI / 3).toFloat(), outerRing = true, pillWidth = 104f),
        BallSpec(0xFF3B82F6L, clockwise = true, speed = 2.65f, phase = (4 * PI / 3).toFloat(), outerRing = true, pillWidth = 102f),
        BallSpec(0xFFA855F7L, clockwise = false, speed = 2.95f, phase = (PI / 3).toFloat(), outerRing = false, pillWidth = 146f),
        BallSpec(0xFFF59E0BL, clockwise = false, speed = 2.95f, phase = (4 * PI / 3).toFloat(), outerRing = false, pillWidth = 138f)
    )

    /** Where a ball is, relative to the centre, after [elapsedSeconds]. The radius wobbles a little, like the design. */
    fun position(ball: BallSpec, elapsedSeconds: Float): Pair<Float, Float> {
        val direction = if (ball.clockwise) 1f else -1f
        val theta = ball.phase + direction * ball.speed * max(0f, elapsedSeconds) - (PI / 2).toFloat()
        val radius = if (ball.outerRing) {
            OUTER_RADIUS + 4f * sin(3f * theta)
        } else {
            INNER_RADIUS + 3f * cos(3f * theta)
        }
        return cos(theta) * radius to sin(theta) * radius
    }

    /** The 5th-degree smoothstep: 0 at 0, 1 at 1, flat at both ends. */
    fun smootherStep(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return x * x * x * (x * (x * 6f - 15f) + 10f)
    }

    /** The shape of a ball for a [morph] value from 0 (circle) to 1 (full label); [targetWidth] is the label width. */
    fun pill(morph: Float, targetWidth: Float): PillShape {
        val full = min(1f, morph)
        val textAlpha = ((morph - 0.35f) / 0.55f).coerceIn(0f, 1f)
        return PillShape(
            width = BALL_SIZE + (targetWidth - BALL_SIZE) * morph,
            height = BALL_SIZE + 8f * full,
            radius = 15f - 4f * full,
            textAlpha = textAlpha,
            textScale = 0.82f + 0.18f * textAlpha
        )
    }

    /** Relative luminance (WCAG) of an 0xAARRGGBB colour. */
    fun luminance(colorArgb: Long): Double {
        fun channel(shift: Int): Double {
            val c = ((colorArgb shr shift) and 0xFF).toDouble() / 255.0
            return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }

    /** WCAG contrast ratio between two colours, from 1 (identical) to 21 (black on white). */
    fun contrast(a: Long, b: Long): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }

    /** True when dark text is easier to read than white text on this colour (the label of an awakened ball). */
    fun darkInkIsBetter(colorArgb: Long): Boolean {
        val l = luminance(colorArgb)
        val whiteContrast = 1.05 / (l + 0.05)
        val darkContrast = (l + 0.05) / (luminance(0xFF0F172AL) + 0.05)
        return darkContrast > whiteContrast
    }

    // ---------------------------------------------------------------- comet tails
    const val FRAME_SECONDS = 1f / 60f
    const val TAIL_MAX_LENGTH = 188f
    const val TAIL_SPEED_TO_LENGTH = 22.5f
    const val TAIL_HISTORY = 72
    const val TAIL_WIDTH = 22f

    /** One piece of a comet tail: from (x0, y0) to (x1, y1), fading from [alphaStart] to [alphaEnd], [width] dp wide. */
    data class TailSegment(
        val x0: Float, val y0: Float, val x1: Float, val y1: Float,
        val alphaStart: Float, val alphaEnd: Float, val width: Float
    )

    /**
     * The comet tail of a ball (loading_animation spec): its length follows its speed (at most [TAIL_MAX_LENGTH] dp), it
     * is cut from the recent path of the ball (the orbit is known exactly, so the path is sampled backwards in time) and it
     * fades and thins towards its end. [tailAlpha] (0 to 1) fades the whole tail in and out; it is empty at 0.
     */
    fun tail(ball: BallSpec, elapsedSeconds: Float, tailAlpha: Float): List<TailSegment> {
        val (cx, cy) = position(ball, elapsedSeconds)
        val (px, py) = position(ball, elapsedSeconds - FRAME_SECONDS)
        val speed = hypot(cx - px, cy - py)
        val allowed = min(TAIL_MAX_LENGTH, speed * TAIL_SPEED_TO_LENGTH) * tailAlpha
        if (allowed < 2.5f || elapsedSeconds < 2 * FRAME_SECONDS) return emptyList()

        val points = ArrayList<Pair<Float, Float>>()
        points += cx to cy
        var length = 0f
        for (i in 1 until TAIL_HISTORY) {
            val (x, y) = position(ball, elapsedSeconds - i * FRAME_SECONDS)
            val (lastX, lastY) = points.last()
            val step = hypot(x - lastX, y - lastY)
            if (step < 0.1f) continue
            if (length + step >= allowed) {
                val share = (allowed - length) / step
                points += (lastX + (x - lastX) * share) to (lastY + (y - lastY) * share)
                length = allowed
                break
            }
            points += x to y
            length += step
        }
        if (points.size < 2 || length <= 0f) return emptyList()

        val segments = ArrayList<TailSegment>()
        var drawn = 0f
        for (i in 0 until points.size - 1) {
            val (x0, y0) = points[i]
            val (x1, y1) = points[i + 1]
            val step = hypot(x1 - x0, y1 - y0)
            if (step < 0.05f) continue
            val start = drawn / length
            val end = min(1f, (drawn + step) / length)
            drawn += step
            segments += TailSegment(
                x0, y0, x1, y1,
                alphaStart = Math.pow((1f - start).toDouble(), 1.3).toFloat() * 0.92f * tailAlpha,
                alphaEnd = Math.pow((1f - end).toDouble(), 1.3).toFloat() * 0.92f * tailAlpha,
                width = max(2f, TAIL_WIDTH * (1f - start * 0.85f))
            )
        }
        return segments
    }

    // ---------------------------------------------------------------- intro: the core splits into the balls
    const val INTRO_STAGGER = 0.12f
    const val INTRO_DURATION = 0.9f

    /** 0 while ball [index] is still inside the core, 1 once it reached its orbit; balls leave one after another. */
    fun introProgress(index: Int, elapsedSeconds: Float): Float =
        smootherStep((elapsedSeconds - index * INTRO_STAGGER) / INTRO_DURATION)

    // ---------------------------------------------------------------- gooey (liquid merge) filter
    const val GOOEY_BLUR_DP = 10.5f
    const val GOOEY_ALPHA_SCALE = 26f
    const val GOOEY_ALPHA_OFFSET = -11f
    const val GOOEY_MIN_SDK = 31

    /** The liquid merge needs RenderEffect, which exists from Android 12 (API 31). Older phones keep separate balls. */
    fun supportsGooey(sdkInt: Int): Boolean = sdkInt >= GOOEY_MIN_SDK

    /**
     * The Android colour matrix of the gooey filter: colours stay as they are and alpha becomes
     * scale * alpha + offset, so after a blur the soft edges snap back to a sharp merged shape. (The offset of an Android
     * matrix is in 0 to 255 units, hence the times 255.)
     */
    fun gooeyColorMatrix(): FloatArray = floatArrayOf(
        1f, 0f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f, 0f,
        0f, 0f, 1f, 0f, 0f,
        0f, 0f, 0f, GOOEY_ALPHA_SCALE, GOOEY_ALPHA_OFFSET * 255f
    )

    /** Percent of the whole job at the start of each step; DONE is 100. */
    private val STEP_START = intArrayOf(0, 10, 30, 90, 100)

    /**
     * The overall progress for a step and the real progress inside it. Downloading is the long part (30 to 90), so its
     * own 0 to 100 moves the whole bar. An unknown [stepPercent] (negative) counts as the start of the step.
     */
    fun overallPercent(step: LoadingStep, stepPercent: Int): Int {
        val index = step.ordinal
        if (step == LoadingStep.DONE) return 100
        val start = STEP_START[index]
        val span = STEP_START[index + 1] - start
        val inside = stepPercent.coerceIn(0, 100)
        return start + span * inside / 100
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
