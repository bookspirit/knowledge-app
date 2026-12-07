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
import androidx.compose.material3.TextButton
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
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.data.SessionState
import io.github.bookspirit.knowledge.qiita.PagingUiState
import io.github.bookspirit.knowledge.qiita.QiitaTagSummary
import io.github.bookspirit.knowledge.ui.common.EmptyView
import io.github.bookspirit.knowledge.ui.common.ErrorView
import io.github.bookspirit.knowledge.ui.common.KnowledgeTopBar
import io.github.bookspirit.knowledge.ui.common.ListFooter
import io.github.bookspirit.knowledge.ui.common.LoadingView
import io.github.bookspirit.knowledge.ui.common.LocalOpenAccount
import io.github.bookspirit.knowledge.ui.common.PreviewData
import io.github.bookspirit.knowledge.ui.common.PullRefreshBox
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme

@Composable
fun FollowedTagsScreen(navController: NavHostController, viewModel: FollowedTagsViewModel = viewModel()) {
    val state by viewModel.controller.state.collectAsStateWithLifecycle()
    val owner by viewModel.controller.ownerId.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()
    val openAccount = LocalOpenAccount.current
    val userId = (session as? SessionState.LoggedIn)?.user?.id
    LifecycleResumeEffect(viewModel) {
        viewModel.controller.refresh()
        onPauseOrDispose { }
    }
    FollowedTagsContent(
        signedIn = userId != null,
        state = if (owner == userId) state else PagingUiState(initialLoading = true),
        onBack = { navController.popBackStack() },
        onLogin = { openAccount() },
        onRefresh = viewModel.controller::refresh,
        onRetry = viewModel.controller::retry,
        onLoadMore = viewModel.controller::loadMore,
        onTagClick = { navController.navigate("tag?tagId=${Uri.encode(it.id)}") },
    )
}

@Composable
internal fun FollowedTagsContent(
    signedIn: Boolean,
    state: PagingUiState<QiitaTagSummary>,
    onBack: () -> Unit,
    onLogin: () -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onTagClick: (QiitaTagSummary) -> Unit,
) {
    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        KnowledgeTopBar(
            title = stringResource(R.string.my_followed_tags),
            onBack = onBack,
            actions = {
                if (signedIn) {
                    IconButton(onClick = onRefresh, enabled = !state.initialLoading && !state.refreshing) {
                        Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.refresh))
                    }
                }
            },
        )
        if (!signedIn) {
            Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text(stringResource(R.string.login_to_follow_tag))
                TextButton(onClick = onLogin) { Text(stringResource(R.string.login_required_action)) }
            }
        } else {
            PullRefreshBox(refreshing = state.refreshing, onRefresh = onRefresh, modifier = Modifier.weight(1f)) {
                when {
                    state.initialLoading -> LoadingView(Modifier.fillMaxSize(), stringResource(R.string.loading))
                    state.isInitialError -> ErrorView(state.error, onRetry, Modifier.fillMaxSize())
                    state.items.isEmpty() -> EmptyView(stringResource(R.string.tags_empty), stringResource(R.string.tags_empty_message), Modifier.fillMaxSize())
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
                            itemsIndexed(state.items, key = { index, tag -> "${tag.id}-$index" }) { _, tag ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable(enabled = tag.id.isNotBlank()) { onTagClick(tag) }.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    TagIcon(tag)
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(tag.id, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text(stringResource(R.string.tag_stats, tag.itemsCount, tag.followersCount), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                HorizontalDivider()
                            }
                            item("footer") { ListFooter(state, onRetry) }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun FollowedTagsPreview() {
    KnowledgeTheme { FollowedTagsContent(true, PagingUiState(items = PreviewData.tags, hasMore = false), {}, {}, {}, {}, {}, {}) }
}
