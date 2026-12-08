package com.example.ui.gallery

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.ClipMediaItem
import com.example.core.model.OverlaySettings
import com.example.data.repository.DevilBoostRepository
import com.example.data.system.SoundAndHapticFeedback
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ClipFilter(val label: String) {
    ALL("All"),
    VIDEOS("Videos"),
    PHOTOS("Photos")
}

data class RecorderGalleryUiState(
    val clips: List<ClipMediaItem> = emptyList(),
    val filter: ClipFilter = ClipFilter.ALL,
    val isLoading: Boolean = true,
    val statusMessage: String? = null
)

@HiltViewModel
class RecorderGalleryViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: DevilBoostRepository,
    private val feedback: SoundAndHapticFeedback
) : ViewModel() {

    private val settings: StateFlow<OverlaySettings> = repository.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        OverlaySettings()
    )

    private val _uiState = MutableStateFlow(RecorderGalleryUiState())
    val uiState: StateFlow<RecorderGalleryUiState> = _uiState.asStateFlow()

    init {
        refresh()
        viewModelScope.launch {
            var lastUriString: String? = null
            com.example.service.ScreenRecordService.recordingState.collect { rec ->
                val uriStr = rec.lastSavedUri?.toString()
                if (!rec.isRecording && uriStr != null && uriStr != lastUriString) {
                    lastUriString = uriStr
                    refresh()
                }
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val items = repository.loadClips()
            _uiState.update { it.copy(clips = items, isLoading = false) }
        }
    }

    fun setFilter(filter: ClipFilter) {
        _uiState.update { it.copy(filter = filter) }
    }

    fun shareClip(item: ClipMediaItem) {
        feedback.triggerPulse(settings.value.hapticsEnabled)
        val intent = repository.shareClipIntent(item)
        runCatching { context.startActivity(intent) }
    }

    fun deleteClip(item: ClipMediaItem) {
        feedback.triggerPulse(settings.value.hapticsEnabled)
        viewModelScope.launch {
            val deleted = repository.deleteClip(item)
            val updated = repository.loadClips()
            _uiState.update {
                it.copy(
                    clips = updated,
                    statusMessage = if (deleted) "Deleted ${item.displayName}" else "Unable to delete item"
                )
            }
        }
    }
}
