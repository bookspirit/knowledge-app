package io.github.bookspirit.knowledge.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import io.github.bookspirit.knowledge.KnowledgeApp
import io.github.bookspirit.knowledge.ExternalArticleRequest
import io.github.bookspirit.knowledge.navigation.QiitaArticleLink
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme
import org.junit.Rule
import org.junit.Test

class AppNavigationTest {
    @get:Rule val compose = createDeviceComposeRule()
    private fun text(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    @Test
    fun avatarNavigatesThroughMyAndSettingsAndReturnsHomeWithoutBottomTabs() {
        compose.setContent { KnowledgeTheme { KnowledgeApp() } }
        compose.onAllNodesWithContentDescription(text(R.string.nav_home)).assertCountEquals(0)
        compose.onNodeWithTag("my_entry").performClick()
        compose.onNodeWithText(text(R.string.my_write_article)).assertIsDisplayed()
        compose.onNodeWithContentDescription(text(R.string.my_tab_settings)).performClick()
        compose.onNodeWithText(text(R.string.settings_theme)).assertIsDisplayed()
        compose.onNodeWithContentDescription(text(R.string.back)).performClick()
        compose.onNodeWithText(text(R.string.my_write_article)).assertIsDisplayed()
        compose.onNodeWithContentDescription(text(R.string.back)).performClick()
        compose.onNodeWithTag("my_entry").assertIsDisplayed()
        compose.onNodeWithText(text(R.string.feed_latest)).assertIsDisplayed()
        compose.onAllNodesWithContentDescription(text(R.string.nav_home)).assertCountEquals(0)
    }

    @Test
    fun readingHistoryIsAvailableForGuestsAndReturnsToMy() {
        compose.setContent { KnowledgeTheme { KnowledgeApp() } }
        compose.onNodeWithTag("my_entry").performClick()
        compose.onNodeWithText(text(R.string.reading_history)).performClick()
        compose.onNodeWithContentDescription(text(R.string.back)).assertIsDisplayed()
        compose.onNodeWithContentDescription(text(R.string.back)).performClick()
        compose.onNodeWithText(text(R.string.my_write_article)).assertIsDisplayed()
    }

    @Test
    fun offlineArticlesAreAvailableToGuestsAndReturnToMy() {
        compose.setContent { KnowledgeTheme { KnowledgeApp() } }
        compose.onNodeWithTag("my_entry").performClick()
        compose.onNodeWithText(text(R.string.offline_articles)).performClick()
        compose.onNodeWithContentDescription(text(R.string.back)).assertIsDisplayed()
        compose.onNodeWithContentDescription(text(R.string.back)).performClick()
        compose.onNodeWithText(text(R.string.my_write_article)).assertIsDisplayed()
    }

    @Test
    fun externalArticleRequestNavigatesDirectlyToDetail() {
        compose.setContent {
            KnowledgeTheme {
                KnowledgeApp(ExternalArticleRequest(1, QiitaArticleLink("0123456789abcdefabcd")))
            }
        }
        compose.onNodeWithContentDescription(text(R.string.back)).assertIsDisplayed()
        compose.onNodeWithContentDescription(text(R.string.share)).assertIsDisplayed()
    }
}
