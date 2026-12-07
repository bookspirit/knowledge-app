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

package io.github.bookspirit.knowledge.ui.detail

import io.github.bookspirit.knowledge.qiita.ApiResult
import io.github.bookspirit.knowledge.qiita.QiitaComment
import io.github.bookspirit.knowledge.qiita.QiitaUser
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CommentManagerTest {
    private val own = QiitaComment(id = "c1", body = "original", user = QiitaUser(id = "me"))

    @Test
    fun `only signed in comment authors may manage comments`() = runTest {
        assertTrue(canManageComment(own, "me"))
        assertFalse(canManageComment(own, null))
        assertFalse(canManageComment(own, ""))
        assertFalse(canManageComment(own, "other"))
        assertFalse(canManageComment(own.copy(id = ""), "me"))
        assertFalse(canManageComment(own.copy(user = null), "me"))
        val manager = CommentManager(this, { "other" }, { _, _ -> error("unexpected request") }, { error("unexpected request") }, {}, {})
        manager.edit(own)
        manager.requestDelete(own)
        assertEquals(CommentManagementState(), manager.state.value)
    }

    @Test
    fun `successful edit replaces comment and preserves whitespace`() = runTest {
        var updated: QiitaComment? = null
        val manager = CommentManager(this, { "me" }, { id, body -> ApiResult.Success(own.copy(id = id, body = body)) }, { error("unexpected delete") }, { updated = it }, {})
        manager.edit(own)
        assertEquals("original", manager.state.value.body)
        manager.setBody("    code\n")
        manager.save()
        assertTrue(manager.state.value.busy)
        advanceUntilIdle()
        assertEquals("    code\n", updated?.body)
        assertEquals(CommentManagementState(), manager.state.value)
    }

    @Test
    fun `failed edit retains draft and allows retry`() = runTest {
        var fail = true
        val manager = CommentManager(this, { "me" }, { _, body -> if (fail) ApiResult.Failure("offline") else ApiResult.Success(own.copy(body = body)) }, { error("unexpected delete") }, {}, {})
        manager.edit(own)
        manager.setBody("draft")
        manager.save()
        advanceUntilIdle()
        assertEquals("draft", manager.state.value.body)
        assertEquals("offline", manager.state.value.error)
        assertFalse(manager.state.value.busy)
        fail = false
        manager.save()
        advanceUntilIdle()
        assertNull(manager.state.value.editing)
    }

    @Test
    fun `blank drafts do not submit and duplicate requests are ignored`() = runTest {
        var calls = 0
        val response = CompletableDeferred<ApiResult<QiitaComment>>()
        val manager = CommentManager(this, { "me" }, { _, _ -> calls++; response.await() }, { error("unexpected delete") }, {}, {})
        manager.edit(own)
        manager.setBody(" \n ")
        manager.save()
        runCurrent()
        assertEquals(0, calls)
        manager.setBody("draft")
        manager.save()
        manager.save()
        manager.setBody("must not replace draft")
        manager.dismiss()
        runCurrent()
        assertEquals(1, calls)
        assertEquals("draft", manager.state.value.body)
        assertTrue(manager.state.value.busy)
        response.complete(ApiResult.Success(own.copy(body = "draft")))
        advanceUntilIdle()
    }

    @Test
    fun `delete needs confirmation and failure keeps original comment`() = runTest {
        var calls = 0
        var deleted: QiitaComment? = null
        var fail = true
        val manager = CommentManager(this, { "me" }, { _, _ -> error("unexpected edit") }, { calls++; if (fail) ApiResult.Failure("forbidden") else ApiResult.Success(Unit) }, {}, { deleted = it })
        manager.requestDelete(own)
        advanceUntilIdle()
        assertEquals(0, calls)
        manager.confirmDelete()
        advanceUntilIdle()
        assertNull(deleted)
        assertEquals(own, manager.state.value.deleting)
        assertEquals("forbidden", manager.state.value.error)
        fail = false
        manager.confirmDelete()
        advanceUntilIdle()
        assertEquals(own, deleted)
        assertEquals(CommentManagementState(), manager.state.value)
    }

    @Test
    fun `permissions are checked again before sending`() = runTest {
        var user: String? = "me"
        val manager = CommentManager(this, { user }, { _, _ -> error("unexpected edit") }, { error("unexpected delete") }, {}, {})
        manager.edit(own)
        user = null
        manager.save()
        assertEquals(CommentManagementState(), manager.state.value)
        user = "me"
        manager.requestDelete(own)
        user = "other"
        manager.confirmDelete()
        assertEquals(CommentManagementState(), manager.state.value)
    }

    @Test
    fun `account switch ignores late edit response`() = runTest {
        var user: String? = "me"
        var updated = false
        val response = CompletableDeferred<ApiResult<QiitaComment>>()
        val manager = CommentManager(this, { user }, { _, _ -> response.await() }, { error("unexpected delete") }, { updated = true }, {})
        manager.edit(own)
        manager.save()
        runCurrent()
        user = "other"
        response.complete(ApiResult.Success(own))
        advanceUntilIdle()
        assertFalse(updated)
        assertEquals(CommentManagementState(), manager.state.value)
    }

    @Test
    fun `reset cancels observation even if a late response ignores cancellation`() = runTest {
        var deleted = false
        val response = CompletableDeferred<ApiResult<Unit>>()
        val manager = CommentManager(this, { "me" }, { _, _ -> error("unexpected edit") }, { withContext(NonCancellable) { response.await() } }, {}, { deleted = true })
        manager.requestDelete(own)
        manager.confirmDelete()
        runCurrent()
        manager.reset()
        response.complete(ApiResult.Success(Unit))
        advanceUntilIdle()
        assertFalse(deleted)
        assertEquals(CommentManagementState(), manager.state.value)
    }
}
