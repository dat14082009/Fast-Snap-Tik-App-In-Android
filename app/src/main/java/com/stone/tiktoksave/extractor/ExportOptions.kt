package com.stone.tiktoksave.extractor

import kotlin.math.abs

enum class MediaKind { VIDEO, AUDIO, IMAGE }

/** The stream chosen for an export option. */
data class ResolvedMedia(
    val urls: List<String>,
    val quality: String?,
    val resolution: String?,
    val sizeBytes: Long?,
    /** True for the audio option: the URLs are a VIDEO whose audio track must be extracted after downloading. */
    val audioFromVideo: Boolean = false
)

/** One export option shown in the UI. media == null means it is unavailable. */
data class ExportOption(
    val id: String,
    val title: String,
    val kind: MediaKind,
    val media: ResolvedMedia?,
    val disabledReason: String?
) {
    val enabled: Boolean get() = media != null
}

/**
  * The export options are defined as data (specs). Adding a format only needs one more Spec;
  * the UI hardcodes no option.
 */
object ExportOptions {
    const val VIDEO_720 = "video_720"
    const val VIDEO_1080 = "video_1080"
    const val VIDEO_MAX = "video_max"
    const val AUDIO = "audio"
    const val IMAGE_ALL = "image_all"
    private const val IMAGE_PREFIX = "image_"
    private const val CLIP_PREFIX = "clip_"
    private const val SELECTION_PREFIX = "images_"

    /** Id of the option that downloads photo number [index] (0-based). */
    fun imageId(index: Int): String = "$IMAGE_PREFIX${index + 1}"

    /** 0-based index of the photo in an image_N id; null for image_all or an invalid id. */
    fun imageIndex(id: String): Int? {
        if (!id.startsWith(IMAGE_PREFIX) || id == IMAGE_ALL) return null
        val number = id.removePrefix(IMAGE_PREFIX).toIntOrNull() ?: return null
        return (number - 1).takeIf { it >= 0 }
    }

    /** Id of the option that downloads the short video (clip) of animated photo number [index] (0-based). */
    fun clipId(index: Int): String = "$CLIP_PREFIX${index + 1}"

    /** 0-based index of the animated photo in a clip_N id; null for an invalid id. */
    fun clipIndex(id: String): Int? {
        if (!id.startsWith(CLIP_PREFIX)) return null
        val number = id.removePrefix(CLIP_PREFIX).toIntOrNull() ?: return null
        return (number - 1).takeIf { it >= 0 }
    }

    /** Id for "download these photos": images_1_3_5 (1-based numbers, ascending, no duplicates). */
    fun selectionId(indices: Collection<Int>): String =
        SELECTION_PREFIX + indices.toSortedSet().joinToString("_") { (it + 1).toString() }

    /** The 0-based, ascending, distinct indices of a selection id; null when [id] is not a valid selection id. */
    fun imageSelection(id: String): List<Int>? {
        if (!id.startsWith(SELECTION_PREFIX)) return null
        val numbers = id.removePrefix(SELECTION_PREFIX).split("_").map { it.toIntOrNull() ?: return null }
        if (numbers.isEmpty() || numbers.any { it < 1 }) return null
        return numbers.map { it - 1 }.distinct().sorted()
    }

    /** True for every option that belongs to a photo post: all photos, one photo, a selection or a live clip. */
    fun isImageOption(id: String): Boolean =
        id.startsWith(IMAGE_PREFIX) || clipIndex(id) != null || imageSelection(id) != null

    /** What a background share (no UI) should do for a given post. */
    sealed interface BackgroundPlan {
        /** Download straight away with this option id. */
        data class Download(val optionId: String) : BackgroundPlan

        /** Several photos: ask the user to open the app and choose, instead of downloading blindly. */
        data class OpenApp(val photoCount: Int) : BackgroundPlan
    }

    /**
     * Background mode always requests a video option. A photo post that also carries a video (a slideshow
     * video) just downloads that video. Otherwise: one photo is downloaded automatically, several photos need
     * the user to open the app. An explicit photo request (from the app UI) is always honoured.
     */
    fun backgroundPlan(info: VideoInfo, requested: String): BackgroundPlan = when {
        !info.isPhotoPost || isImageOption(requested) -> BackgroundPlan.Download(requested)
        info.videoFormats.isNotEmpty() -> BackgroundPlan.Download(requested)
        info.images.size == 1 -> BackgroundPlan.Download(imageId(0))
        else -> BackgroundPlan.OpenApp(info.images.size)
    }

    private const val TOLERANCE = 40

    private class Spec(
        val id: String,
        val title: String,
        val kind: MediaKind,
        val targetShortSide: Int?,
        val missingReason: String
    )

    private val specs = listOf(
        Spec(VIDEO_720, "MP4 720p", MediaKind.VIDEO, 720, "This video has no 720p version."),
        Spec(VIDEO_1080, "MP4 1080p", MediaKind.VIDEO, 1080, "This video has no 1080p version."),
        Spec(VIDEO_MAX, "MP4 maximum resolution", MediaKind.VIDEO, null, "No usable video stream found."),
        Spec(AUDIO, "Extract audio", MediaKind.AUDIO, null, "This video has no audio to extract.")
    )

    /**
     * A video post offers the video qualities and the audio. A photo post offers its photos, the clip of every
     * animated photo, and (only when it really has them) the video and audio of the post.
     */
    fun build(info: VideoInfo): List<ExportOption> =
        if (info.isPhotoPost) {
            imageOptions(info) + clipOptions(info) + specs.map { resolve(it, info) }.filter { it.enabled }
        } else {
            specs.map { resolve(it, info) }
        }

    /** One option per animated photo: its short video, saved as MP4. */
    private fun clipOptions(info: VideoInfo): List<ExportOption> =
        info.images.mapIndexedNotNull { index, image ->
            if (!image.isLive) return@mapIndexedNotNull null
            ExportOption(
                id = clipId(index),
                title = "Live photo ${index + 1}",
                kind = MediaKind.VIDEO,
                media = ResolvedMedia(urls = image.clipUrls, quality = null, resolution = null, sizeBytes = null),
                disabledReason = null
            )
        }

    /**
     * The video to download when only its audio is wanted: the cheapest one (smallest known size, then lowest
     * bitrate, then fewest pixels), because every quality carries the same audio track.
     */
    internal fun pickAudioSource(formats: List<MediaFormat>): MediaFormat? =
        formats.filter { it.urls.isNotEmpty() }.minWithOrNull(
            compareBy<MediaFormat>(
                { it.sizeBytes ?: Long.MAX_VALUE },
                { if (it.bitrate > 0) it.bitrate else Long.MAX_VALUE },
                { it.width.toLong() * it.height }
            )
        )

    /** Audio comes from the video itself when there is one, otherwise from the separate music URL (photo posts). */
    private fun audioMedia(info: VideoInfo): ResolvedMedia? {
        val source = pickAudioSource(info.videoFormats)
        if (source != null) return ResolvedMedia(source.urls, null, null, source.sizeBytes, audioFromVideo = true)
        return info.audioUrl?.let { ResolvedMedia(listOf(it), null, null, null) }
    }

    /** Photo post: "Download all" first, then each photo. */
    private fun imageOptions(info: VideoInfo): List<ExportOption> {
        val each = info.images.mapIndexed { index, image ->
            ExportOption(
                id = imageId(index),
                title = "Photo ${index + 1}",
                kind = MediaKind.IMAGE,
                media = ResolvedMedia(
                    urls = image.urls,
                    quality = null,
                    resolution = if (image.width > 0 && image.height > 0) "${image.width}x${image.height}" else null,
                    sizeBytes = null
                ),
                disabledReason = null
            )
        }
        val all = ExportOption(
            id = IMAGE_ALL,
            title = "Download all (${info.images.size} photos)",
            kind = MediaKind.IMAGE,
            media = ResolvedMedia(info.images.map { it.urls.first() }, null, null, null),
            disabledReason = null
        )
        return listOf(all) + each
    }

    private fun resolve(spec: Spec, info: VideoInfo): ExportOption {
        val media: ResolvedMedia? = when (spec.kind) {
            MediaKind.IMAGE -> null
            MediaKind.AUDIO -> audioMedia(info)
            MediaKind.VIDEO -> pickVideo(spec, info.videoFormats)?.let { f ->
                ResolvedMedia(
                    urls = f.urls,
                    quality = f.shortSide.takeIf { it > 0 }?.let { "${it}p" },
                    resolution = if (f.width > 0 && f.height > 0) "${f.width}x${f.height}" else null,
                    sizeBytes = f.sizeBytes
                )
            }
        }
        val title = if (spec.id == VIDEO_MAX && media?.quality != null) "MP4 maximum (${media.quality})" else spec.title
        return ExportOption(spec.id, title, spec.kind, media, if (media == null) spec.missingReason else null)
    }

    private fun pickVideo(spec: Spec, formats: List<MediaFormat>): MediaFormat? {
        val target = spec.targetShortSide
        return if (target != null) {
            formats
                .filter { abs(it.shortSide - target) <= TOLERANCE }
                .sortedWith(compareBy<MediaFormat> { it.isHevc }.thenByDescending { it.bitrate })
                .firstOrNull()
        } else {
            formats
                .sortedWith(
                    compareByDescending<MediaFormat> { it.shortSide }
                        .thenBy { it.isHevc }
                        .thenByDescending { it.bitrate }
                )
                .firstOrNull()
        }
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
