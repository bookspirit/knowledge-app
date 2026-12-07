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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.data.SessionState
import io.github.bookspirit.knowledge.qiita.PagingUiState
import io.github.bookspirit.knowledge.qiita.QiitaItem
import io.github.bookspirit.knowledge.qiita.QiitaTagSummary
import io.github.bookspirit.knowledge.ui.common.ArticleList
import io.github.bookspirit.knowledge.ui.common.ErrorView
import io.github.bookspirit.knowledge.ui.common.KnowledgeTopBar
import io.github.bookspirit.knowledge.ui.common.LoadingView
import io.github.bookspirit.knowledge.ui.common.LocalOpenAccount
import io.github.bookspirit.knowledge.ui.common.LoginRequiredDialog
import io.github.bookspirit.knowledge.ui.common.PreviewData
import io.github.bookspirit.knowledge.ui.common.PullRefreshBox
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme

@Composable
fun TagScreen(navController: NavHostController, tagId: String, viewModel: TagViewModel = viewModel()) {
    val state by viewModel.controller.state.collectAsStateWithLifecycle()
    val articles by viewModel.controller.articlesState.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()
    val account = (session as? SessionState.LoggedIn)?.user?.id
    var showLogin by remember { mutableStateOf(false) }
    val openAccount = LocalOpenAccount.current
    LaunchedEffect(tagId) { viewModel.controller.load(tagId) }
    LaunchedEffect(account) { showLogin = false }
    TagContent(
        state = if (state.accountId == account) state else state.copy(accountId = account, following = null, checking = account != null, followPending = false, followError = ""),
        articles = articles,
        onBack = { navController.popBackStack() },
        onRefresh = viewModel.controller::refresh,
        onFollow = { if (account == null) showLogin = true else viewModel.controller.toggleFollow() },
        onRetryFollowing = viewModel.controller::checkFollowing,
        onLoadMore = viewModel.controller::loadMore,
        onRetryArticles = viewModel.controller::retryArticles,
        onArticleClick = { navController.navigate("detail?itemId=${Uri.encode(it.id)}") },
    )
    if (showLogin) {
        LoginRequiredDialog(
            message = stringResource(R.string.login_to_follow_tag),
            onDismiss = { showLogin = false },
            onLogin = {
                showLogin = false
                openAccount()
            },
        )
    }
}

@Composable
internal fun TagContent(
    state: TagUiState,
    articles: PagingUiState<QiitaItem>,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onFollow: () -> Unit,
    onRetryFollowing: () -> Unit,
    onLoadMore: () -> Unit,
    onRetryArticles: () -> Unit,
    onArticleClick: (QiitaItem) -> Unit,
) {
    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        KnowledgeTopBar(
            title = stringResource(R.string.tag_title, state.tag?.id ?: state.tagId),
            onBack = onBack,
            actions = {
                IconButton(onClick = onRefresh, enabled = !state.loading && !state.followPending && !articles.refreshing) {
                    Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.refresh))
                }
            },
        )
        when {
            state.tag == null && state.loading -> LoadingView(Modifier.weight(1f), stringResource(R.string.loading))
            state.tag == null -> ErrorView(state.error, onRefresh, Modifier.weight(1f))
            else -> {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TagIcon(state.tag)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = state.tag.id,
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.Center) {
                        Text(stringResource(R.string.items_count, state.tag.itemsCount), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.followers_count, state.tag.followersCount), style = MaterialTheme.typography.bodyMedium)
                        OutlinedButton(
                            onClick = onFollow,
                            enabled = !state.loading && !state.followPending &&
                                (state.accountId == null || (!state.checking && state.following != null)),
                        ) {
                            if (state.checking || state.followPending) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(stringResource(when {
                                state.checking -> R.string.tag_checking_follow
                                state.accountId != null && state.following == null -> R.string.tag_follow_unknown
                                state.following == true -> R.string.unfollow
                                else -> R.string.follow
                            }))
                        }
                    }
                    if (state.error.isNotBlank()) {
                        Text(state.error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    if (state.followError.isNotBlank()) {
                        Text(state.followError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = onRetryFollowing, enabled = !state.checking && !state.followPending) {
                            Text(stringResource(R.string.tag_retry_follow))
                        }
                    }
                    Text(stringResource(R.string.tag_articles_order), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                HorizontalDivider()
                PullRefreshBox(refreshing = articles.refreshing, onRefresh = onRefresh, modifier = Modifier.weight(1f)) {
                    ArticleList(
                        state = articles,
                        onLoadMore = onLoadMore,
                        onRetry = onRetryArticles,
                        onArticleClick = onArticleClick,
                        emptyTitle = stringResource(R.string.tag_no_articles),
                        emptyMessage = stringResource(R.string.tag_no_articles_message),
                    )
                }
            }
        }
    }
}

@Composable
internal fun TagIcon(tag: QiitaTagSummary, modifier: Modifier = Modifier) {
    Surface(modifier = modifier.size(44.dp), shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Box(contentAlignment = Alignment.Center) {
            Text("#", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            if (!tag.iconUrl.isNullOrBlank()) {
                AsyncImage(
                    model = tag.iconUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)),
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TagPreview() {
    KnowledgeTheme {
        TagContent(TagUiState(tagId = "Kotlin", tag = PreviewData.tags[1]), PagingUiState(items = PreviewData.articles, hasMore = false), {}, {}, {}, {}, {}, {}, {})
    }
}
