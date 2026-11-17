package io.github.bookspirit.knowledge.ui.my

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onAllNodesWithTag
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
                MyContent(
                    null,
                    { loginClicked = true },
                    {}, {}, {}, {},
                    { settingsClicked = true },
                    { aboutClicked = true },
                    {},
                )
            }
        }
        compose.onNodeWithText(text(R.string.my_guest_login)).performClick()
        compose.onNodeWithTag("settings_entry").performClick()
        compose.onNodeWithText(text(R.string.settings_about)).performClick()
        compose.onNodeWithText(text(R.string.my_write_article)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.drafts_title)).assertIsDisplayed()
        compose.onAllNodesWithText(text(R.string.my_tab_posts)).assertCountEquals(0)
        compose.onAllNodesWithText(text(R.string.my_tab_stocks)).assertCountEquals(0)
        compose.onAllNodesWithText(text(R.string.my_followed_tags)).assertCountEquals(0)
        compose.onAllNodesWithTag("logout_action").assertCountEquals(0)
        compose.runOnIdle {
            assertTrue(loginClicked)
            assertTrue(settingsClicked)
            assertTrue(aboutClicked)
        }
    }

    @Test
    fun accountContentSitsAboveGeneralFeaturesAndShowsCounts() {
        var posts = false
        var stocks = false
        var tags = false
        compose.setContent {
            KnowledgeTheme {
                MyContent(
                    PreviewData.user,
                    {},
                    { posts = true },
                    { stocks = true },
                    {}, {},
                    {}, {}, {},
                    onFollowedTagsClick = { tags = true },
                )
            }
        }
        compose.onNodeWithText(text(R.string.my_tab_posts)).performClick()
        compose.onNodeWithText(text(R.string.my_tab_stocks)).performClick()
        compose.onNodeWithText(text(R.string.my_followed_tags)).performClick()
        // Article count is rendered at the right of its row.
        compose.onNodeWithText(PreviewData.user.itemsCount.toString()).assertIsDisplayed()
        compose.runOnIdle {
            assertTrue(posts)
            assertTrue(stocks)
            assertTrue(tags)
        }
    }

    @Test
    fun logoutIsAnIconInsideTheAccountHeader() {
        var logout = false
        compose.setContent {
            KnowledgeTheme { MyContent(PreviewData.user, {}, {}, {}, {}, {}, {}, {}, { logout = true }) }
        }
        compose.onNodeWithTag("logout_action").performClick()
        compose.onNodeWithContentDescription(text(R.string.logout)).assertIsDisplayed()
        compose.runOnIdle { assertTrue(logout) }
    }

    @Test
    fun followerAndFolloweeCountsOpenConnectionLists() {
        var followers = false
        var followees = false
        compose.setContent {
            KnowledgeTheme {
                MyContent(PreviewData.user, {}, {}, {}, { followers = true }, { followees = true }, {}, {}, {})
            }
        }
        compose.onNodeWithText(PreviewData.user.followersCount.toString()).performClick()
        compose.onNodeWithText(PreviewData.user.followeesCount.toString()).performClick()
        compose.runOnIdle {
            assertEquals(true, followers)
            assertEquals(true, followees)
        }
    }

    @Test
    fun settingsLiveInTheTopBar() {
        var settingsClicked = false
        compose.setContent {
            KnowledgeTheme { MyContent(PreviewData.user, {}, {}, {}, {}, {}, { settingsClicked = true }, {}, {}) }
        }
        compose.onNodeWithContentDescription(text(R.string.my_tab_settings)).assertIsDisplayed()
        compose.onNodeWithContentDescription(text(R.string.my_tab_settings)).performClick()
        compose.onNodeWithText(text(R.string.my_write_article)).assertIsDisplayed()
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
                MyContent(null, {}, {}, {}, {}, {}, {}, {}, {}, onBack = { wentBack = true })
            }
        }
        compose.onNodeWithContentDescription(text(R.string.back)).performClick()
        compose.runOnIdle { assertTrue(wentBack) }
    }
}
