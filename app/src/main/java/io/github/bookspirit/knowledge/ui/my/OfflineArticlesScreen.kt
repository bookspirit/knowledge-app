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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import io.github.bookspirit.knowledge.KnowledgeApplication
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.data.OfflineArticleEntry
import io.github.bookspirit.knowledge.data.OfflineArticleStore
import io.github.bookspirit.knowledge.ui.common.EmptyView
import io.github.bookspirit.knowledge.ui.common.KnowledgeTopBar
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class OfflineArticlesViewModel(application: android.app.Application) : AndroidViewModel(application) {
    private val store = (application as KnowledgeApplication).container.offlineArticles
    val entries: StateFlow<List<OfflineArticleEntry>> = store.entries
    fun refresh() { viewModelScope.launch { store.refreshIndex() } }
    fun remove(id: String) { viewModelScope.launch { store.remove(id) } }
    fun clear() { viewModelScope.launch { store.clear() } }
}

@Composable
fun OfflineArticlesScreen(
    navController: NavHostController,
    viewModel: OfflineArticlesViewModel = viewModel(),
) {
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    OfflineArticlesContent(
        entries = entries,
        onBack = { navController.popBackStack() },
        onRefresh = viewModel::refresh,
        onRemove = viewModel::remove,
        onClear = viewModel::clear,
        onArticleClick = { navController.navigate("detail?itemId=${Uri.encode(it.id)}") },
    )
}

@Composable
internal fun OfflineArticlesContent(
    entries: List<OfflineArticleEntry>,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onRemove: (String) -> Unit,
    onClear: () -> Unit,
    onArticleClick: (OfflineArticleEntry) -> Unit,
) {
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    val totalBytes = entries.sumOf { it.sizeBytes }
    Scaffold(
        modifier = Modifier.navigationBarsPadding(),
        topBar = {
            KnowledgeTopBar(
                title = stringResource(R.string.offline_articles),
                onBack = onBack,
                actions = {
                    if (entries.isNotEmpty()) {
                        TextButton(onClick = onRefresh) { Text(formatBytes(totalBytes)) }
                        IconButton(onClick = { confirmClear = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.offline_clear))
                        }
                    }
                },
            )
        },
    ) { padding ->
        if (entries.isEmpty()) {
            EmptyView(
                title = stringResource(R.string.offline_empty),
                message = stringResource(R.string.offline_empty_message),
                icon = Icons.AutoMirrored.Filled.List,
                modifier = Modifier.fillMaxSize().padding(padding),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).testTag("offline_articles_list"),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                items(entries, key = { it.id }) { entry ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(
                            Modifier.weight(1f).clickable { onArticleClick(entry) }
                                .padding(start = 16.dp, top = 10.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(entry.title.ifBlank { stringResource(R.string.history_untitled) }, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(
                                listOf(
                                    entry.authorName.ifBlank { entry.authorId }.takeIf(String::isNotBlank),
                                    stringResource(R.string.offline_saved_at, savedAt(entry.savedAt)),
                                    formatBytes(entry.sizeBytes),
                                    stringResource(R.string.offline_image_count, entry.imageCount).takeIf { entry.imageCount > 0 },
                                ).filterNotNull().joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = { onRemove(entry.id) }, modifier = Modifier.size(48.dp).testTag("remove_offline_${entry.id}")) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = stringResource(R.string.offline_remove_article, entry.title.ifBlank { entry.id }),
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
            title = { Text(stringResource(R.string.offline_clear)) },
            text = { Text(stringResource(R.string.offline_clear_confirm)) },
            confirmButton = {
                TextButton(onClick = { confirmClear = false; onClear() }, modifier = Modifier.testTag("confirm_clear_offline")) {
                    Text(stringResource(R.string.offline_clear_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun formatBytes(bytes: Long): String = if (bytes < 1024 * 1024) {
    stringResource(R.string.offline_size_kib, (bytes / 1024.0).toInt().coerceAtLeast(1))
} else {
    stringResource(R.string.offline_size_mib, String.format(Locale.getDefault(), "%.1f", bytes / (1024.0 * 1024.0)))
}

private fun savedAt(epochMillis: Long): String = runCatching {
    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.getDefault())
        .format(Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()))
}.getOrDefault("")

@Preview(showBackground = true)
@Composable
private fun OfflineArticlesPreview() {
    KnowledgeTheme {
        OfflineArticlesContent(
            listOf(OfflineArticleEntry("a1", "Kotlin Offline", "author", "Author", "", System.currentTimeMillis(), 12000)),
            {}, {}, {}, {}, {},
        )
    }
}
