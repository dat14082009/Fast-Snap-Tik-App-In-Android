package com.stone.tiktoksave.log

import android.content.Context
import java.io.File
import java.util.concurrent.Executors

/**
  * Stores the log in app-log.jsonl (one JSON object per line). When it grows past about 1000 lines it is cut to
  * the last [AppLog.CAPACITY] lines. Writing runs on a dedicated thread so the app is never slowed down.
 */
class LogFile(context: Context) {
    private val file = File(context.filesDir, "app-log.jsonl")
    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "log-writer").apply { isDaemon = true }
    }
    private var count = -1

    fun load(): List<LogEntry> = try {
        if (!file.exists()) {
            emptyList()
        } else {
            file.readLines(Charsets.UTF_8).mapNotNull { LogCodec.decode(it) }.takeLast(AppLog.CAPACITY)
        }
    } catch (e: Exception) {
        emptyList()
    }

    fun append(entry: LogEntry) {
        executor.execute { appendNow(entry) }
    }

    /** Clearing shares the write queue with writing so the order is always correct. */
    fun clear() {
        executor.execute {
            clearNow()
        }
    }

    /** Writes right away on the calling thread (used when the app is about to crash). */
    @Synchronized
    fun appendNow(entry: LogEntry) {
        try {
            if (count < 0) count = if (file.exists()) file.readLines(Charsets.UTF_8).size else 0
            file.appendText(LogCodec.encode(entry) + "\n", Charsets.UTF_8)
            count++
            if (count > MAX_LINES) trim()
        } catch (e: Exception) {
            // A failing log write must never break the app.
        }
    }

    @Synchronized
    private fun clearNow() {
        try {
            file.delete()
        } catch (e: Exception) {
            // ignore
        }
        count = 0
    }

    private fun trim() {
        val keep = file.readLines(Charsets.UTF_8).takeLast(AppLog.CAPACITY)
        file.writeText(keep.joinToString("\n") + "\n", Charsets.UTF_8)
        count = keep.size
    }

    private companion object {
        const val MAX_LINES = 1000
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
