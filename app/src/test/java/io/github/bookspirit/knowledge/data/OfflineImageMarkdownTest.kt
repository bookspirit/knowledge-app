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

package io.github.bookspirit.knowledge.data

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.net.InetAddress

class OfflineImageMarkdownTest {
    @Test
    fun `extracts distinct Markdown image URLs and ignores non-HTTPS or malformed targets`() {
        val markdown = """
            ![one](https://images.example.com/a.png)
            ![duplicate](<https://images.example.com/a.png>)
            ![two](http://images.example.com/b.png)
            ![three](file:///sdcard/secret.png)
            [not an image](https://images.example.com/link)
        """.trimIndent()

        assertEquals(
            listOf("https://images.example.com/a.png"),
            OfflineImageMarkdown.urls(markdown),
        )
    }

    @Test
    fun `replaces only cached image targets and keeps surrounding Markdown`() {
        val markdown = "Before ![alt](https://img.example/a.png \"caption\") after"
        val replaced = OfflineImageMarkdown.replaceWithLocalFiles(
            markdown,
            listOf(
                OfflineCachedImage(
                    remoteUrl = "https://img.example/a.png",
                    relativePath = "file:///data/user/0/app/files/image.png",
                    sizeBytes = 123,
                ),
            ),
        )

        assertEquals(
            "Before ![alt](file:///data/user/0/app/files/image.png \"caption\") after",
            replaced,
        )
        assertTrue(replaced.startsWith("Before "))
        assertTrue(replaced.endsWith(" after"))
    }

    @Test
    fun `rejects unsafe URL schemes credentials local hosts and explicit ports`() {
        listOf(
            "http://images.example.com/a.png",
            "file:///etc/passwd",
            "https://localhost/a.png",
            "https://printer.local/a.png",
            "https://user:pass@images.example.com/a.png",
            "https://192.168.1.2/a.png",
            "https://images.example.com:8443/a.png",
        ).forEach { assertFalse(OfflineImageMarkdown.isSafeHttpsUrl(it), it) }
        assertTrue(OfflineImageMarkdown.isSafeHttpsUrl("https://images.example.com/a.png"))
        assertTrue(OfflineImageMarkdown.isSafeHttpsUrl("https://images.example.com:443/a.png"))
    }

    @Test
    fun `image cache names are opaque hashes with controlled extensions`() {
        val first = OfflineImageMarkdown.fileNameFor("https://img.example/a.png", "png")
        val second = OfflineImageMarkdown.fileNameFor("https://img.example/b.png", "png")
        assertTrue(first.matches(Regex("[0-9a-f]{64}\\.png")))
        assertFalse(first.contains("a.png"))
        assertFalse(first == second)
    }

    @Test
    fun `uses Markdown syntax instead of downloading code examples and supports references`() {
        val markdown = """
            ```markdown
            ![example](https://img.example/not-an-image.png)
            ```
            `![example](https://img.example/inline.png)`
            ![reference][pic]
            [ordinary link][pic]

            [pic]: https://img.example/a.png
        """.trimIndent()
        assertEquals(listOf("https://img.example/a.png"), OfflineImageMarkdown.urls(markdown))
        val result = OfflineImageMarkdown.replaceWithLocalFiles(markdown, listOf(
            OfflineCachedImage("https://img.example/a.png", "file:///data/app/a.png", 4),
        ))
        assertTrue(result.contains("![reference](<file:///data/app/a.png>)"))
        assertTrue(result.contains("[ordinary link][pic]"))
        assertTrue(result.contains("[pic]: https://img.example/a.png"))
    }

    @Test
    fun `download DNS policy rejects internal IPv4 and IPv6 destinations`() {
        listOf("127.0.0.1", "10.1.1.1", "192.168.1.2", "169.254.169.254", "100.64.0.1", "::1", "fc00::1", "fe80::1")
            .forEach { assertFalse(isPublicImageAddress(InetAddress.getByName(it)), it) }
        assertTrue(isPublicImageAddress(InetAddress.getByName("8.8.8.8")))
    }
}
