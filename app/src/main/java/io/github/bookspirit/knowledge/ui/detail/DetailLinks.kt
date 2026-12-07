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
