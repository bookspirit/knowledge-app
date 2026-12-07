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

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class QiitaApiServiceTest {

    private lateinit var server: MockWebServer
    private lateinit var service: QiitaApiService

    @BeforeEach
    fun setUp() {
        server = MockWebServer()
        server.start()
        val client = QiitaApiClient.createClient { "token-123" }
        service = QiitaApiClient.createService(
            client = client,
            moshi = QiitaApiClient.createMoshi(),
            baseUrl = server.url("/").toString(),
        )
    }

    @AfterEach
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `list request carries paging query and bearer token`() = runBlocking {
        server.enqueue(MockResponse().setBody("[]"))

        val response = service.getItems(page = 2, perPage = 20, query = "tag:Android")
        assertTrue(response.isSuccessful)

        val request = server.takeRequest()
        assertEquals("/api/v2/items?page=2&per_page=20&query=tag%3AAndroid", request.path)
        assertEquals("Bearer token-123", request.getHeader("Authorization"))
    }

    @Test
    fun `explicit authorization header wins for token validation`() = runBlocking {
        server.enqueue(MockResponse().setBody("""{"id":"me"}"""))

        val response = service.getAuthenticatedUser("Bearer custom-token")
        assertTrue(response.isSuccessful)
        assertEquals("Bearer custom-token", server.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun `followers request uses the official paged endpoint`() = runBlocking {
        server.enqueue(MockResponse().setBody("""[{"id":"alice"}]"""))
        val response = service.getFollowers("qiita", 2, 20)
        assertEquals("alice", response.body()?.first()?.id)
        assertEquals("/api/v2/users/qiita/followers?page=2&per_page=20", server.takeRequest().path)
    }

    @Test
    fun `followees request uses the official paged endpoint`() = runBlocking {
        server.enqueue(MockResponse().setBody("[]"))
        assertTrue(service.getFollowees("qiita", 1, 20).isSuccessful)
        assertEquals("/api/v2/users/qiita/followees?page=1&per_page=20", server.takeRequest().path)
    }

    @Test
    fun `comments request does not invent pagination parameters`() = runBlocking {
        server.enqueue(MockResponse().setBody("[]"))
        assertTrue(service.getComments("item-1").isSuccessful)
        assertEquals("/api/v2/items/item-1/comments", server.takeRequest().path)
    }

    @Test
    fun `comment edit uses PATCH and preserves Markdown indentation`() = runBlocking {
        server.enqueue(MockResponse().setBody("""{"id":"c1","body":"    code"}"""))
        val response = service.updateComment("c1", CommentRequest("    code"))
        assertEquals("    code", response.body()?.body)
        val request = server.takeRequest()
        assertEquals("PATCH", request.method)
        assertEquals("/api/v2/comments/c1", request.path)
        assertEquals("""{"body":"    code"}""", request.body.readUtf8())
        assertEquals("Bearer token-123", request.getHeader("Authorization"))
    }

    @Test
    fun `comment deletion accepts a no-content response`() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(204))
        assertTrue(service.deleteComment("c1").isSuccessful)
        val request = server.takeRequest()
        assertEquals("DELETE", request.method)
        assertEquals("/api/v2/comments/c1", request.path)
    }

    @Test
    fun `tag paths encode reserved and Unicode characters without query injection`() = runBlocking {
        for (tag in listOf("C++", "C#", "日本語", "a/b?x=1")) {
            server.enqueue(MockResponse().setBody("""{"id":"tag"}"""))
            assertTrue(service.getTag(tag).isSuccessful)
            val request = server.takeRequest()
            assertEquals(listOf("api", "v2", "tags", tag), request.requestUrl?.pathSegments)
            assertNull(request.requestUrl?.query)
        }
    }

    @Test
    fun `tag items and followed tags carry pagination`() = runBlocking {
        server.enqueue(MockResponse().setBody("[]"))
        assertTrue(service.getTagItems("Kotlin", 2, 20).isSuccessful)
        assertEquals("/api/v2/tags/Kotlin/items?page=2&per_page=20", server.takeRequest().path)
        server.enqueue(MockResponse().setBody("[]"))
        assertTrue(service.getFollowingTags("me", 3, 20).isSuccessful)
        assertEquals("/api/v2/users/me/following_tags?page=3&per_page=20", server.takeRequest().path)
    }

    @Test
    fun `tag membership accepts official 200 response and follow mutations use PUT DELETE`() = runBlocking {
        server.enqueue(MockResponse().setBody("""{"id":"Kotlin"}"""))
        assertTrue(service.checkFollowingTag("Kotlin").isSuccessful)
        assertEquals("/api/v2/tags/Kotlin/following", server.takeRequest().path)
        server.enqueue(MockResponse().setResponseCode(204))
        assertTrue(service.followTag("Kotlin").isSuccessful)
        val follow = server.takeRequest()
        assertEquals("PUT", follow.method)
        assertEquals("Bearer token-123", follow.getHeader("Authorization"))
        server.enqueue(MockResponse().setResponseCode(204))
        assertTrue(service.unfollowTag("Kotlin").isSuccessful)
        assertEquals("DELETE", server.takeRequest().method)
    }

    @Test
    fun `membership status distinguishes official tag success not-following and real errors`() {
        assertEquals(true, membershipStatus(200, successCode = 200))
        assertEquals(true, membershipStatus(204, successCode = 200))
        assertEquals(false, membershipStatus(404, successCode = 200))
        listOf(401, 403, 429, 500).forEach { assertNull(membershipStatus(it, successCode = 200)) }
        assertEquals(true, membershipStatus(204))
        assertNull(membershipStatus(200))
    }

    @Test
    fun `publishing posts title body and tags to the items endpoint`() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(201).setBody("""{"id":"newitem","title":"My title"}"""),
        )
        val response = service.postItem(
            ItemRequest(
                title = "My title",
                body = "# Body",
                tags = listOf(TagRequest("Android"), TagRequest("Compose")),
            ),
        )
        assertTrue(response.isSuccessful)
        assertEquals("newitem", response.body()?.id)
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/v2/items", request.path)
        assertEquals("Bearer token-123", request.getHeader("Authorization"))
        val body = request.body.readUtf8()
        assertTrue(body.contains(""""title":"My title""""))
        assertTrue(body.contains(""""body":"# Body""""))
        assertTrue(body.contains(""""name":"Android""""))
        assertTrue(body.contains(""""name":"Compose""""))
        assertTrue(body.contains(""""private":false"""))
        assertTrue(body.contains(""""tweet":false"""))
    }

    @Test
    fun `editing an article uses PATCH on the item path with the same payload`() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody("""{"id":"item-1","title":"Updated"}"""),
        )
        val response = service.updateItem(
            "item-1",
            ItemRequest(
                title = "Updated",
                body = "# New body",
                tags = listOf(TagRequest("Kotlin")),
            ),
        )
        assertTrue(response.isSuccessful)
        assertEquals("Updated", response.body()?.title)
        val request = server.takeRequest()
        assertEquals("PATCH", request.method)
        assertEquals("/api/v2/items/item-1", request.path)
        assertEquals("Bearer token-123", request.getHeader("Authorization"))
        val body = request.body.readUtf8()
        assertTrue(body.contains(""""title":"Updated""""))
        assertTrue(body.contains(""""body":"# New body""""))
        assertTrue(body.contains(""""name":"Kotlin""""))
    }

    @Test
    fun `deleting an article uses DELETE and accepts no content`() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(204))
        assertTrue(service.deleteItem("item-1").isSuccessful)
        val request = server.takeRequest()
        assertEquals("DELETE", request.method)
        assertEquals("/api/v2/items/item-1", request.path)
        assertEquals("Bearer token-123", request.getHeader("Authorization"))
    }
}
