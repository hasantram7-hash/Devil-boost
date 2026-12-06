package com.example.service

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.util.DisplayMetrics
import android.view.WindowManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Handles MediaProjection-backed screenshots (saved to Pictures/DevilBoost) and
 * H.264 MP4 screen recordings with optional microphone audio (saved to Movies/DevilBoost).
 */
class ScreenCaptureEngine(private val context: Context) {

    private var mediaRecorder: MediaRecorder? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var activeProjection: MediaProjection? = null
    private var pendingVideoUri: Uri? = null
    private var pendingPfd: ParcelFileDescriptor? = null
    var isRecording: Boolean = false
        private set

    private fun displaySpec(): Triple<Int, Int, Int> {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        wm.defaultDisplay?.getRealMetrics(metrics)
        // Ensure even dimensions for H264 encoder compatibility
        val width = (metrics.widthPixels.coerceAtLeast(720) / 2) * 2
        val height = (metrics.heightPixels.coerceAtLeast(1280) / 2) * 2
        val dpi = metrics.densityDpi.coerceAtLeast(160)
        return Triple(width, height, dpi)
    }

    fun captureScreenshot(
        projection: MediaProjection,
        onComplete: (Boolean, String) -> Unit
    ) {
        val (width, height, dpi) = displaySpec()
        val imageReader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        val handler = Handler(Looper.getMainLooper())
        var captured = false

        val vDisplay = projection.createVirtualDisplay(
            "DevilBoostShot",
            width,
            height,
            dpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            imageReader.surface,
            null,
            handler
        )

        imageReader.setOnImageAvailableListener({ reader ->
            if (captured) return@setOnImageAvailableListener
            val image = runCatching { reader.acquireLatestImage() }.getOrNull() ?: return@setOnImageAvailableListener
            captured = true
            try {
                val plane = image.planes[0]
                val buffer = plane.buffer
                val pixelStride = plane.pixelStride
                val rowStride = plane.rowStride
                val rowPadding = rowStride - pixelStride * width
                val rawBitmap = Bitmap.createBitmap(
                    width + rowPadding / pixelStride,
                    height,
                    Bitmap.Config.ARGB_8888
                )
                rawBitmap.copyPixelsFromBuffer(buffer)
                val finalBitmap = Bitmap.createBitmap(rawBitmap, 0, 0, width, height)
                rawBitmap.recycle()

                val saved = saveScreenshotToMediaStore(finalBitmap)
                finalBitmap.recycle()
                onComplete(saved, if (saved) "Screenshot saved to Pictures/DevilBoost" else "Save failed")
            } catch (e: Exception) {
                onComplete(false, e.message ?: "Screenshot error")
            } finally {
                image.close()
                vDisplay?.release()
                reader.close()
                projection.stop()
            }
        }, handler)
    }

    private fun saveScreenshotToMediaStore(bitmap: Bitmap): Boolean {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val name = "DevilBoost_$timestamp.png"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/DevilBoost")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        return runCatching {
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            true
        }.getOrDefault(false)
    }

    fun startRecording(
        projection: MediaProjection,
        withMic: Boolean,
        onError: (String) -> Unit
    ): Boolean {
        if (isRecording) return true
        return runCatching {
            val (rawW, rawH, dpi) = displaySpec()
            // Cap video capture at 1080p-class width/height for thermal efficiency while gaming
            val scale = if (maxOf(rawW, rawH) > 1920) 1920f / maxOf(rawW, rawH) else 1f
            val width = (((rawW * scale).toInt() / 2) * 2).coerceAtLeast(480)
            val height = (((rawH * scale).toInt() / 2) * 2).coerceAtLeast(480)

            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val fileName = "DevilBoost_Rec_$timestamp.mp4"

            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/DevilBoost")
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

            val resolver = context.contentResolver
            val videoUri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Unable to create MediaStore video entry")
            val pfd = resolver.openFileDescriptor(videoUri, "rw")
                ?: error("Unable to open video output descriptor")

            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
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
                    setAudioEncodingBitRate(128_000)
                    setAudioSamplingRate(44_100)
                }
                setVideoEncodingBitRate(8_000_000)
                setVideoFrameRate(30)
                prepare()
            }

            val vDisplay = projection.createVirtualDisplay(
                "DevilBoostRecorder",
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
            activeProjection = projection
            pendingVideoUri = videoUri
            pendingPfd = pfd
            isRecording = true
            true
        }.getOrElse { err ->
            cleanupRecorderResources()
            onError(err.message ?: "Unable to start screen recorder")
            false
        }
    }

    suspend fun stopRecording(): Uri? = withContext(Dispatchers.IO) {
        stopRecordingSync()
    }

    fun stopRecordingSync(): Uri? {
        if (!isRecording) return null
        isRecording = false
        val savedUri = pendingVideoUri
        runCatching { mediaRecorder?.stop() }
        cleanupRecorderResources()

        if (savedUri != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.IS_PENDING, 0)
                }
                context.contentResolver.update(savedUri, values, null, null)
            }
        }
        return savedUri
    }

    private fun cleanupRecorderResources() {
        runCatching { mediaRecorder?.reset() }
        runCatching { mediaRecorder?.release() }
        mediaRecorder = null
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
        runCatching { activeProjection?.stop() }
        activeProjection = null
        runCatching { pendingPfd?.close() }
        pendingPfd = null
        pendingVideoUri = null
    }
}
