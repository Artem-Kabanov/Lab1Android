package report

@DslMarker
annotation class ReportDsl

@ReportDsl
class ReportBuilder(private val indent: String = "") {
    private val lines = mutableListOf<String>()
    fun metric(title: String, value: () -> Any?) {
        lines += "$indent$title: ${value()}"
    }
    fun section(title: String, block: ReportBuilder.() -> Unit) {
        lines += "$indent$title"
        lines += ReportBuilder("$indent  ").apply(block).render()
    }
    fun render(): String = lines.joinToString("\n")
}

fun report(block: ReportBuilder.() -> Unit): String = ReportBuilder().apply(block).render()
