package ru.fortal.android.data.remote.user

import retrofit2.Response
import retrofit2.http.GET
import ru.fortal.android.data.remote.auth.UserResponse

interface UserApi {

    @GET("users/me")
    suspend fun getCurrentUser(): Response<UserResponse>
}