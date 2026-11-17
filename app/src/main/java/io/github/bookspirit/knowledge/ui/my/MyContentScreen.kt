package io.github.bookspirit.knowledge.ui.my

import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.data.SessionState
import io.github.bookspirit.knowledge.ui.common.ArticleList
import io.github.bookspirit.knowledge.ui.common.KnowledgeTopBar

@Composable
fun MyContentScreen(
    navController: NavHostController,
    initialTab: Int,
    viewModel: MyContentViewModel = viewModel(),
) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    val posts by viewModel.postsState.collectAsStateWithLifecycle()
    val stocks by viewModel.stocksState.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val loggedIn = session is SessionState.LoggedIn

    LaunchedEffect(loggedIn) {
        if (!loggedIn) navController.popBackStack()
    }
    LaunchedEffect(initialTab) { viewModel.selectTab(initialTab) }

    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        KnowledgeTopBar(
            title = stringResource(R.string.my_content_title),
            onBack = { navController.popBackStack() },
            actions = {
                IconButton(onClick = viewModel::refresh) {
                    Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.refresh))
                }
            },
        )
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { viewModel.selectTab(0) },
                text = { Text(stringResource(R.string.user_tab_posts)) },
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { viewModel.selectTab(1) },
                text = { Text(stringResource(R.string.user_tab_stocks)) },
            )
        }
        ArticleList(
            state = if (selectedTab == 1) stocks else posts,
            onLoadMore = viewModel::loadMore,
            onRetry = viewModel::retry,
            onArticleClick = { navController.navigate("detail?itemId=${Uri.encode(it.id)}") },
            modifier = Modifier.weight(1f),
            emptyTitle = stringResource(if (selectedTab == 1) R.string.my_no_stocks else R.string.my_no_posts),
            emptyMessage = stringResource(R.string.empty_articles_message),
        )
    }
}
