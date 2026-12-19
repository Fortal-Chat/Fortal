package ru.fortal.android.feature.communities.presentation

import ru.fortal.android.domain.model.AuthError
import ru.fortal.android.domain.model.Community

data class CommunitiesUiState(
    val communities: List<Community> = emptyList(),
    val isLoading: Boolean = false,
    val loadError: AuthError? = null,

    val isCreateDialogVisible: Boolean = false,
    val isCreating: Boolean = false,
    val createError: AuthError? = null,

    val sessionExpired: Boolean = false
)