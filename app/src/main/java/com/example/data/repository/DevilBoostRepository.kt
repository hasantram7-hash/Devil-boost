package com.example.data.repository

import com.example.core.model.AudioEqPreset
import com.example.core.model.BoostResult
import com.example.core.model.ClipMediaItem
import com.example.core.model.CrosshairConfig
import com.example.core.model.CrosshairStyle
import com.example.core.model.DeviceStats
import com.example.core.model.GameApp
import com.example.core.model.HandleSide
import com.example.core.model.OverlaySettings
import com.example.core.model.PerformanceMode
import com.example.core.model.PermissionStatus
import com.example.data.local.GameProfileDao
import com.example.data.local.GameProfileEntity
import com.example.data.local.GameSessionDao
import com.example.data.local.GameSessionEntity
import com.example.data.local.SettingsDataStore
import com.example.data.system.AudioEqController
import com.example.data.system.BoostEngine
import com.example.data.system.DeviceMonitor
import com.example.data.system.GameDetector
import com.example.data.system.GameModeController
import com.example.data.system.MediaRecordingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single source of truth mediating Room persistence, DataStore preferences,
 * hardware telemetry, and game optimization controllers.
 */
@Singleton
class DevilBoostRepository @Inject constructor(
    private val profileDao: GameProfileDao,
    private val sessionDao: GameSessionDao,
    private val settingsDataStore: SettingsDataStore,
    private val deviceMonitor: DeviceMonitor,
    private val gameDetector: GameDetector,
    private val boostEngine: BoostEngine,
    private val gameModeController: GameModeController,
    private val clipsRepository: MediaRecordingsRepository,
    private val audioEqController: AudioEqController
) {
    val settingsFlow: Flow<OverlaySettings> = settingsDataStore.settingsFlow
    val profilesFlow: Flow<List<GameProfileEntity>> = profileDao.observeAllProfiles()

    fun snapshotDeviceStats(estimatedFps: Int? = null): DeviceStats =
        deviceMonitor.snapshotStats(estimatedFps)

    suspend fun measurePingMs(): Int? = deviceMonitor.measureSocketPingMs()

    fun observeFrameRate(): Flow<Int> = deviceMonitor.observeFrameRate()

    fun checkPermissions(): PermissionStatus = gameModeController.checkPermissions()

    suspend fun loadGames(): List<GameApp> {
        val profiles = profileDao.observeAllProfiles().first()
        return gameDetector.loadGames(profiles)
    }

    suspend fun loadAllLaunchableApps(excluded: Set<String> = emptySet()): List<GameApp> =
        gameDetector.loadAllLaunchableApps(excluded)

    suspend fun loadQuickLaunchApps(dockPackages: List<String> = emptyList()): List<GameApp> =
        gameDetector.loadQuickLaunchApps(dockPackages)

    suspend fun addCustomGame(app: GameApp) {
        val existing = profileDao.getProfile(app.packageName)
        profileDao.upsertProfile(
            (existing ?: GameProfileEntity(packageName = app.packageName, appName = app.appName))
                .copy(isCustomAdded = true, isExcluded = false, updatedAtMs = System.currentTimeMillis())
        )
    }

    suspend fun removeGameFromLauncher(packageName: String, appName: String) {
        val existing = profileDao.getProfile(packageName)
        profileDao.upsertProfile(
            (existing ?: GameProfileEntity(packageName = packageName, appName = appName))
                .copy(isCustomAdded = false, isExcluded = true, updatedAtMs = System.currentTimeMillis())
        )
    }

    suspend fun saveGameProfile(
        packageName: String,
        appName: String,
        autoBoostOnLaunch: Boolean = true,
        dndEnabled: Boolean,
        panelEnabled: Boolean,
        performanceMode: PerformanceMode,
        orientationLock: Boolean,
        brightnessOverride: Float,
        crosshairEnabled: Boolean = false,
        crosshairStyle: CrosshairStyle = CrosshairStyle.PLUS,
        sensitivityNotes: String = ""
    ) {
        val existing = profileDao.getProfile(packageName)
        profileDao.upsertProfile(
            GameProfileEntity(
                packageName = packageName,
                appName = appName,
                isCustomAdded = existing?.isCustomAdded ?: false,
                isExcluded = existing?.isExcluded ?: false,
                autoBoostOnLaunch = autoBoostOnLaunch,
                dndEnabled = dndEnabled,
                panelEnabled = panelEnabled,
                performanceMode = performanceMode.name,
                orientationLock = orientationLock,
                brightnessOverride = brightnessOverride,
                crosshairEnabled = crosshairEnabled,
                crosshairStyle = crosshairStyle.name,
                sensitivityNotes = sensitivityNotes,
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun getProfileForPackage(packageName: String): GameProfileEntity? =
        profileDao.getProfile(packageName)

    suspend fun runBoost(enableDnd: Boolean): BoostResult = boostEngine.runBoost(enableDnd)

    suspend fun recordGameSession(session: GameSessionEntity) {
        if (session.durationMs >= 3000L) {
            sessionDao.insertSession(session)
        }
    }

    suspend fun loadClips(): List<ClipMediaItem> = clipsRepository.loadClips()

    suspend fun deleteClip(item: ClipMediaItem): Boolean = clipsRepository.deleteClip(item)

    fun shareClipIntent(item: ClipMediaItem) = clipsRepository.buildShareIntent(item)

    suspend fun updateSensitivityNotes(packageName: String, appName: String, notes: String) {
        val existing = profileDao.getProfile(packageName)
        profileDao.upsertProfile(
            (existing ?: GameProfileEntity(packageName = packageName, appName = appName))
                .copy(sensitivityNotes = notes, updatedAtMs = System.currentTimeMillis())
        )
    }

    // Settings updates
    suspend fun markFirstLaunchCompleted() = settingsDataStore.markFirstLaunchCompleted()
    suspend fun markGuideCompleted() = settingsDataStore.markGuideCompleted()
    suspend fun markOnboardingCompleted() = settingsDataStore.markOnboardingCompleted()
    suspend fun setHandleSide(side: HandleSide) = settingsDataStore.setHandleSide(side)
    suspend fun setHandleVerticalBias(bias: Float) = settingsDataStore.setHandleVerticalBias(bias)
    suspend fun setHandleOpacity(opacity: Float) = settingsDataStore.setHandleOpacity(opacity)
    suspend fun setGlassOpacity(opacity: Float) = settingsDataStore.setGlassOpacity(opacity)
    suspend fun setSoundEnabled(enabled: Boolean) = settingsDataStore.setSoundEnabled(enabled)
    suspend fun setHapticsEnabled(enabled: Boolean) = settingsDataStore.setHapticsEnabled(enabled)
    suspend fun setDndOnBoost(enabled: Boolean) = settingsDataStore.setDndOnBoost(enabled)
    suspend fun setBlockNotificationsInGame(enabled: Boolean) =
        settingsDataStore.setBlockNotificationsInGame(enabled)
    suspend fun setEdgeGestureGuard(enabled: Boolean) =
        settingsDataStore.setEdgeGestureGuard(enabled)
    suspend fun setOverlayServiceEnabled(enabled: Boolean) =
        settingsDataStore.setOverlayServiceEnabled(enabled)
    suspend fun setDockPackages(packages: List<String>) = settingsDataStore.setDockPackages(packages)
    suspend fun updateCrosshairConfig(config: CrosshairConfig) =
        settingsDataStore.updateCrosshairConfig(config)
    suspend fun setAudioEqPreset(preset: AudioEqPreset): String {
        settingsDataStore.setAudioEqPreset(preset)
        return audioEqController.applyPreset(preset)
    }
    suspend fun setLanguageCode(code: String) = settingsDataStore.setLanguageCode(code)
}
