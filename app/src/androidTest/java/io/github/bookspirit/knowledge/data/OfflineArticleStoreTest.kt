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

class OfflineArticleStoreTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val directory get() = File(context.filesDir, OfflineArticleStore.DIRECTORY_NAME)
    private fun store(maxEntries: Int = 20, maxBytes: Long = 50L * 1024 * 1024, maxItemBytes: Long = 8L * 1024 * 1024) =
        OfflineArticleStore(context, QiitaApiClient.createMoshi(), maxEntries, maxBytes, maxItemBytes)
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
}
