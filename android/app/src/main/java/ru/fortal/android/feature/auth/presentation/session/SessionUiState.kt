package ru.fortal.android.feature.auth.presentation.session

import ru.fortal.android.domain.model.AuthError

sealed interface SessionUiState {

    data object Checking : SessionUiState

    data object Unauthenticated : SessionUiState

    data class Authenticated(
        val username: String
    ) : SessionUiState

    data class Error(
        val error: AuthError
    ) : SessionUiState

    data object LoggingOut : SessionUiState
}