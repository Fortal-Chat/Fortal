package ru.fortal.android.domain.model

sealed interface AuthResult<out T> {
    data class Success<T>(
        val data: T
    ): AuthResult<T>

    data class Failure(
        val error: AuthError
    ): AuthResult<Nothing>
}