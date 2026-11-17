package io.github.bookspirit.knowledge.ui.my

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import io.github.bookspirit.knowledge.BuildConfig
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.data.SessionState
import io.github.bookspirit.knowledge.qiita.QiitaUser
import io.github.bookspirit.knowledge.ui.KnowledgeDestination
import io.github.bookspirit.knowledge.ui.common.KnowledgeTopBar
import io.github.bookspirit.knowledge.ui.common.PreviewData
import io.github.bookspirit.knowledge.ui.common.UserAvatar
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme

/**
 * Single account page: profile, own content, and account features.
 * Own content lists stay on their own paged screen so the feature list is never buried.
 */
@Composable
fun MyScreen(
    navController: NavHostController,
    viewModel: MyViewModel = viewModel(),
) {
    val session by viewModel.sessionState.collectAsStateWithLifecycle()
    val login by viewModel.login.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var showLogoutConfirm by rememberSaveable { mutableStateOf(false) }
    var showAbout by rememberSaveable { mutableStateOf(false) }
    val user = (session as? SessionState.LoggedIn)?.user

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbar.showSnackbar(it) }
    }
    LaunchedEffect(user?.id) {
        if (user == null) showLogoutConfirm = false
    }

    Box(Modifier.fillMaxSize()) {
        MyContent(
            user = user,
            onLogin = viewModel::showLogin,
            onContentClick = { tab -> navController.navigate("myContent?tab=$tab") },
            onFollowersClick = {
                user?.let { navController.navigate("connections?userId=${Uri.encode(it.id)}&kind=followers") }
            },
            onFolloweesClick = {
                user?.let { navController.navigate("connections?userId=${Uri.encode(it.id)}&kind=followees") }
            },
            onSettingsClick = { navController.navigate(KnowledgeDestination.Settings.route) },
            onAboutClick = { showAbout = true },
            onLogoutClick = { showLogoutConfirm = true },
            onBack = { navController.popBackStack() },
            onFollowedTagsClick = { navController.navigate(KnowledgeDestination.FollowedTags.route) },
            onReadingHistoryClick = { navController.navigate(KnowledgeDestination.ReadingHistory.route) },
            onOfflineArticlesClick = { navController.navigate(KnowledgeDestination.OfflineArticles.route) },
            onCreateClick = { navController.navigate("editor?draftId=") },
            onDraftsClick = { navController.navigate(KnowledgeDestination.Drafts.route) },
        )
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
        )
    }

    if (login.visible) {
        LoginDialog(state = login, onDismiss = viewModel::dismissLogin, onLogin = viewModel::login)
    }
    if (showLogoutConfirm && user != null) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text(stringResource(R.string.logout_confirm_title)) },
            text = { Text(stringResource(R.string.logout_confirm_message)) },
            confirmButton = {
                TextButton(onClick = {
                    showLogoutConfirm = false
                    viewModel.logout()
                }) { Text(stringResource(R.string.logout)) }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { Text(stringResource(R.string.about_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.about_message))
                    Text(
                        text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAbout = false }) { Text(stringResource(R.string.close)) }
            },
        )
    }
}

@Composable
fun MyContent(
    user: QiitaUser?,
    onLogin: () -> Unit,
    onContentClick: (Int) -> Unit,
    onFollowersClick: () -> Unit,
    onFolloweesClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onAboutClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onBack: (() -> Unit)? = null,
    onFollowedTagsClick: () -> Unit = {},
    onReadingHistoryClick: () -> Unit = {},
    onOfflineArticlesClick: () -> Unit = {},
    onCreateClick: () -> Unit = {},
    onDraftsClick: () -> Unit = {},
) {
    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        KnowledgeTopBar(
            title = stringResource(R.string.nav_my),
            onBack = onBack,
            actions = {
                IconButton(onClick = onSettingsClick, modifier = Modifier.testTag("settings_entry")) {
                    Icon(
                        Icons.Filled.Settings,
                        contentDescription = stringResource(R.string.my_tab_settings),
                        modifier = Modifier.size(20.dp),
                    )
                }
            },
        )
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.clickable { if (user == null) onLogin() else onContentClick(0) }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    UserAvatar(user = user, size = 64.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = user?.name?.takeIf { it.isNotBlank() } ?: user?.id
                                ?: stringResource(R.string.my_guest_login),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = user?.let { "@${it.id}" } ?: stringResource(R.string.my_guest_title),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            if (user != null) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        StatEntry(user.itemsCount, stringResource(R.string.user_tab_posts), Modifier.weight(1f)) { onContentClick(0) }
                        StatEntry(null, stringResource(R.string.user_tab_stocks), Modifier.weight(1f)) { onContentClick(1) }
                        StatEntry(user.followersCount, stringResource(R.string.stat_followers), Modifier.weight(1f), onFollowersClick)
                        StatEntry(user.followeesCount, stringResource(R.string.stat_followees), Modifier.weight(1f), onFolloweesClick)
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.my_management),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column {
                    ManagementRow(Icons.Filled.Edit, stringResource(R.string.my_write_article), onCreateClick)
                    HorizontalDivider(modifier = Modifier.padding(start = 52.dp))
                    ManagementRow(Icons.Filled.List, stringResource(R.string.drafts_title), onDraftsClick)
                    HorizontalDivider(modifier = Modifier.padding(start = 52.dp))
                    if (user != null) {
                        ManagementRow(Icons.Filled.Star, stringResource(R.string.my_followed_tags), onFollowedTagsClick)
                        HorizontalDivider(modifier = Modifier.padding(start = 52.dp))
                    }
                    ManagementRow(Icons.AutoMirrored.Filled.List, stringResource(R.string.reading_history), onReadingHistoryClick)
                    HorizontalDivider(modifier = Modifier.padding(start = 52.dp))
                    ManagementRow(Icons.Filled.Star, stringResource(R.string.offline_articles), onOfflineArticlesClick)
                    HorizontalDivider(modifier = Modifier.padding(start = 52.dp))
                    ManagementRow(
                        Icons.Filled.Info,
                        stringResource(R.string.settings_about),
                        onAboutClick,
                        showChevron = false,
                    )
                    if (user != null) {
                        HorizontalDivider(modifier = Modifier.padding(start = 52.dp))
                        ManagementRow(
                            Icons.AutoMirrored.Filled.ExitToApp,
                            stringResource(R.string.logout),
                            onLogoutClick,
                            destructive = true,
                            showChevron = false,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatEntry(value: Int?, label: String, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier.clickable(onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (value != null) {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ManagementRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    destructive: Boolean = false,
    showChevron: Boolean = true,
) {
    val tint = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Text(title, color = tint, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
        if (showChevron) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MyContentPreview() {
    KnowledgeTheme {
        MyContent(PreviewData.user, {}, {}, {}, {}, {}, {}, {})
    }
}

@Preview(showBackground = true)
@Composable
private fun GuestContentPreview() {
    KnowledgeTheme {
        MyContent(null, {}, {}, {}, {}, {}, {}, {})
    }
}
