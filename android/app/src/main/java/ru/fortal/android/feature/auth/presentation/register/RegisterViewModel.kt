package ru.fortal.android.feature.auth.presentation.register

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.fortal.android.domain.model.AuthError
import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.domain.usecase.RegisterUseCase
import ru.fortal.android.domain.validation.AuthValidator
import javax.inject.Inject

@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val registerUseCase: RegisterUseCase
) : ViewModel() {

    private val _uiState =
        MutableStateFlow<RegisterUiState>(
            RegisterUiState.Idle
        )

    val uiState = _uiState.asStateFlow()

    fun register(
        username: String,
        email: String,
        password: String
    ) {
        if (_uiState.value == RegisterUiState.Loading) return

        if (!AuthValidator.isValidRegistration(
                username,
                email,
                password
            )
        ) {
            _uiState.value = RegisterUiState.Error(
                AuthError.ValidationError
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = RegisterUiState.Loading

            when (
                val result = registerUseCase(
                    username = username.trim(),
                    email = email.trim(),
                    password = password
                )
            ) {
                is AuthResult.Success -> {
                    _uiState.value = RegisterUiState.Success(
                        username = result.data.username
                    )
                }

                is AuthResult.Failure -> {
                    _uiState.value = RegisterUiState.Error(
                        error = result.error
                    )
                }
            }
        }
    }

    fun clearError() {
        if (_uiState.value is RegisterUiState.Error) {
            _uiState.value = RegisterUiState.Idle
        }
    }
}