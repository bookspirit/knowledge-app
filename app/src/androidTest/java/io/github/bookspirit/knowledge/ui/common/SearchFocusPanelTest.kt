package io.github.bookspirit.knowledge.ui.common

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.qiita.QiitaTagSummary
import io.github.bookspirit.knowledge.ui.createDeviceComposeRule
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SearchFocusPanelTest {
    @get:Rule val compose = createDeviceComposeRule()
    private fun text(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    @Test
    fun clearHistorySitsInTheRecentHeadingRowAndEmits() {
        var cleared = false
        compose.setContent {
            KnowledgeTheme {
                SearchFocusPanel(
                    recentSearches = listOf("Compose"),
                    tags = PreviewData.tags,
                    onRecentSearch = {}, onTagClick = {}, onClearHistory = { cleared = true },
                )
            }
        }
        compose.onNodeWithText(text(R.string.search_history)).assertIsDisplayed()
        compose.onNodeWithTag("clear_search_history").assertIsDisplayed()
        compose.onNodeWithTag("clear_search_history").performClick()
        compose.runOnIdle { assertTrue(cleared) }
    }

    @Test
    fun clearHistoryIsDisabledWithoutHistory() {
        compose.setContent {
            KnowledgeTheme {
                SearchFocusPanel(emptyList(), PreviewData.tags, {}, {}, {})
            }
        }
        compose.onNodeWithTag("clear_search_history").assertIsNotEnabled()
        compose.onNodeWithText(text(R.string.search_history_empty)).assertIsDisplayed()
    }

    @Test
    fun everyVisibleTagIsClickableAndLimitedToTwelve() {
        val many = (1..14).map { QiitaTagSummary(id = "tag$it") }
        var clicked = ""
        compose.setContent {
            KnowledgeTheme {
                SearchFocusPanel(emptyList(), many, {}, { clicked = it }, {})
            }
        }
        compose.onNodeWithText("#tag1").performClick()
        compose.onNodeWithText("#tag12").assertIsDisplayed()
        compose.onAllNodesWithText("#tag13").assertCountEquals(0)
        compose.runOnIdle { assertEquals("tag1", clicked) }
    }

    @Test
    fun recentQueryStillOpensSearch() {
        var opened = ""
        compose.setContent {
            KnowledgeTheme {
                SearchFocusPanel(listOf("Kotlin"), PreviewData.tags, { opened = it }, {}, {})
            }
        }
        compose.onNodeWithText("Kotlin").performClick()
        compose.runOnIdle { assertEquals("Kotlin", opened) }
    }
}
