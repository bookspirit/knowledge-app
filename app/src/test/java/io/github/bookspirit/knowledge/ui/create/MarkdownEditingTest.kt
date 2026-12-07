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

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MarkdownEditingTest {

    private fun apply(action: MarkdownAction, text: String, start: Int = text.length, end: Int = start) =
        MarkdownEditing.apply(action, text, start, end)

    @Test
    fun `wrapping actions insert a selected placeholder when nothing is selected`() {
        val bold = apply(MarkdownAction.Bold, "")
        assertEquals("**text**", bold.text)
        assertEquals("text", bold.text.substring(bold.selectionStart, bold.selectionEnd))

        val code = apply(MarkdownAction.InlineCode, "abc", 1)
        assertEquals("a`code`bc", code.text)
        assertEquals("code", code.text.substring(code.selectionStart, code.selectionEnd))
    }

    @Test
    fun `wrapping actions keep the selected text`() {
        val edit = apply(MarkdownAction.Italic, "hello world", 6, 11)
        assertEquals("hello *world*", edit.text)
        assertEquals("world", edit.text.substring(edit.selectionStart, edit.selectionEnd))

        val strike = apply(MarkdownAction.Strikethrough, "hello", 0, 5)
        assertEquals("~~hello~~", strike.text)
    }

    @Test
    fun `code block wraps the selection and keeps code selected`() {
        val edit = apply(MarkdownAction.CodeBlock, "before", 0, 6)
        assertEquals("```\nbefore\n```", edit.text)
        assertEquals("before", edit.text.substring(edit.selectionStart, edit.selectionEnd))
    }

    @Test
    fun `heading prefixes the current line without moving the cursor off the line`() {
        val text = "first\nsecond"
        val edit = apply(MarkdownAction.Heading, text, start = 9, end = 9)
        assertEquals("first\n## second", edit.text)
        assertEquals(12, edit.selectionStart)
        assertEquals(12, edit.selectionEnd)
    }

    @Test
    fun `list and quote actions prefix every selected line`() {
        val text = "one\ntwo\n"
        val bullets = apply(MarkdownAction.BulletList, text, 0, text.length)
        assertEquals("- one\n- two\n", bullets.text)

        val quoted = apply(MarkdownAction.Quote, "one\ntwo", 4, 7)
        assertEquals("one\n> two", quoted.text)

        val numbered = apply(MarkdownAction.NumberedList, "a\nb\nc", 0, 5)
        assertEquals("1. a\n2. b\n3. c", numbered.text)
    }

    @Test
    fun `link action selects the label for new links and the url for existing text`() {
        val newLink = apply(MarkdownAction.Link, "see ", 4)
        assertEquals("see [text](url)", newLink.text)
        assertEquals("text", newLink.text.substring(newLink.selectionStart, newLink.selectionEnd))

        val selected = apply(MarkdownAction.Link, "Qiita docs", 0, 10)
        assertEquals("[Qiita docs](url)", selected.text)
        assertEquals("url", selected.text.substring(selected.selectionStart, selected.selectionEnd))
    }

    @Test
    fun `selections are clamped and reversed selections are normalized`() {
        val edit = MarkdownEditing.apply(MarkdownAction.Bold, "abc", 99, -4)
        assertEquals("**abc**", edit.text)
        assertEquals("abc", edit.text.substring(edit.selectionStart, edit.selectionEnd))
    }
}
