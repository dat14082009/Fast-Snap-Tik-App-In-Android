package com.stone.tiktoksave.extractor.tiktok

import com.stone.tiktoksave.log.AppLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Headers
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import com.stone.tiktoksave.extractor.web.BROWSER_USER_AGENT
import com.stone.tiktoksave.extractor.Extractor
import com.stone.tiktoksave.extractor.ExtractorException
import com.stone.tiktoksave.extractor.LinkParser
import com.stone.tiktoksave.extractor.web.MOBILE_USER_AGENT
import com.stone.tiktoksave.extractor.web.TIKTOK_REFERER
import com.stone.tiktoksave.extractor.web.await
import com.stone.tiktoksave.extractor.VideoInfo
import com.stone.tiktoksave.extractor.shortDetail

/**
  * Extraction with OkHttp (backup for the WebView): downloads the video page HTML and reads the embedded JSON block.
  * If it is blocked or has no data with the desktop layout, it retries once with the mobile layout.
  * Error messages carry details (HTTP code, page title) for diagnosis.
 */
class TikTokHttpExtractor(private val client: OkHttpClient) : Extractor {

    private class Page(val finalUrl: String, val html: String)

    override suspend fun extract(input: String): VideoInfo = withContext(Dispatchers.IO) {
        val found = LinkParser.findTikTokUrl(input) ?: throw ExtractorException.InvalidLink()
        // Drop the tracking parameters (?is_from_webapp=1&sender_device=pc...), they are not needed for extraction.
        val url = found.substringBefore('#').substringBefore('?')
        try {
            val firstFailure: ExtractorException = try {
                return@withContext attempt(BROWSER_USER_AGENT, url)
            } catch (e: ExtractorException.Blocked) {
                e
            } catch (e: ExtractorException.Parse) {
                e
            }
            try {
                attempt(MOBILE_USER_AGENT, url)
            } catch (e: ExtractorException.Blocked) {
                throw ExtractorException.Blocked("desktop: ${firstFailure.shortDetail()}; mobile: ${e.shortDetail()}")
            } catch (e: ExtractorException.Parse) {
                throw ExtractorException.Parse("desktop: ${firstFailure.shortDetail()}; mobile: ${e.shortDetail()}")
            }
        } catch (e: IOException) {
            throw ExtractorException.Network(e)
        }
    }

    private suspend fun attempt(userAgent: String, url: String): VideoInfo {
        val headers = mapOf("User-Agent" to userAgent, "Referer" to TIKTOK_REFERER)
        // Step 1: follow the redirect (vt./vm.tiktok.com) and take the video ID from the final URL.
        val first = fetchPage(url, userAgent)
        val id = LinkParser.videoId(first.finalUrl)
            ?: LinkParser.videoId(url)
            ?: throw ExtractorException.InvalidLink()
        // Step 2: read the data; if the first page has none, retry with the canonical URL.
        return try {
            TikTokPageParser.parseHtml(first.html, id, headers, first.finalUrl)
        } catch (e: ExtractorException.Parse) {
            val retry = fetchPage("https://www.tiktok.com/@_/video/$id", userAgent)
            // Record the address after the first page's redirect (useful for diagnosis); the canonical URL is just a string built from the ID.
            TikTokPageParser.parseHtml(retry.html, id, headers, first.finalUrl)
        }
    }

    private fun pageHeaders(userAgent: String): Headers = Headers.Builder()
        .add("User-Agent", userAgent)
        .add("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,*/*;q=0.8")
        .add("Accept-Language", "en-US,en;q=0.9")
        .add("Upgrade-Insecure-Requests", "1")
        .add("Sec-Fetch-Dest", "document")
        .add("Sec-Fetch-Mode", "navigate")
        .add("Sec-Fetch-Site", "none")
        .add("Sec-Fetch-User", "?1")
        .build()

    private suspend fun fetchPage(url: String, userAgent: String): Page {
        val request = Request.Builder().url(url).headers(pageHeaders(userAgent)).build()
        return client.newCall(request).await().use { response ->
            val label = if (userAgent == BROWSER_USER_AGENT) "Desktop" else "Mobile"
            when (response.code) {
                403, 429 -> {
                    AppLog.w("TikTok/OkHttp", "$label: GET $url -> HTTP ${response.code} (blocked)")
                    throw ExtractorException.Blocked("HTTP ${response.code}")
                }
                404, 410 -> {
                    AppLog.w("TikTok/OkHttp", "$label: GET $url -> HTTP ${response.code} (not found)")
                    throw ExtractorException.Unavailable()
                }
            }
            AppLog.i(
                "TikTok/OkHttp",
                "$label: GET $url -> HTTP ${response.code}, " +
                    "final page ${response.request.url}"
            )
            if (!response.isSuccessful) throw IOException("TikTok returned HTTP ${response.code}")
            Page(response.request.url.toString(), response.body?.string().orEmpty())
        }
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
