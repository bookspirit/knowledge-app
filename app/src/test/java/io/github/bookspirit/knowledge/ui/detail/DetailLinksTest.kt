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
