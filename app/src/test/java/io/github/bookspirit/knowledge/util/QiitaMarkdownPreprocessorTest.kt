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
