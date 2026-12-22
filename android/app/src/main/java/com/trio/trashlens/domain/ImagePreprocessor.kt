package com.trio.trashlens.domain

import com.trio.trashlens.domain.model.RejectionReason
import java.nio.ByteBuffer

/** Hasil praproses input gambar sebelum masuk ke mesin inferensi. */
sealed interface PreprocessResult {
    /** Buffer siap inferensi. */
    data class Ready(
        val buffer: ByteBuffer,
        val width: Int,
        val height: Int,
    ) : PreprocessResult

    /** Input ditolak sebelum dekode penuh. */
    data class Rejected(
        val reason: RejectionReason,
    ) : PreprocessResult
}

/** Kontrak praproses gambar, diimplementasikan layer platform. */
interface ImagePreprocessor {
    fun preprocess(imageBytes: ByteArray): PreprocessResult
}
