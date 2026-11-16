package io.github.bookspirit.knowledge.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import io.github.bookspirit.knowledge.ui.createDeviceComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.test.platform.app.InstrumentationRegistry
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.qiita.PagingUiState
import io.github.bookspirit.knowledge.ui.common.PreviewData
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HomeChromeTest {
    @get:Rule val compose = createDeviceComposeRule()
    private fun text(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    @Composable
    private fun TestHome(focused: Boolean = false, refreshing: Boolean = false, onMyClick: () -> Unit = {}) {
        var mode by remember { mutableStateOf(FeedMode.Latest) }
        HomeContent(
            feed = PagingUiState(items = (1..30).map { PreviewData.articles.first().copy(id = "a$it", title = "Article $it") }, hasMore = false, refreshing = refreshing),
            mode = mode,
            tags = PreviewData.tags,
            recentSearches = emptyList(),
            searchFocused = focused,
            searchText = "",
            onSearchTextChange = {}, onSearchFocusChange = {}, onSearch = {}, onCancelSearch = {},
            onModeChange = { mode = it }, onRefresh = {}, onLoadMore = {}, onRetry = {},
            onTagClick = {}, onRecentSearch = {}, onClearHistory = {}, onArticleClick = {},
            onMyClick = onMyClick,
        )
    }

    @Test
    fun modeControlShowsOnlyCurrentModeAndCycles() {
        compose.setContent { KnowledgeTheme { TestHome() } }
        compose.onNodeWithText(text(R.string.feed_popular)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.feed_latest)).performClick()
        compose.onNodeWithText(text(R.string.feed_latest)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.feed_popular)).performClick()
        compose.onNodeWithText(text(R.string.feed_latest)).assertIsDisplayed()
    }

    @Test
    fun avatarOpensMyPage() {
        var opened = false
        compose.setContent { KnowledgeTheme { TestHome(onMyClick = { opened = true }) } }
        compose.onNodeWithTag("my_entry").performClick()
        compose.runOnIdle { assertTrue(opened) }
    }

    @Test
    fun upwardScrollHidesHeaderAndDownwardScrollRestoresIt() {
        compose.setContent { KnowledgeTheme { TestHome() } }
        compose.onNodeWithTag("home_header").assertIsDisplayed()
        compose.onNodeWithTag("article_list").performTouchInput { swipeUp() }
        compose.waitForIdle()
        compose.onNodeWithTag("home_header").assertDoesNotExist()
        compose.onNodeWithTag("article_list").performTouchInput { swipeDown() }
        compose.waitForIdle()
        compose.onNodeWithTag("home_header").assertIsDisplayed()
    }

    @Test
    fun focusedSearchKeepsHeaderVisibleAndReplacesToggleWithCancel() {
        compose.setContent { KnowledgeTheme { TestHome(focused = true) } }
        compose.onNodeWithTag("home_header").assertIsDisplayed()
        compose.onNodeWithText(text(R.string.cancel)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.feed_latest)).assertDoesNotExist()
    }

    @Test
    fun refreshKeepsHeaderVisible() {
        compose.setContent { KnowledgeTheme { TestHome(refreshing = true) } }
        compose.onNodeWithTag("article_list").performTouchInput { swipeUp() }
        compose.waitForIdle()
        compose.onNodeWithTag("home_header").assertIsDisplayed()
    }
}
