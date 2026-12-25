package com.stone.tiktoksave

import com.stone.tiktoksave.log.ChangelogParser
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/** The Vietnamese and English changelogs must describe the same versions, item for item. */
class ChangelogParityTest {

    private fun moduleFile(path: String): File = listOf(File(path), File("app/$path")).first { it.exists() }

    private val vi = ChangelogParser.parse(moduleFile("src/main/assets/changelog.md").readText())
    private val en = ChangelogParser.parse(moduleFile("src/main/assets/changelog.en.md").readText())

    private val gradle = moduleFile("build.gradle.kts").readText()
    private val versionCode = Regex("""versionCode\s*=\s*(\d+)""").find(gradle)!!.groupValues[1].toInt()
    private val versionName = Regex("""versionName\s*=\s*"([^"]+)"""").find(gradle)!!.groupValues[1]

    @Test
    fun bothChangelogsListTheSameVersionsInTheSameOrder() {
        assertEquals(vi.map { it.versionName to it.versionCode }, en.map { it.versionName to it.versionCode })
    }

    @Test
    fun everyVersionHasTheSameNumberOfItemsInBothLanguages() {
        assertEquals(vi.map { it.items.size }, en.map { it.items.size })
    }

    @Test
    fun theEnglishChangelogAlsoStartsAtTheCurrentVersion() {
        assertEquals(versionName, en.first().versionName)
        assertEquals(versionCode, en.first().versionCode)
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
