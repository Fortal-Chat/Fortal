package ru.fortal.android.feature.channels.presentation

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import ru.fortal.android.domain.model.AuthError
import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.domain.usecase.CreateChannelUseCase
import ru.fortal.android.domain.usecase.DeleteChannelUseCase
import ru.fortal.android.domain.usecase.GetChannelsUseCase
import ru.fortal.android.domain.usecase.RenameChannelUseCase
import ru.fortal.android.domain.usecase.RestoreSessionUseCase
import ru.fortal.android.fake.FakeChannelsRepository
import ru.fortal.android.fake.FakeSessionRepository
import ru.fortal.android.testutil.MainDispatcherRule

@OptIn(ExperimentalCoroutinesApi::class)
class ChannelsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeChannelsRepository()
    private val sessionRepository = FakeSessionRepository()

    private fun createViewModel() = ChannelsViewModel(
        getChannels = GetChannelsUseCase(repository),
        createChannel = CreateChannelUseCase(repository),
        renameChannel = RenameChannelUseCase(repository),
        deleteChannel = DeleteChannelUseCase(repository),
        restoreSession = RestoreSessionUseCase(
            sessionRepository
        )
    )

    private fun open(
        viewModel: ChannelsViewModel,
        ownerId: String = "user-1"
    ) {
        viewModel.openCommunity(
            communityId = "community-1",
            communityName = "Fortal Team",
            ownerId = ownerId
        )
    }

    @Test
    fun `owner loads channels sorted by position`() = runTest {
        repository.listResult = AuthResult.Success(
            listOf(repository.random, repository.general)
        )

        val viewModel = createViewModel()
        open(viewModel)

        assertTrue(viewModel.uiState.value.isLoading)

        runCurrent()

        val state = viewModel.uiState.value

        assertTrue(state.isOwner)
        assertFalse(state.isLoading)
        assertNull(state.loadError)
        assertEquals("Fortal Team", state.communityName)
        assertEquals(
            listOf("general", "random"),
            state.channels.map { it.name }
        )
        assertEquals(1, repository.listCalls)
        assertEquals(1, sessionRepository.restoreCalls)
    }

    @Test
    fun `empty channels list is valid`() = runTest {
        repository.listResult = AuthResult.Success(emptyList())

        val viewModel = createViewModel()
        open(viewModel)
        runCurrent()

        val state = viewModel.uiState.value

        assertFalse(state.isLoading)
        assertTrue(state.channels.isEmpty())
        assertNull(state.loadError)
    }

    @Test
    fun `regular member cannot manage channels`() = runTest {
        val viewModel = createViewModel()
        open(viewModel, ownerId = "another-user")
        runCurrent()

        assertFalse(viewModel.uiState.value.isOwner)
        assertEquals(2, viewModel.uiState.value.channels.size)

        viewModel.showCreateDialog()
        viewModel.showRenameDialog("channel-1")
        viewModel.showDeleteDialog("channel-1")
        viewModel.submitName()
        viewModel.confirmDelete()

        assertNull(viewModel.uiState.value.dialog)
        assertEquals(0, repository.createCalls)
        assertEquals(0, repository.renameCalls)
        assertEquals(0, repository.deleteCalls)
    }

    @Test
    fun `loading error can be retried`() = runTest {
        repository.listResult = AuthResult.Failure(
            AuthError.NetworkError
        )

        val viewModel = createViewModel()
        open(viewModel)
        runCurrent()

        assertEquals(
            AuthError.NetworkError,
            viewModel.uiState.value.loadError
        )

        repository.listResult = AuthResult.Success(
            listOf(repository.general)
        )

        viewModel.refresh()
        runCurrent()

        assertNull(viewModel.uiState.value.loadError)
        assertEquals(1, viewModel.uiState.value.channels.size)
        assertEquals(2, repository.listCalls)
        assertEquals(1, sessionRepository.restoreCalls)
    }

    @Test
    fun `creating channel adds it to the list`() = runTest {
        val viewModel = createViewModel()
        open(viewModel)
        runCurrent()

        viewModel.showCreateDialog()
        viewModel.onNameChanged("off-topic")

        val dialog = viewModel.uiState.value.dialog
                as ChannelDialogState.Create

        assertEquals("off-topic", dialog.name)
        assertTrue(viewModel.uiState.value.canSubmitName)

        viewModel.submitName()
        runCurrent()

        val state = viewModel.uiState.value

        assertEquals(3, state.channels.size)
        assertEquals("off-topic", state.channels.last().name)
        assertNull(state.dialog)
        assertFalse(state.isBusy)
        assertEquals("off-topic", repository.lastName)
        assertEquals(1, repository.createCalls)
    }

    @Test
    fun `invalid name is rejected locally`() = runTest {
        val viewModel = createViewModel()
        open(viewModel)
        runCurrent()

        viewModel.showCreateDialog()
        viewModel.onNameChanged("My Channel")

        assertFalse(viewModel.uiState.value.canSubmitName)

        viewModel.submitName()

        val dialog = viewModel.uiState.value.dialog
                as ChannelDialogState.Create

        assertEquals(
            AuthError.ValidationError,
            dialog.error
        )
        assertEquals(0, repository.createCalls)

        viewModel.onNameChanged("my-channel")

        val updated = viewModel.uiState.value.dialog
                as ChannelDialogState.Create

        assertNull(updated.error)
        assertEquals("my-channel", updated.name)
        assertTrue(viewModel.uiState.value.canSubmitName)
    }

    @Test
    fun `409 is displayed as field error`() = runTest {
        repository.createResult = AuthResult.Failure(
            AuthError.ChannelNameTaken
        )

        val viewModel = createViewModel()
        open(viewModel)
        runCurrent()

        viewModel.showCreateDialog()
        viewModel.onNameChanged("general")
        viewModel.submitName()
        runCurrent()

        val state = viewModel.uiState.value
        val dialog = state.dialog as ChannelDialogState.Create

        assertEquals("general", dialog.name)
        assertEquals(AuthError.ChannelNameTaken, dialog.error)
        assertFalse(state.isBusy)
        assertEquals(2, state.channels.size)
    }

    @Test
    fun `dismiss dialog clears name and error`() = runTest {
        repository.createResult = AuthResult.Failure(
            AuthError.ChannelNameTaken
        )

        val viewModel = createViewModel()
        open(viewModel)
        runCurrent()

        viewModel.showCreateDialog()
        viewModel.onNameChanged("general")
        viewModel.submitName()
        runCurrent()

        viewModel.dismissDialog()

        assertNull(viewModel.uiState.value.dialog)

        viewModel.showCreateDialog()

        val dialog = viewModel.uiState.value.dialog
                as ChannelDialogState.Create

        assertEquals("", dialog.name)
        assertNull(dialog.error)
        assertFalse(viewModel.uiState.value.canSubmitName)
    }

    @Test
    fun `renaming channel updates existing item`() = runTest {
        val viewModel = createViewModel()
        open(viewModel)
        runCurrent()

        viewModel.showRenameDialog("channel-1")

        val dialog = viewModel.uiState.value.dialog
                as ChannelDialogState.Rename

        assertEquals("channel-1", dialog.channelId)
        assertEquals("general", dialog.name)

        viewModel.onNameChanged("offtopic")
        viewModel.submitName()
        runCurrent()

        val state = viewModel.uiState.value

        assertEquals(
            listOf("offtopic", "random"),
            state.channels.map { it.name }
        )
        assertEquals(2, state.channels.size)
        assertEquals(1, repository.renameCalls)
        assertNull(state.dialog)
    }

    @Test
    fun `rename conflict keeps rename dialog open`() = runTest {
        repository.renameResult = AuthResult.Failure(
            AuthError.ChannelNameTaken
        )

        val viewModel = createViewModel()
        open(viewModel)
        runCurrent()

        viewModel.showRenameDialog("channel-1")
        viewModel.onNameChanged("random")
        viewModel.submitName()
        runCurrent()

        val dialog = viewModel.uiState.value.dialog
                as ChannelDialogState.Rename

        assertEquals("random", dialog.name)
        assertEquals(AuthError.ChannelNameTaken, dialog.error)
        assertEquals(1, repository.renameCalls)
        assertFalse(viewModel.uiState.value.isBusy)
    }

    @Test
    fun `deleting channel compacts local positions`() = runTest {
        val viewModel = createViewModel()
        open(viewModel)
        runCurrent()

        viewModel.showDeleteDialog("channel-1")
        viewModel.confirmDelete()
        runCurrent()

        val state = viewModel.uiState.value

        assertEquals(1, state.channels.size)
        assertEquals("channel-2", state.channels[0].id)
        assertEquals(0, state.channels[0].position)
        assertNull(state.dialog)
        assertEquals(1, repository.deleteCalls)
    }

    @Test
    fun `failed delete keeps confirmation open`() = runTest {
        repository.deleteResult = AuthResult.Failure(
            AuthError.ServerError
        )

        val viewModel = createViewModel()
        open(viewModel)
        runCurrent()

        viewModel.showDeleteDialog("channel-1")
        viewModel.confirmDelete()
        runCurrent()

        val dialog = viewModel.uiState.value.dialog
                as ChannelDialogState.Delete

        assertEquals("channel-1", dialog.channelId)
        assertEquals(AuthError.ServerError, dialog.error)
        assertEquals(2, viewModel.uiState.value.channels.size)
        assertFalse(viewModel.uiState.value.isBusy)
    }

    @Test
    fun `401 on loading expires session`() = runTest {
        repository.listResult = AuthResult.Failure(
            AuthError.Unauthorized
        )

        val viewModel = createViewModel()
        open(viewModel)
        runCurrent()

        val state = viewModel.uiState.value

        assertTrue(state.sessionExpired)
        assertFalse(state.isLoading)
        assertTrue(state.channels.isEmpty())

        viewModel.refresh()

        assertEquals(1, repository.listCalls)
    }

    @Test
    fun `401 on creating expires session`() = runTest {
        repository.createResult = AuthResult.Failure(
            AuthError.Unauthorized
        )

        val viewModel = createViewModel()
        open(viewModel)
        runCurrent()

        viewModel.showCreateDialog()
        viewModel.onNameChanged("gaming")
        viewModel.submitName()
        runCurrent()

        val state = viewModel.uiState.value

        assertTrue(state.sessionExpired)
        assertNull(state.dialog)
        assertFalse(state.isBusy)
        assertTrue(state.channels.isEmpty())
    }

    @Test
    fun `401 on deleting expires session`() = runTest {
        repository.deleteResult = AuthResult.Failure(
            AuthError.Unauthorized
        )

        val viewModel = createViewModel()
        open(viewModel)
        runCurrent()

        viewModel.showDeleteDialog("channel-1")
        viewModel.confirmDelete()
        runCurrent()

        assertTrue(viewModel.uiState.value.sessionExpired)
        assertNull(viewModel.uiState.value.dialog)
        assertEquals(1, repository.deleteCalls)
    }

    @Test
    fun `double submit sends one create request`() = runTest {
        val gate = CompletableDeferred<Unit>()
        repository.createGate = gate

        val viewModel = createViewModel()
        open(viewModel)
        runCurrent()

        viewModel.showCreateDialog()
        viewModel.onNameChanged("gaming")
        viewModel.submitName()
        runCurrent()

        assertTrue(viewModel.uiState.value.isBusy)
        assertEquals(1, repository.createCalls)

        viewModel.submitName()
        viewModel.dismissDialog()
        viewModel.refresh()
        runCurrent()

        assertEquals(1, repository.createCalls)
        assertEquals(1, repository.listCalls)

        gate.complete(Unit)
        runCurrent()

        assertFalse(viewModel.uiState.value.isBusy)
        assertNull(viewModel.uiState.value.dialog)
        assertEquals(3, viewModel.uiState.value.channels.size)
    }

    @Test
    fun `refresh is blocked while dialog is open`() = runTest {
        val viewModel = createViewModel()
        open(viewModel)
        runCurrent()

        viewModel.showCreateDialog()
        viewModel.refresh()
        runCurrent()

        assertEquals(1, repository.listCalls)
        assertTrue(
            viewModel.uiState.value.dialog
                    is ChannelDialogState.Create
        )
    }

    @Test
    fun `expired session prevents loading channels`() = runTest {
        sessionRepository.restoreResult = AuthResult.Failure(
            AuthError.Unauthorized
        )

        val viewModel = createViewModel()
        open(viewModel)
        runCurrent()

        assertTrue(viewModel.uiState.value.sessionExpired)
        assertEquals(0, repository.listCalls)
    }


    @Test
    fun `channel name validation updates while typing`() = runTest {
        val viewModel = createViewModel()

        open(viewModel)
        runCurrent()

        viewModel.showCreateDialog()
        viewModel.onNameChanged("My Channel")

        assertTrue(viewModel.uiState.value.isNameInvalid)
        assertFalse(viewModel.uiState.value.canSubmitName)

        viewModel.onNameChanged("my-channel")

        assertFalse(viewModel.uiState.value.isNameInvalid)
        assertTrue(viewModel.uiState.value.canSubmitName)
    }

}
