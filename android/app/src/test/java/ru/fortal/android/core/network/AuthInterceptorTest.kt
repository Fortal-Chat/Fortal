package ru.fortal.android.core.network

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import ru.fortal.android.fake.FakeTokenStorage

class AuthInterceptorTest {

    private lateinit var server: MockWebServer
    private lateinit var tokenStorage: FakeTokenStorage
    private lateinit var client: OkHttpClient

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()

        tokenStorage = FakeTokenStorage()

        client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokenStorage))
            .build()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `protected endpoint receives JWT`() {
        tokenStorage.token = "test-jwt"

        server.enqueue(MockResponse().setResponseCode(200))

        execute("/users/me")

        val request = server.takeRequest()

        assertEquals(
            "Bearer test-jwt",
            request.getHeader("Authorization")
        )
    }

    @Test
    fun `public endpoint does not receive JWT`() {
        tokenStorage.token = "test-jwt"

        server.enqueue(MockResponse().setResponseCode(200))

        execute("/public/health")

        val request = server.takeRequest()

        assertEquals(
            null,
            request.getHeader("Authorization")
        )
    }

    @Test
    fun `login endpoint does not receive JWT`() {
        tokenStorage.token = "test-jwt"

        server.enqueue(MockResponse().setResponseCode(200))

        execute("/auth/login")

        val request = server.takeRequest()

        assertEquals(
            null,
            request.getHeader("Authorization")
        )
    }

    @Test
    fun `protected endpoint without token has no authorization header`() {
        tokenStorage.token = null

        server.enqueue(MockResponse().setResponseCode(200))

        execute("/users/me")

        val request = server.takeRequest()

        assertEquals(
            null,
            request.getHeader("Authorization")
        )
    }

    @Test
    fun `communities endpoint receives JWT`() {
        tokenStorage.token = "test-jwt"

        server.enqueue(MockResponse().setResponseCode(200))

        execute("/communities")

        val request = server.takeRequest()

        assertEquals(
            "Bearer test-jwt",
            request.getHeader("Authorization")
        )
    }

    private fun execute(path: String) {
        val request = Request.Builder()
            .url(server.url(path))
            .build()

        client.newCall(request).execute().use {
            assertEquals(200, it.code)
        }
    }
}
