package com.example.data.system

import android.app.ActivityManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build

/**
 * Detects the active foreground application package using UsageStatsManager.queryEvents()
 * with safe fallbacks to queryUsageStats() and ActivityManager.runningAppProcesses.
 */
class ForegroundGameWatcher(private val context: Context) {

    private val usageStatsManager =
        context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
    private val activityManager =
        context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager

    fun getForegroundPackageName(lookbackMs: Long = 60_000L): String? {
        val now = System.currentTimeMillis()

        val fromEvents = runCatching {
            val events = usageStatsManager.queryEvents(now - lookbackMs, now) ?: return@runCatching null
            val event = UsageEvents.Event()
            var lastPkg: String? = null
            var lastTime = 0L
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val isResumed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
                } else {
                    @Suppress("DEPRECATION")
                    event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
                }
                if (isResumed && event.timeStamp >= lastTime && !event.packageName.isNullOrBlank()) {
                    lastTime = event.timeStamp
                    lastPkg = event.packageName
                }
            }
            lastPkg
        }.getOrNull()

        if (!fromEvents.isNullOrBlank()) return fromEvents

        val fromUsageStats = runCatching {
            val stats = usageStatsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                now - 180_000L,
                now
            ) ?: return@runCatching null
            stats
                .filter { !it.packageName.isNullOrBlank() && it.lastTimeUsed > now - 180_000L }
                .maxByOrNull { it.lastTimeUsed }
                ?.packageName
        }.getOrNull()

        if (!fromUsageStats.isNullOrBlank()) return fromUsageStats

        return runCatching {
            activityManager.runningAppProcesses
                ?.firstOrNull { proc ->
                    proc.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
                }
                ?.pkgList
                ?.firstOrNull { it != context.packageName }
        }.getOrNull()
    }
}
