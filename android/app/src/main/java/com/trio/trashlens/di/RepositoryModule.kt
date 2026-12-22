package com.trio.trashlens.di

import com.trio.trashlens.data.repository.ScanHistoryRepositoryImpl
import com.trio.trashlens.data.repository.TrashClassifierRepositoryImpl
import com.trio.trashlens.domain.ImageClassifier
import com.trio.trashlens.domain.repository.ScanHistoryRepository
import com.trio.trashlens.domain.repository.TrashClassifierRepository
import com.trio.trashlens.ml.TfliteImageClassifier
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindImageClassifier(impl: TfliteImageClassifier): ImageClassifier

    @Binds
    @Singleton
    abstract fun bindTrashClassifierRepository(impl: TrashClassifierRepositoryImpl): TrashClassifierRepository

    @Binds
    @Singleton
    abstract fun bindScanHistoryRepository(impl: ScanHistoryRepositoryImpl): ScanHistoryRepository
}
