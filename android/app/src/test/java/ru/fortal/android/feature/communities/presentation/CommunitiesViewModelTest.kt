package ru.fortal.android.feature.communities.presentation

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import ru.fortal.android.domain.model.AuthError
import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.domain.usecase.CreateCommunityUseCase
import ru.fortal.android.domain.usecase.GetCommunitiesUseCase
import ru.fortal.android.fake.FakeCommunitiesRepository
import ru.fortal.android.testutil.MainDispatcherRule

@OptIn(ExperimentalCoroutinesApi::class)
class CommunitiesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeCommunitiesRepository()

    private fun createViewModel() = CommunitiesViewModel(
        getCommunitiesUseCase = GetCommunitiesUseCase(repository),
        createCommunityUseCase = CreateCommunityUseCase(repository)
    )

    @Test
    fun `loads communities on initialization`() = runTest {
        val viewModel = createViewModel()

        assertTrue(viewModel.uiState.value.isLoading)

        runCurrent()

        val state = viewModel.uiState.value

        assertFalse(state.isLoading)
        assertNull(state.loadError)
        assertEquals(1, state.communities.size)
        assertEquals(
            "Fortal Team",
            state.communities.first().name
        )
        assertEquals(1, repository.listCalls)
    }

    @Test
    fun `empty list is a valid state`() = runTest {
        repository.listResult = AuthResult.Success(emptyList())

        val viewModel = createViewModel()
        runCurrent()

        val state = viewModel.uiState.value

        assertFalse(state.isLoading)
        assertTrue(state.communities.isEmpty())
        assertNull(state.loadError)
    }

    @Test
    fun `loading error can be retried`() = runTest {
        repository.listResult = AuthResult.Failure(
            AuthError.NetworkError
        )

        val viewModel = createViewModel()
        runCurrent()

        assertEquals(
            AuthError.NetworkError,
            viewModel.uiState.value.loadError
        )

        repository.listResult = AuthResult.Success(
            listOf(repository.sampleCommunity)
        )

        viewModel.loadCommunities()
        runCurrent()

        assertNull(viewModel.uiState.value.loadError)
        assertEquals(
            1,
            viewModel.uiState.value.communities.size
        )
        assertEquals(2, repository.listCalls)
    }

    @Test
    fun `creating community adds it to the list`() = runTest {
        val viewModel = createViewModel()
        runCurrent()

        viewModel.showCreateDialog()

        assertTrue(
            viewModel.uiState.value.isCreateDialogVisible
        )

        viewModel.createCommunity("  Gaming Hub  ")
        runCurrent()

        val state = viewModel.uiState.value

        assertFalse(state.isCreating)
        assertFalse(state.isCreateDialogVisible)
        assertNull(state.createError)
        assertEquals(2, state.communities.size)
        assertEquals(
            "Gaming Hub",
            state.communities.last().name
        )
        assertEquals("Gaming Hub", repository.lastCreatedName)
        assertEquals(1, repository.createCalls)
    }

    @Test
    fun `invalid name does not call repository`() = runTest {
        val viewModel = createViewModel()
        runCurrent()

        viewModel.showCreateDialog()
        viewModel.createCommunity("a")
        runCurrent()

        assertEquals(
            AuthError.ValidationError,
            viewModel.uiState.value.createError
        )
        assertTrue(
            viewModel.uiState.value.isCreateDialogVisible
        )
        assertFalse(viewModel.uiState.value.isCreating)
        assertEquals(0, repository.createCalls)
    }

    @Test
    fun `creation error keeps dialog open`() = runTest {
        repository.createResult = AuthResult.Failure(
            AuthError.ServerError
        )

        val viewModel = createViewModel()
        runCurrent()

        viewModel.showCreateDialog()
        viewModel.createCommunity("Gaming Hub")
        runCurrent()

        assertEquals(
            AuthError.ServerError,
            viewModel.uiState.value.createError
        )
        assertTrue(
            viewModel.uiState.value.isCreateDialogVisible
        )

        viewModel.hideCreateDialog()

        assertFalse(
            viewModel.uiState.value.isCreateDialogVisible
        )
        assertNull(viewModel.uiState.value.createError)
    }

    @Test
    fun `unauthorized response marks session expired`() = runTest {
        repository.listResult = AuthResult.Failure(
            AuthError.Unauthorized
        )

        val viewModel = createViewModel()
        runCurrent()

        assertTrue(viewModel.uiState.value.sessionExpired)
        assertFalse(viewModel.uiState.value.isLoading)

        viewModel.loadCommunities()

        assertEquals(1, repository.listCalls)
    }

    @Test
    fun `unauthorized creation marks session expired`() = runTest {
        repository.createResult = AuthResult.Failure(
            AuthError.Unauthorized
        )

        val viewModel = createViewModel()
        runCurrent()

        viewModel.showCreateDialog()
        viewModel.createCommunity("Gaming Hub")
        runCurrent()

        val state = viewModel.uiState.value

        assertTrue(state.sessionExpired)
        assertFalse(state.isCreateDialogVisible)
        assertTrue(state.communities.isEmpty())
    }

    @Test
    fun `double submit does not create duplicates`() = runTest {
        val gate = CompletableDeferred<Unit>()
        repository.createGate = gate

        val viewModel = createViewModel()
        runCurrent()

        viewModel.showCreateDialog()
        viewModel.createCommunity("Gaming Hub")

        runCurrent()

        assertTrue(viewModel.uiState.value.isCreating)
        assertEquals(1, repository.createCalls)

        viewModel.createCommunity("Another Hub")
        viewModel.loadCommunities()
        runCurrent()

        assertEquals(1, repository.createCalls)
        assertEquals(1, repository.listCalls)

        gate.complete(Unit)
        runCurrent()

        assertFalse(viewModel.uiState.value.isCreating)
        assertEquals(
            2,
            viewModel.uiState.value.communities.size
        )
    }
}
