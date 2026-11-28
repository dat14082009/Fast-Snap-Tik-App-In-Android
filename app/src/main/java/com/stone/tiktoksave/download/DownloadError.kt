package com.stone.tiktoksave.download

import java.io.IOException

/** Machine-readable kind of a download failure. The UI maps it to a message in the app language. */
enum class DownloadError {
    NO_DATA,
    LINK_EXPIRED,
    EMPTY_FILE,
    INCOMPLETE,
    CANNOT_CREATE_FILE,
    CANNOT_WRITE_FILE,
    IMAGE_TOO_LARGE,
    IMAGE_NOT_READABLE,
    IMAGE_CONVERT_FAILED,
    HTTP_ERROR,
    CONNECT_FAILED,
    OPTION_NOT_FOUND,
    OPTION_UNAVAILABLE,
    IMAGE_NOT_FOUND,
    NO_IMAGE_DOWNLOADED,
    MISSING_LINK,
    NO_AUDIO_TRACK,
    AUDIO_UNSUPPORTED,
    AUDIO_EXTRACT_FAILED,
    OTHER
}

/**
 * A download failure. [message] is English backend text (for logs); [kind] and [arg] let the UI build a
 * message in the app language (arg: HTTP code, photo number, option id, folder name...).
 */
class DownloadException(
    message: String,
    val kind: DownloadError = DownloadError.OTHER,
    val arg: String? = null
) : IOException(message)

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
