package com.stone.tiktoksave.extractor

import kotlin.math.abs

enum class MediaKind { VIDEO, AUDIO, IMAGE }

/** The stream chosen for an export option. */
data class ResolvedMedia(
    val urls: List<String>,
    val quality: String?,
    val resolution: String?,
    val sizeBytes: Long?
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

    /** Id of the option that downloads photo number [index] (0-based). */
    fun imageId(index: Int): String = "$IMAGE_PREFIX${index + 1}"

    /** 0-based index of the photo in an image_N id; null for image_all or an invalid id. */
    fun imageIndex(id: String): Int? {
        if (!id.startsWith(IMAGE_PREFIX) || id == IMAGE_ALL) return null
        val number = id.removePrefix(IMAGE_PREFIX).toIntOrNull() ?: return null
        return (number - 1).takeIf { it >= 0 }
    }

    fun isImageOption(id: String): Boolean = id.startsWith(IMAGE_PREFIX)

    /** What a background share (no UI) should do for a given post. */
    sealed interface BackgroundPlan {
        /** Download straight away with this option id. */
        data class Download(val optionId: String) : BackgroundPlan

        /** Several photos: ask the user to open the app and choose, instead of downloading blindly. */
        data class OpenApp(val photoCount: Int) : BackgroundPlan
    }

    /**
     * Background mode always requests a video option, and photo posts have none. So: one photo is
     * downloaded automatically, several photos need the user to open the app. An explicit image
     * request (from the app UI) is always honoured.
     */
    fun backgroundPlan(info: VideoInfo, requested: String): BackgroundPlan = when {
        !info.isPhotoPost || isImageOption(requested) -> BackgroundPlan.Download(requested)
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
        Spec(AUDIO, "Audio", MediaKind.AUDIO, null, "This video has no separate audio track.")
    )

    fun build(info: VideoInfo): List<ExportOption> =
        if (info.isPhotoPost) imageOptions(info) else specs.map { resolve(it, info) }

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
            MediaKind.AUDIO -> info.audioUrl?.let { ResolvedMedia(listOf(it), null, null, null) }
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
