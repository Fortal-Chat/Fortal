package ru.fortal.android.domain.usecase

import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import ru.fortal.android.domain.model.AuthError
import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.domain.model.Community
import ru.fortal.android.domain.repository.CommunitiesRepository

class CreateCommunityUseCaseTest {

    private class FakeRepository : CommunitiesRepository {
        var receivedName: String? = null

        override suspend fun getCommunities() =
            AuthResult.Success(emptyList<Community>())

        override suspend fun createCommunity(
            name: String
        ): AuthResult<Community> {
            receivedName = name

            return AuthResult.Success(
                Community(
                    id = "community-1",
                    name = name,
                    ownerId = "user-1",
                    createdAt = "2026-12-19T00:00:00Z"
                )
            )
        }
    }

    private val repository = FakeRepository()
    private val useCase = CreateCommunityUseCase(repository)

    @Test
    fun `invalid names are rejected locally`() = runTest {
        val invalidNames = listOf(
            "",
            " ",
            "a",
            "a".repeat(101)
        )

        invalidNames.forEach { name ->
            assertEquals(
                AuthResult.Failure(AuthError.ValidationError),
                useCase(name)
            )
        }

        assertNull(repository.receivedName)
    }

    @Test
    fun `valid name is trimmed before sending`() = runTest {
        val result = useCase("  Fortal Team  ")

        assertTrue(result is AuthResult.Success)
        assertEquals(
            "Fortal Team",
            repository.receivedName
        )
    }

    @Test
    fun `boundary lengths are accepted`() = runTest {
        val shortest = useCase("ab")
        val longest = useCase("a".repeat(100))

        assertTrue(shortest is AuthResult.Success)
        assertTrue(longest is AuthResult.Success)
    }
}
