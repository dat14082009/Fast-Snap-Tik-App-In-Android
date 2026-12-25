package com.stone.tiktoksave.ui.effects

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The numbers come from an independent calculation of the design spec (CSS rules), for a 1000 x 2000 screen. */
class BlobGeometryTest {

    private val w = 1000f
    private val h = 2000f

    private fun check(index: Int, progress: Float, cx: Float, cy: Float, bw: Float, bh: Float) {
        val box = BlobGeometry.box(BlobGeometry.SPECS[index], w, h, progress)
        val label = "blob ${index + 1} at $progress"
        assertEquals("$label centre x", cx, box.centerX, 0.05f)
        assertEquals("$label centre y", cy, box.centerY, 0.05f)
        assertEquals("$label width", bw, box.width, 0.05f)
        assertEquals("$label height", bh, box.height, 0.05f)
    }

    @Test
    fun blobsStartWhereTheSpecPutsThem() {
        check(0, 0f, 201.0f, 454.0f, 1014.0f, 2028.0f)
        check(1, 0f, 851.0f, 558.0f, 1119.3f, 2238.6f)
        check(2, 0f, 220.5f, 1611.0f, 1105.0f, 2210.0f)
        check(3, 0f, 812.0f, 1624.0f, 1086.8f, 2173.6f)
    }

    @Test
    fun blobsEndTheirDriftWhereTheSpecPutsThem() {
        check(0, 1f, 525.48f, 961.0f, 1166.1f, 2332.2f)
        check(1, 1f, 488.56f, 1154.96f, 1012.7f, 2025.4f)
        check(2, 1f, 552.0f, 1036.4f, 1303.9f, 2607.8f)
        check(3, 1f, 535.36f, 1031.2f, 938.6f, 1877.2f)
    }

    @Test
    fun theMiddleOfTheDriftIsTheMiddleOfTheTwoEnds() {
        check(0, 0.5f, 363.24f, 707.5f, 1090.05f, 2180.1f)
        check(3, 0.5f, 673.68f, 1327.6f, 1012.7f, 2025.4f)
    }

    @Test
    fun progressOutsideZeroToOneIsClamped() {
        assertEquals(BlobGeometry.box(BlobGeometry.SPECS[0], w, h, 0f), BlobGeometry.box(BlobGeometry.SPECS[0], w, h, -3f))
        assertEquals(BlobGeometry.box(BlobGeometry.SPECS[0], w, h, 1f), BlobGeometry.box(BlobGeometry.SPECS[0], w, h, 7f))
    }

    @Test
    fun theFourColoursAndPeriodsMatchTheSpec() {
        assertEquals(listOf(0xFFBB00FFL, 0xFF0084FFL, 0xFF0011FFL, 0xFF00E1FFL), BlobGeometry.SPECS.map { it.colorArgb })
        assertEquals(listOf(20_000, 23_000, 18_000, 25_000), BlobGeometry.SPECS.map { it.periodMillis })
        assertEquals(0xFF1A1625L, BlobGeometry.BASE_COLOR_ARGB)
    }

    @Test
    fun theBlobsNeverRunInStep() {
        // Distinct periods keep the four blobs from lining up: no two periods share a simple ratio of 1.
        assertEquals(4, BlobGeometry.SPECS.map { it.periodMillis }.toSet().size)
    }

    @Test
    fun aBlobFadesSmoothlyToNothingAtItsOwnEdge() {
        val falloff = BlobGeometry.FALLOFF
        assertEquals(0f to 1f, falloff.first())
        assertEquals("no visible edge: fully transparent at the rim", 1f to 0f, falloff.last())
        assertEquals("positions ascend", falloff.map { it.first }, falloff.map { it.first }.sorted())
        assertTrue("opacity never grows outwards", falloff.zipWithNext().all { (a, b) -> b.second <= a.second })
        assertTrue(BlobGeometry.BLOB_OPACITY in 0.8f..0.9f)
    }

    @Test
    fun theGlassCardIsOpaqueEnoughForReadableText() {
        // Measured: at 40% the dark text keeps about 4.5:1 contrast on the darkest parts of the animation.
        assertTrue(GlassSpec.FILL_ALPHA >= 0.40f)
        assertTrue(GlassSpec.BORDER_ALPHA > GlassSpec.FILL_ALPHA)
    }

    @Test
    fun theSameBlobScalesWithTheScreen() {
        val small = BlobGeometry.box(BlobGeometry.SPECS[2], 500f, 1000f, 0.5f)
        val big = BlobGeometry.box(BlobGeometry.SPECS[2], 1000f, 2000f, 0.5f)
        assertEquals(big.centerX / 2, small.centerX, 0.05f)
        assertEquals(big.height / 2, small.height, 0.05f)
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
