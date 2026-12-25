package com.stone.tiktoksave.log

import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList

enum class LogLevel(val label: String) {
    INFO("Info"),
    WARN("Warning"),
    ERROR("Error")
}

data class LogEntry(
    val time: Long,
    val level: LogLevel,
    val tag: String,
    val message: String
)

/**
  * The app log: keeps at most [CAPACITY] latest lines in memory and hands every line to [sink]
  * (writes a file on Android). It has no Android dependency, so it is unit-testable. Every message goes through
  * [LogRedactor] before being stored: cookies, tokens and the part of a link after "?" are never logged.
 */
object AppLog {
    const val CAPACITY = 500

    private val lock = Any()
    private val buffer = java.util.ArrayDeque<LogEntry>()
    private val listeners = CopyOnWriteArrayList<(List<LogEntry>) -> Unit>()

    /** Logging switch (a user setting). */
    @Volatile
    var enabled: Boolean = true

    /** Durable storage for every line (a file). */
    @Volatile
    var sink: ((LogEntry) -> Unit)? = null

    /** Called when the user clears the log, so the file is cleared too. */
    @Volatile
    var onClear: (() -> Unit)? = null

    @Volatile
    var clock: () -> Long = { System.currentTimeMillis() }

    fun i(tag: String, message: String) = add(LogLevel.INFO, tag, message)

    fun w(tag: String, message: String) = add(LogLevel.WARN, tag, message)

    fun e(tag: String, message: String) = add(LogLevel.ERROR, tag, message)

    fun add(level: LogLevel, tag: String, message: String) {
        if (!enabled) return
        val entry = LogEntry(clock(), level, tag, LogRedactor.redact(message))
        val snapshot = synchronized(lock) {
            buffer.addLast(entry)
            while (buffer.size > CAPACITY) buffer.pollFirst()
            buffer.toList()
        }
        // Logging must never break the main functionality.
        try {
            sink?.invoke(entry)
        } catch (t: Throwable) {
            // ignore
        }
        notifyListeners(snapshot)
    }

    fun snapshot(): List<LogEntry> = synchronized(lock) { buffer.toList() }

    /** Reloads the stored lines when the app starts (does not call the sink). */
    fun load(entries: List<LogEntry>) {
        val snapshot = synchronized(lock) {
            buffer.clear()
            entries.takeLast(CAPACITY).forEach { buffer.addLast(it) }
            buffer.toList()
        }
        notifyListeners(snapshot)
    }

    fun clear() {
        synchronized(lock) { buffer.clear() }
        try {
            onClear?.invoke()
        } catch (t: Throwable) {
            // ignore
        }
        notifyListeners(emptyList())
    }

    fun addListener(listener: (List<LogEntry>) -> Unit) {
        listeners.add(listener)
    }

    fun removeListener(listener: (List<LogEntry>) -> Unit) {
        listeners.remove(listener)
    }

    private fun notifyListeners(snapshot: List<LogEntry>) {
        for (listener in listeners) {
            try {
                listener(snapshot)
            } catch (t: Throwable) {
                // ignore
            }
        }
    }
}

/** Masks sensitive information and truncates before logging. */
object LogRedactor {
    private const val MAX_LENGTH = 600

    /** Link: keeps the path, drops everything after "?" or "#". */
    private val URL_TAIL = Regex("""(https?://[^\s?#]+)[?#]\S*""")

    /** Headers that carry credentials: masks the rest of the line. */
    private val HEADER = Regex("""(?i)\b(cookie|set-cookie|authorization)\b\s*[:=][^\n]*""")

    /** Common tokens of the form name=value. */
    private val TOKEN = Regex(
        """(?i)\b(ttwid|mstoken|x-bogus|a_bogus|sessionid|sid_tt|odin_tt|tt_chain_token|__ac_nonce|__ac_signature)\b\s*[:=]\s*[^\s;,&]+"""
    )

    fun redact(text: String): String {
        var out = URL_TAIL.replace(text) { it.groupValues[1] + "?…" }
        out = HEADER.replace(out) { it.groupValues[1] + ": ***" }
        out = TOKEN.replace(out) { it.groupValues[1] + "=***" }
        return if (out.length > MAX_LENGTH) out.take(MAX_LENGTH) + "…" else out
    }
}

object LogFormat {
    fun time(ms: Long): String = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.US).format(Date(ms))

    fun line(entry: LogEntry): String =
        "${time(entry.time)} [${entry.level.label}] ${entry.tag}: ${entry.message}"

    /** null = all levels. */
    fun filter(entries: List<LogEntry>, level: LogLevel?): List<LogEntry> =
        if (level == null) entries else entries.filter { it.level == level }

    /** Text for sharing: the device header, then the lines in chronological order. */
    fun toText(entries: List<LogEntry>, header: String): String =
        buildString {
            appendLine(header)
            appendLine()
            entries.forEach { appendLine(line(it)) }
        }
}

/** Every log line is one JSON object on one line (newlines inside the content are encoded). */
object LogCodec {
    fun encode(entry: LogEntry): String =
        JSONObject()
            .put("t", entry.time)
            .put("l", entry.level.name)
            .put("g", entry.tag)
            .put("m", entry.message)
            .toString()

    fun decode(line: String): LogEntry? = try {
        val o = JSONObject(line)
        LogEntry(o.getLong("t"), LogLevel.valueOf(o.getString("l")), o.optString("g", ""), o.optString("m", ""))
    } catch (e: Exception) {
        null
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
