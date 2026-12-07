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

package io.github.bookspirit.knowledge.ui.user

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.qiita.PagingUiState
import io.github.bookspirit.knowledge.qiita.QiitaUser
import io.github.bookspirit.knowledge.ui.common.EmptyView
import io.github.bookspirit.knowledge.ui.common.ErrorView
import io.github.bookspirit.knowledge.ui.common.KnowledgeTopBar
import io.github.bookspirit.knowledge.ui.common.ListFooter
import io.github.bookspirit.knowledge.ui.common.LoadingView
import io.github.bookspirit.knowledge.ui.common.PreviewData
import io.github.bookspirit.knowledge.ui.common.PullRefreshBox
import io.github.bookspirit.knowledge.ui.common.UserAvatar
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme

@Composable
fun ConnectionsScreen(
    navController: NavHostController,
    userId: String,
    kind: ConnectionKind?,
    viewModel: ConnectionsViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(userId, kind) { viewModel.load(userId, kind) }
    ConnectionsContent(
        userId = userId,
        kind = kind,
        state = state,
        onBack = { navController.popBackStack() },
        onRefresh = viewModel::refresh,
        onRetry = viewModel::retry,
        onLoadMore = viewModel::loadMore,
        onUserClick = { navController.navigate("user?userId=${Uri.encode(it.id)}") },
    )
}

@Composable
internal fun ConnectionsContent(
    userId: String,
    kind: ConnectionKind?,
    state: PagingUiState<QiitaUser>,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onUserClick: (QiitaUser) -> Unit,
) {
    val label = stringResource(when (kind) {
        ConnectionKind.Followers -> R.string.stat_followers
        ConnectionKind.Followees -> R.string.stat_followees
        null -> R.string.connections_title
    })
    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        KnowledgeTopBar(
            title = stringResource(R.string.connections_user_title, userId, label),
            onBack = onBack,
            actions = {
                IconButton(onClick = onRefresh, enabled = !state.initialLoading && !state.refreshing) {
                    Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.refresh))
                }
            },
        )
        PullRefreshBox(
            refreshing = state.refreshing,
            onRefresh = onRefresh,
            modifier = Modifier.weight(1f),
        ) {
            when {
                state.initialLoading -> LoadingView(Modifier.fillMaxSize(), stringResource(R.string.loading))
                state.isInitialError -> ErrorView(state.error, onRetry, Modifier.fillMaxSize())
                state.items.isEmpty() -> EmptyView(
                    title = stringResource(if (kind == ConnectionKind.Followers) R.string.connections_no_followers else R.string.connections_no_followees),
                    message = stringResource(R.string.connections_empty_message),
                    modifier = Modifier.fillMaxSize(),
                )
                else -> {
                    val listState = rememberLazyListState()
                    val nearEnd by remember {
                        derivedStateOf {
                            val info = listState.layoutInfo
                            (info.visibleItemsInfo.lastOrNull()?.index ?: -1) >= info.totalItemsCount - 4
                        }
                    }
                    LaunchedEffect(nearEnd, state.loadingMore, state.refreshing, state.hasMore, state.error) {
                        if (nearEnd && !state.loadingMore && !state.refreshing && state.hasMore && state.error.isEmpty()) onLoadMore()
                    }
                    LazyColumn(state = listState, contentPadding = PaddingValues(bottom = 16.dp)) {
                        itemsIndexed(state.items, key = { index, user -> "${user.id}-$index" }) { _, user ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable(enabled = user.id.isNotBlank()) { onUserClick(user) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                UserAvatar(user, size = 44.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(user.name?.takeIf { it.isNotBlank() } ?: user.id, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("@${user.id}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (!user.description.isNullOrBlank()) {
                                        Text(user.description, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                        item("footer") { ListFooter(state, onRetry) }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ConnectionsPreview() {
    KnowledgeTheme {
        ConnectionsContent("qiita", ConnectionKind.Followers, PagingUiState(items = listOf(PreviewData.user), hasMore = false), {}, {}, {}, {}, {})
    }
}
