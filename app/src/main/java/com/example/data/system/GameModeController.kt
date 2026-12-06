package com.example.data.system

import android.Manifest
import android.app.AppOpsManager
import android.app.GameManager
import android.app.GameState
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.core.model.PerformanceMode
import com.example.core.model.PermissionStatus
import kotlin.math.roundToInt

/**
 * Manages system permissions inspection and OS-level game mode, DND focus,
 * brightness, media volume, and orientation lock controls.
 */
class GameModeController(private val context: Context) {

    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private val audioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    fun checkPermissions(): PermissionStatus {
        val overlayGranted = Settings.canDrawOverlays(context)
        val usageStatsGranted = hasUsageStatsPermission()
        val dndGranted = notificationManager.isNotificationPolicyAccessGranted
        val notificationsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val micGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val writeSettingsGranted = Settings.System.canWrite(context)

        return PermissionStatus(
            overlayGranted = overlayGranted,
            usageStatsGranted = usageStatsGranted,
            dndAccessGranted = dndGranted,
            notificationsGranted = notificationsGranted,
            micGranted = micGranted,
            writeSettingsGranted = writeSettingsGranted
        )
    }

    private fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun isDndEnabled(): Boolean {
        return notificationManager.currentInterruptionFilter !=
            NotificationManager.INTERRUPTION_FILTER_ALL
    }

    fun setDndEnabled(enabled: Boolean): Boolean {
        if (!notificationManager.isNotificationPolicyAccessGranted) return false
        return runCatching {
            val filter = if (enabled) {
                NotificationManager.INTERRUPTION_FILTER_PRIORITY
            } else {
                NotificationManager.INTERRUPTION_FILTER_ALL
            }
            notificationManager.setInterruptionFilter(filter)
            true
        }.getOrDefault(false)
    }

    fun isAlertGuardEnabled(): Boolean {
        val filter = notificationManager.currentInterruptionFilter
        return filter == NotificationManager.INTERRUPTION_FILTER_ALARMS ||
            filter == NotificationManager.INTERRUPTION_FILTER_NONE
    }

    fun setAlertGuardEnabled(enabled: Boolean): Boolean {
        if (!notificationManager.isNotificationPolicyAccessGranted) return false
        return runCatching {
            val filter = if (enabled) {
                NotificationManager.INTERRUPTION_FILTER_ALARMS
            } else {
                NotificationManager.INTERRUPTION_FILTER_ALL
            }
            notificationManager.setInterruptionFilter(filter)
            true
        }.getOrDefault(false)
    }

    /**
     * Integrates with Android's GameManager API where supported (Android 12/13+).
     */
    fun applyPerformanceMode(mode: PerformanceMode, targetPackage: String? = null): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val gameManager = context.getSystemService(GameManager::class.java)
            if (gameManager != null) {
                if (!targetPackage.isNullOrBlank()) {
                    runCatching {
                        val setGameModeMethod = gameManager.javaClass.getMethod(
                            "setGameMode",
                            String::class.java,
                            Int::class.javaPrimitiveType
                        )
                        setGameModeMethod.invoke(gameManager, targetPackage, mode.gameManagerMode)
                        return "GameManager mode set: ${mode.label}"
                    }
                }
                runCatching {
                    val stateMode = when (mode) {
                        PerformanceMode.BATTERY_SAVER -> GameState.MODE_CONTENT
                        PerformanceMode.BALANCED -> GameState.MODE_NONE
                        PerformanceMode.DEVIL_MODE -> GameState.MODE_GAMEPLAY_UNINTERRUPTIBLE
                    }
                    gameManager.setGameState(GameState(false, stateMode))
                    return "GameManager state synced: ${mode.label}"
                }
            }
        }
        return "Profile active: ${mode.label}"
    }

    fun getSystemBrightness(): Float {
        return runCatching {
            val raw = Settings.System.getInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS
            )
            (raw / 255f).coerceIn(0.05f, 1.0f)
        }.getOrDefault(0.7f)
    }

    fun setSystemBrightness(normalized: Float): Boolean {
        if (!Settings.System.canWrite(context)) return false
        return runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            val value = (normalized.coerceIn(0.05f, 1.0f) * 255f).roundToInt()
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                value
            )
            true
        }.getOrDefault(false)
    }

    fun getMediaVolume(): Float {
        return runCatching {
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            (current.toFloat() / max.toFloat()).coerceIn(0f, 1f)
        }.getOrDefault(0.6f)
    }

    fun setMediaVolume(normalized: Float) {
        runCatching {
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val target = (normalized.coerceIn(0f, 1f) * max).roundToInt()
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        }
    }

    fun isOrientationLocked(): Boolean {
        return runCatching {
            Settings.System.getInt(
                context.contentResolver,
                Settings.System.ACCELEROMETER_ROTATION,
                1
            ) == 0
        }.getOrDefault(false)
    }

    fun setOrientationLock(locked: Boolean): Boolean {
        if (!Settings.System.canWrite(context)) return false
        return runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.ACCELEROMETER_ROTATION,
                if (locked) 0 else 1
            )
            true
        }.getOrDefault(false)
    }
}
