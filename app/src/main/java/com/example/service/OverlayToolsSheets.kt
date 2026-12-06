package com.example.service

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.model.AudioEqPreset
import com.example.core.model.CrosshairConfig
import com.example.core.model.CrosshairStyle
import com.example.core.model.VoicePreset
import com.example.data.system.SoundboardCue
import com.example.ui.theme.BloodRed
import com.example.ui.theme.DevilBlack
import com.example.ui.theme.DevilIosSegmentedControl
import com.example.ui.theme.DevilSurfaceElevated
import com.example.ui.theme.SpecularHairline
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.devilSpringPress
import com.example.ui.theme.tnum
import java.util.Locale

@Composable
fun CrosshairQuickTuner(
    config: CrosshairConfig,
    onUpdate: (CrosshairConfig) -> Unit
) {
    val swatches = listOf(
        0xFFE5101DL,
        0xFF30D158L,
        0xFF0A84FFL,
        0xFFFFFFFFL,
        0xFFFFD60AL
    )
    val availableStyles = remember(config.customPngPath) {
        if (config.customPngPath.isNotBlank()) CrosshairStyle.entries
        else CrosshairStyle.entries.filter { it != CrosshairStyle.CUSTOM_PNG }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(DevilBlack.copy(alpha = 0.50f))
            .border(0.6.dp, SpecularHairline, RoundedCornerShape(18.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Pro Aim Crosshair Studio", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
            if (config.customPngPath.isBlank()) {
                Text("Import PNG in Settings", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            availableStyles.forEach { style ->
                val selected = config.style == style
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) TextPrimary else DevilSurfaceElevated)
                        .clickable { onUpdate(config.copy(enabled = true, style = style)) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = style.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) DevilBlack else TextPrimary
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                swatches.forEach { argb ->
                    val selected = config.colorArgb == argb
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color(argb.toInt()))
                            .border(if (selected) 2.dp else 0.5.dp, Color.White, CircleShape)
                            .clickable { onUpdate(config.copy(colorArgb = argb)) }
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                DpadMiniBtn(Icons.AutoMirrored.Filled.KeyboardArrowLeft) { onUpdate(config.copy(offsetX = config.offsetX - 1)) }
                DpadMiniBtn(Icons.Default.KeyboardArrowUp) { onUpdate(config.copy(offsetY = config.offsetY - 1)) }
                DpadMiniBtn(Icons.Default.KeyboardArrowDown) { onUpdate(config.copy(offsetY = config.offsetY + 1)) }
                DpadMiniBtn(Icons.AutoMirrored.Filled.KeyboardArrowRight) { onUpdate(config.copy(offsetX = config.offsetX + 1)) }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Size", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Slider(
                value = config.sizeDp,
                onValueChange = { onUpdate(config.copy(sizeDp = it)) },
                valueRange = 12f..52f,
                colors = SliderDefaults.colors(
                    thumbColor = TextPrimary,
                    activeTrackColor = BloodRed,
                    inactiveTrackColor = DevilSurfaceElevated
                ),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceChangerStudioPanel(
    selectedPreset: VoicePreset,
    pitchMultiplier: Float,
    isMonitoring: Boolean,
    isRecordingClip: Boolean,
    hasSavedClip: Boolean,
    onSelectPreset: (VoicePreset) -> Unit,
    onPitchChange: (Float) -> Unit,
    onToggleMonitor: () -> Unit,
    onToggleRecordClip: () -> Unit,
    onPlayClip: () -> Unit,
    onPlaySoundboard: (SoundboardCue) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(DevilBlack.copy(alpha = 0.50f))
            .border(0.6.dp, SpecularHairline, RoundedCornerShape(18.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.GraphicEq, contentDescription = null, tint = BloodRed, modifier = Modifier.size(16.dp))
                Text("Voice Modulator & Soundboard", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
            }
        }

        Text(
            text = "Local device audio preview & clips only (does not inject into game voice chats).",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            VoicePreset.entries.forEach { preset ->
                val active = selectedPreset == preset
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (active) BloodRed else DevilSurfaceElevated)
                        .border(0.6.dp, SpecularHairline, CircleShape)
                        .clickable { onSelectPreset(preset) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = preset.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = String.format(Locale.US, "Pitch %.2fx", pitchMultiplier),
                style = MaterialTheme.typography.labelSmall.tnum(),
                color = TextSecondary
            )
            Slider(
                value = pitchMultiplier,
                onValueChange = onPitchChange,
                valueRange = 0.65f..1.75f,
                colors = SliderDefaults.colors(
                    thumbColor = TextPrimary,
                    activeTrackColor = BloodRed,
                    inactiveTrackColor = DevilSurfaceElevated
                ),
                modifier = Modifier.weight(1f)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            StudioActionButton(
                icon = if (isMonitoring) Icons.Default.Stop else Icons.Default.Mic,
                label = if (isMonitoring) "Stop Live" else "Live Preview",
                active = isMonitoring,
                onClick = onToggleMonitor,
                modifier = Modifier.weight(1f)
            )
            StudioActionButton(
                icon = if (isRecordingClip) Icons.Default.Stop else Icons.Default.FiberManualRecord,
                label = if (isRecordingClip) "Save Clip" else "Rec Clip",
                active = isRecordingClip,
                onClick = onToggleRecordClip,
                modifier = Modifier.weight(1f)
            )
            if (hasSavedClip) {
                StudioActionButton(
                    icon = Icons.Default.PlayArrow,
                    label = "Play",
                    active = false,
                    onClick = onPlayClip,
                    modifier = Modifier.weight(0.75f)
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            SoundboardCue.entries.forEach { cue ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(DevilSurfaceElevated)
                        .border(0.6.dp, SpecularHairline, RoundedCornerShape(10.dp))
                        .devilSpringPress { onPlaySoundboard(cue) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(cue.label, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                }
            }
        }
    }
}

@Composable
fun CooldownTimerCard(
    remainingSeconds: Int,
    onStartTimer: (Int) -> Unit,
    onStopTimer: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(DevilBlack.copy(alpha = 0.50f))
            .border(0.6.dp, SpecularHairline, RoundedCornerShape(18.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Timer, contentDescription = null, tint = BloodRed, modifier = Modifier.size(16.dp))
                Text("Match Cooldown Stopwatch", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
            }
            Text(
                text = String.format(Locale.US, "%02d:%02d", remainingSeconds / 60, remainingSeconds % 60),
                style = MaterialTheme.typography.titleMedium.tnum(),
                color = if (remainingSeconds > 0) BloodRed else TextSecondary
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(30, 60, 90).forEach { sec ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(DevilSurfaceElevated)
                        .border(0.6.dp, SpecularHairline, RoundedCornerShape(10.dp))
                        .devilSpringPress { onStartTimer(sec) },
                    contentAlignment = Alignment.Center
                ) {
                    Text("${sec}s", style = MaterialTheme.typography.labelSmall.tnum(), color = TextPrimary)
                }
            }
            if (remainingSeconds > 0) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(BloodRed.copy(alpha = 0.25f))
                        .border(0.6.dp, BloodRed.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                        .devilSpringPress(onClick = onStopTimer),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Reset", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                }
            }
        }
    }
}

@Composable
fun AudioEqAndNotesSection(
    selectedEq: AudioEqPreset,
    notes: String,
    hasActiveGame: Boolean,
    onSelectEq: (AudioEqPreset) -> Unit,
    onSaveNotes: (String) -> Unit
) {
    var draftNotes by remember(notes) { mutableStateOf(notes) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(DevilBlack.copy(alpha = 0.50f))
            .border(0.6.dp, SpecularHairline, RoundedCornerShape(18.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Audio Footstep EQ Preset", style = MaterialTheme.typography.labelMedium, color = TextPrimary)

        DevilIosSegmentedControl(
            items = AudioEqPreset.entries,
            selectedItem = selectedEq,
            labelFor = { it.label },
            onSelect = onSelectEq,
            modifier = Modifier.fillMaxWidth()
        )

        Text("Quick Gyro & Sensitivity Notes", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
        OutlinedTextField(
            value = draftNotes,
            onValueChange = { draftNotes = it },
            placeholder = { Text("Gyro %, ADS, Sensitivity notes") },
            maxLines = 2,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color.White.copy(alpha = 0.35f),
                unfocusedBorderColor = SpecularHairline,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            modifier = Modifier.fillMaxWidth()
        )

        if (hasActiveGame) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .clip(CircleShape)
                    .background(TextPrimary)
                    .devilSpringPress { onSaveNotes(draftNotes) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Save Game Notes",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = DevilBlack
                )
            }
        }
    }
}

@Composable
private fun StudioActionButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) BloodRed else DevilSurfaceElevated)
            .border(0.6.dp, SpecularHairline, RoundedCornerShape(10.dp))
            .devilSpringPress(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, contentDescription = label, tint = TextPrimary, modifier = Modifier.size(14.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1)
    }
}

@Composable
private fun DpadMiniBtn(icon: ImageVector, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(DevilSurfaceElevated)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = "Offset", tint = TextPrimary, modifier = Modifier.size(16.dp))
    }
}
