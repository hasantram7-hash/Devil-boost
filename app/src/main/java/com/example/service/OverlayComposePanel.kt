package com.example.service

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.AudioEqPreset
import com.example.core.model.CrosshairConfig
import com.example.core.model.DeviceStats
import com.example.core.model.GameApp
import com.example.core.model.HandleSide
import com.example.core.model.PerformanceMode
import com.example.core.model.VoicePreset
import com.example.data.system.SoundboardCue
import com.example.ui.home.AppDrawableIcon
import com.example.ui.theme.BloodRed
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.DevilBlack
import com.example.ui.theme.DevilBoostTheme
import com.example.ui.theme.DevilIosSegmentedControl
import com.example.ui.theme.DevilSurface
import com.example.ui.theme.DevilSurfaceElevated
import com.example.ui.theme.SpecularHairline
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.devilSpringPress
import com.example.ui.theme.tnum
import kotlinx.coroutines.delay
import java.util.Locale

data class PostMatchSummary(
    val gameName: String,
    val durationSec: Long,
    val avgFps: Int,
    val peakTempC: Float
)

data class OverlayHudState(
    val isExpanded: Boolean = false,
    val handleIntroKey: Long = 0L,
    val activeGameName: String = "Game Session",
    val activeGamePackage: String = "",
    val sessionElapsedSeconds: Long = 0L,
    val stats: DeviceStats = DeviceStats(),
    val performanceMode: PerformanceMode = PerformanceMode.BALANCED,
    val focusModeEnabled: Boolean = false,
    val alertGuardEnabled: Boolean = false,
    val edgeGestureGuard: Boolean = false,
    val orientationLocked: Boolean = false,
    val isRecording: Boolean = false,
    val micEnabled: Boolean = true,
    val brightness: Float = 0.75f,
    val mediaVolume: Float = 0.65f,
    val handleSide: HandleSide = HandleSide.RIGHT,
    val handleVerticalBias: Float = 0.16f,
    val handleOpacity: Float = 0.85f,
    val glassOpacity: Float = 0.72f,
    val dockApps: List<GameApp> = emptyList(),
    val allLaunchableApps: List<GameApp> = emptyList(),
    val crosshairConfig: CrosshairConfig = CrosshairConfig(),
    val audioEqPreset: AudioEqPreset = AudioEqPreset.BALANCED,
    val voicePreset: VoicePreset = VoicePreset.NORMAL,
    val voicePitchMultiplier: Float = 1.0f,
    val voiceMonitoring: Boolean = false,
    val voiceRecordingClip: Boolean = false,
    val hasSavedVoiceClip: Boolean = false,
    val cooldownRemainingSec: Int = 0,
    val activeSensitivityNotes: String = "",
    val statusBanner: String? = null
)

/**
 * Smart "Blink-to-Thin" Side-Corner Edge Handle:
 * Appears slightly wider in glowing crimson-glass, pulses once with a haptic tick (~1.2s),
 * and then smoothly morphs into a slim translucent edge tab docked flush to the screen border.
 */
@Composable
fun SideEdgeHandleTab(
    state: OverlayHudState,
    onExpand: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val isLeft = state.handleSide == HandleSide.LEFT
    val tabShape = if (isLeft) {
        RoundedCornerShape(topEnd = 14.dp, bottomEnd = 14.dp)
    } else {
        RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp)
    }

    var isBlinkingIntro by remember(state.handleIntroKey) { mutableStateOf(true) }
    val pulseAlpha = remember(state.handleIntroKey) { Animatable(0.45f) }

    LaunchedEffect(state.handleIntroKey) {
        isBlinkingIntro = true
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        pulseAlpha.animateTo(1f, tween(320))
        pulseAlpha.animateTo(0.45f, tween(320))
        pulseAlpha.animateTo(0.95f, tween(280))
        delay(280L)
        isBlinkingIntro = false
    }

    val tabWidth by animateDpAsState(
        targetValue = if (isBlinkingIntro) 26.dp else 12.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "handle_morph_width"
    )
    val tabHeight by animateDpAsState(
        targetValue = if (isBlinkingIntro) 82.dp else 64.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "handle_morph_height"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isBlinkingIntro) CrimsonGlow.copy(alpha = pulseAlpha.value) else SpecularHairline,
        animationSpec = tween(300),
        label = "handle_border"
    )
    val fillColor by animateColorAsState(
        targetValue = if (isBlinkingIntro) BloodRed.copy(alpha = 0.42f * pulseAlpha.value) else DevilSurface.copy(alpha = 0.72f),
        animationSpec = tween(300),
        label = "handle_fill"
    )

    var dragAccum by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .alpha(if (isBlinkingIntro) 1f else state.handleOpacity)
            .width(tabWidth)
            .height(tabHeight)
            .clip(tabShape)
            .background(fillColor)
            .border(if (isBlinkingIntro) 1.2.dp else 0.6.dp, borderColor, tabShape)
            .pointerInput(isLeft) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        dragAccum += dragAmount
                        val thresholdMet = if (isLeft) dragAccum > 12f else dragAccum < -12f
                        if (thresholdMet) {
                            dragAccum = 0f
                            onExpand()
                        }
                    }
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onExpand
            )
            .testTag("overlay_handle_bar"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (state.isRecording || state.cooldownRemainingSec > 0) {
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(BloodRed)
                )
            }
            Box(
                modifier = Modifier
                    .width(if (isBlinkingIntro) 4.dp else 2.5.dp)
                    .height(if (isBlinkingIntro) 34.dp else 26.dp)
                    .clip(CircleShape)
                    .background(if (isBlinkingIntro) TextPrimary else Color.White.copy(alpha = 0.78f))
            )
        }
    }
}

/**
 * Floating Match Cooldown Pill shown unobtrusively when a cooldown timer is counting down in-game.
 */
@Composable
fun FloatingCooldownPill(
    remainingSeconds: Int,
    onTap: () -> Unit
) {
    DevilBoostTheme {
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(DevilSurface.copy(alpha = 0.85f))
                .border(0.6.dp, BloodRed.copy(alpha = 0.65f), CircleShape)
                .clickable(onClick = onTap)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(Icons.Default.Timer, contentDescription = "Cooldown", tint = BloodRed, modifier = Modifier.size(14.dp))
            Text(
                text = String.format(Locale.US, "%02d:%02d", remainingSeconds / 60, remainingSeconds % 60),
                style = MaterialTheme.typography.labelMedium.tnum(),
                color = TextPrimary
            )
        }
    }
}

/**
 * Brief frosted iOS post-match summary banner when exiting a tracked game session.
 */
@Composable
fun PostMatchSummaryBanner(
    summary: PostMatchSummary,
    onDismiss: () -> Unit
) {
    DevilBoostTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(DevilSurface.copy(alpha = 0.88f))
                    .border(0.6.dp, SpecularHairline, RoundedCornerShape(22.dp))
                    .clickable { onDismiss() }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = summary.gameName,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${formatTimer(summary.durationSec)}  •  ${summary.avgFps} FPS  •  Peak ${
                            String.format(Locale.US, "%.1f°C", summary.peakTempC)
                        }",
                        style = MaterialTheme.typography.bodySmall.tnum(),
                        color = TextSecondary
                    )
                }
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Dismiss",
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private enum class ActiveControlStudio {
    NONE,
    CROSSHAIR,
    VOICE,
    TIMER,
    AUDIO_NOTES
}

/**
 * Clean Apple iOS Control Center Slide-Out Panel over active games.
 * Slides inward from Left or Right edge; tapping outside collapses back to the thin edge tab.
 */
@Composable
fun OverlayExpandedPanel(
    state: OverlayHudState,
    visible: Boolean,
    onCollapse: () -> Unit,
    onSelectMode: (PerformanceMode) -> Unit,
    onToggleFocusMode: () -> Unit,
    onToggleAlertGuard: () -> Unit,
    onToggleEdgeGuard: () -> Unit,
    onScreenshot: () -> Unit,
    onToggleRecord: () -> Unit,
    onToggleMic: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onClearRam: () -> Unit,
    onLaunchDockApp: (GameApp) -> Unit,
    onAddDockApp: (GameApp) -> Unit,
    onRequestDockCandidates: () -> Unit,
    onUpdateCrosshair: (CrosshairConfig) -> Unit,
    onSelectAudioEq: (AudioEqPreset) -> Unit,
    onSelectVoicePreset: (VoicePreset) -> Unit,
    onVoicePitchChange: (Float) -> Unit,
    onToggleVoiceMonitor: () -> Unit,
    onToggleVoiceClipRecord: () -> Unit,
    onPlayVoiceClip: () -> Unit,
    onPlaySoundboard: (SoundboardCue) -> Unit,
    onStartCooldown: (Int) -> Unit,
    onStopCooldown: () -> Unit,
    onSaveNotes: (String) -> Unit
) {
    DevilBoostTheme(glassOpacity = state.glassOpacity) {
        var activeStudio by remember { mutableStateOf(ActiveControlStudio.NONE) }
        var showDockPicker by remember { mutableStateOf(false) }
        val isLeft = state.handleSide == HandleSide.LEFT

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (visible) 0.48f else 0f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onCollapse
                ),
            contentAlignment = if (isLeft) Alignment.CenterStart else Alignment.CenterEnd
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = slideInHorizontally(
                    initialOffsetX = { if (isLeft) -it else it },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                ) + fadeIn(tween(180)),
                exit = slideOutHorizontally(
                    targetOffsetX = { if (isLeft) -it else it },
                    animationSpec = tween(180)
                ) + fadeOut(tween(140))
            ) {
                var swipeAccum by remember { mutableFloatStateOf(0f) }

                Row(
                    modifier = Modifier
                        .widthIn(max = 470.dp)
                        .padding(horizontal = 12.dp, vertical = 18.dp)
                        .pointerInput(isLeft) {
                            detectHorizontalDragGestures(
                                onDragStart = { swipeAccum = 0f },
                                onHorizontalDrag = { _, dragAmount ->
                                    swipeAccum += dragAmount
                                    val collapseSwipe = if (isLeft) swipeAccum < -40f else swipeAccum > 40f
                                    if (collapseSwipe) onCollapse()
                                }
                            )
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        ),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val dockStrip: @Composable () -> Unit = {
                        SideQuickAppDock(
                            dockApps = state.dockApps,
                            glassOpacity = state.glassOpacity,
                            onLaunchApp = onLaunchDockApp,
                            onAddClick = {
                                onRequestDockCandidates()
                                showDockPicker = true
                            }
                        )
                    }

                    if (isLeft) dockStrip()

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(26.dp))
                            .background(DevilSurface.copy(alpha = (state.glassOpacity + 0.08f).coerceAtMost(0.92f)))
                            .border(0.6.dp, SpecularHairline, RoundedCornerShape(26.dp))
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp)
                            .testTag("overlay_expanded_panel"),
                        verticalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        // Header + Live Telemetry Monitor
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("DEVIL", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                                    Text(" / ", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = BloodRed)
                                    Text("BOOST", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                                }
                                Text(
                                    text = "${state.activeGameName}  •  Live Telemetry Monitor",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            IconButton(onClick = onCollapse, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Collapse", tint = TextSecondary, modifier = Modifier.size(18.dp))
                            }
                        }

                        // Tabular Live HUD (FPS, Battery Temp w/ 42C pulse warning, Timer)
                        val thermalWarn = state.stats.batteryTempCelsius >= 42f
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(DevilBlack.copy(alpha = 0.45f))
                                .border(
                                    width = if (thermalWarn) 1.dp else 0.6.dp,
                                    color = if (thermalWarn) BloodRed.copy(alpha = 0.75f) else SpecularHairline,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MinimalHudMetric("FPS", "${state.stats.estimatedFps}", TextPrimary)
                            MinimalHudMetric(
                                if (thermalWarn) "TEMP HIGH" else "TEMP",
                                String.format(Locale.US, "%.1f°C", state.stats.batteryTempCelsius),
                                if (thermalWarn) BloodRed else TextPrimary
                            )
                            MinimalHudMetric("TIMER", formatTimer(state.sessionElapsedSeconds), TextPrimary)
                        }

                        if (state.statusBanner != null) {
                            Text(
                                text = state.statusBanner,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(DevilSurfaceElevated)
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }

                        // 3-Segment iOS Mode Switcher
                        DevilIosSegmentedControl(
                            items = PerformanceMode.entries,
                            selectedItem = state.performanceMode,
                            labelFor = { it.label },
                            onSelect = onSelectMode,
                            activeIndicatorColor = if (state.performanceMode == PerformanceMode.DEVIL_MODE) {
                                BloodRed.copy(alpha = 0.85f)
                            } else {
                                Color(0xFF3A3A3C)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Capsule Brightness & Media Volume Sliders
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IosWhiteCapsuleSlider(
                                icon = Icons.Default.Brightness6,
                                label = "Brightness",
                                value = state.brightness,
                                onValueChange = onBrightnessChange,
                                modifier = Modifier.weight(1f)
                            )
                            IosWhiteCapsuleSlider(
                                icon = Icons.AutoMirrored.Filled.VolumeUp,
                                label = "Volume",
                                value = state.mediaVolume,
                                onValueChange = onVolumeChange,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Clean 2x5 iOS Control Tiles
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IosControlTile(Icons.Default.DoNotDisturbOn, "Focus Mode", state.focusModeEnabled, onToggleFocusMode, Modifier.weight(1f))
                            IosControlTile(Icons.Default.NotificationsOff, "Alert Guard", state.alertGuardEnabled, onToggleAlertGuard, Modifier.weight(1f))
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IosControlTile(Icons.Default.CameraAlt, "Screenshot", false, onScreenshot, Modifier.weight(1f))
                            RecordWithMicTile(state.isRecording, state.micEnabled, onToggleRecord, onToggleMic, Modifier.weight(1f))
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IosControlTile(
                                icon = Icons.Default.GpsFixed,
                                label = "Pro Crosshair",
                                active = state.crosshairConfig.enabled || activeStudio == ActiveControlStudio.CROSSHAIR,
                                onClick = {
                                    onUpdateCrosshair(state.crosshairConfig.copy(enabled = !state.crosshairConfig.enabled))
                                    activeStudio = if (activeStudio == ActiveControlStudio.CROSSHAIR) ActiveControlStudio.NONE else ActiveControlStudio.CROSSHAIR
                                },
                                modifier = Modifier.weight(1f)
                            )
                            IosControlTile(
                                icon = Icons.Default.GraphicEq,
                                label = "Voice & SFX",
                                active = state.voiceMonitoring || activeStudio == ActiveControlStudio.VOICE,
                                onClick = {
                                    activeStudio = if (activeStudio == ActiveControlStudio.VOICE) ActiveControlStudio.NONE else ActiveControlStudio.VOICE
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IosControlTile(
                                icon = Icons.Default.Timer,
                                label = if (state.cooldownRemainingSec > 0) "Timer ${state.cooldownRemainingSec}s" else "Cooldown",
                                active = state.cooldownRemainingSec > 0 || activeStudio == ActiveControlStudio.TIMER,
                                onClick = {
                                    activeStudio = if (activeStudio == ActiveControlStudio.TIMER) ActiveControlStudio.NONE else ActiveControlStudio.TIMER
                                },
                                modifier = Modifier.weight(1f)
                            )
                            IosControlTile(
                                icon = Icons.Default.Tune,
                                label = "EQ & Notes",
                                active = activeStudio == ActiveControlStudio.AUDIO_NOTES,
                                onClick = {
                                    activeStudio = if (activeStudio == ActiveControlStudio.AUDIO_NOTES) ActiveControlStudio.NONE else ActiveControlStudio.AUDIO_NOTES
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IosControlTile(Icons.Default.Swipe, "Edge Lock", state.edgeGestureGuard, onToggleEdgeGuard, Modifier.weight(1f))
                            IosControlTile(Icons.Default.CleaningServices, "Clean RAM", false, onClearRam, Modifier.weight(1f))
                        }

                        AnimatedVisibility(visible = activeStudio == ActiveControlStudio.CROSSHAIR) {
                            CrosshairQuickTuner(config = state.crosshairConfig, onUpdate = onUpdateCrosshair)
                        }

                        AnimatedVisibility(visible = activeStudio == ActiveControlStudio.VOICE) {
                            VoiceChangerStudioPanel(
                                selectedPreset = state.voicePreset,
                                pitchMultiplier = state.voicePitchMultiplier,
                                isMonitoring = state.voiceMonitoring,
                                isRecordingClip = state.voiceRecordingClip,
                                hasSavedClip = state.hasSavedVoiceClip,
                                onSelectPreset = onSelectVoicePreset,
                                onPitchChange = onVoicePitchChange,
                                onToggleMonitor = onToggleVoiceMonitor,
                                onToggleRecordClip = onToggleVoiceClipRecord,
                                onPlayClip = onPlayVoiceClip,
                                onPlaySoundboard = onPlaySoundboard
                            )
                        }

                        AnimatedVisibility(visible = activeStudio == ActiveControlStudio.TIMER) {
                            CooldownTimerCard(
                                remainingSeconds = state.cooldownRemainingSec,
                                onStartTimer = onStartCooldown,
                                onStopTimer = onStopCooldown
                            )
                        }

                        AnimatedVisibility(visible = activeStudio == ActiveControlStudio.AUDIO_NOTES) {
                            AudioEqAndNotesSection(
                                selectedEq = state.audioEqPreset,
                                notes = state.activeSensitivityNotes,
                                hasActiveGame = state.activeGamePackage.isNotBlank(),
                                onSelectEq = onSelectAudioEq,
                                onSaveNotes = onSaveNotes
                            )
                        }
                    }

                    if (!isLeft) dockStrip()
                }
            }

            if (showDockPicker) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.65f))
                        .clickable { showDockPicker = false },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 360.dp)
                            .fillMaxWidth()
                            .padding(20.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(DevilSurface)
                            .border(0.6.dp, SpecularHairline, RoundedCornerShape(22.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            )
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Quick Dock Apps", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            IconButton(onClick = { showDockPicker = false }) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                            }
                        }
                        LazyColumn(
                            modifier = Modifier.height(260.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(state.allLaunchableApps, key = { it.packageName }) { app ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(DevilSurfaceElevated)
                                        .clickable {
                                            onAddDockApp(app)
                                            showDockPicker = false
                                        }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AppDrawableIcon(drawable = app.icon, name = app.appName, size = 32)
                                    Text(
                                        text = app.appName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SideQuickAppDock(
    dockApps: List<GameApp>,
    glassOpacity: Float,
    onLaunchApp: (GameApp) -> Unit,
    onAddClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(56.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(DevilSurface.copy(alpha = glassOpacity))
            .border(0.6.dp, SpecularHairline, RoundedCornerShape(28.dp))
            .padding(vertical = 10.dp, horizontal = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        dockApps.take(4).forEach { app ->
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(DevilBlack.copy(alpha = 0.4f))
                    .devilSpringPress { onLaunchApp(app) },
                contentAlignment = Alignment.Center
            ) {
                AppDrawableIcon(drawable = app.icon, name = app.appName, size = 32)
            }
        }

        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(DevilSurfaceElevated)
                .border(0.6.dp, SpecularHairline, CircleShape)
                .devilSpringPress(onClick = onAddClick)
                .testTag("dock_add_app_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add dock app", tint = TextPrimary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun MinimalHudMetric(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = TextSecondary)
        Text(value, style = MaterialTheme.typography.titleMedium.tnum(), color = color)
    }
}

@Composable
private fun IosWhiteCapsuleSlider(
    icon: ImageVector,
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(DevilBlack.copy(alpha = 0.55f))
            .border(0.6.dp, SpecularHairline, CircleShape)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val fraction = (offset.x / size.width.toFloat()).coerceIn(0.05f, 1f)
                    onValueChange(fraction)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val fraction = (change.position.x / size.width.toFloat()).coerceIn(0.05f, 1f)
                    onValueChange(fraction)
                }
            }
    ) {
        val fillFraction = value.coerceIn(0.05f, 1f)
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(fillFraction)
                .background(Color.White.copy(alpha = 0.88f))
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (fillFraction > 0.25f) DevilBlack else TextPrimary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "${(fillFraction * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall.tnum(),
                color = if (fillFraction > 0.82f) DevilBlack else TextPrimary
            )
        }
    }
}

@Composable
private fun IosControlTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) TextPrimary else DevilBlack.copy(alpha = 0.45f))
            .border(0.6.dp, SpecularHairline, RoundedCornerShape(16.dp))
            .devilSpringPress(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) DevilBlack else TextPrimary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) DevilBlack else TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RecordWithMicTile(
    isRecording: Boolean,
    micEnabled: Boolean,
    onToggleRecord: () -> Unit,
    onToggleMic: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (isRecording) BloodRed else DevilBlack.copy(alpha = 0.45f))
            .border(0.6.dp, SpecularHairline, RoundedCornerShape(16.dp))
            .padding(start = 12.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .devilSpringPress(onClick = onToggleRecord),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.FiberManualRecord,
                contentDescription = if (isRecording) "Stop Recording" else "Screen Record",
                tint = TextPrimary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = if (isRecording) "Stop" else "Record",
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                maxLines = 1
            )
        }

        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(if (micEnabled) Color.White.copy(alpha = 0.16f) else Color.Transparent)
                .devilSpringPress(onClick = onToggleMic),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (micEnabled) Icons.Default.Mic else Icons.Default.MicOff,
                contentDescription = "Toggle Mic",
                tint = if (micEnabled) TextPrimary else TextMuted,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

private fun formatTimer(totalSec: Long): String {
    val mins = totalSec / 60
    val secs = totalSec % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
