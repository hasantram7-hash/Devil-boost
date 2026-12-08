package com.example.core.model

import android.graphics.drawable.Drawable
import android.net.Uri

enum class PerformanceMode(val label: String, val gameManagerMode: Int) {
    BATTERY_SAVER("Battery Saver", 3),
    BALANCED("Balanced", 1),
    DEVIL_MODE("Devil Mode", 2)
}

enum class HandleSide(val label: String) {
    LEFT("Left Edge"),
    RIGHT("Right Edge")
}

enum class CrosshairStyle(val label: String) {
    DOT("Dot"),
    PLUS("Plus +"),
    CIRCLE("Circle"),
    T_RETICLE("T-Reticle"),
    CUSTOM_PNG("PNG")
}

enum class VoicePreset(
    val label: String,
    val pitchRatio: Float,
    val robotModHz: Float,
    val echoMix: Float
) {
    NORMAL("Normal", 1.0f, 0f, 0f),
    DEVIL_DEEP("Devil Deep", 0.68f, 0f, 0.22f),
    CYBER_ROBOT("Cyber Robot", 0.92f, 46f, 0.14f),
    HIGH_PITCH("High Pitch", 1.38f, 0f, 0f),
    HELIUM("Helium", 1.66f, 0f, 0f),
    CAVE_ECHO("Cave Echo", 0.88f, 0f, 0.55f)
}

enum class AudioEqPreset(val label: String) {
    BALANCED("Balanced"),
    FOOTSTEP_CLARITY("Footstep Clarity"),
    BASS("Bass")
}

data class CrosshairConfig(
    val enabled: Boolean = false,
    val style: CrosshairStyle = CrosshairStyle.PLUS,
    val colorArgb: Long = 0xFFE5101DL,
    val sizeDp: Float = 24f,
    val opacity: Float = 0.90f,
    val offsetX: Int = 0,
    val offsetY: Int = 0,
    val customPngPath: String = ""
)

data class GameApp(
    val packageName: String,
    val appName: String,
    val icon: Drawable?,
    val isDetectedGame: Boolean,
    val autoBoostOnLaunch: Boolean = true,
    val dndEnabled: Boolean = false,
    val panelEnabled: Boolean = true,
    val performanceMode: PerformanceMode = PerformanceMode.BALANCED,
    val orientationLock: Boolean = false,
    val brightnessOverride: Float = -1f,
    val crosshairEnabled: Boolean = false,
    val crosshairStyle: CrosshairStyle = CrosshairStyle.PLUS,
    val sensitivityNotes: String = ""
)

data class DeviceStats(
    val totalRamMb: Long = 0L,
    val availableRamMb: Long = 0L,
    val usedRamMb: Long = 0L,
    val ramUsagePercent: Int = 0,
    val batteryTempCelsius: Float = 0f,
    val batteryLevelPercent: Int = 0,
    val batteryDrainMa: Int = 0,
    val isCharging: Boolean = false,
    val totalStorageGb: Float = 0f,
    val freeStorageGb: Float = 0f,
    val usedStoragePercent: Int = 0,
    val refreshRateHz: Int = 60,
    val estimatedFps: Int = 60,
    val pingMs: Int? = null
)

data class DeviceDiagnostics(
    val manufacturer: String,
    val model: String,
    val hardwareBoard: String,
    val socInfo: String,
    val cpuAbis: String,
    val cpuCores: Int,
    val cpuMaxFreqMhz: List<Int>,
    val gpuRenderer: String,
    val gpuVendor: String,
    val androidVersion: String,
    val sdkInt: Int,
    val securityPatch: String,
    val kernelVersion: String,
    val totalRamMb: Long,
    val availableRamMb: Long,
    val batteryHealth: String,
    val batteryVoltageMv: Int,
    val batteryTech: String,
    val batteryTempC: Float,
    val displayResolution: String,
    val refreshRateHz: Float
)

data class BoostResult(
    val beforeRamUsedMb: Long,
    val afterRamUsedMb: Long,
    val freedRamMb: Long,
    val killedProcessesCount: Int,
    val cacheClearedBytes: Long,
    val dndActivated: Boolean,
    val timestampMs: Long = System.currentTimeMillis()
)

data class OverlaySettings(
    val firstLaunchCompleted: Boolean = false,
    val guideCompleted: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val handleSide: HandleSide = HandleSide.RIGHT,
    val handleVerticalBias: Float = 0.16f,
    val handleOpacity: Float = 0.85f,
    val glassOpacity: Float = 0.72f,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val dndOnBoost: Boolean = false,
    val blockNotificationsInGame: Boolean = false,
    val edgeGestureGuard: Boolean = false,
    val overlayServiceEnabled: Boolean = false,
    val dockPackages: List<String> = emptyList(),
    val crosshairConfig: CrosshairConfig = CrosshairConfig(),
    val audioEqPreset: AudioEqPreset = AudioEqPreset.BALANCED,
    val languageCode: String = "en"
)

data class ClipMediaItem(
    val id: Long,
    val uri: Uri,
    val displayName: String,
    val isVideo: Boolean,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedSeconds: Long
)

data class PermissionStatus(
    val overlayGranted: Boolean = false,
    val usageStatsGranted: Boolean = false,
    val dndAccessGranted: Boolean = false,
    val notificationsGranted: Boolean = false,
    val micGranted: Boolean = false,
    val writeSettingsGranted: Boolean = false
)
