package ru.fortal.android.data.remote.communities

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface CommunitiesApi {

    @GET("communities")
    suspend fun getCommunities(): Response<CommunitiesListDto>

    @POST("communities")
    suspend fun createCommunity(
        @Body request: CreateCommunityRequestDto
    ): Response<CommunityDto>
}