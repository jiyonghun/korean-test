package com.signkorean.app

import android.app.Application
import android.content.Context
import androidx.room.Room
import com.signkorean.adapters.*
import com.signkorean.core.*
import com.signkorean.core.ProgressTransferCodec
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.HiltAndroidApp
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@HiltAndroidApp class SignApplication : Application()

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext c: Context): LearningDatabase =
        Room.databaseBuilder(c, LearningDatabase::class.java, "learning.db")
            .openHelperFactory(PreservingOpenHelperFactory())
            .build()

    @Provides
    @Singleton
    fun repository(db: LearningDatabase, catalog: ContentCatalog): StateRepository =
        RoomStateRepository(db, catalog)

    @Provides
    @Singleton
    fun catalog(@ApplicationContext c: Context): ContentCatalog = BundleCatalog(c)

    @Provides
    fun documents(@ApplicationContext c: Context): DocumentAccess =
        AndroidDocumentAccess(c, kotlinx.coroutines.Dispatchers.IO)

    @Provides
    fun transferCodec(catalog: ContentCatalog): ProgressTransferCodec =
        JsonProgressTransferCodec(catalog, kotlinx.coroutines.Dispatchers.Default)

    @Provides fun clock(): DateProvider = SystemDateProvider()

    @Provides fun random(): RandomSource = SystemRandomSource()

    @Provides fun monotonicClock(): MonotonicClock = SystemMonotonicClock()

    @Provides
    @Singleton
    fun locale(catalog: ContentCatalog): LocaleController =
        AndroidLocaleController(catalog.languages.keys)

    @androidx.media3.common.util.UnstableApi
    @Provides
    @Singleton
    fun player(@ApplicationContext c: Context): PronunciationPlayer = AssetPronunciationPlayer(c)
}
