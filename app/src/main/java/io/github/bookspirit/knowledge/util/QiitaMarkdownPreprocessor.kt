/*
 * Copyright 2026 bookspirit
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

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
