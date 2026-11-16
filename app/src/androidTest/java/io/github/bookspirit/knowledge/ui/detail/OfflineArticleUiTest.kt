package io.github.bookspirit.knowledge.ui.detail

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.layout.fillMaxSize
import androidx.test.platform.app.InstrumentationRegistry
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.qiita.PagingUiState
import io.github.bookspirit.knowledge.ui.common.PreviewData
import io.github.bookspirit.knowledge.ui.createDeviceComposeRule
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class OfflineArticleUiTest {
    @get:Rule val compose = createDeviceComposeRule()
    private fun text(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    @Test
    fun publicLoadedArticleCanBeSavedAndRemoved() {
        var toggled = false
        compose.setContent {
            KnowledgeTheme { OfflineSaveButton(PreviewData.articles.first(), DetailUiState(), { toggled = true }) }
        }
        compose.onNodeWithContentDescription(text(R.string.offline_save_action)).performClick()
        compose.runOnIdle { assertTrue(toggled) }
    }

    @Test
    fun privateOrBodylessArticleCannotBeSaved() {
        val article = mutableStateOf(PreviewData.articles.first().copy(private = true))
        compose.setContent {
            KnowledgeTheme { OfflineSaveButton(article.value, DetailUiState(), {}) }
        }
        compose.onNodeWithTag("offline_save_button").assertIsNotEnabled()
        compose.runOnIdle { article.value = PreviewData.articles.first().copy(body = "") }
        compose.onNodeWithTag("offline_save_button").assertIsNotEnabled()
    }

    @Test
    fun pendingAndSavedStatesDisableOrChangeTheAction() {
        val state = mutableStateOf(DetailUiState(offlinePending = true))
        compose.setContent {
            KnowledgeTheme { OfflineSaveButton(PreviewData.articles.first(), state.value, {}) }
        }
        compose.onNodeWithTag("offline_save_button").assertIsNotEnabled()
        compose.runOnIdle { state.value = DetailUiState(offlineSaved = true) }
        compose.onNodeWithContentDescription(text(R.string.offline_saved_action)).assertIsDisplayed()
    }

    @Test
    fun offlineCopyIsClearlyMarkedInArticleDetail() {
        compose.setContent {
            KnowledgeTheme {
                ArticleDetailContent(
                    state = DetailUiState(article = PreviewData.articles.first(), offlineCopy = true),
                    comments = PagingUiState(hasMore = false),
                    textScale = 1f,
                    onRetry = {}, onAuthorClick = {}, onTagClick = {}, onLike = {}, onStock = {},
                    onLoadMoreComments = {}, onRetryComments = {}, onOpenLink = {},
                    modifier = androidx.compose.ui.Modifier.fillMaxSize(),
                )
            }
        }
        compose.onNodeWithTag("offline_copy_banner").assertIsDisplayed()
    }
}
