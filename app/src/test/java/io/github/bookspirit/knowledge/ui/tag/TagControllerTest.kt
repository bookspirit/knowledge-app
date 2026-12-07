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
class TagControllerTest {
    private fun signedIn(id: String = "me") = SessionState.LoggedIn(QiitaUser(id = id))

    @Test
    fun `guests browse metadata and articles without checking membership or writing`() = runTest {
        val source = FakeTagSource()
        val controller = TagController(backgroundScope, source, MutableStateFlow(SessionState.LoggedOut), "not found")
        controller.load("C++")
        runCurrent()
        controller.toggleFollow()
        runCurrent()
        assertEquals("C++", controller.state.value.tag?.id)
        assertEquals("C++-1", controller.articlesState.value.items.first().id)
        assertTrue(source.statusCalls.isEmpty())
        assertTrue(source.writes.isEmpty())
    }

    @Test
    fun `unknown or failed status cannot issue a write and can be retried`() = runTest {
        val source = FakeTagSource().apply { status = { ApiResult.Failure("offline") } }
        val controller = TagController(backgroundScope, source, MutableStateFlow(signedIn()), "not found")
        controller.load("Kotlin")
        controller.toggleFollow()
        runCurrent()
        assertNull(controller.state.value.following)
        assertEquals("offline", controller.state.value.followError)
        assertTrue(controller.articlesState.value.items.isNotEmpty())
        controller.toggleFollow()
        runCurrent()
        assertTrue(source.writes.isEmpty())
        source.status = { ApiResult.Success(true) }
        controller.checkFollowing()
        runCurrent()
        assertEquals(true, controller.state.value.following)
        assertEquals("", controller.state.value.followError)
    }

    @Test
    fun `follow is optimistic and ignores duplicate clicks and refresh while pending`() = runTest {
        val pending = CompletableDeferred<ApiResult<Unit>>()
        val source = FakeTagSource().apply { write = { _, _ -> pending.await() } }
        val controller = TagController(backgroundScope, source, MutableStateFlow(signedIn()), "not found")
        controller.load("Kotlin")
        runCurrent()
        controller.toggleFollow()
        assertEquals(true, controller.state.value.following)
        assertEquals(6, controller.state.value.tag?.followersCount)
        controller.toggleFollow()
        controller.refresh()
        runCurrent()
        assertEquals(listOf("Kotlin" to true), source.writes)
        assertEquals(1, source.metadataCalls.size)
        assertTrue(controller.state.value.followPending)
        pending.complete(ApiResult.Success(Unit))
        runCurrent()
        assertFalse(controller.state.value.followPending)
    }

    @Test
    fun `failed mutation rolls back membership and exact follower count`() = runTest {
        val source = FakeTagSource().apply { write = { _, _ -> ApiResult.Failure("forbidden", code = 403) } }
        val controller = TagController(backgroundScope, source, MutableStateFlow(signedIn()), "not found")
        controller.load("Kotlin")
        runCurrent()
        controller.toggleFollow()
        runCurrent()
        assertEquals(false, controller.state.value.following)
        assertEquals(5, controller.state.value.tag?.followersCount)
        assertEquals("forbidden", controller.state.value.followError)
        assertFalse(controller.state.value.followPending)
    }

    @Test
    fun `follow then unfollow restores the count and uses distinct actions`() = runTest {
        val source = FakeTagSource()
        val controller = TagController(backgroundScope, source, MutableStateFlow(signedIn()), "not found")
        controller.load("Kotlin")
        runCurrent()
        controller.toggleFollow()
        runCurrent()
        controller.toggleFollow()
        runCurrent()
        assertEquals(listOf("Kotlin" to true, "Kotlin" to false), source.writes)
        assertEquals(false, controller.state.value.following)
        assertEquals(5, controller.state.value.tag?.followersCount)
    }

    @Test
    fun `logout cancels pending write and ignores a non-cancellable response`() = runTest {
        val pending = CompletableDeferred<ApiResult<Unit>>()
        val sessions = MutableStateFlow<SessionState>(signedIn())
        val source = FakeTagSource().apply { write = { _, _ -> withContext(NonCancellable) { pending.await() } } }
        val controller = TagController(backgroundScope, source, sessions, "not found")
        controller.load("Kotlin")
        runCurrent()
        controller.toggleFollow()
        runCurrent()
        sessions.value = SessionState.LoggedOut
        runCurrent()
        pending.complete(ApiResult.Success(Unit))
        runCurrent()
        assertNull(controller.state.value.accountId)
        assertNull(controller.state.value.following)
        assertFalse(controller.state.value.followPending)
        assertEquals(5, controller.state.value.tag?.followersCount)
    }

    @Test
    fun `switching accounts ignores old membership response`() = runTest {
        val pending = CompletableDeferred<ApiResult<Boolean>>()
        val sessions = MutableStateFlow<SessionState>(signedIn("first"))
        var calls = 0
        val source = FakeTagSource().apply { status = { if (++calls == 1) withContext(NonCancellable) { pending.await() } else ApiResult.Success(false) } }
        val controller = TagController(backgroundScope, source, sessions, "not found")
        controller.load("Kotlin")
        runCurrent()
        sessions.value = signedIn("second")
        runCurrent()
        pending.complete(ApiResult.Success(true))
        runCurrent()
        assertEquals("second", controller.state.value.accountId)
        assertEquals(false, controller.state.value.following)
        assertEquals(2, source.articleCalls.size)
    }

    @Test
    fun `switching tags ignores old metadata and reloads articles`() = runTest {
        val pending = CompletableDeferred<ApiResult<QiitaTagSummary>>()
        val source = FakeTagSource().apply { metadata = { if (it == "old") withContext(NonCancellable) { pending.await() } else ApiResult.Success(QiitaTagSummary(id = it)) } }
        val controller = TagController(backgroundScope, source, MutableStateFlow(SessionState.LoggedOut), "not found")
        controller.load("old")
        runCurrent()
        controller.load("new")
        runCurrent()
        pending.complete(ApiResult.Success(QiitaTagSummary(id = "old")))
        runCurrent()
        assertEquals("new", controller.state.value.tag?.id)
        assertEquals(listOf("new-1"), controller.articlesState.value.items.map { it.id })
    }

    @Test
    fun `blank tag routes show an error without network calls`() = runTest {
        val source = FakeTagSource()
        val controller = TagController(backgroundScope, source, MutableStateFlow(signedIn()), "not found")
        controller.load(" ")
        runCurrent()
        assertEquals("not found", controller.state.value.error)
        assertTrue(source.metadataCalls.isEmpty())
        assertTrue(source.articleCalls.isEmpty())
        assertTrue(source.statusCalls.isEmpty())
    }

    @Test
    fun `unauthorized response clears account state rather than leaving a pending action`() = runTest {
        val sessions = MutableStateFlow<SessionState>(signedIn())
        val source = FakeTagSource().apply {
            write = { _, _ -> sessions.value = SessionState.LoggedOut; ApiResult.Failure("expired", code = 401, unauthorized = true) }
        }
        val controller = TagController(backgroundScope, source, sessions, "not found")
        controller.load("Kotlin")
        runCurrent()
        controller.toggleFollow()
        runCurrent()
        assertNull(controller.state.value.accountId)
        assertNull(controller.state.value.following)
        assertFalse(controller.state.value.followPending)
    }

    @Test
    fun `unfollow never produces negative counts and failure retains zero`() = runTest {
        val source = FakeTagSource().apply {
            metadata = { ApiResult.Success(QiitaTagSummary(id = it, followersCount = 0)) }
            status = { ApiResult.Success(true) }
            write = { _, _ -> ApiResult.Failure("offline") }
        }
        val controller = TagController(backgroundScope, source, MutableStateFlow(signedIn()), "not found")
        controller.load("Kotlin")
        runCurrent()
        controller.toggleFollow()
        assertEquals(0, controller.state.value.tag?.followersCount)
        runCurrent()
        assertEquals(0, controller.state.value.tag?.followersCount)
        assertEquals(true, controller.state.value.following)
    }
}
