package com.example.data.system

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import com.example.core.model.BoostResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Executes real, Android-compliant memory & background cleanup:
 * - Terminates killable background processes via ActivityManager
 * - Clears DevilBoost's own caches and requests system memory reclaim
 * - Optionally enables Do Not Disturb if notification policy access is granted
 * - Measures real before/after RAM usage without fabricating fake CPU/GPU claims
 */
class BoostEngine(
    private val context: Context,
    private val deviceMonitor: DeviceMonitor,
    private val gameModeController: GameModeController
) {
    private val activityManager =
        context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    private val packageManager = context.packageManager

    suspend fun runBoost(enableDnd: Boolean): BoostResult = withContext(Dispatchers.IO) {
        val beforeStats = deviceMonitor.snapshotStats()

        // 1. Clear app cache directories
        var clearedBytes = 0L
        clearedBytes += clearDir(context.cacheDir)
        context.externalCacheDir?.let { clearedBytes += clearDir(it) }

        // 2. Kill killable background processes of non-system / non-critical packages
        var killedCount = 0
        val launchIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                launchIntent,
                PackageManager.ResolveInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(launchIntent, 0)
        }

        val targetPackages = apps.mapNotNull { it.activityInfo?.applicationInfo }
            .filter { info ->
                info.packageName != context.packageName &&
                    (info.flags and ApplicationInfo.FLAG_PERSISTENT) == 0
            }
            .map { it.packageName }
            .distinct()

        for (pkg in targetPackages) {
            runCatching {
                activityManager.killBackgroundProcesses(pkg)
                killedCount++
            }
        }

        // 3. Enable DND if requested and permitted
        var dndActivated = false
        if (enableDnd) {
            dndActivated = gameModeController.setDndEnabled(true)
        }

        // 4. Hint runtime GC and measure updated RAM
        System.gc()
        delay(320L)
        val afterStats = deviceMonitor.snapshotStats()
        val freedMb = (beforeStats.usedRamMb - afterStats.usedRamMb).coerceAtLeast(0L)

        BoostResult(
            beforeRamUsedMb = beforeStats.usedRamMb,
            afterRamUsedMb = afterStats.usedRamMb,
            freedRamMb = freedMb,
            killedProcessesCount = killedCount,
            cacheClearedBytes = clearedBytes,
            dndActivated = dndActivated
        )
    }

    private fun clearDir(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        var freed = 0L
        dir.listFiles()?.forEach { child ->
            if (child.isDirectory) {
                freed += clearDir(child)
                child.delete()
            } else {
                val len = child.length()
                if (child.delete()) freed += len
            }
        }
        return freed
    }
}
