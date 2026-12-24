package ru.fortal.android.domain.usecase

import ru.fortal.android.domain.repository.ChannelsRepository
import javax.inject.Inject

class GetChannelsUseCase @Inject constructor(
    private val repository: ChannelsRepository
) {
    suspend operator fun invoke(
        communityId: String
    ) = repository.getChannels(communityId)
}