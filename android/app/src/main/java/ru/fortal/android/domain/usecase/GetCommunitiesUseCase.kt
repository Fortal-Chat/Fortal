package ru.fortal.android.domain.usecase

import ru.fortal.android.domain.repository.CommunitiesRepository
import javax.inject.Inject

class GetCommunitiesUseCase @Inject constructor(
    private val repository: CommunitiesRepository
) {
    suspend operator fun invoke() = repository.getCommunities()
}