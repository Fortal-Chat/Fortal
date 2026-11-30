package ru.fortal.android.feature.auth.presentation.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.fortal.android.domain.model.AuthError
import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.domain.usecase.LogoutUseCase
import ru.fortal.android.domain.usecase.RestoreSessionUseCase
import javax.inject.Inject

@HiltViewModel
class SessionViewModel @Inject constructor(
    private val restoreSessionUseCase: RestoreSessionUseCase,
    private val logoutUseCase: LogoutUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow<SessionUiState>(SessionUiState.Checking)

    val uiState = _uiState.asStateFlow()

    private var restoreJob: Job? = null
    private var operationId = 0L

    init {
        restoreSession()
    }

    fun restoreSession() {
        if (_uiState.value == SessionUiState.LoggingOut) return

        restoreJob?.cancel()

        val currentOperation = ++operationId

        _uiState.value = SessionUiState.Checking

        restoreJob = viewModelScope.launch {
            val result = restoreSessionUseCase()

            // Игнорируем результат устаревшей операции
            if (currentOperation != operationId) return@launch

            when (result) {
                is AuthResult.Success -> {
                    _uiState.value = SessionUiState.Authenticated(
                        username = result.data.username
                    )
                }

                is AuthResult.Failure -> {
                    _uiState.value = when (result.error) {
                        AuthError.NetworkError,
                        AuthError.ServerError,
                        AuthError.UnknownError ->
                            SessionUiState.Error(result.error)

                        else -> SessionUiState.Unauthenticated
                    }
                }
            }
        }
    }

    fun onAuthenticated(username: String) {
        if (_uiState.value == SessionUiState.LoggingOut) return

        operationId++

        // Отменяем незавершённый запрос
        restoreJob?.cancel()
        restoreJob = null

        _uiState.value = SessionUiState.Authenticated(
            username = username
        )
    }

    fun logout() {
        if (_uiState.value == SessionUiState.LoggingOut) return

        operationId++
        restoreJob?.cancel()
        restoreJob = null

        _uiState.value = SessionUiState.LoggingOut

        viewModelScope.launch {
            try {
                logoutUseCase()
                _uiState.value = SessionUiState.Unauthenticated
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = SessionUiState.Error(
                    AuthError.UnknownError
                )
            }
        }
    }
}