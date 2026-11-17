package io.github.bookspirit.knowledge.ui.create

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.data.ArticleDraft
import io.github.bookspirit.knowledge.data.SessionState
import io.github.bookspirit.knowledge.ui.common.ErrorView
import io.github.bookspirit.knowledge.ui.common.KnowledgeTopBar
import io.github.bookspirit.knowledge.ui.common.LoadingView
import io.github.bookspirit.knowledge.ui.detail.QiitaMarkdown
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme

@Composable
fun ArticleEditorScreen(
    navController: NavHostController,
    draftId: String,
    itemId: String = "",
    viewModel: CreateViewModel = viewModel(),
) {
    val state by viewModel.controller.state.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()
    val loggedIn = session is SessionState.LoggedIn

    LaunchedEffect(draftId, itemId) {
        if (itemId.isNotBlank()) {
            viewModel.controller.openPublished(itemId)
        } else {
            viewModel.controller.open(draftId.ifBlank { null })
        }
    }
    val editingPublished by rememberUpdatedState(state.editingPublished)
    LaunchedEffect(Unit) {
        viewModel.controller.published.collect { item ->
            navController.popBackStack()
            // A new article needs its own detail screen; an edit returns to the open detail.
            if (!editingPublished) {
                navController.navigate("detail?itemId=${Uri.encode(item.id)}")
            }
        }
    }
    ArticleEditorContent(
        state = state,
        loggedIn = loggedIn,
        onTitleChange = viewModel.controller::updateTitle,
        onBodyChange = viewModel.controller::updateBody,
        onTagsChange = viewModel.controller::updateTags,
        onPublish = viewModel.controller::publishNow,
        onSaveNow = viewModel.controller::saveNow,
        onRetryLoad = viewModel.controller::retryLoad,
        onDiscard = {
            viewModel.controller.discard()
            navController.popBackStack()
        },
        onBack = {
            viewModel.controller.saveNow()
            navController.popBackStack()
        },
    )
}

@Composable
internal fun ArticleEditorContent(
    state: DraftEditorState,
    loggedIn: Boolean,
    onTitleChange: (String) -> Unit,
    onBodyChange: (String) -> Unit,
    onTagsChange: (String) -> Unit,
    onPublish: () -> Boolean,
    onSaveNow: () -> Unit,
    onDiscard: () -> Unit,
    onBack: () -> Unit,
    onRetryLoad: () -> Unit = {},
) {
    var preview by rememberSaveable { mutableStateOf(false) }
    var attempted by rememberSaveable { mutableStateOf(false) }
    var showPublishConfirm by rememberSaveable { mutableStateOf(false) }
    var showDiscardConfirm by rememberSaveable { mutableStateOf(false) }
    val validation = state.validation
    val issues = validation.issues
    val editingPublished = state.editingPublished

    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        KnowledgeTopBar(
            title = stringResource(
                when {
                    editingPublished -> R.string.editor_title_edit
                    state.lastSavedAt != null -> R.string.editor_title_draft
                    else -> R.string.editor_title_new
                },
            ),
            onBack = onBack,
            actions = {
                TextButton(
                    onClick = {
                        attempted = true
                        if (!validation.valid) return@TextButton
                        if (!loggedIn) return@TextButton
                        showPublishConfirm = true
                    },
                    enabled = !state.publishing && !state.loading && state.loadError.isBlank(),
                    modifier = Modifier.testTag("publish_action"),
                ) {
                    if (state.publishing) {
                        CircularProgressIndicator(Modifier.height(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text(stringResource(if (editingPublished) R.string.editor_save else R.string.editor_publish))
                    }
                }
            },
        )
        when {
            state.loading -> LoadingView(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                label = stringResource(R.string.editor_loading),
            )
            state.loadError.isNotBlank() -> ErrorView(
                message = state.loadError,
                onRetry = onRetryLoad,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
            else -> EditorFields(
                state = state,
                editingPublished = editingPublished,
                loggedIn = loggedIn,
                attempted = attempted,
                preview = preview,
                issues = issues,
                onPreviewChange = { preview = it },
                onTitleChange = onTitleChange,
                onBodyChange = onBodyChange,
                onTagsChange = onTagsChange,
                onSaveNow = onSaveNow,
                onDiscard = { showDiscardConfirm = true },
            )
        }
    }

    if (showPublishConfirm) {
        AlertDialog(
            onDismissRequest = { showPublishConfirm = false },
            title = {
                Text(
                    stringResource(
                        if (editingPublished) {
                            R.string.editor_save_confirm_title
                        } else {
                            R.string.editor_publish_confirm_title
                        },
                    ),
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(validation.title, style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(R.string.editor_publish_confirm_tags, validation.tags.joinToString(", ")))
                    Text(
                        stringResource(
                            if (editingPublished) {
                                R.string.editor_save_confirm_body
                            } else {
                                R.string.editor_publish_confirm_body
                            },
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPublishConfirm = false
                        if (onPublish()) attempted = false
                    },
                    modifier = Modifier.testTag("confirm_publish"),
                ) {
                    Text(stringResource(if (editingPublished) R.string.editor_save else R.string.editor_publish))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPublishConfirm = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            title = { Text(stringResource(R.string.editor_discard)) },
            text = { Text(stringResource(R.string.editor_discard_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardConfirm = false
                    onDiscard()
                }, modifier = Modifier.testTag("confirm_discard")) {
                    Text(stringResource(R.string.editor_discard))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun ColumnScope.EditorFields(
    state: DraftEditorState,
    editingPublished: Boolean,
    loggedIn: Boolean,
    attempted: Boolean,
    preview: Boolean,
    issues: Map<DraftField, DraftIssue>,
    onPreviewChange: (Boolean) -> Unit,
    onTitleChange: (String) -> Unit,
    onBodyChange: (String) -> Unit,
    onTagsChange: (String) -> Unit,
    onSaveNow: () -> Unit,
    onDiscard: () -> Unit,
) {
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp)) {
        if (editingPublished) {
            Text(
                text = stringResource(R.string.editor_remote_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
        }
        OutlinedTextField(
            value = state.title,
            onValueChange = onTitleChange,
            modifier = Modifier.fillMaxWidth().testTag("draft_title"),
            singleLine = true,
            label = { Text(stringResource(R.string.editor_title_label)) },
            isError = attempted && issues[DraftField.Title] != null,
            supportingText = draftIssueText(DraftField.Title, issues[DraftField.Title], attempted),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = state.tagsText,
            onValueChange = onTagsChange,
            modifier = Modifier.fillMaxWidth().testTag("draft_tags"),
            singleLine = true,
            label = { Text(stringResource(R.string.editor_tags_label)) },
            isError = attempted && issues[DraftField.Tags] != null,
            supportingText = draftIssueText(DraftField.Tags, issues[DraftField.Tags], attempted)
                ?: { Text(stringResource(R.string.editor_tags_hint)) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        )
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !preview, onClick = { onPreviewChange(false) }, label = { Text(stringResource(R.string.editor_edit_tab)) })
            FilterChip(selected = preview, onClick = { onPreviewChange(true) }, label = { Text(stringResource(R.string.editor_preview_tab)) })
            Spacer(Modifier.weight(1f))
            if (!editingPublished) {
                Text(
                    text = when {
                        state.saving -> stringResource(R.string.editor_saving)
                        state.lastSavedAt != null -> stringResource(R.string.editor_autosaved)
                        else -> ""
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        if (preview) {
            if (state.body.isBlank()) {
                Text(
                    stringResource(R.string.editor_preview_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                QiitaMarkdown(markdown = state.body, textScale = 1f, onOpenLink = {})
            }
        } else {
            OutlinedTextField(
                value = state.body,
                onValueChange = onBodyChange,
                modifier = Modifier.fillMaxWidth().heightIn(min = 240.dp).testTag("draft_body"),
                minLines = 12,
                label = { Text(stringResource(R.string.editor_body_label)) },
                isError = attempted && issues[DraftField.Body] != null,
                supportingText = draftIssueText(DraftField.Body, issues[DraftField.Body], attempted),
            )
        }
        if (!loggedIn) {
            Text(
                stringResource(R.string.editor_login_required),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        if (!editingPublished && state.draftLimitReached) {
            Text(
                stringResource(R.string.editor_draft_limit),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        if (state.publishError.isNotBlank()) {
            Text(
                state.publishError,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        if (!editingPublished) {
            HorizontalDivider(Modifier.padding(top = 16.dp, bottom = 8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onSaveNow) { Text(stringResource(R.string.editor_save_now)) }
                TextButton(onClick = onDiscard) { Text(stringResource(R.string.editor_discard)) }
            }
        }
    }
}

@Composable
private fun draftIssueText(field: DraftField, issue: DraftIssue?, show: Boolean): (@Composable () -> Unit)? {
    if (!show || issue == null) return null
    val message = stringResource(
        when (issue) {
            DraftIssue.EmptyTitle -> R.string.editor_error_title_empty
            DraftIssue.TitleTooLong -> R.string.editor_error_title_long
            DraftIssue.EmptyBody -> R.string.editor_error_body_empty
            DraftIssue.BodyTooLong -> R.string.editor_error_body_long
            DraftIssue.NoTags -> R.string.editor_error_tags_empty
            DraftIssue.TooManyTags -> R.string.editor_error_tags_many
            DraftIssue.InvalidTag -> R.string.editor_error_tag_invalid
        },
    )
    return { Text(message) }
}

@Preview(showBackground = true)
@Composable
private fun ArticleEditorPreview() {
    KnowledgeTheme {
        ArticleEditorContent(
            state = DraftEditorState(
                localId = "local",
                title = "Compose で学ぶ状態管理",
                body = "# はじめに\n\n本文のプレビューです。",
                tagsText = "Android, Compose",
            ),
            loggedIn = true,
            onTitleChange = {}, onBodyChange = {}, onTagsChange = {},
            onPublish = { true }, onSaveNow = {}, onDiscard = {}, onBack = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DraftEmptyPreview() {
    KnowledgeTheme {
        ArticleEditorContent(
            state = DraftEditorState(localId = "local"),
            loggedIn = false,
            onTitleChange = {}, onBodyChange = {}, onTagsChange = {},
            onPublish = { false }, onSaveNow = {}, onDiscard = {}, onBack = {},
        )
    }
}
