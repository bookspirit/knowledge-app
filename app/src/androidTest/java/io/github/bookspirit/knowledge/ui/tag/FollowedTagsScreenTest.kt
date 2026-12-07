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
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.qiita.PagingUiState
import io.github.bookspirit.knowledge.qiita.QiitaTagSummary
import io.github.bookspirit.knowledge.ui.common.PreviewData
import io.github.bookspirit.knowledge.ui.createDeviceComposeRule
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FollowedTagsScreenTest {
    @get:Rule val compose = createDeviceComposeRule()
    private fun text(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    @Test
    fun guestDoesNotSeePreviousAccountTagsAndCanGoToLogin() {
        var login = false
        compose.setContent {
            KnowledgeTheme { FollowedTagsContent(false, PagingUiState(items = PreviewData.tags, hasMore = false), {}, { login = true }, {}, {}, {}, {}) }
        }
        compose.onAllNodesWithText(PreviewData.tags.first().id).assertCountEquals(0)
        compose.onNodeWithText(text(R.string.login_required_action)).performClick()
        compose.runOnIdle { assertTrue(login) }
    }

    @Test
    fun emptyFollowingListProvidesDiscoveryGuidance() {
        compose.setContent {
            KnowledgeTheme { FollowedTagsContent(true, PagingUiState(hasMore = false), {}, {}, {}, {}, {}, {}) }
        }
        compose.onNodeWithText(text(R.string.tags_empty)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.tags_empty_message)).assertIsDisplayed()
    }

    @Test
    fun failedListCanBeRetried() {
        var retried = false
        compose.setContent {
            KnowledgeTheme { FollowedTagsContent(true, PagingUiState(error = "offline"), {}, {}, {}, { retried = true }, {}, {}) }
        }
        compose.onNodeWithText(text(R.string.retry)).performClick()
        compose.runOnIdle { assertTrue(retried) }
    }

    @Test
    fun tagRowOpensTheSelectedTag() {
        var opened: QiitaTagSummary? = null
        compose.setContent {
            KnowledgeTheme { FollowedTagsContent(true, PagingUiState(items = PreviewData.tags, hasMore = false), {}, {}, {}, {}, {}, { opened = it }) }
        }
        compose.onNodeWithText(PreviewData.tags.first().id).performClick()
        compose.runOnIdle { assertEquals(PreviewData.tags.first(), opened) }
    }
}
