package ru.fortal.android.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import okio.IOException
import retrofit2.Response
import ru.fortal.android.data.remote.auth.ApiErrorResponse
import ru.fortal.android.data.remote.channels.ChannelDto
import ru.fortal.android.data.remote.channels.ChannelNameRequestDto
import ru.fortal.android.data.remote.channels.ChannelsApi
import ru.fortal.android.domain.model.AuthError
import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.domain.model.Channel
import ru.fortal.android.domain.repository.ChannelsRepository
import ru.fortal.android.domain.security.TokenStorage
import javax.inject.Inject

class ChannelsRepositoryImpl @Inject constructor(
    private val api: ChannelsApi,
    private val json: Json,
    private val tokenStorage: TokenStorage
) : ChannelsRepository {

    override suspend fun getChannels(communityId: String): AuthResult<List<Channel>> {
        return execute(
            request = {
                api.getChannels(communityId)
            },
            onSuccess = { response ->
                val body = response.body() ?: error("Missing channels response")
                body.items.map { it.toDomain() }
            }
        )
    }

    override suspend fun createChannel(
        communityId: String,
        name: String
    ): AuthResult<Channel> {
        return execute(
            request = {
                api.createChannel(
                    communityId,
                    ChannelNameRequestDto(name)
                )
            },
            onSuccess = { response ->
                response.body()?.toDomain() ?: error("Missing channel response")
            }
        )
    }

    override suspend fun renameChannel(
        channelId: String,
        name: String
    ): AuthResult<Channel> {
        return execute(
            request = {
                api.renameChannel(
                    channelId,
                    ChannelNameRequestDto(name)
                )
            },
            onSuccess = { response ->
                response.body()?.toDomain() ?: error("Missing channel response")
            }
        )
    }

    override suspend fun deleteChannel(channelId: String): AuthResult<Unit> {
        return execute(
            request = {
                api.deleteChannel(channelId)
            },
            onSuccess = {
                Unit
            }
        )
    }

    private suspend fun <T, R> execute(
        request: suspend () -> Response<T>,
        onSuccess: (Response<T>) -> R
    ): AuthResult<R> {
        return try {
            val response = request()

            if (response.code() == 401) {
                tokenStorage.clearToken()
                return AuthResult.Failure(
                    AuthError.Unauthorized
                )
            }
            if (response.isSuccessful) {
                AuthResult.Success(
                    onSuccess(response)
                )
            } else {
                AuthResult.Failure(
                    mapError(response)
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

    private fun <T> mapError(
        response: Response<T>
    ): AuthError {
        val errorCode = try {
            response.errorBody()?.string()?.let {
                json.decodeFromString<ApiErrorResponse>(
                    it
                ).error.code
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }

        return when (errorCode) {
            "channel_name_taken" ->
                AuthError.ChannelNameTaken

            "validation_error" ->
                AuthError.ValidationError

            "forbidden" ->
                AuthError.Forbidden

            "not_found" ->
                AuthError.NotFound

            else -> when (response.code()) {
                400 -> AuthError.ValidationError
                403 -> AuthError.Forbidden
                404 -> AuthError.NotFound
                in 500..599 -> AuthError.ServerError
                else -> AuthError.UnknownError
            }
        }
    }

    private fun ChannelDto.toDomain() = Channel(
        id = id,
        communityId = communityId,
        name = name,
        type = type,
        position = position,
        createdAt = createdAt
    )
}