package ru.fortal.android.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import okio.IOException
import retrofit2.Response
import ru.fortal.android.data.remote.auth.ApiErrorResponse
import ru.fortal.android.data.remote.communities.CommunitiesApi
import ru.fortal.android.data.remote.communities.CommunityDto
import ru.fortal.android.data.remote.communities.CreateCommunityRequestDto
import ru.fortal.android.domain.model.AuthError
import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.domain.model.Community
import ru.fortal.android.domain.repository.CommunitiesRepository
import ru.fortal.android.domain.security.TokenStorage
import javax.inject.Inject

class CommunitiesRepositoryImpl @Inject constructor(
    private val api: CommunitiesApi,
    private val tokenStorage: TokenStorage,
    private val json: Json
): CommunitiesRepository {

    override suspend fun getCommunities(): AuthResult<List<Community>> {
        return execute(
            request = { api.getCommunities() },
            transform = {response ->
                response.items.map { it.toDomain() }
            }
        )
    }

    override suspend fun createCommunity(name: String): AuthResult<Community> {
        return execute(
            request = {
                api.createCommunity(
                    CreateCommunityRequestDto(name)
                )
            },
            transform = { it.toDomain() }
        )
    }

    private suspend fun <T, R> execute(
        request: suspend () -> Response<T>,
        transform: (T) -> R
    ): AuthResult<R> {
        return try {
            val response = request()

            if(response.code() == 401) {
                tokenStorage.clearToken()
                return AuthResult.Failure(
                    AuthError.Unauthorized
                )
            }
            if(response.isSuccessful) {
                val body = response.body()
                    ?: return AuthResult.Failure(AuthError.UnknownError)
                AuthResult.Success(transform(body))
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
                val error = when (errorCode) {
                    "validation_error" -> AuthError.ValidationError
                    "unauthorized" -> AuthError.Unauthorized
                    "internal_error" -> AuthError.ServerError
                    else -> when (response.code()) {
                        in 500..599 -> AuthError.ServerError
                        else -> AuthError.UnknownError
                    }
                }
                AuthResult.Failure(error)
            }
        } catch (e: CancellationException) {
            throw  e
        } catch (_: IOException) {
            AuthResult.Failure(AuthError.NetworkError)
        } catch (_: Exception) {
            AuthResult.Failure(AuthError.UnknownError)
        }
    }

    private fun CommunityDto.toDomain() = Community(
        id = id,
        name = name,
        ownerId = ownerId,
        createdAt = createdAt
    )
}