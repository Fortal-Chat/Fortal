package ru.fortal.android.data.repository

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Response
import ru.fortal.android.data.remote.auth.AuthResponse
import ru.fortal.android.domain.model.AuthError
import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.fake.FakeAuthApi
import ru.fortal.android.fake.FakeTokenStorage
import java.io.IOException

class AuthRepositoryImplTest {

    private val authApi = FakeAuthApi()
    private val tokenStorage = FakeTokenStorage()

    private val repository = AuthRepositoryImpl(
        authApi = authApi,
        json = Json { ignoreUnknownKeys = true },
        tokenStorage = tokenStorage
    )

    @Test
    fun `successful login returns session and saves JWT`() = runTest {
        val result = repository.login(
            login = "alice",
            password = "password123"
        )

        assertTrue(result is AuthResult.Success)

        val session = (result as AuthResult.Success).data

        assertEquals("alice", session.username)
        assertEquals("user-1", session.userId)
        assertEquals("login-token", session.token)
        assertEquals("login-token", tokenStorage.token)
        assertEquals(1, authApi.loginCalls)
    }

    @Test
    fun `successful registration saves JWT`() = runTest {
        val result = repository.register(
            username = "alice",
            email = "alice@example.com",
            password = "password123"
        )

        assertTrue(result is AuthResult.Success)

        val session = (result as AuthResult.Success).data

        assertEquals("alice", session.username)
        assertEquals("register-token", tokenStorage.token)
        assertEquals(1, authApi.registerCalls)
    }

    @Test
    fun `invalid credentials maps to domain error`() = runTest {
        authApi.loginResponse = errorResponse(
            401,
            "invalid_credentials"
        )

        val result = repository.login(
            "alice",
            "wrongpassword"
        )

        assertEquals(
            AuthResult.Failure(AuthError.InvalidCredentials),
            result
        )
        assertNull(tokenStorage.token)
    }

    @Test
    fun `username taken maps to domain error`() = runTest {
        authApi.registerResponse = errorResponse(
            409,
            "username_taken"
        )

        val result = repository.register(
            "alice",
            "alice@example.com",
            "password123"
        )

        assertEquals(
            AuthResult.Failure(AuthError.UsernameTaken),
            result
        )
        assertNull(tokenStorage.token)
    }

    @Test
    fun `email taken maps to domain error`() = runTest {
        authApi.registerResponse = errorResponse(
            409,
            "email_taken"
        )

        val result = repository.register(
            "alice",
            "alice@example.com",
            "password123"
        )

        assertEquals(
            AuthResult.Failure(AuthError.EmailTaken),
            result
        )
        assertNull(tokenStorage.token)
    }

    @Test
    fun `validation error is handled`() = runTest {
        authApi.registerResponse = errorResponse(
            400,
            "validation_error"
        )

        val result = repository.register(
            "abc",
            "invalid-email",
            "123"
        )

        assertEquals(
            AuthResult.Failure(AuthError.ValidationError),
            result
        )
    }

    @Test
    fun `server error is handled`() = runTest {
        authApi.loginResponse = errorResponse(
            500,
            "internal_error"
        )

        val result = repository.login(
            "alice",
            "password123"
        )

        assertEquals(
            AuthResult.Failure(AuthError.ServerError),
            result
        )
        assertNull(tokenStorage.token)
    }

    @Test
    fun `network exception maps to NetworkError`() = runTest {
        authApi.loginException = IOException(
            "Connection refused"
        )

        val result = repository.login(
            "alice",
            "password123"
        )

        assertEquals(
            AuthResult.Failure(AuthError.NetworkError),
            result
        )
    }

    @Test
    fun `malformed error response does not crash`() = runTest {
        val malformedBody = "not-json"
            .toResponseBody("application/json".toMediaType())

        authApi.loginResponse = Response.error(
            400,
            malformedBody
        )

        val result = repository.login(
            "alice",
            "password123"
        )

        assertEquals(
            AuthResult.Failure(AuthError.UnknownError),
            result
        )
    }

    private fun errorResponse(
        status: Int,
        code: String
    ): Response<AuthResponse> {
        val body = """
            {
                "error": {
                    "code": "$code",
                    "message": "Test error"
                }
            }
        """.trimIndent()
            .toResponseBody("application/json".toMediaType())

        return Response.error(status, body)
    }
}
