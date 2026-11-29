package ru.fortal.android.domain.usecases

import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.domain.model.AuthSession
import ru.fortal.android.domain.repository.AuthRepository
import javax.inject.Inject

class RegisterUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(
        username: String,
        email: String,
        password: String
    ): AuthResult<AuthSession> {
        return authRepository.register(
            username = username,
            email = email,
            password = password
        )
    }
}