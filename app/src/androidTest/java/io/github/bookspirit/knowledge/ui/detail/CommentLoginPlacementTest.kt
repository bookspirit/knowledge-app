package io.github.bookspirit.knowledge.ui.detail

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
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
    private fun TestArticle(userId: String? = null, onLogin: () -> Unit = {}) {
        ArticleDetailContent(
            state = DetailUiState(article = PreviewData.articles.first().copy(body = (1..80).joinToString("\n\n") { "Paragraph $it" })),
            comments = PagingUiState(hasMore = false),
            textScale = 1f,
            onRetry = {}, onAuthorClick = {}, onTagClick = {}, onLike = {}, onStock = {},
            onLoadMoreComments = {}, onRetryComments = {}, onOpenLink = {},
            currentUserId = userId,
            onLoginToComment = onLogin,
        )
    }

    @Test
    fun guestPromptAppearsOnlyAtTheCommentsAndScrollsAway() {
        var loginClicked = false
        compose.setContent { KnowledgeTheme { TestArticle(onLogin = { loginClicked = true }) } }
        compose.onNodeWithText(text(R.string.login_to_comment)).assertDoesNotExist()
        compose.onNodeWithTag("article_detail_list").performScrollToNode(hasTestTag("comment_login_prompt"))
        compose.onNodeWithText(text(R.string.login_to_comment)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.login_required_action)).performClick()
        compose.runOnIdle { assertTrue(loginClicked) }
        compose.onNodeWithTag("article_detail_list").performScrollToIndex(0)
        compose.onNodeWithText(text(R.string.login_to_comment)).assertDoesNotExist()
    }

    @Test
    fun signedInReaderHasNoInlineLoginPrompt() {
        compose.setContent { KnowledgeTheme { TestArticle(userId = "me") } }
        compose.onNodeWithTag("article_detail_list").performScrollToNode(hasText(text(R.string.detail_no_comments)))
        compose.onNodeWithText(text(R.string.detail_no_comments)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.login_to_comment)).assertDoesNotExist()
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
        compose.onNodeWithText(text(R.string.login_to_comment)).assertDoesNotExist()
    }
}
