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
        assertTrue("audio is extracted from the video, so any video offers it", options[ExportOptions.AUDIO]!!.enabled)
        assertEquals("576p", options[ExportOptions.VIDEO_MAX]!!.media!!.quality)
    }

    @Test
    fun audioIsUnavailableOnlyWhenThereIsNeitherVideoNorMusic() {
        val option = ExportOptions.build(video(emptyList())).first { it.id == ExportOptions.AUDIO }
        assertFalse(option.enabled)
        assertNotNull(option.disabledReason)
    }

    @Test
    fun aVideoOffersAudioExtractedFromItsCheapestStream() {
        val info = video(
            listOf(
                MediaFormat(listOf("https://cdn/big"), 1080, 1920, "h264", 2500, 9_000_000),
                MediaFormat(listOf("https://cdn/small"), 540, 960, "h264", 800, 2_000_000)
            ),
            audio = "https://cdn/music.mp3"
        )
        val audio = ExportOptions.build(info).first { it.id == ExportOptions.AUDIO }.media!!
        assertTrue("the audio is taken from the video, not downloaded separately", audio.audioFromVideo)
        assertEquals(listOf("https://cdn/small"), audio.urls)
    }

    @Test
    fun withoutAVideoTheMusicUrlIsDownloadedDirectly() {
        val audio = ExportOptions.build(video(emptyList(), "https://cdn/music.mp3")).first { it.id == ExportOptions.AUDIO }.media!!
        assertFalse(audio.audioFromVideo)
        assertEquals(listOf("https://cdn/music.mp3"), audio.urls)
    }

    @Test
    fun theAudioSourceIsTheSmallestKnownThenTheLowestBitrate() {
        fun f(url: String, w: Int, bitrate: Long, size: Long?) = MediaFormat(listOf(url), w, w * 2, "h264", bitrate, size)
        assertEquals(listOf("b"), ExportOptions.pickAudioSource(listOf(f("a", 720, 1000, 5_000_000), f("b", 540, 800, 3_000_000)))!!.urls)
        assertEquals(listOf("lowRate"), ExportOptions.pickAudioSource(listOf(f("hiRate", 720, 2000, null), f("lowRate", 720, 600, null)))!!.urls)
        assertEquals(listOf("sized"), ExportOptions.pickAudioSource(listOf(f("unsized", 540, 500, null), f("sized", 1080, 3000, 1_000_000)))!!.urls)
        assertNull(ExportOptions.pickAudioSource(emptyList()))
        assertNull(ExportOptions.pickAudioSource(listOf(MediaFormat(emptyList(), 720, 1280, null, 1, null))))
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

    // ---- photo selection and live photos ----

    @Test
    fun aSelectionIdRoundTripsAndIsNormalized() {
        assertEquals("images_1_3", ExportOptions.selectionId(listOf(2, 0, 2)))
        assertEquals(listOf(0, 2), ExportOptions.imageSelection("images_1_3"))
        assertEquals(listOf(0, 1, 9), ExportOptions.imageSelection("images_10_2_1_2"))
        assertEquals(listOf(4), ExportOptions.imageSelection(ExportOptions.selectionId(listOf(4))))
    }

    @Test
    fun invalidSelectionIdsAreRejected() {
        for (bad in listOf("images_", "images_0", "images_a", "images_1__2", "images_-1", "image_1", "image_all", "clip_1", "audio")) {
            assertNull("'$bad' must not be a selection", ExportOptions.imageSelection(bad))
        }
    }

    @Test
    fun everyPhotoRelatedIdCountsAsAnImageOption() {
        assertTrue(ExportOptions.isImageOption("images_2_3"))
        assertTrue(ExportOptions.isImageOption("clip_1"))
        assertFalse(ExportOptions.isImageOption("video_max"))
        assertFalse(ExportOptions.isImageOption("clip_x"))
        assertEquals(0, ExportOptions.clipIndex("clip_1"))
        assertEquals("clip_3", ExportOptions.clipId(2))
        assertNull(ExportOptions.clipIndex("clip_0"))
        assertNull(ExportOptions.clipIndex("image_1"))
    }

    private fun livePhoto() = VideoInfo(
        "3", "t", "a", 0, null, emptyList(), null, emptyMap(),
        listOf(
            ImageItem(listOf("https://i/1.jpg"), 100, 200),
            ImageItem(listOf("https://i/2.jpg"), 100, 200, listOf("https://cdn/clip2.mp4")),
            ImageItem(listOf("https://i/3.jpg"), 100, 200, listOf("https://cdn/clip3.mp4"))
        )
    )

    @Test
    fun everyAnimatedPhotoGetsAClipOption() {
        val info = livePhoto()
        assertEquals(2, info.liveCount)
        val clips = ExportOptions.build(info).filter { ExportOptions.clipIndex(it.id) != null }
        assertEquals(listOf("clip_2", "clip_3"), clips.map { it.id })
        assertTrue(clips.all { it.kind == MediaKind.VIDEO && it.enabled })
        assertEquals(listOf("https://cdn/clip2.mp4"), clips.first().media!!.urls)
        assertEquals("Live photo 2", clips.first().title)
    }

    @Test
    fun aPlainPhotoPostHasNoClipsAndNoExtraOptions() {
        val ids = ExportOptions.build(photo(2)).map { it.id }
        assertEquals(listOf("image_all", "image_1", "image_2"), ids)
    }

    @Test
    fun aPhotoPostOffersItsVideoAndAudioOnlyWhenItHasThem() {
        val withVideo = VideoInfo(
            "4", "t", "a", 5, null, listOf(fmt(720, 1280, "h264", 900)), "https://cdn/m.mp3", emptyMap(),
            listOf(ImageItem(listOf("https://i/1.jpg"), 1, 1))
        )
        val ids = ExportOptions.build(withVideo).map { it.id }
        assertTrue(ids.containsAll(listOf("image_all", "image_1", "video_720", "video_max", "audio")))
        assertFalse("a disabled option must not clutter a photo post", ids.contains("video_1080"))

        val musicOnly = VideoInfo("5", "t", "a", 0, null, emptyList(), "https://cdn/m.mp3", emptyMap(), listOf(ImageItem(listOf("https://i/1.jpg"), 1, 1)))
        val audio = ExportOptions.build(musicOnly).first { it.id == "audio" }.media!!
        assertFalse(audio.audioFromVideo)
    }

    @Test
    fun aPhotoPostThatHasAVideoDownloadsTheVideoInBackgroundMode() {
        val withVideo = VideoInfo(
            "4", "t", "a", 5, null, listOf(fmt(720, 1280, "h264", 900)), null, emptyMap(),
            listOf(ImageItem(listOf("https://i/1.jpg"), 1, 1), ImageItem(listOf("https://i/2.jpg"), 1, 1))
        )
        assertEquals(BackgroundPlan.Download("video_max"), ExportOptions.backgroundPlan(withVideo, ExportOptions.VIDEO_MAX))
        assertEquals(BackgroundPlan.Download("clip_1"), ExportOptions.backgroundPlan(livePhoto(), "clip_1"))
        assertEquals(BackgroundPlan.Download("images_1_2"), ExportOptions.backgroundPlan(photo(3), "images_1_2"))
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

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
