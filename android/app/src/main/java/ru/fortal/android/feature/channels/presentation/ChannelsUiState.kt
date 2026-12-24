package ru.fortal.android.feature.channels.presentation

import ru.fortal.android.domain.model.AuthError
import ru.fortal.android.domain.model.Channel
import ru.fortal.android.domain.validation.ChannelNameValidator

sealed interface ChannelDialogState {

    data class Create(
        val name: String = "",
        val error: AuthError? = null
    ) : ChannelDialogState

    data class Rename(
        val channelId: String,
        val name: String,
        val error: AuthError? = null
    ) : ChannelDialogState

    data class Delete(
        val channelId: String,
        val error: AuthError? = null
    ) : ChannelDialogState
}

data class ChannelsUiState(
    val communityId: String? = null,
    val communityName: String = "",
    val channels: List<Channel> = emptyList(),
    val isOwner: Boolean = false,
    val isLoading: Boolean = false,
    val isBusy: Boolean = false,
    val loadError: AuthError? = null,
    val dialog: ChannelDialogState? = null,
    val sessionExpired: Boolean = false
) {
    val canSubmitName: Boolean
        get() {
            if (!isOwner || isBusy || isLoading || sessionExpired) {
                return false
            }

            val name = when (val current = dialog) {
                is ChannelDialogState.Create -> current.name
                is ChannelDialogState.Rename -> current.name
                else -> return false
            }

            return ChannelNameValidator.isValid(name)
        }

    val canOpenDialog: Boolean
        get() = communityId != null &&
                isOwner &&
                !isLoading &&
                !isBusy &&
                !sessionExpired &&
                dialog == null

    val isNameInvalid: Boolean
        get() = when (val current = dialog) {
            is ChannelDialogState.Create ->
                current.name.isNotEmpty() &&
                        !ChannelNameValidator.isValid(current.name)

            is ChannelDialogState.Rename ->
                current.name.isNotEmpty() &&
                        !ChannelNameValidator.isValid(current.name)

            else -> false
        }

}