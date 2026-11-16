package io.github.bookspirit.knowledge.ui.detail

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import io.github.bookspirit.knowledge.ui.createDeviceComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.ui.common.PreviewData
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CommentManagementTest {
    @get:Rule val compose = createDeviceComposeRule()
    private fun text(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    @Test
    fun ownCommentExposesEditAndDelete() {
        var edited = false
        var deleted = false
        compose.setContent {
            KnowledgeTheme {
                CommentRow(PreviewData.comments.first(), 1f, {}, {}, canManage = true, onEdit = { edited = true }, onDelete = { deleted = true })
            }
        }
        compose.onNodeWithText(text(R.string.comment_edit)).performClick()
        compose.onNodeWithText(text(R.string.comment_delete)).performClick()
        compose.runOnIdle { assertTrue(edited); assertTrue(deleted) }
    }

    @Test
    fun otherCommentHasNoManagementActions() {
        compose.setContent {
            KnowledgeTheme { CommentRow(PreviewData.comments.first(), 1f, {}, {}, canManage = false) }
        }
        compose.onAllNodesWithText(text(R.string.comment_edit)).assertCountEquals(0)
        compose.onAllNodesWithText(text(R.string.comment_delete)).assertCountEquals(0)
    }

    @Test
    fun emptyDraftCannotBeSaved() {
        compose.setContent {
            KnowledgeTheme {
                CommentManagementDialog(CommentManagementState(editing = PreviewData.comments.first(), body = " "), {}, {}, {}, {})
            }
        }
        compose.onNodeWithText(text(R.string.save)).assertIsNotEnabled()
    }

    @Test
    fun failedEditDisplaysItsDraftAndError() {
        compose.setContent {
            KnowledgeTheme {
                CommentManagementDialog(CommentManagementState(editing = PreviewData.comments.first(), body = "unsent draft", error = "offline"), {}, {}, {}, {})
            }
        }
        compose.onNodeWithText("unsent draft").assertIsDisplayed()
        compose.onNodeWithText("offline").assertIsDisplayed()
    }

    @Test
    fun deleteDialogRequiresExplicitConfirmation() {
        var deleted = false
        compose.setContent {
            KnowledgeTheme {
                CommentManagementDialog(CommentManagementState(deleting = PreviewData.comments.first()), {}, {}, { deleted = true }, {})
            }
        }
        compose.onNodeWithText(text(R.string.comment_delete_confirm)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.delete)).performClick()
        compose.runOnIdle { assertTrue(deleted) }
    }

    @Test
    fun pendingRequestDisablesDismissal() {
        compose.setContent {
            KnowledgeTheme {
                CommentManagementDialog(CommentManagementState(deleting = PreviewData.comments.first(), busy = true), {}, {}, {}, {})
            }
        }
        compose.onNodeWithText(text(R.string.cancel)).assertIsNotEnabled()
    }
}
