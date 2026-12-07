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

package io.github.bookspirit.knowledge.ui.detail

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import io.github.bookspirit.knowledge.KnowledgeApplication
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.data.SessionState
import io.github.bookspirit.knowledge.qiita.PagingUiState
import io.github.bookspirit.knowledge.qiita.QiitaComment
import io.github.bookspirit.knowledge.qiita.QiitaItem
import io.github.bookspirit.knowledge.ui.common.KnowledgeTopBar
import io.github.bookspirit.knowledge.ui.common.LoadingView
import io.github.bookspirit.knowledge.ui.common.LoginRequiredDialog
import io.github.bookspirit.knowledge.ui.common.ImmersiveNavigationBars
import io.github.bookspirit.knowledge.ui.common.LocalOpenAccount
import io.github.bookspirit.knowledge.ui.common.PreviewData
import io.github.bookspirit.knowledge.ui.common.RelativeTimeText
import io.github.bookspirit.knowledge.ui.common.TagChips
import io.github.bookspirit.knowledge.ui.common.UserAvatar
import io.github.bookspirit.knowledge.ui.common.ScrollAwareHeader
import io.github.bookspirit.knowledge.ui.common.rememberScrollChrome
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme
import kotlin.math.abs

@Composable
fun DetailScreen(
    navController: NavHostController,
    itemId: String,
    viewModel: DetailViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val comments by viewModel.commentsState.collectAsStateWithLifecycle()
    val commentManagement by viewModel.commentManager.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val app = context.applicationContext as KnowledgeApplication
    val session by app.container.session.state.collectAsStateWithLifecycle()
    val textScale by app.container.preferences.textScale.collectAsStateWithLifecycle()
    val detailListState = rememberLazyListState()
    val historyPositionRestored = remember(itemId) { mutableStateOf(false) }
    val savedReadingPosition = remember(itemId) {
        app.container.readingHistory.entries.value.firstOrNull { it.id == itemId }
    }

    val snackbar = remember { SnackbarHostState() }
    var commentText by rememberSaveable { mutableStateOf("") }
    var showFontDialog by remember { mutableStateOf(false) }
    var loginPrompt by remember { mutableStateOf<String?>(null) }
    var showArticleMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var hasResumedOnce by remember(itemId) { mutableStateOf(false) }

    LaunchedEffect(itemId) { viewModel.load(itemId) }
    LifecycleResumeEffect(itemId) {
        if (hasResumedOnce) viewModel.refreshAfterReturn() else hasResumedOnce = true
        onPauseOrDispose { }
    }
    val initialCommentsSettled = !comments.initialLoading &&
        !(comments.items.isEmpty() && comments.error.isBlank() && comments.hasMore)
    RestoreReadingPosition(
        entry = savedReadingPosition,
        contentReady = state.article?.id == itemId && initialCommentsSettled && !historyPositionRestored.value,
        listState = detailListState,
        onRestored = { historyPositionRestored.value = true },
    )
    LaunchedEffect(itemId, detailListState, historyPositionRestored.value) {
        if (!historyPositionRestored.value) return@LaunchedEffect
        snapshotFlow { detailListState.firstVisibleItemIndex to detailListState.firstVisibleItemScrollOffset }
            .distinctUntilChanged()
            .collectLatest { (index, offset) ->
                delay(450)
                app.container.readingHistory.updatePosition(itemId, index, offset)
            }
    }
    DisposableEffect(itemId, detailListState) {
        onDispose {
            if (historyPositionRestored.value) {
                app.container.readingHistory.updatePosition(
                    itemId,
                    detailListState.firstVisibleItemIndex,
                    detailListState.firstVisibleItemScrollOffset,
                )
            }
        }
    }
    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbar.showSnackbar(it) }
    }
    LaunchedEffect(Unit) {
        viewModel.commentPosted.collect { commentText = "" }
    }
    LaunchedEffect(Unit) {
        viewModel.articleDeleted.collect { navController.popBackStack() }
    }

    val isLoggedIn = session is SessionState.LoggedIn
    val openAccount = LocalOpenAccount.current
    val loginForLike = stringResource(R.string.login_to_like)
    val loginForStock = stringResource(R.string.login_to_stock)
    ImmersiveNavigationBars()

    val openUrl: (String) -> Unit = { url ->
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.onFailure {
            Toast.makeText(context, R.string.error_generic, Toast.LENGTH_SHORT).show()
        }
    }
    val openLink: (String) -> Unit = { url ->
        when (val target = resolveDetailLink(url)) {
            is DetailLinkTarget.Article -> navController.navigate(
                "detail?itemId=${Uri.encode(target.itemId)}",
            ) {
                launchSingleTop = true
            }
            is DetailLinkTarget.External -> openUrl(target.url)
        }
    }

    val article = state.article
    val viewerId = (session as? SessionState.LoggedIn)?.user?.id
    val canManageArticle = article != null && !viewerId.isNullOrBlank() && article.user?.id == viewerId
    val shareArticle: () -> Unit = {
        article?.let { item ->
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, item.title)
                putExtra(Intent.EXTRA_TEXT, "${item.title}\n${item.url.orEmpty()}")
            }
            runCatching {
                context.startActivity(
                    Intent.createChooser(send, context.getString(R.string.share_chooser)),
                )
            }.onFailure {
                Toast.makeText(context, R.string.error_generic, Toast.LENGTH_SHORT).show()
            }
        }
    }
    val openInBrowser: () -> Unit = {
        article?.url?.takeIf { it.isNotBlank() }?.let(openUrl)
    }
    val chrome = rememberScrollChrome(
        pinned = article == null || showFontDialog || commentManagement.editing != null || commentManagement.deleting != null,
    )

    Scaffold(
        modifier = Modifier.statusBarsPadding().navigationBarsPadding(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ScrollAwareHeader(visible = chrome.visible, modifier = Modifier.testTag("detail_toolbar")) {
                KnowledgeTopBar(
                    includeStatusBarPadding = false,
                    onBack = { navController.navigateUp() },
                    actions = {
                        IconButton(onClick = { showFontDialog = true }, modifier = Modifier.size(44.dp)) {
                            Text(
                                text = "Aa",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        IconButton(onClick = shareArticle, enabled = article != null, modifier = Modifier.size(44.dp)) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = stringResource(R.string.share),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(onClick = openInBrowser, enabled = article?.url != null, modifier = Modifier.size(44.dp)) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = stringResource(R.string.open_in_browser),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        OfflineSaveButton(article, state, viewModel::toggleOffline)
                        if (canManageArticle && article != null) {
                            Box {
                                IconButton(
                                    onClick = { showArticleMenu = true },
                                    modifier = Modifier.size(44.dp).testTag("article_menu_action"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MoreVert,
                                        contentDescription = stringResource(R.string.article_menu),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                DropdownMenu(
                                    expanded = showArticleMenu,
                                    onDismissRequest = { showArticleMenu = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.article_edit)) },
                                        onClick = {
                                            showArticleMenu = false
                                            navController.navigate("editor?itemId=${Uri.encode(article.id)}")
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                stringResource(R.string.article_delete),
                                                color = MaterialTheme.colorScheme.error,
                                            )
                                        },
                                        onClick = {
                                            showArticleMenu = false
                                            showDeleteConfirm = true
                                        },
                                    )
                                }
                            }
                        }
                    },
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        ArticleDetailContent(
            state = state,
            comments = comments,
            textScale = textScale,
            commentText = commentText,
            commentSending = state.commentSending,
            onCommentTextChange = { commentText = it },
            onSendComment = { viewModel.postComment(commentText) },
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .nestedScroll(chrome.connection),
            onRetry = viewModel::retry,
            onAuthorClick = { authorId -> navController.navigate("user?userId=${Uri.encode(authorId)}") },
            onTagClick = { tag -> navController.navigate("tag?tagId=${Uri.encode(tag)}") },
            onLike = {
                if (isLoggedIn) viewModel.toggleLike() else loginPrompt = loginForLike
            },
            onStock = {
                if (isLoggedIn) viewModel.toggleStock() else loginPrompt = loginForStock
            },
            onLoadMoreComments = viewModel::loadMoreComments,
            onRetryComments = viewModel::retryComments,
            onOpenLink = openLink,
            currentUserId = (session as? SessionState.LoggedIn)?.user?.id,
            onEditComment = viewModel.commentManager::edit,
            onDeleteComment = viewModel.commentManager::requestDelete,
            commentActionPending = commentManagement.busy,
            onLoginToComment = { openAccount() },
            listState = detailListState,
            onBackToTop = chrome.show,
        )
    }

    CommentManagementDialog(
        state = commentManagement,
        onBodyChange = viewModel.commentManager::setBody,
        onSave = viewModel.commentManager::save,
        onDelete = viewModel.commentManager::confirmDelete,
        onDismiss = viewModel.commentManager::dismiss,
    )

    if (showFontDialog) {
        FontSizeDialog(
            current = textScale,
            onSelect = {
                app.container.preferences.setTextScale(it)
                showFontDialog = false
            },
            onDismiss = { showFontDialog = false },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { if (!state.deleting) showDeleteConfirm = false },
            title = { Text(stringResource(R.string.article_delete_confirm_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.article_delete_confirm_message))
                    if (state.deleteError.isNotBlank()) {
                        Text(
                            state.deleteError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.deleteArticle() },
                    enabled = !state.deleting,
                    modifier = Modifier.testTag("confirm_delete_article"),
                ) {
                    if (state.deleting) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text(stringResource(R.string.article_delete), color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirm = false },
                    enabled = !state.deleting,
                ) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    loginPrompt?.let { message ->
        LoginRequiredDialog(
            message = message,
            onDismiss = { loginPrompt = null },
            onLogin = {
                loginPrompt = null
                openAccount()
            },
        )
    }
}

@Composable
internal fun OfflineSaveButton(article: QiitaItem?, state: DetailUiState, onClick: () -> Unit) {
    val saveActionLabel = stringResource(if (state.offlineSaved) R.string.offline_saved_action else R.string.offline_save_action)
    IconButton(
        onClick = onClick,
        enabled = article != null && !article.private && !article.body.isNullOrBlank() && !state.offlinePending,
        modifier = Modifier.size(44.dp).testTag("offline_save_button"),
    ) {
        if (state.offlinePending) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
        } else {
            if (state.offlineSaved) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = saveActionLabel,
                    modifier = Modifier.size(20.dp),
                )
            } else {
                Icon(
                    imageVector = ImageVector.vectorResource(R.drawable.ic_download),
                    contentDescription = saveActionLabel,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
fun ArticleDetailContent(
    state: DetailUiState,
    comments: PagingUiState<QiitaComment>,
    textScale: Float,
    onRetry: () -> Unit,
    onAuthorClick: (String) -> Unit,
    onTagClick: (String) -> Unit,
    onLike: () -> Unit,
    onStock: () -> Unit,
    onLoadMoreComments: () -> Unit,
    onRetryComments: () -> Unit,
    onOpenLink: (String) -> Unit,
    modifier: Modifier = Modifier,
    currentUserId: String? = null,
    onEditComment: (QiitaComment) -> Unit = {},
    onDeleteComment: (QiitaComment) -> Unit = {},
    commentActionPending: Boolean = false,
    onLoginToComment: () -> Unit = {},
    commentText: String = "",
    commentSending: Boolean = false,
    onCommentTextChange: (String) -> Unit = {},
    onSendComment: () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    onBackToTop: () -> Unit = {},
) {
    val article = state.article
    val scope = rememberCoroutineScope()
    val progress by remember(listState) {
        derivedStateOf {
            val layout = listState.layoutInfo
            val body = layout.visibleItemsInfo.firstOrNull { it.key == "body" }
            articleReadingProgress(
                atStart = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0,
                inComments = listState.firstVisibleItemIndex >= 2,
                bodyOffset = body?.offset,
                bodyHeight = body?.size,
                viewportEnd = layout.viewportEndOffset,
            )
        }
    }
    val showBackToTop by remember(listState) {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 ||
                listState.firstVisibleItemScrollOffset > listState.layoutInfo.viewportSize.height / 2
        }
    }
    when {
        article == null && state.loading -> {
            LoadingView(
                modifier = modifier,
                label = stringResource(R.string.loading),
            )
        }
        article == null -> {
            val message = if (state.error.isBlank()) {
                stringResource(R.string.error_generic)
            } else {
                state.error
            }
            io.github.bookspirit.knowledge.ui.common.ErrorView(
                message = message,
                onRetry = onRetry,
                modifier = modifier,
            )
        }
        else -> {
            Box(modifier = modifier) {
                Column(Modifier.fillMaxSize()) {
                    if (state.offlineCopy) {
                        Surface(color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth().testTag("offline_copy_banner")) {
                            Text(
                                stringResource(R.string.offline_copy_banner),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                    if (state.refreshing) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(2.dp).testTag("article_reading_progress"),
                    )
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .imePadding()
                            .testTag("article_detail_list"),
                        contentPadding = PaddingValues(bottom = 16.dp),
                    ) {
                        item(key = "header") {
                            ArticleHeader(
                                article = article,
                                state = state,
                                onAuthorClick = onAuthorClick,
                                onTagClick = onTagClick,
                                onLike = onLike,
                                onStock = onStock,
                            )
                        }
                        item(key = "body") {
                            val body = article.body.orEmpty()
                            if (body.isBlank()) {
                                Text(
                                    text = stringResource(R.string.empty_article_body),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp),
                                )
                            } else {
                                QiitaMarkdown(
                                    markdown = body,
                                    textScale = textScale,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    onOpenLink = onOpenLink,
                                )
                            }
                        }
                        item(key = "comments-title") {
                            HorizontalDivider(
                                modifier = Modifier.padding(top = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant,
                            )
                            Text(
                                text = stringResource(
                                    R.string.detail_comments_title,
                                    article.commentsCount,
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            )
                        }
                        if (currentUserId.isNullOrBlank()) {
                            item(key = "comments-login") {
                                CommentLoginPrompt(onLogin = onLoginToComment)
                            }
                        } else {
                            item(key = "comment-composer") {
                                CommentComposer(
                                    text = commentText,
                                    sending = commentSending,
                                    onTextChange = onCommentTextChange,
                                    onSend = onSendComment,
                                )
                            }
                        }
                        when {
                            comments.initialLoading -> item(key = "comments-loading") {
                                LoadingView(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                )
                            }
                            comments.isInitialError -> item(key = "comments-error") {
                                io.github.bookspirit.knowledge.ui.common.ErrorView(
                                    message = comments.error,
                                    onRetry = onRetryComments,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            comments.items.isEmpty() -> item(key = "comments-empty") {
                                Text(
                                    text = stringResource(R.string.detail_no_comments),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp),
                                )
                            }
                            else -> {
                                items(
                                    items = comments.items,
                                    key = { it.id.ifBlank { "comment-${it.hashCode()}" } },
                                ) { comment ->
                                    CommentRow(
                                        comment = comment,
                                        textScale = textScale,
                                        onAuthorClick = onAuthorClick,
                                        onOpenLink = onOpenLink,
                                        canManage = canManageComment(comment, currentUserId),
                                        actionPending = commentActionPending,
                                        onEdit = { onEditComment(comment) },
                                        onDelete = { onDeleteComment(comment) },
                                    )
                                }
                                item(key = "comments-footer") {
                                    CommentsFooter(
                                        state = comments,
                                        onLoadMore = onLoadMoreComments,
                                        onRetry = onRetryComments,
                                    )
                                }
                            }
                        }
                    }
                }
                if (showBackToTop) {
                    SmallFloatingActionButton(
                        onClick = {
                            onBackToTop()
                            scope.launch { listState.animateScrollToItem(0) }
                        },
                        modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).testTag("back_to_top"),
                    ) {
                        Icon(Icons.Filled.KeyboardArrowUp, contentDescription = stringResource(R.string.back_to_top))
                    }
                }
            }
        }
    }
}

@Composable
private fun ArticleHeader(
    article: QiitaItem,
    state: DetailUiState,
    onAuthorClick: (String) -> Unit,
    onTagClick: (String) -> Unit,
    onLike: () -> Unit,
    onStock: () -> Unit,
) {
    val user = article.user
    val bookmarkFilled = ImageVector.vectorResource(R.drawable.ic_bookmark)
    val bookmarkOutlined = ImageVector.vectorResource(R.drawable.ic_bookmark_border)
    val commentIcon = ImageVector.vectorResource(R.drawable.ic_comment)
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(
            text = article.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (!user?.id.isNullOrBlank()) {
                        Modifier.clickable { onAuthorClick(user.id) }
                    } else {
                        Modifier
                    },
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            UserAvatar(user = user, size = 38.dp)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = user?.name?.takeIf { it.isNotBlank() } ?: user?.id.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!user?.id.isNullOrBlank()) {
                        Text(
                            text = "@${user.id}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = " · ",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    RelativeTimeText(iso = article.createdAt)
                }
            }
        }
        if (article.tags.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            TagChips(tags = article.tags, onTagClick = onTagClick)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ArticleAction(
                icon = if (state.liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = stringResource(
                    if (state.liked) R.string.unlike else R.string.like,
                ),
                count = article.likesCount,
                tint = if (state.liked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                enabled = !state.likePending,
                onClick = onLike,
            )
            ArticleAction(
                icon = if (state.stocked) bookmarkFilled else bookmarkOutlined,
                contentDescription = stringResource(
                    if (state.stocked) R.string.unstock else R.string.stock,
                ),
                count = article.stocksCount,
                tint = if (state.stocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                enabled = !state.stockPending,
                onClick = onStock,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = commentIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = article.commentsCount.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.weight(1f))
            if ((article.pageViewsCount ?: 0) > 0) {
                Text(
                    text = stringResource(R.string.view_count, article.pageViewsCount ?: 0),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun ArticleAction(
    icon: ImageVector,
    contentDescription: String,
    count: Int,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onClick, enabled = enabled) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(21.dp),
            )
        }
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(8.dp))
    }
}

@Composable
internal fun CommentRow(
    comment: QiitaComment,
    textScale: Float,
    onAuthorClick: (String) -> Unit,
    onOpenLink: (String) -> Unit,
    canManage: Boolean = false,
    actionPending: Boolean = false,
    onEdit: () -> Unit = {},
    onDelete: () -> Unit = {},
) {
    val user = comment.user
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        UserAvatar(
            user = user,
            size = 30.dp,
            modifier = Modifier.then(
                if (!user?.id.isNullOrBlank()) {
                    Modifier.clickable { onAuthorClick(user.id) }
                } else {
                    Modifier
                },
            ),
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = user?.name?.takeIf { it.isNotBlank() } ?: user?.id.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                )
                Spacer(Modifier.width(8.dp))
                RelativeTimeText(iso = comment.createdAt)
            }
            Spacer(Modifier.height(4.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    if (comment.body.isBlank()) {
                        Text(
                            text = stringResource(R.string.empty_article_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        QiitaMarkdown(
                            markdown = comment.body,
                            textScale = textScale,
                            compact = true,
                            onOpenLink = onOpenLink,
                        )
                    }
                }
            }
            if (canManage) {
                Row {
                    TextButton(onClick = onEdit, enabled = !actionPending) { Text(stringResource(R.string.comment_edit)) }
                    TextButton(onClick = onDelete, enabled = !actionPending) {
                        Text(stringResource(R.string.comment_delete), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun CommentsFooter(
    state: PagingUiState<QiitaComment>,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when {
            state.loadingMore -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                )
            }
            state.error.isNotEmpty() -> {
                TextButton(onClick = onRetry) {
                    Text(stringResource(R.string.load_more_error))
                }
            }
            state.hasMore -> {
                TextButton(onClick = onLoadMore) {
                    Text(stringResource(R.string.load_more))
                }
            }
            else -> {
                Text(
                    text = stringResource(R.string.no_more),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun CommentLoginPrompt(onLogin: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().testTag("comment_login_prompt")
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.login_to_comment),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onLogin) {
            Text(stringResource(R.string.login_required_action))
        }
    }
}

@Composable
private fun CommentComposer(
    text: String,
    sending: Boolean,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .testTag("comment_composer"),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            BasicTextField(
                value = text,
                onValueChange = onTextChange,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp, max = 120.dp)
                    .padding(vertical = 12.dp)
                    .testTag("comment_input"),
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                maxLines = 4,
                decorationBox = { innerTextField ->
                    Box {
                        if (text.isEmpty()) {
                            Text(
                                text = stringResource(R.string.detail_comment_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        innerTextField()
                    }
                },
            )
            IconButton(
                onClick = onSend,
                enabled = text.isNotBlank() && !sending,
                modifier = Modifier.size(44.dp).testTag("comment_send"),
            ) {
                if (sending) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = stringResource(R.string.send),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun FontSizeDialog(
    current: Float,
    onSelect: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.font_size)) },
        text = {
            Column {
                FontSizeOption(
                    label = stringResource(R.string.font_small),
                    selected = abs(current - 0.9f) < 0.01f,
                    onSelect = { onSelect(0.9f) },
                )
                FontSizeOption(
                    label = stringResource(R.string.font_standard),
                    selected = abs(current - 1.0f) < 0.01f,
                    onSelect = { onSelect(1.0f) },
                )
                FontSizeOption(
                    label = stringResource(R.string.font_large),
                    selected = abs(current - 1.15f) < 0.01f,
                    onSelect = { onSelect(1.15f) },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        },
    )
}

@Composable
private fun FontSizeOption(
    label: String,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(4.dp))
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Preview(showBackground = true)
@Composable
private fun ArticleDetailContentPreview() {
    KnowledgeTheme {
        ArticleDetailContent(
            state = DetailUiState(
                article = PreviewData.articles.first(),
                loading = false,
            ),
            comments = PagingUiState(items = PreviewData.comments, hasMore = false),
            textScale = 1f,
            onRetry = {},
            onAuthorClick = {},
            onTagClick = {},
            onLike = {},
            onStock = {},
            onLoadMoreComments = {},
            onRetryComments = {},
            onOpenLink = {},
        )
    }
}
