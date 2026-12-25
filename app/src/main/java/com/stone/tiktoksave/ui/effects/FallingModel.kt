package com.stone.tiktoksave.ui.effects

import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

/** One falling piece: a golden wing (light design) or a comet streak (dark design). */
data class Particle(
    /** Position of the piece as percent of the field width and height (it starts above-left and falls down-right). */
    val leftPercent: Float,
    val topPercent: Float,
    /** A wing: its width and height in dp. A meteor: its length in dp (it is 2 dp wide). */
    val size: Float,
    val durationSeconds: Float,
    /** Negative: every piece starts part-way through its fall, so the screen is already full. */
    val delaySeconds: Float,
    /** A wing is tilted a little further, in degrees. */
    val tiltDegrees: Float
)

/**
 * The falling decorations of the light and dark loading designs (light_mode and dark_mode specs): 51 golden wings in the
 * light design, 30 comet streaks in the dark one. All pieces fall along the same diagonal (rotate -30 degrees, then move
 * along the rotated vertical), fade in, stay, and fade out. Pure Kotlin, so the numbers are unit-tested.
 */
object FallingModel {
    const val WING_COUNT = 51
    const val METEOR_COUNT = 30

    /** A piece moves along its own rotated vertical from -140 to 760 dp, 900 dp in total, in one cycle. */
    const val TRAVEL_START = -140f
    const val TRAVEL_END = 760f
    const val ANGLE_DEGREES = -30f

    /** Highest opacity of a piece, and the share of the cycle it takes to fade in and out. */
    const val MAX_OPACITY = 0.95f
    const val FADE_SHARE = 0.1f

    private val ANGLE_RADIANS = Math.toRadians(ANGLE_DEGREES.toDouble())

    /** Unit vector of the fall: rotate(-30deg) then translateY gives down and to the right. */
    val DIRECTION_X: Float = (-sin(ANGLE_RADIANS)).toFloat()
    val DIRECTION_Y: Float = cos(ANGLE_RADIANS).toFloat()

    /** The wing drawing, in a 32 x 32 box (copied from the design's SVG). */
    const val WING_VIEWBOX = 32f
    const val WING_PATH =
        "M27 5C19 5.5 11.5 10 7.5 17.5C5.5 21.2 4.8 25 5 27.5C8.5 24.5 13 22.8 17.8 21.5C14.5 20.8 12.5 19.8 " +
            "15.8 18.5C19.5 17 22.8 14.5 24.8 11.5C21.8 12.2 19.5 12.2 22.2 10.2C24.8 8.3 26.5 6.5 27 5Z"
    const val WING_HIGHLIGHT_PATH = "M5 27.5C9.5 21 17 13 27 5"
    val WING_GRADIENT_ARGB = listOf(0xFFFEF08AL, 0xFFFBBF24L, 0xFFD97706L)   // 0%, 50%, 100%
    const val WING_OUTLINE_ARGB = 0xFFF59E0BL
    const val WING_HIGHLIGHT_ARGB = 0xFFFEF08AL

    /** The colours of a comet streak: clear at the tail, light blue in the middle, white at the head. */
    const val METEOR_MIDDLE_ARGB = 0xFF93C5FDL
    const val METEOR_WIDTH = 2f

    /** Left edge spreads from -35% to 110% across the pieces, with a little random shift (spec: -35 + i/count * 145 +- 4). */
    private fun make(count: Int, seed: Int, size: (Random) -> Float, duration: (Random) -> Float, delay: (Random) -> Float, tilt: Boolean): List<Particle> {
        val random = Random(seed)
        return List(count) { i ->
            Particle(
                leftPercent = -35f + (i.toFloat() / count) * 145f + (random.nextFloat() * 8f - 4f),
                topPercent = -25f + random.nextFloat() * 85f,
                size = size(random),
                durationSeconds = duration(random),
                delaySeconds = -delay(random),
                tiltDegrees = if (tilt) random.nextFloat() * 24f - 12f else 0f
            )
        }
    }

    /** The 51 wings: 18 to 28 dp, one fall every 1.35 to 2.2 s. The same seed always gives the same wings. */
    fun wings(seed: Int = 7): List<Particle> =
        make(WING_COUNT, seed, { 18f + it.nextFloat() * 10f }, { 1.35f + it.nextFloat() * 0.85f }, { it.nextFloat() * 2.2f }, tilt = true)

    /** The 30 comet streaks: 55 to 120 dp long, one fall every 0.65 to 1.2 s. */
    fun meteors(seed: Int = 11): List<Particle> =
        make(METEOR_COUNT, seed, { 55f + it.nextFloat() * 65f }, { 0.65f + it.nextFloat() * 0.55f }, { it.nextFloat() * 1.5f }, tilt = false)

    /** Where a piece is in its fall at [seconds]: 0 at the start of a cycle, up to (but not including) 1. */
    fun progress(particle: Particle, seconds: Float): Float {
        val cycles = (seconds - particle.delaySeconds) / particle.durationSeconds
        return cycles - floor(cycles)
    }

    /** Distance travelled along the fall direction, in dp. */
    fun distance(progress: Float): Float = TRAVEL_START + (TRAVEL_END - TRAVEL_START) * progress

    /** 0 at the start, [MAX_OPACITY] from 10% to 90% of the fall, 0 again at the end. */
    fun opacity(progress: Float): Float = when {
        progress < FADE_SHARE -> MAX_OPACITY * progress / FADE_SHARE
        progress > 1f - FADE_SHARE -> MAX_OPACITY * (1f - progress) / FADE_SHARE
        else -> MAX_OPACITY
    }

    /** Centre of a wing in a field of the given size, in dp. */
    fun wingCenter(particle: Particle, fieldWidth: Float, fieldHeight: Float, seconds: Float): Pair<Float, Float> {
        val d = distance(progress(particle, seconds))
        return fieldWidth * particle.leftPercent / 100f + particle.size / 2f + DIRECTION_X * d to
            fieldHeight * particle.topPercent / 100f + particle.size / 2f + DIRECTION_Y * d
    }

    /** Centre of a meteor in a field of the given size, in dp (the piece is 2 wide and [Particle.size] long). */
    fun meteorCenter(particle: Particle, fieldWidth: Float, fieldHeight: Float, seconds: Float): Pair<Float, Float> {
        val d = distance(progress(particle, seconds))
        return fieldWidth * particle.leftPercent / 100f + METEOR_WIDTH / 2f + DIRECTION_X * d to
            fieldHeight * particle.topPercent / 100f + particle.size / 2f + DIRECTION_Y * d
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
