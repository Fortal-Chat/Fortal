package ru.fortal.android.domain.repository

import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.domain.model.AuthSession

interface AuthRepository {
    suspend fun login(
        login: String,
        password: String
    ): AuthResult<AuthSession>

    suspend fun register(
        username: String,
        email: String,
        password: String
    ): AuthResult<AuthSession>
}