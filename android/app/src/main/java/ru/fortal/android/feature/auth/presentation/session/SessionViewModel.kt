package ru.fortal.android.feature.auth.presentation.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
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

    init {
        restoreSession()
    }

    fun restoreSession() {
        viewModelScope.launch {
            _uiState.value = SessionUiState.Checking

            when (val result = restoreSessionUseCase()) {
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
        _uiState.value = SessionUiState.Authenticated(
            username = username
        )
    }

    fun logout() {
        viewModelScope.launch {
            _uiState.value = SessionUiState.LoggingOut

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