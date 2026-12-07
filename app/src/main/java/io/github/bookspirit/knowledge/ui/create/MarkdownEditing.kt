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

package io.github.bookspirit.knowledge.ui.create

/** Text edits available from the editor's Markdown toolbar. */

enum class MarkdownAction {
    Heading,
    Bold,
    Italic,
    Strikethrough,
    InlineCode,
    CodeBlock,
    Quote,
    BulletList,
    NumberedList,
    Link,
}

data class MarkdownEdit(
    val text: String,
    val selectionStart: Int,
    val selectionEnd: Int,
)

/**
 * Pure Markdown editing helpers. Selection-aware so toolbar buttons feel native:
 * wrapping actions keep a selection, empty selections insert a selected placeholder,
 * and line prefixes work on every selected line.
 */
object MarkdownEditing {
    fun apply(
        action: MarkdownAction,
        text: String,
        selectionStart: Int,
        selectionEnd: Int,
    ): MarkdownEdit {
        val from = minOf(selectionStart, selectionEnd).coerceIn(0, text.length)
        val to = maxOf(selectionStart, selectionEnd).coerceIn(from, text.length)
        return when (action) {
            MarkdownAction.Bold -> wrap(text, from, to, "**", "**", "text")
            MarkdownAction.Italic -> wrap(text, from, to, "*", "*", "text")
            MarkdownAction.Strikethrough -> wrap(text, from, to, "~~", "~~", "text")
            MarkdownAction.InlineCode -> wrap(text, from, to, "`", "`", "code")
            MarkdownAction.CodeBlock -> codeBlock(text, from, to)
            MarkdownAction.Heading -> prefixLines(text, from, to) { "## " }
            MarkdownAction.Quote -> prefixLines(text, from, to) { "> " }
            MarkdownAction.BulletList -> prefixLines(text, from, to) { "- " }
            MarkdownAction.NumberedList -> prefixLines(text, from, to) { index -> "${index + 1}. " }
            MarkdownAction.Link -> link(text, from, to)
        }
    }

    private fun wrap(
        text: String,
        from: Int,
        to: Int,
        prefix: String,
        suffix: String,
        placeholder: String,
    ): MarkdownEdit {
        val selected = text.substring(from, to)
        val content = selected.ifEmpty { placeholder }
        val newText = text.replaceRange(from, to, prefix + content + suffix)
        val contentStart = from + prefix.length
        return MarkdownEdit(newText, contentStart, contentStart + content.length)
    }

    private fun codeBlock(text: String, from: Int, to: Int): MarkdownEdit {
        val content = text.substring(from, to).ifEmpty { "code" }
        val leading = if (from > 0 && text[from - 1] != '\n') "\n" else ""
        val trailing = if (to < text.length && text[to] != '\n') "\n" else ""
        val replacement = leading + "```\n" + content + "\n```" + trailing
        val newText = text.replaceRange(from, to, replacement)
        val contentStart = from + leading.length + 4
        return MarkdownEdit(newText, contentStart, contentStart + content.length)
    }

    private fun prefixLines(
        text: String,
        from: Int,
        to: Int,
        prefixFor: (Int) -> String,
    ): MarkdownEdit {
        val lineStart = if (from == 0) {
            0
        } else {
            text.lastIndexOf('\n', from - 1).let { if (it < 0) 0 else it + 1 }
        }
        val selectionEndsWithNewline = to > from && text[to - 1] == '\n'
        val lineEnd = when {
            to > from -> if (selectionEndsWithNewline) to - 1 else to
            else -> text.indexOf('\n', from).let { if (it < 0) text.length else it }
        }
        val block = text.substring(lineStart, lineEnd)
        val transformed = block.split('\n')
            .mapIndexed { index, line -> prefixFor(index) + line }
            .joinToString("\n")
        val newText = text.replaceRange(lineStart, lineEnd, transformed)
        return if (to > from) {
            MarkdownEdit(newText, lineStart, lineStart + transformed.length)
        } else {
            val cursor = from + prefixFor(0).length
            MarkdownEdit(newText, cursor, cursor)
        }
    }

    private fun link(text: String, from: Int, to: Int): MarkdownEdit {
        val selected = text.substring(from, to)
        val label = selected.ifEmpty { "text" }
        val newText = text.replaceRange(from, to, "[$label](url)")
        return if (selected.isEmpty()) {
            val labelStart = from + 1
            MarkdownEdit(newText, labelStart, labelStart + label.length)
        } else {
            val urlStart = from + label.length + 3
            MarkdownEdit(newText, urlStart, urlStart + 3)
        }
    }
}
