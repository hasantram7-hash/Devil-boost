package com.example.service

import android.app.ActivityOptions
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.provider.Settings
import android.view.Display
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.DevilBoostApp
import com.example.MainActivity
import com.example.R
import com.example.core.model.CrosshairStyle
import com.example.core.model.HandleSide
import com.example.core.model.PerformanceMode
import com.example.data.local.GameSessionEntity
import com.example.data.repository.DevilBoostRepository
import com.example.data.system.ForegroundGameWatcher
import com.example.data.system.GameModeController
import com.example.data.system.SoundAndHapticFeedback
import com.example.data.system.SoundboardCue
import com.example.data.system.VoiceChangerEngine
import com.example.ui.components.CrosshairReticleCanvas
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Battery-efficient Foreground Service hosting:
 * - Curved Side-Corner Edge Handle docked on the Left or Right screen edge
 * - Slide-out iOS Frosted Glass Control Center over active games
 * - Non-touchable Pro Aim Crosshair overlay window
 * - Edge-Swipe Accidental Gesture Guard side strips
 * - UsageStatsManager foreground polling that pauses completely when screen is off or no game is active
 */
@AndroidEntryPoint
class OverlayPanelService :
    Service(),
    LifecycleOwner,
    SavedStateRegistryOwner,
    ViewModelStoreOwner {

    @Inject lateinit var repository: DevilBoostRepository
    @Inject lateinit var gameWatcher: ForegroundGameWatcher
    @Inject lateinit var gameModeController: GameModeController
    @Inject lateinit var feedback: SoundAndHapticFeedback
    @Inject lateinit var voiceEngine: VoiceChangerEngine

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val store = ViewModelStore()

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry
    override val viewModelStore: ViewModelStore get() = store

    private lateinit var windowManager: WindowManager
    private lateinit var captureEngine: ScreenCaptureEngine

    private var overlayView: ComposeView? = null
    private var crosshairView: ComposeView? = null
    private var cooldownPillView: ComposeView? = null
    private var leftGuardView: View? = null
    private var rightGuardView: View? = null
    private var summaryView: ComposeView? = null

    private var hudState by mutableStateOf(OverlayHudState())
    private var isHandleAttached = false
    private var isPreviewForced = false
    private var isScreenInteractive = true

    private var monitorJob: Job? = null
    private var fpsJob: Job? = null
    private var cooldownJob: Job? = null
    private var summaryDismissJob: Job? = null

    // Active game session tracking
    private var activeGamePackage: String? = null
    private var activeGameName: String = "Game Session"
    private var sessionStartMs: Long = 0L
    private var lastLaunchCommandMs: Long = 0L
    private var lastCapturePromptMs: Long = 0L
    private var lastPingCheckMs: Long = 0L
    private var latestPingMs: Int? = null
    private var pingInFlight = false
    private val tempSamples = mutableListOf<Float>()
    private val fpsSamples = mutableListOf<Int>()
    private val ramSamples = mutableListOf<Int>()

    private var hapticsEnabled = true
    private var dockPackages = emptyList<String>()

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    isScreenInteractive = false
                    collapseAndDetachForIdle()
                }
                Intent.ACTION_SCREEN_ON -> {
                    isScreenInteractive = true
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        captureEngine = ScreenCaptureEngine(this)

        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        isScreenInteractive = powerManager.isInteractive

        registerReceiver(
            screenReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
            }
        )

        startAsSpecialUseForeground("Standby: waiting for game launch")

        serviceScope.launch {
            repository.settingsFlow.collect { settings ->
                hapticsEnabled = settings.hapticsEnabled
                val dockChanged = dockPackages != settings.dockPackages
                dockPackages = settings.dockPackages
                if (dockChanged || hudState.dockApps.isEmpty()) {
                    val dockApps = repository.loadQuickLaunchApps(dockPackages)
                    hudState = hudState.copy(dockApps = dockApps)
                }
                val positionChanged = hudState.handleSide != settings.handleSide ||
                    hudState.handleVerticalBias != settings.handleVerticalBias

                hudState = hudState.copy(
                    handleSide = settings.handleSide,
                    handleVerticalBias = settings.handleVerticalBias,
                    handleOpacity = settings.handleOpacity,
                    glassOpacity = settings.glassOpacity,
                    focusModeEnabled = settings.blockNotificationsInGame || gameModeController.isDndEnabled(),
                    alertGuardEnabled = gameModeController.isAlertGuardEnabled(),
                    edgeGestureGuard = settings.edgeGestureGuard,
                    orientationLocked = gameModeController.isOrientationLocked(),
                    crosshairConfig = settings.crosshairConfig,
                    audioEqPreset = settings.audioEqPreset,
                    hasSavedVoiceClip = voiceEngine.hasSavedClip()
                )
                if (positionChanged && isHandleAttached && overlayView != null && !hudState.isExpanded) {
                    runCatching {
                        windowManager.updateViewLayout(overlayView, buildWindowParams(expanded = false))
                    }
                }
                syncCrosshairWindow()
                syncEdgeGuardWindows()
                syncCooldownPillWindow()
            }
        }

        serviceScope.launch {
            ScreenRecordService.recordingState.collect { recState ->
                hudState = hudState.copy(
                    isRecording = recState.isRecording,
                    statusBanner = recState.statusMessage ?: hudState.statusBanner
                )
            }
        }

        startMonitoringLoop()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                serviceScope.launch {
                    finishActiveSession(showSummary = false)
                    repository.setOverlayServiceEnabled(false)
                    stopSelf()
                }
            }
            ACTION_SHOW_PREVIEW -> {
                isPreviewForced = true
                activeGameName = intent.getStringExtra(EXTRA_GAME_NAME) ?: "Control Center Preview"
                activeGamePackage = intent.getStringExtra(EXTRA_GAME_PACKAGE)
                if (sessionStartMs == 0L) sessionStartMs = System.currentTimeMillis()
                hudState = hudState.copy(handleIntroKey = System.currentTimeMillis())
                attachOrUpdateOverlay(expanded = true)
            }
            ACTION_GAME_LAUNCHED -> {
                val pkg = intent.getStringExtra(EXTRA_GAME_PACKAGE)
                val name = intent.getStringExtra(EXTRA_GAME_NAME) ?: "Game"
                if (pkg != null) {
                    isPreviewForced = false
                    lastLaunchCommandMs = System.currentTimeMillis()
                    onGameEnteredForeground(pkg, name)
                }
            }
            ACTION_PROJECTION_GRANTED -> {
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, -1)
                @Suppress("DEPRECATION")
                val data = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_PROJECTION_DATA, Intent::class.java)
                } else {
                    intent.getParcelableExtra(EXTRA_PROJECTION_DATA)
                }
                val captureAction = intent.getStringExtra(EXTRA_CAPTURE_ACTION)
                val withMic = intent.getBooleanExtra(EXTRA_WITH_MIC, false)
                if (resultCode != -1 && data != null) {
                    handleMediaProjectionReady(resultCode, data, captureAction, withMic)
                }
            }
        }
        return START_STICKY
    }

    private fun startAsSpecialUseForeground(text: String) {
        val notification = buildNotification(text)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceCompat.startForeground(
                this,
                NOTIF_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun upgradeForegroundForMediaProjection(text: String, withMic: Boolean = false) {
        val notification = buildNotification(text)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val micFlag = if (withMic && gameModeController.checkPermissions().micGranted) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            } else {
                0
            }
            ServiceCompat.startForeground(
                this,
                NOTIF_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE or
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION or
                    micFlag
            )
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun upgradeForegroundForMicrophone(text: String) {
        val notification = buildNotification(text)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            gameModeController.checkPermissions().micGranted
        ) {
            ServiceCompat.startForeground(
                this,
                NOTIF_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE or
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startAsSpecialUseForeground(text)
        }
    }

    private fun buildNotification(statusText: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, OverlayPanelService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, DevilBoostApp.CHANNEL_OVERLAY)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("DevilBoost Game Handle")
            .setContentText(statusText)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, "Stop", stopIntent)
            .build()
    }

    private fun startMonitoringLoop() {
        monitorJob?.cancel()
        monitorJob = serviceScope.launch {
            var tickCount = 0
            var cachedGames = repository.loadGames()
            while (true) {
                if (!isScreenInteractive) {
                    delay(1500L)
                    continue
                }

                if (tickCount % 4 == 0 || cachedGames.isEmpty()) {
                    cachedGames = repository.loadGames()
                }
                val gameMap = cachedGames.associateBy { it.packageName }
                val perms = gameModeController.checkPermissions()
                val fgPkg = if (perms.usageStatsGranted) {
                    gameWatcher.getForegroundPackageName()
                } else {
                    null
                }

                val now = System.currentTimeMillis()
                val fgGame = fgPkg?.let { gameMap[it] }
                val inLaunchGrace = (now - lastLaunchCommandMs) in 0L..3500L
                val isActivelyRecording = ScreenRecordService.recordingState.value.isRecording || captureEngine.isRecording
                val inCaptureGrace = (now - lastCapturePromptMs) in 0L..12_000L || isActivelyRecording

                if (fgGame != null && fgGame.packageName != activeGamePackage) {
                    onGameEnteredForeground(fgGame.packageName, fgGame.appName)
                } else if (fgPkg != null && fgGame == null && !isPreviewForced && activeGamePackage != null && !inLaunchGrace) {
                    val skipFinishForCapture = fgPkg == packageName && inCaptureGrace
                    if (!skipFinishForCapture && !isActivelyRecording) {
                        val showSummary = fgPkg != packageName
                        finishActiveSession(showSummary = showSummary)
                    }
                }

                val activeGameEntry = activeGamePackage?.let { gameMap[it] }
                val shouldShow = isPreviewForced ||
                    isActivelyRecording ||
                    (fgGame != null && fgGame.panelEnabled) ||
                    (activeGamePackage != null && (activeGameEntry?.panelEnabled ?: true))

                if (shouldShow) {
                    if (!isHandleAttached) {
                        attachOrUpdateOverlay(expanded = hudState.isExpanded)
                    }
                    startFpsObserverIfNeeded()
                    syncCrosshairWindow()
                    syncEdgeGuardWindows()

                    if (!pingInFlight && now - lastPingCheckMs >= 2000L) {
                        lastPingCheckMs = now
                        pingInFlight = true
                        serviceScope.launch {
                            try {
                                val measured = repository.measurePingMs()
                                latestPingMs = measured
                                if (measured != null) {
                                    hudState = hudState.copy(
                                        pingHistory = (hudState.pingHistory + measured).takeLast(16)
                                    )
                                }
                            } finally {
                                pingInFlight = false
                            }
                        }
                    }

                    val stats = repository.snapshotDeviceStats(
                        estimatedFps = hudState.stats.estimatedFps
                    ).copy(pingMs = latestPingMs)
                    val elapsedSec = if (sessionStartMs > 0L) {
                        ((now - sessionStartMs) / 1000L).coerceAtLeast(0L)
                    } else {
                        0L
                    }

                    if (activeGamePackage != null && tickCount % 8 == 0) {
                        tempSamples += stats.batteryTempCelsius
                        ramSamples += stats.ramUsagePercent
                        fpsSamples += stats.estimatedFps
                    }

                    hudState = hudState.copy(
                        activeGameName = activeGameName,
                        activeGamePackage = activeGamePackage.orEmpty(),
                        sessionElapsedSeconds = elapsedSec,
                        stats = stats,
                        focusModeEnabled = gameModeController.isDndEnabled() || hudState.focusModeEnabled,
                        alertGuardEnabled = gameModeController.isAlertGuardEnabled(),
                        orientationLocked = gameModeController.isOrientationLocked(),
                        brightness = gameModeController.getSystemBrightness(),
                        mediaVolume = gameModeController.getMediaVolume()
                    )
                } else {
                    collapseAndDetachForIdle()
                }
                tickCount++
                delay(500L)
            }
        }
    }

    private fun startFpsObserverIfNeeded() {
        if (fpsJob?.isActive == true) return
        fpsJob = serviceScope.launch {
            repository.observeFrameRate().collect { fps ->
                hudState = hudState.copy(stats = hudState.stats.copy(estimatedFps = fps))
            }
        }
    }

    private fun collapseAndDetachForIdle() {
        fpsJob?.cancel()
        fpsJob = null
        val activeRec = captureEngine.isRecording || ScreenRecordService.recordingState.value.isRecording
        if (isHandleAttached && !activeRec) {
            detachOverlay()
        }
        detachCrosshairWindow()
        detachEdgeGuardWindows()
    }

    private fun onGameEnteredForeground(pkg: String, name: String) {
        val previousPkg = activeGamePackage
        val previousName = activeGameName
        val previousStart = sessionStartMs
        val prevTemps = tempSamples.toList()
        val prevFps = fpsSamples.toList()
        val prevRam = ramSamples.toList()

        activeGamePackage = pkg
        activeGameName = name
        sessionStartMs = System.currentTimeMillis()
        tempSamples.clear()
        fpsSamples.clear()
        ramSamples.clear()

        serviceScope.launch {
            if (previousPkg != null && previousPkg != pkg && previousStart > 0L) {
                val duration = System.currentTimeMillis() - previousStart
                if (duration >= 5_000L) {
                    val avgTemp = if (prevTemps.isNotEmpty()) prevTemps.average().toFloat()
                    else repository.snapshotDeviceStats().batteryTempCelsius
                    val peakTemp = prevTemps.maxOrNull() ?: avgTemp
                    val avgFpsVal = if (prevFps.isNotEmpty()) prevFps.average().toInt()
                    else hudState.stats.estimatedFps
                    val avgRamVal = if (prevRam.isNotEmpty()) prevRam.average().toInt()
                    else repository.snapshotDeviceStats().ramUsagePercent
                    repository.recordGameSession(
                        GameSessionEntity(
                            gamePackage = previousPkg,
                            gameName = previousName,
                            startTimeMs = previousStart,
                            durationMs = duration,
                            avgTempCelsius = avgTemp,
                            peakTempCelsius = peakTemp,
                            avgFps = avgFpsVal,
                            avgRamPercent = avgRamVal
                        )
                    )
                }
            }

            val profile = repository.getProfileForPackage(pkg)
            val mode = profile?.performanceMode?.let {
                runCatching { PerformanceMode.valueOf(it) }.getOrDefault(PerformanceMode.BALANCED)
            } ?: PerformanceMode.BALANCED

            gameModeController.applyPerformanceMode(mode, pkg)
            if (profile?.dndEnabled == true) gameModeController.setDndEnabled(true)
            if (profile?.orientationLock == true) gameModeController.setOrientationLock(true)
            if (profile != null && profile.brightnessOverride in 0.05f..1.0f) {
                gameModeController.setSystemBrightness(profile.brightnessOverride)
            }
            if (profile?.crosshairEnabled == true) {
                val style = runCatching { CrosshairStyle.valueOf(profile.crosshairStyle) }
                    .getOrDefault(CrosshairStyle.PLUS)
                repository.updateCrosshairConfig(
                    hudState.crosshairConfig.copy(enabled = true, style = style)
                )
            }

            hudState = hudState.copy(
                handleIntroKey = System.currentTimeMillis(),
                activeGameName = name,
                activeGamePackage = pkg,
                performanceMode = mode,
                focusModeEnabled = gameModeController.isDndEnabled(),
                activeSensitivityNotes = profile?.sensitivityNotes.orEmpty()
            )
            startAsSpecialUseForeground("Active handle: $name")
            if (profile?.panelEnabled != false) {
                attachOrUpdateOverlay(expanded = false)
            }
        }
    }

    private suspend fun finishActiveSession(showSummary: Boolean) {
        val pkg = activeGamePackage ?: return
        val duration = System.currentTimeMillis() - sessionStartMs
        if (duration >= 5_000L) {
            val avgTemp = if (tempSamples.isNotEmpty()) tempSamples.average().toFloat()
            else repository.snapshotDeviceStats().batteryTempCelsius
            val peakTemp = tempSamples.maxOrNull() ?: avgTemp
            val avgFps = if (fpsSamples.isNotEmpty()) fpsSamples.average().toInt()
            else hudState.stats.estimatedFps
            val avgRam = if (ramSamples.isNotEmpty()) ramSamples.average().toInt()
            else repository.snapshotDeviceStats().ramUsagePercent

            repository.recordGameSession(
                GameSessionEntity(
                    gamePackage = pkg,
                    gameName = activeGameName,
                    startTimeMs = sessionStartMs,
                    durationMs = duration,
                    avgTempCelsius = avgTemp,
                    peakTempCelsius = peakTemp,
                    avgFps = avgFps,
                    avgRamPercent = avgRam
                )
            )

            if (showSummary && Settings.canDrawOverlays(this)) {
                showPostMatchSummaryWindow(
                    PostMatchSummary(
                        gameName = activeGameName,
                        durationSec = duration / 1000L,
                        avgFps = avgFps,
                        peakTempC = peakTemp
                    )
                )
            }
        }
        activeGamePackage = null
        sessionStartMs = 0L
        tempSamples.clear()
        fpsSamples.clear()
        ramSamples.clear()
    }

    private fun showPostMatchSummaryWindow(summary: PostMatchSummary) {
        if (!Settings.canDrawOverlays(this)) return
        dismissSummaryWindow()
        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@OverlayPanelService)
            setViewTreeSavedStateRegistryOwner(this@OverlayPanelService)
            setViewTreeViewModelStoreOwner(this@OverlayPanelService)
            setContent {
                PostMatchSummaryBanner(
                    summary = summary,
                    onDismiss = { dismissSummaryWindow() }
                )
            }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL }

        runCatching {
            windowManager.addView(view, params)
            summaryView = view
        }
        summaryDismissJob?.cancel()
        summaryDismissJob = serviceScope.launch {
            delay(4500L)
            dismissSummaryWindow()
        }
    }

    private fun dismissSummaryWindow() {
        summaryView?.let { runCatching { windowManager.removeView(it) } }
        summaryView = null
    }

    private fun syncCrosshairWindow() {
        val active = (isHandleAttached || isPreviewForced || activeGamePackage != null) &&
            hudState.crosshairConfig.enabled &&
            Settings.canDrawOverlays(this)
        if (!active) {
            detachCrosshairWindow()
            return
        }
        if (crosshairView == null) {
            val view = ComposeView(this).apply {
                setViewTreeLifecycleOwner(this@OverlayPanelService)
                setViewTreeSavedStateRegistryOwner(this@OverlayPanelService)
                setViewTreeViewModelStoreOwner(this@OverlayPanelService)
                setContent {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CrosshairReticleCanvas(
                            config = hudState.crosshairConfig,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            )
            runCatching {
                windowManager.addView(view, params)
                crosshairView = view
            }
        }
    }

    private fun detachCrosshairWindow() {
        crosshairView?.let { runCatching { windowManager.removeView(it) } }
        crosshairView = null
    }

    private fun syncEdgeGuardWindows() {
        val active = (isHandleAttached || activeGamePackage != null) &&
            hudState.edgeGestureGuard &&
            !hudState.isExpanded &&
            Settings.canDrawOverlays(this)
        if (!active) {
            detachEdgeGuardWindows()
            return
        }
        if (leftGuardView == null) {
            val widthPx = (10 * resources.displayMetrics.density).toInt()
            val left = View(this)
            val right = View(this)
            val baseParams = { gravityEdge: Int ->
                WindowManager.LayoutParams(
                    widthPx,
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT
                ).apply { gravity = gravityEdge }
            }
            runCatching {
                windowManager.addView(left, baseParams(Gravity.START))
                windowManager.addView(right, baseParams(Gravity.END))
                leftGuardView = left
                rightGuardView = right
            }
        }
    }

    private fun detachEdgeGuardWindows() {
        leftGuardView?.let { runCatching { windowManager.removeView(it) } }
        rightGuardView?.let { runCatching { windowManager.removeView(it) } }
        leftGuardView = null
        rightGuardView = null
    }

    private fun attachOrUpdateOverlay(expanded: Boolean) {
        if (!Settings.canDrawOverlays(this)) return
        hudState = hudState.copy(isExpanded = expanded)
        syncEdgeGuardWindows()
        syncCooldownPillWindow()

        if (overlayView == null) {
            val composeView = ComposeView(this).apply {
                setViewTreeLifecycleOwner(this@OverlayPanelService)
                setViewTreeSavedStateRegistryOwner(this@OverlayPanelService)
                setViewTreeViewModelStoreOwner(this@OverlayPanelService)
                setContent {
                    val state = hudState
                    if (state.isExpanded) {
                        OverlayExpandedPanel(
                            state = state,
                            visible = true,
                            onCollapse = {
                                feedback.triggerPulse(hapticsEnabled)
                                isPreviewForced = false
                                attachOrUpdateOverlay(expanded = false)
                            },
                            onSelectMode = { mode ->
                                feedback.triggerPulse(hapticsEnabled)
                                val msg = gameModeController.applyPerformanceMode(
                                    mode,
                                    state.activeGamePackage.ifBlank { null }
                                )
                                hudState = hudState.copy(performanceMode = mode, statusBanner = msg)
                            },
                            onToggleFocusMode = {
                                feedback.triggerPulse(hapticsEnabled)
                                val next = !hudState.focusModeEnabled
                                val ok = gameModeController.setDndEnabled(next)
                                serviceScope.launch { repository.setBlockNotificationsInGame(next) }
                                hudState = hudState.copy(
                                    focusModeEnabled = next,
                                    alertGuardEnabled = if (!next) false else hudState.alertGuardEnabled,
                                    statusBanner = if (ok) {
                                        if (next) "Focus Mode active (Priority alerts only)"
                                        else "Focus Mode off"
                                    } else {
                                        "Allow DND Access in Permissions for Focus Mode"
                                    }
                                )
                            },
                            onToggleAlertGuard = {
                                feedback.triggerPulse(hapticsEnabled)
                                val next = !hudState.alertGuardEnabled
                                val ok = gameModeController.setAlertGuardEnabled(next)
                                hudState = hudState.copy(
                                    alertGuardEnabled = if (ok) next else hudState.alertGuardEnabled,
                                    focusModeEnabled = if (ok && next) true else if (ok) false else hudState.focusModeEnabled,
                                    statusBanner = if (ok) {
                                        if (next) "Alert Guard active (Calls & popups silenced)"
                                        else "Alert Guard off"
                                    } else {
                                        "Allow DND Access in Permissions for Alert Guard"
                                    }
                                )
                            },
                            onToggleEdgeGuard = {
                                feedback.triggerPulse(hapticsEnabled)
                                val next = !hudState.edgeGestureGuard
                                serviceScope.launch { repository.setEdgeGestureGuard(next) }
                                hudState = hudState.copy(
                                    edgeGestureGuard = next,
                                    statusBanner = if (next) "Edge Gesture Lock active" else "Edge Lock off"
                                )
                            },
                            onScreenshot = {
                                feedback.triggerPulse(hapticsEnabled)
                                lastCapturePromptMs = System.currentTimeMillis()
                                attachOrUpdateOverlay(expanded = false)
                                MediaProjectionActivity.launch(
                                    this@OverlayPanelService,
                                    MediaProjectionActivity.ACTION_SCREENSHOT
                                )
                            },
                            onToggleRecord = {
                                feedback.triggerPulse(hapticsEnabled, strong = true)
                                if (ScreenRecordService.recordingState.value.isRecording) {
                                    ScreenRecordService.stop(this@OverlayPanelService)
                                } else if (captureEngine.isRecording) {
                                    serviceScope.launch {
                                        captureEngine.stopRecording()
                                        startAsSpecialUseForeground("Active handle: $activeGameName")
                                        hudState = hudState.copy(
                                            isRecording = false,
                                            statusBanner = "Saved to Gallery (Movies/DevilBoost)"
                                        )
                                    }
                                } else {
                                    lastCapturePromptMs = System.currentTimeMillis()
                                    attachOrUpdateOverlay(expanded = false)
                                    ScreenCaptureActivity.launch(
                                        this@OverlayPanelService,
                                        withMic = hudState.micEnabled
                                    )
                                }
                            },
                            onToggleMic = {
                                feedback.triggerPulse(hapticsEnabled)
                                hudState = hudState.copy(micEnabled = !hudState.micEnabled)
                            },
                            onBrightnessChange = { value ->
                                val ok = gameModeController.setSystemBrightness(value)
                                hudState = hudState.copy(
                                    brightness = value,
                                    statusBanner = if (!ok) "Allow Brightness Control in Permissions" else null
                                )
                            },
                            onVolumeChange = { value ->
                                gameModeController.setMediaVolume(value)
                                hudState = hudState.copy(mediaVolume = value)
                            },
                            onClearRam = {
                                feedback.triggerPulse(hapticsEnabled, strong = true)
                                serviceScope.launch {
                                    val result = repository.runBoost(enableDnd = false)
                                    val updated = repository.snapshotDeviceStats(
                                        estimatedFps = hudState.stats.estimatedFps
                                    )
                                    hudState = hudState.copy(
                                        stats = updated,
                                        statusBanner = "Freed ${result.freedRamMb} MB (${result.killedProcessesCount} bg apps)"
                                    )
                                }
                            },
                            onLaunchDockApp = { app ->
                                feedback.triggerPulse(hapticsEnabled)
                                launchFloatingApp(app.packageName)
                            },
                            onAddDockApp = { app ->
                                feedback.triggerPulse(hapticsEnabled)
                                serviceScope.launch {
                                    val next = (dockPackages + app.packageName).distinct().take(4)
                                    repository.setDockPackages(next)
                                }
                            },
                            onRequestDockCandidates = {
                                serviceScope.launch {
                                    val all = repository.loadAllLaunchableApps()
                                    hudState = hudState.copy(allLaunchableApps = all)
                                }
                            },
                            onUpdateCrosshair = { nextConfig ->
                                serviceScope.launch { repository.updateCrosshairConfig(nextConfig) }
                            },
                            onSelectAudioEq = { preset ->
                                feedback.triggerPulse(hapticsEnabled)
                                serviceScope.launch {
                                    val msg = repository.setAudioEqPreset(preset)
                                    hudState = hudState.copy(audioEqPreset = preset, statusBanner = msg)
                                }
                            },
                            onSelectVoicePreset = { preset ->
                                feedback.triggerPulse(hapticsEnabled)
                                voiceEngine.currentPreset = preset
                                hudState = hudState.copy(voicePreset = preset)
                            },
                            onVoicePitchChange = { pitch ->
                                voiceEngine.pitchMultiplier = pitch
                                hudState = hudState.copy(voicePitchMultiplier = pitch)
                            },
                            onToggleVoiceMonitor = {
                                feedback.triggerPulse(hapticsEnabled)
                                if (voiceEngine.isMonitoring) {
                                    voiceEngine.stopMonitor()
                                    startAsSpecialUseForeground("Active handle: $activeGameName")
                                    hudState = hudState.copy(
                                        voiceMonitoring = false,
                                        voiceRecordingClip = false,
                                        hasSavedVoiceClip = voiceEngine.hasSavedClip()
                                    )
                                } else {
                                    upgradeForegroundForMicrophone("Local voice modulator preview")
                                    val started = voiceEngine.startMonitor { err ->
                                        hudState = hudState.copy(statusBanner = err)
                                    }
                                    hudState = hudState.copy(voiceMonitoring = started)
                                }
                            },
                            onToggleVoiceClipRecord = {
                                feedback.triggerPulse(hapticsEnabled)
                                if (voiceEngine.isRecordingClip) {
                                    val saved = voiceEngine.stopVoiceClipRecord()
                                    hudState = hudState.copy(
                                        voiceRecordingClip = false,
                                        hasSavedVoiceClip = voiceEngine.hasSavedClip(),
                                        statusBanner = if (saved) "Voice clip saved locally" else "Clip too short"
                                    )
                                } else {
                                    upgradeForegroundForMicrophone("Recording local voice clip")
                                    val started = voiceEngine.startVoiceClipRecord { err ->
                                        hudState = hudState.copy(statusBanner = err)
                                    }
                                    hudState = hudState.copy(
                                        voiceMonitoring = voiceEngine.isMonitoring,
                                        voiceRecordingClip = started
                                    )
                                }
                            },
                            onPlayVoiceClip = {
                                feedback.triggerPulse(hapticsEnabled)
                                voiceEngine.playLastVoiceClip()
                            },
                            onPlaySoundboard = { cue ->
                                feedback.triggerPulse(hapticsEnabled)
                                voiceEngine.playSoundboardCue(cue)
                            },
                            onStartCooldown = { sec ->
                                feedback.triggerPulse(hapticsEnabled)
                                startCooldownCountdown(sec)
                            },
                            onStopCooldown = {
                                feedback.triggerPulse(hapticsEnabled)
                                stopCooldownCountdown()
                            },
                            onSaveNotes = { notes ->
                                feedback.triggerPulse(hapticsEnabled)
                                val pkg = hudState.activeGamePackage
                                if (pkg.isNotBlank()) {
                                    serviceScope.launch {
                                        repository.updateSensitivityNotes(pkg, hudState.activeGameName, notes)
                                        hudState = hudState.copy(
                                            activeSensitivityNotes = notes,
                                            statusBanner = "Sensitivity notes saved"
                                        )
                                    }
                                }
                            }
                        )
                    } else {
                        SideEdgeHandleTab(
                            state = state,
                            onExpand = {
                                feedback.triggerPulse(hapticsEnabled)
                                attachOrUpdateOverlay(expanded = true)
                            },
                            onVerticalDrag = { deltaY ->
                                val screenHeightPx = resources.displayMetrics.heightPixels.coerceAtLeast(800)
                                val nextBias = (hudState.handleVerticalBias + (deltaY / screenHeightPx))
                                    .coerceIn(0.05f, 0.85f)
                                hudState = hudState.copy(handleVerticalBias = nextBias)
                                if (overlayView != null && !hudState.isExpanded) {
                                    runCatching {
                                        windowManager.updateViewLayout(overlayView, buildWindowParams(expanded = false))
                                    }
                                }
                            },
                            onVerticalDragEnd = {
                                val biasToSave = hudState.handleVerticalBias
                                serviceScope.launch { repository.setHandleVerticalBias(biasToSave) }
                            }
                        )
                    }
                }
                addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        v.systemGestureExclusionRects = if (!hudState.isExpanded && v.width > 0 && v.height > 0) {
                            listOf(Rect(0, 0, v.width, v.height))
                        } else {
                            emptyList()
                        }
                    }
                }
            }
            overlayView = composeView
            windowManager.addView(composeView, buildWindowParams(expanded))
            isHandleAttached = true
        } else {
            overlayView?.let { v ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    v.systemGestureExclusionRects = if (!expanded && v.width > 0 && v.height > 0) {
                        listOf(Rect(0, 0, v.width, v.height))
                    } else {
                        emptyList()
                    }
                }
                runCatching {
                    windowManager.updateViewLayout(v, buildWindowParams(expanded))
                }
            }
        }
    }

    private fun startCooldownCountdown(seconds: Int) {
        cooldownJob?.cancel()
        hudState = hudState.copy(cooldownRemainingSec = seconds)
        syncCooldownPillWindow()
        cooldownJob = serviceScope.launch {
            var remaining = seconds
            while (remaining > 0) {
                delay(1000L)
                remaining--
                hudState = hudState.copy(cooldownRemainingSec = remaining)
                if (remaining == 0) {
                    feedback.triggerPulse(hapticsEnabled, strong = true)
                    voiceEngine.playSoundboardCue(SoundboardCue.ALERT_PING)
                    hudState = hudState.copy(statusBanner = "Cooldown timer complete")
                    syncCooldownPillWindow()
                }
            }
        }
    }

    private fun stopCooldownCountdown() {
        cooldownJob?.cancel()
        cooldownJob = null
        hudState = hudState.copy(cooldownRemainingSec = 0)
        syncCooldownPillWindow()
    }

    private fun syncCooldownPillWindow() {
        val active = hudState.cooldownRemainingSec > 0 &&
            !hudState.isExpanded &&
            Settings.canDrawOverlays(this)
        if (!active) {
            cooldownPillView?.let { runCatching { windowManager.removeView(it) } }
            cooldownPillView = null
            return
        }
        if (cooldownPillView == null) {
            val view = ComposeView(this).apply {
                setViewTreeLifecycleOwner(this@OverlayPanelService)
                setViewTreeSavedStateRegistryOwner(this@OverlayPanelService)
                setViewTreeViewModelStoreOwner(this@OverlayPanelService)
                setContent {
                    FloatingCooldownPill(
                        remainingSeconds = hudState.cooldownRemainingSec,
                        onTap = { attachOrUpdateOverlay(expanded = true) }
                    )
                }
            }
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = (resources.displayMetrics.density * 14).toInt()
            }
            runCatching {
                windowManager.addView(view, params)
                cooldownPillView = view
            }
        }
    }

    private fun buildWindowParams(expanded: Boolean): WindowManager.LayoutParams {
        val type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        return if (expanded) {
            WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                type,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            }
        } else {
            val edgeGravity = if (hudState.handleSide == HandleSide.LEFT) Gravity.START else Gravity.END
            val screenHeightPx = resources.displayMetrics.heightPixels.coerceAtLeast(800)
            WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = edgeGravity or Gravity.TOP
                x = 0
                y = (screenHeightPx * hudState.handleVerticalBias).toInt()
            }
        }
    }

    private fun detachOverlay() {
        overlayView?.let { runCatching { windowManager.removeView(it) } }
        overlayView = null
        isHandleAttached = false
    }

    private fun handleMediaProjectionReady(
        resultCode: Int,
        data: Intent,
        captureAction: String?,
        withMic: Boolean
    ) {
        val allowMic = withMic && gameModeController.checkPermissions().micGranted
        upgradeForegroundForMediaProjection(
            text = "Capturing gameplay media",
            withMic = captureAction == MediaProjectionActivity.ACTION_RECORD && allowMic
        )
        val projectionManager =
            getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val projection = projectionManager.getMediaProjection(resultCode, data)
        if (projection == null) {
            hudState = hudState.copy(statusBanner = "Screen capture session unavailable")
            startAsSpecialUseForeground("Active handle: $activeGameName")
            return
        }

        if (captureAction == MediaProjectionActivity.ACTION_RECORD) {
            val started = captureEngine.startRecording(projection, allowMic) { err ->
                hudState = hudState.copy(isRecording = false, statusBanner = err)
                startAsSpecialUseForeground("Active handle: $activeGameName")
            }
            hudState = hudState.copy(
                isRecording = started,
                statusBanner = if (started) "Recording to Movies/DevilBoost" else hudState.statusBanner
            )
            if (started) {
                upgradeForegroundForMediaProjection(
                    text = "Recording gameplay (Movies/DevilBoost)",
                    withMic = allowMic
                )
            }
        } else {
            serviceScope.launch {
                delay(220L)
                captureEngine.captureScreenshot(projection) { _, message ->
                    startAsSpecialUseForeground("Active handle: $activeGameName")
                    hudState = hudState.copy(statusBanner = message)
                }
            }
        }
    }

    private fun launchFloatingApp(targetPkg: String) {
        val launchIntent = packageManager.getLaunchIntentForPackage(targetPkg)?.apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or
                    Intent.FLAG_ACTIVITY_MULTIPLE_TASK
            )
        }
        if (launchIntent == null) {
            hudState = hudState.copy(statusBanner = "App unavailable")
            return
        }
        attachOrUpdateOverlay(expanded = false)
        runCatching {
            val display = (getSystemService(Context.DISPLAY_SERVICE) as DisplayManager)
                .getDisplay(Display.DEFAULT_DISPLAY)
            val options = ActivityOptions.makeBasic()
            if (display != null) {
                val w = resources.displayMetrics.widthPixels
                val h = resources.displayMetrics.heightPixels
                options.setLaunchBounds(Rect(w / 10, h / 6, w * 9 / 10, h * 3 / 4))
            }
            startActivity(launchIntent, options.toBundle())
        }.onFailure {
            startActivity(launchIntent)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        runCatching { unregisterReceiver(screenReceiver) }
        voiceEngine.stopMonitor()
        cooldownJob?.cancel()
        if (captureEngine.isRecording) {
            captureEngine.stopRecordingSync()
        }
        serviceScope.launch {
            finishActiveSession(showSummary = false)
        }
        detachOverlay()
        detachCrosshairWindow()
        detachEdgeGuardWindows()
        cooldownPillView?.let { runCatching { windowManager.removeView(it) } }
        cooldownPillView = null
        dismissSummaryWindow()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        serviceScope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val NOTIF_ID = 4401
        const val ACTION_STOP = "com.example.action.STOP_OVERLAY"
        const val ACTION_SHOW_PREVIEW = "com.example.action.SHOW_OVERLAY_PREVIEW"
        const val ACTION_GAME_LAUNCHED = "com.example.action.GAME_LAUNCHED"
        const val ACTION_PROJECTION_GRANTED = "com.example.action.PROJECTION_GRANTED"

        const val EXTRA_GAME_PACKAGE = "extra_game_package"
        const val EXTRA_GAME_NAME = "extra_game_name"
        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_PROJECTION_DATA = "extra_projection_data"
        const val EXTRA_CAPTURE_ACTION = "extra_capture_action"
        const val EXTRA_WITH_MIC = "extra_with_mic"
    }
}
