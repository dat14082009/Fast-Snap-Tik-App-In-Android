package com.stone.tiktoksave.extractor

import com.stone.tiktoksave.log.AppLog

/**
  * Tries [primary] first. Only when it is blocked, cannot read the data or needs verification does it move to
  * [secondary]. A definite error (wrong link, deleted video, photo post, lost network) is returned at once.
  * If primary asks for verification, that error is kept as it is so the UI can show the Verify button.
 */
class FallbackExtractor(
    private val primary: Extractor,
    private val secondary: Extractor
) : Extractor {

    override suspend fun extract(input: String): VideoInfo {
        val firstFailure: ExtractorException = try {
            return primary.extract(input)
        } catch (e: ExtractorException.Blocked) {
            e
        } catch (e: ExtractorException.Parse) {
            e
        } catch (e: ExtractorException.VerificationRequired) {
            e
        }

        AppLog.w(TAG, "Main path failed (${firstFailure.shortDetail()}), trying the backup path")
        try {
            val info = secondary.extract(input)
            AppLog.i(TAG, "Backup path succeeded")
            return info
        } catch (e: ExtractorException.Blocked) {
            AppLog.w(TAG, "Backup path failed too (${e.shortDetail()})")
            throw combine(firstFailure, e)
        } catch (e: ExtractorException.Parse) {
            AppLog.w(TAG, "Backup path failed too (${e.shortDetail()})")
            throw combine(firstFailure, e)
        }
    }

    private companion object {
        const val TAG = "TikTok"
    }

    private fun combine(first: ExtractorException, second: ExtractorException): ExtractorException {
        if (first is ExtractorException.VerificationRequired) return first
        val text = "WebView: ${first.shortDetail()}; OkHttp: ${second.shortDetail()}"
        // The error kind follows the primary (WebView): if the WebView could read the page, do not report "blocked" just because OkHttp was blocked.
        return if (first is ExtractorException.Blocked) {
            ExtractorException.Blocked(text)
        } else {
            ExtractorException.Parse(text)
        }
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
