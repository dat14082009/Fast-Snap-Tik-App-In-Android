package com.stone.tiktoksave.log

data class ChangelogEntry(
    val versionName: String,
    val versionCode: Int,
    val items: List<String>
)

/**
  * Reads the changelog asset files. Format:
 *   ## 1.2.0 (versionCode 3)
  *   - One item; it may continue on the next line by indenting two spaces.
 */
object ChangelogParser {
    private val HEADER = Regex("""^##\s+(\S+)\s+\(versionCode\s+(\d+)\)\s*$""")

    fun parse(text: String): List<ChangelogEntry> {
        val out = ArrayList<ChangelogEntry>()
        var name: String? = null
        var code = 0
        var items = ArrayList<String>()

        fun flush() {
            val current = name
            if (current != null) out += ChangelogEntry(current, code, items.toList())
        }

        for (raw in text.lines()) {
            val line = raw.trimEnd()
            val header = HEADER.matchEntire(line)
            if (header != null) {
                flush()
                name = header.groupValues[1]
                code = header.groupValues[2].toInt()
                items = ArrayList()
                continue
            }
            if (name == null) continue
            when {
                line.startsWith("- ") -> items += line.removePrefix("- ").trim()
                line.startsWith("  ") && line.isNotBlank() && items.isNotEmpty() ->
                    items[items.lastIndex] = items.last() + " " + line.trim()
            }
        }
        flush()
        return out
    }
}

object UpdateNotice {
    /**
      * Whether to show the "updated" notice.
      * [seenCode]: the version code the user last saw the notice for (null if never stored).
      * [upgraded]: the app was installed over an older version (not a fresh install).
     */
    fun shouldShow(seenCode: Int?, currentCode: Int, upgraded: Boolean): Boolean =
        if (seenCode == null) upgraded else currentCode > seenCode
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
