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

package io.github.bookspirit.knowledge.ui.create

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.data.ArticleDraft
import io.github.bookspirit.knowledge.ui.createDeviceComposeRule
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ArticleEditorTest {
    @get:Rule val compose = createDeviceComposeRule()
    private fun text(id: Int, vararg args: Any) =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)

    private fun editor(
        state: DraftEditorState,
        loggedIn: Boolean = true,
        onPublish: () -> Boolean = { true },
        onDelete: () -> Unit = {},
        onPrivateChange: (Boolean) -> Unit = {},
    ): @androidx.compose.runtime.Composable () -> Unit = {
        KnowledgeTheme {
            ArticleEditorContent(
                state = state,
                loggedIn = loggedIn,
                onTitleChange = {}, onBodyChange = {}, onTagsChange = {},
                onPrivateChange = onPrivateChange,
                onPublish = onPublish, onSaveNow = {}, onDiscard = onDelete, onBack = {},
            )
        }
    }

    private val valid = DraftEditorState(
        localId = "local",
        title = "My title",
        body = "# Body",
        tagsText = "Android, Compose",
    )

    @Test
    fun publishWithMissingFieldsShowsFieldErrorsAndSkipsCallback() {
        var called = false
        compose.setContent(editor(DraftEditorState(localId = "local"), onPublish = { called = true; true }))
        compose.onNodeWithTag("publish_action").performClick()
        compose.onNodeWithText(text(R.string.editor_error_title_empty)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.editor_error_body_empty)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.editor_error_tags_empty)).assertIsDisplayed()
        compose.runOnIdle { assertFalse(called) }
    }

    @Test
    fun previewTabReplacesTheMarkdownField() {
        compose.setContent(editor(valid))
        compose.onNodeWithTag("draft_body").assertIsDisplayed()
        compose.onNodeWithText(text(R.string.editor_preview_tab)).performClick()
        compose.onAllNodesWithTag("draft_body").assertCountEquals(0)
    }

    @Test
    fun emptyPreviewExplainsThereIsNothingToRender() {
        compose.setContent(editor(DraftEditorState(localId = "local", title = "T", tagsText = "tag")))
        compose.onNodeWithText(text(R.string.editor_preview_tab)).performClick()
        compose.onNodeWithText(text(R.string.editor_preview_empty)).assertIsDisplayed()
    }

    @Test
    fun publishRequiresConfirmationBeforeCallingBack() {
        var called = false
        compose.setContent(editor(valid, onPublish = { called = true; true }))
        compose.onNodeWithTag("publish_action").performClick()
        compose.onNodeWithText(text(R.string.editor_publish_confirm_title)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.editor_publish_confirm_tags, "Android, Compose")).assertIsDisplayed()
        compose.runOnIdle { assertFalse(called) }
        compose.onNodeWithTag("confirm_publish").performClick()
        compose.runOnIdle { assertTrue(called) }
    }

    @Test
    fun loggedOutAuthorSeesHintAndCannotOpenPublishConfirmation() {
        compose.setContent(editor(valid, loggedIn = false))
        compose.onNodeWithText(text(R.string.editor_login_required)).assertIsDisplayed()
        compose.onNodeWithTag("publish_action").performClick()
        compose.onAllNodesWithText(text(R.string.editor_publish_confirm_title)).assertCountEquals(0)
    }

    @Test
    fun discardRequiresConfirmation() {
        var discarded = false
        compose.setContent(editor(valid, onDelete = { discarded = true }))
        compose.onNodeWithText(text(R.string.editor_discard)).performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.editor_discard_confirm)).assertIsDisplayed()
        compose.runOnIdle { assertFalse(discarded) }
        compose.onNodeWithTag("confirm_discard").performClick()
        compose.runOnIdle { assertTrue(discarded) }
    }

    @Test
    fun publishingFailureMessageIsVisibleAndDraftLimitIsSurfaced() {
        compose.setContent(
            editor(
                valid.copy(publishError = "rate limited", draftLimitReached = true),
            ),
        )
        compose.onNodeWithText("rate limited").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(text(R.string.editor_draft_limit)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun editingPublishedArticleUsesSaveAndHidesLocalDraftActions() {
        compose.setContent(editor(valid.copy(itemId = "item-1")))
        compose.onNodeWithText(text(R.string.editor_title_edit)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.editor_remote_hint)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.editor_save)).assertIsDisplayed()
        compose.onAllNodesWithText(text(R.string.editor_discard)).assertCountEquals(0)
        compose.onAllNodesWithText(text(R.string.editor_save_now)).assertCountEquals(0)
        compose.onAllNodesWithText(text(R.string.editor_autosaved)).assertCountEquals(0)
    }

    @Test
    fun savingPublishedChangesAsksForConfirmation() {
        var called = false
        compose.setContent(editor(valid.copy(itemId = "item-1"), onPublish = { called = true; true }))
        compose.onNodeWithTag("publish_action").performClick()
        compose.onNodeWithText(text(R.string.editor_save_confirm_title)).assertIsDisplayed()
        compose.runOnIdle { assertFalse(called) }
        compose.onNodeWithTag("confirm_publish").performClick()
        compose.runOnIdle { assertTrue(called) }
    }

    @Test
    fun publishedLoadFailureCanBeRetried() {
        var retried = false
        compose.setContent {
            KnowledgeTheme {
                ArticleEditorContent(
                    state = DraftEditorState(itemId = "item-1", loadError = "network down"),
                    loggedIn = true,
                    onTitleChange = {}, onBodyChange = {}, onTagsChange = {}, onPrivateChange = {},
                    onPublish = { false }, onSaveNow = {}, onDiscard = {}, onBack = {},
                    onRetryLoad = { retried = true },
                )
            }
        }
        compose.onNodeWithText("network down").assertIsDisplayed()
        compose.onNodeWithText(text(R.string.retry)).performClick()
        compose.runOnIdle { assertTrue(retried) }
    }

    @Test
    fun markdownToolbarInsertsFormattingIntoTheBody() {
        compose.setContent(editor(DraftEditorState(localId = "local")))
        compose.onNodeWithTag("format_bold").performClick()
        compose.onNodeWithTag("draft_body").assertTextContains("**text**")
    }

    @Test
    fun newArticlesCanChooseLimitedSharing() {
        var isPrivate: Boolean? = null
        compose.setContent(
            editor(
                DraftEditorState(localId = "local", title = "T", tagsText = "tag"),
                onPrivateChange = { isPrivate = it },
            ),
        )
        compose.onNodeWithTag("visibility_switch").assertIsEnabled().performClick()
        compose.runOnIdle { assertEquals(true, isPrivate) }
        compose.onNodeWithText(text(R.string.editor_visibility_public_hint)).assertIsDisplayed()
    }

    @Test
    fun publicPublishedArticleCannotReturnToLimitedSharing() {
        compose.setContent(
            editor(
                DraftEditorState(
                    itemId = "item-1",
                    title = "T",
                    body = "B",
                    tagsText = "tag",
                    private = false,
                    originalPrivate = false,
                ),
            ),
        )
        compose.onNodeWithTag("visibility_switch").assertIsNotEnabled()
        compose.onNodeWithText(text(R.string.editor_visibility_locked)).assertIsDisplayed()
    }

    @Test
    fun limitedPublishedArticleCanBeMadePublic() {
        compose.setContent(
            editor(
                DraftEditorState(
                    itemId = "item-1",
                    title = "T",
                    body = "B",
                    tagsText = "tag",
                    private = true,
                    originalPrivate = true,
                ),
            ),
        )
        compose.onNodeWithTag("visibility_switch").assertIsEnabled()
        compose.onNodeWithText(text(R.string.editor_visibility_private_hint)).assertIsDisplayed()
    }
}

class DraftsScreenTest {
    @get:Rule val compose = createDeviceComposeRule()
    private fun text(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)
    private val drafts = listOf(
        ArticleDraft("a", "Kotlin draft", "Body", listOf("Android"), 100),
        ArticleDraft("b", "", "", emptyList(), 200),
    )

    @Test
    fun draftOpensAndShowsUntitledFallback() {
        var opened: ArticleDraft? = null
        compose.setContent {
            KnowledgeTheme { DraftsContent(drafts, {}, {}, { opened = it }, {}) }
        }
        compose.onNodeWithText("Kotlin draft").performClick()
        compose.onNodeWithText(text(R.string.drafts_untitled)).assertIsDisplayed()
        compose.runOnIdle { assertEquals("a", opened?.localId) }
    }

    @Test
    fun deleteNeedsConfirmation() {
        var deleted = ""
        compose.setContent {
            KnowledgeTheme { DraftsContent(drafts, {}, {}, {}, { deleted = it }) }
        }
        compose.onNodeWithTag("delete_draft_a").performClick()
        compose.onNodeWithText(text(R.string.drafts_delete_confirm)).assertIsDisplayed()
        compose.runOnIdle { assertEquals("", deleted) }
        compose.onNodeWithTag("confirm_delete_draft").performClick()
        compose.runOnIdle { assertEquals("a", deleted) }
    }

    @Test
    fun emptyDraftListExplainsHowToStart() {
        compose.setContent { KnowledgeTheme { DraftsContent(emptyList(), {}, {}, {}, {}) } }
        compose.onNodeWithText(text(R.string.drafts_empty)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.drafts_empty_message)).assertIsDisplayed()
    }
}
