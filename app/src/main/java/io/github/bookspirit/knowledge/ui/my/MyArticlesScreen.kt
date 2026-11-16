package io.github.bookspirit.knowledge.ui.my

import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.data.SessionState
import io.github.bookspirit.knowledge.qiita.PagingUiState
import io.github.bookspirit.knowledge.qiita.QiitaItem
import io.github.bookspirit.knowledge.ui.common.ArticleList
import io.github.bookspirit.knowledge.ui.common.KnowledgeTopBar
import io.github.bookspirit.knowledge.ui.common.PreviewData
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme

@Composable
fun MyArticlesScreen(
    navController: NavHostController,
    initialTab: Int,
    viewModel: MyViewModel,
) {
    val session by viewModel.sessionState.collectAsStateWithLifecycle()
    val posts by viewModel.myPostsState.collectAsStateWithLifecycle()
    val stocks by viewModel.myStocksState.collectAsStateWithLifecycle()
    val isStocks = initialTab == 1

    LaunchedEffect(session, initialTab) {
        if (session is SessionState.LoggedOut) {
            navController.popBackStack()
        } else {
            viewModel.selectTab(if (isStocks) 1 else 0)
        }
    }

    MyArticlesContent(
        isStocks = isStocks,
        state = if (isStocks) stocks else posts,
        onBack = { navController.popBackStack() },
        onRefresh = viewModel::refresh,
        onLoadMore = if (isStocks) viewModel::loadMoreStocks else viewModel::loadMorePosts,
        onRetry = if (isStocks) viewModel::retryStocks else viewModel::retryPosts,
        onArticleClick = { navController.navigate("detail?itemId=${Uri.encode(it.id)}") },
    )
}

@Composable
private fun MyArticlesContent(
    isStocks: Boolean,
    state: PagingUiState<QiitaItem>,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onArticleClick: (QiitaItem) -> Unit,
) {
    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        KnowledgeTopBar(
            title = stringResource(if (isStocks) R.string.my_tab_stocks else R.string.my_tab_posts),
            onBack = onBack,
            actions = {
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.refresh))
                }
            },
        )
        ArticleList(
            state = state,
            onLoadMore = onLoadMore,
            onRetry = onRetry,
            onArticleClick = onArticleClick,
            modifier = Modifier.weight(1f),
            emptyTitle = stringResource(if (isStocks) R.string.my_no_stocks else R.string.my_no_posts),
            emptyMessage = stringResource(R.string.empty_articles_message),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun MyArticlesPreview() {
    KnowledgeTheme {
        MyArticlesContent(false, PagingUiState(items = PreviewData.articles, hasMore = false), {}, {}, {}, {}, {})
    }
}
