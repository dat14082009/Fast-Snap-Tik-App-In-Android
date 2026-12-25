package com.stone.tiktoksave.extractor.tiktok

import org.json.JSONObject
import org.json.JSONTokener
import com.stone.tiktoksave.extractor.ExtractorException
import com.stone.tiktoksave.extractor.LinkParser
import com.stone.tiktoksave.extractor.VideoInfo

/** A snapshot of the page state inside the WebView at one moment. */
class TikTokSnapshot(
    /** Content of the __UNIVERSAL_DATA_FOR_REHYDRATION__ block, if the page already has it. */
    val json: String?,
    val title: String,
    val url: String,
    val htmlLength: Int,
    /** The page shows signs of a captcha / verification. */
    val verify: Boolean
)

object TikTokSnapshotParser {
    /**
      * evaluateJavascript returns a JSON string wrapped in quotes and escaped,
      * so it has to be decoded twice: the string layer first, then the object layer.
     */
    fun parse(raw: String?): TikTokSnapshot? {
        if (raw.isNullOrBlank() || raw == "null") return null
        return try {
            val inner = JSONTokener(raw).nextValue() as? String ?: return null
            val o = JSONObject(inner)
            TikTokSnapshot(
                json = if (o.isNull("json")) null else o.optString("json", "").takeIf { it.isNotBlank() },
                title = o.optString("title", ""),
                url = o.optString("url", ""),
                htmlLength = o.optInt("len", 0),
                verify = o.optBoolean("verify", false)
            )
        } catch (e: Exception) {
            null
        }
    }
}

object TikTokWebViewOutcome {

    /** Runs inside the page on every check. Returns a JSON string. */
    const val SNAPSHOT_JS = """(function () {
  try {
    var el = document.getElementById('__UNIVERSAL_DATA_FOR_REHYDRATION__');
    var title = document.title || '';
    var captcha = !!document.querySelector('#captcha_container, .captcha_verify_container, [class*="captcha_verify"], [id*="captcha"]');
    var ready = document.readyState === 'complete';
    var verify = ready && (captcha || /verify|captcha/i.test(title) || /\/verify/i.test(location.pathname));
    var len = 0;
    if (!el && document.documentElement) { len = (document.documentElement.outerHTML || '').length; }
    return JSON.stringify({
      json: el ? el.textContent : null,
      title: title.substring(0, 120),
      url: location.href,
      len: len,
      verify: verify
    });
  } catch (e) {
    return JSON.stringify({ json: null, title: 'js-error: ' + e, url: '', len: 0, verify: false });
  }
})()"""

    /** Summary of the page state for the log (contains no page content). */
    fun describe(snapshot: TikTokSnapshot?, httpStatus: Int): String {
        val http = if (httpStatus > 0) httpStatus.toString() else "?"
        if (snapshot == null) return "could not read the page, HTTP: $http"
        val title = snapshot.title.ifBlank { "(none)" }
        return "data: ${if (snapshot.json != null) "yes" else "no"}, " +
            "verification: ${if (snapshot.verify) "yes" else "no"}, HTTP: $http, " +
            "page ${snapshot.htmlLength} characters, title: $title, address: ${snapshot.url.take(90)}"
    }

    /** Turns the final page state into a VideoInfo, or throws the right kind of error. */
    fun resolve(
        snapshot: TikTokSnapshot?,
        httpStatus: Int,
        inputUrl: String,
        requestHeaders: Map<String, String>
    ): VideoInfo {
        val json = snapshot?.json
        if (snapshot != null && json != null) {
            val id = LinkParser.videoId(snapshot.url) ?: LinkParser.videoId(inputUrl) ?: "unknown"
            return TikTokPageParser.parseJson(json, id, requestHeaders, snapshot.url)
        }
        if (snapshot?.verify == true) throw ExtractorException.VerificationRequired()
        if (httpStatus == 403 || httpStatus == 429) throw ExtractorException.Blocked("WebView HTTP $httpStatus")
        val title = snapshot?.title?.takeIf { it.isNotBlank() } ?: "(none)"
        throw ExtractorException.Parse("WebView found no data; page ${snapshot?.htmlLength ?: 0} characters, title: $title")
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
