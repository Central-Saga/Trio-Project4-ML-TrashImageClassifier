package com.trio.trashlens.ui.scan

import com.trio.trashlens.domain.model.ClassificationResult
import com.trio.trashlens.domain.model.RejectionReason
import com.trio.trashlens.domain.model.WastePrediction

/** Keadaan layar scan, seluruhnya sealed. */
sealed interface ScanUiState {
    /** Belum ada gambar yang dipilih. */
    data object Idle : ScanUiState

    /** Gambar sedang diproses. */
    data object Loading : ScanUiState

    /** Prediksi diterima dengan keyakinan di atas ambang. */
    data class Success(
        val prediction: WastePrediction,
    ) : ScanUiState

    /** Prediksi dihitung, keyakinan di bawah ambang. */
    data class LowConfidence(
        val prediction: WastePrediction,
    ) : ScanUiState

    /** Input ditolak sebelum inferensi. */
    data class Rejected(
        val reason: RejectionReason,
    ) : ScanUiState

    /** Klasifikasi gagal tanpa hasil parsial. */
    data class Error(
        val message: String,
    ) : ScanUiState

    companion object {
        fun from(result: ClassificationResult): ScanUiState =
            when (result) {
                is ClassificationResult.Success -> Success(result.prediction)
                is ClassificationResult.LowConfidence -> LowConfidence(result.prediction)
                is ClassificationResult.Rejected -> Rejected(result.reason)
                is ClassificationResult.Failed -> Error(result.message)
            }
    }
}
