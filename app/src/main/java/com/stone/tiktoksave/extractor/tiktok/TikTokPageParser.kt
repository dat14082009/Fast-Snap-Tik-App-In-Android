package com.stone.tiktoksave.extractor.tiktok

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import com.stone.tiktoksave.extractor.ExtractorException
import com.stone.tiktoksave.extractor.ImageItem
import com.stone.tiktoksave.extractor.MediaFormat
import com.stone.tiktoksave.extractor.VideoInfo

/** Reads the video data from the JSON block embedded in a TikTok page. Shared by the OkHttp and WebView paths. */
object TikTokPageParser {

    private val DETAIL_KEYS = listOf("webapp.video-detail", "webapp.reflow.video.detail")

    /** From the whole HTML (OkHttp path). */
    fun parseHtml(
        html: String,
        expectedId: String,
        requestHeaders: Map<String, String>,
        pageUrl: String? = null
    ): VideoInfo {
        val json = extractRehydrationJson(html)
            ?: throw if (looksBlocked(html)) {
                ExtractorException.Blocked("verification page, title: ${pageTitle(html)}")
            } else {
                ExtractorException.Parse("no embedded data; page ${html.length} characters, title: ${pageTitle(html)}")
            }
        return parseJson(json, expectedId, requestHeaders, pageUrl)
    }

    /** From the content of the __UNIVERSAL_DATA_FOR_REHYDRATION__ block (the WebView path reads it straight with JavaScript). */
    fun parseJson(
        json: String,
        expectedId: String,
        requestHeaders: Map<String, String>,
        pageUrl: String? = null
    ): VideoInfo {
        val root = try {
            JSONObject(json)
        } catch (e: JSONException) {
            throw ExtractorException.Parse("invalid JSON")
        }

        // The desktop page uses "webapp.video-detail"; the mobile (reflow) page uses "webapp.reflow.video.detail".
        val scope = root.optJSONObject("__DEFAULT_SCOPE__")
        val detail = DETAIL_KEYS.firstNotNullOfOrNull { scope?.optJSONObject(it) }
            ?: throw ExtractorException.Parse(missingDetailMessage(root, scope, pageUrl))

        val item = detail.optJSONObject("itemInfo")?.optJSONObject("itemStruct")
            ?: detail.optJSONObject("itemStruct")
        if (item == null) {
            // A non-zero statusCode means the video is deleted, private or region-restricted.
            throw if (detail.optInt("statusCode", 0) != 0) {
                ExtractorException.Unavailable()
            } else {
                ExtractorException.Parse("missing itemStruct; keys in the video section: ${keyNames(detail)}")
            }
        }

        // A photo post has imagePost.images; a video post must have a play stream.
        val images = readImages(item)
        val video = item.optJSONObject("video")
        val formats = if (video != null) readFormats(video) else emptyList()
        if (images.isEmpty() && formats.isEmpty()) throw ExtractorException.NoMedia()

        val author = item.optJSONObject("author")
        val authorName = author.str("uniqueId") ?: author.str("nickname") ?: "unknown"

        return VideoInfo(
            id = item.str("id") ?: expectedId,
            title = item.str("desc") ?: "@$authorName",
            author = authorName,
            durationSec = video?.optInt("duration", 0) ?: 0,
            posterUrl = video.str("originCover") ?: video.str("cover") ?: video.str("dynamicCover")
                ?: images.firstOrNull()?.urls?.firstOrNull(),
            videoFormats = formats,
            audioUrl = item.optJSONObject("music").str("playUrl"),
            requestHeaders = requestHeaders,
            images = images
        )
    }

    /** TikTok: imagePost.images[].imageURL.urlList (with imageWidth, imageHeight). */
    private fun readImages(item: JSONObject): List<ImageItem> {
        val list = item.optJSONObject("imagePost")?.optJSONArray("images") ?: return emptyList()
        val out = ArrayList<ImageItem>()
        for (i in 0 until list.length()) {
            val entry = list.optJSONObject(i) ?: continue
            val urls = entry.optJSONObject("imageURL")?.optJSONArray("urlList").toUrlList().map { httpsOf(it) }
            if (urls.isEmpty()) continue
            out += ImageItem(urls, entry.optInt("imageWidth", 0), entry.optInt("imageHeight", 0))
        }
        return out.distinctBy { it.urls.first() }
    }

    /** The app does not allow cleartext connections, so http is changed to https. */
    private fun httpsOf(url: String): String =
        if (url.startsWith("http://")) "https://" + url.removePrefix("http://") else url

    private fun readFormats(video: JSONObject): List<MediaFormat> {
        val out = mutableListOf<MediaFormat>()

        val infos = video.optJSONArray("bitrateInfo")
        if (infos != null) {
            for (i in 0 until infos.length()) {
                val entry = infos.optJSONObject(i) ?: continue
                val play = entry.optJSONObject("PlayAddr") ?: continue
                val urls = play.optJSONArray("UrlList").toUrlList()
                if (urls.isEmpty()) continue
                out += MediaFormat(
                    urls = urls,
                    width = play.optInt("Width", 0),
                    height = play.optInt("Height", 0),
                    codec = entry.str("CodecType"),
                    bitrate = entry.optLong("Bitrate", 0L),
                    sizeBytes = play.optLong("DataSize", 0L).takeIf { it > 0 }
                )
            }
        }

        if (out.isEmpty()) {
            val play = video.urlValue("playAddr")
            if (play != null) {
                out += MediaFormat(
                    urls = listOf(play),
                    width = video.optInt("width", 0),
                    height = video.optInt("height", 0),
                    codec = null,
                    bitrate = video.optLong("bitrate", 0L),
                    sizeBytes = null
                )
            }
        }
        return out
    }

    private fun missingDetailMessage(root: JSONObject, scope: JSONObject?, pageUrl: String?): String {
        val where = if (scope != null) "in __DEFAULT_SCOPE__" else "at the data root"
        val page = pageUrl?.let { "; trang: ${it.take(90)}" }.orEmpty()
        return "missing video-detail; keys $where: ${keyNames(scope ?: root)}$page"
    }

    /** Lists only the key names (at most 10), never the content, to diagnose the page structure. */
    private fun keyNames(obj: JSONObject): String {
        val names = ArrayList<String>()
        val iter = obj.keys()
        while (iter.hasNext()) names += iter.next()
        if (names.isEmpty()) return "(empty)"
        val shown = names.take(10).joinToString(", ") { it.take(40) }
        return if (names.size > 10) "$shown, … (+${names.size - 10})" else shown
    }

    private fun extractRehydrationJson(html: String): String? {
        val marker = html.indexOf("__UNIVERSAL_DATA_FOR_REHYDRATION__")
        if (marker < 0) return null
        val start = html.indexOf('>', marker)
        if (start < 0) return null
        val end = html.indexOf("</script>", start)
        if (end < 0) return null
        return html.substring(start + 1, end).trim()
    }

    private fun looksBlocked(html: String): Boolean =
        html.contains("captcha", ignoreCase = true) ||
            html.contains("tiktok-verify-page") ||
            html.contains("verify-ele") ||
            html.contains("Please wait", ignoreCase = true)

    private fun pageTitle(html: String): String {
        val tag = html.indexOf("<title", ignoreCase = true)
        if (tag < 0) return "(none)"
        val open = html.indexOf('>', tag)
        if (open < 0) return "(none)"
        val close = html.indexOf("</title>", open, ignoreCase = true)
        if (close < 0) return "(none)"
        return html.substring(open + 1, close).trim().take(60).ifEmpty { "(empty)" }
    }

    private fun JSONObject?.str(name: String): String? {
        if (this == null || isNull(name)) return null
        return optString(name, "").takeIf { it.isNotBlank() }
    }

    /** The value is a URL string, or an object with a UrlList (bitrateInfo shape). */
    private fun JSONObject.urlValue(name: String): String? {
        if (isNull(name)) return null
        return when (val value = opt(name)) {
            is String -> value.takeIf { it.startsWith("http") }
            is JSONObject -> value.optJSONArray("UrlList").toUrlList().firstOrNull()
            else -> null
        }
    }

    private fun JSONArray?.toUrlList(): List<String> {
        if (this == null) return emptyList()
        val list = ArrayList<String>(length())
        for (i in 0 until length()) {
            val s = optString(i, "")
            if (s.startsWith("http")) list += s
        }
        return list
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
