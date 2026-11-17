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
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.data.SessionState
import io.github.bookspirit.knowledge.ui.common.ArticleList
import io.github.bookspirit.knowledge.ui.common.KnowledgeTopBar

@Composable
fun MyArticlesScreen(
    navController: NavHostController,
    stocks: Boolean,
    viewModel: MyArticlesViewModel = viewModel(),
) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val kind = if (stocks) MyArticlesViewModel.KIND_STOCKS else MyArticlesViewModel.KIND_ARTICLES
    val loggedIn = session is SessionState.LoggedIn

    LaunchedEffect(loggedIn) {
        if (!loggedIn) navController.popBackStack()
    }
    LaunchedEffect(kind, loggedIn) {
        if (loggedIn) viewModel.load(kind)
    }
    LifecycleResumeEffect(kind, loggedIn) {
        if (loggedIn) viewModel.refreshOnReturn(kind)
        onPauseOrDispose { }
    }

    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        KnowledgeTopBar(
            title = stringResource(if (stocks) R.string.my_tab_stocks else R.string.my_tab_posts),
            onBack = { navController.popBackStack() },
            actions = {
                IconButton(onClick = viewModel::refresh) {
                    Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.refresh))
                }
            },
        )
        ArticleList(
            state = state,
            onLoadMore = viewModel::loadMore,
            onRetry = viewModel::retry,
            onArticleClick = { navController.navigate("detail?itemId=${Uri.encode(it.id)}") },
            modifier = Modifier.weight(1f),
            emptyTitle = stringResource(if (stocks) R.string.my_no_stocks else R.string.my_no_posts),
            emptyMessage = stringResource(R.string.empty_articles_message),
        )
    }
}
