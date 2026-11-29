package ru.fortal.android.domain.usecases

import ru.fortal.android.domain.model.AuthResult
import ru.fortal.android.domain.model.AuthSession
import ru.fortal.android.domain.repository.AuthRepository
import javax.inject.Inject

class LoginUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(
        login: String,
        password: String
    ): AuthResult<AuthSession> {
        return authRepository.login(
            login = login,
            password = password
        )
    }
}