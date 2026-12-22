package ru.fortal.android.data.remote.channels

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ChannelDto (
    val id: String,
    @SerialName("community_id") val communityId: String,
    val name: String,
    val type: String,
    val position: Int,
    @SerialName("created_at") val createdAt: String
)

@Serializable
data class  ChannelsListDto(
    val items: List<ChannelDto>
)

@Serializable
data class ChannelNameRequestDto(
    val name: String
)