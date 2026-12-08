package com.example.service

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat

/**
 * Transparent permission launcher Activity used by the floating overlay panel to request
 * optional RECORD_AUDIO permission and MediaProjection screen-capture consent, then start
 * ScreenRecordService via ContextCompat.startForegroundService().
 */
class ScreenCaptureActivity : ComponentActivity() {

    private var requestedWithMic: Boolean = false
    private var effectiveWithMic: Boolean = false

    private val projectionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val serviceIntent = Intent(this, ScreenRecordService::class.java).apply {
                action = ScreenRecordService.ACTION_START
                putExtra(ScreenRecordService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(ScreenRecordService.EXTRA_PROJECTION_DATA, result.data)
                putExtra(ScreenRecordService.EXTRA_WITH_MIC, effectiveWithMic)
            }
            ContextCompat.startForegroundService(this, serviceIntent)
        }
        finish()
    }

    private val micPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        effectiveWithMic = granted
        launchMediaProjectionPrompt()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedWithMic = intent.getBooleanExtra(EXTRA_WITH_MIC, false)

        if (requestedWithMic) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                effectiveWithMic = true
                launchMediaProjectionPrompt()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        } else {
            effectiveWithMic = false
            launchMediaProjectionPrompt()
        }
    }

    private fun launchMediaProjectionPrompt() {
        val projectionManager =
            getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projectionLauncher.launch(projectionManager.createScreenCaptureIntent())
    }

    companion object {
        const val EXTRA_WITH_MIC = "extra_capture_with_mic"

        fun launch(context: Context, withMic: Boolean) {
            val intent = Intent(context, ScreenCaptureActivity::class.java).apply {
                putExtra(EXTRA_WITH_MIC, withMic)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            }
            context.startActivity(intent)
        }
    }
}
