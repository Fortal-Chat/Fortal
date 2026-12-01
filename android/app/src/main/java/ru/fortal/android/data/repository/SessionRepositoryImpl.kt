package ru.fortal.android.data.repository

import kotlinx.coroutines.CancellationException
import okio.IOException
import retrofit2.Response
import ru.fortal.android.data.remote.auth.UserResponse
import ru.fortal.android.data.remote.user.UserApi
import ru.fortal.android.domain.model.AuthError
import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.domain.model.UserProfile
import ru.fortal.android.domain.repository.SessionRepository
import ru.fortal.android.domain.security.TokenStorage
import javax.inject.Inject

class SessionRepositoryImpl @Inject constructor(
    private val userApi: UserApi,
    private val tokenStorage: TokenStorage
): SessionRepository {

    override suspend fun restoreSession(): AuthResult<UserProfile> {
        return try {
            val token = tokenStorage.getToken()

            if(token.isNullOrBlank()) {
                return AuthResult.Failure(
                    AuthError.Unauthorized
                )
            }

            val response = userApi.getCurrentUser()

            if(response.isSuccessful) {
                val user = response.body()
                    ?: return AuthResult.Failure(
                        AuthError.UnknownError
                    )

                AuthResult.Success(
                    UserProfile(
                        id = user.id,
                        username = user.username,
                        email = user.email,
                        createdAt = user.createdAt
                    )
                )
            } else {
                handleError(response)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            AuthResult.Failure(AuthError.NetworkError)
        } catch (_: Exception) {
            AuthResult.Failure(AuthError.UnknownError)
        }
    }

    override suspend fun logout() {
        tokenStorage.clearToken()
    }

    private suspend fun handleError(
        response: Response<UserResponse>
    ): AuthResult<UserProfile> {
        return when (response.code()) {
            401 -> {
                tokenStorage.clearToken()
                AuthResult.Failure(AuthError.Unauthorized)
            }

            in 500..599 -> {
                AuthResult.Failure(AuthError.ServerError)
            }
            else -> {
                AuthResult.Failure(AuthError.UnknownError)
            }
        }
    }
}