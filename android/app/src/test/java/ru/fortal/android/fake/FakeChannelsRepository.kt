package ru.fortal.android.fake

import kotlinx.coroutines.CompletableDeferred
import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.domain.model.Channel
import ru.fortal.android.domain.repository.ChannelsRepository

class FakeChannelsRepository : ChannelsRepository {

    val general = Channel(
        id = "channel-1",
        communityId = "community-1",
        name = "general",
        type = "text",
        position = 0,
        createdAt = "2026-12-22T00:00:00Z"
    )

    val random = general.copy(
        id = "channel-2",
        name = "random",
        position = 1
    )

    var listResult: AuthResult<List<Channel>> =
        AuthResult.Success(listOf(general, random))

    var createResult: AuthResult<Channel>? = null
    var renameResult: AuthResult<Channel>? = null
    var deleteResult: AuthResult<Unit> = AuthResult.Success(Unit)

    var createGate: CompletableDeferred<Unit>? = null

    var listCalls = 0
    var createCalls = 0
    var renameCalls = 0
    var deleteCalls = 0

    var lastName: String? = null

    override suspend fun getChannels(
        communityId: String
    ): AuthResult<List<Channel>> {
        listCalls++
        return listResult
    }

    override suspend fun createChannel(
        communityId: String,
        name: String
    ): AuthResult<Channel> {
        createCalls++
        lastName = name
        createGate?.await()

        return createResult ?: AuthResult.Success(
            general.copy(
                id = "channel-3",
                name = name,
                position = 2
            )
        )
    }

    override suspend fun renameChannel(
        channelId: String,
        name: String
    ): AuthResult<Channel> {
        renameCalls++
        lastName = name

        return renameResult ?: AuthResult.Success(
            general.copy(
                id = channelId,
                name = name
            )
        )
    }

    override suspend fun deleteChannel(
        channelId: String
    ): AuthResult<Unit> {
        deleteCalls++
        return deleteResult
    }
}
