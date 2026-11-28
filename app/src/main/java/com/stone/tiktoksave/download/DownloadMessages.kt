package com.stone.tiktoksave.download

import android.content.Context
import com.stone.tiktoksave.R
import com.stone.tiktoksave.extractor.ErrorInfo
import com.stone.tiktoksave.extractor.ErrorKind
import com.stone.tiktoksave.extractor.ExportOptions

/**
 * Turns extraction and download failures into a message in the language of [Context]. It lives in the
 * download package because the worker builds its notifications and error messages with it.
 */
object DownloadMessages {

    fun error(context: Context, info: ErrorInfo): String = when (info.kind) {
        ErrorKind.INVALID_LINK -> context.getString(R.string.error_invalid_link)
        ErrorKind.UNAVAILABLE -> context.getString(R.string.error_unavailable)
        ErrorKind.NO_MEDIA -> context.getString(R.string.error_no_media)
        ErrorKind.NETWORK -> context.getString(R.string.error_network)
        ErrorKind.BLOCKED -> context.getString(
            R.string.error_blocked,
            info.site,
            if (info.detail.isEmpty()) "" else " [${info.detail}]"
        )
        ErrorKind.VERIFICATION -> context.getString(R.string.error_verification, info.site)
        ErrorKind.PARSE -> context.getString(R.string.error_parse, info.site, info.detail)
        ErrorKind.UNKNOWN -> context.getString(R.string.error_unknown, info.detail)
    }

    fun download(context: Context, error: DownloadException): String {
        val arg = error.arg.orEmpty()
        return when (error.kind) {
            DownloadError.NO_DATA -> context.getString(R.string.dl_error_no_data)
            DownloadError.LINK_EXPIRED ->
                if (arg.isEmpty()) context.getString(R.string.dl_error_link_expired)
                else context.getString(R.string.dl_error_link_expired_http, arg)
            DownloadError.EMPTY_FILE -> context.getString(R.string.dl_error_empty_file)
            DownloadError.INCOMPLETE -> context.getString(R.string.dl_error_incomplete)
            DownloadError.CANNOT_CREATE_FILE -> context.getString(R.string.dl_error_cannot_create, arg)
            DownloadError.CANNOT_WRITE_FILE -> context.getString(R.string.dl_error_cannot_write)
            DownloadError.IMAGE_TOO_LARGE -> context.getString(R.string.dl_error_image_too_large)
            DownloadError.IMAGE_NOT_READABLE -> context.getString(R.string.dl_error_image_not_readable)
            DownloadError.IMAGE_CONVERT_FAILED -> context.getString(R.string.dl_error_image_convert)
            DownloadError.HTTP_ERROR -> context.getString(R.string.dl_error_http, arg)
            DownloadError.CONNECT_FAILED -> context.getString(R.string.dl_error_connect)
            DownloadError.OPTION_NOT_FOUND -> context.getString(R.string.dl_error_option_not_found)
            DownloadError.OPTION_UNAVAILABLE -> optionReason(context, arg)
            DownloadError.IMAGE_NOT_FOUND -> context.getString(R.string.dl_error_image_not_found, arg)
            DownloadError.NO_IMAGE_DOWNLOADED -> context.getString(R.string.dl_error_no_image)
            DownloadError.MISSING_LINK -> context.getString(R.string.dl_error_missing_link)
            DownloadError.NO_AUDIO_TRACK -> context.getString(R.string.dl_error_no_audio_track)
            DownloadError.AUDIO_UNSUPPORTED -> context.getString(R.string.dl_error_audio_unsupported)
            DownloadError.AUDIO_EXTRACT_FAILED -> context.getString(R.string.dl_error_audio_extract)
            DownloadError.OTHER -> context.getString(R.string.dl_error_other, error.message.orEmpty())
        }
    }

    /** Why an unavailable option is disabled, by option id. */
    fun optionReason(context: Context, optionId: String): String = when (optionId) {
        ExportOptions.VIDEO_720 -> context.getString(R.string.reason_no_720)
        ExportOptions.VIDEO_1080 -> context.getString(R.string.reason_no_1080)
        ExportOptions.VIDEO_MAX -> context.getString(R.string.reason_no_stream)
        ExportOptions.AUDIO -> context.getString(R.string.reason_no_audio)
        else -> context.getString(R.string.dl_error_option_unavailable)
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
