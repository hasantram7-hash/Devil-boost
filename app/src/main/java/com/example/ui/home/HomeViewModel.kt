package com.example.ui.home

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.BoostResult
import com.example.core.model.CrosshairStyle
import com.example.core.model.DeviceStats
import com.example.core.model.GameApp
import com.example.core.model.OverlaySettings
import com.example.core.model.PerformanceMode
import com.example.core.model.PermissionStatus
import com.example.data.repository.DevilBoostRepository
import com.example.data.system.SoundAndHapticFeedback
import com.example.service.OverlayPanelService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val stats: DeviceStats = DeviceStats(),
    val games: List<GameApp> = emptyList(),
    val addableApps: List<GameApp> = emptyList(),
    val isBoosting: Boolean = false,
    val lastBoostResult: BoostResult? = null,
    val permissions: PermissionStatus = PermissionStatus(),
    val isLoadingGames: Boolean = true,
    val statusMessage: String? = null
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: DevilBoostRepository,
    private val feedback: SoundAndHapticFeedback
) : ViewModel() {

    val settings: StateFlow<OverlaySettings> = repository.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        OverlaySettings()
    )

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        refreshPermissionsAndGames()
        startTelemetryPolling()
        observeProfilesChanges()
    }

    private fun observeProfilesChanges() {
        viewModelScope.launch {
            repository.profilesFlow.collect {
                val loaded = repository.loadGames()
                _uiState.update { it.copy(games = loaded, isLoadingGames = false) }
            }
        }
    }

    private fun startTelemetryPolling() {
        viewModelScope.launch {
            while (true) {
                val snapshot = repository.snapshotDeviceStats()
                _uiState.update { it.copy(stats = snapshot) }
                delay(2000L)
            }
        }
    }

    fun refreshPermissionsAndGames() {
        viewModelScope.launch {
            val perms = repository.checkPermissions()
            val games = repository.loadGames()
            _uiState.update {
                it.copy(permissions = perms, games = games, isLoadingGames = false)
            }
        }
    }

    fun runBoost() {
        if (_uiState.value.isBoosting) return
        val currentSettings = settings.value
        feedback.triggerPulse(currentSettings.hapticsEnabled, strong = true)
        viewModelScope.launch {
            _uiState.update { it.copy(isBoosting = true, statusMessage = null) }
            val result = repository.runBoost(enableDnd = currentSettings.dndOnBoost)
            val updatedStats = repository.snapshotDeviceStats()
            feedback.triggerPulse(currentSettings.hapticsEnabled, strong = false)
            _uiState.update {
                it.copy(
                    isBoosting = false,
                    lastBoostResult = result,
                    stats = updatedStats
                )
            }
        }
    }

    fun loadAddableApps() {
        viewModelScope.launch {
            val existing = _uiState.value.games.map { it.packageName }.toSet()
            val candidates = repository.loadAllLaunchableApps(excluded = existing)
            _uiState.update { it.copy(addableApps = candidates) }
        }
    }

    fun addCustomGame(app: GameApp) {
        feedback.triggerPulse(settings.value.hapticsEnabled)
        viewModelScope.launch {
            repository.addCustomGame(app)
            val updatedGames = repository.loadGames()
            _uiState.update { it.copy(games = updatedGames) }
        }
    }

    fun saveQuickProfile(
        game: GameApp,
        autoBoostOnLaunch: Boolean,
        dndEnabled: Boolean,
        panelEnabled: Boolean,
        mode: PerformanceMode,
        orientationLock: Boolean,
        crosshairEnabled: Boolean,
        crosshairStyle: CrosshairStyle,
        sensitivityNotes: String
    ) {
        feedback.triggerPulse(settings.value.hapticsEnabled)
        viewModelScope.launch {
            repository.saveGameProfile(
                packageName = game.packageName,
                appName = game.appName,
                autoBoostOnLaunch = autoBoostOnLaunch,
                dndEnabled = dndEnabled,
                panelEnabled = panelEnabled,
                performanceMode = mode,
                orientationLock = orientationLock,
                brightnessOverride = game.brightnessOverride,
                crosshairEnabled = crosshairEnabled,
                crosshairStyle = crosshairStyle,
                sensitivityNotes = sensitivityNotes
            )
        }
    }

    fun removeGame(game: GameApp) {
        feedback.triggerPulse(settings.value.hapticsEnabled)
        viewModelScope.launch {
            repository.removeGameFromLauncher(game.packageName, game.appName)
        }
    }

    fun toggleOverlayService(enable: Boolean) {
        feedback.triggerPulse(settings.value.hapticsEnabled)
        val perms = repository.checkPermissions()
        if (enable && !perms.overlayGranted) {
            _uiState.update {
                it.copy(statusMessage = "Grant 'Display Over Other Apps' permission first.")
            }
            return
        }
        viewModelScope.launch {
            repository.setOverlayServiceEnabled(enable)
            val intent = Intent(context, OverlayPanelService::class.java)
            if (enable) {
                context.startForegroundService(intent)
                if (!perms.usageStatsGranted) {
                    _uiState.update {
                        it.copy(statusMessage = "Control Center armed. Grant Usage Access in Permissions to auto-detect apps.")
                    }
                }
            } else {
                intent.action = OverlayPanelService.ACTION_STOP
                context.startService(intent)
            }
        }
    }

    fun previewOverlayHud() {
        val perms = repository.checkPermissions()
        if (!perms.overlayGranted) {
            _uiState.update {
                it.copy(statusMessage = "Grant 'Display Over Other Apps' permission to preview the HUD.")
            }
            return
        }
        feedback.triggerPulse(settings.value.hapticsEnabled)
        viewModelScope.launch {
            repository.setOverlayServiceEnabled(true)
            val intent = Intent(context, OverlayPanelService::class.java).apply {
                action = OverlayPanelService.ACTION_SHOW_PREVIEW
                putExtra(OverlayPanelService.EXTRA_GAME_NAME, "In-Game Control Center")
            }
            context.startForegroundService(intent)
        }
    }

    /**
     * Single-tap game launch: runs auto-boost if configured, arms overlay service, and opens game.
     */
    fun launchGame(game: GameApp) {
        feedback.triggerPulse(settings.value.hapticsEnabled, strong = true)
        val launchIntent = context.packageManager.getLaunchIntentForPackage(game.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (launchIntent == null) {
            _uiState.update { it.copy(statusMessage = "Unable to launch ${game.appName}") }
            return
        }

        viewModelScope.launch {
            if (game.autoBoostOnLaunch) {
                val res = repository.runBoost(enableDnd = game.dndEnabled)
                _uiState.update { it.copy(lastBoostResult = res) }
            }
            if (game.panelEnabled && repository.checkPermissions().overlayGranted) {
                repository.setOverlayServiceEnabled(true)
                val serviceIntent = Intent(context, OverlayPanelService::class.java).apply {
                    action = OverlayPanelService.ACTION_GAME_LAUNCHED
                    putExtra(OverlayPanelService.EXTRA_GAME_PACKAGE, game.packageName)
                    putExtra(OverlayPanelService.EXTRA_GAME_NAME, game.appName)
                }
                context.startForegroundService(serviceIntent)
            }
            context.startActivity(launchIntent)
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
