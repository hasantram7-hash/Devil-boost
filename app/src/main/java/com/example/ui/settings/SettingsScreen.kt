package com.example.ui.settings

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.model.HandleSide
import com.example.ui.components.AdBannerCard
import com.example.ui.theme.BloodRed
import com.example.ui.theme.DevilGlassCard
import com.example.ui.theme.DevilIosSegmentedControl
import com.example.ui.theme.DevilIosSwitch
import com.example.ui.theme.DevilSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.tnum

@Composable
fun SettingsScreen(
    onOpenPermissions: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showTouchTester by remember { mutableStateOf(false) }
    var showReflexDrill by remember { mutableStateOf(false) }

    val pngPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.importCustomCrosshairPng(uri)
        }
    }

    val languages = listOf(
        "en" to "English",
        "es" to "Español",
        "de" to "Deutsch",
        "ja" to "日本語"
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = stringResource(R.string.screen_settings),
                    style = MaterialTheme.typography.headlineLarge,
                    color = TextPrimary
                )
            }

            // Section 1: In-Game Side Edge Handle
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "IN-GAME EDGE HANDLE",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                    DevilGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = "Edge Side",
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextPrimary
                            )
                            DevilIosSegmentedControl(
                                items = HandleSide.entries,
                                selectedItem = settings.handleSide,
                                labelFor = { it.label },
                                onSelect = { viewModel.setHandleSide(it) },
                                modifier = Modifier.fillMaxWidth()
                            )

                            HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 0.6.dp)

                            IosSliderRow(
                                label = "Vertical Position",
                                valueText = "${(settings.handleVerticalBias * 100).toInt()}%",
                                value = settings.handleVerticalBias,
                                range = 0.06f..0.72f,
                                onValueChange = { viewModel.setHandleVerticalBias(it) }
                            )

                            HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 0.6.dp)

                            IosSliderRow(
                                label = "Handle Opacity",
                                valueText = "${(settings.handleOpacity * 100).toInt()}%",
                                value = settings.handleOpacity,
                                range = 0.30f..1.0f,
                                onValueChange = { viewModel.setHandleOpacity(it) }
                            )
                        }
                    }
                }
            }

            // Section 2: General & Appearance
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "GENERAL & GLASS",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                    DevilGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SettingToggleRow(
                                title = "Auto Focus on Clean",
                                subtitle = "Enable Do Not Disturb when running memory clean",
                                checked = settings.dndOnBoost,
                                onCheckedChange = { viewModel.setDndOnBoost(it) },
                                tag = "setting_dnd_boost_switch"
                            )
                            HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 0.6.dp)
                            SettingToggleRow(
                                title = "Haptic Feedback",
                                subtitle = "Tactile response on switches and boost",
                                checked = settings.hapticsEnabled,
                                onCheckedChange = { viewModel.setHapticsEnabled(it) },
                                tag = "setting_haptics_switch"
                            )
                            HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 0.6.dp)
                            SettingToggleRow(
                                title = "Splash Sound Pulse",
                                subtitle = "Subtle audio pulse on launch capsule",
                                checked = settings.soundEnabled,
                                onCheckedChange = { viewModel.setSoundEnabled(it) },
                                tag = "setting_sound_switch"
                            )
                            HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 0.6.dp)
                            IosSliderRow(
                                label = "Frosted Glass Opacity",
                                valueText = "${(settings.glassOpacity * 100).toInt()}%",
                                value = settings.glassOpacity,
                                range = 0.55f..0.90f,
                                onValueChange = { viewModel.setGlassOpacity(it) }
                            )
                        }
                    }
                }
            }

            // Section 3: Interactive Lab Tools & Custom Crosshair PNG
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "LAB TOOLS & CROSSHAIR",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                    DevilGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SettingsNavRow(
                                title = "Touch Sampling & 120Hz Tester",
                                subtitle = "Measure live touch input Hz & display refresh rate",
                                onClick = { showTouchTester = true }
                            )
                            HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 0.6.dp)
                            SettingsNavRow(
                                title = "30s Aim Reflex Warm-up Drill",
                                subtitle = "Target reaction latency & accuracy practice",
                                onClick = { showReflexDrill = true }
                            )
                            HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 0.6.dp)
                            SettingsNavRow(
                                title = "Import Custom Crosshair PNG",
                                subtitle = if (settings.crosshairConfig.customPngPath.isNotBlank()) {
                                    "Custom PNG reticle imported (tap to replace)"
                                } else {
                                    "Uses Android Photo Picker (no storage permission needed)"
                                },
                                onClick = {
                                    pngPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Section 4: Language & Permissions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "LANGUAGE & PERMISSIONS",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                    DevilGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            DevilIosSegmentedControl(
                                items = languages,
                                selectedItem = languages.find { it.first == settings.languageCode } ?: languages.first(),
                                labelFor = { it.second },
                                onSelect = { (code, _) ->
                                    viewModel.setLanguageCode(code)
                                    applyAppLocale(context, code)
                                },
                                modifier = Modifier.fillMaxWidth()
                            )

                            HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 0.6.dp)

                            SettingsNavRow(
                                title = "System Permissions",
                                subtitle = "Overlay, Usage Access, DND, Notifications & Mic",
                                onClick = onOpenPermissions
                            )
                        }
                    }
                }
            }

            item {
                AdBannerCard(modifier = Modifier.padding(top = 4.dp))
            }
        }
    }

    if (showTouchTester) {
        TouchSamplingTesterDialog(onDismiss = { showTouchTester = false })
    }
    if (showReflexDrill) {
        AimReflexDrillDialog(onDismiss = { showReflexDrill = false })
    }
}

@Composable
private fun SettingsNavRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = title,
            tint = TextMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        DevilIosSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun IosSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
            Text(valueText, style = MaterialTheme.typography.bodyMedium.tnum(), color = TextSecondary)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = TextPrimary,
                activeTrackColor = BloodRed,
                inactiveTrackColor = DevilSurfaceElevated
            )
        )
    }
}

private fun applyAppLocale(context: Context, languageCode: String) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val localeManager = context.getSystemService(LocaleManager::class.java)
        localeManager?.applicationLocales = LocaleList.forLanguageTags(languageCode)
    }
}
