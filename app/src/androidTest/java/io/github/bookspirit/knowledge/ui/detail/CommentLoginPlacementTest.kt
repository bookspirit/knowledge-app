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

package io.github.bookspirit.knowledge.ui.detail

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.test.platform.app.InstrumentationRegistry
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.qiita.PagingUiState
import io.github.bookspirit.knowledge.ui.common.PreviewData
import io.github.bookspirit.knowledge.ui.createDeviceComposeRule
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CommentLoginPlacementTest {
    @get:Rule val compose = createDeviceComposeRule()
    private fun text(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    @Composable
    private fun TestArticle(
        userId: String? = null,
        onLogin: () -> Unit = {},
        commentText: String = "",
        onCommentTextChange: (String) -> Unit = {},
        onSendComment: () -> Unit = {},
    ) {
        ArticleDetailContent(
            state = DetailUiState(article = PreviewData.articles.first().copy(body = (1..80).joinToString("\n\n") { "Paragraph $it" })),
            comments = PagingUiState(hasMore = false),
            textScale = 1f,
            onRetry = {}, onAuthorClick = {}, onTagClick = {}, onLike = {}, onStock = {},
            onLoadMoreComments = {}, onRetryComments = {}, onOpenLink = {},
            currentUserId = userId,
            onLoginToComment = onLogin,
            commentText = commentText,
            onCommentTextChange = onCommentTextChange,
            onSendComment = onSendComment,
        )
    }

    private fun awaitArticleBody() {
        // Markdown parsing runs off the Compose test clock. Its loading placeholder
        // is much shorter than the final body, so wait before asserting positions.
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithText("Paragraph 1").fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitForIdle()
    }

    @Test
    fun guestPromptAppearsOnlyAtTheCommentsAndScrollsAway() {
        var loginClicked = false
        compose.setContent { KnowledgeTheme { TestArticle(onLogin = { loginClicked = true }) } }
        awaitArticleBody()
        compose.onNodeWithText(text(R.string.login_to_comment)).assertIsNotDisplayed()
        compose.onNodeWithTag("article_detail_list").performScrollToNode(hasTestTag("comment_login_prompt"))
        compose.onNodeWithText(text(R.string.login_to_comment)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.login_required_action)).performClick()
        compose.runOnIdle { assertTrue(loginClicked) }
        compose.onNodeWithTag("article_detail_list").performScrollToIndex(0)
        compose.onNodeWithText(text(R.string.login_to_comment)).assertIsNotDisplayed()
    }

    @Test
    fun signedInReaderHasNoInlineLoginPrompt() {
        compose.setContent { KnowledgeTheme { TestArticle(userId = "me") } }
        awaitArticleBody()
        compose.onNodeWithTag("article_detail_list").performScrollToNode(hasText(text(R.string.detail_no_comments)))
        compose.onNodeWithText(text(R.string.detail_no_comments)).assertIsDisplayed()
        compose.onAllNodesWithText(text(R.string.login_to_comment)).assertCountEquals(0)
    }

    @Test
    fun signedInComposerSitsAtTheTopOfTheCommentsAndScrollsAway() {
        var sent = false
        compose.setContent {
            KnowledgeTheme { TestArticle(userId = "me", commentText = "Great post", onSendComment = { sent = true }) }
        }
        awaitArticleBody()
        // The composer is part of the article list, not a fixed bottom bar.
        compose.onAllNodesWithTag("comment_input").assertCountEquals(0)
        compose.onNodeWithTag("article_detail_list").performScrollToNode(hasTestTag("comment_composer"))
        compose.onNodeWithTag("comment_input").assertIsDisplayed()
        compose.onNodeWithTag("comment_send").performClick()
        compose.runOnIdle { assertTrue(sent) }
    }

    @Test
    fun missingArticleDoesNotExposeACommentLoginPrompt() {
        compose.setContent {
            KnowledgeTheme {
                ArticleDetailContent(
                    state = DetailUiState(error = "not found"),
                    comments = PagingUiState(hasMore = false),
                    textScale = 1f,
                    onRetry = {}, onAuthorClick = {}, onTagClick = {}, onLike = {}, onStock = {},
                    onLoadMoreComments = {}, onRetryComments = {}, onOpenLink = {},
                )
            }
        }
        compose.onNodeWithText("not found").assertIsDisplayed()
        compose.onAllNodesWithText(text(R.string.login_to_comment)).assertCountEquals(0)
    }
}
