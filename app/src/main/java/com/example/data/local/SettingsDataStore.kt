package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.AudioEqPreset
import com.example.core.model.CrosshairConfig
import com.example.core.model.CrosshairStyle
import com.example.core.model.HandleSide
import com.example.core.model.OverlaySettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.devilBoostDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "devilboost_settings"
)

/**
 * Preferences DataStore managing splash state, iOS frosted glass opacity,
 * Side Edge Handle (Left/Right, vertical offset, opacity), Pro Aim crosshair, and Quick-App Dock.
 */
class SettingsDataStore(private val context: Context) {

    private object Keys {
        val FIRST_LAUNCH_DONE = booleanPreferencesKey("first_launch_done")
        val GUIDE_DONE = booleanPreferencesKey("guide_done")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val HANDLE_SIDE = stringPreferencesKey("handle_side")
        val HANDLE_VERTICAL_BIAS = floatPreferencesKey("handle_vertical_bias")
        val HANDLE_OPACITY = floatPreferencesKey("handle_opacity")
        val GLASS_OPACITY = floatPreferencesKey("glass_opacity")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val DND_ON_BOOST = booleanPreferencesKey("dnd_on_boost")
        val BLOCK_ALERTS_IN_GAME = booleanPreferencesKey("block_alerts_in_game")
        val EDGE_GESTURE_GUARD = booleanPreferencesKey("edge_gesture_guard")
        val OVERLAY_ENABLED = booleanPreferencesKey("overlay_enabled")
        val DOCK_PACKAGES = stringPreferencesKey("dock_packages")
        val AUDIO_EQ_PRESET = stringPreferencesKey("audio_eq_preset")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")

        val CROSSHAIR_ENABLED = booleanPreferencesKey("crosshair_enabled")
        val CROSSHAIR_STYLE = stringPreferencesKey("crosshair_style")
        val CROSSHAIR_COLOR = longPreferencesKey("crosshair_color")
        val CROSSHAIR_SIZE = floatPreferencesKey("crosshair_size")
        val CROSSHAIR_OPACITY = floatPreferencesKey("crosshair_opacity")
        val CROSSHAIR_OFFSET_X = intPreferencesKey("crosshair_offset_x")
        val CROSSHAIR_OFFSET_Y = intPreferencesKey("crosshair_offset_y")
        val CROSSHAIR_PNG_PATH = stringPreferencesKey("crosshair_png_path")
    }

    val settingsFlow: Flow<OverlaySettings> = context.devilBoostDataStore.data.map { prefs ->
        val sideName = prefs[Keys.HANDLE_SIDE] ?: HandleSide.RIGHT.name
        val side = runCatching { HandleSide.valueOf(sideName) }.getOrDefault(HandleSide.RIGHT)
        val styleName = prefs[Keys.CROSSHAIR_STYLE] ?: CrosshairStyle.PLUS.name
        val chStyle = runCatching { CrosshairStyle.valueOf(styleName) }.getOrDefault(CrosshairStyle.PLUS)
        val dockRaw = prefs[Keys.DOCK_PACKAGES].orEmpty()
        val dockList = if (dockRaw.isBlank()) emptyList() else dockRaw.split(",").filter { it.isNotBlank() }

        val eqName = prefs[Keys.AUDIO_EQ_PRESET] ?: AudioEqPreset.BALANCED.name
        val eqPreset = runCatching { AudioEqPreset.valueOf(eqName) }.getOrDefault(AudioEqPreset.BALANCED)

        OverlaySettings(
            firstLaunchCompleted = prefs[Keys.FIRST_LAUNCH_DONE] ?: false,
            guideCompleted = prefs[Keys.GUIDE_DONE] ?: false,
            onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
            handleSide = side,
            handleVerticalBias = (prefs[Keys.HANDLE_VERTICAL_BIAS] ?: 0.16f).coerceIn(0.06f, 0.72f),
            handleOpacity = (prefs[Keys.HANDLE_OPACITY] ?: 0.85f).coerceIn(0.30f, 1.0f),
            glassOpacity = (prefs[Keys.GLASS_OPACITY] ?: 0.72f).coerceIn(0.55f, 0.90f),
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            dndOnBoost = prefs[Keys.DND_ON_BOOST] ?: false,
            blockNotificationsInGame = prefs[Keys.BLOCK_ALERTS_IN_GAME] ?: false,
            edgeGestureGuard = prefs[Keys.EDGE_GESTURE_GUARD] ?: false,
            overlayServiceEnabled = prefs[Keys.OVERLAY_ENABLED] ?: false,
            dockPackages = dockList,
            crosshairConfig = CrosshairConfig(
                enabled = prefs[Keys.CROSSHAIR_ENABLED] ?: false,
                style = chStyle,
                colorArgb = prefs[Keys.CROSSHAIR_COLOR] ?: 0xFFE5101DL,
                sizeDp = prefs[Keys.CROSSHAIR_SIZE] ?: 24f,
                opacity = prefs[Keys.CROSSHAIR_OPACITY] ?: 0.90f,
                offsetX = prefs[Keys.CROSSHAIR_OFFSET_X] ?: 0,
                offsetY = prefs[Keys.CROSSHAIR_OFFSET_Y] ?: 0,
                customPngPath = prefs[Keys.CROSSHAIR_PNG_PATH].orEmpty()
            ),
            audioEqPreset = eqPreset,
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "en"
        )
    }

    suspend fun markFirstLaunchCompleted() {
        context.devilBoostDataStore.edit { it[Keys.FIRST_LAUNCH_DONE] = true }
    }

    suspend fun markGuideCompleted() {
        context.devilBoostDataStore.edit { it[Keys.GUIDE_DONE] = true }
    }

    suspend fun markOnboardingCompleted() {
        context.devilBoostDataStore.edit { it[Keys.ONBOARDING_DONE] = true }
    }

    suspend fun setHandleSide(side: HandleSide) {
        context.devilBoostDataStore.edit { it[Keys.HANDLE_SIDE] = side.name }
    }

    suspend fun setHandleVerticalBias(bias: Float) {
        context.devilBoostDataStore.edit { it[Keys.HANDLE_VERTICAL_BIAS] = bias.coerceIn(0.06f, 0.72f) }
    }

    suspend fun setHandleOpacity(opacity: Float) {
        context.devilBoostDataStore.edit { it[Keys.HANDLE_OPACITY] = opacity.coerceIn(0.30f, 1.0f) }
    }

    suspend fun setGlassOpacity(opacity: Float) {
        context.devilBoostDataStore.edit { it[Keys.GLASS_OPACITY] = opacity.coerceIn(0.55f, 0.90f) }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.devilBoostDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.devilBoostDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setDndOnBoost(enabled: Boolean) {
        context.devilBoostDataStore.edit { it[Keys.DND_ON_BOOST] = enabled }
    }

    suspend fun setBlockNotificationsInGame(enabled: Boolean) {
        context.devilBoostDataStore.edit { it[Keys.BLOCK_ALERTS_IN_GAME] = enabled }
    }

    suspend fun setEdgeGestureGuard(enabled: Boolean) {
        context.devilBoostDataStore.edit { it[Keys.EDGE_GESTURE_GUARD] = enabled }
    }

    suspend fun setOverlayServiceEnabled(enabled: Boolean) {
        context.devilBoostDataStore.edit { it[Keys.OVERLAY_ENABLED] = enabled }
    }

    suspend fun setDockPackages(packages: List<String>) {
        context.devilBoostDataStore.edit {
            it[Keys.DOCK_PACKAGES] = packages.distinct().take(6).joinToString(",")
        }
    }

    suspend fun updateCrosshairConfig(config: CrosshairConfig) {
        context.devilBoostDataStore.edit {
            it[Keys.CROSSHAIR_ENABLED] = config.enabled
            it[Keys.CROSSHAIR_STYLE] = config.style.name
            it[Keys.CROSSHAIR_COLOR] = config.colorArgb
            it[Keys.CROSSHAIR_SIZE] = config.sizeDp.coerceIn(12f, 52f)
            it[Keys.CROSSHAIR_OPACITY] = config.opacity.coerceIn(0.2f, 1.0f)
            it[Keys.CROSSHAIR_OFFSET_X] = config.offsetX.coerceIn(-40, 40)
            it[Keys.CROSSHAIR_OFFSET_Y] = config.offsetY.coerceIn(-40, 40)
            it[Keys.CROSSHAIR_PNG_PATH] = config.customPngPath
        }
    }

    suspend fun setAudioEqPreset(preset: AudioEqPreset) {
        context.devilBoostDataStore.edit { it[Keys.AUDIO_EQ_PRESET] = preset.name }
    }

    suspend fun setLanguageCode(code: String) {
        context.devilBoostDataStore.edit { it[Keys.LANGUAGE_CODE] = code }
    }
}
