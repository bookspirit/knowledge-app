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

package io.github.bookspirit.knowledge.ui.detail

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MarkdownWebBlockTest {
    @Test
    fun `recognizes math and Mermaid fence aliases case-insensitively`() {
        assertEquals(MarkdownWebBlockKind.Math, MarkdownWebBlockKind.fromLanguage("math"))
        assertEquals(MarkdownWebBlockKind.Math, MarkdownWebBlockKind.fromLanguage(" LaTeX:display"))
        assertEquals(MarkdownWebBlockKind.Mermaid, MarkdownWebBlockKind.fromLanguage("MERMAID"))
        assertEquals(MarkdownWebBlockKind.Mermaid, MarkdownWebBlockKind.fromLanguage("chart"))
        assertEquals(null, MarkdownWebBlockKind.fromLanguage("kotlin"))
        assertEquals(null, MarkdownWebBlockKind.fromLanguage(null))
    }

    @Test
    fun `math document uses bundled KaTeX and escapes author text for script context`() {
        val html = MarkdownWebBlockHtml.create(
            kind = MarkdownWebBlockKind.Math,
            source = """x^2</script><script>alert("x")</script>""",
            textScale = 1f,
            dark = false,
        )

        assertTrue(html.contains("katex/katex.min.css"))
        assertTrue(html.contains("katex/katex.min.js"))
        assertTrue(html.contains("displayMode: true"))
        assertTrue(html.contains("\\u003c/script\\u003e"))
        assertFalse(html.contains("""x^2</script><script>alert"""))
    }

    @Test
    fun `Mermaid document uses strict local bundled renderer and current theme`() {
        val html = MarkdownWebBlockHtml.create(
            kind = MarkdownWebBlockKind.Mermaid,
            source = "xychart-beta\n  x-axis [A, B]\n  bar [1, 2]",
            textScale = 1.15f,
            dark = true,
        )

        assertTrue(html.contains("mermaid/mermaid.tiny.js"))
        assertTrue(html.contains("securityLevel: \"strict\""))
        assertTrue(html.contains("theme: \"dark\""))
        assertTrue(html.contains("await mermaid.render"))
        assertTrue(html.contains("18px"))
    }
}
