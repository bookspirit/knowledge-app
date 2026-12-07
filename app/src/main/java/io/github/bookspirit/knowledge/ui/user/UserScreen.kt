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

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.data.SessionState
import io.github.bookspirit.knowledge.qiita.PagingUiState
import io.github.bookspirit.knowledge.qiita.QiitaItem
import io.github.bookspirit.knowledge.qiita.QiitaUser
import io.github.bookspirit.knowledge.ui.common.ArticleList
import io.github.bookspirit.knowledge.ui.common.ErrorView
import io.github.bookspirit.knowledge.ui.common.KnowledgeTopBar
import io.github.bookspirit.knowledge.ui.common.LoadingView
import io.github.bookspirit.knowledge.ui.common.LoginRequiredDialog
import io.github.bookspirit.knowledge.ui.common.PreviewData
import io.github.bookspirit.knowledge.ui.common.UserAvatar
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme

@Composable
fun UserScreen(
    navController: NavHostController,
    userId: String,
    viewModel: UserViewModel = viewModel(),
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val posts by viewModel.postsState.collectAsStateWithLifecycle()
    val stocks by viewModel.stocksState.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val session by (LocalContext.current.applicationContext as io.github.bookspirit.knowledge.KnowledgeApplication)
        .container.session.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var showLogin by remember { mutableStateOf(false) }
    val context = LocalContext.current

    LaunchedEffect(userId) { viewModel.load(userId) }
    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbar.showSnackbar(it) }
    }

    val isLoggedIn = session is SessionState.LoggedIn
    val viewerId = (session as? SessionState.LoggedIn)?.user?.id
    val openAccount = io.github.bookspirit.knowledge.ui.common.LocalOpenAccount.current
    val redirectToAccount = shouldOpenAccountPage(viewerId, userId)
    LaunchedEffect(redirectToAccount) {
        if (redirectToAccount) {
            navController.popBackStack()
            openAccount()
        }
    }
    if (redirectToAccount) {
        LoadingView(Modifier.fillMaxSize())
        return
    }
    val openUrl: (String) -> Unit = { url ->
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            KnowledgeTopBar(
                title = profile.user?.name?.takeIf { it.isNotBlank() }
                    ?: profile.user?.id
                    ?: userId,
                onBack = { navController.navigateUp() },
                actions = {
                    TextButton(onClick = viewModel::refresh) {
                        Text(stringResource(R.string.refresh))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        UserContent(
            profile = profile,
            posts = posts,
            stocks = stocks,
            selectedTab = selectedTab,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            onTabSelected = viewModel::selectTab,
            onFollow = {
                if (isLoggedIn) viewModel.toggleFollow() else showLogin = true
            },
            onRetry = viewModel::refresh,
            onLoadMorePosts = viewModel::loadMorePosts,
            onRetryPosts = viewModel::retryPosts,
            onLoadMoreStocks = viewModel::loadMoreStocks,
            onRetryStocks = viewModel::retryStocks,
            onArticleClick = { item ->
                navController.navigate("detail?itemId=${Uri.encode(item.id)}")
            },
            onOpenUrl = openUrl,
            onFollowersClick = { navController.navigate("connections?userId=${Uri.encode(userId)}&kind=followers") },
            onFolloweesClick = { navController.navigate("connections?userId=${Uri.encode(userId)}&kind=followees") },
        )
    }

    if (showLogin) {
        LoginRequiredDialog(
            message = stringResource(R.string.login_to_follow),
            onDismiss = { showLogin = false },
            onLogin = {
                showLogin = false
                openAccount()
            },
        )
    }
}

@Composable
fun UserContent(
    profile: UserProfileState,
    posts: PagingUiState<QiitaItem>,
    stocks: PagingUiState<QiitaItem>,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onFollow: () -> Unit,
    onRetry: () -> Unit,
    onLoadMorePosts: () -> Unit,
    onRetryPosts: () -> Unit,
    onLoadMoreStocks: () -> Unit,
    onRetryStocks: () -> Unit,
    onArticleClick: (QiitaItem) -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
    onFollowersClick: () -> Unit = {},
    onFolloweesClick: () -> Unit = {},
) {
    when {
        profile.user == null && profile.loading -> {
            LoadingView(
                modifier = modifier,
                label = stringResource(R.string.loading),
            )
        }
        profile.user == null -> {
            val message = if (profile.error.isBlank()) {
                stringResource(R.string.error_generic)
            } else {
                profile.error
            }
            ErrorView(
                message = message,
                onRetry = onRetry,
                modifier = modifier,
            )
        }
        else -> {
            Column(modifier = modifier) {
                ProfileHeader(
                    user = profile.user,
                    following = profile.following,
                    followPending = profile.followPending,
                    isSelf = profile.isSelf,
                    onFollow = onFollow,
                    onOpenUrl = onOpenUrl,
                    onFollowersClick = onFollowersClick,
                    onFolloweesClick = onFolloweesClick,
                )
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { onTabSelected(0) },
                        text = { Text(stringResource(R.string.user_tab_posts)) },
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { onTabSelected(1) },
                        text = { Text(stringResource(R.string.user_tab_stocks)) },
                    )
                }
                if (selectedTab == 0) {
                    ArticleList(
                        state = posts,
                        onLoadMore = onLoadMorePosts,
                        onRetry = onRetryPosts,
                        onArticleClick = onArticleClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        emptyTitle = stringResource(R.string.user_no_items),
                        emptyMessage = stringResource(R.string.empty_articles_message),
                    )
                } else {
                    ArticleList(
                        state = stocks,
                        onLoadMore = onLoadMoreStocks,
                        onRetry = onRetryStocks,
                        onArticleClick = onArticleClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        emptyTitle = stringResource(R.string.user_no_stocks),
                        emptyMessage = stringResource(R.string.empty_articles_message),
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileHeader(
    user: QiitaUser,
    following: Boolean,
    followPending: Boolean,
    isSelf: Boolean,
    onFollow: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onFollowersClick: () -> Unit,
    onFolloweesClick: () -> Unit,
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            UserAvatar(user = user, size = 68.dp)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = user.name?.takeIf { it.isNotBlank() } ?: user.id,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "@${user.id}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!isSelf) {
                if (following) {
                    OutlinedButton(onClick = onFollow, enabled = !followPending) {
                        if (followPending) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text(stringResource(R.string.following))
                        }
                    }
                } else {
                    Button(onClick = onFollow, enabled = !followPending) {
                        if (followPending) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text(stringResource(R.string.follow))
                        }
                    }
                }
            }
        }

        if (!user.description.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = user.description,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Row(
            modifier = Modifier.padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Stat(value = user.itemsCount, label = stringResource(R.string.stat_posts))
            Stat(value = user.followersCount, label = stringResource(R.string.stat_followers), onClick = onFollowersClick)
            Stat(value = user.followeesCount, label = stringResource(R.string.stat_followees), onClick = onFolloweesClick)
        }

        val website = user.websiteUrl
        if (!website.isNullOrBlank()) {
            Text(
                text = website,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .clickable { onOpenUrl(website) },
            )
        }

        if (!user.location.isNullOrBlank() || !user.organization.isNullOrBlank()) {
            Text(
                text = listOfNotNull(user.organization, user.location).joinToString(" · "),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun Stat(value: Int, label: String, onClick: (() -> Unit)? = null) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick).padding(8.dp) else Modifier.padding(8.dp),
    ) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun UserContentPreview() {
    KnowledgeTheme {
        UserContent(
            profile = UserProfileState(user = PreviewData.user, loading = false),
            posts = PagingUiState(items = PreviewData.articles, hasMore = false),
            stocks = PagingUiState(items = PreviewData.articles.take(1), hasMore = false),
            selectedTab = 0,
            onTabSelected = {},
            onFollow = {},
            onRetry = {},
            onLoadMorePosts = {},
            onRetryPosts = {},
            onLoadMoreStocks = {},
            onRetryStocks = {},
            onArticleClick = {},
            onOpenUrl = {},
        )
    }
}
