package com.trio.trashlens.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trio.trashlens.domain.repository.ScanHistoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class HistoryViewModel
    @Inject
    constructor(
        historyRepository: ScanHistoryRepository,
    ) : ViewModel() {
        val uiState: StateFlow<HistoryUiState> =
            historyRepository.history
                .map { records ->
                    if (records.isEmpty()) HistoryUiState.Empty else HistoryUiState.Ready(records)
                }.catch { emit(HistoryUiState.Error(it.message ?: "Gagal memuat riwayat.")) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = HistoryUiState.Loading,
                )
    }
