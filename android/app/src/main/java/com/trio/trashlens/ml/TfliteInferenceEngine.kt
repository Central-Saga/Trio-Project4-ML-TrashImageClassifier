package com.trio.trashlens.ml

import android.content.Context
import com.trio.trashlens.domain.InferenceEngine
import com.trio.trashlens.domain.ModelManifest
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Adapter TensorFlow Lite.
 *
 * Ini satu-satunya tempat SDK model dipakai di aplikasi.
 * Bentuk input diambil dari `getInputTensor(0).shape()` saat inisialisasi.
 */
@Singleton
class TfliteInferenceEngine
    @Inject
    constructor(
        context: Context,
        private val manifest: ModelManifest,
    ) : InferenceEngine {
        private val appContext = context.applicationContext
        private val interpreter: Interpreter

        init {
            val options = Interpreter.Options().apply { setNumThreads(NUM_THREADS) }
            interpreter = Interpreter(loadModelFile(manifest.modelAssetName), options)

            val inputShape = interpreter.getInputTensor(0).shape()
            require(inputShape.size == manifest.inputShape.size) {
                "Bentuk input model tidak sesuai kontrak: ${inputShape.contentToString()}"
            }
            val outputShape = interpreter.getOutputTensor(0).shape()
            require(outputShape.lastOrNull() == manifest.outputCount) {
                "Bentuk output model tidak sesuai kontrak: ${outputShape.contentToString()}"
            }
        }

        override fun inputShape(): IntArray = interpreter.getInputTensor(0).shape()

        override fun outputSize(): Int = interpreter.getOutputTensor(0).shape().lastOrNull() ?: 0

        override fun run(input: ByteBuffer): FloatArray {
            val output = Array(1) { FloatArray(outputSize()) }
            interpreter.run(input, output)
            return output[0]
        }

        override fun close() {
            interpreter.close()
        }

        private fun loadModelFile(assetName: String): ByteBuffer {
            val assetFile = appContext.assets.openFd(assetName)
            assetFile.use { descriptor ->
                FileInputStream(descriptor.fileDescriptor).use { stream ->
                    return stream.channel.map(
                        FileChannel.MapMode.READ_ONLY,
                        descriptor.startOffset,
                        descriptor.declaredLength,
                    )
                }
            }
        }

        private companion object {
            const val NUM_THREADS = 4
        }
    }
