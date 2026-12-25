package com.stone.tiktoksave.download

import android.content.Context
import android.os.SystemClock
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.stone.tiktoksave.App
import com.stone.tiktoksave.R
import com.stone.tiktoksave.data.DownloadStatus
import com.stone.tiktoksave.data.HistoryEntity
import com.stone.tiktoksave.extractor.ErrorInfo
import com.stone.tiktoksave.extractor.ExportOptions
import com.stone.tiktoksave.extractor.ExtractorException
import com.stone.tiktoksave.extractor.MediaKind
import com.stone.tiktoksave.extractor.ResolvedMedia
import com.stone.tiktoksave.extractor.VideoInfo
import com.stone.tiktoksave.log.AppLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/**
 * Extracts, then downloads one export option. Shared by the in-app Download button and by background
 * shares. Runs as a foreground service so the system does not kill it. All user-visible text is read
 * from resources in the app language.
 */
class DownloadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    private val container get() = (applicationContext as App).container
    private val notificationId = 1000 + (id.hashCode() and 0xFFFF)

    private var lastReportAt = 0L
    private var lastPercent = -2

    /** A context whose resources use the app language; set at the start of every run. */
    private lateinit var ctx: Context

    /** What is being downloaded, in the app language; stored in History even when the download fails. */
    private var label = "-"

    override suspend fun getForegroundInfo(): ForegroundInfo {
        val localized = container.localizedContext()
        return Notifications.foregroundInfo(
            localized, id, notificationId, localized.getString(R.string.stage_preparing), null
        )
    }

    override suspend fun doWork(): Result {
        ctx = container.localizedContext()
        val sourceUrl = inputData.getString(DownloadKeys.URL)
            ?: return Result.failure(errorData(ctx.getString(R.string.dl_error_missing_link)))
        val requestedOptionId = inputData.getString(DownloadKeys.OPTION) ?: ExportOptions.VIDEO_MAX

        var info: VideoInfo? = null
        try {
            AppLog.i(TAG, "Download started, requested option: $requestedOptionId")
            publish(DownloadKeys.STAGE_EXTRACT, -1, ctx.getString(R.string.stage_extracting))
            val extracted = container.extractor.extract(sourceUrl)
            info = extracted

            // Background shares always request a video option. A photo post with its own video downloads that
            // video; a single photo is downloaded straight away; several photos ask the user to open the app.
            val optionId = when (val plan = ExportOptions.backgroundPlan(extracted, requestedOptionId)) {
                is ExportOptions.BackgroundPlan.OpenApp -> {
                    AppLog.i(TAG, "Photo post with ${plan.photoCount} photos: asking the user to open the app")
                    Notifications.notifyOpenApp(ctx, notificationId + RESULT_OFFSET, sourceUrl, plan.photoCount)
                    return Result.success(workDataOf(DownloadKeys.NEEDS_APP to true))
                }
                is ExportOptions.BackgroundPlan.Download -> plan.optionId
            }
            if (optionId != requestedOptionId) {
                AppLog.i(TAG, "Single photo post: option $requestedOptionId changed to $optionId")
            }

            // A custom selection of photos (images_1_3_5) is not in the option list: it is built on the fly.
            ExportOptions.imageSelection(optionId)?.let { selection ->
                if (!extracted.isPhotoPost) {
                    throw DownloadException("Export option does not exist.", DownloadError.OPTION_NOT_FOUND)
                }
                val missing = selection.firstOrNull { it !in extracted.images.indices }
                if (missing != null) {
                    throw DownloadException("Image ${missing + 1} was not found.", DownloadError.IMAGE_NOT_FOUND, (missing + 1).toString())
                }
                return finishImages(extracted, selection)
            }

            val option = ExportOptions.build(extracted).firstOrNull { it.id == optionId }
                ?: throw DownloadException("Export option does not exist.", DownloadError.OPTION_NOT_FOUND)
            val media = option.media ?: throw DownloadException(
                option.disabledReason ?: "Export option is unavailable.",
                DownloadError.OPTION_UNAVAILABLE,
                option.id
            )

            if (option.kind == MediaKind.IMAGE) {
                val indices = if (option.id == ExportOptions.IMAGE_ALL) {
                    extracted.images.indices.toList()
                } else {
                    listOf(
                        ExportOptions.imageIndex(option.id)
                            ?: throw DownloadException("Invalid image option.", DownloadError.OPTION_NOT_FOUND)
                    )
                }
                return finishImages(extracted, indices)
            }

            // Video, the clip of an animated photo (also an MP4), or audio.
            val clipNumber = ExportOptions.clipIndex(option.id)?.plus(1)
            label = when {
                clipNumber != null -> ctx.getString(R.string.option_live_n, clipNumber)
                option.kind == MediaKind.VIDEO -> {
                    val quality = media.quality
                    if (quality != null) ctx.getString(R.string.label_mp4, quality) else ctx.getString(R.string.label_mp4_plain)
                }
                else -> ctx.getString(R.string.label_audio_plain)
            }
            publish(DownloadKeys.STAGE_DOWNLOAD, 0, extracted.title)

            val baseName = safeName("${extracted.author}_${extracted.id}" + (clipNumber?.let { "_live_$it" } ?: ""))
            val saved = if (option.kind == MediaKind.AUDIO) {
                saveAudio(extracted, media, baseName)
            } else {
                container.saver.save(
                    media = media,
                    kind = option.kind,
                    headers = extracted.requestHeaders,
                    baseName = baseName
                ) { done, total -> report(extracted.title, done, total) }
            }

            if (option.kind == MediaKind.AUDIO) {
                label = ctx.getString(R.string.label_audio, saved.extension.uppercase())
            }
            AppLog.i(TAG, "Saved $label: ${saved.bytes} bytes, ${saved.mime}")

            val poster = container.posters.cache(extracted.posterUrl, extracted.id, extracted.requestHeaders)
            record(extracted, label, DownloadStatus.COMPLETED, saved.uri.toString(), saved.mime, poster, null)
            Notifications.notifyDone(ctx, notificationId + RESULT_OFFSET, extracted.title, saved.uri, saved.mime)
            return Result.success(
                workDataOf(
                    DownloadKeys.FILE_URI to saved.uri.toString(),
                    DownloadKeys.MIME to saved.mime,
                    DownloadKeys.LABEL to label
                )
            )
        } catch (e: CancellationException) {
            AppLog.i(TAG, "Download cancelled")
            info?.let { withContext(NonCancellable) { record(it, label, DownloadStatus.CANCELED, null, null, null, null) } }
            throw e
        } catch (e: Exception) {
            val message = friendlyMessage(e)
            AppLog.e(TAG, "Download failed: ${e.javaClass.simpleName}: ${e.message}")
            info?.let { record(it, label, DownloadStatus.FAILED, null, null, null, message) }
            Notifications.notifyFailed(ctx, notificationId + RESULT_OFFSET, message)
            return Result.failure(errorData(message))
        }
    }

    /** Downloads the chosen photos, records them in History and reports the result. */
    private suspend fun finishImages(info: VideoInfo, indices: List<Int>): Result {
        label = if (indices.size == 1) ctx.getString(R.string.label_photo_plain) else ctx.getString(R.string.label_photos_all, indices.size)
        val savedImages = downloadImages(info, indices)
        label = imageLabel(savedImages, indices.size)
        AppLog.i(TAG, "Saved ${savedImages.size}/${indices.size} photos")
        val first = savedImages.first()
        val poster = container.posters.cache(info.posterUrl, info.id, info.requestHeaders)
        record(info, label, DownloadStatus.COMPLETED, first.uri.toString(), first.mime, poster, null)
        Notifications.notifyDone(ctx, notificationId + RESULT_OFFSET, info.title, first.uri, first.mime)
        return Result.success(
            workDataOf(
                DownloadKeys.FILE_URI to first.uri.toString(),
                DownloadKeys.MIME to first.mime,
                DownloadKeys.LABEL to label
            )
        )
    }

    /**
     * Audio comes from the video itself: the cheapest video is downloaded to the cache, its AAC track is copied
     * into an .m4a file, and the cache files are removed. When the video has no usable audio, the separate music
     * URL is downloaded instead if the post has one (photo posts do).
     */
    private suspend fun saveAudio(info: VideoInfo, media: ResolvedMedia, baseName: String): MediaStoreSaver.Saved {
        if (media.audioFromVideo) {
            try {
                val source = container.saver.downloadToCache(media, info.requestHeaders) { done, total -> report(info.title, done, total) }
                val output = File.createTempFile("audio-", ".${AudioSupport.EXTENSION}", applicationContext.cacheDir)
                try {
                    AudioExtractor.extract(source, output)
                    return container.saver.saveLocalFile(output, baseName, AudioSupport.EXTENSION, AudioSupport.MIME)
                } finally {
                    source.delete()
                    output.delete()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                val direct = info.audioUrl ?: throw e
                AppLog.w(TAG, "Audio extraction failed (${e.message}); using the separate audio URL instead")
                return saveDirectAudio(info, direct, baseName)
            }
        }
        return container.saver.save(media, MediaKind.AUDIO, info.requestHeaders, baseName) { done, total -> report(info.title, done, total) }
    }

    private suspend fun saveDirectAudio(info: VideoInfo, url: String, baseName: String): MediaStoreSaver.Saved =
        container.saver.save(ResolvedMedia(listOf(url), null, null, null), MediaKind.AUDIO, info.requestHeaders, baseName) { done, total ->
            report(info.title, done, total)
        }

    private suspend fun report(title: String, done: Long, total: Long) {
        val percent = if (total > 0) ((done * 100) / total).toInt().coerceIn(0, 100) else -1
        if (percent == lastPercent) return
        val now = SystemClock.elapsedRealtime()
        if (percent != 100 && now - lastReportAt < 400) return
        lastReportAt = now
        lastPercent = percent
        publish(DownloadKeys.STAGE_DOWNLOAD, percent, title)
    }

    /**
     * Downloads the photos one by one. A failing photo does not ruin the batch: an error is thrown only
     * when no photo could be downloaded. Cancelling stops at once; photos already saved are kept.
     */
    private suspend fun downloadImages(info: VideoInfo, indices: List<Int>): List<MediaStoreSaver.Saved> {
        val saved = ArrayList<MediaStoreSaver.Saved>()
        var firstFailure: IOException? = null
        for ((position, index) in indices.withIndex()) {
            val image = info.images.getOrNull(index) ?: throw DownloadException(
                "Image ${index + 1} was not found.", DownloadError.IMAGE_NOT_FOUND, (index + 1).toString()
            )
            publish(DownloadKeys.STAGE_DOWNLOAD, position * 100 / indices.size, "${info.title} (${position + 1}/${indices.size})")
            try {
                saved += container.saver.saveImage(
                    urls = image.urls,
                    headers = info.requestHeaders,
                    baseName = safeName("${info.author}_${info.id}_${index + 1}")
                ) { done, total -> reportImage(info.title, position, indices.size, done, total) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                AppLog.w(TAG, "Photo ${index + 1} failed: ${e.message}")
                if (firstFailure == null) firstFailure = e
            }
        }
        if (saved.isEmpty()) {
            throw firstFailure ?: DownloadException("No image could be downloaded.", DownloadError.NO_IMAGE_DOWNLOADED)
        }
        return saved
    }

    private fun imageLabel(saved: List<MediaStoreSaver.Saved>, total: Int): String = when {
        total == 1 -> ctx.getString(R.string.label_photo, saved.first().extension.uppercase())
        saved.size == total -> ctx.getString(R.string.label_photos_all, total)
        else -> ctx.getString(R.string.label_photos_partial, saved.size, total)
    }

    private suspend fun reportImage(title: String, position: Int, count: Int, done: Long, total: Long) {
        val within = if (total > 0) ((done * 100) / total).toInt().coerceIn(0, 100) else 0
        val percent = (position * 100 + within) / count
        if (percent == lastPercent) return
        val now = SystemClock.elapsedRealtime()
        if (percent != 100 && now - lastReportAt < 400) return
        lastReportAt = now
        lastPercent = percent
        publish(DownloadKeys.STAGE_DOWNLOAD, percent, "$title (${position + 1}/$count)")
    }

    private suspend fun publish(stage: String, percent: Int, text: String) {
        setProgress(workDataOf(DownloadKeys.STAGE to stage, DownloadKeys.PROGRESS to percent))
        try {
            setForeground(
                Notifications.foregroundInfo(ctx, id, notificationId, text, if (percent >= 0) percent else null)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // The system does not allow a foreground service right now: keep downloading anyway.
        }
    }

    private suspend fun record(
        info: VideoInfo,
        label: String,
        status: DownloadStatus,
        uri: String?,
        mime: String?,
        poster: String?,
        error: String?
    ) {
        container.history.add(
            HistoryEntity(
                videoId = info.id,
                title = info.title,
                author = info.author,
                posterPath = poster,
                fileUri = uri,
                mime = mime,
                label = label,
                status = status.name,
                errorMessage = error,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    /** The message shown to the user, in the app language. */
    private fun friendlyMessage(e: Exception): String = when (e) {
        is DownloadException -> DownloadMessages.download(ctx, e)
        is ExtractorException -> DownloadMessages.error(ctx, ErrorInfo.from(e))
        is IOException -> ctx.getString(R.string.error_network_retry)
        else -> ctx.getString(R.string.error_unknown, "${e.javaClass.simpleName}: ${e.message}")
    }

    private fun errorData(message: String): Data = workDataOf(DownloadKeys.ERROR to message)

    /** File name: {author}_{videoId}, special characters removed, accented letters kept. */
    private fun safeName(raw: String): String =
        raw.replace(Regex("[^\\p{L}\\p{N}_.-]+"), "_")
            .trim('_', '.', '-')
            .take(80)
            .ifEmpty { "tiktok" }

    private companion object {
        const val TAG = "Download"
        const val RESULT_OFFSET = 100_000
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
