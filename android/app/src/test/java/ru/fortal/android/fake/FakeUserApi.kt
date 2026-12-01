package ru.fortal.android.fake

import retrofit2.Response
import ru.fortal.android.data.remote.auth.UserResponse
import ru.fortal.android.data.remote.user.UserApi

class FakeUserApi : UserApi {

    var response: Response<UserResponse> = Response.success(
        UserResponse(
            id = "user-1",
            username = "alice",
            email = "alice@example.com",
            createdAt = "2026-11-30T00:00:00Z"
        )
    )

    var exception: Exception? = null

    var calls = 0
        private set

    override suspend fun getCurrentUser(): Response<UserResponse> {
        calls++

        exception?.let { throw it }

        return response
    }
}
