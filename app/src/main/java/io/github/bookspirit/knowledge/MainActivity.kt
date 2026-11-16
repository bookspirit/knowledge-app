package io.github.bookspirit.knowledge

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.bookspirit.knowledge.ui.KnowledgeDestination
import io.github.bookspirit.knowledge.ui.detail.DetailScreen
import io.github.bookspirit.knowledge.ui.home.HomeScreen
import io.github.bookspirit.knowledge.ui.my.MyScreen
import io.github.bookspirit.knowledge.ui.my.MyArticlesScreen
import io.github.bookspirit.knowledge.ui.my.MyViewModel
import io.github.bookspirit.knowledge.ui.my.SettingsScreen
import io.github.bookspirit.knowledge.ui.search.SearchScreen
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme
import io.github.bookspirit.knowledge.ui.user.UserScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val container = (application as KnowledgeApplication).container
            val themeMode by container.preferences.themeMode.collectAsStateWithLifecycle()
            KnowledgeTheme(themeMode = themeMode) {
                KnowledgeApp(container)
            }
        }
    }
}

@Composable
fun KnowledgeApp(container: AppContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val bottomDestinations = KnowledgeDestination.entries.filter { it.bottomBarEnabled }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (currentRoute in bottomDestinations.map { it.route }) {
                KnowledgeBottomBar(
                    currentRoute = currentRoute,
                    destinations = bottomDestinations,
                    onNavigate = { route ->
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
        },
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

@Composable
private fun KnowledgeBottomBar(
    currentRoute: String?,
    destinations: List<KnowledgeDestination>,
    onNavigate: (String) -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            destinations.forEach { destination ->
                val selected = currentRoute == destination.route
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onNavigate(destination.route) },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    Color.Transparent
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = requireNotNull(destination.icon),
                            contentDescription = stringResource(destination.titleRes),
                            tint = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }
        }
    }
}
