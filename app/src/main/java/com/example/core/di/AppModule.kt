package com.example.core.di

import android.content.Context
import androidx.room.Room
import com.example.data.local.DevilBoostDatabase
import com.example.data.local.GameProfileDao
import com.example.data.local.GameSessionDao
import com.example.data.local.SettingsDataStore
import com.example.data.system.AudioEqController
import com.example.data.system.BoostEngine
import com.example.data.system.DeviceMonitor
import com.example.data.system.ForegroundGameWatcher
import com.example.data.system.GameDetector
import com.example.data.system.GameModeController
import com.example.data.system.MediaRecordingsRepository
import com.example.data.system.SoundAndHapticFeedback
import com.example.data.system.VoiceChangerEngine
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): DevilBoostDatabase =
        Room.databaseBuilder(
            context,
            DevilBoostDatabase::class.java,
            "devilboost.db"
        ).fallbackToDestructiveMigration(dropAllTables = true).build()

    @Provides
    fun provideGameProfileDao(db: DevilBoostDatabase): GameProfileDao = db.gameProfileDao()

    @Provides
    fun provideGameSessionDao(db: DevilBoostDatabase): GameSessionDao = db.gameSessionDao()

    @Provides
    @Singleton
    fun provideSettingsDataStore(@ApplicationContext context: Context): SettingsDataStore =
        SettingsDataStore(context)

    @Provides
    @Singleton
    fun provideDeviceMonitor(@ApplicationContext context: Context): DeviceMonitor =
        DeviceMonitor(context)

    @Provides
    @Singleton
    fun provideGameDetector(@ApplicationContext context: Context): GameDetector =
        GameDetector(context)

    @Provides
    @Singleton
    fun provideGameModeController(@ApplicationContext context: Context): GameModeController =
        GameModeController(context)

    @Provides
    @Singleton
    fun provideBoostEngine(
        @ApplicationContext context: Context,
        deviceMonitor: DeviceMonitor,
        gameModeController: GameModeController
    ): BoostEngine = BoostEngine(context, deviceMonitor, gameModeController)

    @Provides
    @Singleton
    fun provideForegroundGameWatcher(@ApplicationContext context: Context): ForegroundGameWatcher =
        ForegroundGameWatcher(context)

    @Provides
    @Singleton
    fun provideSoundAndHapticFeedback(@ApplicationContext context: Context): SoundAndHapticFeedback =
        SoundAndHapticFeedback(context)

    @Provides
    @Singleton
    fun provideMediaRecordingsRepository(
        @ApplicationContext context: Context
    ): MediaRecordingsRepository = MediaRecordingsRepository(context)

    @Provides
    @Singleton
    fun provideVoiceChangerEngine(
        @ApplicationContext context: Context
    ): VoiceChangerEngine = VoiceChangerEngine(context)

    @Provides
    @Singleton
    fun provideAudioEqController(): AudioEqController = AudioEqController()
}
