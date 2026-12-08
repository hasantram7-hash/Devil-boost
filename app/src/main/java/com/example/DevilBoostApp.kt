package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.google.android.gms.ads.MobileAds
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Application entry point configuring Hilt DI, notification channels,
 * and background initialization of Google Mobile Ads.
 */
@HiltAndroidApp
class DevilBoostApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        appScope.launch {
            runCatching { MobileAds.initialize(this@DevilBoostApp) }
        }
    }

    private fun createNotificationChannels() {
        val manager = getSystemService(NotificationManager::class.java) ?: return

        val overlayChannel = NotificationChannel(
            CHANNEL_OVERLAY,
            "In-Game HUD Overlay",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Keeps the DevilBoost slide-down panel active during gameplay"
            setShowBadge(false)
        }

        val captureChannel = NotificationChannel(
            CHANNEL_CAPTURE,
            "Gameplay Capture & Screenshots",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Alerts for active screen recording and saved screenshots"
        }

        manager.createNotificationChannel(overlayChannel)
        manager.createNotificationChannel(captureChannel)
    }

    companion object {
        const val CHANNEL_OVERLAY = "devilboost_overlay_channel"
        const val CHANNEL_CAPTURE = "devilboost_capture_channel"
    }
}
