package com.stone.tiktoksave.ui.effects

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The expected numbers come from an independent calculation of the spec (CSS keyframes and JavaScript). */
class FallingModelTest {

    private val wing = Particle(leftPercent = 10f, topPercent = 20f, size = 20f, durationSeconds = 2f, delaySeconds = -1f, tiltDegrees = 0f)
    private val meteor = Particle(leftPercent = 50f, topPercent = 10f, size = 80f, durationSeconds = 1f, delaySeconds = -0.25f, tiltDegrees = 0f)

    @Test
    fun everythingFallsDownAndToTheRightAlongTheMinus30DegreeDiagonal() {
        assertEquals(0.5f, FallingModel.DIRECTION_X, 0.00001f)
        assertEquals(0.866025f, FallingModel.DIRECTION_Y, 0.00001f)
        assertEquals(1f, FallingModel.DIRECTION_X * FallingModel.DIRECTION_X + FallingModel.DIRECTION_Y * FallingModel.DIRECTION_Y, 0.00001f)
        assertEquals(900f, FallingModel.TRAVEL_END - FallingModel.TRAVEL_START, 0.001f)
    }

    @Test
    fun aWingMovesAsTheSpecSays() {
        val expected = listOf(
            Triple(0.0f, 205.000f, 398.468f), Triple(0.5f, 317.500f, 593.324f),
            Triple(1.9f, 182.500f, 359.497f), Triple(2.5f, 317.500f, 593.324f)
        )
        for ((t, x, y) in expected) {
            val (cx, cy) = FallingModel.wingCenter(wing, 400f, 600f, t)
            assertEquals("x at \$t", x, cx, 0.01f)
            assertEquals("y at \$t", y, cy, 0.01f)
        }
        assertEquals(310f, FallingModel.distance(FallingModel.progress(wing, 0f)), 0.001f)
    }

    @Test
    fun aMeteorMovesAsTheSpecSays() {
        val (x0, y0) = FallingModel.meteorCenter(meteor, 400f, 600f, 0f)
        assertEquals(243.500f, x0, 0.01f)
        assertEquals(173.612f, y0, 0.01f)
        val (x1, y1) = FallingModel.meteorCenter(meteor, 400f, 600f, 0.4f)
        assertEquals(423.500f, x1, 0.01f)
        assertEquals(485.381f, y1, 0.01f)
    }

    @Test
    fun aPieceRestartsWhenItsFallIsOver() {
        assertEquals(0f, FallingModel.progress(wing, 1f), 0.0001f)
        assertEquals(-140f, FallingModel.distance(FallingModel.progress(wing, 1f)), 0.001f)
        assertEquals(FallingModel.progress(wing, 0.5f), FallingModel.progress(wing, 2.5f), 0.0001f)
        assertEquals(FallingModel.progress(wing, 1.2f), FallingModel.progress(wing, 5.2f), 0.0001f)
    }

    @Test
    fun aPieceFadesInStaysAndFadesOut() {
        val expected = listOf(0f to 0f, 0.05f to 0.475f, 0.1f to 0.95f, 0.5f to 0.95f, 0.9f to 0.95f, 0.95f to 0.475f, 1f to 0f)
        for ((progress, opacity) in expected) {
            assertEquals("opacity at \$progress", opacity, FallingModel.opacity(progress), 0.0001f)
        }
    }

    @Test
    fun thereAre51WingsAnd30MeteorsWithinTheSpecRanges() {
        val wings = FallingModel.wings()
        val meteors = FallingModel.meteors()
        assertEquals(51, wings.size)
        assertEquals(30, meteors.size)
        assertTrue(wings.all { it.size in 18f..28f && it.durationSeconds in 1.35f..2.2f && it.delaySeconds in -2.2f..0f && it.tiltDegrees in -12f..12f })
        assertTrue(meteors.all { it.size in 55f..120f && it.durationSeconds in 0.65f..1.2f && it.delaySeconds in -1.5f..0f && it.tiltDegrees == 0f })
        assertTrue(wings.all { it.topPercent in -25f..60f })
    }

    @Test
    fun theFirstPiecesSpreadAcrossTheWidthLikeTheSpec() {
        for ((count, list) in listOf(51 to FallingModel.wings(), 30 to FallingModel.meteors())) {
            list.forEachIndexed { i, p ->
                val base = -35f + i.toFloat() / count * 145f
                assertTrue("piece \$i is within 4% of its slot", p.leftPercent in (base - 4f)..(base + 4f))
            }
        }
    }

    @Test
    fun theSameSeedGivesTheSameWingsAndAnotherSeedDoesNot() {
        assertEquals(FallingModel.wings(7), FallingModel.wings(7))
        assertTrue(FallingModel.wings(7) != FallingModel.wings(8))
    }

    @Test
    fun theWingDrawingAndColoursComeFromTheDesign() {
        assertEquals(32f, FallingModel.WING_VIEWBOX, 0.0001f)
        assertTrue(FallingModel.WING_PATH.startsWith("M27 5C19 5.5") && FallingModel.WING_PATH.endsWith("27 5Z"))
        assertEquals("M5 27.5C9.5 21 17 13 27 5", FallingModel.WING_HIGHLIGHT_PATH)
        assertEquals(listOf(0xFFFEF08AL, 0xFFFBBF24L, 0xFFD97706L), FallingModel.WING_GRADIENT_ARGB)
        assertEquals(0xFF93C5FDL, FallingModel.METEOR_MIDDLE_ARGB)
        assertEquals(2f, FallingModel.METEOR_WIDTH, 0.0001f)
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
