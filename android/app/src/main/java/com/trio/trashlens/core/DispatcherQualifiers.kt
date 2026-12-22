package com.trio.trashlens.core

import javax.inject.Qualifier

/** Dispatcher untuk pekerjaan CPU-bound, misalnya inferensi model. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DefaultDispatcher

/** Dispatcher untuk pekerjaan I/O-bound, misalnya baca tulis penyimpanan lokal. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher
