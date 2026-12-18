package com.trio.trashlens.domain.model

/** Hasil klasifikasi tunggal beserta skor per label. */
data class WastePrediction(
    val label: String,
    val confidence: Float,
    val scores: Map<String, Float>,
)
