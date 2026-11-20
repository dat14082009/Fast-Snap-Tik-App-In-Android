import com.stone.tiktoksave.extractor.ExportOptions
import com.stone.tiktoksave.extractor.ImageItem
import com.stone.tiktoksave.extractor.MediaFormat
import com.stone.tiktoksave.extractor.MediaKind
import com.stone.tiktoksave.extractor.VideoInfo
import com.stone.tiktoksave.extractor.ExportOptions.BackgroundPlan

private fun fmt(w: Int, h: Int, codec: String?, bitrate: Long) =
    MediaFormat(listOf("https://cdn/$w-$h-$codec"), w, h, codec, bitrate, null)

private fun video(formats: List<MediaFormat>, audio: String? = null) =
    VideoInfo("1", "t", "a", 10, null, formats, audio, emptyMap())

private fun photo(count: Int) =
    VideoInfo("2", "t", "a", 0, null, emptyList(), null, emptyMap(), (1..count).map { ImageItem(listOf("https://i/$it.jpg"), 100 * it, 200 * it) })

fun exportOptionsTests() {
    Check.section("ExportOptions: video options")
    val full = video(
        listOf(fmt(540, 960, "h264", 800), fmt(576, 1024, "h264", 900), fmt(720, 1280, "h264", 1500), fmt(720, 1280, "bytevc1", 1200), fmt(1080, 1920, "bytevc1", 2000), fmt(1080, 1920, "h264", 2500)),
        "https://cdn/audio.mp3"
    )
    val o = ExportOptions.build(full).associateBy { it.id }
    Check.that(ExportOptions.build(full).map { it.id } == listOf("video_720", "video_1080", "video_max", "audio"), "a video offers exactly 720p, 1080p, max and audio")
    Check.that(o[ExportOptions.VIDEO_720]!!.media!!.urls.first().endsWith("h264"), "720p prefers h264 over HEVC")
    Check.that(o[ExportOptions.VIDEO_1080]!!.media!!.resolution == "1080x1920", "1080p resolution")
    Check.that("1080p" in o[ExportOptions.VIDEO_MAX]!!.title, "max option names the best quality")
    Check.that(o[ExportOptions.AUDIO]!!.enabled, "audio available")

    val small = video(listOf(fmt(576, 1024, "h264", 900)))
    val s = ExportOptions.build(small).associateBy { it.id }
    Check.that(!s[ExportOptions.VIDEO_720]!!.enabled && s[ExportOptions.VIDEO_720]!!.disabledReason != null, "720p disabled with a reason")
    Check.that(!s[ExportOptions.VIDEO_1080]!!.enabled && !s[ExportOptions.AUDIO]!!.enabled, "1080p and audio disabled when missing")
    Check.that(s[ExportOptions.VIDEO_MAX]!!.media!!.quality == "576p", "max falls back to 576p")

    Check.that(ExportOptions.build(video(listOf(fmt(1280, 720, "h264", 1000)))).first { it.id == ExportOptions.VIDEO_720 }.enabled, "a landscape 1280x720 video counts as 720p (short side)")
    val unknown = ExportOptions.build(video(listOf(fmt(0, 0, null, 0)))).associateBy { it.id }
    Check.that(unknown[ExportOptions.VIDEO_MAX]!!.enabled && unknown[ExportOptions.VIDEO_MAX]!!.media!!.quality == null && !unknown[ExportOptions.VIDEO_720]!!.enabled, "unknown resolution only feeds the max option, without a wrong quality label")
    val mixed = ExportOptions.build(video(listOf(fmt(720, 1280, "h264", 1500), fmt(1080, 1920, "bytevc1", 2000)))).first { it.id == ExportOptions.VIDEO_MAX }
    Check.that(mixed.media!!.quality == "1080p", "max prefers resolution over codec")

    Check.section("ExportOptions: photo options")
    val p3 = photo(3)
    val po = ExportOptions.build(p3)
    Check.that(po.map { it.id } == listOf("image_all", "image_1", "image_2", "image_3"), "a photo post offers download-all then each photo")
    Check.that(po.all { it.enabled && it.kind == MediaKind.IMAGE }, "all photo options are enabled IMAGE options")
    Check.that(po[1].media!!.resolution == "100x200", "photo resolution is reported")
    Check.that(ExportOptions.imageIndex("image_1") == 0 && ExportOptions.imageIndex("image_12") == 11, "imageIndex is 0-based")
    Check.that(ExportOptions.imageIndex("image_all") == null && ExportOptions.imageIndex("image_0") == null && ExportOptions.imageIndex("video_max") == null, "imageIndex rejects image_all, image_0 and video ids")
    Check.that(ExportOptions.imageId(0) == "image_1" && ExportOptions.isImageOption("image_all") && !ExportOptions.isImageOption("audio"), "imageId and isImageOption")

    Check.section("ExportOptions: background plan (share without opening the app)")
    Check.that(ExportOptions.backgroundPlan(full, ExportOptions.VIDEO_MAX) == BackgroundPlan.Download("video_max"), "video: downloads the requested option")
    Check.that(ExportOptions.backgroundPlan(photo(1), ExportOptions.VIDEO_MAX) == BackgroundPlan.Download("image_1"), "one photo: downloads it automatically")
    Check.that(ExportOptions.backgroundPlan(photo(1), ExportOptions.AUDIO) == BackgroundPlan.Download("image_1"), "one photo: any video-type request becomes that photo")
    Check.that(ExportOptions.backgroundPlan(photo(3), ExportOptions.VIDEO_MAX) == BackgroundPlan.OpenApp(3), "several photos: asks the user to open the app")
    Check.that(ExportOptions.backgroundPlan(photo(2), ExportOptions.VIDEO_1080) == BackgroundPlan.OpenApp(2), "two photos already count as several")
    Check.that(ExportOptions.backgroundPlan(photo(3), "image_all") == BackgroundPlan.Download("image_all"), "an explicit download-all is honoured")
    Check.that(ExportOptions.backgroundPlan(photo(3), "image_2") == BackgroundPlan.Download("image_2"), "an explicit single photo is honoured")
    Check.that(ExportOptions.backgroundPlan(video(listOf(fmt(576, 1024, "h264", 1))), "image_1") == BackgroundPlan.Download("image_1"), "video with an image request is passed through unchanged")
}
