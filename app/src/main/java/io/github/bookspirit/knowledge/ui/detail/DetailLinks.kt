package io.github.bookspirit.knowledge.ui.detail

import io.github.bookspirit.knowledge.navigation.QiitaArticleLinkParser

internal sealed interface DetailLinkTarget {
    data class Article(val itemId: String) : DetailLinkTarget
    data class External(val url: String) : DetailLinkTarget
}

/**
 * Resolve Markdown links from the reader. Absolute and site-relative canonical Qiita
 * article URLs stay in the app; tags, users, search pages and other hosts go to the browser.
 */
internal fun resolveDetailLink(url: String): DetailLinkTarget {
    val normalized = when {
        url.startsWith("//") -> "https:$url"
        url.startsWith("/") -> "https://qiita.com$url"
        else -> url
    }
    val article = QiitaArticleLinkParser.parseUrl(normalized)
    return if (article != null) {
        DetailLinkTarget.Article(article.itemId)
    } else {
        DetailLinkTarget.External(normalized)
    }
}
