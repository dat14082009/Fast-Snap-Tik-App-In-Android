package com.stone.tiktoksave.ui.effects

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The expected numbers come from an independent calculation of the spec formulas (JS getBallTargetPosition and the pill morph). */
class LoadingModelTest {

    private fun check(index: Int, t: Float, x: Float, y: Float) {
        val (px, py) = LoadingModel.position(LoadingModel.BALLS[index], t)
        assertEquals("ball \${index + 1} x at \$t", x, px, 0.01f)
        assertEquals("ball \${index + 1} y at \$t", y, py, 0.01f)
    }

    @Test
    fun ballsStartWhereTheSpecPutsThem() {
        val expected = listOf(0.0f to -122.0f, 105.655f to 61.0f, -105.655f to 61.0f, 57.158f to -33.0f, -57.158f to 33.0f)
        expected.forEachIndexed { index, (x, y) -> check(index, 0f, x, y) }
    }

    @Test
    fun ballsMoveAlongTheirRingsAsTheSpecSays() {
        val at1 = listOf(55.519f to 103.689f, -117.556f to -3.764f, 62.038f to -99.925f, -60.854f to 20.98f, 63.938f to -22.044f)
        val at25 = listOf(40.249f to -113.128f, 77.848f to 91.421f, -118.096f to 21.708f, -2.962f to -66.334f, 2.926f to 65.534f)
        at1.forEachIndexed { index, (x, y) -> check(index, 1f, x, y) }
        at25.forEachIndexed { index, (x, y) -> check(index, 2.5f, x, y) }
    }

    @Test
    fun negativeTimeIsTheSameAsTheStart() {
        assertEquals(LoadingModel.position(LoadingModel.BALLS[0], 0f), LoadingModel.position(LoadingModel.BALLS[0], -5f))
    }

    @Test
    fun threeBallsRunClockwiseOnTheOuterRingAndTwoCounterClockwiseOnTheInnerRing() {
        assertEquals(5, LoadingModel.BALLS.size)
        assertEquals(listOf(true, true, true, false, false), LoadingModel.BALLS.map { it.clockwise })
        assertEquals(listOf(true, true, true, false, false), LoadingModel.BALLS.map { it.outerRing })
        assertEquals(5, LoadingModel.BALLS.map { it.colorArgb }.toSet().size)
    }

    @Test
    fun ballsOnTheSameRingStayEquallyApart() {
        val outer = LoadingModel.BALLS.filter { it.outerRing }.map { it.phase }
        assertEquals(outer[1] - outer[0], outer[2] - outer[1], 0.0001f)
        val inner = LoadingModel.BALLS.filter { !it.outerRing }.map { it.phase }
        assertEquals(Math.PI.toFloat(), inner[1] - inner[0], 0.0001f)
    }

    @Test
    fun ballsOnDifferentRingsNeverTouch() {
        // The rings are 52dp apart (wobble included at most 7dp) and a ball is 30dp wide, so they never meet.
        val gap = LoadingModel.OUTER_RADIUS - LoadingModel.INNER_RADIUS
        assertTrue(gap - 7f > LoadingModel.BALL_SIZE + 8f)
    }

    @Test
    fun theCoreIsThirtyPercentLargerThanABall() {
        assertEquals(LoadingModel.BALL_SIZE * 1.3f, LoadingModel.CORE_SIZE, 0.001f)
    }

    @Test
    fun theMorphIntoALabelFollowsTheSpec() {
        val circle = LoadingModel.pill(0f, 102f)
        assertEquals(PillShape(30f, 30f, 15f, 0f, 0.82f), circle)
        val half = LoadingModel.pill(0.5f, 102f)
        assertEquals(66.0f, half.width, 0.001f)
        assertEquals(34.0f, half.height, 0.001f)
        assertEquals(13.0f, half.radius, 0.001f)
        assertEquals(0.273f, half.textAlpha, 0.001f)
        assertEquals(0.869f, half.textScale, 0.001f)
        val full = LoadingModel.pill(1f, 102f)
        assertEquals(PillShape(102f, 38f, 11f, 1f, 1f), full)
    }

    @Test
    fun theTextAppearsOnlyOnceTheLabelIsWideEnough() {
        assertEquals(0f, LoadingModel.pill(0.35f, 102f).textAlpha, 0.0001f)
        assertEquals(1f, LoadingModel.pill(0.9f, 102f).textAlpha, 0.0001f)
    }

    @Test
    fun smootherStepIsFlatAtTheEndsAndSymmetric() {
        assertEquals(0f, LoadingModel.smootherStep(0f), 0.0001f)
        assertEquals(1f, LoadingModel.smootherStep(1f), 0.0001f)
        assertEquals(0.5f, LoadingModel.smootherStep(0.5f), 0.0001f)
        assertEquals(0.1035f, LoadingModel.smootherStep(0.25f), 0.0001f)
        assertEquals(0.8965f, LoadingModel.smootherStep(0.75f), 0.0001f)
        assertEquals(0f, LoadingModel.smootherStep(-1f), 0.0001f)
        assertEquals(1f, LoadingModel.smootherStep(2f), 0.0001f)
    }

    @Test
    fun overallProgressFollowsTheRealStages() {
        assertEquals(0, LoadingModel.overallPercent(LoadingStep.PREPARING, 0))
        assertEquals(10, LoadingModel.overallPercent(LoadingStep.EXTRACTING, 0))
        assertEquals(30, LoadingModel.overallPercent(LoadingStep.DOWNLOADING, 0))
        assertEquals(60, LoadingModel.overallPercent(LoadingStep.DOWNLOADING, 50))
        assertEquals(90, LoadingModel.overallPercent(LoadingStep.DOWNLOADING, 100))
        assertEquals(90, LoadingModel.overallPercent(LoadingStep.PROCESSING, 0))
        assertEquals(100, LoadingModel.overallPercent(LoadingStep.DONE, 0))
    }

    @Test
    fun anUnknownStepPercentCountsAsTheStartOfTheStep() {
        assertEquals(30, LoadingModel.overallPercent(LoadingStep.DOWNLOADING, -1))
        assertEquals(90, LoadingModel.overallPercent(LoadingStep.DOWNLOADING, 400))
    }

    @Test
    fun theLabelInkIsWhicheverIsEasierToReadOnTheBallColour() {
        // Measured contrast (WCAG): white on amber is about 2:1, dark on amber about 8:1.
        assertTrue(LoadingModel.darkInkIsBetter(0xFFF59E0BL))
        assertTrue(LoadingModel.darkInkIsBetter(0xFF34C759L))
        assertTrue(!LoadingModel.darkInkIsBetter(0xFF1E3A8AL))
        assertTrue(!LoadingModel.darkInkIsBetter(0xFF000000L))
        assertTrue(LoadingModel.darkInkIsBetter(LoadingModel.DARK.neutralArgb))
        assertEquals(1.0, LoadingModel.luminance(0xFFFFFFFFL), 0.0001)
        assertEquals(0.0, LoadingModel.luminance(0xFF000000L), 0.0001)
    }

    @Test
    fun stepsThatHaveNotStartedStayVisibleOnBothBackgrounds() {
        // Measured with the near-white and near-black backgrounds of the light and dark themes.
        assertTrue(LoadingModel.contrast(LoadingModel.LIGHT.neutralArgb, 0xFFF8FAFCL) >= 2.0)
        assertTrue(LoadingModel.contrast(LoadingModel.DARK.neutralArgb, 0xFF121216L) >= 10.0)
        // The light grey would be too dim on a dark background, which is why there are two greys.
        assertTrue(LoadingModel.contrast(LoadingModel.LIGHT.neutralArgb, 0xFF121216L) < LoadingModel.contrast(LoadingModel.DARK.neutralArgb, 0xFF121216L))
        assertEquals(21.0, LoadingModel.contrast(0xFFFFFFFFL, 0xFF000000L), 0.0001)
        assertEquals(1.0, LoadingModel.contrast(0xFF123456L, 0xFF123456L), 0.0001)
    }

    @Test
    fun theLightDesignHasAGreyCoreThatTurnsGoldWhenDone() {
        val light = LoadingModel.LIGHT
        assertEquals(0xFF94A3B8L, light.neutralArgb)
        assertEquals(0xFF94A3B8L, light.coreArgb)
        assertEquals(0xFFEAB308L, light.coreDoneArgb)
        assertTrue(!light.neonGlow)
        assertEquals(4f, light.glowOffsetY, 0.001f)
    }

    @Test
    fun theDarkDesignHasAWhiteGlowingCoreAndNeonBalls() {
        val dark = LoadingModel.DARK
        assertEquals(0xFFE2E8F0L, dark.neutralArgb)
        assertEquals(0xFFFFFFFFL, dark.coreArgb)
        assertEquals("the dark core stays white when done", dark.coreArgb, dark.coreDoneArgb)
        assertEquals(0xD9FFFFFFL, dark.coreGlowArgb)
        assertTrue(dark.neonGlow)
    }

    @Test
    fun thePercentTextIsReadableOnTheCoreInEveryState() {
        for (look in listOf(LoadingModel.LIGHT, LoadingModel.DARK)) {
            for (core in listOf(look.coreArgb, look.coreDoneArgb)) {
                assertTrue("contrast ${LoadingModel.contrast(look.coreTextArgb, core)} on core $core",
                    LoadingModel.contrast(look.coreTextArgb, core) >= 4.5)
            }
        }
    }

    @Test
    fun theThemeBrightnessPicksTheMatchingDesign() {
        assertEquals(LoadingModel.LIGHT, LoadingModel.lookFor(1f))
        assertEquals(LoadingModel.LIGHT, LoadingModel.lookFor(0.51f))
        assertEquals(LoadingModel.DARK, LoadingModel.lookFor(0.5f))
        assertEquals(LoadingModel.DARK, LoadingModel.lookFor(0f))
    }

    @Test
    fun aHaloFadesOutwards() {
        val layers = LoadingModel.HALO_LAYERS
        assertTrue("grows outwards", layers.zipWithNext().all { (a, b) -> b.first > a.first })
        assertTrue("fades outwards", layers.zipWithNext().all { (a, b) -> b.second < a.second })
        assertTrue(layers.all { it.second in 0f..0.3f })
    }

    // ---- comet tails (reference values: independent calculation of the spec algorithm) ----

    private fun length(segments: List<LoadingModel.TailSegment>): Float =
        segments.sumOf { Math.hypot((it.x1 - it.x0).toDouble(), (it.y1 - it.y0).toDouble()) }.toFloat()

    @Test
    fun theTailOfAFastBallIsLongerThanTheTailOfASlowOne() {
        val outer = LoadingModel.tail(LoadingModel.BALLS[0], 2.0f, 1f)
        val inner = LoadingModel.tail(LoadingModel.BALLS[3], 2.0f, 1f)
        assertEquals(22, outer.size)
        assertEquals(24, inner.size)
        assertEquals(113.328f, length(outer), 0.05f)
        assertEquals(76.192f, length(inner), 0.05f)
        assertTrue(length(outer) > length(inner))
    }

    @Test
    fun aTailStartsStrongAndThickAndFadesToNothing() {
        val tail = LoadingModel.tail(LoadingModel.BALLS[0], 2.0f, 1f)
        assertEquals(0.92f, tail.first().alphaStart, 0.0001f)
        assertEquals(0.8672f, tail.first().alphaEnd, 0.001f)
        assertEquals(22f, tail.first().width, 0.001f)
        assertEquals(0f, tail.last().alphaEnd, 0.0001f)
        assertEquals(4.048f, tail.last().width, 0.01f)
        assertTrue("alpha never grows", tail.zipWithNext().all { (a, b) -> b.alphaStart <= a.alphaStart + 0.0001f })
        assertTrue("width never grows", tail.zipWithNext().all { (a, b) -> b.width <= a.width + 0.0001f })
        assertTrue(tail.all { it.width >= 2f })
    }

    @Test
    fun theTailFadesInAndOutWithItsOwnAlpha() {
        val half = LoadingModel.tail(LoadingModel.BALLS[0], 2.0f, 0.5f)
        assertEquals(12, half.size)
        assertEquals(56.664f, length(half), 0.05f)
        assertEquals(0.46f, half.first().alphaStart, 0.0001f)
        assertTrue(LoadingModel.tail(LoadingModel.BALLS[0], 2.0f, 0f).isEmpty())
    }

    @Test
    fun noTailBeforeTheBallHasMoved() {
        assertTrue(LoadingModel.tail(LoadingModel.BALLS[0], 0f, 1f).isEmpty())
        assertTrue(LoadingModel.tail(LoadingModel.BALLS[0], 0.02f, 1f).isEmpty())
    }

    @Test
    fun aTailNeverExceedsTheLongestAllowed() {
        for (ball in LoadingModel.BALLS) {
            for (t in listOf(1f, 3.3f, 7.9f)) {
                assertTrue(length(LoadingModel.tail(ball, t, 1f)) <= 188f + 0.01f)
            }
        }
    }

    @Test
    fun aVeryFastBallIsStoppedAtTheLongestTail() {
        // The real balls are too slow to reach the limit, so use a made-up fast one (6 rad/s on the outer ring).
        val fast = LoadingModel.BALLS[0].copy(speed = 6f)
        val tail = LoadingModel.tail(fast, 3f, 1f)
        assertEquals(188f, length(tail), 0.2f)
        assertEquals(188f, LoadingModel.TAIL_MAX_LENGTH, 0.0001f)
    }

    @Test
    fun aTailThatWouldBeTinyIsNotDrawnAtAll() {
        // A tail shorter than 2.5 dp would only be a speck: fading in, it appears once it has some length.
        assertTrue(LoadingModel.tail(LoadingModel.BALLS[0], 2.0f, 0.01f).isEmpty())
        assertTrue(LoadingModel.tail(LoadingModel.BALLS[0], 2.0f, 0.03f).isNotEmpty())
    }

    @Test
    fun theTailStartsAtTheBall() {
        val ball = LoadingModel.BALLS[1]
        val (x, y) = LoadingModel.position(ball, 2.5f)
        val first = LoadingModel.tail(ball, 2.5f, 1f).first()
        assertEquals(x, first.x0, 0.001f)
        assertEquals(y, first.y0, 0.001f)
    }

    // ---- intro and gooey ----

    @Test
    fun ballsLeaveTheCoreOneAfterAnother() {
        val expected = listOf(0.6033f, 0.3565f, 0.1487f, 0.0294f, 0.0001f)
        expected.forEachIndexed { index, value -> assertEquals(value, LoadingModel.introProgress(index, 0.5f), 0.0002f) }
        assertEquals(0f, LoadingModel.introProgress(0, 0f), 0.0001f)
        assertEquals(0f, LoadingModel.introProgress(4, 0.2f), 0.0001f)
        for (i in 0..4) assertEquals(1f, LoadingModel.introProgress(i, 3f), 0.0001f)
    }

    @Test
    fun theGooeyFilterUsesTheSpecNumbers() {
        assertEquals(10.5f, LoadingModel.GOOEY_BLUR_DP, 0.0001f)
        val matrix = LoadingModel.gooeyColorMatrix()
        assertEquals(20, matrix.size)
        assertEquals(26f, matrix[18], 0.0001f)
        assertEquals(-11f * 255f, matrix[19], 0.0001f)
        assertEquals(listOf(1f, 1f, 1f), listOf(matrix[0], matrix[6], matrix[12]))
        assertEquals(0f, matrix[3], 0.0f)
    }

    @Test
    fun theGooeyFilterTurnsASoftEdgeIntoASharpOne() {
        // Alpha after the filter, in 0..1: 26 * a - 11, clamped. The soft edge between 0.42 and 0.46 becomes a full step.
        fun after(a: Float) = (LoadingModel.GOOEY_ALPHA_SCALE * a + LoadingModel.GOOEY_ALPHA_OFFSET).coerceIn(0f, 1f)
        assertEquals(0f, after(0.40f), 0.0001f)
        assertEquals(1f, after(0.47f), 0.0001f)
        assertTrue(after(0.44f) in 0f..1f)
    }

    @Test
    fun theGooeyFilterNeedsAndroidTwelve() {
        assertTrue(!LoadingModel.supportsGooey(29))
        assertTrue(!LoadingModel.supportsGooey(30))
        assertTrue(LoadingModel.supportsGooey(31))
        assertTrue(LoadingModel.supportsGooey(35))
    }

    @Test
    fun progressNeverGoesBackwardsAcrossSteps() {
        val values = LoadingStep.entries.flatMap { step -> listOf(0, 50, 100).map { LoadingModel.overallPercent(step, it) } }
        assertEquals(values.sorted(), values)
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
