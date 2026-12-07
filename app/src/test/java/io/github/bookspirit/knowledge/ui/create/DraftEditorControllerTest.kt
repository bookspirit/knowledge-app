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

package io.github.bookspirit.knowledge.ui.create

import io.github.bookspirit.knowledge.data.ArticleDraft
import io.github.bookspirit.knowledge.data.DraftRepository
import io.github.bookspirit.knowledge.qiita.ApiResult
import io.github.bookspirit.knowledge.qiita.QiitaItem
import io.github.bookspirit.knowledge.qiita.QiitaTag
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.launch
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DraftEditorControllerTest {
    private class FakeDrafts(initial: List<ArticleDraft> = emptyList()) : DraftRepository {
        val items = initial.associateBy { it.localId }.toMutableMap()
        var nextTimestamp = 1_000L
        var limit = 50
        override fun get(localId: String): ArticleDraft? = items[localId]
        override fun upsert(draft: ArticleDraft): ArticleDraft? {
            val existing = items[draft.localId]
            if (existing == null && items.size >= limit) return null
            val stored = draft.copy(updatedAt = draft.updatedAt.takeIf { it > 0 } ?: nextTimestamp++)
            items[draft.localId] = stored
            return stored
        }
        override fun delete(localId: String) { items.remove(localId) }
    }

    private fun kotlinx.coroutines.test.TestScope.newController(
        drafts: FakeDrafts = FakeDrafts(),
        publish: suspend (String, String, List<String>, Boolean) -> ApiResult<QiitaItem> = { title, _, _, _ ->
            ApiResult.Success(QiitaItem(id = "posted", title = title))
        },
        update: suspend (String, String, String, List<String>, Boolean) -> ApiResult<QiitaItem> = { id, title, body, _, _ ->
            ApiResult.Success(QiitaItem(id = id, title = title, body = body))
        },
        load: suspend (String) -> ApiResult<QiitaItem> = { id ->
            ApiResult.Success(
                QiitaItem(
                    id = id,
                    title = "Published title",
                    body = "# Published body",
                    tags = listOf(QiitaTag("Android"), QiitaTag("Compose")),
                ),
            )
        },
    ) = DraftEditorController(
        scope = this,
        store = drafts,
        publish = publish,
        update = update,
        load = load,
        now = { 42L },
        debounceMillis = 500,
    )

    @Test
    fun `autosave persists edits after the debounce window`() = runTest {
        val drafts = FakeDrafts()
        val controller = newController(drafts)
        controller.open(null)
        controller.updateTitle("Draft title")
        runCurrent()
        assertTrue(drafts.items.isEmpty())
        advanceTimeBy(501)
        runCurrent()
        val saved = drafts.items.values.single()
        assertEquals("Draft title", saved.title)
        assertEquals(42L, saved.updatedAt)
        assertEquals(42L, controller.state.value.lastSavedAt)
    }

    @Test
    fun `empty new draft is not written to the draft list`() = runTest {
        val drafts = FakeDrafts()
        val controller = newController(drafts)
        controller.open(null)
        controller.updateTitle("a")
        controller.updateTitle("")
        advanceUntilIdle()
        assertTrue(drafts.items.isEmpty())
    }

    @Test
    fun `existing draft reopens its fields and tags`() = runTest {
        val drafts = FakeDrafts(listOf(ArticleDraft("d1", "T", "B", listOf("Kotlin", "Compose"), 10)))
        val controller = newController(drafts)
        controller.open("d1")
        assertEquals("T", controller.state.value.title)
        assertEquals("Kotlin, Compose", controller.state.value.tagsText)
        assertEquals(10L, controller.state.value.lastSavedAt)
    }

    @Test
    fun `publish is refused for invalid drafts without a network call`() = runTest {
        var calls = 0
        val controller = newController(publish = { _, _, _, _ -> calls++; ApiResult.Success(QiitaItem()) })
        controller.open(null)
        controller.updateTitle("Only a title")
        assertFalse(controller.publishNow())
        advanceUntilIdle()
        assertEquals(0, calls)
        assertFalse(controller.state.value.publishing)
    }

    @Test
    fun `publish trims content and deletes the local draft on success`() = runTest {
        val drafts = FakeDrafts()
        var received: Triple<String, String, List<String>>? = null
        val controller = newController(drafts, publish = { title, body, tags, _ ->
            received = Triple(title, body, tags)
            ApiResult.Success(QiitaItem(id = "new-item"))
        })
        controller.open(null)
        controller.updateTitle("  My title  ")
        controller.updateBody("# Body")
        controller.updateTags("Android, Compose")
        runCurrent()
        assertTrue(controller.publishNow())
        advanceUntilIdle()
        assertEquals(Triple("My title", "# Body", listOf("Android", "Compose")), received)
        assertTrue(drafts.items.isEmpty())
        assertFalse(controller.state.value.publishing)
    }

    @Test
    fun `failed publish keeps draft, retry stays possible and exposes the error`() = runTest {
        val drafts = FakeDrafts()
        var fail = true
        val controller = newController(drafts, publish = { _, _, _, _ ->
            if (fail) ApiResult.Failure("rate limited", code = 429) else ApiResult.Success(QiitaItem(id = "ok"))
        })
        controller.open(null)
        controller.updateTitle("T")
        controller.updateBody("B")
        controller.updateTags("tag")
        controller.saveNow()
        assertTrue(controller.publishNow())
        advanceUntilIdle()
        assertEquals("rate limited", controller.state.value.publishError)
        assertEquals(1, drafts.items.size)
        fail = false
        assertTrue(controller.publishNow())
        advanceUntilIdle()
        assertEquals("", controller.state.value.publishError)
        assertTrue(drafts.items.isEmpty())
    }

    @Test
    fun `duplicate publish taps are ignored while one is running`() = runTest {
        var calls = 0
        val gate = CompletableDeferred<ApiResult<QiitaItem>>()
        val controller = newController(publish = { _, _, _, _ -> calls++; gate.await() })
        controller.open(null)
        controller.updateTitle("T")
        controller.updateBody("B")
        controller.updateTags("tag")
        assertTrue(controller.publishNow())
        runCurrent()
        assertFalse(controller.publishNow())
        gate.complete(ApiResult.Success(QiitaItem(id = "x")))
        advanceUntilIdle()
        assertEquals(1, calls)
    }

    @Test
    fun `discard removes the saved draft and clears the editor`() = runTest {
        val drafts = FakeDrafts()
        val controller = newController(drafts)
        controller.open(null)
        controller.updateTitle("T")
        controller.saveNow()
        assertEquals(1, drafts.items.size)
        controller.discard()
        assertTrue(drafts.items.isEmpty())
        assertEquals("", controller.state.value.title)
    }

    @Test
    fun `draft limit prevents silent data loss and is surfaced`() = runTest {
        val drafts = FakeDrafts().apply { limit = 1 }
        val controller = newController(drafts)
        controller.open(null)
        controller.updateTitle("First")
        controller.saveNow()
        controller.open(null)
        controller.updateTitle("Second")
        controller.saveNow()
        assertTrue(controller.state.value.draftLimitReached)
        assertEquals(1, drafts.items.size)
    }

    @Test
    fun `published article loads into the editor without creating a local draft`() = runTest {
        val drafts = FakeDrafts()
        val controller = newController(drafts)
        controller.openPublished("item-1")
        advanceUntilIdle()
        val state = controller.state.value
        assertTrue(state.editingPublished)
        assertEquals("Published title", state.title)
        assertEquals("# Published body", state.body)
        assertEquals("Android, Compose", state.tagsText)
        assertFalse(state.loading)
        assertEquals("", state.loadError)
        assertTrue(drafts.items.isEmpty())
    }

    @Test
    fun `published load failure can be retried`() = runTest {
        var attempts = 0
        val controller = newController(
            load = { id ->
                attempts++
                if (attempts == 1) {
                    ApiResult.Failure("network down")
                } else {
                    ApiResult.Success(QiitaItem(id = id, title = "Loaded", body = "Body", tags = listOf(QiitaTag("tag"))))
                }
            },
        )
        controller.openPublished("item-1")
        advanceUntilIdle()
        assertEquals("network down", controller.state.value.loadError)
        assertFalse(controller.state.value.loading)
        assertFalse(controller.publishNow())

        controller.retryLoad()
        advanceUntilIdle()
        assertEquals("Loaded", controller.state.value.title)
        assertEquals("", controller.state.value.loadError)
        assertEquals(2, attempts)
    }

    @Test
    fun `published save updates through PATCH and keeps local drafts untouched`() = runTest {
        val drafts = FakeDrafts()
        var received: List<Any>? = null
        val controller = newController(
            drafts,
            publish = { _, _, _, _ -> fail("published edits must not POST") },
            update = { id, title, body, tags, private ->
                received = listOf(id, title, body, tags, private)
                ApiResult.Success(QiitaItem(id = id, title = title, body = body, tags = tags.map { QiitaTag(it) }))
            },
        )
        controller.openPublished("item-1")
        advanceUntilIdle()
        controller.updateTitle("  New title  ")
        controller.updateBody("New body")
        controller.updateTags("Android, Compose, Kotlin")
        advanceUntilIdle()
        assertTrue(drafts.items.isEmpty())

        val emitted = mutableListOf<QiitaItem>()
        val job = launch { controller.published.collect { emitted += it } }
        runCurrent()
        assertTrue(controller.publishNow())
        advanceUntilIdle()
        job.cancel()

        assertEquals(
            listOf("item-1", "New title", "New body", listOf("Android", "Compose", "Kotlin"), false),
            received,
        )
        assertEquals("New title", controller.state.value.title)
        assertFalse(controller.state.value.publishing)
        assertEquals("New title", emitted.single().title)
        assertTrue(drafts.items.isEmpty())
    }

    @Test
    fun `failed published save keeps the edited content and exposes the error`() = runTest {
        val controller = newController(
            update = { _, _, _, _, _ -> ApiResult.Failure("rate limited", code = 429) },
        )
        controller.openPublished("item-1")
        advanceUntilIdle()
        controller.updateTitle("Changed title")
        controller.updateBody("Changed body")
        assertTrue(controller.publishNow())
        advanceUntilIdle()

        assertEquals("rate limited", controller.state.value.publishError)
        assertEquals("Changed title", controller.state.value.title)
        assertEquals("Changed body", controller.state.value.body)
        assertFalse(controller.state.value.publishing)
    }

    @Test
    fun `published edits are never autosaved as a local draft`() = runTest {
        val drafts = FakeDrafts()
        val controller = newController(drafts)
        controller.openPublished("item-1")
        advanceUntilIdle()
        controller.updateTitle("Unsaved title")
        advanceTimeBy(2_000)
        runCurrent()
        assertTrue(drafts.items.isEmpty())
        assertNull(controller.state.value.lastSavedAt)
    }

    @Test
    fun `limited sharing is saved with the draft and sent on publish`() = runTest {
        val drafts = FakeDrafts()
        var sentPrivate: Boolean? = null
        val controller = newController(
            drafts,
            publish = { title, _, _, private ->
                sentPrivate = private
                ApiResult.Success(QiitaItem(id = "posted", title = title, private = private))
            },
        )
        controller.open(null)
        controller.updateTitle("Limited")
        controller.updateBody("Body")
        controller.updateTags("tag")
        controller.updatePrivate(true)
        controller.saveNow()
        assertTrue(drafts.items.values.single().private)

        assertTrue(controller.publishNow())
        advanceUntilIdle()
        assertEquals(true, sentPrivate)
    }

    @Test
    fun `published article visibility is loaded and can be changed when originally limited`() = runTest {
        var sentPrivate: Boolean? = null
        val controller = newController(
            load = { id ->
                ApiResult.Success(
                    QiitaItem(
                        id = id,
                        title = "Limited",
                        body = "Body",
                        tags = listOf(QiitaTag("tag")),
                        private = true,
                    ),
                )
            },
            update = { _, _, _, _, private ->
                sentPrivate = private
                ApiResult.Success(
                    QiitaItem(id = "item-1", title = "Limited", body = "Body", private = private),
                )
            },
        )
        controller.openPublished("item-1")
        advanceUntilIdle()
        assertTrue(controller.state.value.private)
        assertTrue(controller.state.value.originalPrivate)

        controller.updatePrivate(false)
        assertTrue(controller.publishNow())
        advanceUntilIdle()
        assertEquals(false, sentPrivate)
        assertFalse(controller.state.value.private)
        assertFalse(controller.state.value.originalPrivate)
    }
}
