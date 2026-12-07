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

package io.github.bookspirit.knowledge.ui.search

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.qiita.PagingUiState
import io.github.bookspirit.knowledge.qiita.QiitaItem
import io.github.bookspirit.knowledge.ui.common.ArticleList
import io.github.bookspirit.knowledge.ui.common.CompactSearchBar
import io.github.bookspirit.knowledge.ui.common.EmptyView
import io.github.bookspirit.knowledge.ui.common.PreviewData
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme

@Composable
fun SearchScreen(
    navController: NavHostController,
    initialQuery: String,
    viewModel: SearchViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val issues by viewModel.issues.collectAsStateWithLifecycle()

    SearchPage(
        initialQuery = initialQuery,
        state = state,
        query = query,
        issues = issues,
        onSubmit = viewModel::start,
        onClearIssues = viewModel::clearIssues,
        onBack = { navController.navigateUp() },
        onLoadMore = viewModel::loadMore,
        onRetry = viewModel::retry,
        onArticleClick = { item ->
            navController.navigate("detail?itemId=${android.net.Uri.encode(item.id)}")
        },
    )
}

/** Save user drafts separately from the query which actually produced the results. */

@Composable
internal fun SearchPage(
    initialQuery: String,
    state: PagingUiState<QiitaItem>,
    query: String,
    issues: List<SearchFilterIssue>,
    onSubmit: (String, SearchFilters) -> Boolean,
    onClearIssues: () -> Unit,
    onBack: () -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onArticleClick: (QiitaItem) -> Unit,
) {
    var text by rememberSaveable(initialQuery) { mutableStateOf(initialQuery) }
    var submittedText by rememberSaveable(initialQuery) { mutableStateOf(initialQuery) }
    var filters by rememberSaveable(initialQuery, stateSaver = SearchFiltersSaver) { mutableStateOf(SearchFilters()) }
    val focusManager = LocalFocusManager.current

    fun submit(nextFilters: SearchFilters) {
        if (onSubmit(text, nextFilters)) {
            filters = nextFilters
            submittedText = text
            focusManager.clearFocus()
        }
    }

    LaunchedEffect(Unit) {
        if (query.isBlank()) onSubmit(submittedText, filters)
    }
    SearchContent(
        text = text, query = query, state = state,
        onTextChange = { text = it; onClearIssues() },
        onSearch = { submit(filters) },
        onBack = onBack, onLoadMore = onLoadMore, onRetry = onRetry, onArticleClick = onArticleClick,
        filters = filters,
        issues = issues,
        onApplyFilters = { submit(it) },
        onClearFilters = { submit(SearchFilters()) },
    )
}

@Composable
fun SearchContent(
    text: String,
    state: PagingUiState<QiitaItem>,
    query: String,
    onTextChange: (String) -> Unit,
    onSearch: () -> Unit,
    onBack: () -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onArticleClick: (QiitaItem) -> Unit,
    filters: SearchFilters = SearchFilters(),
    issues: List<SearchFilterIssue> = emptyList(),
    onApplyFilters: (SearchFilters) -> Unit = {},
    onClearFilters: () -> Unit = {},
) {
    var showFilters by rememberSaveable { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(48.dp)
                    .padding(start = 4.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                    )
                }
                CompactSearchBar(
                    value = text,
                    onValueChange = onTextChange,
                    onSearch = onSearch,
                    onFocusChanged = {},
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 4.dp)
                        .testTag("search_query_input"),
                )
                TextButton(onClick = { showFilters = true }, modifier = Modifier.testTag("search_filters_entry")) {
                    Text(stringResource(R.string.search_filters))
                    if (filters.count > 0) Text(" (${filters.count})")
                }
            }
        }

        if (filters.count > 0) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.search_filters_active, filters.count), style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                TextButton(onClick = onClearFilters) { Text(stringResource(R.string.search_filters_clear)) }
            }
        }
        issues.map { it.error }.distinct().forEach { error ->
            Text(searchFilterErrorText(error), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        }
        if (query.isNotBlank()) {
            Text(
                text = stringResource(R.string.search_query_label, query),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }

        if (query.isBlank()) {
            EmptyView(
                title = stringResource(R.string.search_empty_query),
                message = stringResource(R.string.search_syntax_hint),
                icon = Icons.Filled.Search,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        } else {
            ArticleList(
                state = state,
                onLoadMore = onLoadMore,
                onRetry = onRetry,
                onArticleClick = onArticleClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                emptyTitle = stringResource(R.string.empty_search_title),
                emptyMessage = stringResource(R.string.empty_search_message),
            )
        }
    }
    if (showFilters) {
        SearchFilterDialog(
            baseQuery = text,
            initialFilters = filters,
            onApply = { next -> onApplyFilters(next); showFilters = false },
            onDismiss = { showFilters = false },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SearchContentPreview() {
    KnowledgeTheme {
        SearchContent(
            text = "Compose",
            state = PagingUiState(items = PreviewData.articles, hasMore = false),
            query = "Compose",
            onTextChange = {},
            onSearch = {},
            onBack = {},
            onLoadMore = {},
            onRetry = {},
            onArticleClick = {},
        )
    }
}
