package ru.fortal.android.domain.usecase

import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import ru.fortal.android.domain.model.AuthError
import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.domain.model.Channel
import ru.fortal.android.domain.repository.ChannelsRepository

class ChannelUseCasesTest {

    private class FakeRepository : ChannelsRepository {

        val sample = Channel(
            id = "channel-1",
            communityId = "community-1",
            name = "general",
            type = "text",
            position = 0,
            createdAt = "2026-12-22T00:00:00Z"
        )

        var createCalls = 0
        var renameCalls = 0
        var deleteCalls = 0

        var lastName: String? = null

        override suspend fun getChannels(
            communityId: String
        ) = AuthResult.Success(listOf(sample))

        override suspend fun createChannel(
            communityId: String,
            name: String
        ): AuthResult<Channel> {
            createCalls++
            lastName = name
            return AuthResult.Success(
                sample.copy(name = name)
            )
        }

        override suspend fun renameChannel(
            channelId: String,
            name: String
        ): AuthResult<Channel> {
            renameCalls++
            lastName = name
            return AuthResult.Success(
                sample.copy(name = name)
            )
        }

        override suspend fun deleteChannel(
            channelId: String
        ): AuthResult<Unit> {
            deleteCalls++
            return AuthResult.Success(Unit)
        }
    }

    private val repository = FakeRepository()

    @Test
    fun `list returns community channels`() = runTest {
        val result = GetChannelsUseCase(repository)(
            "community-1"
        )

        assertTrue(result is AuthResult.Success)
        assertEquals(
            "general",
            (result as AuthResult.Success).data[0].name
        )
    }

    @Test
    fun `invalid create name does not call API`() = runTest {
        val result = CreateChannelUseCase(repository)(
            "community-1",
            "My Channel"
        )

        assertEquals(
            AuthResult.Failure(AuthError.ValidationError),
            result
        )
        assertEquals(0, repository.createCalls)
    }

    @Test
    fun `valid create name is passed unchanged`() = runTest {
        val result = CreateChannelUseCase(repository)(
            "community-1",
            "text_1"
        )

        assertTrue(result is AuthResult.Success)
        assertEquals("text_1", repository.lastName)
        assertEquals(1, repository.createCalls)
    }

    @Test
    fun `invalid rename name is rejected`() = runTest {
        val result = RenameChannelUseCase(repository)(
            "channel-1",
            "new name"
        )

        assertEquals(
            AuthResult.Failure(AuthError.ValidationError),
            result
        )
        assertEquals(0, repository.renameCalls)
    }

    @Test
    fun `valid rename reaches repository`() = runTest {
        val result = RenameChannelUseCase(repository)(
            "channel-1",
            "offtopic"
        )

        assertTrue(result is AuthResult.Success)
        assertEquals("offtopic", repository.lastName)
        assertEquals(1, repository.renameCalls)
    }

    @Test
    fun `delete reaches repository`() = runTest {
        val result = DeleteChannelUseCase(repository)(
            "channel-1"
        )

        assertEquals(
            AuthResult.Success(Unit),
            result
        )
        assertEquals(1, repository.deleteCalls)
    }
}
