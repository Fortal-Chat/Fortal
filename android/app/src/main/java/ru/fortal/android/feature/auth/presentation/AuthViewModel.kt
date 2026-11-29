package ru.fortal.android.feature.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.fortal.android.domain.model.AuthError
import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.domain.usecases.LoginUseCase
import ru.fortal.android.domain.usecases.LogoutUseCase
import ru.fortal.android.domain.usecases.RegisterUseCase
import ru.fortal.android.domain.usecases.RestoreSessionUseCase
import javax.inject.Inject

class AuthViewModel @Inject constructor(
    private val loginUseCase: LoginUseCase,
    private val registerUseCase: RegisterUseCase,
    private val restoreSessionUseCase: RestoreSessionUseCase,
    private val logoutUseCase: LogoutUseCase
): ViewModel() {
    private val _uiState = MutableStateFlow<AuthUiState>(
        AuthUiState.CheckingSession
    )

    val uiState = _uiState.asStateFlow()

    init {
        restoreSession()
    }

    fun restoreSession() {
        if(_uiState.value == AuthUiState.Loading) return

        viewModelScope.launch {
            _uiState.value = AuthUiState.CheckingSession

            when (val result = restoreSessionUseCase()) {
                is AuthResult.Success -> {
                    _uiState.value = AuthUiState.Authenticated(
                        username = result.data.username
                    )
                }
                is AuthResult.Failure -> {
                    _uiState.value = when (result.error) {
                        AuthError.NetworkError,
                        AuthError.ServerError,
                        AuthError.UnknownError -> {
                            AuthUiState.SessionCheckFailed(
                                result.error
                            )
                        }
                        else -> AuthUiState.Unauthenticated()
                    }
                }
            }
        }
    }

    fun login(
        login: String,
        password: String
    ) {
        if (_uiState.value == AuthUiState.Loading) return

        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading

            when(val result = loginUseCase(login, password)) {
                is AuthResult.Success -> {
                    _uiState.value = AuthUiState.Authenticated(
                        username = result.data.username
                    )
                }

                is AuthResult.Failure -> {
                    _uiState.value = AuthUiState.Unauthenticated(
                        error = result.error
                    )
                }
            }
        }
    }

    fun register(
        username: String,
        email: String,
        password: String
    ) {
        if (_uiState.value == AuthUiState.Loading) return

        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading

            when(
                val result = registerUseCase(
                    username = username,
                    email = email,
                    password = password
                )
            ) {
                is AuthResult.Success -> {
                    _uiState.value = AuthUiState.Authenticated(
                        username = result.data.username
                    )
                }
                is AuthResult.Failure -> {
                    _uiState.value = AuthUiState.Unauthenticated(
                        error = result.error
                    )
                }
            }
        }
    }

    fun logout() {
        if(_uiState.value == AuthUiState.Loading) return

        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading

            try {
                logoutUseCase()
                _uiState.value = AuthUiState.Unauthenticated()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = AuthUiState.SessionCheckFailed(
                    AuthError.UnknownError
                )
            }
        }
    }
}