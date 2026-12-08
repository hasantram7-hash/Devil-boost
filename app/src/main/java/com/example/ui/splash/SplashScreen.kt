package com.example.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.system.SoundAndHapticFeedback
import com.example.ui.theme.BloodRed
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.DevilObsidian
import com.example.ui.theme.TextPrimary
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Mandatory initial SplashScreen:
 * - Pitch-black (#0B0B0F) canvas with centered radial blood-red (#E5101D) backlight glow.
 * - Sleek 3D-beveled dark frosted glass capsule pill with specular white-to-crimson border
 *   displaying bold crimson "DEVIL", glowing diagonal crimson slash "/", and crisp white "BOOST".
 * - Spring scale-in + haptic tick, 1.5s hold (tap anywhere to skip), smooth transition to HomeScreen.
 */
@Composable
fun SplashScreen(
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    feedback: SoundAndHapticFeedback,
    onFinished: () -> Unit
) {
    var skipped by remember { mutableStateOf(false) }
    val composeHaptics = LocalHapticFeedback.current

    val hazeState = remember { HazeState() }
    val pillScale = remember { Animatable(0.72f) }
    val glowProgress = remember { Animatable(0f) }
    val slashProgress = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }

    fun finishNow() {
        if (!skipped) {
            skipped = true
            onFinished()
        }
    }

    LaunchedEffect(Unit) {
        if (hapticsEnabled) {
            composeHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
            feedback.triggerPulse(enabled = true, strong = true)
        }
        if (soundEnabled) {
            launch { feedback.playSplashBoom(true) }
        }

        launch {
            glowProgress.animateTo(1f, tween(420))
        }
        launch {
            pillScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            delay(140L)
            slashProgress.animateTo(1f, tween(280))
        }

        delay(1500L)
        exitAlpha.animateTo(0f, tween(200))
        finishNow()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DevilObsidian)
            .alpha(exitAlpha.value)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { finishNow() })
            }
            .testTag("splash_root"),
        contentAlignment = Alignment.Center
    ) {
        // Centered radial blood-red (#E5101D) backlight glow
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .haze(state = hazeState)
        ) {
            val haloAlpha = glowProgress.value
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        BloodRed.copy(alpha = 0.56f * haloAlpha),
                        BloodRed.copy(alpha = 0.22f * haloAlpha),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension * 0.44f
                ),
                radius = size.minDimension * 0.44f,
                center = center
            )
        }

        // Sleek 3D-beveled dark frosted glass capsule pill with specular white-to-crimson border
        Box(
            modifier = Modifier
                .scale(pillScale.value)
                .clip(CircleShape)
                .hazeChild(
                    state = hazeState,
                    style = HazeStyle(
                        backgroundColor = Color(0xFF141418).copy(alpha = 0.78f),
                        tint = HazeTint(Color(0xFF1A1A20).copy(alpha = 0.65f)),
                        blurRadius = 26.dp,
                        noiseFactor = 0.02f
                    )
                )
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.12f),
                            Color(0xFF15151A).copy(alpha = 0.84f),
                            Color(0xFF0B0B0F).copy(alpha = 0.92f)
                        )
                    )
                )
                .border(
                    width = 1.1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.46f),
                            Color.White.copy(alpha = 0.12f),
                            BloodRed.copy(alpha = 0.78f)
                        )
                    ),
                    shape = CircleShape
                )
                .padding(horizontal = 30.dp, vertical = 15.dp)
                .testTag("splash_capsule_pill"),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "DEVIL",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.2.sp
                    ),
                    color = BloodRed
                )

                Canvas(
                    modifier = Modifier
                        .width(15.dp)
                        .height(26.dp)
                ) {
                    val p = slashProgress.value
                    val start = Offset(size.width * 0.14f, size.height * 0.90f)
                    val end = Offset(
                        start.x + (size.width * 0.86f - start.x) * p,
                        start.y + (size.height * 0.10f - start.y) * p
                    )
                    if (p > 0.02f) {
                        drawLine(
                            color = CrimsonGlow.copy(alpha = 0.55f),
                            start = start,
                            end = end,
                            strokeWidth = 6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            brush = Brush.linearGradient(
                                colors = listOf(CrimsonGlow, BloodRed),
                                start = start,
                                end = end
                            ),
                            start = start,
                            end = end,
                            strokeWidth = 2.4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                Text(
                    text = "BOOST",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.2.sp
                    ),
                    color = TextPrimary
                )
            }
        }
    }
}
