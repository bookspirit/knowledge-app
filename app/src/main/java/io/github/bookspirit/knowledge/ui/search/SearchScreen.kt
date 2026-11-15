package io.github.bookspirit.knowledge.ui.search

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
    var text by rememberSaveable(initialQuery) { mutableStateOf(initialQuery) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        if (viewModel.query.value.isBlank()) {
            viewModel.start(initialQuery)
        }
    }

    SearchContent(
        text = text,
        state = state,
        query = query,
        onTextChange = { text = it },
        onSearch = { viewModel.start(text) },
        onBack = { navController.navigateUp() },
        onLoadMore = viewModel::loadMore,
        onRetry = viewModel::retry,
        onArticleClick = { item ->
            navController.navigate("detail?itemId=${android.net.Uri.encode(item.id)}")
        },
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
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(56.dp)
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
                        .padding(end = 4.dp),
                )
            }
        }

        if (query.isNotBlank() && state.items.isNotEmpty()) {
            Text(
                text = stringResource(R.string.search_query_label, query),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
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
