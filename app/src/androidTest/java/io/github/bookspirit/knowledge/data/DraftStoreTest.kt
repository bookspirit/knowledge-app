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
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class DraftStoreTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val prefs get() = context.getSharedPreferences(DraftStore.PREFS_NAME, 0)
    private fun store(max: Int = 50) = DraftStore(context, QiitaApiClient.createMoshi(), max)

    @Before @After
    fun clearDrafts() { prefs.edit().clear().commit() }

    @Test
    fun draftsPersistAcrossStoreInstancesAndSortNewestFirst() {
        val first = store()
        first.upsert(ArticleDraft("a", "First", "Body", listOf("Android"), 100, private = true))
        first.upsert(ArticleDraft("b", "Second", "Body", listOf("Kotlin"), 200))
        val reopened = store()
        assertEquals(listOf("b", "a"), reopened.drafts.value.map { it.localId })
        assertEquals("First", reopened.get("a")?.title)
        assertTrue(reopened.get("a")?.private == true)
        assertFalse(reopened.get("b")?.private == true)
    }

    @Test
    fun updatingADraftMovesItToTheFrontWithoutDuplicating() {
        val store = store()
        store.upsert(ArticleDraft("a", "A", "Body", listOf("t"), 100))
        store.upsert(ArticleDraft("b", "B", "Body", listOf("t"), 200))
        store.upsert(ArticleDraft("a", "A2", "Body2", listOf("t2"), 300))
        assertEquals(listOf("a", "b"), store.drafts.value.map { it.localId })
        assertEquals("A2", store.drafts.value.first().title)
        assertEquals(2, store.drafts.value.size)
    }

    @Test
    fun blankIdGetsGeneratedAndBlankStoredEntriesAreDropped() {
        val store = store()
        val saved = store.upsert(ArticleDraft("", "T", "B", emptyList(), 1))
        assertNotNull(saved)
        assertTrue(saved!!.localId.isNotBlank())
        prefs.edit().putString(DraftStore.KEY_DRAFTS, """[{"localId":"","title":"x"}]""").commit()
        assertTrue(store().drafts.value.isEmpty())
    }

    @Test
    fun deletingRemovesOnlyThatDraftAndIsIdempotent() {
        val store = store()
        store.upsert(ArticleDraft("a", "A", "B", emptyList(), 1))
        store.upsert(ArticleDraft("b", "B", "B", emptyList(), 2))
        store.delete("a")
        store.delete("a")
        store.delete("")
        assertEquals(listOf("b"), store.drafts.value.map { it.localId })
    }

    @Test
    fun capRejectsNewDraftsButStillAllowsEditingExistingOnes() {
        val store = store(max = 2)
        assertNotNull(store.upsert(ArticleDraft("a", "A", "B", emptyList(), 1)))
        assertNotNull(store.upsert(ArticleDraft("b", "B", "B", emptyList(), 2)))
        assertNull(store.upsert(ArticleDraft("c", "C", "B", emptyList(), 3)))
        assertNotNull(store.upsert(ArticleDraft("a", "A2", "B", emptyList(), 4)))
        assertEquals(setOf("a", "b"), store.drafts.value.map { it.localId }.toSet())
    }

    @Test
    fun corruptedDraftStorageRecoversToEmpty() {
        prefs.edit().putString(DraftStore.KEY_DRAFTS, "{ not json").commit()
        assertTrue(store().drafts.value.isEmpty())
    }
}
