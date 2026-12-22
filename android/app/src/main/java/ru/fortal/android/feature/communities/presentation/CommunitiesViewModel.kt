package ru.fortal.android.feature.communities.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.fortal.android.domain.model.AuthError
import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.domain.usecase.CreateCommunityUseCase
import ru.fortal.android.domain.usecase.GetCommunitiesUseCase
import javax.inject.Inject

@HiltViewModel
class CommunitiesViewModel @Inject constructor(
    private val getCommunitiesUseCase: GetCommunitiesUseCase,
    private val createCommunityUseCase: CreateCommunityUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow(CommunitiesUiState())
    val uiState = _uiState.asStateFlow()

    init {
        loadCommunities()
    }

    fun loadCommunities() {
        val current = _uiState.value

        if (
            current.isLoading ||
            current.isCreating ||
            current.sessionExpired
        ) return

        _uiState.update {
            it.copy(
                isLoading = true,
                loadError = null
            )
        }

        viewModelScope.launch {
            when (val result = getCommunitiesUseCase()) {
                is AuthResult.Success -> {
                    _uiState.update {
                        it.copy(
                            communities = result.data,
                            isLoading = false,
                            loadError = null
                        )
                    }
                }

                is AuthResult.Failure -> {
                    if (result.error == AuthError.Unauthorized) {
                        markSessionExpired()
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                loadError = result.error
                            )
                        }
                    }
                }
            }
        }
    }

    fun showCreateDialog() {
        val current = _uiState.value
        if (current.isLoading ||
            current.isCreating ||
            current.sessionExpired
        ) return

        _uiState.update {
            it.copy(
                isCreateDialogVisible = true,
                createError = null
            )
        }
    }

    fun hideCreateDialog() {
        if(_uiState.value.isCreating) return

        _uiState.update {
            it.copy(
                isCreateDialogVisible = false,
                createError = null
            )
        }
    }

    fun clearCreateError() {
        _uiState.update {
            it.copy(createError = null)
        }
    }

    fun createCommunity(name: String){
        val current = _uiState.value

        if (
            !current.isCreateDialogVisible ||
            current.isCreating ||
            current.isLoading ||
            current.sessionExpired
        ) return

        _uiState.update {
            it.copy(
                isCreating = true,
                createError = null
            )
        }

        viewModelScope.launch {
            when(val result = createCommunityUseCase(name)) {
                is AuthResult.Success -> {
                    _uiState.update {
                        it.copy(
                            communities = it.communities + result.data,
                            isCreating = false,
                            isCreateDialogVisible = false,
                            createError = null
                        )
                    }
                }

                is AuthResult.Failure -> {
                    if(result.error == AuthError.Unauthorized) {
                        markSessionExpired()
                    } else {
                        _uiState.update {
                            it.copy(
                                isCreating = false,
                                createError = result.error
                            )
                        }
                    }
                }
            }
        }
    }

    private fun markSessionExpired() {
        _uiState.update {
            it.copy(
                communities = emptyList(),
                isLoading = false,
                isCreating = false,
                isCreateDialogVisible = false,
                loadError = null,
                createError = null,
                sessionExpired = true
            )
        }
    }
}