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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.data.ArticleDraft
import io.github.bookspirit.knowledge.ui.common.EmptyView
import io.github.bookspirit.knowledge.ui.common.KnowledgeTopBar
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DraftsScreen(navController: NavHostController, viewModel: CreateViewModel = viewModel()) {
    val drafts by viewModel.drafts.collectAsStateWithLifecycle()
    DraftsContent(
        drafts = drafts,
        onBack = { navController.popBackStack() },
        onCreate = { navController.navigate("editor?draftId=") },
        onOpen = { navController.navigate("editor?draftId=${android.net.Uri.encode(it.localId)}") },
        onDelete = { id -> viewModel.deleteDraft(id) },
    )
}

@Composable
internal fun DraftsContent(
    drafts: List<ArticleDraft>,
    onBack: () -> Unit,
    onCreate: () -> Unit,
    onOpen: (ArticleDraft) -> Unit,
    onDelete: (String) -> Unit,
) {
    var pendingDelete by rememberSaveable { mutableStateOf("") }
    Scaffold(
        modifier = Modifier.navigationBarsPadding(),
        topBar = {
            KnowledgeTopBar(
                title = stringResource(R.string.drafts_title),
                onBack = onBack,
                actions = {
                    IconButton(onClick = onCreate, modifier = Modifier.testTag("new_draft")) {
                        Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.drafts_new))
                    }
                },
            )
        },
    ) { padding ->
        if (drafts.isEmpty()) {
            EmptyView(
                title = stringResource(R.string.drafts_empty),
                message = stringResource(R.string.drafts_empty_message),
                icon = Icons.AutoMirrored.Filled.List,
                modifier = Modifier.fillMaxSize().padding(padding),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).testTag("drafts_list"),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                items(drafts, key = { it.localId }) { draft ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(
                            Modifier.weight(1f).clickable { onOpen(draft) }
                                .padding(start = 16.dp, top = 10.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                draft.title.ifBlank { stringResource(R.string.drafts_untitled) },
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                listOf(
                                    savedAt(draft.updatedAt),
                                    draft.tags.joinToString(", ").takeIf { it.isNotBlank() },
                                    stringResource(R.string.editor_visibility_private).takeIf { draft.private },
                                ).filterNotNull().joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = { pendingDelete = draft.localId },
                            modifier = Modifier.size(44.dp).testTag("delete_draft_${draft.localId}"),
                        ) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = stringResource(R.string.drafts_delete),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
    if (pendingDelete.isNotBlank()) {
        val id = pendingDelete
        AlertDialog(
            onDismissRequest = { pendingDelete = "" },
            title = { Text(stringResource(R.string.drafts_delete)) },
            text = { Text(stringResource(R.string.drafts_delete_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    pendingDelete = ""
                    onDelete(id)
                }, modifier = Modifier.testTag("confirm_delete_draft")) {
                    Text(stringResource(R.string.drafts_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = "" }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

private fun savedAt(epochMillis: Long): String = runCatching {
    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.getDefault())
        .format(Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()))
}.getOrDefault("")

@Preview(showBackground = true)
@Composable
private fun DraftsPreview() {
    KnowledgeTheme {
        DraftsContent(
            drafts = listOf(
                ArticleDraft("a", "Compose 状態管理", "# はじめに", listOf("Android", "Compose"), 1_700_000_000_000),
                ArticleDraft("b", "", "", emptyList(), 1_700_000_000_000),
            ),
            onBack = {}, onCreate = {}, onOpen = {}, onDelete = {},
        )
    }
}
