package ru.fortal.android.data.repository

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Response
import ru.fortal.android.data.remote.channels.*
import ru.fortal.android.domain.model.AuthError
import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.fake.FakeTokenStorage

class ChannelsRepositoryImplTest {

    private class FakeApi : ChannelsApi {

        private val sample = ChannelDto(
            id = "channel-1",
            communityId = "community-1",
            name = "general",
            type = "text",
            position = 0,
            createdAt = "2026-12-22T00:00:00Z"
        )

        var listResponse: Response<ChannelsListDto> =
            Response.success(
                ChannelsListDto(listOf(sample))
            )

        var createResponse: Response<ChannelDto> =
            Response.success(sample)

        var renameResponse: Response<ChannelDto> =
            Response.success(
                sample.copy(name = "offtopic")
            )

        override suspend fun getChannels(
            communityId: String
        ) = listResponse

        override suspend fun createChannel(
            communityId: String,
            request: ChannelNameRequestDto
        ) = createResponse

        override suspend fun renameChannel(
            channelId: String,
            request: ChannelNameRequestDto
        ) = renameResponse

        override suspend fun deleteChannel(
            channelId: String
        ): Response<Unit> = Response.success<Unit>(204, null)
    }

    private val api = FakeApi()
    private val storage = FakeTokenStorage()

    private val repository = ChannelsRepositoryImpl(
        api = api,
        json = Json { ignoreUnknownKeys = true },
        tokenStorage = storage
    )

    @Test
    fun `list maps channel fields`() = runTest {
        val result = repository.getChannels("community-1")

        assertTrue(result is AuthResult.Success)

        val channel = (result as AuthResult.Success)
            .data.first()

        assertEquals("channel-1", channel.id)
        assertEquals("general", channel.name)
        assertEquals(0, channel.position)
        assertEquals("text", channel.type)
    }

    @Test
    fun `duplicate name maps to ChannelNameTaken`() = runTest {
        val body = """
            {
                "error": {
                    "code": "channel_name_taken",
                    "message": "Channel name is already taken"
                }
            }
        """.trimIndent().toResponseBody(
            "application/json".toMediaType()
        )

        api.createResponse = Response.error(409, body)

        assertEquals(
            AuthResult.Failure(AuthError.ChannelNameTaken),
            repository.createChannel("community-1", "general")
        )
    }

    @Test
    fun `401 clears stored JWT`() = runTest {
        storage.token = "expired-jwt"

        val body = """
            {"error":{"code":"unauthorized","message":"Expired"}}
        """.trimIndent().toResponseBody(
            "application/json".toMediaType()
        )

        api.listResponse = Response.error(401, body)

        assertEquals(
            AuthResult.Failure(AuthError.Unauthorized),
            repository.getChannels("community-1")
        )
        assertNull(storage.token)
        assertEquals(1, storage.clearCalls)
    }

    @Test
    fun `delete accepts 204 without body`() = runTest {
        assertEquals(
            AuthResult.Success(Unit),
            repository.deleteChannel("channel-1")
        )
    }
}
