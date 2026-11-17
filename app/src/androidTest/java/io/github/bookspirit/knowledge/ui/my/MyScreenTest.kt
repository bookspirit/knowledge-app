package io.github.bookspirit.knowledge.ui.my

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.data.ThemeMode
import io.github.bookspirit.knowledge.ui.common.PreviewData
import io.github.bookspirit.knowledge.ui.createDeviceComposeRule
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class MyScreenTest {
    @get:Rule
    val compose = createDeviceComposeRule()

    private fun text(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    @Test
    fun guestOnlySeesAccountIndependentFeatures() {
        var loginClicked = false
        var settingsClicked = false
        var aboutClicked = false
        compose.setContent {
            KnowledgeTheme {
                MyContent(null, { loginClicked = true }, {}, {}, {}, { settingsClicked = true }, { aboutClicked = true }, {})
            }
        }
        compose.onNodeWithText(text(R.string.my_guest_login)).performClick()
        compose.onNodeWithTag("settings_entry").performClick()
        compose.onNodeWithText(text(R.string.settings_about)).performClick()
        compose.onNodeWithText(text(R.string.my_write_article)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.drafts_title)).assertIsDisplayed()
        compose.onAllNodesWithText(text(R.string.logout)).assertCountEquals(0)
        compose.onAllNodesWithText(text(R.string.my_followed_tags)).assertCountEquals(0)
        compose.onAllNodesWithText(text(R.string.user_tab_posts)).assertCountEquals(0)
        compose.onAllNodesWithText(text(R.string.user_tab_stocks)).assertCountEquals(0)
        compose.onAllNodesWithText(text(R.string.settings_theme)).assertCountEquals(0)
        compose.runOnIdle {
            assertTrue(loginClicked)
            assertTrue(settingsClicked)
            assertTrue(aboutClicked)
        }
    }

    @Test
    fun signedInUserSeesStatsContentEntriesAndAccountFeatures() {
        var contentTab = -1
        var followers = false
        var followees = false
        var tagsClicked = false
        var logoutClicked = false
        compose.setContent {
            KnowledgeTheme {
                MyContent(
                    PreviewData.user,
                    {},
                    { contentTab = it },
                    { followers = true },
                    { followees = true },
                    {},
                    {},
                    { logoutClicked = true },
                    onFollowedTagsClick = { tagsClicked = true },
                )
            }
        }
        compose.onNodeWithText(text(R.string.user_tab_posts)).performClick()
        compose.onNodeWithText(text(R.string.user_tab_stocks)).performClick()
        compose.onNodeWithText(text(R.string.stat_followers)).performClick()
        compose.onNodeWithText(text(R.string.stat_followees)).performClick()
        compose.onNodeWithText(text(R.string.my_followed_tags)).performClick()
        compose.onNodeWithText(text(R.string.logout)).performClick()
        compose.runOnIdle {
            assertEquals(1, contentTab)
            assertTrue(followers)
            assertTrue(followees)
            assertTrue(tagsClicked)
            assertTrue(logoutClicked)
        }
    }

    @Test
    fun profileCardOpensOwnContentInsteadOfAnotherProfileScreen() {
        var contentTab = -1
        compose.setContent {
            KnowledgeTheme { MyContent(PreviewData.user, {}, { contentTab = it }, {}, {}, {}, {}, {}) }
        }
        compose.onNodeWithText("@${PreviewData.user.id}").performClick()
        compose.runOnIdle { assertEquals(0, contentTab) }
    }

    @Test
    fun settingsLiveInTheTopBar() {
        var settingsClicked = false
        compose.setContent {
            KnowledgeTheme { MyContent(PreviewData.user, {}, {}, {}, {}, { settingsClicked = true }, {}, {}) }
        }
        compose.onNodeWithContentDescription(text(R.string.my_tab_settings)).assertIsDisplayed()
        compose.onNodeWithContentDescription(text(R.string.my_tab_settings)).performClick()
        compose.onNodeWithText(text(R.string.my_management)).assertIsDisplayed()
        compose.runOnIdle { assertTrue(settingsClicked) }
    }

    @Test
    fun settingsShowsPersistedSelectionsAndEmitsChanges() {
        var theme: ThemeMode? = null
        var scale: Float? = null
        compose.setContent {
            KnowledgeTheme {
                SettingsContent(ThemeMode.System, 1f, { theme = it }, { scale = it }, {})
            }
        }
        compose.onNodeWithText(text(R.string.settings_theme)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.theme_system)).assertIsSelected()
        compose.onNodeWithText(text(R.string.font_standard)).assertIsSelected()
        compose.onNodeWithText(text(R.string.theme_dark)).performClick()
        compose.onNodeWithText(text(R.string.font_large)).performClick()
        compose.onAllNodesWithText(text(R.string.logout)).assertCountEquals(0)
        compose.onAllNodesWithText(text(R.string.settings_about)).assertCountEquals(0)
        compose.runOnIdle {
            assertEquals(ThemeMode.Dark, theme)
            assertEquals(1.15f, scale)
        }
    }

    @Test
    fun myPageProvidesBackNavigationWithoutBottomTabs() {
        var wentBack = false
        compose.setContent {
            KnowledgeTheme {
                MyContent(null, {}, {}, {}, {}, {}, {}, {}, onBack = { wentBack = true })
            }
        }
        compose.onNodeWithContentDescription(text(R.string.back)).performClick()
        compose.runOnIdle { assertTrue(wentBack) }
    }
}
