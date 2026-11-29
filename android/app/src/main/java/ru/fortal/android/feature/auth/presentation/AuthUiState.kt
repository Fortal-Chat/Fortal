package ru.fortal.android.feature.auth.presentation

import ru.fortal.android.domain.model.AuthError

sealed interface AuthUiState {
    // Проверяем сохранённую сессию при запуске
    data object CheckingSession: AuthUiState

    // Выполняется вход, регистрация или выход
    data object Loading: AuthUiState

    // Нужно показать экран входа
    data class Unauthenticated(
        val error: AuthError? = null
    ): AuthUiState

    // Пользователь успешно авторизован
    data class Authenticated(
        val username: String
    ): AuthUiState

    // Не удалось проверить сохранённую сессию
    // Токен при этом не удаляем
    data class SessionCheckFailed(
        val error: AuthError
    ): AuthUiState
}