package ru.fortal.android.data.remote.auth

import kotlinx.serialization.Serializable

@Serializable
data class AuthResponse(
    val user: RegisteredUserDto,
    val token: String
)

@Serializable
data class RegisteredUserDto(
    val id: String,
    val username: String
)