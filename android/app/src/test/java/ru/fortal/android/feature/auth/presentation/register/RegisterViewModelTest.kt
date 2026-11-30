package ru.fortal.android.feature.auth.presentation.register

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import ru.fortal.android.domain.model.AuthError
import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.domain.usecase.RegisterUseCase
import ru.fortal.android.fake.FakeAuthRepository
import ru.fortal.android.testutil.MainDispatcherRule

@OptIn(ExperimentalCoroutinesApi::class)
class RegisterViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeAuthRepository()

    private fun createViewModel() = RegisterViewModel(
        RegisterUseCase(repository)
    )

    @Test
    fun `initial state is Idle`() {
        val viewModel = createViewModel()

        assertEquals(RegisterUiState.Idle, viewModel.uiState.value)
    }

    @Test
    fun `successful registration changes state to Success`() = runTest {
        val viewModel = createViewModel()

        viewModel.register(
            "alice",
            "alice@example.com",
            "password123"
        )

        runCurrent()

        assertEquals(
            RegisterUiState.Success("alice"),
            viewModel.uiState.value
        )
        assertEquals(1, repository.registerCalls)
    }

    @Test
    fun `username taken shows correct error`() = runTest {
        repository.registerResult = AuthResult.Failure(
            AuthError.UsernameTaken
        )

        val viewModel = createViewModel()

        viewModel.register(
            "alice",
            "alice@example.com",
            "password123"
        )

        runCurrent()

        assertEquals(
            RegisterUiState.Error(AuthError.UsernameTaken),
            viewModel.uiState.value
        )
    }

    @Test
    fun `email taken shows correct error`() = runTest {
        repository.registerResult = AuthResult.Failure(
            AuthError.EmailTaken
        )

        val viewModel = createViewModel()

        viewModel.register(
            "alice",
            "alice@example.com",
            "password123"
        )

        runCurrent()

        assertEquals(
            RegisterUiState.Error(AuthError.EmailTaken),
            viewModel.uiState.value
        )
    }

    @Test
    fun `invalid registration does not call repository`() = runTest {
        val viewModel = createViewModel()

        viewModel.register(
            "abc",
            "invalid-email",
            "123"
        )

        runCurrent()

        assertEquals(0, repository.registerCalls)
        assertEquals(
            RegisterUiState.Error(AuthError.ValidationError),
            viewModel.uiState.value
        )
    }

    @Test
    fun `username is trimmed before registration`() = runTest {
        val viewModel = createViewModel()

        viewModel.register(
            "  alice  ",
            "alice@example.com",
            "password123"
        )

        runCurrent()

        assertEquals("alice", repository.lastUsername)
    }

    @Test
    fun `clearError resets registration form state`() = runTest {
        repository.registerResult = AuthResult.Failure(
            AuthError.UsernameTaken
        )

        val viewModel = createViewModel()

        viewModel.register(
            "alice",
            "alice@example.com",
            "password123"
        )

        runCurrent()

        viewModel.clearError()

        assertEquals(RegisterUiState.Idle, viewModel.uiState.value)
    }


    @Test
    fun `duplicate registration requests are ignored`() = runTest {
        val gate = CompletableDeferred<Unit>()
        repository.registerGate = gate

        val viewModel = createViewModel()

        viewModel.register(
            "alice",
            "alice@example.com",
            "password123"
        )

        viewModel.register(
            "alice",
            "alice@example.com",
            "password123"
        )

        assertEquals(
            RegisterUiState.Loading,
            viewModel.uiState.value
        )

        runCurrent()

        assertEquals(1, repository.registerCalls)

        gate.complete(Unit)
        runCurrent()

        assertEquals(
            RegisterUiState.Success("alice"),
            viewModel.uiState.value
        )
    }
}
