package ru.fortal.android.core.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ru.fortal.android.data.local.security.AndroidTokenStorage
import ru.fortal.android.data.repository.AuthRepositoryImpl
import ru.fortal.android.data.repository.ChannelsRepositoryImpl
import ru.fortal.android.data.repository.CommunitiesRepositoryImpl
import ru.fortal.android.data.repository.SessionRepositoryImpl
import ru.fortal.android.domain.repository.AuthRepository
import ru.fortal.android.domain.repository.ChannelsRepository
import ru.fortal.android.domain.repository.CommunitiesRepository
import ru.fortal.android.domain.repository.SessionRepository
import ru.fortal.android.domain.security.TokenStorage
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    abstract fun bindAuthRepository(
        impl: AuthRepositoryImpl
    ): AuthRepository

    @Binds
    @Singleton
    abstract fun bindTokenStorage(
        impl: AndroidTokenStorage
    ): TokenStorage

    @Binds
    @Singleton
    abstract fun bindSessionRepository(
        impl: SessionRepositoryImpl
    ): SessionRepository

    @Binds
    @Singleton
    abstract fun bindCommunitiesRepository(
        impl: CommunitiesRepositoryImpl
    ): CommunitiesRepository

    @Binds
    @Singleton
    abstract fun bindChannelsRepository(
        impl: ChannelsRepositoryImpl
    ): ChannelsRepository
}
