package ru.fortal.android.fake

import retrofit2.Response
import ru.fortal.android.data.remote.auth.AuthApi
import ru.fortal.android.data.remote.auth.AuthResponse
import ru.fortal.android.data.remote.auth.LoginRequest
import ru.fortal.android.data.remote.auth.RegisterRequest
import ru.fortal.android.data.remote.auth.RegisteredUserDto

class FakeAuthApi : AuthApi {

    var loginResponse: Response<AuthResponse> =
        Response.success(
            AuthResponse(
                user = RegisteredUserDto(
                    id = "user-1",
                    username = "alice"
                ),
                token = "login-token"
            )
        )

    var registerResponse: Response<AuthResponse> =
        Response.success(
            201,
            AuthResponse(
                user = RegisteredUserDto(
                    id = "user-1",
                    username = "alice"
                ),
                token = "register-token"
            )
        )

    var loginException: Exception? = null
    var registerException: Exception? = null

    var loginCalls = 0
        private set

    var registerCalls = 0
        private set

    override suspend fun login(
        request: LoginRequest
    ): Response<AuthResponse> {
        loginCalls++

        loginException?.let { throw it }

        return loginResponse
    }

    override suspend fun register(
        request: RegisterRequest
    ): Response<AuthResponse> {
        registerCalls++

        registerException?.let { throw it }

        return registerResponse
    }
}
