package com.stone.tiktoksave.extractor

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

enum class Platform(val displayName: String) {
    TIKTOK("TikTok"),
    DOUYIN("Douyin")
}

object LinkParser {
    /**
     * Only valid ASCII URL characters. A URL therefore stops at attached Chinese text (Douyin share
     * text), whitespace, brackets or quotes.
     */
    private val URL_REGEX = Regex("""https?://[A-Za-z0-9\-._~:/?#@!$&*+,;=%]+""", RegexOption.IGNORE_CASE)
    private val VIDEO_ID_REGEX = Regex("""/(?:video|photo|note|v)/(\d+)""")
    private val MODAL_ID_REGEX = Regex("""[?&]modal_id=(\d+)""")

    /** The first TikTok or Douyin link inside a block of share text. */
    fun findSupportedUrl(text: String): String? = findUrl(text) { platformOf(it) != null }

    fun findTikTokUrl(text: String): String? = findUrl(text) { isTikTokUrl(it) }

    fun findDouyinUrl(text: String): String? = findUrl(text) { isDouyinUrl(it) }

    private fun findUrl(text: String, accept: (String) -> Boolean): String? =
        URL_REGEX.findAll(text)
            .map { cleanUrl(it.value) }
            .firstOrNull(accept)

    /**
     * Removes what share text glues onto a link. Douyin appends codes such as ":6pm" right after the
     * short link, and ':' is a legal URL character, so the regex swallows it. A TikTok/Douyin path never
     * contains ':', so the URL is cut at the first ':' inside its path (the query string is left alone).
     */
    internal fun cleanUrl(raw: String): String {
        val pathStart = raw.indexOf('/', raw.indexOf("://") + 3)
        var url = raw
        if (pathStart >= 0) {
            val queryStart = raw.indexOfAny(charArrayOf('?', '#'), pathStart).let { if (it < 0) raw.length else it }
            val colon = raw.indexOf(':', pathStart)
            if (colon in 0 until queryStart) url = raw.substring(0, colon)
        }
        return url.trimEnd('.', ',', ';', '!', ')', ']', '"', '\'', ':')
    }

    /** Accepts only the official domains and their subdomains (vt., vm., v., www., m.), never look-alike hosts. */
    fun platformOf(url: String): Platform? {
        val host = url.toHttpUrlOrNull()?.host ?: return null
        return when {
            host == "tiktok.com" || host.endsWith(".tiktok.com") -> Platform.TIKTOK
            host == "douyin.com" || host.endsWith(".douyin.com") ||
                host == "iesdouyin.com" || host.endsWith(".iesdouyin.com") -> Platform.DOUYIN
            else -> null
        }
    }

    fun isTikTokUrl(url: String): Boolean = platformOf(url) == Platform.TIKTOK

    fun isDouyinUrl(url: String): Boolean = platformOf(url) == Platform.DOUYIN

    /** Extracts the ID from /video/ID, /share/video/ID, /photo/ID, /note/ID or ?modal_id=ID. */
    fun videoId(url: String): String? =
        VIDEO_ID_REGEX.find(url)?.groupValues?.get(1) ?: MODAL_ID_REGEX.find(url)?.groupValues?.get(1)
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
