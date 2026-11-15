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
}
