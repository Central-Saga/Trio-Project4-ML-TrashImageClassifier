package com.trio.trashlens.ui.home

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
class HomeViewModel
    @Inject
    constructor(
        historyRepository: ScanHistoryRepository,
    ) : ViewModel() {
        val uiState: StateFlow<HomeUiState> =
            historyRepository.history
                .map { records ->
                    val state: HomeUiState =
                        HomeUiState.Ready(
                            totalScans = records.size,
                            topLabel =
                                records
                                    .groupingBy { it.label }
                                    .eachCount()
                                    .maxByOrNull { it.value }
                                    ?.key,
                            recent = records.take(5),
                        )
                    state
                }.catch { emit(HomeUiState.Error("Riwayat tidak dapat dibaca.")) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = HomeUiState.Loading,
                )

        private companion object {
            const val STOP_TIMEOUT_MILLIS = 5_000L
        }
    }
