package com.example.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.CrosshairStyle
import com.example.core.model.HandleSide
import com.example.core.model.OverlaySettings
import com.example.data.repository.DevilBoostRepository
import com.example.data.system.SoundAndHapticFeedback
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: DevilBoostRepository,
    private val feedback: SoundAndHapticFeedback
) : ViewModel() {

    val settings: StateFlow<OverlaySettings> = repository.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        OverlaySettings()
    )

    fun setHandleSide(side: HandleSide) {
        feedback.triggerPulse(settings.value.hapticsEnabled)
        viewModelScope.launch { repository.setHandleSide(side) }
    }

    fun setHandleVerticalBias(bias: Float) {
        viewModelScope.launch { repository.setHandleVerticalBias(bias) }
    }

    fun setHandleOpacity(opacity: Float) {
        viewModelScope.launch { repository.setHandleOpacity(opacity) }
    }

    fun setGlassOpacity(opacity: Float) {
        viewModelScope.launch { repository.setGlassOpacity(opacity) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        feedback.triggerPulse(settings.value.hapticsEnabled)
        viewModelScope.launch { repository.setSoundEnabled(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        feedback.triggerPulse(enabled)
        viewModelScope.launch { repository.setHapticsEnabled(enabled) }
    }

    fun setDndOnBoost(enabled: Boolean) {
        feedback.triggerPulse(settings.value.hapticsEnabled)
        viewModelScope.launch { repository.setDndOnBoost(enabled) }
    }

    fun setLanguageCode(code: String) {
        feedback.triggerPulse(settings.value.hapticsEnabled)
        viewModelScope.launch { repository.setLanguageCode(code) }
    }

    fun importCustomCrosshairPng(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val destFile = File(context.filesDir, "custom_crosshair.png")
            val copied = runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    destFile.outputStream().use { output -> input.copyTo(output) }
                }
                destFile.exists() && destFile.length() > 0L
            }.getOrDefault(false)
            if (copied) {
                val current = settings.value.crosshairConfig
                repository.updateCrosshairConfig(
                    current.copy(
                        enabled = true,
                        style = CrosshairStyle.CUSTOM_PNG,
                        customPngPath = destFile.absolutePath
                    )
                )
            }
        }
    }
}
