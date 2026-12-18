package com.trio.trashlens.domain.model

/**
 * Hasil klasifikasi sebagai tipe sealed.
 *
 * Setiap cabang menyatakan kondisi berbeda supaya pemanggil tidak perlu menebak
 * arti nilai balik: hasil valid, hasil tidak cukup yakin, input ditolak, atau kegagalan.
 */
sealed interface ClassificationResult {
    /** Prediksi diterima dan keyakinan di atas ambang kontrak model. */
    data class Success(
        val prediction: WastePrediction,
    ) : ClassificationResult

    /** Prediksi dihitung, tetapi keyakinan di bawah ambang kontrak model. */
    data class LowConfidence(
        val prediction: WastePrediction,
    ) : ClassificationResult

    /** Input tidak memenuhi kontrak preprocess, jadi model tidak dijalankan. */
    data class Rejected(
        val reason: RejectionReason,
    ) : ClassificationResult

    /** Model atau lingkungan gagal, tanpa hasil parsial. */
    data class Failed(
        val message: String,
    ) : ClassificationResult
}

/** Alasan input ditolak sebelum inferensi. */
enum class RejectionReason {
    EMPTY_INPUT,
    INPUT_TOO_LARGE,
    INPUT_UNREADABLE,
    DIMENSION_OUT_OF_RANGE,
}
