package ru.fortal.android.domain.repository

import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.domain.model.Channel

interface ChannelsRepository {

    suspend fun getChannels(
        communityId: String
    ): AuthResult<List<Channel>>

    suspend fun createChannel(
        communityId: String,
        name: String
    ): AuthResult<Channel>

    suspend fun renameChannel(
        channelId: String,
        name: String
    ): AuthResult<Channel>

    suspend fun deleteChannel(
        channelId: String
    ): AuthResult<Unit>
}