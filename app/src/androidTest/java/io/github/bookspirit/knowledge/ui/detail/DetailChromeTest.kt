package io.github.bookspirit.knowledge.ui.detail

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import io.github.bookspirit.knowledge.ui.createDeviceComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import io.github.bookspirit.knowledge.qiita.PagingUiState
import io.github.bookspirit.knowledge.ui.common.KnowledgeTopBar
import io.github.bookspirit.knowledge.ui.common.PreviewData
import io.github.bookspirit.knowledge.ui.common.ScrollAwareHeader
import io.github.bookspirit.knowledge.ui.common.rememberScrollChrome
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme
import org.junit.Rule
import org.junit.Test

class DetailChromeTest {
    @get:Rule val compose = createDeviceComposeRule()

    @Composable
    private fun TestDetail(pinned: Boolean = false) {
        val chrome = rememberScrollChrome(pinned = pinned)
        Column(Modifier.fillMaxSize()) {
            ScrollAwareHeader(chrome.visible, Modifier.testTag("detail_toolbar")) {
                KnowledgeTopBar(title = "Toolbar", onBack = {}, includeStatusBarPadding = false)
            }
            ArticleDetailContent(
                state = DetailUiState(article = PreviewData.articles.first().copy(body = (1..80).joinToString("\n\n") { "Paragraph $it" })),
                comments = PagingUiState(hasMore = false),
                textScale = 1f,
                onRetry = {}, onAuthorClick = {}, onTagClick = {}, onLike = {}, onStock = {},
                onLoadMoreComments = {}, onRetryComments = {}, onOpenLink = {},
                modifier = Modifier.weight(1f).nestedScroll(chrome.connection),
                onBackToTop = chrome.show,
            )
        }
    }

    @Test
    fun readingUpwardHidesToolbarAndDownwardRestoresIt() {
        compose.setContent { KnowledgeTheme { TestDetail() } }
        // Markdown parsing is asynchronous; the list is not scrollable until the body lays out.
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText("Paragraph 1", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitForIdle()
        compose.onNodeWithTag("article_detail_list").performTouchInput { swipeUp() }
        compose.waitForIdle()
        compose.onAllNodesWithTag("detail_toolbar").assertCountEquals(0)
        compose.onNodeWithTag("article_detail_list").performTouchInput { swipeDown() }
        compose.waitForIdle()
        compose.onNodeWithTag("detail_toolbar").assertIsDisplayed()
    }

    @Test
    fun activeDialogPinsToolbar() {
        compose.setContent { KnowledgeTheme { TestDetail(pinned = true) } }
        compose.onNodeWithTag("article_detail_list").performTouchInput { swipeUp() }
        compose.waitForIdle()
        compose.onNodeWithTag("detail_toolbar").assertIsDisplayed()
    }

    @Test
    fun readingProgressAndBackToTopWorkWithoutLosingTheArticle() {
        compose.setContent { KnowledgeTheme { TestDetail() } }
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText("Paragraph 1", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("article_reading_progress").assertIsDisplayed()
        compose.onAllNodesWithTag("back_to_top").assertCountEquals(0)
        compose.onNodeWithTag("detail_toolbar").assertIsDisplayed()
        compose.onNodeWithTag("article_detail_list").performTouchInput { swipeUp() }
        compose.onNodeWithTag("back_to_top").assertIsDisplayed().performClick()
        compose.waitForIdle()
        compose.onAllNodesWithTag("back_to_top").assertCountEquals(0)
        compose.onNodeWithTag("detail_toolbar").assertIsDisplayed()
    }
}
