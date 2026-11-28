package com.stone.tiktoksave

import com.stone.tiktoksave.log.ChangelogParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Enforces the project rule "every change bumps the version and is recorded": the newest changelog
 * entry must match versionCode/versionName in build.gradle.kts, so a forgotten bump fails the build.
 */
class VersionConsistencyTest {

    /** Gradle runs unit tests from the module directory; also accept the project root. */
    private fun moduleFile(path: String): File =
        listOf(File(path), File("app/$path")).first { it.exists() }

    private val entries = ChangelogParser.parse(moduleFile("src/main/assets/changelog.md").readText())

    private val gradle = moduleFile("build.gradle.kts").readText()
    private val versionCode = Regex("""versionCode\s*=\s*(\d+)""").find(gradle)!!.groupValues[1].toInt()
    private val versionName = Regex("""versionName\s*=\s*"([^"]+)"""").find(gradle)!!.groupValues[1]

    @Test
    fun theNewestChangelogEntryMatchesTheCurrentVersion() {
        assertEquals(versionName, entries.first().versionName)
        assertEquals(versionCode, entries.first().versionCode)
    }

    @Test
    fun versionsGoDownFromNewestToOldestAndEveryEntryHasItems() {
        val codes = entries.map { it.versionCode }
        assertEquals(codes.sortedDescending(), codes)
        assertEquals("version codes must be unique", codes.size, codes.toSet().size)
        assertTrue(entries.all { it.items.isNotEmpty() })
    }

    @Test
    fun theFirstReleaseIsStillRecorded() {
        assertEquals(1, entries.last().versionCode)
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
