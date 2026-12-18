package com.trio.trashlens.data.local

import android.content.SharedPreferences
import com.trio.trashlens.domain.model.ScanRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Sumber data lokal riwayat.
 *
 * Penyimpanan memakai SharedPreferences, satu file `trashlens_scan_history.xml`.
 */
@Singleton
class HistoryLocalDataSource
    @Inject
    constructor(
        private val preferences: SharedPreferences,
    ) {
        private val records = MutableStateFlow(readRecords())

        val history: StateFlow<List<ScanRecord>> = records.asStateFlow()

        fun add(record: ScanRecord) {
            val updated = (listOf(record) + records.value).take(MAX_RECORDS)
            records.value = updated
            persist(updated)
        }

        fun clear() {
            records.value = emptyList()
            persist(emptyList())
        }

        private fun readRecords(): List<ScanRecord> {
            val raw = preferences.getString(KEY_HISTORY, null) ?: return emptyList()
            return raw
                .split(RECORD_SEPARATOR)
                .filter { it.isNotBlank() }
                .mapNotNull(::parseRecord)
        }

        private fun persist(entries: List<ScanRecord>) {
            val raw =
                entries.joinToString(RECORD_SEPARATOR) { record ->
                    listOf(
                        record.id,
                        record.label,
                        record.confidence.toString(),
                        record.createdAtEpochMillis.toString(),
                    ).joinToString(FIELD_SEPARATOR)
                }
            preferences.edit().putString(KEY_HISTORY, raw).apply()
        }

        private fun parseRecord(entry: String): ScanRecord? {
            val fields = entry.split(FIELD_SEPARATOR)
            if (fields.size != FIELD_COUNT) return null
            val id = fields[0]
            val label = fields[1]
            val confidence = fields[2].toFloatOrNull() ?: return null
            val createdAt = fields[3].toLongOrNull() ?: return null
            return ScanRecord(
                id = id,
                label = label,
                confidence = confidence,
                createdAtEpochMillis = createdAt,
            )
        }

        companion object {
            const val FILE_NAME = "trashlens_scan_history"
            const val KEY_HISTORY = "records"
            const val MAX_RECORDS = 50

            private const val RECORD_SEPARATOR = "\n"
            private const val FIELD_SEPARATOR = "|"
            private const val FIELD_COUNT = 4
        }
    }
