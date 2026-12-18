package com.trio.trashlens.ml

import android.content.Context
import com.trio.trashlens.core.AppLogger
import com.trio.trashlens.domain.ModelManifest
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Memuat kontrak model dari asset `model_manifest.json`.
 *
 * File ini di-*sync* dari `ml-contract/` saat build oleh tugas Gradle.
 */
@Singleton
class ModelManifestProvider
    @Inject
    constructor(
        private val context: Context,
        private val logger: AppLogger,
    ) {
        fun load(): ModelManifest =
            try {
                val jsonText =
                    context.assets.open(MANIFEST_ASSET).use { stream ->
                        stream.readBytes().toString(Charsets.UTF_8)
                    }
                parse(jsonText)
            } catch (e: IOException) {
                logger.error("Gagal memuat $MANIFEST_ASSET", e)
                throw IllegalStateException("Kontrak model tidak valid", e)
            } catch (e: JSONException) {
                logger.error("Gagal mem-parsing $MANIFEST_ASSET", e)
                throw IllegalStateException("Kontrak model tidak valid", e)
            }

        private fun parse(jsonText: String): ModelManifest {
            val root = JSONObject(jsonText)
            val model = root.getJSONObject("model")
            val policy = root.getJSONObject("policy")
            val input = root.getJSONObject("input")
            val output = root.getJSONObject("output")
            val preprocessing = root.optJSONObject("preprocessing")

            val labels = root.getJSONArray("labels").toStringList()
            val inputShape = input.getJSONArray("shape").toIntList()

            val valueRange =
                if (preprocessing != null && preprocessing.has("valueRange")) {
                    val range = preprocessing.getJSONArray("valueRange")
                    range.getDouble(0).toFloat()..range.getDouble(1).toFloat()
                } else {
                    0f..MAX_PIXEL_VALUE
                }

            return ModelManifest(
                modelAssetName = model.getString("asset_name"),
                modelSha256 = model.getString("sha256"),
                labels = labels,
                inputShape = inputShape,
                inputDtype = input.getString("dtype"),
                inputValueRange = valueRange,
                confidenceThreshold = policy.getDouble("confidence_threshold").toFloat(),
                maxInputBytes = policy.getInt("max_input_bytes"),
                maxInputDimension = policy.getInt("max_input_dimension"),
                outputCount = output.getInt("count"),
            )
        }

        private fun JSONArray.toStringList(): List<String> {
            val result = mutableListOf<String>()
            for (index in 0 until length()) {
                result.add(getString(index))
            }
            return result
        }

        private fun JSONArray.toIntList(): List<Int> {
            val result = mutableListOf<Int>()
            for (index in 0 until length()) {
                result.add(getInt(index))
            }
            return result
        }

        companion object {
            const val MANIFEST_ASSET = "model_manifest.json"
            const val MAX_PIXEL_VALUE = 255f
        }
    }
