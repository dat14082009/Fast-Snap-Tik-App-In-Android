package com.stone.tiktoksave.extractor.web

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient

/** WebView setup shared by the hidden extraction and the Verify screen (both share one cookie store). */
object WebViewSupport {

    @SuppressLint("SetJavaScriptEnabled")
    fun configure(webView: WebView) {
        val settings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.mediaPlaybackRequiresUserGesture = true
        settings.userAgentString = UserAgents.cleanWebView(settings.userAgentString)
        val cookies = CookieManager.getInstance()
        cookies.setAcceptCookie(true)
        cookies.setAcceptThirdPartyCookies(webView, true)
    }

    /** Allows only http/https; ignores redirects that open another app (snssdk://, intent://). */
    open class SafeClient : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            val scheme = request.url.scheme?.lowercase()
            return scheme != "http" && scheme != "https"
        }
    }

    fun cookieHeader(url: String): String = CookieManager.getInstance().getCookie(url).orEmpty()

    fun flushCookies() {
        CookieManager.getInstance().flush()
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
