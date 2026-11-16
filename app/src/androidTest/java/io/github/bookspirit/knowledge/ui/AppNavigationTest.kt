package io.github.bookspirit.knowledge.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import io.github.bookspirit.knowledge.KnowledgeApp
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
        compose.onNodeWithContentDescription(text(R.string.nav_home)).assertDoesNotExist()
        compose.onNodeWithTag("my_entry").performClick()
        compose.onNodeWithText(text(R.string.my_management)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.my_tab_settings)).performClick()
        compose.onNodeWithText(text(R.string.settings_theme)).assertIsDisplayed()
        compose.onNodeWithContentDescription(text(R.string.back)).performClick()
        compose.onNodeWithText(text(R.string.my_management)).assertIsDisplayed()
        compose.onNodeWithContentDescription(text(R.string.back)).performClick()
        compose.onNodeWithTag("my_entry").assertIsDisplayed()
        compose.onNodeWithText(text(R.string.feed_latest)).assertIsDisplayed()
        compose.onNodeWithContentDescription(text(R.string.nav_home)).assertDoesNotExist()
    }
}
