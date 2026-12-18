package com.trio.trashlens.domain

/** Kontrak model yang dibaca dari `ml-contract/model_manifest.json`. */
data class ModelManifest(
    val modelAssetName: String,
    val modelSha256: String,
    val labels: List<String>,
    val inputShape: List<Int>,
    val inputDtype: String,
    val inputValueRange: ClosedFloatingPointRange<Float>,
    val confidenceThreshold: Float,
    val maxInputBytes: Int,
    val maxInputDimension: Int,
    val outputCount: Int,
)
