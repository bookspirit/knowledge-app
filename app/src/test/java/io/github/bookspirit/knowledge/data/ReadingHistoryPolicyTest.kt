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
