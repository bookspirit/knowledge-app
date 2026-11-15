package io.github.bookspirit.knowledge.util

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class QiitaMarkdownPreprocessorTest {

    @Test
    fun `converts qiita note blocks to github alerts`() {
        val input = """
            before
            :::note info
            **hello**
            :::
            after
        """.trimIndent()

        val expected = """
            before
            > [!NOTE]
            >
            > **hello**

            after
        """.trimIndent()

        assertEquals(expected, QiitaMarkdownPreprocessor.preprocess(input))
    }

    @Test
    fun `maps warn and alert kinds`() {
        assertEquals(
            "> [!WARNING]\n>\n> body\n",
            QiitaMarkdownPreprocessor.preprocess(":::note warn\nbody\n:::"),
        )
        assertEquals(
            "> [!CAUTION]\n>\n> body\n",
            QiitaMarkdownPreprocessor.preprocess(":::note alert\nbody\n:::"),
        )
    }

    @Test
    fun `leaves ordinary markdown untouched`() {
        val markdown = "# Title\n\n`:::note` in inline code stays."
        assertEquals(markdown, QiitaMarkdownPreprocessor.preprocess(markdown))
    }
}
