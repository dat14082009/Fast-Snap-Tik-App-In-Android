package com.stone.tiktoksave

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Every Kotlin source of the app must end with the owner and author watermark (a comment block, so it changes
 * nothing at run time). A new file without it fails the build.
 */
class WatermarkTest {

    private fun moduleDir(path: String): File = listOf(File(path), File("app/$path")).first { it.exists() }

    /** The block: a dashed line, the owner and author lines, and a closing dashed line at the very end. */
    private val block = Regex("""// -{62}\n// Owner: Stone\n// Author: Claude \(Anthropic\)\n// -{62}\s*$""")

    @Test
    fun everyAppSourceFileEndsWithTheWatermark() {
        val missing = listOf("src/main/java", "src/test/java").flatMap { dir ->
            moduleDir(dir).walkTopDown().filter { it.extension == "kt" }.filterNot { file ->
                block.containsMatchIn(file.readText())
            }.map { it.name }.toList()
        }
        assertTrue("files without the watermark: $missing", missing.isEmpty())
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
