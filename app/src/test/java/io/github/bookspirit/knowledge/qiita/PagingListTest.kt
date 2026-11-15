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
}
