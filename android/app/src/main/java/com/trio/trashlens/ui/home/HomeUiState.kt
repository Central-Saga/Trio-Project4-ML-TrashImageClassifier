package com.trio.trashlens.ui.home

import com.trio.trashlens.domain.model.ScanRecord

/** Keadaan layar beranda, seluruhnya sealed. */
sealed interface HomeUiState {
    /** Riwayat belum termuat. */
    data object Loading : HomeUiState

    /** Beranda siap ditampilkan. */
    data class Ready(
        val totalScans: Int,
        val topLabel: String?,
        val recent: List<ScanRecord>,
    ) : HomeUiState

    /** Gagal memuat ringkasan. */
    data class Error(
        val message: String,
    ) : HomeUiState
}
