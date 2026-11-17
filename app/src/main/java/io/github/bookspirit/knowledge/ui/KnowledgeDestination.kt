package io.github.bookspirit.knowledge.ui

enum class KnowledgeDestination(val route: String) {
    Home("home"),
    Settings("settings"),
    Tag("tag?tagId={tagId}"),
    FollowedTags("followedTags"),
    ReadingHistory("readingHistory"),
    OfflineArticles("offlineArticles"),
    Drafts("drafts"),
    Editor("editor?draftId={draftId}&itemId={itemId}"),
    MyContent("myArticles?kind={kind}"),
    Connections("connections?userId={userId}&kind={kind}"),
    Search("search?query={query}"),
    Detail("detail?itemId={itemId}"),
    User("user?userId={userId}"),
}
