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

package io.github.bookspirit.knowledge.navigation

import java.net.URI

data class QiitaArticleLink(val itemId: String)

/** Accept only canonical public Qiita article URLs; never treat arbitrary shared text as a URL. */

object QiitaArticleLinkParser {
    private val itemIdPattern = Regex("[0-9a-fA-F]{20}")
    private val sharedUrlPattern = Regex("https://[^\\s<>\"']+")

    fun parseUrl(raw: String?): QiitaArticleLink? {
        if (raw.isNullOrBlank() || raw.length > MAX_URL_LENGTH) return null
        val uri = runCatching { URI(raw.trim()) }.getOrNull() ?: return null
        if (!uri.scheme.equals("https", ignoreCase = true) ||
            uri.host?.equals(QIITA_HOST, ignoreCase = true) != true ||
            uri.rawUserInfo != null ||
            (uri.port != -1 && uri.port != 443)
        ) return null
        val segments = uri.path.split('/').filter(String::isNotEmpty)
        if (segments.size != 3 || segments[0].isBlank() || segments[1] != "items") return null
        val id = segments[2]
        if (!itemIdPattern.matches(id)) return null
        return QiitaArticleLink(id.lowercase())
    }

    fun parseSharedText(text: String?): QiitaArticleLink? {
        if (text.isNullOrBlank() || text.length > MAX_SHARED_TEXT_LENGTH) return null
        return sharedUrlPattern.findAll(text)
            .map { candidate -> candidate.value.trimEnd(*TRAILING_PUNCTUATION) }
            .firstNotNullOfOrNull(::parseUrl)
    }

    private const val QIITA_HOST = "qiita.com"
    private const val MAX_URL_LENGTH = 2048
    private const val MAX_SHARED_TEXT_LENGTH = 16 * 1024
    private val TRAILING_PUNCTUATION = charArrayOf('.', ',', ';', ':', '!', '?', ')', ']', '}')
}
