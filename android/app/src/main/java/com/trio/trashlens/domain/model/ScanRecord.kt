package com.trio.trashlens.domain.model

/** Satu catatan riwayat pemindaian yang disimpan lokal. */
data class ScanRecord(
    val id: String,
    val label: String,
    val confidence: Float,
    val createdAtEpochMillis: Long,
)
