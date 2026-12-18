package com.trio.trashlens.data.repository

import com.trio.trashlens.core.IoDispatcher
import com.trio.trashlens.data.local.HistoryLocalDataSource
import com.trio.trashlens.domain.model.ScanRecord
import com.trio.trashlens.domain.repository.ScanHistoryRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ScanHistoryRepositoryImpl
    @Inject
    constructor(
        private val localDataSource: HistoryLocalDataSource,
        @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    ) : ScanHistoryRepository {
        override val history: Flow<List<ScanRecord>> = localDataSource.history

        override suspend fun add(record: ScanRecord) {
            withContext(ioDispatcher) {
                localDataSource.add(record)
            }
        }
    }
