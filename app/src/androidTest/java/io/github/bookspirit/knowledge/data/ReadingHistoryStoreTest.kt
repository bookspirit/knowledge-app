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
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class ReadingHistoryStoreTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val prefs get() = context.getSharedPreferences(ReadingHistoryStore.PREFS_NAME, 0)

    @Before @After
    fun clearHistory() { prefs.edit().clear().commit() }

    @Test
    fun recordsOnlyMinimalPublicMetadataAndPersistsAcrossStoreInstances() {
        val store = ReadingHistoryStore(context, QiitaApiClient.createMoshi())
        store.record(
            QiitaItem(
                id = "a1", title = "Public article", body = "PRIVATE BODY MUST NOT PERSIST",
                url = "https://qiita.com/author/items/a1", user = QiitaUser(id = "author", name = "Reader"),
            ),
            1234L,
        )
        val raw = prefs.getString(ReadingHistoryStore.KEY_ENTRIES, "").orEmpty()
        assertTrue(raw.contains("Public article"))
        assertTrue(raw.contains("author"))
        assertFalse(raw.contains("PRIVATE BODY"))
        assertFalse(raw.contains("body"))
        assertFalse(raw.contains("token"))
        assertEquals(store.entries.value, ReadingHistoryStore(context, QiitaApiClient.createMoshi()).entries.value)
    }

    @Test
    fun privateBlankAndInvalidTimestampItemsAreIgnored() {
        val store = ReadingHistoryStore(context, QiitaApiClient.createMoshi())
        store.record(QiitaItem(id = "private", private = true), 1L)
        store.record(QiitaItem(id = ""), 2L)
        store.record(QiitaItem(id = "negative-time"), -1L)
        assertTrue(store.entries.value.isEmpty())
    }

    @Test
    fun revisitingMovesArticleToFrontWithoutAddingDuplicate() {
        val store = ReadingHistoryStore(context, QiitaApiClient.createMoshi())
        store.record(QiitaItem(id = "a", title = "A"), 1)
        store.record(QiitaItem(id = "b", title = "B"), 2)
        store.record(QiitaItem(id = "a", title = "A revisited"), 3)
        assertEquals(listOf("a", "b"), store.entries.value.map { it.id })
        assertEquals("A revisited", store.entries.value.first().title)
        assertEquals(3L, store.entries.value.first().viewedAt)
    }

    @Test
    fun removeOnlyRemovesTheSelectedLocalEntryAndClearIsIdempotent() {
        val store = ReadingHistoryStore(context, QiitaApiClient.createMoshi())
        store.record(QiitaItem(id = "a"), 1)
        store.record(QiitaItem(id = "b"), 2)
        store.remove("a")
        store.remove("missing")
        assertEquals(listOf("b"), store.entries.value.map { it.id })
        store.clear()
        store.clear()
        assertTrue(store.entries.value.isEmpty())
        assertNull(prefs.getString(ReadingHistoryStore.KEY_ENTRIES, null))
    }

    @Test
    fun corruptedStorageRecoversToAnEmptyHistory() {
        prefs.edit().putString(ReadingHistoryStore.KEY_ENTRIES, "{ definitely not json").commit()
        val store = ReadingHistoryStore(context, QiitaApiClient.createMoshi())
        assertTrue(store.entries.value.isEmpty())
    }

    @Test
    fun publicArticleWithNonQiitaLinkDoesNotPersistThatLink() {
        val store = ReadingHistoryStore(context, QiitaApiClient.createMoshi())
        store.record(QiitaItem(id = "a", url = "https://example.com/private"), 1)
        assertNull(store.entries.value.single().url)
    }

    @Test
    fun readingPositionPersistsWithoutChangingHistoryRecency() {
        val store = ReadingHistoryStore(context, QiitaApiClient.createMoshi())
        store.record(QiitaItem(id = "a"), 10)
        store.record(QiitaItem(id = "b"), 20)
        store.updatePosition("a", 7, 125)
        assertEquals(listOf("b", "a"), store.entries.value.map { it.id })
        assertEquals(ReadingHistoryEntry("a", viewedAt = 10, positionIndex = 7, positionOffset = 125), store.entries.value.last())
        val reloaded = ReadingHistoryStore(context, QiitaApiClient.createMoshi())
        assertEquals(7, reloaded.entries.value.last().positionIndex)
        assertEquals(125, reloaded.entries.value.last().positionOffset)
    }

    @Test
    fun readingPositionRequiresAnExistingEntryAndNonNegativeValues() {
        val store = ReadingHistoryStore(context, QiitaApiClient.createMoshi())
        store.record(QiitaItem(id = "a"), 10)
        store.updatePosition("missing", 5, 5)
        store.updatePosition("a", -1, 5)
        store.updatePosition("a", 5, -1)
        assertEquals(ReadingHistoryEntry("a", viewedAt = 10), store.entries.value.single())
    }
}
