package ru.fortal.android.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import okio.IOException
import retrofit2.Response
import ru.fortal.android.data.remote.auth.ApiErrorResponse
import ru.fortal.android.data.remote.auth.AuthApi
import ru.fortal.android.data.remote.auth.AuthResponse
import ru.fortal.android.data.remote.auth.LoginRequest
import ru.fortal.android.data.remote.auth.RegisterRequest
import ru.fortal.android.domain.model.AuthError
import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.domain.model.AuthSession
import ru.fortal.android.domain.repository.AuthRepository
import ru.fortal.android.domain.security.TokenStorage
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val authApi: AuthApi,
    private val json: Json,
    private val tokenStorage: TokenStorage
): AuthRepository {

    override suspend fun login(
        login: String,
        password: String
    ): AuthResult<AuthSession> {
        return execute {
            authApi.login(
                LoginRequest(
                    login = login,
                    password = password
                )
            )
        }
    }

    override suspend fun register(
        username: String,
        email: String,
        password: String
    ): AuthResult<AuthSession> {
        return execute {
            authApi.register(
                RegisterRequest(
                    username = username,
                    email = email,
                    password = password
                )
            )
        }
    }

    private suspend fun execute(
        request: suspend () -> Response<AuthResponse>
    ): AuthResult<AuthSession> {
        return try {
            val response = request()

            if(response.isSuccessful) {
                val body = response.body()
                    ?: return AuthResult.Failure(
                    AuthError.UnknownError
                )

                tokenStorage.saveToken(body.token)

                AuthResult.Success(
                    AuthSession(
                        userId = body.user.id,
                        username = body.user.username,
                        token = body.token
                    )
                )
            } else {
                val errorBody = response.errorBody()?.string()
                val errorCode = try {
                    errorBody?.let {
                        json.decodeFromString<ApiErrorResponse>(it).error.code
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }

                AuthResult.Failure(
                    mapError(response.code(), errorCode)
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            AuthResult.Failure(AuthError.NetworkError)
        } catch (_: Exception) {
            AuthResult.Failure(AuthError.UnknownError)
        }
    }

    private fun mapError(
        httpCode: Int,
        errorCode: String?
    ): AuthError {
        return when(errorCode) {
            "invalid_credentials" -> AuthError.InvalidCredentials
            "username_taken" -> AuthError.UsernameTaken
            "email_taken" -> AuthError.EmailTaken
            "validation_error" -> AuthError.ValidationError
            "unauthorized" -> AuthError.Unauthorized
            else -> when (httpCode) {
                401 -> AuthError.Unauthorized
                in 500..599 -> AuthError.ServerError
                else -> AuthError.UnknownError
            }
        }
    }
}