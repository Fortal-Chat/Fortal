package ru.fortal.android.domain.usecase

import ru.fortal.android.domain.model.AuthError
import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.domain.model.Channel
import ru.fortal.android.domain.repository.ChannelsRepository
import ru.fortal.android.domain.validation.ChannelNameValidator
import javax.inject.Inject

class CreateChannelUseCase @Inject constructor(
    private val repository: ChannelsRepository
) {
    suspend operator fun invoke(
        communityId: String,
        name: String
    ): AuthResult<Channel> {
        if(!ChannelNameValidator.isValid(name)) {
            return AuthResult.Failure(
                AuthError.ValidationError
            )
        }

        return repository.createChannel(
            communityId,
            name
        )
    }
}