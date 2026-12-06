package com.example.data.system

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import com.example.core.model.CrosshairStyle
import com.example.core.model.GameApp
import com.example.core.model.PerformanceMode
import com.example.data.local.GameProfileEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Discovers installed games via Android package category metadata and merges them with
 * user-added or customized per-game profiles, plus floating dock app discovery.
 */
class GameDetector(private val context: Context) {

    private val pm: PackageManager = context.packageManager

    suspend fun loadGames(savedProfiles: List<GameProfileEntity>): List<GameApp> =
        withContext(Dispatchers.IO) {
            val profileMap = savedProfiles.associateBy { it.packageName }
            val launchIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(
                    launchIntent,
                    PackageManager.ResolveInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(launchIntent, 0)
            }

            val seenPackages = HashSet<String>()
            val result = mutableListOf<GameApp>()

            for (info in resolveInfos) {
                val appInfo = info.activityInfo?.applicationInfo ?: continue
                val pkg = appInfo.packageName
                if (pkg == context.packageName || !seenPackages.add(pkg)) continue

                val isCategoryGame = appInfo.category == ApplicationInfo.CATEGORY_GAME ||
                    @Suppress("DEPRECATION")
                    ((appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0)

                val profile = profileMap[pkg]
                if (profile?.isExcluded == true) continue
                val include = isCategoryGame || (profile?.isCustomAdded == true)
                if (!include) continue

                val label = info.loadLabel(pm).toString().ifEmpty { pkg }
                val icon = runCatching { info.loadIcon(pm) }.getOrNull()
                val mode = profile?.performanceMode?.let {
                    runCatching { PerformanceMode.valueOf(it) }.getOrDefault(PerformanceMode.BALANCED)
                } ?: PerformanceMode.BALANCED
                val chStyle = profile?.crosshairStyle?.let {
                    runCatching { CrosshairStyle.valueOf(it) }.getOrDefault(CrosshairStyle.PLUS)
                } ?: CrosshairStyle.PLUS

                result += GameApp(
                    packageName = pkg,
                    appName = label,
                    icon = icon,
                    isDetectedGame = isCategoryGame,
                    autoBoostOnLaunch = profile?.autoBoostOnLaunch ?: true,
                    dndEnabled = profile?.dndEnabled ?: false,
                    panelEnabled = profile?.panelEnabled ?: true,
                    performanceMode = mode,
                    orientationLock = profile?.orientationLock ?: false,
                    brightnessOverride = profile?.brightnessOverride ?: -1f,
                    crosshairEnabled = profile?.crosshairEnabled ?: false,
                    crosshairStyle = chStyle,
                    sensitivityNotes = profile?.sensitivityNotes.orEmpty()
                )
            }

            result.sortedBy { it.appName.lowercase() }
        }

    suspend fun loadAllLaunchableApps(excludedPackages: Set<String> = emptySet()): List<GameApp> =
        withContext(Dispatchers.IO) {
            val launchIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(
                    launchIntent,
                    PackageManager.ResolveInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(launchIntent, 0)
            }

            val seen = HashSet<String>()
            resolveInfos.mapNotNull { info ->
                val appInfo = info.activityInfo?.applicationInfo ?: return@mapNotNull null
                val pkg = appInfo.packageName
                if (pkg == context.packageName || pkg in excludedPackages || !seen.add(pkg)) {
                    return@mapNotNull null
                }
                val isGame = appInfo.category == ApplicationInfo.CATEGORY_GAME
                val label = info.loadLabel(pm).toString().ifEmpty { pkg }
                val icon = runCatching { info.loadIcon(pm) }.getOrNull()
                GameApp(
                    packageName = pkg,
                    appName = label,
                    icon = icon,
                    isDetectedGame = isGame
                )
            }.sortedBy { it.appName.lowercase() }
        }

    suspend fun loadQuickLaunchApps(customDockPackages: List<String> = emptyList()): List<GameApp> =
        withContext(Dispatchers.IO) {
            val all = loadAllLaunchableApps()
            val byPkg = all.associateBy { it.packageName }
            if (customDockPackages.isNotEmpty()) {
                val selected = customDockPackages.mapNotNull { byPkg[it] }
                if (selected.isNotEmpty()) return@withContext selected
            }
            val prioritizedKeywords = listOf(
                "messenger", "orca", "discord", "chrome", "browser",
                "whatsapp", "telegram", "firefox", "edge", "messages"
            )
            all.filter { app ->
                val lowerPkg = app.packageName.lowercase()
                val lowerName = app.appName.lowercase()
                prioritizedKeywords.any { kw -> lowerPkg.contains(kw) || lowerName.contains(kw) }
            }.take(4).ifEmpty { all.take(4) }
        }
}
