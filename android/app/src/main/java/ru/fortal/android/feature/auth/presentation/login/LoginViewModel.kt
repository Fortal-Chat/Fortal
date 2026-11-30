package ru.fortal.android.feature.auth.presentation.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.fortal.android.domain.model.AuthError
import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.domain.usecase.LoginUseCase
import ru.fortal.android.domain.validation.AuthValidator
import javax.inject.Inject

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val loginUseCase: LoginUseCase
) : ViewModel() {

    private val _uiState =
        MutableStateFlow<LoginUiState>(LoginUiState.Idle)

    val uiState = _uiState.asStateFlow()

    fun login(login: String, password: String) {
        if (_uiState.value == LoginUiState.Loading) return

        if (!AuthValidator.isValidLogin(login, password)) {
            _uiState.value = LoginUiState.Error(
                AuthError.ValidationError
            )
            return
        }

        // Состояние меняется синхронно до запуска корутины
        _uiState.value = LoginUiState.Loading

        viewModelScope.launch {
            when (val result = loginUseCase(login.trim(), password)) {
                is AuthResult.Success -> {
                    _uiState.value = LoginUiState.Success(
                        username = result.data.username
                    )
                }

                is AuthResult.Failure -> {
                    _uiState.value = LoginUiState.Error(
                        error = result.error
                    )
                }
            }
        }
    }

    fun clearError() {
        if (_uiState.value is LoginUiState.Error) {
            _uiState.value = LoginUiState.Idle
        }
    }
}