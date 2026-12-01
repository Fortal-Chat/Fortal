package ru.fortal.android.fake

import kotlinx.coroutines.CompletableDeferred
import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.domain.model.UserProfile
import ru.fortal.android.domain.repository.SessionRepository

class FakeSessionRepository : SessionRepository {

    var restoreResult: AuthResult<UserProfile> =
        AuthResult.Success(
            UserProfile(
                id = "user-1",
                username = "alice",
                email = "alice@example.com",
                createdAt = "2026-11-30T00:00:00Z"
            )
        )

    var restoreCalls = 0
        private set

    var logoutCalls = 0
        private set

    var restoreGate: CompletableDeferred<Unit>? = null

    override suspend fun restoreSession(): AuthResult<UserProfile> {
        restoreCalls++

        restoreGate?.await()

        return restoreResult
    }

    override suspend fun logout() {
        logoutCalls++
    }
}
