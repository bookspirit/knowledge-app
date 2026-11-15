package io.github.bookspirit.knowledge.ui.my

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import io.github.bookspirit.knowledge.BuildConfig
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.data.SessionState
import io.github.bookspirit.knowledge.data.ThemeMode
import io.github.bookspirit.knowledge.qiita.PagingUiState
import io.github.bookspirit.knowledge.qiita.QiitaItem
import io.github.bookspirit.knowledge.qiita.QiitaUser
import io.github.bookspirit.knowledge.ui.common.ArticleList
import io.github.bookspirit.knowledge.ui.common.PreviewData
import io.github.bookspirit.knowledge.ui.common.UserAvatar
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme

@Composable
fun MyScreen(
    navController: NavHostController,
    viewModel: MyViewModel = viewModel(),
) {
    val session by viewModel.sessionState.collectAsStateWithLifecycle()
    val posts by viewModel.myPostsState.collectAsStateWithLifecycle()
    val stocks by viewModel.myStocksState.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val login by viewModel.login.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val app = context.applicationContext as io.github.bookspirit.knowledge.KnowledgeApplication
    val themeMode by app.container.preferences.themeMode.collectAsStateWithLifecycle()
    val textScale by app.container.preferences.textScale.collectAsStateWithLifecycle()

    val snackbar = remember { SnackbarHostState() }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbar.showSnackbar(it) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val state = session) {
            is SessionState.LoggedIn -> {
                MyContent(
                    user = state.user,
                    posts = posts,
                    stocks = stocks,
                    selectedTab = selectedTab,
                    themeMode = themeMode,
                    textScale = textScale,
                    onTabSelected = viewModel::selectTab,
                    onArticleClick = { item ->
                        navController.navigate("detail?itemId=${android.net.Uri.encode(item.id)}")
                    },
                    onRefresh = viewModel::refresh,
                    onLogoutClick = { showLogoutConfirm = true },
                    onThemeModeChange = app.container.preferences::setThemeMode,
                    onTextScaleChange = app.container.preferences::setTextScale,
                    onAboutClick = { showAbout = true },
                    onLoadMorePosts = viewModel::loadMorePosts,
                    onRetryPosts = viewModel::retryPosts,
                    onLoadMoreStocks = viewModel::loadMoreStocks,
                    onRetryStocks = viewModel::retryStocks,
                )
            }
            is SessionState.LoggedOut -> {
                GuestContent(
                    themeMode = themeMode,
                    textScale = textScale,
                    onThemeModeChange = app.container.preferences::setThemeMode,
                    onTextScaleChange = app.container.preferences::setTextScale,
                    onAboutClick = { showAbout = true },
                    onLogin = viewModel::showLogin,
                )
            }
        }
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        )
    }

    if (login.visible) {
        LoginDialog(
            state = login,
            onDismiss = viewModel::dismissLogin,
            onLogin = viewModel::login,
        )
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text(stringResource(R.string.logout_confirm_title)) },
            text = { Text(stringResource(R.string.logout_confirm_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutConfirm = false
                        viewModel.logout()
                    },
                ) {
                    Text(stringResource(R.string.logout))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) {
                    Text(stringResource(R.string.close))
                }
            },
        )
    }

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { Text(stringResource(R.string.about_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.about_message))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAbout = false }) {
                    Text(stringResource(R.string.close))
                }
            },
        )
    }
}

@Composable
fun MyContent(
    user: QiitaUser,
    posts: PagingUiState<QiitaItem>,
    stocks: PagingUiState<QiitaItem>,
    selectedTab: Int,
    themeMode: ThemeMode,
    textScale: Float,
    onTabSelected: (Int) -> Unit,
    onArticleClick: (QiitaItem) -> Unit,
    onRefresh: () -> Unit,
    onLogoutClick: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onTextScaleChange: (Float) -> Unit,
    onAboutClick: () -> Unit,
    onLoadMorePosts: () -> Unit,
    onRetryPosts: () -> Unit,
    onLoadMoreStocks: () -> Unit,
    onRetryStocks: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        ProfileCard(
            user = user,
            onRefresh = onRefresh,
            onLogoutClick = onLogoutClick,
        )
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { onTabSelected(0) },
                text = { Text(stringResource(R.string.my_tab_posts)) },
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { onTabSelected(1) },
                text = { Text(stringResource(R.string.my_tab_stocks)) },
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { onTabSelected(2) },
                text = { Text(stringResource(R.string.my_tab_settings)) },
            )
        }
        when (selectedTab) {
            0 -> ArticleList(
                state = posts,
                onLoadMore = onLoadMorePosts,
                onRetry = onRetryPosts,
                onArticleClick = onArticleClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                emptyTitle = stringResource(R.string.my_no_posts),
                emptyMessage = stringResource(R.string.empty_articles_message),
            )
            1 -> ArticleList(
                state = stocks,
                onLoadMore = onLoadMoreStocks,
                onRetry = onRetryStocks,
                onArticleClick = onArticleClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                emptyTitle = stringResource(R.string.my_no_stocks),
                emptyMessage = stringResource(R.string.empty_articles_message),
            )
            else -> SettingsContent(
                themeMode = themeMode,
                textScale = textScale,
                onThemeModeChange = onThemeModeChange,
                onTextScaleChange = onTextScaleChange,
                onAboutClick = onAboutClick,
                onLogoutClick = onLogoutClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        }
    }
}

@Composable
private fun ProfileCard(
    user: QiitaUser,
    onRefresh: () -> Unit,
    onLogoutClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            UserAvatar(user = user, size = 62.dp)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = user.name?.takeIf { it.isNotBlank() } ?: user.id,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "@${user.id}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                )
                val itemsLabel = stringResource(R.string.items_count, user.itemsCount)
                val followersLabel = stringResource(R.string.followers_count, user.followersCount)
                Text(
                    text = "$itemsLabel · $followersLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                )
            }
            IconButton(onClick = onRefresh) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = stringResource(R.string.refresh),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            IconButton(onClick = onLogoutClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = stringResource(R.string.logout),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun GuestContent(
    themeMode: ThemeMode,
    textScale: Float,
    onThemeModeChange: (ThemeMode) -> Unit,
    onTextScaleChange: (Float) -> Unit,
    onAboutClick: () -> Unit,
    onLogin: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Filled.Menu,
                        contentDescription = stringResource(R.string.menu),
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.login)) },
                        onClick = {
                            menuExpanded = false
                            onLogin()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.settings_about)) },
                        onClick = {
                            menuExpanded = false
                            onAboutClick()
                        },
                    )
                }
            }
            Spacer(Modifier.weight(1f))
        }
        Spacer(Modifier.height(32.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.List,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(64.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.my_guest_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.my_guest_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onLogin) {
            Text(stringResource(R.string.login))
        }
        Spacer(Modifier.height(32.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(16.dp))
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.settings_theme),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = themeMode == mode,
                        onClick = { onThemeModeChange(mode) },
                        label = { Text(themeLabel(mode)) },
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.settings_text_size),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = textScale < 0.95f,
                    onClick = { onTextScaleChange(0.9f) },
                    label = { Text(stringResource(R.string.font_small)) },
                )
                FilterChip(
                    selected = textScale in 0.95f..1.05f,
                    onClick = { onTextScaleChange(1.0f) },
                    label = { Text(stringResource(R.string.font_standard)) },
                )
                FilterChip(
                    selected = textScale > 1.05f,
                    onClick = { onTextScaleChange(1.15f) },
                    label = { Text(stringResource(R.string.font_large)) },
                )
            }
        }
    }
}

@Composable
private fun SettingsContent(
    themeMode: ThemeMode,
    textScale: Float,
    onThemeModeChange: (ThemeMode) -> Unit,
    onTextScaleChange: (Float) -> Unit,
    onAboutClick: () -> Unit,
    onLogoutClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Text(
            text = stringResource(R.string.settings_theme),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Row(
            modifier = Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = themeMode == mode,
                    onClick = { onThemeModeChange(mode) },
                    label = { Text(themeLabel(mode)) },
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.settings_text_size),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Row(
            modifier = Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = textScale < 0.95f,
                onClick = { onTextScaleChange(0.9f) },
                label = { Text(stringResource(R.string.font_small)) },
            )
            FilterChip(
                selected = textScale in 0.95f..1.05f,
                onClick = { onTextScaleChange(1.0f) },
                label = { Text(stringResource(R.string.font_standard)) },
            )
            FilterChip(
                selected = textScale > 1.05f,
                onClick = { onTextScaleChange(1.15f) },
                label = { Text(stringResource(R.string.font_large)) },
            )
        }

        Spacer(Modifier.height(20.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        TextButton(
            onClick = onAboutClick,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.settings_about),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(20.dp))
        OutlinedButton(
            onClick = onLogoutClick,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.logout))
        }
    }
}

@Composable
private fun themeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.System -> stringResource(R.string.theme_system)
    ThemeMode.Light -> stringResource(R.string.theme_light)
    ThemeMode.Dark -> stringResource(R.string.theme_dark)
}

@Composable
private fun LoginDialog(
    state: LoginUiState,
    onDismiss: () -> Unit,
    onLogin: (String) -> Unit,
) {
    var token by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    val context = LocalContext.current

    fun openSettings() {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://qiita.com/settings/applications")),
            )
        }
    }

    AlertDialog(
        onDismissRequest = { if (!state.loading) onDismiss() },
        title = { Text(stringResource(R.string.login_title)) },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = stringResource(R.string.login_intro),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = token,
                    onValueChange = { token = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(stringResource(R.string.login_token_label)) },
                    placeholder = { Text(stringResource(R.string.login_token_hint)) },
                    visualTransformation = if (visible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (token.isNotBlank() && !state.loading) onLogin(token)
                        },
                    ),
                    trailingIcon = {
                        TextButton(onClick = { visible = !visible }) {
                            Text(stringResource(if (visible) R.string.hide else R.string.show))
                        }
                    },
                )
                Text(
                    text = stringResource(R.string.login_help),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
                TextButton(onClick = ::openSettings) {
                    Text(stringResource(R.string.login_open_settings))
                }
                if (state.error.isNotEmpty()) {
                    Text(
                        text = state.error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onLogin(token) },
                enabled = token.isNotBlank() && !state.loading,
            ) {
                if (state.loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(stringResource(R.string.login_action))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !state.loading) {
                Text(stringResource(R.string.login_cancel))
            }
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun MyContentPreview() {
    KnowledgeTheme {
        MyContent(
            user = PreviewData.user,
            posts = PagingUiState(items = PreviewData.articles, hasMore = false),
            stocks = PagingUiState(items = PreviewData.articles.take(1), hasMore = false),
            selectedTab = 0,
            themeMode = ThemeMode.System,
            textScale = 1f,
            onTabSelected = {},
            onArticleClick = {},
            onRefresh = {},
            onLogoutClick = {},
            onThemeModeChange = {},
            onTextScaleChange = {},
            onAboutClick = {},
            onLoadMorePosts = {},
            onRetryPosts = {},
            onLoadMoreStocks = {},
            onRetryStocks = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun GuestContentPreview() {
    KnowledgeTheme {
        GuestContent(
            themeMode = ThemeMode.System,
            textScale = 1f,
            onThemeModeChange = {},
            onTextScaleChange = {},
            onAboutClick = {},
            onLogin = {},
        )
    }
}
