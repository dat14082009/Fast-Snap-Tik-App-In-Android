package com.stone.tiktoksave

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Keeps the two language files in step: Vietnamese (values/strings.xml, the default) and English
 * (values-en/strings.xml). A missing translation, a mismatched placeholder or a text copied without being
 * translated fails the build instead of reaching a user.
 */
class StringResourcesTest {

    /** Gradle runs unit tests from the module directory; also accept the project root. */
    private fun moduleFile(path: String): File = listOf(File(path), File("app/$path")).first { it.exists() }

    private fun load(path: String): Map<String, String> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(moduleFile(path))
        val nodes = doc.getElementsByTagName("string")
        return (0 until nodes.length).associate {
            nodes.item(it).attributes.getNamedItem("name").nodeValue to nodes.item(it).textContent
        }
    }

    private val vi = load("src/main/res/values/strings.xml")
    private val en = load("src/main/res/values-en/strings.xml")

    private fun placeholders(text: String) = Regex("""%\d+\$[sd]""").findAll(text).map { it.value }.sorted().toList()

    /** Texts that are legitimately identical in both languages (names, formats, product words). */
    private val sameInBothLanguages = setOf(
        "app_name", "option_mp4_720", "option_mp4_1080", "label_mp4", "label_mp4_plain",
        "settings_about", "settings_theme", "settings_history", "settings_log"
    )

    @Test
    fun bothLanguagesDefineTheSameStrings() {
        assertEquals("only in Vietnamese: ${vi.keys - en.keys}", emptySet<String>(), vi.keys - en.keys)
        assertEquals("only in English: ${en.keys - vi.keys}", emptySet<String>(), en.keys - vi.keys)
    }

    @Test
    fun placeholdersMatchInBothLanguages() {
        for (name in vi.keys.intersect(en.keys)) {
            assertEquals("placeholders of '$name'", placeholders(vi.getValue(name)), placeholders(en.getValue(name)))
        }
    }

    @Test
    fun noStringIsEmpty() {
        assertTrue("empty: ${(vi + en).filterValues { it.isBlank() }.keys}", (vi + en).values.none { it.isBlank() })
    }

    @Test
    fun apostrophesAreEscapedBecauseAndroidRejectsRawOnes() {
        val bad = (vi.map { "vi:${it.key}" to it.value } + en.map { "en:${it.key}" to it.value })
            .filter { Regex("""(?<!\\)'""").containsMatchIn(it.second) }.map { it.first }
        assertTrue("unescaped apostrophe in $bad", bad.isEmpty())
    }

    @Test
    fun theEnglishFileContainsNoVietnamese() {
        val vietnamese = Regex("[àáảãạăằắẳẵặâầấẩẫậèéẻẽẹêềếểễệìíỉĩịòóỏõọôồốổỗộơờớởỡợùúủũụưừứửữựỳýỷỹỵđ]", RegexOption.IGNORE_CASE)
        val bad = en.filterValues { vietnamese.containsMatchIn(it) }.keys
        assertTrue("Vietnamese text in the English file: $bad", bad.isEmpty())
    }

    @Test
    fun textsAreTranslatedNotCopied() {
        val copied = vi.keys.intersect(en.keys).filter { vi[it] == en[it] } - sameInBothLanguages
        assertTrue("identical in both languages (translate them or allow them): $copied", copied.isEmpty())
    }

    @Test
    fun everyStringUsedInTheCodeExists() {
        val used = mutableSetOf<String>()
        moduleFile("src/main/java").walkTopDown().filter { it.extension == "kt" }.forEach { file ->
            Regex("""R\.string\.(\w+)""").findAll(file.readText()).forEach { used += it.groupValues[1] }
        }
        assertTrue("used but not defined: ${used - vi.keys}", (used - vi.keys).isEmpty())
        assertTrue("used but not defined in English: ${used - en.keys}", (used - en.keys).isEmpty())
    }

    @Test
    fun noStringIsLeftUnused() {
        val code = moduleFile("src/main/java").walkTopDown().filter { it.extension == "kt" }.joinToString("\n") { it.readText() }
        val unused = vi.keys.filter { !code.contains("R.string.$it") } - setOf("app_name")
        assertTrue("defined but never used: $unused", unused.isEmpty())
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
