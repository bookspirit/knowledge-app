package io.github.bookspirit.knowledge.ui.my

import android.content.res.Resources
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Close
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
import io.github.bookspirit.knowledge.BuildConfig
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.data.SessionState
import io.github.bookspirit.knowledge.qiita.QiitaUser
import io.github.bookspirit.knowledge.ui.common.PreviewData
import io.github.bookspirit.knowledge.ui.common.UserAvatar
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme

/**
 * Account drawer content. Account statistics stay inline with the profile header,
 * account-only shortcuts sit directly below it, and general features come last.
 */
@Composable
fun MyScreen(
    onClose: () -> Unit,
    onOpenRoute: (String) -> Unit,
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
            onPostsClick = { onOpenRoute("myArticles?kind=articles") },
            onStocksClick = { onOpenRoute("myArticles?kind=stocks") },
            onFollowedTagsClick = { onOpenRoute("followedTags") },
            onFollowersClick = {
                user?.let { onOpenRoute("connections?userId=${android.net.Uri.encode(it.id)}&kind=followers") }
            },
            onFolloweesClick = {
                user?.let { onOpenRoute("connections?userId=${android.net.Uri.encode(it.id)}&kind=followees") }
            },
            onSettingsClick = { onOpenRoute("settings") },
            onAboutClick = { showAbout = true },
            onLogoutClick = { showLogoutConfirm = true },
            onClose = onClose,
            onReadingHistoryClick = { onOpenRoute("readingHistory") },
            onOfflineArticlesClick = { onOpenRoute("offlineArticles") },
            onCreateClick = { onOpenRoute("editor?draftId=") },
            onDraftsClick = { onOpenRoute("drafts") },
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
    onPostsClick: () -> Unit,
    onStocksClick: () -> Unit,
    onFollowedTagsClick: () -> Unit,
    onFollowersClick: () -> Unit,
    onFolloweesClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onAboutClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onClose: () -> Unit = {},
    onReadingHistoryClick: () -> Unit = {},
    onOfflineArticlesClick: () -> Unit = {},
    onCreateClick: () -> Unit = {},
    onDraftsClick: () -> Unit = {},
) {
    Column(Modifier.fillMaxSize()) {
        DrawerHeader(
            onSettingsClick = onSettingsClick,
            onClose = onClose,
        )
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            AccountBlock(
                user = user,
                onLogin = onLogin,
                onPostsClick = onPostsClick,
                onFollowersClick = onFollowersClick,
                onFolloweesClick = onFolloweesClick,
                onLogoutClick = onLogoutClick,
            )

            if (user != null) {
                SegmentRow(
                    firstLabel = stringResource(R.string.my_tab_stocks),
                    onFirst = onStocksClick,
                    secondLabel = stringResource(R.string.my_followed_tags),
                    onSecond = onFollowedTagsClick,
                )
            }

            Spacer(Modifier.height(8.dp))
            FeatureRow(Icons.Filled.Edit, stringResource(R.string.my_write_article), onCreateClick)
            FlatDivider()
            FeatureRow(Icons.Filled.List, stringResource(R.string.drafts_title), onDraftsClick)
            FlatDivider()
            FeatureRow(Icons.AutoMirrored.Filled.List, stringResource(R.string.reading_history), onReadingHistoryClick)
            FlatDivider()
            FeatureRow(Icons.Filled.Star, stringResource(R.string.offline_articles), onOfflineArticlesClick)
            FlatDivider()
            FeatureRow(
                icon = Icons.Filled.Info,
                title = stringResource(R.string.settings_about),
                onClick = onAboutClick,
                showChevron = false,
            )
            FlatDivider()
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun DrawerHeader(onSettingsClick: () -> Unit, onClose: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 4.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.nav_my),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onSettingsClick, modifier = Modifier.testTag("settings_entry")) {
            Icon(
                Icons.Filled.Settings,
                contentDescription = stringResource(R.string.my_tab_settings),
                modifier = Modifier.size(20.dp),
            )
        }
        IconButton(onClick = onClose, modifier = Modifier.testTag("close_account")) {
            Icon(
                Icons.Filled.Close,
                contentDescription = stringResource(R.string.close),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun AccountBlock(
    user: QiitaUser?,
    onLogin: () -> Unit,
    onPostsClick: () -> Unit,
    onFollowersClick: () -> Unit,
    onFolloweesClick: () -> Unit,
    onLogoutClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (user == null) Modifier.clickable(onClick = onLogin) else Modifier)
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            UserAvatar(user = user, size = 60.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = user?.name?.takeIf { it.isNotBlank() } ?: user?.id
                        ?: stringResource(R.string.my_guest_login),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (user != null) {
                    Text(
                        text = "@${user.id}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (user != null) {
                IconButton(onClick = onLogoutClick, modifier = Modifier.testTag("logout_action")) {
                    Icon(
                        Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = stringResource(R.string.logout),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        if (!user?.description.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = user.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (user != null) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                InlineStat(user.itemsCount, stringResource(R.string.stat_posts), onPostsClick)
                InlineStat(user.followersCount, stringResource(R.string.stat_followers), onFollowersClick)
                InlineStat(user.followeesCount, stringResource(R.string.stat_followees), onFolloweesClick)
            }
        }
    }
}

@Composable
private fun InlineStat(value: Int, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.clickable(onClick = onClick).padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Two equal-width cells with a single divider in the middle and no outer borders. */
@Composable
private fun SegmentRow(firstLabel: String, onFirst: () -> Unit, secondLabel: String, onSecond: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SegmentCell(firstLabel, onFirst, Modifier.weight(1f))
        Box(
            Modifier
                .width(1.dp)
                .height(20.dp)
                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        )
        SegmentCell(secondLabel, onSecond, Modifier.weight(1f))
    }
}

@Composable
private fun SegmentCell(label: String, onClick: () -> Unit, modifier: Modifier) {
    Box(
        modifier = modifier.clickable(onClick = onClick).padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun FeatureRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    showChevron: Boolean = true,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
        )
        if (showChevron) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun FlatDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 20.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
    )
}

@Preview(showBackground = true)
@Composable
private fun MyContentPreview() {
    KnowledgeTheme {
        MyContent(PreviewData.user, {}, {}, {}, {}, {}, {}, {}, {}, {})
    }
}

@Preview(showBackground = true)
@Composable
private fun GuestContentPreview() {
    KnowledgeTheme {
        MyContent(null, {}, {}, {}, {}, {}, {}, {}, {}, {})
    }
}
