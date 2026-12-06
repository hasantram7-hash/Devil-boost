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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.system.SoundAndHapticFeedback
import com.example.ui.components.DevilCyberVisorEmblem
import com.example.ui.theme.BloodRed
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.DevilBlack
import com.example.ui.theme.DevilSurface
import com.example.ui.theme.SpecularHairline
import com.example.ui.theme.TextPrimary
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * RedMagic-inspired Mecha Shutter Intro (60/120fps Compose Canvas + spring animations):
 * - Two dark carbon-titanium mechanical shutter panels with glowing crimson laser edges
 *   slide apart from the center with a crisp haptic pulse.
 * - Behind them, the Devil Cyber-Visor emblem ignites with glowing crimson eyes above
 *   frosted-glass "DEVIL / BOOST" typography.
 * - 1.6s on first launch, 0.8s fast reveal afterwards; tap anywhere to skip immediately.
 */
@Composable
fun SplashScreen(
    isFirstLaunch: Boolean,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    feedback: SoundAndHapticFeedback,
    onFinished: () -> Unit
) {
    var skipped by remember { mutableStateOf(false) }
    val composeHaptics = LocalHapticFeedback.current

    val hazeState = remember { HazeState() }
    val seamGlow = remember { Animatable(0f) }
    val shutterOpen = remember { Animatable(0f) } // 0f closed -> 1f slid apart
    val emblemScale = remember { Animatable(0.86f) }
    val eyeIgnite = remember { Animatable(0f) }
    val slashProgress = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }

    fun finishNow() {
        if (!skipped) {
            skipped = true
            onFinished()
        }
    }

    LaunchedEffect(isFirstLaunch) {
        val totalMs = if (isFirstLaunch) 1600L else 800L
        val seamDelay = if (isFirstLaunch) 200L else 80L

        launch { seamGlow.animateTo(1f, tween(if (isFirstLaunch) 200 else 90)) }

        delay(seamDelay)
        if (hapticsEnabled) {
            composeHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
            feedback.triggerPulse(enabled = true, strong = true)
        }
        if (soundEnabled && isFirstLaunch) {
            launch { feedback.playSplashBoom(true) }
        }

        launch {
            shutterOpen.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = if (isFirstLaunch) Spring.StiffnessLow else Spring.StiffnessMedium
                )
            )
        }
        launch {
            emblemScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            delay(if (isFirstLaunch) 160L else 60L)
            eyeIgnite.animateTo(1f, tween(if (isFirstLaunch) 320 else 180))
        }
        launch {
            delay(if (isFirstLaunch) 260L else 100L)
            slashProgress.animateTo(1f, tween(if (isFirstLaunch) 260 else 140))
        }

        val remaining = (totalMs - seamDelay - 160L).coerceAtLeast(320L)
        delay(remaining)
        exitAlpha.animateTo(0f, tween(160))
        finishNow()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DevilBlack)
            .alpha(exitAlpha.value)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { finishNow() })
            }
            .testTag("splash_root"),
        contentAlignment = Alignment.Center
    ) {
        // Subtle radial halo captured by Haze
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .haze(state = hazeState)
        ) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        BloodRed.copy(alpha = 0.24f * eyeIgnite.value),
                        Color.White.copy(alpha = 0.05f * shutterOpen.value),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension * 0.42f
                ),
                radius = size.minDimension * 0.42f,
                center = center
            )
        }

        // Center Reveal: Cyber-Visor Emblem + DEVIL / BOOST Frosted Capsule
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.scale(emblemScale.value)
        ) {
            DevilCyberVisorEmblem(
                size = 126.dp,
                eyeGlowAlpha = eyeIgnite.value
            )

            Spacer(modifier = Modifier.height(18.dp))

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .hazeChild(
                        state = hazeState,
                        style = HazeStyle(
                            backgroundColor = DevilSurface.copy(alpha = 0.72f),
                            tint = HazeTint(DevilSurface.copy(alpha = 0.56f)),
                            blurRadius = 24.dp,
                            noiseFactor = 0.02f
                        )
                    )
                    .border(width = 0.6.dp, color = SpecularHairline, shape = CircleShape)
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Text(
                        text = "DEVIL",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 21.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 2.sp
                        ),
                        color = BloodRed
                    )

                    Canvas(
                        modifier = Modifier
                            .width(14.dp)
                            .height(24.dp)
                    ) {
                        val p = slashProgress.value
                        val start = Offset(size.width * 0.14f, size.height * 0.90f)
                        val end = Offset(
                            start.x + (size.width * 0.84f - start.x) * p,
                            start.y + (size.height * 0.10f - start.y) * p
                        )
                        if (p > 0.02f) {
                            drawLine(
                                color = CrimsonGlow.copy(alpha = 0.45f),
                                start = start,
                                end = end,
                                strokeWidth = 5.5.dp.toPx(),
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
                                strokeWidth = 2.2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    Text(
                        text = "BOOST",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 21.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 2.sp
                        ),
                        color = TextPrimary
                    )
                }
            }
        }

        // Foreground Mecha Shutter Doors sliding apart from center with crimson laser seam
        Canvas(modifier = Modifier.fillMaxSize()) {
            val open = shutterOpen.value
            if (open >= 0.995f) return@Canvas

            val w = size.width
            val h = size.height
            val halfW = w / 2f
            val slant = w * 0.09f
            val slideDist = (halfW + slant + 18.dp.toPx()) * open

            // Left carbon-titanium shutter panel
            val leftPanel = Path().apply {
                moveTo(-slideDist, 0f)
                lineTo(halfW + slant - slideDist, 0f)
                lineTo(halfW - slant - slideDist, h)
                lineTo(-slideDist, h)
                close()
            }
            drawPath(
                path = leftPanel,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF0C0D11), Color(0xFF181A22)),
                    start = Offset(0f, 0f),
                    end = Offset(halfW, h)
                )
            )

            // Right carbon-titanium shutter panel
            val rightPanel = Path().apply {
                moveTo(halfW + slant + slideDist, 0f)
                lineTo(w + slideDist, 0f)
                lineTo(w + slideDist, h)
                lineTo(halfW - slant + slideDist, h)
                close()
            }
            drawPath(
                path = rightPanel,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF181A22), Color(0xFF0C0D11)),
                    start = Offset(halfW, 0f),
                    end = Offset(w, h)
                )
            )

            // Glowing crimson laser edges along both shutter inner bevels
            val laserAlpha = seamGlow.value * (1f - open * 0.4f).coerceIn(0f, 1f)
            val leftEdgeTop = Offset(halfW + slant - slideDist, 0f)
            val leftEdgeBottom = Offset(halfW - slant - slideDist, h)
            val rightEdgeTop = Offset(halfW + slant + slideDist, 0f)
            val rightEdgeBottom = Offset(halfW - slant + slideDist, h)

            drawLine(
                color = CrimsonGlow.copy(alpha = 0.45f * laserAlpha),
                start = leftEdgeTop,
                end = leftEdgeBottom,
                strokeWidth = 8.dp.toPx()
            )
            drawLine(
                color = BloodRed.copy(alpha = laserAlpha),
                start = leftEdgeTop,
                end = leftEdgeBottom,
                strokeWidth = 2.dp.toPx()
            )
            drawLine(
                color = CrimsonGlow.copy(alpha = 0.45f * laserAlpha),
                start = rightEdgeTop,
                end = rightEdgeBottom,
                strokeWidth = 8.dp.toPx()
            )
            drawLine(
                color = BloodRed.copy(alpha = laserAlpha),
                start = rightEdgeTop,
                end = rightEdgeBottom,
                strokeWidth = 2.dp.toPx()
            )
        }
    }
}
