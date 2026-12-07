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

package io.github.bookspirit.knowledge.ui.tag

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.qiita.PagingUiState
import io.github.bookspirit.knowledge.qiita.QiitaItem
import io.github.bookspirit.knowledge.qiita.QiitaTagSummary
import io.github.bookspirit.knowledge.ui.common.PreviewData
import io.github.bookspirit.knowledge.ui.createDeviceComposeRule
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TagScreenTest {
    @get:Rule val compose = createDeviceComposeRule()
    private fun text(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)
    private val tag = QiitaTagSummary(id = "Kotlin", itemsCount = 100, followersCount = 50)

    @Test
    fun guestCanRequestLoginFromFollowButton() {
        var followed = false
        compose.setContent {
            KnowledgeTheme { TagContent(TagUiState(tagId = tag.id, tag = tag), PagingUiState(hasMore = false), {}, {}, { followed = true }, {}, {}, {}, {}) }
        }
        compose.onNodeWithText(text(R.string.follow)).performClick()
        compose.runOnIdle { assertTrue(followed) }
    }

    @Test
    fun tagArticlesOpenTheSelectedArticle() {
        var opened: QiitaItem? = null
        compose.setContent {
            KnowledgeTheme { TagContent(TagUiState(tagId = tag.id, tag = tag), PagingUiState(items = PreviewData.articles, hasMore = false), {}, {}, {}, {}, {}, {}, { opened = it }) }
        }
        compose.onNodeWithText(PreviewData.articles.first().title).performClick()
        compose.runOnIdle { assertEquals(PreviewData.articles.first(), opened) }
    }

    @Test
    fun unknownStatusDisablesWritesButAllowsRetry() {
        var retried = false
        compose.setContent {
            KnowledgeTheme {
                TagContent(TagUiState(tagId = tag.id, tag = tag, accountId = "me", followError = "offline"), PagingUiState(hasMore = false), {}, {}, {}, { retried = true }, {}, {}, {})
            }
        }
        compose.onNodeWithText(text(R.string.tag_follow_unknown)).assertIsNotEnabled()
        compose.onNodeWithText("offline").assertIsDisplayed()
        compose.onNodeWithText(text(R.string.tag_retry_follow)).performClick()
        compose.runOnIdle { assertTrue(retried) }
    }

    @Test
    fun pendingFollowPreventsDuplicateWrites() {
        compose.setContent {
            KnowledgeTheme { TagContent(TagUiState(tagId = tag.id, tag = tag, accountId = "me", following = true, followPending = true), PagingUiState(hasMore = false), {}, {}, {}, {}, {}, {}, {}) }
        }
        compose.onNodeWithText(text(R.string.unfollow)).assertIsNotEnabled()
    }

    @Test
    fun knownFollowedTagOffersUnfollow() {
        var unfollowed = false
        compose.setContent {
            KnowledgeTheme { TagContent(TagUiState(tagId = tag.id, tag = tag, accountId = "me", following = true), PagingUiState(hasMore = false), {}, {}, { unfollowed = true }, {}, {}, {}, {}) }
        }
        compose.onNodeWithText(text(R.string.unfollow)).performClick()
        compose.runOnIdle { assertTrue(unfollowed) }
    }

    @Test
    fun metadataFailureCanBeRetried() {
        var retried = false
        compose.setContent {
            KnowledgeTheme { TagContent(TagUiState(tagId = tag.id, error = "not found"), PagingUiState(hasMore = false), {}, { retried = true }, {}, {}, {}, {}, {}) }
        }
        compose.onNodeWithText("not found").assertIsDisplayed()
        compose.onNodeWithText(text(R.string.retry)).performClick()
        compose.runOnIdle { assertTrue(retried) }
    }

    @Test
    fun tagWithoutArticlesShowsAnExplicitEmptyState() {
        compose.setContent {
            KnowledgeTheme { TagContent(TagUiState(tagId = tag.id, tag = tag), PagingUiState(hasMore = false), {}, {}, {}, {}, {}, {}, {}) }
        }
        compose.onNodeWithText(text(R.string.tag_no_articles)).assertIsDisplayed()
    }
}
