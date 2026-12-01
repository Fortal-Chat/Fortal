package ru.fortal.android.fake

import ru.fortal.android.domain.security.TokenStorage

class FakeTokenStorage(
    var token: String? = null
) : TokenStorage {

    var clearCalls = 0
        private set

    override suspend fun saveToken(token: String) {
        this.token = token
    }

    override suspend fun getToken(): String? = token

    override suspend fun clearToken() {
        token = null
        clearCalls++
    }
}
