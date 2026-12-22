package ru.fortal.android.feature.channels.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.fortal.android.domain.model.AuthError
import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.domain.model.Channel
import ru.fortal.android.domain.usecase.CreateChannelUseCase
import ru.fortal.android.domain.usecase.DeleteChannelUseCase
import ru.fortal.android.domain.usecase.GetChannelsUseCase
import ru.fortal.android.domain.usecase.RenameChannelUseCase
import ru.fortal.android.domain.usecase.RestoreSessionUseCase
import ru.fortal.android.domain.validation.ChannelNameValidator
import javax.inject.Inject

@HiltViewModel
class ChannelsViewModel @Inject constructor(
    private val getChannels: GetChannelsUseCase,
    private val createChannel: CreateChannelUseCase,
    private val renameChannel: RenameChannelUseCase,
    private val deleteChannel: DeleteChannelUseCase,
    private val restoreSession: RestoreSessionUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChannelsUiState())
    val uiState = _uiState.asStateFlow()

    private var ownerId = ""
    private var identityLoaded = false

    // Загрузка выбранного сообщества
    fun openCommunity(
        communityId: String,
        communityName: String,
        ownerId: String
    ) {
        if (_uiState.value.communityId != null) return

        this.ownerId = ownerId

        _uiState.update {
            it.copy(
                communityId = communityId,
                communityName = communityName,
                isLoading = true
            )
        }

        viewModelScope.launch { load() }
    }

    fun refresh() {
        val state = _uiState.value

        if (state.communityId == null ||
            state.isLoading ||
            state.isBusy ||
            state.dialog != null ||
            state.sessionExpired
        ) return

        _uiState.update {
            it.copy(isLoading = true, loadError = null)
        }

        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        val communityId = _uiState.value.communityId ?: return

        if (!identityLoaded) {
            when (val result = restoreSession()) {
                is AuthResult.Success -> {
                    identityLoaded = true
                    _uiState.update {
                        it.copy(isOwner = result.data.id == ownerId)
                    }
                }

                is AuthResult.Failure -> {
                    handleLoadError(result.error)
                    return
                }
            }
        }

        when (val result = getChannels(communityId)) {
            is AuthResult.Success -> _uiState.update {
                it.copy(
                    channels = result.data.sortedWith(channelOrder),
                    isLoading = false,
                    loadError = null
                )
            }

            is AuthResult.Failure ->
                handleLoadError(result.error)
        }
    }

    private fun handleLoadError(error: AuthError) {
        if (error == AuthError.Unauthorized) {
            expireSession()
        } else {
            _uiState.update {
                it.copy(isLoading = false, loadError = error)
            }
        }
    }

    // Управление диалогами

    fun showCreateDialog() {
        if (!canOpenDialog()) return

        _uiState.update {
            it.copy(dialog = ChannelDialogState.Create())
        }
    }

    fun showRenameDialog(channelId: String) {
        if (!canOpenDialog()) return

        val channel = _uiState.value.channels
            .firstOrNull { it.id == channelId } ?: return

        _uiState.update {
            it.copy(
                dialog = ChannelDialogState.Rename(
                    channelId = channel.id,
                    name = channel.name
                )
            )
        }
    }

    fun showDeleteDialog(channelId: String) {
        if (!canOpenDialog()) return
        if (_uiState.value.channels.none { it.id == channelId }) return

        _uiState.update {
            it.copy(
                dialog = ChannelDialogState.Delete(channelId)
            )
        }
    }

    fun dismissDialog() {
        if (_uiState.value.isBusy) return

        _uiState.update {
            it.copy(dialog = null)
        }
    }

    private fun canOpenDialog(): Boolean =
        _uiState.value.let {
            it.communityId != null &&
                    it.isOwner &&
                    !it.isLoading &&
                    !it.isBusy &&
                    !it.sessionExpired &&
                    it.dialog == null
        }

    // Ввод и валидация

    fun onNameChanged(name: String) {
        if (_uiState.value.isBusy) return

        _uiState.update { state ->
            val dialog = when (val current = state.dialog) {
                is ChannelDialogState.Create ->
                    current.copy(name = name, error = null)

                is ChannelDialogState.Rename ->
                    current.copy(name = name, error = null)

                else -> return@update state
            }

            state.copy(dialog = dialog)
        }
    }

    // Создание и переименование

    fun submitName() {
        val state = _uiState.value
        val communityId = state.communityId ?: return

        if (!canManage()) return

        val dialog = state.dialog ?: return

        val name = when (dialog) {
            is ChannelDialogState.Create -> dialog.name
            is ChannelDialogState.Rename -> dialog.name
            is ChannelDialogState.Delete -> return
        }

        if (!ChannelNameValidator.isValid(name)) {
            setDialogError(AuthError.ValidationError)
            return
        }

        when (dialog) {
            is ChannelDialogState.Create -> runAction(
                call = { createChannel(communityId, name) },
                update = { channels, created ->
                    (channels + created).sortedWith(channelOrder)
                }
            )

            is ChannelDialogState.Rename -> runAction(
                call = { renameChannel(dialog.channelId, name) },
                update = { channels, renamed ->
                    channels.map {
                        if (it.id == dialog.channelId) renamed else it
                    }.sortedWith(channelOrder)
                }
            )

            is ChannelDialogState.Delete -> Unit
        }
    }

    // Удаление

    fun confirmDelete() {
        if (!canManage()) return

        val dialog = _uiState.value.dialog
                as? ChannelDialogState.Delete ?: return

        runAction(
            call = { deleteChannel(dialog.channelId) },
            update = { channels, _ ->
                channels
                    .filterNot { it.id == dialog.channelId }
                    .sortedWith(channelOrder)
                    .mapIndexed { index, channel ->
                        channel.copy(position = index)
                    }
            }
        )
    }

    private fun canManage(): Boolean =
        _uiState.value.let {
            it.isOwner &&
                    !it.isLoading &&
                    !it.isBusy &&
                    !it.sessionExpired
        }

    // Единая обработка операций

    private fun <T> runAction(
        call: suspend () -> AuthResult<T>,
        update: (List<Channel>, T) -> List<Channel>
    ) {
        _uiState.update {
            it.copy(isBusy = true)
        }

        viewModelScope.launch {
            when (val result = call()) {
                is AuthResult.Success -> {
                    _uiState.update {
                        it.copy(
                            channels = update(
                                it.channels,
                                result.data
                            ),
                            isBusy = false,
                            dialog = null
                        )
                    }
                }

                is AuthResult.Failure -> {
                    if (result.error == AuthError.Unauthorized) {
                        expireSession()
                    } else {
                        _uiState.update {
                            it.copy(isBusy = false)
                        }
                        setDialogError(result.error)
                    }
                }
            }
        }
    }

    private fun setDialogError(error: AuthError) {
        _uiState.update { state ->
            val dialog = when (val current = state.dialog) {
                is ChannelDialogState.Create ->
                    current.copy(error = error)

                is ChannelDialogState.Rename ->
                    current.copy(error = error)

                is ChannelDialogState.Delete ->
                    current.copy(error = error)

                null -> return@update state
            }

            state.copy(dialog = dialog)
        }
    }

    private fun expireSession() {
        _uiState.update {
            it.copy(
                channels = emptyList(),
                isOwner = false,
                isLoading = false,
                isBusy = false,
                loadError = null,
                dialog = null,
                sessionExpired = true
            )
        }
    }

    private companion object {
        val channelOrder =
            compareBy<Channel> { it.position }.thenBy { it.id }
    }
}
