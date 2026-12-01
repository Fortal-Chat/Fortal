package ru.fortal.android.data.repository

import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import okhttp3.MediaType.Companion.toMediaType
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Response
import ru.fortal.android.domain.model.AuthError
import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.fake.FakeTokenStorage
import ru.fortal.android.fake.FakeUserApi
import java.io.IOException

class SessionRepositoryImplTest {

    private val tokenStorage = FakeTokenStorage()
    private val userApi = FakeUserApi()

    private val repository = SessionRepositoryImpl(
        userApi = userApi,
        tokenStorage = tokenStorage
    )

    @Test
    fun `missing token returns unauthorized without API call`() = runTest {
        val result = repository.restoreSession()

        assertEquals(
            AuthResult.Failure(AuthError.Unauthorized),
            result
        )

        assertEquals(0, userApi.calls)
        assertEquals(0, tokenStorage.clearCalls)
    }

    @Test
    fun `valid token restores session`() = runTest {
        tokenStorage.token = "valid-jwt"

        val result = repository.restoreSession()

        assertTrue(result is AuthResult.Success)

        val user = (result as AuthResult.Success).data

        assertEquals("alice", user.username)
        assertEquals("alice@example.com", user.email)
        assertEquals("valid-jwt", tokenStorage.token)
        assertEquals(1, userApi.calls)
    }

    @Test
    fun `unauthorized response clears stored token`() = runTest {
        tokenStorage.token = "expired-jwt"
        userApi.response = errorResponse(401)

        val result = repository.restoreSession()

        assertEquals(
            AuthResult.Failure(AuthError.Unauthorized),
            result
        )

        assertNull(tokenStorage.token)
        assertEquals(1, tokenStorage.clearCalls)
    }

    @Test
    fun `server error preserves token`() = runTest {
        tokenStorage.token = "valid-jwt"
        userApi.response = errorResponse(500)

        val result = repository.restoreSession()

        assertEquals(
            AuthResult.Failure(AuthError.ServerError),
            result
        )

        assertEquals("valid-jwt", tokenStorage.token)
        assertEquals(0, tokenStorage.clearCalls)
    }

    @Test
    fun `network failure preserves token`() = runTest {
        tokenStorage.token = "valid-jwt"
        userApi.exception = IOException("Connection failed")

        val result = repository.restoreSession()

        assertEquals(
            AuthResult.Failure(AuthError.NetworkError),
            result
        )

        assertEquals("valid-jwt", tokenStorage.token)
        assertEquals(0, tokenStorage.clearCalls)
    }

    @Test
    fun `logout clears stored token`() = runTest {
        tokenStorage.token = "valid-jwt"

        repository.logout()

        assertNull(tokenStorage.token)
        assertEquals(1, tokenStorage.clearCalls)
    }

    private fun errorResponse(code: Int): Response<ru.fortal.android.data.remote.auth.UserResponse> {
        val body = """{"error":{"code":"test_error","message":"Test"}}"""
            .toResponseBody("application/json".toMediaType())

        return Response.error(code, body)
    }
}
