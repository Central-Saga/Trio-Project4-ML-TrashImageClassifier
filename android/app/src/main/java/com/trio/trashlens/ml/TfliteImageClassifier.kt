package com.trio.trashlens.ml

import com.trio.trashlens.core.DefaultDispatcher
import com.trio.trashlens.domain.ImageClassifier
import com.trio.trashlens.domain.ImagePreprocessor
import com.trio.trashlens.domain.InferenceEngine
import com.trio.trashlens.domain.ModelManifest
import com.trio.trashlens.domain.PreprocessResult
import com.trio.trashlens.domain.model.ClassificationResult
import com.trio.trashlens.domain.model.WastePrediction
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.exp

/**
 * Adapter inferensi model.
 *
 * Akses mesin diserialisasi dengan [Mutex], pekerjaan berjalan di dispatcher
 * terinjeksi, dan ambang confidence dibaca dari kontrak model, bukan literal.
 */
@Singleton
class TfliteImageClassifier
    @Inject
    constructor(
        private val engine: InferenceEngine,
        private val preprocessor: ImagePreprocessor,
        private val manifest: ModelManifest,
        @param:DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
    ) : ImageClassifier {
        private val mutex = Mutex()

        override suspend fun classify(imageBytes: ByteArray): ClassificationResult =
            withContext(defaultDispatcher) {
                mutex.withLock {
                    when (val prepared = preprocessor.preprocess(imageBytes)) {
                        is PreprocessResult.Rejected ->
                            ClassificationResult.Rejected(prepared.reason)

                        is PreprocessResult.Ready -> runInference(prepared.buffer)
                    }
                }
            }

        private fun runInference(buffer: java.nio.ByteBuffer): ClassificationResult {
            val raw = engine.run(buffer)
            if (raw.size != manifest.labels.size) {
                return ClassificationResult.Failed("Ukuran keluaran model tidak sesuai kontrak.")
            }
            if (raw.any { !it.isFinite() }) {
                return ClassificationResult.Failed("Model menghasilkan nilai yang tidak valid.")
            }

            val probabilities = toProbabilities(raw)
            val bestIndex =
                probabilities.indices.maxByOrNull { probabilities[it] }
                    ?: return ClassificationResult.Failed("Model tidak menghasilkan prediksi.")
            val label =
                manifest.labels.getOrNull(bestIndex)
                    ?: return ClassificationResult.Failed("Label hasil di luar kontrak model.")
            val scores =
                manifest.labels.indices.associate { index ->
                    manifest.labels[index] to probabilities[index]
                }
            val prediction =
                WastePrediction(
                    label = label,
                    confidence = probabilities[bestIndex],
                    scores = scores,
                )

            return if (prediction.confidence >= manifest.confidenceThreshold) {
                ClassificationResult.Success(prediction)
            } else {
                ClassificationResult.LowConfidence(prediction)
            }
        }

        private fun toProbabilities(values: FloatArray): FloatArray {
            val sum = values.sum()
            val alreadyProbabilities = values.all { it in 0f..1f } && sum in PROB_SUM_LOWER..PROB_SUM_UPPER
            if (alreadyProbabilities) return values.copyOf()

            val maxValue = values.maxOrNull() ?: 0f
            val exponentials = values.map { exp((it - maxValue).toDouble()).toFloat() }
            val expSum = exponentials.sum().coerceAtLeast(MIN_EXP_SUM)
            return FloatArray(values.size) { exponentials[it] / expSum }
        }

        override fun close() {
            engine.close()
        }

        companion object {
            const val PROB_SUM_LOWER = 0.95f
            const val PROB_SUM_UPPER = 1.05f
            const val MIN_EXP_SUM = 1e-12f
        }
    }
