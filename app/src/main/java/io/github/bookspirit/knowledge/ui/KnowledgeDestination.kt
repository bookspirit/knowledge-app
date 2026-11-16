package io.github.bookspirit.knowledge.ui

enum class KnowledgeDestination(val route: String) {
    Home("home"),
    My("my"),
    Settings("settings"),
    MyArticles("myArticles?tab={tab}"),
    Connections("connections?userId={userId}&kind={kind}"),
    Search("search?query={query}"),
    Detail("detail?itemId={itemId}"),
    User("user?userId={userId}"),
}
