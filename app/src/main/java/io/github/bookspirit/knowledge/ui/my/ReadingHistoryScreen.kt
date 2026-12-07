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

package io.github.bookspirit.knowledge.ui.my

import android.net.Uri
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
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import io.github.bookspirit.knowledge.KnowledgeApplication
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.data.ReadingHistoryEntry
import io.github.bookspirit.knowledge.ui.common.EmptyView
import io.github.bookspirit.knowledge.ui.common.KnowledgeTopBar
import io.github.bookspirit.knowledge.ui.common.RelativeTimeText
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun ReadingHistoryScreen(navController: NavHostController) {
    val store = (androidx.compose.ui.platform.LocalContext.current.applicationContext as KnowledgeApplication)
        .container.readingHistory
    val entries by store.entries.collectAsStateWithLifecycle()
    ReadingHistoryContent(
        entries = entries,
        onBack = { navController.popBackStack() },
        onClear = store::clear,
        onRemove = store::remove,
        onArticleClick = { navController.navigate("detail?itemId=${Uri.encode(it.id)}") },
    )
}

@Composable
internal fun ReadingHistoryContent(
    entries: List<ReadingHistoryEntry>,
    onBack: () -> Unit,
    onClear: () -> Unit,
    onRemove: (String) -> Unit,
    onArticleClick: (ReadingHistoryEntry) -> Unit,
) {
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        modifier = Modifier.navigationBarsPadding(),
        topBar = {
            KnowledgeTopBar(
                title = stringResource(R.string.reading_history),
                onBack = onBack,
                actions = {
                    IconButton(onClick = { confirmClear = true }, enabled = entries.isNotEmpty()) {
                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.history_clear))
                    }
                },
            )
        },
    ) { padding ->
        if (entries.isEmpty()) {
            EmptyView(
                title = stringResource(R.string.history_empty),
                message = stringResource(R.string.history_empty_message),
                icon = Icons.AutoMirrored.Filled.List,
                modifier = Modifier.fillMaxSize().padding(padding).testTag("reading_history_empty"),
            )
        } else {
            LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding).testTag("reading_history_list"),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                items(entries, key = { it.id }) { entry ->
                    Row(
                        modifier = Modifier.fillMaxWidth().testTag("history_row_${entry.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).clickable { onArticleClick(entry) }.padding(start = 16.dp, top = 10.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                entry.title.ifBlank { stringResource(R.string.history_untitled) },
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = entry.authorName.ifBlank { entry.authorId },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (entry.authorId.isNotBlank() && entry.authorName.isNotBlank()) {
                                    Text(" · @${entry.authorId}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(Modifier.width(8.dp))
                                RelativeTimeText(iso = viewedAtIso(entry.viewedAt), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        IconButton(onClick = { onRemove(entry.id) }, modifier = Modifier.size(48.dp).testTag("remove_history_${entry.id}")) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = stringResource(R.string.history_remove_article, entry.title.ifBlank { entry.id }),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.history_clear)) },
            text = { Text(stringResource(R.string.history_clear_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    onClear()
                }, modifier = Modifier.testTag("confirm_clear_history")) {
                    Text(stringResource(R.string.history_clear_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

private fun viewedAtIso(epochMillis: Long): String? = runCatching {
    DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(
        Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()),
    )
}.getOrNull()

@Preview(showBackground = true)
@Composable
private fun ReadingHistoryPreview() {
    KnowledgeTheme {
        ReadingHistoryContent(
            entries = listOf(
                ReadingHistoryEntry("a1", "Compose 文章サンプル", authorId = "qiita", viewedAt = System.currentTimeMillis()),
                ReadingHistoryEntry("a2", "Reading history entry", authorName = "Reader", viewedAt = System.currentTimeMillis()),
            ),
            onBack = {}, onClear = {}, onRemove = {}, onArticleClick = {},
        )
    }
}
