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

package io.github.bookspirit.knowledge.qiita

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PagingListTest {

    @Test
    fun `loads and appends pages until exhausted`() = runTest {
        val pages = mapOf(
            1 to listOf("a", "b"),
            2 to listOf("c", "d"),
            3 to emptyList<String>(),
        )
        val paging = PagingList<String>(this, perPage = 2)

        paging.start { page -> ApiResult.Success(pages[page].orEmpty()) }
        advanceUntilIdle()
        assertEquals(listOf("a", "b"), paging.state.value.items)
        assertTrue(paging.state.value.hasMore)

        paging.loadMore()
        advanceUntilIdle()
        assertEquals(listOf("a", "b", "c", "d"), paging.state.value.items)
        assertTrue(paging.state.value.hasMore)

        paging.loadMore()
        advanceUntilIdle()
        assertEquals(listOf("a", "b", "c", "d"), paging.state.value.items)
        assertFalse(paging.state.value.hasMore)
    }

    @Test
    fun `paging failure keeps loaded items`() = runTest {
        var failNext = false
        val paging = PagingList<String>(this, perPage = 2)

        paging.start {
            if (failNext) ApiResult.Failure("boom") else ApiResult.Success(listOf("a", "b"))
        }
        advanceUntilIdle()

        failNext = true
        paging.loadMore()
        advanceUntilIdle()

        assertEquals(listOf("a", "b"), paging.state.value.items)
        assertEquals("boom", paging.state.value.error)
        assertFalse(paging.state.value.loadingMore)
    }

    @Test
    fun `refresh replaces the list and keeps old items while running`() = runTest {
        var version = 1
        val paging = PagingList<String>(this, perPage = 2)
        paging.start { ApiResult.Success(listOf("old-$version", "page-$version")) }
        advanceUntilIdle()

        version = 2
        paging.refresh()
        assertTrue(paging.state.value.refreshing)
        assertEquals(listOf("old-1", "page-1"), paging.state.value.items)

        advanceUntilIdle()
        assertEquals(listOf("old-2", "page-2"), paging.state.value.items)
        assertFalse(paging.state.value.refreshing)
    }

    @Test
    fun `refresh failure retries page one instead of appending the next page`() = runTest {
        var fail = false
        val requested = mutableListOf<Int>()
        val paging = PagingList<String>(this, perPage = 2)
        paging.start { page ->
            requested += page
            if (fail) ApiResult.Failure("offline") else ApiResult.Success(listOf("a", "b"))
        }
        advanceUntilIdle()
        fail = true
        paging.refresh()
        advanceUntilIdle()
        paging.loadMore()
        advanceUntilIdle()
        assertEquals(listOf(1, 1), requested)
        fail = false
        paging.retry()
        advanceUntilIdle()
        assertEquals(listOf(1, 1, 1), requested)
        assertEquals("", paging.state.value.error)
        assertEquals(listOf("a", "b"), paging.state.value.items)
    }

    @Test
    fun `local edits and deletions preserve paging state`() = runTest {
        val paging = PagingList<String>(this, perPage = 2)
        paging.start { ApiResult.Success(listOf("a", "b")) }
        advanceUntilIdle()
        paging.updateItems({ it == "a" }) { "edited" }
        paging.removeItems { it == "b" }
        assertEquals(listOf("edited"), paging.state.value.items)
        assertTrue(paging.state.value.hasMore)
    }

    @Test
    fun `does not request beyond the API page limit`() = runTest {
        val requested = mutableListOf<Int>()
        val paging = PagingList<Int>(this, perPage = 1)
        paging.start { page -> requested += page; ApiResult.Success(listOf(page)) }
        advanceUntilIdle()
        repeat(110) {
            paging.loadMore()
            advanceUntilIdle()
        }
        assertEquals((1..100).toList(), requested)
        assertFalse(paging.state.value.hasMore)
    }

    @Test
    fun `unpaged endpoints stop after a single full response`() = runTest {
        var calls = 0
        val paging = PagingList<Int>(this, perPage = 2, maxPages = 1)
        paging.start { calls++; ApiResult.Success(listOf(1, 2)) }
        advanceUntilIdle()
        paging.loadMore()
        advanceUntilIdle()
        assertEquals(1, calls)
        assertFalse(paging.state.value.hasMore)
    }

    @Test
    fun `overlapping pages update repeated IDs without duplicate rows`() = runTest {
        val first = QiitaItem(id = "a", title = "old")
        val repeated = first.copy(title = "updated")
        val paging = PagingList<QiitaItem>(this, perPage = 2, itemKey = { it.id })
        paging.start { page ->
            ApiResult.Success(if (page == 1) listOf(first, QiitaItem(id = "b")) else listOf(repeated, QiitaItem(id = "c")))
        }
        advanceUntilIdle()
        paging.loadMore()
        advanceUntilIdle()
        assertEquals(listOf("a", "b", "c"), paging.state.value.items.map { it.id })
        assertEquals("updated", paging.state.value.items.first().title)
        // Pagination depends on the raw server page, not the deduplicated size.
        assertTrue(paging.state.value.hasMore)
    }

    @Test
    fun `refresh and prepend deduplicate known IDs but preserve unknown IDs`() = runTest {
        val paging = PagingList<QiitaItem>(this, itemKey = { it.id.takeIf(String::isNotBlank) })
        paging.start { ApiResult.Success(listOf(QiitaItem(id = "a"), QiitaItem(id = "a"), QiitaItem(), QiitaItem())) }
        advanceUntilIdle()
        assertEquals(3, paging.state.value.items.size)
        paging.prepend(QiitaItem(id = "a", title = "new"))
        assertEquals(3, paging.state.value.items.size)
        assertEquals("new", paging.state.value.items.first().title)
        paging.refresh()
        advanceUntilIdle()
        assertEquals(3, paging.state.value.items.size)
    }
}
