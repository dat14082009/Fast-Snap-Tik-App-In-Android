package com.stone.tiktoksave.data

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Room with KSP 2 fails to compile a DAO whose suspend function returns nothing (Unit): "unexpected jvm signature V".
 * This test scans every DAO source and fails when a suspend function has no return type, so the build error is
 * caught here instead of on the next Gradle build.
 */
class DaoSignatureTest {

    private fun moduleDir(path: String): File = listOf(File(path), File("app/$path")).first { it.exists() }

    /** A suspend function whose parameter list is followed by nothing: no return type. */
    private val unitSuspend = Regex("""^\s*suspend fun\s+(\w+)\(.*\)\s*$""")

    private fun daoSources() = moduleDir("src/main/java").walkTopDown()
        .filter { it.extension == "kt" && it.readText().contains("@Dao") }.toList()

    @Test
    fun thereIsAtLeastOneDaoToCheck() {
        assertTrue(daoSources().isNotEmpty())
    }

    @Test
    fun noSuspendDaoFunctionReturnsUnit() {
        val offenders = daoSources().flatMap { file ->
            file.readLines().mapNotNull { line -> unitSuspend.find(line)?.let { "${file.name}: ${it.groupValues[1]}" } }
        }
        assertTrue("suspend DAO functions without a return type (make them return Int or Long): $offenders", offenders.isEmpty())
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
