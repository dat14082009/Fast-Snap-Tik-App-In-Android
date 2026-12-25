package okhttp3

import java.net.URI

/**
 * Sandbox-only stand-in for the one OkHttp API that LinkParser uses (host extraction), so the JUnit
 * tests can run with plain kotlinc. Gradle builds use the real OkHttp and never see this file.
 */
class HttpUrl private constructor(val host: String) {
    companion object {
        fun String.toHttpUrlOrNull(): HttpUrl? = try {
            val uri = URI(this)
            val host = uri.host
            if (host == null || uri.scheme?.lowercase() !in setOf("http", "https")) null else HttpUrl(host.lowercase())
        } catch (e: Exception) {
            null
        }
    }
}
