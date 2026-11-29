package ru.fortal.android.domain.usecases

import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.domain.model.UserProfile
import ru.fortal.android.domain.repository.SessionRepository
import javax.inject.Inject

class RestoreSessionUseCase @Inject constructor(
    private val sessionRepository: SessionRepository
) {
    suspend operator fun invoke(): AuthResult<UserProfile> {
        return sessionRepository.restoreSession()
    }
}