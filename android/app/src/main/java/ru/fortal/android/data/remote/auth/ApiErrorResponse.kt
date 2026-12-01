package ru.fortal.android.data.remote.auth

import kotlinx.serialization.Serializable

@Serializable
data class ApiErrorResponse(
    val error: ApiErrorDto
)

@Serializable
data class ApiErrorDto(
    val code: String,
    val message: String
)