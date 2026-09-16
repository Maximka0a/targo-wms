package ru.targo.wms.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ru.targo.wms.core.domain.usecase.GenerateDiscrepancyActUseCase

@Module
@InstallIn(SingletonComponent::class)
object DomainModule {

    @Provides
    fun provideGenerateDiscrepancyActUseCase(): GenerateDiscrepancyActUseCase =
        GenerateDiscrepancyActUseCase()
}
