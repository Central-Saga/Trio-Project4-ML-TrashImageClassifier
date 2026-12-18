package com.trio.trashlens.data.repository

import com.trio.trashlens.domain.ImageClassifier
import com.trio.trashlens.domain.model.ClassificationResult
import com.trio.trashlens.domain.repository.TrashClassifierRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TrashClassifierRepositoryImpl
    @Inject
    constructor(
        private val classifier: ImageClassifier,
    ) : TrashClassifierRepository {
        override suspend fun classify(imageBytes: ByteArray): ClassificationResult = classifier.classify(imageBytes)
    }
