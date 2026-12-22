package com.trio.trashlens.ui.scan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trio.trashlens.core.AppLogger
import com.trio.trashlens.domain.ImageClassifier
import com.trio.trashlens.domain.model.ClassificationResult
import com.trio.trashlens.domain.model.ScanRecord
import com.trio.trashlens.domain.repository.ScanHistoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class ScanViewModel
    @Inject
    constructor(
        private val classifier: ImageClassifier,
        private val historyRepository: ScanHistoryRepository,
        private val logger: AppLogger,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
        val uiState = _uiState.asStateFlow()

        fun classify(imageBytes: ByteArray) {
            _uiState.value = ScanUiState.Loading
            viewModelScope.launch {
                val result = classifier.classify(imageBytes)
                _uiState.value = ScanUiState.from(result)
                logger.debug("Klasifikasi selesai: ${result.javaClass.simpleName}")
                val prediction =
                    when (result) {
                        is ClassificationResult.Success -> result.prediction
                        is ClassificationResult.LowConfidence -> result.prediction
                        else -> null
                    }
                if (prediction != null) {
                    saveToHistory(prediction.label, prediction.confidence)
                }
            }
        }

        private fun saveToHistory(
            label: String,
            confidence: Float,
        ) {
            viewModelScope.launch {
                historyRepository.add(
                    ScanRecord(
                        id = UUID.randomUUID().toString(),
                        label = label,
                        confidence = confidence,
                        createdAtEpochMillis = System.currentTimeMillis(),
                    ),
                )
            }
        }

        fun reset() {
            _uiState.value = ScanUiState.Idle
        }
    }
