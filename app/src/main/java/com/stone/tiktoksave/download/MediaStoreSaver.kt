package com.stone.tiktoksave.download

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.stone.tiktoksave.extractor.MediaKind
import com.stone.tiktoksave.extractor.ResolvedMedia
import com.stone.tiktoksave.extractor.web.await
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException

/**
  * Saves video and audio into Download/TikTokSave and photos into Pictures/TikTokSave, through MediaStore
  * (scoped storage), so no storage permission is needed on Android 10 and above. A file stays pending
  * until the download finishes; cancelling or failing deletes it.
 */
class MediaStoreSaver(private val context: Context, private val client: OkHttpClient) {

    data class Saved(val uri: Uri, val mime: String, val extension: String, val bytes: Long)

    suspend fun save(
        media: ResolvedMedia,
        kind: MediaKind,
        headers: Map<String, String>,
        baseName: String,
        onProgress: suspend (done: Long, total: Long) -> Unit
    ): Saved = withContext(Dispatchers.IO) {
        val response = openFirstAvailable(media.urls, headers)
        response.use { resp ->
            val body = resp.body ?: throw DownloadException("The server returned no data.", DownloadError.NO_DATA)

            val contentType = resp.header("Content-Type").orEmpty().lowercase()
            if (contentType.startsWith("text/") || "json" in contentType) {
                throw DownloadException("The download link expired or was blocked (the server did not return a media file).", DownloadError.LINK_EXPIRED)
            }

            val (extension, mime) = resolveType(kind, resp, contentType)
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "$baseName.$extension")
                put(MediaStore.MediaColumns.MIME_TYPE, mime)
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/TikTokSave")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw DownloadException("Could not create the file in the Download folder.", DownloadError.CANNOT_CREATE_FILE, "Download")

            var completed = false
            try {
                val total = body.contentLength()
                var written = 0L
                val output = resolver.openOutputStream(uri)
                    ?: throw DownloadException("Could not open the file for writing.", DownloadError.CANNOT_WRITE_FILE)
                output.use { out ->
                    val input = body.byteStream()
                    val buffer = ByteArray(BUFFER_SIZE)
                    while (true) {
                        ensureActive()
                        val read = input.read(buffer)
                        if (read < 0) break
                        out.write(buffer, 0, read)
                        written += read
                        onProgress(written, total)
                    }
                    out.flush()
                }
                if (written == 0L) throw DownloadException("The downloaded file is empty.", DownloadError.EMPTY_FILE)
                if (total > 0 && written < total) {
                    throw DownloadException("The downloaded file is incomplete. Try again.", DownloadError.INCOMPLETE)
                }

                val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
                resolver.update(uri, done, null, null)
                completed = true
                Saved(uri, mime, extension, written)
            } finally {
                if (!completed) {
                    withContext(NonCancellable) { runCatching { resolver.delete(uri, null, null) } }
                }
            }
        }
    }

    /**
     * Downloads the media into the app's cache folder instead of the user's storage. Used for an intermediate
     * file (a video that is only needed to extract its audio). The caller must delete the file.
     */
    suspend fun downloadToCache(
        media: ResolvedMedia,
        headers: Map<String, String>,
        onProgress: suspend (done: Long, total: Long) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val file = File.createTempFile("source-", ".mp4", context.cacheDir)
        var completed = false
        try {
            openFirstAvailable(media.urls, headers).use { resp ->
                val body = resp.body ?: throw DownloadException("The server returned no data.", DownloadError.NO_DATA)
                val contentType = resp.header("Content-Type").orEmpty().lowercase()
                if (contentType.startsWith("text/") || "json" in contentType) {
                    throw DownloadException("The download link expired or was blocked (the server did not return a media file).", DownloadError.LINK_EXPIRED)
                }
                val total = body.contentLength()
                var written = 0L
                file.outputStream().use { out ->
                    val input = body.byteStream()
                    val buffer = ByteArray(BUFFER_SIZE)
                    while (true) {
                        ensureActive()
                        val read = input.read(buffer)
                        if (read < 0) break
                        out.write(buffer, 0, read)
                        written += read
                        onProgress(written, total)
                    }
                }
                if (written == 0L) throw DownloadException("The downloaded file is empty.", DownloadError.EMPTY_FILE)
                if (total > 0 && written < total) {
                    throw DownloadException("The downloaded file is incomplete. Try again.", DownloadError.INCOMPLETE)
                }
            }
            completed = true
            file
        } finally {
            if (!completed) file.delete()
        }
    }

    /** Copies a finished local file into Download/TikTokSave through MediaStore (same place as downloaded videos). */
    suspend fun saveLocalFile(file: File, baseName: String, extension: String, mime: String): Saved =
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "$baseName.$extension")
                put(MediaStore.MediaColumns.MIME_TYPE, mime)
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/TikTokSave")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw DownloadException("Could not create the file in the Download folder.", DownloadError.CANNOT_CREATE_FILE, "Download")
            var completed = false
            try {
                val size = file.length()
                if (size == 0L) throw DownloadException("The downloaded file is empty.", DownloadError.EMPTY_FILE)
                val output = resolver.openOutputStream(uri)
                    ?: throw DownloadException("Could not open the file for writing.", DownloadError.CANNOT_WRITE_FILE)
                output.use { out -> file.inputStream().use { it.copyTo(out) } }
                resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
                completed = true
                Saved(uri, mime, extension, size)
            } finally {
                if (!completed) {
                    withContext(NonCancellable) { runCatching { resolver.delete(uri, null, null) } }
                }
            }
        }

    /**
      * Downloads one photo. Keeps the original format when Android can read it (JPEG, PNG, WebP, GIF, BMP;
      * HEIC from Android 9; AVIF from Android 12), otherwise decodes it and saves it as JPEG.
     */
    suspend fun saveImage(
        urls: List<String>,
        headers: Map<String, String>,
        baseName: String,
        onProgress: suspend (done: Long, total: Long) -> Unit
    ): Saved = withContext(Dispatchers.IO) {
        val response = openFirstAvailable(urls, headers)
        val raw: ByteArray = response.use { resp ->
            val body = resp.body ?: throw DownloadException("The server returned no data.", DownloadError.NO_DATA)
            val contentType = resp.header("Content-Type").orEmpty().lowercase()
            if (contentType.startsWith("text/") || "json" in contentType) {
                throw DownloadException("The photo link expired or was blocked (the server did not return an image).", DownloadError.LINK_EXPIRED)
            }
            val total = body.contentLength()
            val buffer = ByteArrayOutputStream()
            val chunk = ByteArray(16 * 1024)
            val input = body.byteStream()
            var read = 0L
            while (true) {
                ensureActive()
                val n = input.read(chunk)
                if (n < 0) break
                buffer.write(chunk, 0, n)
                read += n
                if (read > MAX_IMAGE_BYTES) throw DownloadException("The image is too large.", DownloadError.IMAGE_TOO_LARGE)
                onProgress(read, total)
            }
            if (total > 0 && read < total) throw DownloadException("The downloaded image is incomplete. Try again.", DownloadError.INCOMPLETE)
            buffer.toByteArray()
        }
        if (raw.isEmpty()) throw DownloadException("The downloaded image is empty.", DownloadError.EMPTY_FILE)

        val bytes: ByteArray
        val extension: String
        val mime: String
        when (val plan = ImageFormats.plan(raw, Build.VERSION.SDK_INT)) {
            is ImageFormats.Plan.Keep -> {
                bytes = raw
                extension = plan.detected.extension
                mime = plan.detected.mime
            }
            ImageFormats.Plan.ConvertToJpeg -> {
                bytes = toJpeg(raw)
                extension = "jpg"
                mime = "image/jpeg"
            }
        }

        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "$baseName.$extension")
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/TikTokSave")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw DownloadException("Could not create the file in the Pictures folder.", DownloadError.CANNOT_CREATE_FILE, "Pictures")

        var completed = false
        try {
            resolver.openOutputStream(uri)?.use { out ->
                out.write(bytes)
                out.flush()
            } ?: throw DownloadException("Could not open the file for writing.", DownloadError.CANNOT_WRITE_FILE)
            val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
            resolver.update(uri, done, null, null)
            completed = true
            Saved(uri, mime, extension, bytes.size.toLong())
        } finally {
            if (!completed) {
                withContext(NonCancellable) { runCatching { resolver.delete(uri, null, null) } }
            }
        }
    }

    private fun toJpeg(raw: ByteArray): ByteArray {
        val bitmap = BitmapFactory.decodeByteArray(raw, 0, raw.size)
            ?: throw DownloadException("This device cannot read this image format, so it cannot be converted to JPEG.", DownloadError.IMAGE_NOT_READABLE)
        try {
            val out = ByteArrayOutputStream()
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)) {
                throw DownloadException("Could not convert the image to JPEG.", DownloadError.IMAGE_CONVERT_FAILED)
            }
            return out.toByteArray()
        } finally {
            bitmap.recycle()
        }
    }

    /** Tries the fallback URLs in turn; returns the first successful response. */
    private suspend fun openFirstAvailable(urls: List<String>, headers: Map<String, String>): Response {
        var lastError: IOException? = null
        var lastCode = 0
        for (url in urls) {
            try {
                val builder = Request.Builder().url(url)
                headers.forEach { (name, value) -> builder.header(name, value) }
                val response = client.newCall(builder.build()).await()
                if (response.isSuccessful) return response
                lastCode = response.code
                response.close()
            } catch (e: IOException) {
                lastError = e
            }
        }
        when (lastCode) {
            401, 403, 410 -> throw DownloadException(
                "The download link expired or was blocked (HTTP $lastCode). Try again.", DownloadError.LINK_EXPIRED, lastCode.toString()
            )
            0 -> throw lastError ?: DownloadException("Could not connect to the download server.", DownloadError.CONNECT_FAILED)
            else -> throw DownloadException("The download server returned HTTP $lastCode.", DownloadError.HTTP_ERROR, lastCode.toString())
        }
    }

    /** Video is always MP4. Audio keeps the source's own format (mp3 or m4a). */
    private fun resolveType(kind: MediaKind, response: Response, contentType: String): Pair<String, String> {
        if (kind == MediaKind.VIDEO) return "mp4" to "video/mp4"
        val path = response.request.url.encodedPath.lowercase()
        return if ("mpeg" in contentType || "mp3" in contentType || path.endsWith(".mp3")) {
            "mp3" to "audio/mpeg"
        } else {
            "m4a" to "audio/mp4"
        }
    }

    private companion object {
        const val BUFFER_SIZE = 64 * 1024
        const val MAX_IMAGE_BYTES = 30L * 1024 * 1024
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
