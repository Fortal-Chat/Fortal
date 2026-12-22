package ru.fortal.android.domain.model

data class Channel(
    val id: String,
    val communityId: String,
    val name: String,
    val type: String,
    val position: Int,
    val createdAt: String
)