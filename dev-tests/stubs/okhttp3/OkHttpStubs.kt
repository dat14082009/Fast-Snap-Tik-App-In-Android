package okhttp3

import java.io.Closeable
import java.io.IOException
import java.io.InputStream

/**
 * Sandbox-only stand-ins for the few OkHttp types the extractor sources touch, so kotlinc can
 * type-check them without Maven access. Gradle builds use the real OkHttp and never see this file.
 */
interface Callback {
    fun onFailure(call: Call, e: IOException)
    fun onResponse(call: Call, response: Response)
}

interface Call {
    fun enqueue(responseCallback: Callback)
    fun cancel()
    fun execute(): Response
}

class Cookie {
    val name: String = ""
    val value: String = ""
    val domain: String = ""
    val path: String = ""
    val expiresAt: Long = 0L
    fun matches(url: HttpUrl): Boolean = true
}

interface CookieJar {
    fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>)
    fun loadForRequest(url: HttpUrl): List<Cookie>
}

class ResponseBody {
    fun string(): String = ""
    fun byteStream(): InputStream = java.io.ByteArrayInputStream(ByteArray(0))
    fun contentLength(): Long = -1
}

class Headers {
    class Builder {
        fun add(name: String, value: String): Builder = this
        fun build(): Headers = Headers()
    }
}

class Request {
    val url: HttpUrl get() = with(HttpUrl) { "http://localhost/".toHttpUrlOrNull()!! }

    class Builder {
        fun url(url: String): Builder = this
        fun headers(headers: Headers): Builder = this
        fun header(name: String, value: String): Builder = this
        fun build(): Request = Request()
    }
}

class Response : Closeable {
    val code: Int = 200
    val isSuccessful: Boolean = true
    val body: ResponseBody? = null
    val request: Request = Request()
    fun header(name: String): String? = null
    override fun close() {}
}

class OkHttpClient {
    fun newCall(request: Request): Call = throw UnsupportedOperationException()

    class Builder {
        fun cookieJar(jar: CookieJar): Builder = this
        fun build(): OkHttpClient = OkHttpClient()
    }
}
