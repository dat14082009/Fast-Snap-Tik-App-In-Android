package com.stone.tiktoksave.extractor.tiktok

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import com.stone.tiktoksave.log.AppLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import com.stone.tiktoksave.extractor.Extractor
import com.stone.tiktoksave.extractor.ExtractorException
import com.stone.tiktoksave.extractor.LinkParser
import com.stone.tiktoksave.extractor.web.TIKTOK_REFERER
import com.stone.tiktoksave.extractor.VideoInfo
import com.stone.tiktoksave.extractor.web.WebViewSupport

/**
  * Extraction with a hidden WebView: a real browser (runs JavaScript, has Chromium's connection fingerprint),
  * so it gets past the checks that block OkHttp. It reads the embedded JSON block with JavaScript and then uses
  * the same reader as the OkHttp path. The WebView's cookies and User-Agent are returned in requestHeaders
  * so the download layer can use them when fetching from the CDN.
 */
class TikTokWebViewExtractor(context: Context) : Extractor {

    private val appContext = context.applicationContext

    private class Loaded(
        val snapshot: TikTokSnapshot?,
        val httpStatus: Int,
        val userAgent: String,
        val cookies: String
    )

    override suspend fun extract(input: String): VideoInfo {
        val found = LinkParser.findTikTokUrl(input) ?: throw ExtractorException.InvalidLink()
        val url = found.substringBefore('#').substringBefore('?')

        // A WebView can only be used on the main thread.
        val loaded = withContext(Dispatchers.Main) { load(url) }

        val headers = HashMap<String, String>()
        headers["User-Agent"] = loaded.userAgent
        headers["Referer"] = TIKTOK_REFERER
        if (loaded.cookies.isNotEmpty()) headers["Cookie"] = loaded.cookies
        return TikTokWebViewOutcome.resolve(loaded.snapshot, loaded.httpStatus, url, headers)
    }

    /** Must be called on the main thread. Loads the page, then checks periodically until there is data or the time runs out. */
    private suspend fun load(url: String): Loaded = suspendCancellableCoroutine { cont ->
        val handler = Handler(Looper.getMainLooper())

        val webView = try {
            WebView(appContext)
        } catch (e: Exception) {
            AppLog.e("TikTok/WebView", "Could not create the WebView: ${e.message}")
            cont.resumeWithException(ExtractorException.Parse("could not create the WebView: ${e.message}"))
            return@suspendCancellableCoroutine
        }
        WebViewSupport.configure(webView)
        val startedAt = SystemClock.elapsedRealtime()
        val userAgent = webView.settings.userAgentString.orEmpty()

        var finished = false
        var httpStatus = 0
        var polls = 0
        var verifyStreak = 0
        var lastSnapshot: TikTokSnapshot? = null

        fun finish(snapshot: TikTokSnapshot?, error: Throwable?) {
            if (finished) return
            finished = true
            handler.removeCallbacksAndMessages(null)
            val cookies = WebViewSupport.cookieHeader(TIKTOK_REFERER)
            WebViewSupport.flushCookies()
            try {
                webView.stopLoading()
                webView.destroy()
            } catch (e: Exception) {
                // The WebView has already been released, ignore.
            }
            if (!cont.isActive) return
            val elapsed = SystemClock.elapsedRealtime() - startedAt
            if (error != null) {
                AppLog.w("TikTok/WebView", "Error after $elapsed ms: ${error.message}")
                cont.resumeWithException(error)
            } else {
                AppLog.i(
                    "TikTok/WebView",
                    "Finished after $elapsed ms ($polls checks): ${TikTokWebViewOutcome.describe(snapshot, httpStatus)}"
                )
                cont.resume(Loaded(snapshot, httpStatus, userAgent, cookies))
            }
        }

        val poll = object : Runnable {
            override fun run() {
                if (finished) return
                webView.evaluateJavascript(TikTokWebViewOutcome.SNAPSHOT_JS) { raw ->
                    if (finished) return@evaluateJavascript
                    val snapshot = TikTokSnapshotParser.parse(raw)
                    polls++
                    if (snapshot != null) lastSnapshot = snapshot
                    verifyStreak = if (snapshot?.verify == true) verifyStreak + 1 else 0
                    when {
                        snapshot?.json != null -> finish(snapshot, null)
                        verifyStreak >= VERIFY_STREAK_LIMIT -> finish(snapshot, null)
                        polls >= MAX_POLLS -> finish(lastSnapshot, null)
                        else -> handler.postDelayed(this, POLL_INTERVAL_MS)
                    }
                }
            }
        }

        webView.setWebViewClient(object : WebViewSupport.SafeClient() {
            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (request.isForMainFrame && error.errorCode in NETWORK_ERRORS) {
                    finish(null, ExtractorException.Network(IOException(error.description?.toString())))
                }
            }

            override fun onReceivedHttpError(
                view: WebView,
                request: WebResourceRequest,
                errorResponse: WebResourceResponse
            ) {
                if (request.isForMainFrame) httpStatus = errorResponse.statusCode
            }

            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                finish(null, ExtractorException.Parse("the WebView renderer process was stopped"))
                return true
            }
        })

        cont.invokeOnCancellation { handler.post { finish(null, null) } }
        webView.loadUrl(url)
        handler.postDelayed(poll, FIRST_POLL_DELAY_MS)
    }

    private companion object {
        const val FIRST_POLL_DELAY_MS = 1000L
        const val POLL_INTERVAL_MS = 500L
        const val MAX_POLLS = 50
        const val VERIFY_STREAK_LIMIT = 4
        val NETWORK_ERRORS = setOf(
            WebViewClient.ERROR_HOST_LOOKUP,
            WebViewClient.ERROR_CONNECT,
            WebViewClient.ERROR_TIMEOUT,
            WebViewClient.ERROR_IO
        )
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
