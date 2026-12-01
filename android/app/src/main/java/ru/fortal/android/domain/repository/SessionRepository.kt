package ru.fortal.android.domain.repository

import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.domain.model.UserProfile

interface SessionRepository {
    suspend fun restoreSession(): AuthResult<UserProfile>

    suspend fun logout()
}