package com.trio.trashlens.domain.repository

import com.trio.trashlens.domain.model.ScanRecord
import kotlinx.coroutines.flow.Flow

/** Repositori riwayat pemindaian lokal. */
interface ScanHistoryRepository {
    /** Alur seluruh riwayat, terbaru di depan. */
    val history: Flow<List<ScanRecord>>

    /** Menyimpan catatan baru. */
    suspend fun add(record: ScanRecord)
}
