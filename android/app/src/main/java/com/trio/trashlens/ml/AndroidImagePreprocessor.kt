package com.trio.trashlens.ml

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import com.trio.trashlens.domain.ImagePreprocessor
import com.trio.trashlens.domain.ModelManifest
import com.trio.trashlens.domain.PreprocessResult
import com.trio.trashlens.domain.model.RejectionReason
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Praproses gambar untuk model TFLite.
 *
 * Batas ukuran dan dimensi diperiksa sebelum dekode penuh, supaya input Gregorius
 * tidak menyebabkan alokasi besar.
 */
@Singleton
class AndroidImagePreprocessor
    @Inject
    constructor(
        private val manifest: ModelManifest,
    ) : ImagePreprocessor {
        override fun preprocess(imageBytes: ByteArray): PreprocessResult {
            if (imageBytes.isEmpty()) {
                return PreprocessResult.Rejected(RejectionReason.EMPTY_INPUT)
            }
            if (imageBytes.size > manifest.maxInputBytes) {
                return PreprocessResult.Rejected(RejectionReason.INPUT_TOO_LARGE)
            }

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return PreprocessResult.Rejected(RejectionReason.INPUT_UNREADABLE)
            }
            if (bounds.outWidth > manifest.maxInputDimension || bounds.outHeight > manifest.maxInputDimension) {
                return PreprocessResult.Rejected(RejectionReason.DIMENSION_OUT_OF_RANGE)
            }

            val options =
                BitmapFactory.Options().apply {
                    inSampleSize = calculateSampleSize(bounds.outWidth, bounds.outHeight)
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
            val decoded =
                BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, options)
                    ?: return PreprocessResult.Rejected(RejectionReason.INPUT_UNREADABLE)

            return try {
                val targetWidth = manifest.inputShape[2]
                val targetHeight = manifest.inputShape[1]
                val scaled = Bitmap.createScaledBitmap(decoded, targetWidth, targetHeight, true)
                try {
                    PreprocessResult.Ready(
                        buffer = toInputBuffer(scaled),
                        width = targetWidth,
                        height = targetHeight,
                    )
                } finally {
                    if (scaled !== decoded) scaled.recycle()
                }
            } finally {
                decoded.recycle()
            }
        }

        private fun calculateSampleSize(
            width: Int,
            height: Int,
        ): Int {
            val maxDimension = maxOf(width, height)
            var sampleSize = 1
            while (maxDimension / (sampleSize * 2) >= manifest.maxInputDimension) {
                sampleSize *= 2
            }
            return sampleSize
        }

        private fun toInputBuffer(bitmap: Bitmap): ByteBuffer {
            val width = manifest.inputShape[2]
            val height = manifest.inputShape[1]
            val channels = manifest.inputShape[3]
            val buffer =
                ByteBuffer
                    .allocateDirect(width * height * channels * Float.SIZE_BYTES)
                    .order(ByteOrder.nativeOrder())
            val pixels = IntArray(width * height)
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
            for (pixel in pixels) {
                buffer.putFloat(Color.red(pixel).toFloat())
                buffer.putFloat(Color.green(pixel).toFloat())
                buffer.putFloat(Color.blue(pixel).toFloat())
            }
            buffer.rewind()
            return buffer
        }
    }
