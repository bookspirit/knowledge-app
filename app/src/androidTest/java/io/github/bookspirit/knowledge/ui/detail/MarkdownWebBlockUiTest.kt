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

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import io.github.bookspirit.knowledge.ui.createDeviceComposeRule
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class MarkdownWebBlockUiTest {
    @get:Rule
    val compose = createDeviceComposeRule()

    @Test
    fun mathAndMermaidFencesBecomeDedicatedOfflineRenderBlocks() {
        val markdown = """
            # Render test

            ```math
            x^2 + y^2 = z^2
            ```

            ```mermaid
            flowchart LR
              A --> B
            ```
        """.trimIndent()

        compose.setContent {
            KnowledgeTheme {
                Column(Modifier.fillMaxSize()) {
                    QiitaMarkdown(markdown = markdown, textScale = 1f, onOpenLink = {})
                }
            }
        }

        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("markdown_math_block").fetchSemanticsNodes().isNotEmpty() &&
                compose.onAllNodesWithTag("markdown_mermaid_block").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("markdown_math_block").assertIsDisplayed()
        compose.onNodeWithTag("markdown_mermaid_block").assertIsDisplayed()
    }

    @Test
    fun bundledKaTeXAndMermaidScriptsRenderWithoutNetworkAccess() {
        var mathRendered by mutableStateOf<Boolean?>(null)
        var diagramRendered by mutableStateOf<Boolean?>(null)
        val diagnostics = java.util.concurrent.CopyOnWriteArrayList<String>()
        compose.setContent {
            KnowledgeTheme {
                Column(Modifier.fillMaxSize()) {
                    MarkdownWebBlock(
                        kind = MarkdownWebBlockKind.Math,
                        source = "\\frac{a}{b} = c",
                        textScale = 1f,
                        testTag = "math_engine",
                        onRenderResult = { mathRendered = it },
                        onDiagnostic = { diagnostics += "math: $it" },
                    )
                    MarkdownWebBlock(
                        kind = MarkdownWebBlockKind.Mermaid,
                        source = "flowchart LR\n  A --> B",
                        textScale = 1f,
                        testTag = "mermaid_engine",
                        onRenderResult = { diagramRendered = it },
                        onDiagnostic = { diagnostics += "mermaid: $it" },
                    )
                }
            }
        }

        try {
            compose.waitUntil(20_000) { mathRendered != null && diagramRendered != null }
        } catch (error: Throwable) {
            throw AssertionError("Math=$mathRendered, Mermaid=$diagramRendered; $diagnostics", error)
        }
        compose.runOnIdle {
            assertTrue("KaTeX render result: $mathRendered", mathRendered == true)
            assertTrue("Mermaid render result: $diagramRendered", diagramRendered == true)
        }
    }

    @Test
    fun invalidMathFallsBackAndCanRerenderAfterSourceChanges() {
        var source by mutableStateOf("\\thisIsNotAKaTeXCommand{x}")
        var result by mutableStateOf<Boolean?>(null)
        compose.setContent {
            KnowledgeTheme {
                MarkdownWebBlock(
                    kind = MarkdownWebBlockKind.Math,
                    source = source,
                    textScale = 1f,
                    onRenderResult = { result = it },
                )
            }
        }
        compose.waitUntil(20_000) { result != null }
        compose.runOnIdle {
            assertTrue("Invalid math should fall back to source", result == false)
            result = null
            source = "E = mc^2"
        }
        compose.waitUntil(20_000) { result == true }
    }

    @Test
    fun mermaidChartRendersLocallyInDarkTheme() {
        var result by mutableStateOf<Boolean?>(null)
        compose.setContent {
            KnowledgeTheme(themeMode = io.github.bookspirit.knowledge.data.ThemeMode.Dark) {
                MarkdownWebBlock(
                    kind = MarkdownWebBlockKind.Mermaid,
                    source = "xychart-beta\n x-axis [A, B]\n y-axis 0 --> 10\n bar [3, 7]",
                    textScale = 1.15f,
                    onRenderResult = { result = it },
                )
            }
        }
        compose.waitUntil(20_000) { result != null }
        compose.runOnIdle { assertTrue("Mermaid chart should render", result == true) }
    }
}
