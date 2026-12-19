package ru.fortal.android.data.repository

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Response
import ru.fortal.android.data.remote.communities.*
import ru.fortal.android.domain.model.AuthError
import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.fake.FakeTokenStorage

class CommunitiesRepositoryImplTest {

    private class FakeApi : CommunitiesApi {
        var listCalls = 0

        var listResponse: Response<CommunitiesListDto> =
            Response.success(
                CommunitiesListDto(
                    listOf(
                        CommunityDto(
                            id = "community-1",
                            name = "Fortal Team",
                            ownerId = "user-1",
                            createdAt = "2026-12-19T00:00:00Z"
                        )
                    )
                )
            )

        override suspend fun getCommunities():
                Response<CommunitiesListDto> {
            listCalls++
            return listResponse
        }

        override suspend fun createCommunity(
            request: CreateCommunityRequestDto
        ): Response<CommunityDto> {
            return Response.success(
                CommunityDto(
                    id = "community-2",
                    name = request.name,
                    ownerId = "user-1",
                    createdAt = "2026-12-19T00:00:00Z"
                )
            )
        }
    }

    private val api = FakeApi()
    private val storage = FakeTokenStorage()

    private val repository = CommunitiesRepositoryImpl(
        api = api,
        json = Json { ignoreUnknownKeys = true },
        tokenStorage = storage
    )

    @Test
    fun `list maps API response to domain models`() = runTest {
        val result = repository.getCommunities()

        assertTrue(result is AuthResult.Success)

        val communities = (result as AuthResult.Success).data

        assertEquals(1, communities.size)
        assertEquals("community-1", communities[0].id)
        assertEquals("Fortal Team", communities[0].name)
        assertEquals(1, api.listCalls)
    }

    @Test
    fun `401 clears token and returns Unauthorized`() = runTest {
        storage.token = "expired-jwt"

        val body = """
            {"error":{"code":"unauthorized","message":"Expired"}}
        """.trimIndent()
            .toResponseBody("application/json".toMediaType())

        api.listResponse = Response.error(401, body)

        val result = repository.getCommunities()

        assertEquals(
            AuthResult.Failure(AuthError.Unauthorized),
            result
        )
        assertNull(storage.token)
        assertEquals(1, storage.clearCalls)
    }

    @Test
    fun `create returns new community`() = runTest {
        val result = repository.createCommunity("New Team")

        assertTrue(result is AuthResult.Success)

        val community = (result as AuthResult.Success).data
        assertEquals("New Team", community.name)
        assertEquals("community-2", community.id)
    }
}
