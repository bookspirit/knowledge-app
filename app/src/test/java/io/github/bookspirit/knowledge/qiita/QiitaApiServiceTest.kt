package io.github.bookspirit.knowledge.qiita

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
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
}
