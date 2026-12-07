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

package io.github.bookspirit.knowledge

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.bookspirit.knowledge.navigation.QiitaArticleLink
import io.github.bookspirit.knowledge.navigation.QiitaArticleLinkParser
import io.github.bookspirit.knowledge.ui.KnowledgeDestination
import io.github.bookspirit.knowledge.ui.common.LocalOpenAccount
import io.github.bookspirit.knowledge.ui.create.ArticleEditorScreen
import io.github.bookspirit.knowledge.ui.create.DraftsScreen
import io.github.bookspirit.knowledge.ui.detail.DetailScreen
import io.github.bookspirit.knowledge.ui.home.HomeScreen
import io.github.bookspirit.knowledge.ui.my.MyArticlesScreen
import io.github.bookspirit.knowledge.ui.my.MyScreen
import io.github.bookspirit.knowledge.ui.my.OfflineArticlesScreen
import io.github.bookspirit.knowledge.ui.my.ReadingHistoryScreen
import io.github.bookspirit.knowledge.ui.my.SettingsScreen
import io.github.bookspirit.knowledge.ui.search.SearchScreen
import io.github.bookspirit.knowledge.ui.tag.FollowedTagsScreen
import io.github.bookspirit.knowledge.ui.tag.TagScreen
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme
import io.github.bookspirit.knowledge.ui.user.ConnectionKind
import io.github.bookspirit.knowledge.ui.user.ConnectionsScreen
import io.github.bookspirit.knowledge.ui.user.UserScreen
import kotlinx.coroutines.launch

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

/**
 * Opens the account drawer when the user swipes right starting from the left edge.
 * Material's modal drawer only handles gestures while it is open, so closed-drawer
 * edge swipes need their own detector. Child scrollables keep priority on other drags.
 */
@Composable
private fun EdgeSwipeToOpen(
    enabled: Boolean,
    onOpen: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                val edge = 24.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (down.position.x > edge) return@awaitEachGesture
                    var shouldOpen = false
                    val change = awaitHorizontalTouchSlopOrCancellation(down.id) { change, overSlop ->
                        if (overSlop > 0f) {
                            shouldOpen = true
                            change.consume()
                        }
                    }
                    if (shouldOpen && change != null) {
                        onOpen()
                        waitForUpOrCancellation()
                    }
                }
            },
    ) {
        content()
    }
}

@Composable
fun KnowledgeApp(externalArticle: ExternalArticleRequest? = null) {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val openAccount: () -> Unit = { scope.launch { drawerState.open() } }

    LaunchedEffect(externalArticle?.sequence) {
        externalArticle?.let { request ->
            navController.navigate("detail?itemId=${Uri.encode(request.article.itemId)}") {
                launchSingleTop = true
            }
        }
    }
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    CompositionLocalProvider(LocalOpenAccount provides openAccount) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = drawerState.isOpen,
            drawerContent = {
                ModalDrawerSheet(modifier = Modifier.width(330.dp)) {
                    MyScreen(
                        onOpenRoute = { route ->
                            scope.launch { drawerState.close() }
                            navController.navigate(route) { launchSingleTop = true }
                        },
                    )
                }
            },
        ) {
            EdgeSwipeToOpen(
                enabled = !drawerState.isOpen,
                onOpen = openAccount,
            ) {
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
                        composable(KnowledgeDestination.Settings.route) {
                            SettingsScreen(navController)
                        }
                        composable(KnowledgeDestination.FollowedTags.route) {
                            FollowedTagsScreen(navController)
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
                            arguments = listOf(
                                navArgument("draftId") {
                                    type = NavType.StringType
                                    defaultValue = ""
                                },
                                navArgument("itemId") {
                                    type = NavType.StringType
                                    defaultValue = ""
                                },
                            ),
                        ) { entry ->
                            ArticleEditorScreen(
                                navController = navController,
                                draftId = entry.arguments?.getString("draftId").orEmpty(),
                                itemId = entry.arguments?.getString("itemId").orEmpty(),
                            )
                        }
                        composable(
                            route = KnowledgeDestination.MyContent.route,
                            arguments = listOf(navArgument("kind") {
                                type = NavType.StringType
                                defaultValue = "articles"
                            }),
                        ) { entry ->
                            MyArticlesScreen(
                                navController = navController,
                                stocks = entry.arguments?.getString("kind") == "stocks",
                            )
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
        }
    }
}
