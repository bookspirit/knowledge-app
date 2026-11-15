package io.github.bookspirit.knowledge.util

/**
 * Qiita articles use a small set of site-specific Markdown directives on top of
 * CommonMark/GFM. The Compose renderer supports GitHub alerts, so convert
 *
 * ```
 * :::note info
 * text
 * :::
 * ```
 *
 * into a `> [!NOTE]` blockquote alert instead of showing the raw `:::` lines.
 */
object QiitaMarkdownPreprocessor {

    private val openNote = Regex(
        pattern = """^\s*:::note(?:\s+(info|warn|alert))?(?:\s+.*)?$""",
        option = RegexOption.IGNORE_CASE,
    )

    fun preprocess(markdown: String): String {
        if (!markdown.contains(":::note")) return markdown
        val output = StringBuilder(markdown.length + 64)
        var insideNote = false
        markdown.lineSequence().forEachIndexed { index, rawLine ->
            val line = rawLine
            if (!insideNote) {
                val match = openNote.find(line)
                if (match == null) {
                    if (index > 0) output.append('\n')
                    output.append(line)
                } else {
                    val kind = when (match.groupValues[1].lowercase()) {
                        "warn" -> "WARNING"
                        "alert" -> "CAUTION"
                        else -> "NOTE"
                    }
                    if (index > 0) output.append('\n')
                    output.append("> [!")
                    output.append(kind)
                    output.append("]\n>")
                    insideNote = true
                }
            } else if (line.trim() == ":::") {
                insideNote = false
                output.append('\n')
            } else {
                output.append('\n')
                if (line.isBlank()) {
                    output.append('>')
                } else {
                    output.append("> ")
                    output.append(line)
                }
            }
        }
        return output.toString()
    }
}
