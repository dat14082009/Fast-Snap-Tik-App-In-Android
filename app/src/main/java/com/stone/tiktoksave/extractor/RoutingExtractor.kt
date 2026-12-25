package com.stone.tiktoksave.extractor

import com.stone.tiktoksave.log.AppLog
import com.stone.tiktoksave.log.LogLevel
import kotlinx.coroutines.CancellationException

/**
  * Chooses the Extractor by the domain of the link. Each platform has its own independent path,
  * so fixing Douyin never affects TikTok and the other way round. Logs every extraction.
 */
class RoutingExtractor(
    private val tiktok: Extractor,
    private val douyin: Extractor
) : Extractor {

    override suspend fun extract(input: String): VideoInfo {
        val url = LinkParser.findSupportedUrl(input)
        val platform = url?.let { LinkParser.platformOf(it) }
        if (url == null || platform == null) {
            AppLog.w(TAG, "Invalid link or not a TikTok/Douyin link")
            throw ExtractorException.InvalidLink()
        }

        AppLog.i(TAG, "Started ${platform.displayName}: $url")
        val started = System.currentTimeMillis()
        try {
            val info = when (platform) {
                Platform.TIKTOK -> tiktok.extract(url)
                Platform.DOUYIN -> douyin.extract(url)
            }
            AppLog.i(TAG, "Xong sau ${System.currentTimeMillis() - started} ms: ${summary(info)}")
            return info
        } catch (e: CancellationException) {
            AppLog.i(TAG, "Cancelled after ${System.currentTimeMillis() - started} ms")
            throw e
        } catch (e: ExtractorException) {
            // A wrong link, a deleted video or an empty photo post are normal situations (warning); anything else is an error.
            val expected = e is ExtractorException.InvalidLink ||
                e is ExtractorException.Unavailable ||
                e is ExtractorException.NoMedia
            AppLog.add(
                if (expected) LogLevel.WARN else LogLevel.ERROR,
                TAG,
                "Failed after ${System.currentTimeMillis() - started} ms: ${e.message}"
            )
            throw e
        } catch (e: Exception) {
            AppLog.e(TAG, "Unexpected error: ${e.javaClass.simpleName}: ${e.message}")
            throw e
        }
    }

    private fun summary(info: VideoInfo): String =
        if (info.isPhotoPost) {
            "photo post with ${info.images.size} photos" +
                (if (info.liveCount > 0) ", ${info.liveCount} animated" else "") +
                (if (info.videoFormats.isNotEmpty()) ", with video" else "") +
                (if (info.audioUrl != null) ", with audio" else "")
        } else {
            "video with ${info.videoFormats.size} streams" + if (info.audioUrl != null) ", with audio" else ""
        }

    private companion object {
        const val TAG = "Extraction"
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
