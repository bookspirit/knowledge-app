package io.github.bookspirit.knowledge.ui.detail

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MarkdownAnchorsTest {
    @Test
    fun `collects ATX and setext headings with stable slugs`() {
        val markdown = """
            # はじめに

            ## Hello, Qiita!

            ### `Compose` と **Kotlin**

            Setext Title
            ============

            Another
            -------
        """.trimIndent()

        val headings = MarkdownAnchors.headings(markdown)
        assertEquals(listOf(1, 2, 3, 1, 2), headings.map { it.level })
        assertEquals(listOf("はじめに", "hello-qiita", "compose-と-kotlin", "setext-title", "another"), headings.map { it.slug })
    }

    @Test
    fun `duplicate headings receive GitHub-style suffixes`() {
        val headings = MarkdownAnchors.headings("# Same\n\n## Same\n\n### Same")
        assertEquals(listOf("same", "same-1", "same-2"), headings.map { it.slug })
    }

    @Test
    fun `fragment matching accepts encoded or escaped text`() {
        val heading = MarkdownAnchors.headings("## 1. はじめに").single()
        assertTrue(MarkdownAnchors.matches("1-はじめに", heading))
        assertTrue(MarkdownAnchors.matches("%31.%20はじめに", heading))
        assertTrue(MarkdownAnchors.matches("1. はじめに", heading))
        assertFalse(MarkdownAnchors.matches("2. 次へ", heading))
    }

    @Test
    fun `slugify strips markdown punctuation and keeps unicode letters`() {
        assertEquals("hello-world", MarkdownAnchors.slugify("Hello, World!"))
        assertEquals("compose-で学ぶ状態管理", MarkdownAnchors.slugify("Compose で学ぶ状態管理"))
        assertEquals("c-17", MarkdownAnchors.slugify("C# 17"))
        assertEquals("nodejs", MarkdownAnchors.slugify("Node.js"))
    }
}
