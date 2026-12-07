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

package io.github.bookspirit.knowledge.ui.user

import androidx.compose.ui.test.assertIsDisplayed
import io.github.bookspirit.knowledge.ui.createDeviceComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.qiita.PagingUiState
import io.github.bookspirit.knowledge.qiita.QiitaUser
import io.github.bookspirit.knowledge.ui.common.PreviewData
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ConnectionsScreenTest {
    @get:Rule val compose = createDeviceComposeRule()
    private fun text(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    @Test
    fun userRowOpensTheSelectedUser() {
        var clicked: QiitaUser? = null
        compose.setContent {
            KnowledgeTheme {
                ConnectionsContent("qiita", ConnectionKind.Followers, PagingUiState(items = listOf(PreviewData.user), hasMore = false), {}, {}, {}, {}, { clicked = it })
            }
        }
        compose.onNodeWithText("@${PreviewData.user.id}").performClick()
        compose.runOnIdle { assertEquals(PreviewData.user, clicked) }
    }

    @Test
    fun emptyFolloweesShowsAnExplicitEmptyState() {
        compose.setContent {
            KnowledgeTheme {
                ConnectionsContent("qiita", ConnectionKind.Followees, PagingUiState(hasMore = false), {}, {}, {}, {}, {})
            }
        }
        compose.onNodeWithText(text(R.string.connections_no_followees)).assertIsDisplayed()
    }

    @Test
    fun initialFailureProvidesRetry() {
        var retried = false
        compose.setContent {
            KnowledgeTheme {
                ConnectionsContent("qiita", ConnectionKind.Followers, PagingUiState(error = "offline"), {}, {}, { retried = true }, {}, {})
            }
        }
        compose.onNodeWithText("offline").assertIsDisplayed()
        compose.onNodeWithText(text(R.string.retry)).performClick()
        compose.runOnIdle { assertTrue(retried) }
    }

    @Test
    fun profileStatisticsOpenConnectionLists() {
        var followers = false
        var followees = false
        compose.setContent {
            KnowledgeTheme {
                UserContent(
                    profile = UserProfileState(user = PreviewData.user, isSelf = true),
                    posts = PagingUiState(hasMore = false),
                    stocks = PagingUiState(hasMore = false),
                    selectedTab = 0,
                    onTabSelected = {}, onFollow = {}, onRetry = {},
                    onLoadMorePosts = {}, onRetryPosts = {}, onLoadMoreStocks = {}, onRetryStocks = {},
                    onArticleClick = {}, onOpenUrl = {},
                    onFollowersClick = { followers = true },
                    onFolloweesClick = { followees = true },
                )
            }
        }
        compose.onNodeWithText(text(R.string.stat_followers)).performClick()
        compose.onNodeWithText(text(R.string.stat_followees)).performClick()
        compose.runOnIdle { assertTrue(followers); assertTrue(followees) }
    }
}
