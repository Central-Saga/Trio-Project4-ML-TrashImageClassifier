package com.trio.trashlens.core

import android.util.Log
import com.trio.trashlens.BuildConfig
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Contract of application logging.
 *
 * Implementations must never write user input (text, image bytes, file paths) into logs.
 */
interface AppLogger {
    fun debug(message: String)

    fun error(
        message: String,
        throwable: Throwable? = null,
    )
}

/**
 * Logger used by production code.
 *
 * All output is gated by [BuildConfig.DEBUG], so release builds stay silent.
 * Callers pass fixed technical messages only; user content is never logged.
 */
@Singleton
class AndroidAppLogger
    @Inject
    constructor() : AppLogger {
        override fun debug(message: String) {
            if (!BuildConfig.DEBUG) return
            Log.d(TAG, message)
        }

        override fun error(
            message: String,
            throwable: Throwable?,
        ) {
            if (!BuildConfig.DEBUG) return
            Log.e(TAG, message, throwable)
        }

        private companion object {
            const val TAG = "TrashLens"
        }
    }
