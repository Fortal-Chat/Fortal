package ru.fortal.android.domain.repository

import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.domain.model.Community

interface CommunitiesRepository {

    suspend fun getCommunities(): AuthResult<List<Community>>

    suspend fun createCommunity(
        name: String
    ): AuthResult<Community>
}