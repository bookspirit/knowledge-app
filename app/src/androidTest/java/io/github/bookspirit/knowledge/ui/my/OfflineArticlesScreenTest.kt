package io.github.bookspirit.knowledge.ui.my

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.data.OfflineArticleEntry
import io.github.bookspirit.knowledge.ui.createDeviceComposeRule
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class OfflineArticlesScreenTest {
    @get:Rule val compose = createDeviceComposeRule()
    private fun text(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)
    private val entries = listOf(
        OfflineArticleEntry("a", "Offline Kotlin", "author", "Author", "", 100, 1200),
        OfflineArticleEntry("b", "Offline Compose", "", "Reader", "", 200, 2400),
    )

    @Test
    fun cachedArticleCanBeOpenedAgain() {
        var opened: OfflineArticleEntry? = null
        compose.setContent { KnowledgeTheme { OfflineArticlesContent(entries, {}, {}, {}, {}, { opened = it }) } }
        compose.onNodeWithText(entries.first().title).performClick()
        compose.runOnIdle { assertEquals(entries.first(), opened) }
    }

    @Test
    fun oneEntryCanBeRemovedWithoutClearingTheWholeCache() {
        var removed = ""
        var cleared = false
        compose.setContent { KnowledgeTheme { OfflineArticlesContent(entries, {}, {}, { removed = it }, { cleared = true }, {}) } }
        compose.onNodeWithTag("remove_offline_a").performClick()
        compose.runOnIdle { assertEquals("a", removed); assertTrue(!cleared) }
    }

    @Test
    fun clearAllRequiresConfirmation() {
        var cleared = false
        compose.setContent { KnowledgeTheme { OfflineArticlesContent(entries, {}, {}, {}, { cleared = true }, {}) } }
        compose.onNodeWithContentDescription(text(R.string.offline_clear)).performClick()
        compose.onNodeWithText(text(R.string.offline_clear_confirm)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.offline_clear_action)).performClick()
        compose.runOnIdle { assertTrue(cleared) }
    }

    @Test
    fun emptyCacheExplainsHowToSaveAPublicArticle() {
        compose.setContent { KnowledgeTheme { OfflineArticlesContent(emptyList(), {}, {}, {}, {}, {}) } }
        compose.onNodeWithText(text(R.string.offline_empty)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.offline_empty_message)).assertIsDisplayed()
        compose.onAllNodesWithContentDescription(text(R.string.offline_clear)).assertCountEquals(0)
    }
}
