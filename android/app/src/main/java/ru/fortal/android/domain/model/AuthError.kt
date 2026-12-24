package ru.fortal.android.domain.model

sealed interface AuthError {
    data object InvalidCredentials: AuthError
    data object UsernameTaken: AuthError
    data object EmailTaken: AuthError
    data object ValidationError: AuthError
    data object Unauthorized: AuthError
    data object NetworkError: AuthError
    data object ServerError: AuthError
    data object UnknownError: AuthError
    data object ChannelNameTaken : AuthError
    data object Forbidden : AuthError
    data object NotFound : AuthError
}