package com.stone.tiktoksave.ui

import android.content.Context
import com.stone.tiktoksave.R
import com.stone.tiktoksave.data.DownloadStatus
import com.stone.tiktoksave.data.ThemeChoice
import com.stone.tiktoksave.download.DownloadMessages
import com.stone.tiktoksave.extractor.ErrorInfo
import com.stone.tiktoksave.extractor.ExportOption
import com.stone.tiktoksave.extractor.ExportOptions
import com.stone.tiktoksave.log.LogLevel

/**
 * Turns backend values (error kinds, option ids, statuses...) into text in the language of [Context].
 * Backend code stays English; every user-visible sentence lives in strings.xml.
 */
object Texts {

    fun error(context: Context, info: ErrorInfo): String = DownloadMessages.error(context, info)

    fun optionTitle(context: Context, option: ExportOption): String {
        val id = option.id
        val imageIndex = ExportOptions.imageIndex(id)
        val clipIndex = ExportOptions.clipIndex(id)
        return when {
            id == ExportOptions.VIDEO_720 -> context.getString(R.string.option_mp4_720)
            id == ExportOptions.VIDEO_1080 -> context.getString(R.string.option_mp4_1080)
            id == ExportOptions.VIDEO_MAX -> {
                val quality = option.media?.quality
                if (quality != null) context.getString(R.string.option_mp4_max_quality, quality)
                else context.getString(R.string.option_mp4_max)
            }
            id == ExportOptions.AUDIO -> context.getString(R.string.option_audio)
            id == ExportOptions.IMAGE_ALL -> context.getString(R.string.option_images_all, option.media?.urls?.size ?: 0)
            imageIndex != null -> context.getString(R.string.option_image_n, imageIndex + 1)
            clipIndex != null -> context.getString(R.string.option_live_n, clipIndex + 1)
            else -> option.title
        }
    }

    fun optionReason(context: Context, option: ExportOption): String =
        DownloadMessages.optionReason(context, option.id)

    fun status(context: Context, status: DownloadStatus): String = when (status) {
        DownloadStatus.COMPLETED -> context.getString(R.string.status_completed)
        DownloadStatus.FAILED -> context.getString(R.string.status_failed)
        DownloadStatus.CANCELED -> context.getString(R.string.status_canceled)
    }

    fun theme(context: Context, choice: ThemeChoice): String = when (choice) {
        ThemeChoice.WHITE -> context.getString(R.string.theme_white)
        ThemeChoice.BLACK -> context.getString(R.string.theme_black)
    }

    fun logLevel(context: Context, level: LogLevel): String = when (level) {
        LogLevel.INFO -> context.getString(R.string.log_level_info)
        LogLevel.WARN -> context.getString(R.string.log_level_warn)
        LogLevel.ERROR -> context.getString(R.string.log_level_error)
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
