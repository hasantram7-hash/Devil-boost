package com.example.service

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

/**
 * Transparent trampoline Activity used to obtain user MediaProjection consent
 * when Screenshot or Screen Recording is triggered from the floating overlay panel.
 */
class MediaProjectionActivity : ComponentActivity() {

    private var requestedAction: String = ACTION_SCREENSHOT
    private var withMic: Boolean = false

    private val projectionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val serviceIntent = Intent(this, OverlayPanelService::class.java).apply {
                action = OverlayPanelService.ACTION_PROJECTION_GRANTED
                putExtra(OverlayPanelService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(OverlayPanelService.EXTRA_PROJECTION_DATA, result.data)
                putExtra(OverlayPanelService.EXTRA_CAPTURE_ACTION, requestedAction)
                putExtra(OverlayPanelService.EXTRA_WITH_MIC, withMic)
            }
            startForegroundService(serviceIntent)
        }
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedAction = intent.getStringExtra(EXTRA_ACTION) ?: ACTION_SCREENSHOT
        withMic = intent.getBooleanExtra(EXTRA_WITH_MIC, false)

        val projectionManager =
            getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projectionLauncher.launch(projectionManager.createScreenCaptureIntent())
    }

    companion object {
        const val EXTRA_ACTION = "extra_projection_action"
        const val EXTRA_WITH_MIC = "extra_projection_with_mic"
        const val ACTION_SCREENSHOT = "screenshot"
        const val ACTION_RECORD = "record"

        fun launch(context: Context, captureAction: String, withMic: Boolean = false) {
            val intent = Intent(context, MediaProjectionActivity::class.java).apply {
                putExtra(EXTRA_ACTION, captureAction)
                putExtra(EXTRA_WITH_MIC, withMic)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            }
            context.startActivity(intent)
        }
    }
}
