package io.github.bookspirit.knowledge.navigation

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class QiitaArticleLinkParserTest {
    private val id = "0123456789abcdefabcd"

    @Test
    fun `accepts canonical article and normalizes identifier case`() {
        assertEquals(QiitaArticleLink(id), QiitaArticleLinkParser.parseUrl("https://qiita.com/alice/items/$id"))
        assertEquals(QiitaArticleLink(id), QiitaArticleLinkParser.parseUrl("https://QIITA.com/alice/items/${id.uppercase()}/"))
    }

    @Test
    fun `strips harmless tracking query and fragment`() {
        assertEquals(QiitaArticleLink(id), QiitaArticleLinkParser.parseUrl("https://qiita.com/alice/items/$id?utm_source=share#section"))
    }

    @Test
    fun `accepts only standard HTTPS port`() {
        assertEquals(QiitaArticleLink(id), QiitaArticleLinkParser.parseUrl("https://qiita.com:443/alice/items/$id"))
        assertNull(QiitaArticleLinkParser.parseUrl("https://qiita.com:8443/alice/items/$id"))
    }

    @Test
    fun `rejects schemes host spoofing subdomains and userinfo`() {
        listOf(
            "http://qiita.com/alice/items/$id",
            "ftp://qiita.com/alice/items/$id",
            "https://qiita.com.evil.example/alice/items/$id",
            "https://team.qiita.com/alice/items/$id",
            "https://evil.example/qiita.com/alice/items/$id",
            "https://qiita.com@evil.example/alice/items/$id",
            "https://alice@qiita.com/alice/items/$id",
            "https:///alice/items/$id",
        ).forEach { assertNull(QiitaArticleLinkParser.parseUrl(it), it) }
    }

    @Test
    fun `rejects malformed route segments and non-schema identifiers`() {
        listOf(
            "https://qiita.com/alice",
            "https://qiita.com/alice/items",
            "https://qiita.com/a/b/items/$id",
            "https://qiita.com/alice/items/short",
            "https://qiita.com/alice/items/${id}x",
            "https://qiita.com/alice/items/$id/more",
        ).forEach { assertNull(QiitaArticleLinkParser.parseUrl(it), it) }
    }

    @Test
    fun `encoded separators cannot change route boundaries`() {
        assertNull(QiitaArticleLinkParser.parseUrl("https://qiita.com/alice%2Fitems/items/$id"))
        assertNull(QiitaArticleLinkParser.parseUrl("https://qiita.com/alice/items/$id%2Fother"))
    }

    @Test
    fun `rejects oversized URLs`() {
        assertNull(QiitaArticleLinkParser.parseUrl("https://qiita.com/${"a".repeat(2040)}/items/$id"))
    }

    @Test
    fun `shared text extracts only a canonical article and trims surrounding punctuation`() {
        assertEquals(
            QiitaArticleLink(id),
            QiitaArticleLinkParser.parseSharedText("Read this: (https://qiita.com/alice/items/$id). Thanks!"),
        )
        assertNull(QiitaArticleLinkParser.parseSharedText("https://qiita.com.evil.example/alice/items/$id"))
    }

    @Test
    fun `shared text can contain an unrelated link before a valid article`() {
        assertEquals(
            QiitaArticleLink(id),
            QiitaArticleLinkParser.parseSharedText("https://example.com/a then https://qiita.com/alice/items/$id"),
        )
        assertNull(QiitaArticleLinkParser.parseSharedText("nothing to import"))
    }

    @Test
    fun `rejects oversized shared text before scanning`() {
        assertNull(QiitaArticleLinkParser.parseSharedText("x".repeat(16 * 1024 + 1) + " https://qiita.com/alice/items/$id"))
    }
}
