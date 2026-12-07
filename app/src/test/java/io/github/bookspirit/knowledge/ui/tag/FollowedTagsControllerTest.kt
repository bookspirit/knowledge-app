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

package io.github.bookspirit.knowledge.ui.tag

import io.github.bookspirit.knowledge.data.SessionState
import io.github.bookspirit.knowledge.qiita.ApiResult
import io.github.bookspirit.knowledge.qiita.QiitaTagSummary
import io.github.bookspirit.knowledge.qiita.QiitaUser
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FollowedTagsControllerTest {
    private fun signedIn(id: String = "me") = SessionState.LoggedIn(QiitaUser(id = id))

    @Test
    fun `guest makes no following tag requests`() = runTest {
        val source = FakeTagSource()
        val controller = FollowedTagsController(backgroundScope, source, MutableStateFlow(SessionState.LoggedOut))
        controller.refresh()
        controller.loadMore()
        runCurrent()
        assertTrue(source.listCalls.isEmpty())
    }

    @Test
    fun `logout clears the previous account list`() = runTest {
        val source = FakeTagSource()
        val sessions = MutableStateFlow<SessionState>(signedIn())
        val controller = FollowedTagsController(backgroundScope, source, sessions)
        runCurrent()
        assertEquals("me", controller.state.value.items.first().id)
        sessions.value = SessionState.LoggedOut
        runCurrent()
        assertTrue(controller.state.value.items.isEmpty())
        assertNull(controller.ownerId.value)
    }

    @Test
    fun `switching account rejects a late response from the old account`() = runTest {
        val pending = CompletableDeferred<ApiResult<List<QiitaTagSummary>>>()
        val source = FakeTagSource().apply {
            list = { user, _ -> if (user == "old") withContext(NonCancellable) { pending.await() } else ApiResult.Success(listOf(QiitaTagSummary(id = "new"))) }
        }
        val sessions = MutableStateFlow<SessionState>(signedIn("old"))
        val controller = FollowedTagsController(backgroundScope, source, sessions)
        runCurrent()
        sessions.value = signedIn("new")
        runCurrent()
        pending.complete(ApiResult.Success(listOf(QiitaTagSummary(id = "old"))))
        runCurrent()
        assertEquals("new", controller.ownerId.value)
        assertEquals(listOf("new"), controller.state.value.items.map { it.id })
    }

    @Test
    fun `return refresh removes unfollowed tags and refresh failure retries page one`() = runTest {
        val source = FakeTagSource()
        val controller = FollowedTagsController(backgroundScope, source, MutableStateFlow(signedIn()))
        runCurrent()
        source.list = { _, _ -> ApiResult.Failure("offline") }
        controller.refresh()
        runCurrent()
        assertEquals("me", controller.state.value.items.first().id)
        assertEquals("offline", controller.state.value.error)
        source.list = { _, _ -> ApiResult.Success(emptyList()) }
        controller.retry()
        runCurrent()
        assertTrue(controller.state.value.items.isEmpty())
        assertFalse(controller.state.value.hasMore)
        assertEquals(listOf("me" to 1, "me" to 1, "me" to 1), source.listCalls)
    }

    @Test
    fun `list deduplicates and appends without checking every tag membership`() = runTest {
        val source = FakeTagSource().apply {
            list = { _, page -> ApiResult.Success(if (page == 1) (1..20).map { QiitaTagSummary(id = "t$it") } else listOf(QiitaTagSummary(id = "t20"), QiitaTagSummary(id = "t21"))) }
        }
        val controller = FollowedTagsController(backgroundScope, source, MutableStateFlow(signedIn()))
        runCurrent()
        controller.loadMore()
        runCurrent()
        assertEquals(21, controller.state.value.items.size)
        assertFalse(controller.state.value.hasMore)
        assertTrue(source.statusCalls.isEmpty())
    }
}
