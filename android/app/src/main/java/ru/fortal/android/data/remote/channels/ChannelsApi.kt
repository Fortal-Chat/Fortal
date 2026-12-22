package ru.fortal.android.data.remote.channels

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

interface ChannelsApi {

    @GET("communities/{community_id}/channels")
    suspend fun getChannels(
        @Path("community_id") communityId: String
    ): Response<ChannelsListDto>

    @POST("communities/{community_id}/channels")
    suspend fun createChannel(
        @Path("community_id") communityId: String,
        @Body request: ChannelNameRequestDto
    ): Response<ChannelDto>

    @PATCH("channels/{channel_id}")
    suspend fun renameChannel(
        @Path("channel_id") channelId: String,
        @Body request: ChannelNameRequestDto
    ): Response<ChannelDto>

    @DELETE("channels/{channel_id}")
    suspend fun deleteChannel(
        @Path("channel_id") channelId: String
    ): Response<Unit>
}