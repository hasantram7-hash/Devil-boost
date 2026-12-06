package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState

val LocalGlassOpacity = staticCompositionLocalOf { 0.72f }
val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }

private val DevilBoostDarkColorScheme = darkColorScheme(
    primary = BloodRed,
    onPrimary = TextPrimary,
    primaryContainer = BloodRedDark,
    onPrimaryContainer = TextPrimary,
    secondary = TextPrimary,
    onSecondary = DevilBlack,
    secondaryContainer = DevilSurface,
    onSecondaryContainer = TextPrimary,
    tertiary = CrimsonGlow,
    onTertiary = TextPrimary,
    background = DevilBlack,
    onBackground = TextPrimary,
    surface = DevilSurface,
    onSurface = TextPrimary,
    surfaceVariant = DevilSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = SpecularHairline,
    outlineVariant = SpecularHairline,
    error = StatusCritical,
    onError = TextPrimary
)

// Apple iOS squircle corner hierarchy (22.dp cards)
val DevilBoostShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun DevilBoostTheme(
    glassOpacity: Float = 0.72f,
    hazeState: HazeState? = null,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalGlassOpacity provides glassOpacity.coerceIn(0.55f, 0.90f),
        LocalHazeState provides hazeState
    ) {
        MaterialTheme(
            colorScheme = DevilBoostDarkColorScheme,
            typography = DevilBoostTypography,
            shapes = DevilBoostShapes,
            content = content
        )
    }
}
