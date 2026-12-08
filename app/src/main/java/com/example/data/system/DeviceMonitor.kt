package com.example.data.system

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.GLES20
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.util.DisplayMetrics
import android.view.Choreographer
import android.view.Display
import android.view.WindowManager
import com.example.core.model.DeviceDiagnostics
import com.example.core.model.DeviceStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.math.roundToInt

/**
 * Provides real-time device telemetry (RAM, battery temperature/level/health,
 * storage, display refresh rate, Choreographer FPS estimation, and CPU/GPU hardware info).
 */
class DeviceMonitor(private val context: Context) {

    private val activityManager =
        context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    private val displayManager =
        context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
    private val windowManager =
        context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    fun snapshotStats(estimatedFps: Int? = null): DeviceStats {
        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)
        val totalRamMb = memInfo.totalMem / (1024L * 1024L)
        val availRamMb = memInfo.availMem / (1024L * 1024L)
        val usedRamMb = (totalRamMb - availRamMb).coerceAtLeast(0L)
        val ramPct = if (totalRamMb > 0) ((usedRamMb * 100f) / totalRamMb).roundToInt() else 0

        val batteryIntent = context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val tempC = tempTenths / 10f
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) ((level * 100f) / scale).roundToInt() else 0
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val statFs = StatFs(Environment.getDataDirectory().path)
        val totalBytes = statFs.totalBytes
        val availBytes = statFs.availableBytes
        val totalGb = totalBytes / (1024f * 1024f * 1024f)
        val freeGb = availBytes / (1024f * 1024f * 1024f)
        val storagePct = if (totalBytes > 0L) {
            (((totalBytes - availBytes) * 100f) / totalBytes).roundToInt()
        } else {
            0
        }

        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val rawCurrentMicroA = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        val drainMa = if (rawCurrentMicroA != Int.MIN_VALUE && rawCurrentMicroA != 0) {
            kotlin.math.abs(rawCurrentMicroA / 1000)
        } else {
            0
        }

        val display = displayManager.getDisplay(Display.DEFAULT_DISPLAY)
        val refreshHz = (display?.refreshRate ?: 60f).roundToInt().coerceAtLeast(60)

        return DeviceStats(
            totalRamMb = totalRamMb,
            availableRamMb = availRamMb,
            usedRamMb = usedRamMb,
            ramUsagePercent = ramPct.coerceIn(0, 100),
            batteryTempCelsius = tempC,
            batteryLevelPercent = batteryPct.coerceIn(0, 100),
            batteryDrainMa = drainMa,
            isCharging = isCharging,
            totalStorageGb = totalGb,
            freeStorageGb = freeGb,
            usedStoragePercent = storagePct.coerceIn(0, 100),
            refreshRateHz = refreshHz,
            estimatedFps = (estimatedFps ?: refreshHz).coerceIn(1, refreshHz)
        )
    }

    /**
     * Measures real TCP socket handshake round-trip latency in milliseconds, or null if offline.
     */
    suspend fun measureSocketPingMs(): Int? = withContext(Dispatchers.IO) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = cm?.activeNetwork ?: return@withContext null
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return@withContext null
        if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
            return@withContext null
        }

        val endpoints = listOf(
            "1.1.1.1" to 443,
            "8.8.8.8" to 53
        )
        for ((host, port) in endpoints) {
            val measured = runCatching {
                Socket().use { socket ->
                    val startNs = System.nanoTime()
                    socket.connect(InetSocketAddress(host, port), 1200)
                    val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).toInt()
                    elapsedMs.coerceAtLeast(1)
                }
            }.getOrNull()
            if (measured != null) return@withContext measured
        }
        null
    }

    /**
     * Observes frame intervals on the main Choreographer to estimate real UI/render frame rate.
     */
    fun observeFrameRate(): Flow<Int> = callbackFlow {
        var lastFrameNanos = 0L
        var frameCount = 0
        var windowStartNanos = System.nanoTime()
        val display = displayManager.getDisplay(Display.DEFAULT_DISPLAY)
        val maxHz = (display?.refreshRate ?: 60f).roundToInt().coerceAtLeast(60)

        val callback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (lastFrameNanos != 0L) {
                    frameCount++
                    val elapsedNs = frameTimeNanos - windowStartNanos
                    if (elapsedNs >= 1_000_000_000L) {
                        val fps = ((frameCount * 1_000_000_000.0) / elapsedNs)
                            .roundToInt()
                            .coerceIn(1, maxHz)
                        trySend(fps)
                        frameCount = 0
                        windowStartNanos = frameTimeNanos
                    }
                }
                lastFrameNanos = frameTimeNanos
                Choreographer.getInstance().postFrameCallback(this)
            }
        }
        Choreographer.getInstance().postFrameCallback(callback)
        awaitClose { Choreographer.getInstance().removeFrameCallback(callback) }
    }

    suspend fun collectDiagnostics(): DeviceDiagnostics = withContext(Dispatchers.IO) {
        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)

        val batteryIntent = context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        val healthCode = batteryIntent?.getIntExtra(
            BatteryManager.EXTRA_HEALTH,
            BatteryManager.BATTERY_HEALTH_UNKNOWN
        ) ?: BatteryManager.BATTERY_HEALTH_UNKNOWN
        val healthLabel = when (healthCode) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Degraded / Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Nominal"
        }
        val voltageMv = batteryIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val tech = batteryIntent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY) ?: "Li-ion"
        val tempC = (batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f

        val cores = Runtime.getRuntime().availableProcessors()
        val maxFreqs = (0 until cores).mapNotNull { idx ->
            runCatching {
                val file = File("/sys/devices/system/cpu/cpu$idx/cpufreq/cpuinfo_max_freq")
                if (file.exists()) file.readText().trim().toInt() / 1000 else null
            }.getOrNull()
        }

        val (gpuRenderer, gpuVendor) = queryGlInfo()
        val socInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            "${Build.SOC_MANUFACTURER} ${Build.SOC_MODEL}".trim().ifEmpty { Build.HARDWARE }
        } else {
            Build.HARDWARE
        }

        val display = displayManager.getDisplay(Display.DEFAULT_DISPLAY)
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        display?.getRealMetrics(metrics)
        val resolution = "${metrics.widthPixels} x ${metrics.heightPixels}"
        val refreshRate = display?.refreshRate ?: 60f

        val kernel = runCatching {
            File("/proc/version").readText().substringBefore(" (").trim()
        }.getOrElse { System.getProperty("os.version") ?: "Linux" }

        DeviceDiagnostics(
            manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
            model = Build.MODEL,
            hardwareBoard = Build.BOARD,
            socInfo = socInfo,
            cpuAbis = Build.SUPPORTED_ABIS.joinToString(", "),
            cpuCores = cores,
            cpuMaxFreqMhz = maxFreqs,
            gpuRenderer = gpuRenderer,
            gpuVendor = gpuVendor,
            androidVersion = Build.VERSION.RELEASE ?: "Unknown",
            sdkInt = Build.VERSION.SDK_INT,
            securityPatch = Build.VERSION.SECURITY_PATCH,
            kernelVersion = kernel,
            totalRamMb = memInfo.totalMem / (1024L * 1024L),
            availableRamMb = memInfo.availMem / (1024L * 1024L),
            batteryHealth = healthLabel,
            batteryVoltageMv = voltageMv,
            batteryTech = tech,
            batteryTempC = tempC,
            displayResolution = resolution,
            refreshRateHz = refreshRate
        )
    }

    private fun queryGlInfo(): Pair<String, String> {
        return runCatching {
            val display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            val version = IntArray(2)
            EGL14.eglInitialize(display, version, 0, version, 1)
            val configAttribs = intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                EGL14.EGL_NONE
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfigs = IntArray(1)
            EGL14.eglChooseConfig(display, configAttribs, 0, configs, 0, 1, numConfigs, 0)
            val contextAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
            val eglContext = EGL14.eglCreateContext(
                display,
                configs[0],
                EGL14.EGL_NO_CONTEXT,
                contextAttribs,
                0
            )
            val surfaceAttribs = intArrayOf(
                EGL14.EGL_WIDTH, 1,
                EGL14.EGL_HEIGHT, 1,
                EGL14.EGL_NONE
            )
            val eglSurface = EGL14.eglCreatePbufferSurface(display, configs[0], surfaceAttribs, 0)
            EGL14.eglMakeCurrent(display, eglSurface, eglSurface, eglContext)
            val renderer = GLES20.glGetString(GLES20.GL_RENDERER) ?: "OpenGL ES GPU"
            val vendor = GLES20.glGetString(GLES20.GL_VENDOR) ?: "Unknown"
            EGL14.eglMakeCurrent(
                display,
                EGL14.EGL_NO_SURFACE,
                EGL14.EGL_NO_SURFACE,
                EGL14.EGL_NO_CONTEXT
            )
            EGL14.eglDestroySurface(display, eglSurface)
            EGL14.eglDestroyContext(display, eglContext)
            EGL14.eglTerminate(display)
            renderer to vendor
        }.getOrElse { "OpenGL ES GPU" to Build.HARDWARE }
    }
}
