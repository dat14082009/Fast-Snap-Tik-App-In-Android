package com.stone.tiktoksave.extractor

import com.stone.tiktoksave.extractor.ExportOptions.BackgroundPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExportOptionsTest {

    private fun fmt(w: Int, h: Int, codec: String?, bitrate: Long) =
        MediaFormat(listOf("https://cdn/$w-$h-$codec"), w, h, codec, bitrate, null)

    private fun video(formats: List<MediaFormat>, audio: String? = null) =
        VideoInfo("1", "t", "a", 10, null, formats, audio, emptyMap())

    private fun photo(count: Int) = VideoInfo(
        "2", "t", "a", 0, null, emptyList(), null, emptyMap(),
        (1..count).map { ImageItem(listOf("https://i/$it.jpg"), 100 * it, 200 * it) }
    )

    private val full = video(
        listOf(
            fmt(540, 960, "h264", 800), fmt(576, 1024, "h264", 900), fmt(720, 1280, "h264", 1500),
            fmt(720, 1280, "bytevc1", 1200), fmt(1080, 1920, "bytevc1", 2000), fmt(1080, 1920, "h264", 2500)
        ),
        "https://cdn/audio.mp3"
    )

    // ---- video options ----

    @Test
    fun aVideoOffersExactlyTheFourExpectedOptions() {
        assertEquals(
            listOf("video_720", "video_1080", "video_max", "audio"),
            ExportOptions.build(full).map { it.id }
        )
    }

    @Test
    fun h264IsPreferredOverHevcAtTheSameResolution() {
        val options = ExportOptions.build(full).associateBy { it.id }
        assertTrue(options[ExportOptions.VIDEO_720]!!.media!!.urls.first().endsWith("h264"))
        assertTrue(options[ExportOptions.VIDEO_1080]!!.media!!.urls.first().endsWith("h264"))
        assertEquals("1080x1920", options[ExportOptions.VIDEO_1080]!!.media!!.resolution)
    }

    @Test
    fun theMaxOptionNamesTheBestQualityAndAudioIsAvailable() {
        val options = ExportOptions.build(full).associateBy { it.id }
        assertTrue(options[ExportOptions.VIDEO_MAX]!!.title.contains("1080p"))
        assertTrue(options[ExportOptions.AUDIO]!!.enabled)
    }

    @Test
    fun missingQualitiesAreDisabledWithAReason() {
        val options = ExportOptions.build(video(listOf(fmt(576, 1024, "h264", 900)))).associateBy { it.id }
        assertFalse(options[ExportOptions.VIDEO_720]!!.enabled)
        assertNotNull("a disabled option must explain why", options[ExportOptions.VIDEO_720]!!.disabledReason)
        assertFalse(options[ExportOptions.VIDEO_1080]!!.enabled)
        assertFalse("no audio url means no audio option", options[ExportOptions.AUDIO]!!.enabled)
        assertEquals("576p", options[ExportOptions.VIDEO_MAX]!!.media!!.quality)
    }

    @Test
    fun aLandscapeVideoIsClassifiedByItsShortSide() {
        val options = ExportOptions.build(video(listOf(fmt(1280, 720, "h264", 1000))))
        assertTrue(options.first { it.id == ExportOptions.VIDEO_720 }.enabled)
    }

    @Test
    fun anUnknownResolutionOnlyFeedsTheMaxOptionWithoutAQualityLabel() {
        val options = ExportOptions.build(video(listOf(fmt(0, 0, null, 0)))).associateBy { it.id }
        assertTrue(options[ExportOptions.VIDEO_MAX]!!.enabled)
        assertNull(options[ExportOptions.VIDEO_MAX]!!.media!!.quality)
        assertFalse(options[ExportOptions.VIDEO_720]!!.enabled)
    }

    @Test
    fun theMaxOptionPrefersResolutionOverCodec() {
        val max = ExportOptions.build(video(listOf(fmt(720, 1280, "h264", 1500), fmt(1080, 1920, "bytevc1", 2000))))
            .first { it.id == ExportOptions.VIDEO_MAX }
        assertEquals("1080p", max.media!!.quality)
    }

    // ---- photo options ----

    @Test
    fun aPhotoPostOffersDownloadAllThenEachPhoto() {
        val options = ExportOptions.build(photo(3))
        assertEquals(listOf("image_all", "image_1", "image_2", "image_3"), options.map { it.id })
        assertTrue(options.all { it.enabled && it.kind == MediaKind.IMAGE })
        assertEquals("100x200", options[1].media!!.resolution)
    }

    @Test
    fun imageIdsRoundTripAndRejectInvalidValues() {
        assertEquals(0, ExportOptions.imageIndex("image_1"))
        assertEquals(11, ExportOptions.imageIndex("image_12"))
        assertNull(ExportOptions.imageIndex("image_all"))
        assertNull(ExportOptions.imageIndex("image_0"))
        assertNull(ExportOptions.imageIndex("video_max"))
        assertEquals("image_1", ExportOptions.imageId(0))
        assertTrue(ExportOptions.isImageOption("image_all"))
        assertFalse(ExportOptions.isImageOption("audio"))
    }

    // ---- background plan (share without opening the app) ----

    @Test
    fun aVideoDownloadsTheRequestedOption() {
        assertEquals(BackgroundPlan.Download("video_max"), ExportOptions.backgroundPlan(full, ExportOptions.VIDEO_MAX))
    }

    @Test
    fun aSinglePhotoIsDownloadedAutomatically() {
        assertEquals(BackgroundPlan.Download("image_1"), ExportOptions.backgroundPlan(photo(1), ExportOptions.VIDEO_MAX))
        assertEquals(BackgroundPlan.Download("image_1"), ExportOptions.backgroundPlan(photo(1), ExportOptions.AUDIO))
    }

    @Test
    fun severalPhotosAskTheUserToOpenTheApp() {
        assertEquals(BackgroundPlan.OpenApp(3), ExportOptions.backgroundPlan(photo(3), ExportOptions.VIDEO_MAX))
        assertEquals(BackgroundPlan.OpenApp(2), ExportOptions.backgroundPlan(photo(2), ExportOptions.VIDEO_1080))
    }

    @Test
    fun anExplicitImageRequestIsAlwaysHonoured() {
        assertEquals(BackgroundPlan.Download("image_all"), ExportOptions.backgroundPlan(photo(3), "image_all"))
        assertEquals(BackgroundPlan.Download("image_2"), ExportOptions.backgroundPlan(photo(3), "image_2"))
        assertEquals(BackgroundPlan.Download("image_1"), ExportOptions.backgroundPlan(video(listOf(fmt(576, 1024, "h264", 1))), "image_1"))
    }
}
