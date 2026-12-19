package ru.fortal.android.domain.usecase

import ru.fortal.android.domain.model.AuthError
import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.domain.model.Community
import ru.fortal.android.domain.repository.CommunitiesRepository
import javax.inject.Inject

class CreateCommunityUseCase @Inject constructor(
    private val repository: CommunitiesRepository
) {
    suspend operator fun invoke(
        name: String
    ): AuthResult<Community> {
        val normalizedName = name.trim()

        if (normalizedName.length !in 2..100) {
            return AuthResult.Failure(
                AuthError.ValidationError
            )
        }
        return repository.createCommunity(normalizedName)
    }
}