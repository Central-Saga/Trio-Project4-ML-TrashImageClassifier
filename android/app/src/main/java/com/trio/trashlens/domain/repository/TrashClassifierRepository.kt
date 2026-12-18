package com.trio.trashlens.domain.repository

import com.trio.trashlens.domain.ImageClassifier
import com.trio.trashlens.domain.model.ClassificationResult

/**
 * Repositori publik untuk klasifikasi sampah.
 *
 * Lapisan UI hanya berbicara dengan antarmuka ini.
 */
interface TrashClassifierRepository {
    /** Mendelegasikan ke [ImageClassifier] yang diinjeksi. */
    suspend fun classify(imageBytes: ByteArray): ClassificationResult
}
