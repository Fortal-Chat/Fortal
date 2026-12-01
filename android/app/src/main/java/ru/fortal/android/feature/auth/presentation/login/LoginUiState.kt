package ru.fortal.android.feature.auth.presentation.login

import ru.fortal.android.domain.model.AuthError

sealed interface LoginUiState {

    data object Idle : LoginUiState

    data object Loading : LoginUiState

    data class Error(
        val error: AuthError
    ) : LoginUiState

    data class Success(
        val username: String
    ) : LoginUiState
}