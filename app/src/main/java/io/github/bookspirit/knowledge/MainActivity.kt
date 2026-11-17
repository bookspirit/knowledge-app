package io.github.bookspirit.knowledge

import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.bookspirit.knowledge.ui.KnowledgeDestination
import io.github.bookspirit.knowledge.ui.detail.DetailScreen
import io.github.bookspirit.knowledge.ui.home.HomeScreen
import io.github.bookspirit.knowledge.ui.my.MyScreen
import io.github.bookspirit.knowledge.ui.my.MyArticlesScreen
import io.github.bookspirit.knowledge.ui.my.MyViewModel
import io.github.bookspirit.knowledge.ui.my.SettingsScreen
import io.github.bookspirit.knowledge.ui.my.ReadingHistoryScreen
import io.github.bookspirit.knowledge.ui.my.OfflineArticlesScreen
import io.github.bookspirit.knowledge.ui.create.ArticleEditorScreen
import io.github.bookspirit.knowledge.ui.create.DraftsScreen
import io.github.bookspirit.knowledge.ui.search.SearchScreen
import io.github.bookspirit.knowledge.ui.tag.TagScreen
import io.github.bookspirit.knowledge.ui.tag.FollowedTagsScreen
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme
import io.github.bookspirit.knowledge.ui.user.UserScreen
import io.github.bookspirit.knowledge.ui.user.ConnectionKind
import io.github.bookspirit.knowledge.ui.user.ConnectionsScreen
import io.github.bookspirit.knowledge.navigation.QiitaArticleLink
import io.github.bookspirit.knowledge.navigation.QiitaArticleLinkParser

class MainActivity : ComponentActivity() {
    private var externalLink by mutableStateOf<ExternalArticleRequest?>(null)
    private var externalLinkSequence = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        receiveExternalIntent(intent)
        setContent {
            val container = (application as KnowledgeApplication).container
            val themeMode by container.preferences.themeMode.collectAsStateWithLifecycle()
            KnowledgeTheme(themeMode = themeMode) {
                KnowledgeApp(externalArticle = externalLink)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        receiveExternalIntent(intent)
    }

    private fun receiveExternalIntent(intent: Intent?) {
        val link = when (intent?.action) {
            Intent.ACTION_VIEW -> QiitaArticleLinkParser.parseUrl(intent.dataString)
            Intent.ACTION_SEND -> QiitaArticleLinkParser.parseSharedText(
                intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
                    ?: intent.getCharSequenceExtra(Intent.EXTRA_HTML_TEXT)?.toString(),
            )
            else -> null
        }
        if (intent?.action !in setOf(Intent.ACTION_VIEW, Intent.ACTION_SEND)) return
        if (link == null) {
            Toast.makeText(this, R.string.external_link_unsupported, Toast.LENGTH_SHORT).show()
            return
        }
        externalLink = ExternalArticleRequest(++externalLinkSequence, link)
    }
}

data class ExternalArticleRequest(val sequence: Long, val article: QiitaArticleLink)

@Composable
fun KnowledgeApp(externalArticle: ExternalArticleRequest? = null) {
    val navController = rememberNavController()
    LaunchedEffect(externalArticle?.sequence) {
        externalArticle?.let { request ->
            navController.navigate("detail?itemId=${Uri.encode(request.article.itemId)}") {
                launchSingleTop = true
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = KnowledgeDestination.Home.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(KnowledgeDestination.Home.route) {
                HomeScreen(navController)
            }
            composable(KnowledgeDestination.My.route) {
                MyScreen(navController)
            }
            composable(KnowledgeDestination.Settings.route) {
                SettingsScreen(navController)
            }
            composable(KnowledgeDestination.ReadingHistory.route) {
                ReadingHistoryScreen(navController)
            }
            composable(KnowledgeDestination.OfflineArticles.route) {
                OfflineArticlesScreen(navController)
            }
            composable(KnowledgeDestination.Drafts.route) {
                DraftsScreen(navController)
            }
            composable(
                route = KnowledgeDestination.Editor.route,
                arguments = listOf(navArgument("draftId") {
                    type = NavType.StringType
                    defaultValue = ""
                }),
            ) { entry ->
                ArticleEditorScreen(
                    navController = navController,
                    draftId = entry.arguments?.getString("draftId").orEmpty(),
                )
            }
            composable(KnowledgeDestination.FollowedTags.route) {
                FollowedTagsScreen(navController)
            }
            composable(
                route = KnowledgeDestination.Tag.route,
                arguments = listOf(navArgument("tagId") { type = NavType.StringType }),
            ) { entry ->
                TagScreen(navController, tagId = entry.arguments?.getString("tagId").orEmpty())
            }
            composable(
                route = KnowledgeDestination.Connections.route,
                arguments = listOf(
                    navArgument("userId") { type = NavType.StringType },
                    navArgument("kind") { type = NavType.StringType },
                ),
            ) { entry ->
                ConnectionsScreen(
                    navController = navController,
                    userId = entry.arguments?.getString("userId").orEmpty(),
                    kind = ConnectionKind.fromRoute(entry.arguments?.getString("kind").orEmpty()),
                )
            }
            composable(
                route = KnowledgeDestination.MyArticles.route,
                arguments = listOf(navArgument("tab") {
                    type = NavType.IntType
                    defaultValue = 0
                }),
            ) { entry ->
                val myEntry = androidx.compose.runtime.remember(entry) {
                    navController.getBackStackEntry(KnowledgeDestination.My.route)
                }
                MyArticlesScreen(
                    navController = navController,
                    initialTab = entry.arguments?.getInt("tab") ?: 0,
                    viewModel = viewModel<MyViewModel>(myEntry),
                )
            }
            composable(
                route = KnowledgeDestination.Search.route,
                arguments = listOf(
                    navArgument("query") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                ),
            ) { entry ->
                SearchScreen(
                    navController = navController,
                    initialQuery = entry.arguments?.getString("query").orEmpty(),
                )
            }
            composable(
                route = KnowledgeDestination.Detail.route,
                arguments = listOf(
                    navArgument("itemId") {
                        type = NavType.StringType
                    },
                ),
            ) { entry ->
                DetailScreen(
                    navController = navController,
                    itemId = entry.arguments?.getString("itemId").orEmpty(),
                )
            }
            composable(
                route = KnowledgeDestination.User.route,
                arguments = listOf(
                    navArgument("userId") {
                        type = NavType.StringType
                    },
                ),
            ) { entry ->
                UserScreen(
                    navController = navController,
                    userId = entry.arguments?.getString("userId").orEmpty(),
                )
            }
        }
    }
}
