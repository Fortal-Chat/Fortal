package ru.fortal.android.domain.security

interface TokenStorage {

    suspend fun saveToken(
        token: String
    )

    suspend fun getToken(): String?

    suspend fun clearToken()
}