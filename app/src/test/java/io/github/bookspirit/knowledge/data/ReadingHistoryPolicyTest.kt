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
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class ReadingHistoryPolicyTest {
    private fun entry(id: String, viewed: Long = id.toLongOrNull() ?: 0) =
        ReadingHistoryEntry(id = id, title = "Article $id", viewedAt = viewed)

    @Test
    fun `new entry becomes most recent and duplicate article moves instead of duplicating`() {
        val first = ReadingHistoryStore.entriesWithRecentFirst(listOf(entry("a", 1), entry("b", 2)), entry("c", 3))
        assertEquals(listOf("c", "a", "b"), first.map { it.id })
        val revisited = ReadingHistoryStore.entriesWithRecentFirst(first, entry("b", 4))
        assertEquals(listOf("b", "c", "a"), revisited.map { it.id })
        assertEquals(3, revisited.map { it.id }.distinct().size)
        assertEquals(4, revisited.first().viewedAt)
    }

    @Test
    fun `history stays within configured limit`() {
        assertEquals(
            listOf("d", "a", "b"),
            ReadingHistoryStore.entriesWithRecentFirst(listOf(entry("a"), entry("b"), entry("c")), entry("d"), limit = 3).map { it.id },
        )
    }

    @Test
    fun `invalid identity is not inserted and malformed existing entries are removed`() {
        val result = ReadingHistoryStore.entriesWithRecentFirst(listOf(entry("a"), entry(""), entry("a")), entry(""))
        assertEquals(listOf("a"), result.map { it.id })
    }

    @Test
    fun `history retention limit must be positive`() {
        assertThrows(IllegalArgumentException::class.java) {
            ReadingHistoryStore.entriesWithRecentFirst(emptyList(), entry("a"), limit = 0)
        }
    }

}
