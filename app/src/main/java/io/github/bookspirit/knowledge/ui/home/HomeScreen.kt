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

package io.github.bookspirit.knowledge.ui.home

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import io.github.bookspirit.knowledge.KnowledgeApplication
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.data.SessionState
import io.github.bookspirit.knowledge.qiita.PagingUiState
import io.github.bookspirit.knowledge.qiita.QiitaItem
import io.github.bookspirit.knowledge.qiita.QiitaTagSummary
import io.github.bookspirit.knowledge.qiita.QiitaUser
import io.github.bookspirit.knowledge.ui.common.ArticleList
import io.github.bookspirit.knowledge.ui.common.CompactSearchBar
import io.github.bookspirit.knowledge.ui.common.LocalOpenAccount
import io.github.bookspirit.knowledge.ui.common.PreviewData
import io.github.bookspirit.knowledge.ui.common.PullRefreshBox
import io.github.bookspirit.knowledge.ui.common.SearchFocusPanel
import io.github.bookspirit.knowledge.ui.common.ScrollAwareHeader
import io.github.bookspirit.knowledge.ui.common.UserAvatar
import io.github.bookspirit.knowledge.ui.common.rememberScrollChrome
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme

@Composable
fun HomeScreen(
    navController: NavHostController,
    viewModel: HomeViewModel = viewModel(),
) {
    val feed by viewModel.feed.collectAsStateWithLifecycle()
    val mode by viewModel.mode.collectAsStateWithLifecycle()
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    val app = LocalContext.current.applicationContext as KnowledgeApplication
    val recentSearches by app.container.preferences.recentSearches.collectAsStateWithLifecycle()
    val session by app.container.session.state.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val openAccount = LocalOpenAccount.current

    var searchText by rememberSaveable { mutableStateOf("") }
    var searchFocused by remember { mutableStateOf(false) }

    fun dismissSearch() {
        searchFocused = false
        focusManager.clearFocus()
    }

    fun openSearch(raw: String) {
        val query = raw.trim()
        if (query.isEmpty()) return
        dismissSearch()
        navController.navigate("search?query=${Uri.encode(query)}")
    }

    BackHandler(enabled = searchFocused) { dismissSearch() }

    HomeContent(
        feed = feed,
        mode = mode,
        tags = tags,
        recentSearches = recentSearches,
        searchFocused = searchFocused,
        searchText = searchText,
        onSearchTextChange = { searchText = it },
        onSearchFocusChange = { searchFocused = it },
        onSearch = { openSearch(searchText) },
        onCancelSearch = { dismissSearch() },
        onModeChange = viewModel::setMode,
        onRefresh = viewModel::refresh,
        onLoadMore = viewModel::loadMore,
        onRetry = viewModel::retry,
        onTagClick = { tag ->
            dismissSearch()
            navController.navigate("tag?tagId=${Uri.encode(tag)}")
        },
        onRecentSearch = { query -> openSearch(query) },
        onClearHistory = { app.container.preferences.clearSearches() },
        onArticleClick = { item ->
            navController.navigate("detail?itemId=${Uri.encode(item.id)}")
        },
        user = (session as? SessionState.LoggedIn)?.user,
        onMyClick = {
            dismissSearch()
            openAccount()
        },
    )
}

@Composable
fun HomeContent(
    feed: PagingUiState<QiitaItem>,
    mode: FeedMode,
    tags: List<QiitaTagSummary>,
    recentSearches: List<String>,
    searchFocused: Boolean,
    searchText: String,
    onSearchTextChange: (String) -> Unit,
    onSearchFocusChange: (Boolean) -> Unit,
    onSearch: () -> Unit,
    onCancelSearch: () -> Unit,
    onModeChange: (FeedMode) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onTagClick: (String) -> Unit,
    onRecentSearch: (String) -> Unit,
    onClearHistory: () -> Unit,
    onArticleClick: (QiitaItem) -> Unit,
    user: QiitaUser? = null,
    onMyClick: () -> Unit = {},
) {
    val chrome = rememberScrollChrome(
        pinned = searchFocused || feed.initialLoading || feed.refreshing || feed.items.isEmpty(),
    )
    Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        ScrollAwareHeader(visible = chrome.visible, modifier = Modifier.testTag("home_header")) {
            HomeHeader(
                mode = mode,
                searchText = searchText,
                searchFocused = searchFocused,
                onSearchTextChange = onSearchTextChange,
                onSearchFocusChange = onSearchFocusChange,
                onSearch = onSearch,
                onCancelSearch = onCancelSearch,
                onModeChange = onModeChange,
                user = user,
                onMyClick = onMyClick,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .nestedScroll(chrome.connection),
        ) {
            PullRefreshBox(
                refreshing = feed.refreshing,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize(),
            ) {
                ArticleList(
                    state = feed,
                    onLoadMore = onLoadMore,
                    onRetry = onRetry,
                    onArticleClick = onArticleClick,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                )
            }

            if (searchFocused) {
                SearchFocusPanel(
                    recentSearches = recentSearches,
                    tags = tags,
                    onRecentSearch = onRecentSearch,
                    onTagClick = onTagClick,
                    onClearHistory = onClearHistory,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun HomeHeader(
    mode: FeedMode,
    searchText: String,
    searchFocused: Boolean,
    onSearchTextChange: (String) -> Unit,
    onSearchFocusChange: (Boolean) -> Unit,
    onSearch: () -> Unit,
    onCancelSearch: () -> Unit,
    onModeChange: (FeedMode) -> Unit,
    user: QiitaUser?,
    onMyClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val myDescription = stringResource(R.string.nav_my)
            IconButton(
                onClick = onMyClick,
                modifier = Modifier.testTag("my_entry").semantics(mergeDescendants = true) { contentDescription = myDescription },
            ) {
                UserAvatar(user = user, size = 32.dp)
            }
            CompactSearchBar(
                value = searchText,
                onValueChange = onSearchTextChange,
                onSearch = onSearch,
                onFocusChanged = onSearchFocusChange,
                modifier = Modifier.weight(1f),
            )
            if (searchFocused) {
                TextButton(
                    onClick = onCancelSearch,
                    modifier = Modifier.height(42.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) {
                    Text(stringResource(R.string.cancel))
                }
            } else {
                val modeLabel = stringResource(if (mode == FeedMode.Latest) R.string.feed_latest else R.string.feed_popular)
                val nextLabel = stringResource(if (mode == FeedMode.Latest) R.string.feed_popular else R.string.feed_latest)
                val switchDescription = stringResource(R.string.feed_toggle_description, modeLabel, nextLabel)
                TextButton(
                    onClick = { onModeChange(mode.toggled()) },
                    modifier = Modifier.height(48.dp).semantics { contentDescription = switchDescription },
                    contentPadding = PaddingValues(horizontal = 10.dp),
                ) { Text(modeLabel, maxLines = 1) }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeContentPreview() {
    KnowledgeTheme {
        HomeContent(
            feed = PagingUiState(items = PreviewData.articles, hasMore = false),
            mode = FeedMode.Latest,
            tags = PreviewData.tags,
            recentSearches = listOf("Compose", "Android"),
            searchFocused = false,
            searchText = "",
            onSearchTextChange = {},
            onSearchFocusChange = {},
            onSearch = {},
            onCancelSearch = {},
            onModeChange = {},
            onRefresh = {},
            onLoadMore = {},
            onRetry = {},
            onTagClick = {},
            onRecentSearch = {},
            onClearHistory = {},
            onArticleClick = {},
        )
    }
}

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun HomeSearchFocusedPreview() {
    KnowledgeTheme {
        HomeContent(
            feed = PagingUiState(items = PreviewData.articles, hasMore = false),
            mode = FeedMode.Latest,
            tags = PreviewData.tags,
            recentSearches = listOf("Compose", "Android", "tag:Kotlin"),
            searchFocused = true,
            searchText = "",
            onSearchTextChange = {},
            onSearchFocusChange = {},
            onSearch = {},
            onCancelSearch = {},
            onModeChange = {},
            onRefresh = {},
            onLoadMore = {},
            onRetry = {},
            onTagClick = {},
            onRecentSearch = {},
            onClearHistory = {},
            onArticleClick = {},
        )
    }
}
