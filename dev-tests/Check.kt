/** Minimal assertion helper for the pure-Kotlin tests (no test framework needed). */
object Check {
    var passed = 0
    var failed = 0

    fun that(condition: Boolean, message: String) {
        if (condition) {
            passed++
            println("  ok:   $message")
        } else {
            failed++
            println("  FAIL: $message")
        }
    }

    fun section(title: String) = println(title)
}
