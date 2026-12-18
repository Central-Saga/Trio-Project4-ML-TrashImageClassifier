package com.trio.trashlens.ui.history

import com.trio.trashlens.domain.model.ScanRecord

sealed interface HistoryUiState {
    data object Loading : HistoryUiState

    data class Ready(
        val records: List<ScanRecord>,
    ) : HistoryUiState

    data object Empty : HistoryUiState

    data class Error(
        val message: String,
    ) : HistoryUiState
}
