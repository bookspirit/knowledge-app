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

package io.github.bookspirit.knowledge.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.platform.app.InstrumentationRegistry
import io.github.bookspirit.knowledge.ExternalArticleRequest
import io.github.bookspirit.knowledge.KnowledgeApp
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.navigation.QiitaArticleLink
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme
import org.junit.Rule
import org.junit.Test

class AppNavigationTest {
    @get:Rule val compose = createDeviceComposeRule()
    private fun text(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    private fun openDrawer() {
        compose.onNodeWithTag("my_entry").performClick()
        compose.onNodeWithTag("settings_entry").assertIsDisplayed()
    }

    @Test
    fun avatarOpensAccountDrawerAndBackDismissesIt() {
        compose.setContent { KnowledgeTheme { KnowledgeApp() } }
        compose.onNodeWithText(text(R.string.feed_latest)).assertIsDisplayed()
        openDrawer()
        compose.onNodeWithText(text(R.string.my_write_article)).assertIsDisplayed()
        compose.onRoot().performTouchInput {
            swipeLeft(startX = width * 0.5f, endX = 1f, durationMillis = 300)
        }
        compose.waitForIdle()
        compose.onNodeWithText(text(R.string.my_write_article)).assertIsNotDisplayed()
        compose.onNodeWithTag("my_entry").assertIsDisplayed()
    }

    @Test
    fun leftEdgeSwipeOpensTheAccountDrawer() {
        compose.setContent { KnowledgeTheme { KnowledgeApp() } }
        compose.onRoot().performTouchInput {
            swipeRight(startX = 1f, endX = width * 0.6f, durationMillis = 300)
        }
        compose.waitForIdle()
        compose.onNodeWithTag("settings_entry").assertIsDisplayed()
    }

    @Test
    fun settingsFromDrawerOpensItsScreenAndReturnsHome() {
        compose.setContent { KnowledgeTheme { KnowledgeApp() } }
        openDrawer()
        compose.onNodeWithTag("settings_entry").performClick()
        compose.onNodeWithText(text(R.string.settings_theme)).assertIsDisplayed()
        compose.onNodeWithContentDescription(text(R.string.back)).performClick()
        compose.onNodeWithTag("my_entry").assertIsDisplayed()
    }

    @Test
    fun readingHistoryFromDrawerOpensAndReturnsHome() {
        compose.setContent { KnowledgeTheme { KnowledgeApp() } }
        openDrawer()
        compose.onNodeWithText(text(R.string.reading_history)).performClick()
        compose.onNodeWithContentDescription(text(R.string.back)).assertIsDisplayed()
        compose.onNodeWithContentDescription(text(R.string.back)).performClick()
        compose.onNodeWithTag("my_entry").assertIsDisplayed()
    }

    @Test
    fun offlineArticlesFromDrawerOpenAndReturnHome() {
        compose.setContent { KnowledgeTheme { KnowledgeApp() } }
        openDrawer()
        compose.onNodeWithText(text(R.string.offline_articles)).performClick()
        compose.onNodeWithContentDescription(text(R.string.back)).assertIsDisplayed()
        compose.onNodeWithContentDescription(text(R.string.back)).performClick()
        compose.onNodeWithTag("my_entry").assertIsDisplayed()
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

    @Test
    fun noBottomNavigationAnywhere() {
        compose.setContent { KnowledgeTheme { KnowledgeApp() } }
        compose.onAllNodesWithContentDescription(text(R.string.nav_home)).assertCountEquals(0)
    }
}
