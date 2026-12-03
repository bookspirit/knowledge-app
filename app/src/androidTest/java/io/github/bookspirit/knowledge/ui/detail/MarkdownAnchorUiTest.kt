package io.github.bookspirit.knowledge.ui.detail

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import io.github.bookspirit.knowledge.ui.createDeviceComposeRule
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class MarkdownAnchorUiTest {
    @get:Rule
    val compose = createDeviceComposeRule()

    @Test
    fun longTocEntryWrapsAndAnchorClickScrollsToItsHeading() {
        val tocText = "とても長い見出しの目次項目です。".repeat(6)
        val markdown = buildString {
            append("## 目次\n\n")
            append("- [$tocText](#target-section)\n\n")
            repeat(30) { index ->
                append("## Filler $index\n\n")
                append("本文を下に押し下げるための段落です。".repeat(5))
                append("\n\n")
            }
            append("## Target section\n\n到達しました。\n")
        }
        var externallyOpened = false
        compose.setContent {
            KnowledgeTheme {
                LazyColumn(Modifier.fillMaxSize()) {
                    item {
                        QiitaMarkdown(
                            markdown = markdown,
                            textScale = 1f,
                            onOpenLink = { externallyOpened = true },
                        )
                    }
                }
            }
        }
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText(tocText).fetchSemanticsNodes().isNotEmpty()
        }

        val link = compose.onAllNodesWithText(tocText)[0]
        val layouts = mutableListOf<TextLayoutResult>()
        val node = link.fetchSemanticsNode()
        node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        assertTrue("TOC entry should expose a text layout", layouts.isNotEmpty())
        assertTrue("TOC entry should wrap instead of overflowing", layouts.last().lineCount > 1)

        link.performClick()
        compose.waitUntil(5_000) {
            runCatching { compose.onNodeWithText("Target section").assertIsDisplayed() }.isSuccess
        }
        compose.runOnIdle { assertFalse("In-page anchor must not open a browser", externallyOpened) }
    }

    @Test
    fun qiitaSoftLineBreaksKeepEachTocEntryOnItsOwnLine() {
        val markdown = """
            [First section](#first)
            [Second section](#second)

            # First

            body

            # Second

            body
        """.trimIndent()
        compose.setContent {
            KnowledgeTheme {
                LazyColumn(Modifier.fillMaxSize()) {
                    item { QiitaMarkdown(markdown = markdown, textScale = 1f, onOpenLink = {}) }
                }
            }
        }
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText("First section", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        val layouts = mutableListOf<TextLayoutResult>()
        val node = compose.onAllNodesWithText("First section", substring = true)[0].fetchSemanticsNode()
        node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        assertTrue("TOC paragraph should expose a text layout", layouts.isNotEmpty())
        assertTrue(
            "Qiita soft line break should put the next TOC entry on a new line",
            layouts.last().lineCount >= 2,
        )
    }
}
