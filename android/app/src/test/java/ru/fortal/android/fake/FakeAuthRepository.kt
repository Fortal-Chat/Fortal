package ru.fortal.android.fake

import kotlinx.coroutines.CompletableDeferred
import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.domain.model.AuthSession
import ru.fortal.android.domain.repository.AuthRepository

class FakeAuthRepository : AuthRepository {

    var loginResult: AuthResult<AuthSession> =
        AuthResult.Success(
            AuthSession(
                userId = "user-1",
                username = "alice",
                token = "test-token"
            )
        )

    var registerResult: AuthResult<AuthSession> =
        AuthResult.Success(
            AuthSession(
                userId = "user-1",
                username = "alice",
                token = "test-token"
            )
        )

    var loginCalls = 0
        private set

    var registerCalls = 0
        private set

    var lastLogin: String? = null
        private set

    var lastUsername: String? = null
        private set

    var loginGate: CompletableDeferred<Unit>? = null
    var registerGate: CompletableDeferred<Unit>? = null

    override suspend fun login(
        login: String,
        password: String
    ): AuthResult<AuthSession> {
        loginCalls++
        loginGate?.await()
        lastLogin = login
        return loginResult
    }

    override suspend fun register(
        username: String,
        email: String,
        password: String
    ): AuthResult<AuthSession> {
        registerCalls++
        registerGate?.await()
        lastUsername = username
        return registerResult
    }
}
