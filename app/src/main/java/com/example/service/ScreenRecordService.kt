package com.example.service

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.util.DisplayMetrics
import android.view.Display
import android.view.WindowManager
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.DevilBoostApp
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

data class ScreenRecordingState(
    val isRecording: Boolean = false,
    val lastSavedUri: Uri? = null,
    val statusEventId: Long = 0L,
    val statusMessage: String? = null
)

/**
 * Dedicated Foreground Service for real MediaProjection + MediaRecorder screen recording,
 * writing H.264/AAC MP4 directly to Gallery via MediaStore (Movies/DevilBoost).
 */
class ScreenRecordService : Service() {

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var mediaRecorder: MediaRecorder? = null
    private var outputUri: Uri? = null
    private var outputPfd: ParcelFileDescriptor? = null
    private var projectionCallback: MediaProjection.Callback? = null
    private var recordingStartedAtMs: Long = 0L

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Int.MIN_VALUE)
                @Suppress("DEPRECATION")
                val data = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_PROJECTION_DATA, Intent::class.java)
                } else {
                    intent.getParcelableExtra(EXTRA_PROJECTION_DATA)
                }
                val withMic = intent.getBooleanExtra(EXTRA_WITH_MIC, false)
                if (resultCode != Int.MIN_VALUE && data != null) {
                    startScreenRecording(resultCode, data, withMic)
                } else {
                    stopSelf()
                }
            }
            ACTION_STOP -> {
                stopScreenRecording(userInitiated = true)
            }
        }
        return START_NOT_STICKY
    }

    private fun startScreenRecording(resultCode: Int, data: Intent, requestedMic: Boolean) {
        if (_recordingState.value.isRecording) return

        val micGranted = requestedMic && ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        promoteToForeground(micGranted)

        val projectionManager =
            getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val projection = runCatching {
            projectionManager.getMediaProjection(resultCode, data)
        }.getOrNull()

        if (projection == null) {
            publishStatus("Unable to obtain screen capture session")
            stopForegroundAndSelf()
            return
        }

        val callback = object : MediaProjection.Callback() {
            override fun onStop() {
                if (_recordingState.value.isRecording) {
                    stopScreenRecording(userInitiated = false)
                }
            }
        }
        projectionCallback = callback
        projection.registerCallback(callback, Handler(Looper.getMainLooper()))
        mediaProjection = projection

        val (width, height, dpi, targetFps) = computeRecordingSpec()

        val started = attemptStartRecorder(
            projection = projection,
            width = width,
            height = height,
            dpi = dpi,
            fps = targetFps,
            withMic = micGranted
        ) || (targetFps > 30 && attemptStartRecorder(
            projection = projection,
            width = width,
            height = height,
            dpi = dpi,
            fps = 30,
            withMic = micGranted
        ))

        if (!started) {
            cleanupResources(deletePendingUri = true)
            publishStatus("Unable to start screen recorder")
            stopForegroundAndSelf()
            return
        }

        recordingStartedAtMs = System.currentTimeMillis()
        _recordingState.value = _recordingState.value.copy(
            isRecording = true,
            statusEventId = System.currentTimeMillis(),
            statusMessage = if (micGranted) "Recording screen + mic..." else "Recording screen..."
        )
    }

    private fun attemptStartRecorder(
        projection: MediaProjection,
        width: Int,
        height: Int,
        dpi: Int,
        fps: Int,
        withMic: Boolean
    ): Boolean {
        return runCatching {
            val fileName = "DevilBoost_${System.currentTimeMillis()}.mp4"
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Video.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_MOVIES}/DevilBoost"
                    )
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                } else {
                    val dir = File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
                        "DevilBoost"
                    )
                    if (!dir.exists()) dir.mkdirs()
                    @Suppress("DEPRECATION")
                    put(MediaStore.Video.Media.DATA, File(dir, fileName).absolutePath)
                }
            }

            val resolver = contentResolver
            val videoUri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Failed to create MediaStore video row")
            val pfd = resolver.openFileDescriptor(videoUri, "w")
                ?: error("Failed to open MediaStore video file descriptor")

            outputUri = videoUri
            outputPfd = pfd

            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(this)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            recorder.apply {
                if (withMic) {
                    setAudioSource(MediaRecorder.AudioSource.MIC)
                }
                setVideoSource(MediaRecorder.VideoSource.SURFACE)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setOutputFile(pfd.fileDescriptor)
                setVideoSize(width, height)
                setVideoEncoder(MediaRecorder.VideoEncoder.H264)
                if (withMic) {
                    setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                    setAudioSamplingRate(44_100)
                    setAudioEncodingBitRate(128_000)
                }
                setVideoEncodingBitRate(8_000_000)
                setVideoFrameRate(fps)
                prepare()
            }

            val vDisplay = projection.createVirtualDisplay(
                "DevilBoostScreenRecord",
                width,
                height,
                dpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                recorder.surface,
                null,
                null
            )

            recorder.start()
            mediaRecorder = recorder
            virtualDisplay = vDisplay
            true
        }.getOrElse {
            cleanupResources(deletePendingUri = true)
            false
        }
    }

    private fun stopScreenRecording(userInitiated: Boolean) {
        val wasRecording = _recordingState.value.isRecording
        val savedUri = outputUri
        val stopOk = runCatching {
            mediaRecorder?.stop()
            true
        }.getOrDefault(false)

        cleanupResources(deletePendingUri = !stopOk)

        if (stopOk && savedUri != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.IS_PENDING, 0)
                }
                contentResolver.update(savedUri, values, null, null)
            }
        }

        if (wasRecording && stopOk && savedUri != null) {
            val msg = "Saved to Gallery (Movies/DevilBoost)"
            _recordingState.value = ScreenRecordingState(
                isRecording = false,
                lastSavedUri = savedUri,
                statusEventId = System.currentTimeMillis(),
                statusMessage = msg
            )
            if (userInitiated) {
                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(applicationContext, msg, Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            _recordingState.value = _recordingState.value.copy(
                isRecording = false,
                statusEventId = System.currentTimeMillis(),
                statusMessage = if (wasRecording) "Recording too short to save" else null
            )
        }

        stopForegroundAndSelf()
    }

    private fun cleanupResources(deletePendingUri: Boolean) {
        runCatching { mediaRecorder?.reset() }
        runCatching { mediaRecorder?.release() }
        mediaRecorder = null

        runCatching { virtualDisplay?.release() }
        virtualDisplay = null

        projectionCallback?.let { cb ->
            runCatching { mediaProjection?.unregisterCallback(cb) }
        }
        projectionCallback = null
        runCatching { mediaProjection?.stop() }
        mediaProjection = null

        runCatching { outputPfd?.close() }
        outputPfd = null

        if (deletePendingUri) {
            outputUri?.let { uri ->
                runCatching { contentResolver.delete(uri, null, null) }
            }
        }
        outputUri = null
    }

    private fun computeRecordingSpec(): RecordingSpec {
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val dm = getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        wm.defaultDisplay?.getRealMetrics(metrics)

        val rawW = metrics.widthPixels.coerceAtLeast(720)
        val rawH = metrics.heightPixels.coerceAtLeast(1280)
        // Scale cleanly to 1080p max short-edge / 1920p max long-edge preserving device aspect ratio
        val longEdge = maxOf(rawW, rawH)
        val shortEdge = minOf(rawW, rawH)
        val scale = minOf(
            if (longEdge > 1920) 1920f / longEdge else 1f,
            if (shortEdge > 1080) 1080f / shortEdge else 1f
        )
        // Round down to nearest multiple of 2 (even pixel dimensions required by H.264)
        val width = (((rawW * scale).toInt() / 2) * 2).coerceAtLeast(480)
        val height = (((rawH * scale).toInt() / 2) * 2).coerceAtLeast(480)
        val dpi = metrics.densityDpi.coerceAtLeast(160)

        val refreshHz = dm.getDisplay(Display.DEFAULT_DISPLAY)?.refreshRate ?: 60f
        val fps = if (refreshHz >= 58f) 60 else 30

        return RecordingSpec(width = width, height = height, dpi = dpi, fps = fps)
    }

    private fun promoteToForeground(withMic: Boolean) {
        val openIntent = PendingIntent.getActivity(
            this,
            10,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            11,
            Intent(this, ScreenRecordService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification: Notification = NotificationCompat.Builder(this, DevilBoostApp.CHANNEL_CAPTURE)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("DevilBoost Screen Recorder")
            .setContentText(if (withMic) "Recording gameplay + mic" else "Recording gameplay")
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, "Stop", stopIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val fgsType = if (withMic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION or
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            } else {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            }
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun publishStatus(msg: String) {
        _recordingState.value = _recordingState.value.copy(
            isRecording = false,
            statusEventId = System.currentTimeMillis(),
            statusMessage = msg
        )
    }

    private fun stopForegroundAndSelf() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (_recordingState.value.isRecording) {
            stopScreenRecording(userInitiated = false)
        } else {
            cleanupResources(deletePendingUri = true)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private data class RecordingSpec(
        val width: Int,
        val height: Int,
        val dpi: Int,
        val fps: Int
    )

    companion object {
        private const val NOTIFICATION_ID = 4409
        const val ACTION_START = "com.example.action.SCREEN_RECORD_START"
        const val ACTION_STOP = "com.example.action.SCREEN_RECORD_STOP"
        const val EXTRA_RESULT_CODE = "extra_record_result_code"
        const val EXTRA_PROJECTION_DATA = "extra_record_projection_data"
        const val EXTRA_WITH_MIC = "extra_record_with_mic"

        private val _recordingState = MutableStateFlow(ScreenRecordingState())
        val recordingState: StateFlow<ScreenRecordingState> = _recordingState.asStateFlow()

        fun stop(context: Context) {
            val intent = Intent(context, ScreenRecordService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
