package io.github.bookspirit.knowledge

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import io.github.bookspirit.knowledge.ui.search.SearchScreen
import io.github.bookspirit.knowledge.ui.tag.TagScreen
import io.github.bookspirit.knowledge.ui.tag.FollowedTagsScreen
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme
import io.github.bookspirit.knowledge.ui.user.UserScreen
import io.github.bookspirit.knowledge.ui.user.ConnectionKind
import io.github.bookspirit.knowledge.ui.user.ConnectionsScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val container = (application as KnowledgeApplication).container
            val themeMode by container.preferences.themeMode.collectAsStateWithLifecycle()
            KnowledgeTheme(themeMode = themeMode) {
                KnowledgeApp()
            }
        }
    }
}

@Composable
fun KnowledgeApp() {
    val navController = rememberNavController()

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
