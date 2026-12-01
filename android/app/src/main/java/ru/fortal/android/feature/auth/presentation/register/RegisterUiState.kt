package ru.fortal.android.feature.auth.presentation.register

import ru.fortal.android.domain.model.AuthError

sealed interface RegisterUiState {

    data object Idle : RegisterUiState

    data object Loading : RegisterUiState

    data class Error(
        val error: AuthError
    ) : RegisterUiState

    data class Success(
        val username: String
    ) : RegisterUiState
}