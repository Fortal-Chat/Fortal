package ru.fortal.android.feature.auth.presentation.session

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import ru.fortal.android.domain.model.AuthError
import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.domain.usecase.LogoutUseCase
import ru.fortal.android.domain.usecase.RestoreSessionUseCase
import ru.fortal.android.fake.FakeSessionRepository
import ru.fortal.android.testutil.MainDispatcherRule

@OptIn(ExperimentalCoroutinesApi::class)
class SessionViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeSessionRepository()

    private fun createViewModel() = SessionViewModel(
        RestoreSessionUseCase(repository),
        LogoutUseCase(repository)
    )

    @Test
    fun `restores valid session on initialization`() = runTest {
        val viewModel = createViewModel()

        runCurrent()

        assertEquals(
            SessionUiState.Authenticated("alice"),
            viewModel.uiState.value
        )
        assertEquals(1, repository.restoreCalls)
    }

    @Test
    fun `missing token results in Unauthenticated`() = runTest {
        repository.restoreResult = AuthResult.Failure(
            AuthError.Unauthorized
        )

        val viewModel = createViewModel()

        runCurrent()

        assertEquals(
            SessionUiState.Unauthenticated,
            viewModel.uiState.value
        )
    }

    @Test
    fun `network failure does not force logout`() = runTest {
        repository.restoreResult = AuthResult.Failure(
            AuthError.NetworkError
        )

        val viewModel = createViewModel()

        runCurrent()

        assertEquals(
            SessionUiState.Error(AuthError.NetworkError),
            viewModel.uiState.value
        )
        assertEquals(0, repository.logoutCalls)
    }

    @Test
    fun `retry restores session after network failure`() = runTest {
        repository.restoreResult = AuthResult.Failure(
            AuthError.NetworkError
        )

        val viewModel = createViewModel()
        runCurrent()

        repository.restoreResult = AuthResult.Success(
            ru.fortal.android.domain.model.UserProfile(
                id = "user-1",
                username = "alice",
                email = "alice@example.com",
                createdAt = "2026-11-30T00:00:00Z"
            )
        )

        viewModel.restoreSession()
        runCurrent()

        assertEquals(
            SessionUiState.Authenticated("alice"),
            viewModel.uiState.value
        )
        assertEquals(2, repository.restoreCalls)
    }

    @Test
    fun `logout clears session`() = runTest {
        val viewModel = createViewModel()
        runCurrent()

        viewModel.logout()
        runCurrent()

        assertEquals(
            SessionUiState.Unauthenticated,
            viewModel.uiState.value
        )
        assertEquals(1, repository.logoutCalls)
    }

    @Test
    fun `authentication event updates session`() = runTest {
        repository.restoreResult = AuthResult.Failure(
            AuthError.Unauthorized
        )

        val viewModel = createViewModel()
        runCurrent()

        viewModel.onAuthenticated("bob")

        assertEquals(
            SessionUiState.Authenticated("bob"),
            viewModel.uiState.value
        )
    }


    @Test
    fun `successful login updates session state`() = runTest {
        repository.restoreResult = AuthResult.Failure(
            AuthError.Unauthorized
        )

        val viewModel = createViewModel()
        runCurrent()

        viewModel.onAuthenticated("bob")

        assertEquals(
            SessionUiState.Authenticated("bob"),
            viewModel.uiState.value
        )
    }


    @Test
    fun `logout cancels pending session restoration`() = runTest {
        val gate = CompletableDeferred<Unit>()
        repository.restoreGate = gate

        val viewModel = createViewModel()

        // Запускаем восстановление, но не завершаем запрос
        runCurrent()

        assertEquals(1, repository.restoreCalls)
        assertEquals(
            SessionUiState.Checking,
            viewModel.uiState.value
        )

        // Пользователь выходит во время восстановления
        viewModel.logout()

        runCurrent()

        assertEquals(1, repository.logoutCalls)
        assertEquals(
            SessionUiState.Unauthenticated,
            viewModel.uiState.value
        )

        // Старый запрос больше не должен влиять на состояние
        gate.complete(Unit)
        runCurrent()

        assertEquals(
            SessionUiState.Unauthenticated,
            viewModel.uiState.value
        )
    }


}
