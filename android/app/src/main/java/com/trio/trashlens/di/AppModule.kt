package com.trio.trashlens.di

import android.content.Context
import android.content.SharedPreferences
import com.trio.trashlens.core.DefaultDispatcher
import com.trio.trashlens.core.IoDispatcher
import com.trio.trashlens.data.local.HistoryLocalDataSource
import com.trio.trashlens.domain.ImagePreprocessor
import com.trio.trashlens.domain.InferenceEngine
import com.trio.trashlens.domain.ModelManifest
import com.trio.trashlens.ml.AndroidImagePreprocessor
import com.trio.trashlens.ml.ModelManifestProvider
import com.trio.trashlens.ml.TfliteInferenceEngine
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideApplicationContext(
        @ApplicationContext context: Context,
    ): Context = context

    @Provides
    @Singleton
    fun provideSharedPreferences(
        @ApplicationContext context: Context,
    ): SharedPreferences =
        context.getSharedPreferences(
            HistoryLocalDataSource.FILE_NAME,
            Context.MODE_PRIVATE,
        )

    @Provides
    @Singleton
    fun provideModelManifest(provider: ModelManifestProvider): ModelManifest = provider.load()

    @Provides
    @Singleton
    fun provideInferenceEngine(
        @ApplicationContext context: Context,
        manifest: ModelManifest,
    ): InferenceEngine = TfliteInferenceEngine(context, manifest)

    @Provides
    @Singleton
    fun provideImagePreprocessor(manifest: ModelManifest): ImagePreprocessor = AndroidImagePreprocessor(manifest)

    @Provides
    @DefaultDispatcher
    fun provideDefaultDispatcher(): CoroutineDispatcher = Dispatchers.Default

    @Provides
    @IoDispatcher
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO
}
