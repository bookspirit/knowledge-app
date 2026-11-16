package io.github.bookspirit.knowledge.ui.my

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.data.ReadingHistoryEntry
import io.github.bookspirit.knowledge.ui.createDeviceComposeRule
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ReadingHistoryScreenTest {
    @get:Rule val compose = createDeviceComposeRule()
    private fun text(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)
    private val entries = listOf(
        ReadingHistoryEntry("a1", "Kotlin history article", authorId = "author", viewedAt = System.currentTimeMillis()),
        ReadingHistoryEntry("b2", "Compose history article", authorName = "Reader", viewedAt = System.currentTimeMillis()),
    )

    @Test
    fun historyRowOpensTheArticle() {
        var opened: ReadingHistoryEntry? = null
        compose.setContent { KnowledgeTheme { ReadingHistoryContent(entries, {}, {}, {}, { opened = it }) } }
        compose.onNodeWithText(entries.first().title).performClick()
        compose.runOnIdle { assertEquals(entries.first(), opened) }
    }

    @Test
    fun removeControlOnlyRemovesTheSelectedEntry() {
        var removed = ""
        compose.setContent { KnowledgeTheme { ReadingHistoryContent(entries, {}, {}, { removed = it }, {}) } }
        compose.onNodeWithTag("remove_history_a1").performClick()
        compose.runOnIdle { assertEquals("a1", removed) }
    }

    @Test
    fun clearRequiresConfirmationAndCanBeCancelled() {
        var cleared = false
        compose.setContent { KnowledgeTheme { ReadingHistoryContent(entries, {}, { cleared = true }, {}, {}) } }
        compose.onNodeWithContentDescription(text(R.string.history_clear)).performClick()
        compose.onNodeWithText(text(R.string.history_clear_confirm)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.cancel)).performClick()
        compose.runOnIdle { assertTrue(!cleared) }
        compose.onNodeWithContentDescription(text(R.string.history_clear)).performClick()
        compose.onNodeWithText(text(R.string.history_clear_confirm)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.history_clear_action)).performClick()
        compose.runOnIdle { assertTrue(cleared) }
    }

    @Test
    fun emptyHistoryHasGuidanceAndNoClearAction() {
        compose.setContent { KnowledgeTheme { ReadingHistoryContent(emptyList(), {}, {}, {}, {}) } }
        compose.onNodeWithText(text(R.string.history_empty)).assertIsDisplayed()
        compose.onNodeWithContentDescription(text(R.string.history_clear)).assertIsNotEnabled()
    }
}
