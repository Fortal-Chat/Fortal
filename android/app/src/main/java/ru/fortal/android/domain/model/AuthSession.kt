package ru.fortal.android.domain.model

data class AuthSession(
    val userId: String,
    val username: String,
    val token: String
)