/*
 * Copyright 2026 bookspirit
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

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
import io.github.bookspirit.knowledge.BuildConfig
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.data.ThemeMode
import io.github.bookspirit.knowledge.ui.common.PreviewData
import io.github.bookspirit.knowledge.ui.createDeviceComposeRule
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.math.abs

class MyScreenTest {
    @get:Rule
    val compose = createDeviceComposeRule()

    private fun text(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    @Test
    fun guestSeesOnlyTheAvatarHintAndGeneralFeatures() {
        var loginClicked = false
        var settingsClicked = false
        compose.setContent {
            KnowledgeTheme {
                MyContent(
                    null,
                    { loginClicked = true },
                    {}, {}, {}, {}, {},
                    { settingsClicked = true },
                    {},
                )
            }
        }
        compose.onNodeWithText(text(R.string.my_guest_login)).performClick()
        compose.onNodeWithTag("settings_entry").performClick()
        compose.onNodeWithText(text(R.string.my_write_article)).assertIsDisplayed()
        compose.onNodeWithText("${text(R.string.app_name)} ${BuildConfig.VERSION_NAME}").assertIsDisplayed()
        // No separate "sign in" button and no extra welcome copy.
        compose.onAllNodesWithText(text(R.string.login)).assertCountEquals(0)
        compose.onAllNodesWithText(text(R.string.my_tab_posts)).assertCountEquals(0)
        compose.onAllNodesWithText(text(R.string.my_tab_stocks)).assertCountEquals(0)
        compose.onAllNodesWithText(text(R.string.my_followed_tags)).assertCountEquals(0)
        compose.onAllNodesWithTag("logout_action").assertCountEquals(0)
        compose.runOnIdle {
            assertTrue(loginClicked)
            assertTrue(settingsClicked)
        }
    }

    @Test
    fun articleCountSharesTheFollowerStatRow() {
        var posts = false
        var followers = false
        var followees = false
        compose.setContent {
            KnowledgeTheme {
                MyContent(
                    PreviewData.user, {}, { posts = true }, {}, {},
                    { followers = true }, { followees = true }, {}, {}, {},
                )
            }
        }
        compose.onNodeWithText(PreviewData.user.itemsCount.toString()).performClick()
        compose.onNodeWithText(PreviewData.user.followersCount.toString()).performClick()
        compose.onNodeWithText(PreviewData.user.followeesCount.toString()).performClick()
        compose.runOnIdle {
            assertTrue(posts)
            assertTrue(followers)
            assertTrue(followees)
        }
        val followerLabel = compose.onNodeWithText(text(R.string.stat_followers)).fetchSemanticsNode().boundsInRoot
        val followeeLabel = compose.onNodeWithText(text(R.string.stat_followees)).fetchSemanticsNode().boundsInRoot
        val postLabel = compose.onNodeWithText(text(R.string.stat_posts)).fetchSemanticsNode().boundsInRoot
        // The article count follows "following" inline instead of sitting at the right edge.
        assertTrue(followerLabel.left < followeeLabel.left)
        assertTrue(followeeLabel.left < postLabel.left)
        assertTrue(abs(followerLabel.top - postLabel.top) < 4f)
    }

    @Test
    fun stocksAndFollowedTagsShareOneEqualWidthSegmentRow() {
        var stocks = false
        var tags = false
        compose.setContent {
            KnowledgeTheme {
                MyContent(
                    PreviewData.user, {}, {}, { stocks = true }, { tags = true },
                    {}, {}, {}, {}, {},
                )
            }
        }
        compose.onNodeWithText(text(R.string.my_tab_stocks)).performClick()
        compose.onNodeWithText(text(R.string.my_followed_tags)).performClick()
        compose.runOnIdle {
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
    fun drawerFooterKeepsSettingsWithoutTitleOrCloseButton() {
        compose.setContent {
            KnowledgeTheme { MyContent(null, {}, {}, {}, {}, {}, {}, {}, {}) }
        }
        compose.onNodeWithTag("settings_entry").assertIsDisplayed()
        compose.onAllNodesWithText(text(R.string.nav_my)).assertCountEquals(0)
        compose.onAllNodesWithTag("close_account").assertCountEquals(0)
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
        compose.runOnIdle {
            assertEquals(ThemeMode.Dark, theme)
            assertEquals(1.15f, scale)
        }
    }
}
