package ru.fortal.android.fake

import kotlinx.coroutines.CompletableDeferred
import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.domain.model.Community
import ru.fortal.android.domain.repository.CommunitiesRepository

class FakeCommunitiesRepository : CommunitiesRepository {

    val sampleCommunity = Community(
        id = "community-1",
        name = "Fortal Team",
        ownerId = "user-1",
        createdAt = "2026-12-19T00:00:00Z"
    )

    var listResult: AuthResult<List<Community>> =
        AuthResult.Success(listOf(sampleCommunity))

    var createResult: AuthResult<Community>? = null

    var createGate: CompletableDeferred<Unit>? = null

    var listCalls = 0
        private set

    var createCalls = 0
        private set

    var lastCreatedName: String? = null
        private set

    override suspend fun getCommunities():
            AuthResult<List<Community>> {
        listCalls++
        return listResult
    }

    override suspend fun createCommunity(
        name: String
    ): AuthResult<Community> {
        createCalls++
        lastCreatedName = name

        createGate?.await()

        return createResult ?: AuthResult.Success(
            sampleCommunity.copy(
                id = "community-2",
                name = name
            )
        )
    }
}
