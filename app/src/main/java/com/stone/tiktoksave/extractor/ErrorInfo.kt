package com.stone.tiktoksave.extractor

enum class ErrorKind {
    INVALID_LINK,
    UNAVAILABLE,
    NO_MEDIA,
    NETWORK,
    BLOCKED,
    VERIFICATION,
    PARSE,
    UNKNOWN
}

/**
 * What went wrong, in a form the UI can localize. [site] is the platform name ("TikTok", "Douyin") and
 * [detail] is English technical text kept for diagnostics (HTTP code, page title, key names...).
 */
data class ErrorInfo(
    val kind: ErrorKind,
    val site: String = "",
    val detail: String = ""
) {
    companion object {
        val INVALID_LINK = ErrorInfo(ErrorKind.INVALID_LINK)

        fun from(error: Throwable): ErrorInfo = when (error) {
            is ExtractorException.InvalidLink -> INVALID_LINK
            is ExtractorException.Unavailable -> ErrorInfo(ErrorKind.UNAVAILABLE)
            is ExtractorException.NoMedia -> ErrorInfo(ErrorKind.NO_MEDIA)
            is ExtractorException.Network -> ErrorInfo(ErrorKind.NETWORK)
            is ExtractorException.Blocked -> ErrorInfo(ErrorKind.BLOCKED, error.site, error.detail.orEmpty())
            is ExtractorException.VerificationRequired -> ErrorInfo(ErrorKind.VERIFICATION, error.site)
            is ExtractorException.Parse -> ErrorInfo(ErrorKind.PARSE, error.site, error.detail)
            else -> ErrorInfo(ErrorKind.UNKNOWN, detail = "${error.javaClass.simpleName}: ${error.message}")
        }
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
