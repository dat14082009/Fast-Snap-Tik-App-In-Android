package com.stone.tiktoksave.download

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer

/**
 * Takes the audio track out of a video file and writes it to an .m4a file. The AAC samples are copied as they
 * are (no re-encoding), so it is fast and loses no quality. TikTok and Douyin audio is AAC.
 */
object AudioExtractor {
    private const val BUFFER_SIZE = 512 * 1024

    /** Throws [DownloadException] (with a kind) when the video has no audio, or in a format that cannot be copied. */
    fun extract(source: File, target: File) {
        val extractor = MediaExtractor()
        try {
            try {
                extractor.setDataSource(source.absolutePath)
            } catch (e: IOException) {
                throw DownloadException("Could not open the downloaded video: ${e.message}", DownloadError.AUDIO_EXTRACT_FAILED)
            }
            val mimes = (0 until extractor.trackCount).map { extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME) }
            val index = AudioSupport.firstAudioTrack(mimes)
            if (index < 0) throw DownloadException("The video has no audio track.", DownloadError.NO_AUDIO_TRACK)
            if (!AudioSupport.canCopyToM4a(mimes[index])) {
                throw DownloadException("The audio format ${mimes[index]} cannot be copied to M4A.", DownloadError.AUDIO_UNSUPPORTED)
            }
            extractor.selectTrack(index)
            copyTrack(extractor, extractor.getTrackFormat(index), target)
        } finally {
            extractor.release()
        }
    }

    private fun copyTrack(extractor: MediaExtractor, format: MediaFormat, target: File) {
        val muxer = MediaMuxer(target.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var started = false
        try {
            val output = muxer.addTrack(format)
            muxer.start()
            started = true
            val buffer = ByteBuffer.allocate(BUFFER_SIZE)
            val info = MediaCodec.BufferInfo()
            var samples = 0
            while (true) {
                buffer.clear()
                val size = extractor.readSampleData(buffer, 0)
                if (size < 0) break
                info.set(0, size, extractor.sampleTime, extractor.sampleFlags)
                muxer.writeSampleData(output, buffer, info)
                samples++
                extractor.advance()
            }
            if (samples == 0) throw DownloadException("The audio track is empty.", DownloadError.NO_AUDIO_TRACK)
        } catch (e: DownloadException) {
            throw e
        } catch (e: Exception) {
            throw DownloadException("Audio extraction failed: ${e.message}", DownloadError.AUDIO_EXTRACT_FAILED)
        } finally {
            if (started) {
                try {
                    muxer.stop()
                } catch (e: Exception) {
                    // The output may be unusable after an error; the caller deletes it.
                }
            }
            muxer.release()
        }
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
