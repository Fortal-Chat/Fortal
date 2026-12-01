package ru.fortal.android.feature.auth.presentation.login

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import ru.fortal.android.domain.model.AuthError
import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.domain.usecase.LoginUseCase
import ru.fortal.android.fake.FakeAuthRepository
import ru.fortal.android.testutil.MainDispatcherRule

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeAuthRepository()

    private fun createViewModel() = LoginViewModel(
        LoginUseCase(repository)
    )

    @Test
    fun `initial state is Idle`() {
        val viewModel = createViewModel()

        assertEquals(LoginUiState.Idle, viewModel.uiState.value)
    }

    @Test
    fun `successful login changes state to Success`() = runTest {
        val viewModel = createViewModel()

        viewModel.login("alice", "password123")

        runCurrent()

        assertEquals(
            LoginUiState.Success("alice"),
            viewModel.uiState.value
        )
        assertEquals(1, repository.loginCalls)
    }

    @Test
    fun `invalid credentials show error`() = runTest {
        repository.loginResult = AuthResult.Failure(
            AuthError.InvalidCredentials
        )

        val viewModel = createViewModel()

        viewModel.login("alice", "wrongpassword")

        runCurrent()

        assertEquals(
            LoginUiState.Error(AuthError.InvalidCredentials),
            viewModel.uiState.value
        )
    }

    @Test
    fun `invalid input does not call repository`() = runTest {
        val viewModel = createViewModel()

        viewModel.login("", "password123")

        runCurrent()

        assertEquals(0, repository.loginCalls)
        assertEquals(
            LoginUiState.Error(AuthError.ValidationError),
            viewModel.uiState.value
        )
    }

    @Test
    fun `login trims username but not password`() = runTest {
        val viewModel = createViewModel()

        viewModel.login("  alice  ", "password123")

        runCurrent()

        assertEquals("alice", repository.lastLogin)
    }

    @Test
    fun `clearError returns state to Idle`() = runTest {
        repository.loginResult = AuthResult.Failure(
            AuthError.InvalidCredentials
        )

        val viewModel = createViewModel()

        viewModel.login("alice", "wrongpassword")
        runCurrent()

        viewModel.clearError()

        assertEquals(LoginUiState.Idle, viewModel.uiState.value)
    }

    @Test
    fun `loading blocks duplicate login`() = runTest {
        val viewModel = createViewModel()

        viewModel.login("alice", "password123")
        runCurrent()

        assertEquals(1, repository.loginCalls)
    }


    @Test
    fun `duplicate login requests are ignored`() = runTest {
        val gate = CompletableDeferred<Unit>()
        repository.loginGate = gate

        val viewModel = createViewModel()

        viewModel.login("alice", "password123")
        viewModel.login("alice", "password123")

        assertEquals(
            LoginUiState.Loading,
            viewModel.uiState.value
        )

        runCurrent()

        assertEquals(1, repository.loginCalls)

        gate.complete(Unit)
        runCurrent()

        assertEquals(
            LoginUiState.Success("alice"),
            viewModel.uiState.value
        )
    }

}
