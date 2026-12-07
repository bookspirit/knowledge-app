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

package io.github.bookspirit.knowledge.ui.common

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.qiita.PagingUiState
import io.github.bookspirit.knowledge.qiita.QiitaItem

@Composable
fun ArticleList(
    state: PagingUiState<QiitaItem>,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onArticleClick: (QiitaItem) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(bottom = 16.dp),
    emptyTitle: String = stringResource(R.string.empty_articles_title),
    emptyMessage: String = stringResource(R.string.empty_articles_message),
) {
    Column(modifier = modifier.fillMaxSize()) {
        when {
            state.initialLoading -> {
                LoadingView(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 48.dp),
                    label = stringResource(R.string.loading),
                )
            }
            state.isInitialError -> {
                ErrorView(
                    message = state.error,
                    onRetry = onRetry,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            state.items.isEmpty() -> {
                EmptyView(
                    title = emptyTitle,
                    message = emptyMessage,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            else -> {
                val listState = rememberLazyListState()
                val shouldLoadMore by remember {
                    derivedStateOf {
                        val info = listState.layoutInfo
                        val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
                        lastVisible >= info.totalItemsCount - 4
                    }
                }
                LaunchedEffect(shouldLoadMore, state.loadingMore, state.hasMore, state.error) {
                    if (shouldLoadMore && !state.loadingMore && state.hasMore && state.error.isEmpty()) {
                        onLoadMore()
                    }
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().testTag("article_list"),
                    contentPadding = contentPadding,
                ) {
                    itemsIndexed(
                        items = state.items,
                        key = { index, item -> item.id.ifBlank { "article-$index" } },
                    ) { _, item ->
                        ArticleRow(item = item, onClick = { onArticleClick(item) })
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        )
                    }
                    item(key = "footer") {
                        ListFooter(state = state, onRetry = onRetry)
                    }
                }
            }
        }
    }
}
