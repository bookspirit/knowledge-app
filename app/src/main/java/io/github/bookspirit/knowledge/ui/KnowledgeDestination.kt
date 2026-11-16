package io.github.bookspirit.knowledge.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.bookspirit.knowledge.R

enum class KnowledgeDestination(
    val route: String,
    val titleRes: Int = 0,
    val icon: ImageVector? = null,
    val bottomBarEnabled: Boolean = false,
) {
    Home("home", R.string.nav_home, Icons.Filled.Home, bottomBarEnabled = true),
    My("my", R.string.nav_my, Icons.Filled.Person, bottomBarEnabled = true),
    Settings("settings"),
    MyArticles("myArticles?tab={tab}"),
    Search("search?query={query}"),
    Detail("detail?itemId={itemId}"),
    User("user?userId={userId}"),
}
