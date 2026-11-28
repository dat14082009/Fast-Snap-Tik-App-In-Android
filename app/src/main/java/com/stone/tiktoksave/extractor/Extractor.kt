package com.stone.tiktoksave.extractor

/** One usable video stream (no watermark). May have several fallback URLs. */
data class MediaFormat(
    val urls: List<String>,
    val width: Int,
    val height: Int,
    val codec: String?,
    val bitrate: Long,
    val sizeBytes: Long?
) {
    /** Short side: 720p/1080p of a portrait video are 720x1280 / 1080x1920. */
    val shortSide: Int get() = minOf(width, height)

    val isHevc: Boolean
        get() = codec?.lowercase()?.let { "bytevc1" in it || "265" in it || "hevc" in it } == true
}

/**
 * One photo of a photo post. May have several fallback URLs.
 * [clipUrls] is not empty for an animated (live) photo: the short video that plays next to the still.
 */
data class ImageItem(
    val urls: List<String>,
    val width: Int,
    val height: Int,
    val clipUrls: List<String> = emptyList()
) {
    val isLive: Boolean get() = clipUrls.isNotEmpty()
}

data class VideoInfo(
    val id: String,
    val title: String,
    val author: String,
    val durationSec: Int,
    val posterUrl: String?,
    val videoFormats: List<MediaFormat>,
    val audioUrl: String?,
    /** Headers to send along when downloading the file from the CDN. */
    val requestHeaders: Map<String, String>,
    /** Has items when the link is a photo post; the UI then replaces the video options with photo downloads. */
    val images: List<ImageItem> = emptyList()
) {
    val isPhotoPost: Boolean get() = images.isNotEmpty()

    /** How many photos of this post are animated (live) photos. */
    val liveCount: Int get() = images.count { it.isLive }
}

/**
  * All extraction logic sits behind this interface. It can be replaced by another implementation
  * (for example a yt-dlp backend) without touching the UI or the download layer.
 */
interface Extractor {
    suspend fun extract(input: String): VideoInfo
}

sealed class ExtractorException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class InvalidLink : ExtractorException("Invalid link or not a TikTok/Douyin link.")
    class Unavailable : ExtractorException("The video is private, deleted, or unavailable in your region.")
    class Blocked(val detail: String? = null, val site: String = "TikTok") :
        ExtractorException("$site is blocking the request. Try again in a few minutes or change network." + (detail?.let { " [$it]" } ?: ""))
    class VerificationRequired(val site: String = "TikTok") :
        ExtractorException("$site requires verification. Open the app, paste the link, tap Remove watermark, then choose Verify with $site.")
    class Network(cause: Throwable?) : ExtractorException("Network connection lost or interrupted.", cause)
    class NoMedia : ExtractorException("This post has no video or photos to download.")
    class Parse(val detail: String, val site: String = "TikTok") :
        ExtractorException("Could not read data from $site ($detail). The page structure may have changed; the extractor needs an update.")
}

/** Short detail used to build the combined message when several attempts all failed. */
fun ExtractorException.shortDetail(): String = when (this) {
    is ExtractorException.Blocked -> detail ?: "blocked"
    is ExtractorException.Parse -> detail
    else -> message.orEmpty()
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
