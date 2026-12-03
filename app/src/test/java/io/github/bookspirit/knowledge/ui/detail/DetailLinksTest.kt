package io.github.bookspirit.knowledge.ui.detail

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DetailLinksTest {
    @Test
    fun `canonical Qiita article URLs open inside the app`() {
        val id = "0123456789abcdefabcd"
        assertEquals(DetailLinkTarget.Article(id), resolveDetailLink("https://qiita.com/alice/items/$id"))
        assertEquals(DetailLinkTarget.Article(id), resolveDetailLink("https://qiita.com/alice/items/$id?utm_source=feed"))
        assertEquals(DetailLinkTarget.Article(id), resolveDetailLink("https://qiita.com/alice/items/$id#section"))
        assertEquals(DetailLinkTarget.Article(id), resolveDetailLink("/alice/items/$id"))
        assertEquals(DetailLinkTarget.Article(id), resolveDetailLink("//qiita.com/alice/items/$id"))
    }

    @Test
    fun `non-article and unsafe links stay external`() {
        val external = listOf(
            "https://qiita.com/alice",
            "https://qiita.com/tags/Kotlin",
            "https://qiita.com/search?q=Compose",
            "https://example.com/alice/items/0123456789abcdefabcd",
            "http://qiita.com/alice/items/0123456789abcdefabcd",
            "https://qiita.com.evil.example/alice/items/0123456789abcdefabcd",
            "https://qiita.com:8443/alice/items/0123456789abcdefabcd",
            "https://qiita.com/alice/items/not-an-item-id",
            "mailto:someone@example.com",
            "not a url",
        )
        external.forEach { url ->
            assertEquals(DetailLinkTarget.External(url), resolveDetailLink(url), url)
        }
        assertEquals(
            DetailLinkTarget.External("https://qiita.com/tags/Kotlin"),
            resolveDetailLink("/tags/Kotlin"),
        )
        assertEquals(
            DetailLinkTarget.External("https://example.com/article"),
            resolveDetailLink("//example.com/article"),
        )
    }
}
