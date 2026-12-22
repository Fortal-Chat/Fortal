package ru.fortal.android.domain.usecase

import ru.fortal.android.domain.repository.ChannelsRepository
import javax.inject.Inject

class DeleteChannelUseCase @Inject constructor(
    private val repository: ChannelsRepository
) {
    suspend operator fun invoke(
        channelId: String
    ) = repository.deleteChannel(channelId)
}