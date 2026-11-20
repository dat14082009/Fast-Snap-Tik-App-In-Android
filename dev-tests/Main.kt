import kotlin.system.exitProcess

fun main() {
    exportOptionsTests()
    shareFlowTests()
    println()
    println("PASSED ${Check.passed}, FAILED ${Check.failed}")
    if (Check.failed > 0) exitProcess(1)
}
