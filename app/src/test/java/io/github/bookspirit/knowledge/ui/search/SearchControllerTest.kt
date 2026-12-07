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

package io.github.bookspirit.knowledge.ui.search

import io.github.bookspirit.knowledge.qiita.ApiResult
import io.github.bookspirit.knowledge.qiita.QiitaItem
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchControllerTest {
    @Test
    fun `invalid filters do not issue requests or change result query and history`() = runTest {
        val requests = mutableListOf<String>()
        val history = mutableListOf<String>()
        val controller = SearchController(backgroundScope, { _, query -> requests += query; ApiResult.Success(listOf(QiitaItem(id = query))) }, history::add)
        controller.start("Compose")
        runCurrent()
        assertFalse(controller.start("Ruby OR Rails", SearchFilters(tag = "Kotlin")))
        runCurrent()
        assertEquals(listOf("Compose"), requests)
        assertEquals(listOf("Compose"), history)
        assertEquals("Compose", controller.query.value)
        assertEquals("Compose", controller.state.value.items.first().id)
        assertTrue(controller.issues.value.isNotEmpty())
    }

    @Test
    fun `effective query is recorded and retained across pagination`() = runTest {
        val requests = mutableListOf<Pair<Int, String>>()
        val history = mutableListOf<String>()
        val controller = SearchController(backgroundScope, { page, query ->
            requests += page to query
            ApiResult.Success((1..20).map { QiitaItem(id = "$page-$it") })
        }, history::add)
        controller.start("Compose", SearchFilters(tag = "Kotlin"))
        runCurrent()
        controller.loadMore()
        runCurrent()
        assertEquals(listOf(1 to "Compose tag:Kotlin", 2 to "Compose tag:Kotlin"), requests)
        assertEquals(listOf("Compose tag:Kotlin"), history)
    }

    @Test
    fun `clearing filters submits original raw query without generated clauses`() = runTest {
        val requests = mutableListOf<String>()
        val controller = SearchController(backgroundScope, { _, query -> requests += query; ApiResult.Success(emptyList()) }, {})
        controller.start("title:Compose", SearchFilters(tag = "Kotlin"))
        runCurrent()
        controller.start("title:Compose", SearchFilters())
        runCurrent()
        assertEquals(listOf("title:Compose tag:Kotlin", "title:Compose"), requests)
    }

    @Test
    fun `empty query clears results without fetching a global feed or writing history`() = runTest {
        var requests = 0
        val history = mutableListOf<String>()
        val controller = SearchController(backgroundScope, { _, _ -> requests++; ApiResult.Success(listOf(QiitaItem(id = "a"))) }, history::add)
        controller.start("Compose")
        runCurrent()
        controller.start(" ")
        runCurrent()
        assertEquals(1, requests)
        assertEquals(listOf("Compose"), history)
        assertEquals("", controller.query.value)
        assertTrue(controller.state.value.items.isEmpty())
    }

    @Test
    fun `new query cancels stale transport even when cancellation is ignored`() = runTest {
        val pending = CompletableDeferred<ApiResult<List<QiitaItem>>>()
        val controller = SearchController(backgroundScope, { _, query ->
            if (query == "old") withContext(NonCancellable) { pending.await() } else ApiResult.Success(listOf(QiitaItem(id = "new")))
        }, {})
        controller.start("old")
        runCurrent()
        controller.start("new")
        runCurrent()
        pending.complete(ApiResult.Success(listOf(QiitaItem(id = "old"))))
        runCurrent()
        assertEquals("new", controller.query.value)
        assertEquals(listOf("new"), controller.state.value.items.map { it.id })
    }

    @Test
    fun `retry retains the effective query after a failure`() = runTest {
        var failed = true
        val requests = mutableListOf<String>()
        val controller = SearchController(backgroundScope, { _, query -> requests += query; if (failed) ApiResult.Failure("offline") else ApiResult.Success(emptyList()) }, {})
        controller.start("", SearchFilters(minStocks = "10"))
        runCurrent()
        failed = false
        controller.retry()
        runCurrent()
        assertEquals(listOf("stocks:>9", "stocks:>9"), requests)
        assertEquals("", controller.state.value.error)
    }

    @Test
    fun `repeated valid submission does not restart an already loaded query`() = runTest {
        var requests = 0
        val controller = SearchController(backgroundScope, { _, _ -> requests++; ApiResult.Success(listOf(QiitaItem(id = "a"))) }, {})
        controller.start("Compose")
        runCurrent()
        controller.start("Compose")
        runCurrent()
        assertEquals(1, requests)
    }
}
