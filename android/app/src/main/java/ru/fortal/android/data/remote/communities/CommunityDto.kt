package ru.fortal.android.data.remote.communities

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CommunityDto (
    val id: String,
    val name: String,
    @SerialName("owner_id") val ownerId: String,
    @SerialName("created_at") val createdAt: String
)

@Serializable
data class CommunitiesListDto(
    val items: List<CommunityDto>
)

@Serializable
data class CreateCommunityRequestDto(
    val name: String
)