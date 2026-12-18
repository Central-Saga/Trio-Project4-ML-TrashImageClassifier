package com.trio.trashlens.domain

import com.trio.trashlens.domain.model.ClassificationResult

/**
 * Kontrak klasifikasi gambar.
 *
 * Implementasi menjalankan inferensi di dispatcher terinjeksi dan mengembalikan
 * [ClassificationResult] yang sealed.
 */
interface ImageClassifier : AutoCloseable {
    suspend fun classify(imageBytes: ByteArray): ClassificationResult
}
