package com.trio.trashlens.domain

import java.nio.ByteBuffer

/** Mesin inferensi tingkat rendah yang mengelola interpreter/session. */
interface InferenceEngine : AutoCloseable {
    /** Bentuk tensor input `[1, H, W, C]` atau sejenis. */
    fun inputShape(): IntArray

    /** Jumlah kelas keluaran. */
    fun outputSize(): Int

    /**
     * Menjalankan inferensi satu kali.
     *
     * @param input Buffer terisi data praproses dalam layout model (float32).
     * @return Array float mentah ukuran `outputSize()`.
     */
    fun run(input: ByteBuffer): FloatArray
}
