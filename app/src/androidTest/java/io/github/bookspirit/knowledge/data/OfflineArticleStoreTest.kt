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

import androidx.test.platform.app.InstrumentationRegistry
import io.github.bookspirit.knowledge.qiita.QiitaApiClient
import io.github.bookspirit.knowledge.qiita.QiitaItem
import io.github.bookspirit.knowledge.qiita.QiitaUser
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.io.File
import android.graphics.Bitmap
import java.io.ByteArrayOutputStream
import coil3.ImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult

class OfflineArticleStoreTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val directory get() = File(context.filesDir, OfflineArticleStore.DIRECTORY_NAME)
    private fun store(
        maxEntries: Int = 20,
        maxBytes: Long = 50L * 1024 * 1024,
        maxItemBytes: Long = 8L * 1024 * 1024,
        imageDownloader: suspend (String, Long) -> OfflineImageDownload? = { _, _ -> null },
    ) = OfflineArticleStore(
        context,
        QiitaApiClient.createMoshi(),
        maxEntries,
        maxBytes,
        maxItemBytes,
        imageDownloader = imageDownloader,
    )
    private fun item(id: String, body: String = "# Public") = QiitaItem(
        id = id,
        title = "Article $id",
        body = body,
        url = "https://qiita.com/author/items/$id",
        createdAt = "2026-11-16T10:00:00+00:00",
        user = QiitaUser(id = "author", name = "Author"),
    )

    @Before @After
    fun clearCache() { directory.deleteRecursively() }

    @Test
    fun savesPublicArticleAndLoadsItAfterRecreatingStore() = runBlocking {
        val cache = store()
        assertEquals(OfflineSaveResult.Saved, cache.save(item("abc"), savedAt = 100L))
        val file = directory.listFiles()?.single()
        assertNotNull(file)
        assertFalse(file!!.name.contains("abc"))
        val reopened = store()
        reopened.refreshIndex()
        val entry = reopened.entries.value.single()
        assertEquals("abc", entry.id)
        assertEquals(100L, entry.savedAt)
        assertEquals("# Public", reopened.get("abc")?.body)
    }

    @Test
    fun rejectsPrivateUnsupportedBlankAndBodylessArticles() = runBlocking {
        val cache = store()
        assertEquals(OfflineSaveResult.PrivateArticle, cache.save(item("private").copy(private = true)))
        assertEquals(OfflineSaveResult.UnsupportedArticle, cache.save(item("outside").copy(url = "https://example.com/a")))
        assertEquals(OfflineSaveResult.UnsupportedArticle, cache.save(item("team").copy(url = "https://team.qiita.com/author/items/team")))
        assertEquals(OfflineSaveResult.Failed, cache.save(item("").copy(id = "")))
        assertEquals(OfflineSaveResult.MissingBody, cache.save(item("empty").copy(body = " ")))
        assertTrue(cache.entries.value.isEmpty())
    }

    @Test
    fun refusesSingleArticlesLargerThanConfiguredLimit() = runBlocking {
        val cache = store(maxBytes = 1000, maxItemBytes = 180)
        assertEquals(OfflineSaveResult.ItemTooLarge, cache.save(item("big", "x".repeat(500))))
        assertTrue(cache.entries.value.isEmpty())
    }

    @Test
    fun cacheQuotaNeverSilentlyEvictsAnOlderArticle() = runBlocking {
        val cache = store(maxEntries = 1)
        assertEquals(OfflineSaveResult.Saved, cache.save(item("first"), savedAt = 1))
        assertEquals(OfflineSaveResult.LimitReached, cache.save(item("second"), savedAt = 2))
        assertEquals(listOf("first"), cache.entries.value.map { it.id })
        assertEquals("# Public", cache.get("first")?.body)
        assertNull(cache.get("second"))
    }

    @Test
    fun totalByteQuotaCanBeReachedBeforeEntryLimit() = runBlocking {
        val first = item("first", "x".repeat(100))
        val second = item("second", "y".repeat(180))
        val adapter = QiitaApiClient.createMoshi().adapter(OfflineArticlePayload::class.java)
        val firstSize = adapter.toJson(OfflineArticlePayload(first, 1)).toByteArray().size
        val secondSize = adapter.toJson(OfflineArticlePayload(second, 2)).toByteArray().size
        val totalLimit = (firstSize + secondSize - 1).toLong()
        val cache = store(maxEntries = 10, maxBytes = totalLimit, maxItemBytes = totalLimit)
        assertEquals(OfflineSaveResult.Saved, cache.save(first, savedAt = 1))
        assertEquals(OfflineSaveResult.LimitReached, cache.save(second, savedAt = 2))
        assertEquals(listOf("first"), cache.entries.value.map { it.id })
    }

    @Test
    fun removeClearAndRefreshAreIdempotent() = runBlocking {
        val cache = store()
        cache.save(item("a"))
        cache.save(item("b"))
        cache.remove("a")
        cache.remove("missing")
        cache.refreshIndex()
        assertEquals(listOf("b"), cache.entries.value.map { it.id })
        cache.clear()
        cache.clear()
        cache.refreshIndex()
        assertTrue(cache.entries.value.isEmpty())
    }

    @Test
    fun corruptCacheFilesAreRemovedAndNeverOpened() = runBlocking {
        directory.mkdirs()
        File(directory, "broken.json").writeText("{ not json")
        val cache = store()
        cache.refreshIndex()
        assertTrue(cache.entries.value.isEmpty())
        assertFalse(File(directory, "broken.json").exists())
    }

    @Test
    fun removeByHashOnlyAffectsTheRequestedArticle() = runBlocking {
        val cache = store()
        cache.save(item("same-title-a").copy(title = "Same"))
        cache.save(item("same-title-b").copy(title = "Same"))
        cache.remove("same-title-a")
        assertEquals(listOf("same-title-b"), cache.entries.value.map { it.id })
    }

    @Test
    fun savesMarkdownImagesAndRewritesThemToLocalFilesForOfflineReads() = runBlocking {
        val imageUrl = "https://images.example.com/diagram.png"
        val png = ByteArrayOutputStream().use { output ->
            val bitmap = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
            bitmap.recycle()
            output.toByteArray()
        }
        val cache = store(
            imageDownloader = { url, maxBytes ->
                assertEquals(imageUrl, url)
                assertTrue(maxBytes > 0)
                OfflineImageDownload(png, "png")
            },
        )
        val article = item("with-image", "![diagram]($imageUrl)")

        assertEquals(OfflineSaveResult.Saved, cache.save(article))
        val entry = cache.entries.value.single()
        assertEquals(1, entry.imageCount)
        assertTrue(entry.sizeBytes > 4)
        val offline = store().get("with-image")
        assertTrue(offline?.body.orEmpty().contains("![diagram](file:"))
        assertFalse(offline?.body.orEmpty().contains(imageUrl))
        val localUrl = offline!!.body!!.substringAfter("![diagram](").substringBefore(')')
        val loader = ImageLoader.Builder(context).build()
        try {
            val loaded = loader.execute(ImageRequest.Builder(context).data(localUrl).build())
            assertTrue("Coil must decode the cached local file without networking", loaded is SuccessResult)
        } finally {
            loader.shutdown()
        }

        cache.remove("with-image")
        assertTrue(directory.listFiles().orEmpty().isEmpty())
    }

    @Test
    fun articleIsSavedWithPartialWarningWhenSomeImageDownloadsFail() = runBlocking {
        val cache = store(
            imageDownloader = { url, _ ->
                if (url.endsWith("good.png")) OfflineImageDownload(byteArrayOf(7, 8), "png") else null
            },
        )
        val body = """
            ![good](https://images.example.com/good.png)
            ![missing](https://images.example.com/missing.png)
        """.trimIndent()

        assertEquals(OfflineSaveResult.SavedWithMissingImages, cache.save(item("partial", body)))
        assertEquals(1, cache.entries.value.single().imageCount)
        val offline = cache.get("partial")?.body.orEmpty()
        assertTrue(offline.contains("file:"))
        assertTrue(offline.contains("https://images.example.com/missing.png"))
    }

    @Test
    fun oversizedImageIsSkippedWithoutLosingArticleOrExceedingQuota() = runBlocking {
        val cache = store(maxBytes = 2000, maxItemBytes = 2000, imageDownloader = { _, limit ->
            OfflineImageDownload(ByteArray(limit.toInt() + 1), "png")
        })
        assertEquals(OfflineSaveResult.SavedWithMissingImages, cache.save(item("large-image", "![x](https://img.example/x.png)")))
        assertEquals(0, cache.entries.value.single().imageCount)
        assertTrue(cache.entries.value.single().sizeBytes <= 2000)
        assertNotNull(cache.get("large-image"))
    }

    @Test
    fun imageCountCapReportsPartialAndClearRemovesAllImages() = runBlocking {
        var requests = 0
        val cache = store(imageDownloader = { _, _ ->
            requests++
            OfflineImageDownload(byteArrayOf(1), "png")
        })
        val body = (1..21).joinToString("\n") { "![x](https://img.example/$it.png)" }
        assertEquals(OfflineSaveResult.SavedWithMissingImages, cache.save(item("many", body)))
        assertEquals(20, requests)
        assertEquals(20, cache.entries.value.single().imageCount)
        cache.clear()
        assertFalse(directory.exists())
    }

    @Test
    fun missingImageRetainsReadableMarkdownAndOrphanDirectoriesAreCleaned() = runBlocking {
        val cache = store(imageDownloader = { _, _ -> OfflineImageDownload(byteArrayOf(1), "png") })
        val body = "![x](https://img.example/x.png)"
        cache.save(item("missing-image", body))
        directory.listFiles()!!.single { it.isDirectory }.listFiles()!!.single().delete()
        val orphan = File(directory, "orphan.images").apply { mkdir() }
        File(orphan, "orphan.png").writeBytes(byteArrayOf(1))
        cache.refreshIndex()
        assertFalse(orphan.exists())
        assertEquals(0, cache.entries.value.single().imageCount)
        assertEquals(body, cache.get("missing-image")?.body)
    }
}
