package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.example.core.model.CrosshairConfig
import com.example.core.model.CrosshairStyle
import com.example.ui.theme.BloodRed
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.DevilBlack
import com.example.ui.theme.EmberOrange

/**
 * Minimalist luxury DevilBoost crimson diagonal slash crest on obsidian glass.
 */
@Composable
fun DevilEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    glowAlpha: Float = 1f
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Soft crimson halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    BloodRed.copy(alpha = 0.35f * glowAlpha),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 0.5f),
                radius = w * 0.58f
            ),
            radius = w * 0.58f,
            center = Offset(w * 0.5f, h * 0.5f)
        )

        // Obsidian diamond crest frame
        val crest = Path().apply {
            moveTo(w * 0.5f, h * 0.08f)
            lineTo(w * 0.88f, h * 0.36f)
            lineTo(w * 0.72f, h * 0.88f)
            lineTo(w * 0.5f, h * 0.94f)
            lineTo(w * 0.28f, h * 0.88f)
            lineTo(w * 0.12f, h * 0.36f)
            close()
        }
        drawPath(path = crest, color = DevilBlack)
        drawPath(
            path = crest,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.32f),
                    BloodRed.copy(alpha = 0.75f)
                )
            ),
            style = Stroke(width = w * 0.045f, join = StrokeJoin.Round)
        )

        // Razor-sharp crimson diagonal slash
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(EmberOrange, CrimsonGlow, BloodRed),
                start = Offset(w * 0.24f, h * 0.80f),
                end = Offset(w * 0.78f, h * 0.20f)
            ),
            start = Offset(w * 0.24f, h * 0.80f),
            end = Offset(w * 0.78f, h * 0.20f),
            strokeWidth = w * 0.11f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * RedMagic-inspired Devil Cyber-Visor emblem:
 * Brushed titanium & dark carbon-fiber squircle frame enclosing a sharp angular
 * 'D'-shaped cyber-visor with twin swept metallic horns and glowing crimson eyes.
 */
@Composable
fun DevilCyberVisorEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 120.dp,
    eyeGlowAlpha: Float = 1f
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Ambient crimson backlight halo
        if (eyeGlowAlpha > 0.01f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        BloodRed.copy(alpha = 0.34f * eyeGlowAlpha),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.52f),
                    radius = w * 0.56f
                ),
                radius = w * 0.56f,
                center = Offset(w * 0.5f, h * 0.52f)
            )
        }

        // Carbon-fiber squircle base
        val corner = androidx.compose.ui.geometry.CornerRadius(w * 0.23f, w * 0.23f)
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF1A1B22), Color(0xFF0E0F14)),
                start = Offset.Zero,
                end = Offset(w, h)
            ),
            topLeft = Offset(w * 0.06f, h * 0.06f),
            size = androidx.compose.ui.geometry.Size(w * 0.88f, h * 0.88f),
            cornerRadius = corner
        )

        // Brushed titanium outer bezel
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFE5E6EB),
                    Color(0xFF6B6F7B),
                    Color(0xFF2B2D35),
                    Color(0xFFB5B8C2)
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            ),
            topLeft = Offset(w * 0.06f, h * 0.06f),
            size = androidx.compose.ui.geometry.Size(w * 0.88f, h * 0.88f),
            cornerRadius = corner,
            style = Stroke(width = w * 0.055f)
        )

        // Stylized angular 'D' armor chassis
        val dChassis = Path().apply {
            moveTo(w * 0.29f, h * 0.26f)
            lineTo(w * 0.56f, h * 0.26f)
            lineTo(w * 0.77f, h * 0.41f)
            lineTo(w * 0.77f, h * 0.62f)
            lineTo(w * 0.56f, h * 0.77f)
            lineTo(w * 0.27f, h * 0.77f)
            lineTo(w * 0.34f, h * 0.65f)
            lineTo(w * 0.34f, h * 0.38f)
            close()
        }
        drawPath(
            path = dChassis,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFDADCE2), Color(0xFF565963), Color(0xFF23252C)),
                start = Offset(w * 0.25f, h * 0.22f),
                end = Offset(w * 0.80f, h * 0.80f)
            )
        )
        drawPath(
            path = dChassis,
            color = Color.White.copy(alpha = 0.26f),
            style = Stroke(width = w * 0.015f, join = StrokeJoin.Miter)
        )

        // Inner dark visor recess
        val visorRecess = Path().apply {
            moveTo(w * 0.34f, h * 0.39f)
            lineTo(w * 0.68f, h * 0.39f)
            lineTo(w * 0.65f, h * 0.61f)
            lineTo(w * 0.52f, h * 0.67f)
            lineTo(w * 0.37f, h * 0.61f)
            close()
        }
        drawPath(path = visorRecess, color = Color(0xFF0A0A0E))

        // Twin swept metallic horns
        val leftHorn = Path().apply {
            moveTo(w * 0.36f, h * 0.36f)
            lineTo(w * 0.22f, h * 0.16f)
            lineTo(w * 0.44f, h * 0.30f)
            close()
        }
        val rightHorn = Path().apply {
            moveTo(w * 0.64f, h * 0.36f)
            lineTo(w * 0.78f, h * 0.16f)
            lineTo(w * 0.56f, h * 0.30f)
            close()
        }
        val hornBrush = Brush.linearGradient(
            colors = listOf(Color(0xFFF2F3F7), Color(0xFF7B7F8A)),
            start = Offset(0f, h * 0.14f),
            end = Offset(0f, h * 0.40f)
        )
        drawPath(leftHorn, brush = hornBrush)
        drawPath(rightHorn, brush = hornBrush)

        // Glowing crimson cybernetic eyes
        val leftEye = Path().apply {
            moveTo(w * 0.36f, h * 0.45f)
            lineTo(w * 0.47f, h * 0.50f)
            lineTo(w * 0.44f, h * 0.55f)
            lineTo(w * 0.37f, h * 0.51f)
            close()
        }
        val rightEye = Path().apply {
            moveTo(w * 0.64f, h * 0.45f)
            lineTo(w * 0.53f, h * 0.50f)
            lineTo(w * 0.56f, h * 0.55f)
            lineTo(w * 0.63f, h * 0.51f)
            close()
        }
        if (eyeGlowAlpha > 0.02f) {
            drawPath(
                path = leftEye,
                color = CrimsonGlow.copy(alpha = 0.55f * eyeGlowAlpha),
                style = Stroke(width = w * 0.04f, join = StrokeJoin.Round)
            )
            drawPath(
                path = rightEye,
                color = CrimsonGlow.copy(alpha = 0.55f * eyeGlowAlpha),
                style = Stroke(width = w * 0.04f, join = StrokeJoin.Round)
            )
            drawPath(leftEye, color = BloodRed.copy(alpha = eyeGlowAlpha))
            drawPath(rightEye, color = BloodRed.copy(alpha = eyeGlowAlpha))
            drawCircle(
                color = Color(0xFFFFB3B8).copy(alpha = 0.9f * eyeGlowAlpha),
                radius = w * 0.018f,
                center = Offset(w * 0.43f, h * 0.515f)
            )
            drawCircle(
                color = Color(0xFFFFB3B8).copy(alpha = 0.9f * eyeGlowAlpha),
                radius = w * 0.018f,
                center = Offset(w * 0.57f, h * 0.515f)
            )
        }
    }
}

/**
 * Renders the Pro Aim Crosshair reticle (Dot, Plus +, Circle, Tactical T-Reticle).
 */
@Composable
fun CrosshairReticleCanvas(
    config: CrosshairConfig,
    modifier: Modifier = Modifier
) {
    val customBitmap = remember(config.customPngPath) {
        if (config.customPngPath.isNotBlank()) {
            runCatching { BitmapFactory.decodeFile(config.customPngPath)?.asImageBitmap() }.getOrNull()
        } else {
            null
        }
    }

    Canvas(modifier = modifier) {
        val cx = size.width / 2f + config.offsetX.toFloat()
        val cy = size.height / 2f + config.offsetY.toFloat()
        val r = (config.sizeDp.dp.toPx() / 2f).coerceAtLeast(4f)
        val strokeW = (r * 0.16f).coerceIn(1.5.dp.toPx(), 4.dp.toPx())
        val reticleColor = Color(config.colorArgb.toInt()).copy(alpha = config.opacity)

        when (config.style) {
            CrosshairStyle.DOT -> {
                drawCircle(
                    color = Color.Black.copy(alpha = config.opacity * 0.45f),
                    radius = (r * 0.36f) + 1.5f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = reticleColor,
                    radius = r * 0.32f,
                    center = Offset(cx, cy)
                )
            }
            CrosshairStyle.PLUS -> {
                val gap = r * 0.28f
                drawLine(reticleColor, Offset(cx - r, cy), Offset(cx - gap, cy), strokeW, StrokeCap.Round)
                drawLine(reticleColor, Offset(cx + gap, cy), Offset(cx + r, cy), strokeW, StrokeCap.Round)
                drawLine(reticleColor, Offset(cx, cy - r), Offset(cx, cy - gap), strokeW, StrokeCap.Round)
                drawLine(reticleColor, Offset(cx, cy + gap), Offset(cx, cy + r), strokeW, StrokeCap.Round)
                drawCircle(reticleColor, radius = strokeW * 0.65f, center = Offset(cx, cy))
            }
            CrosshairStyle.CIRCLE -> {
                drawCircle(
                    color = reticleColor,
                    radius = r * 0.85f,
                    center = Offset(cx, cy),
                    style = Stroke(width = strokeW)
                )
                drawCircle(
                    color = reticleColor,
                    radius = strokeW * 0.9f,
                    center = Offset(cx, cy)
                )
            }
            CrosshairStyle.T_RETICLE -> {
                val gap = r * 0.28f
                drawLine(reticleColor, Offset(cx - r, cy), Offset(cx - gap, cy), strokeW, StrokeCap.Round)
                drawLine(reticleColor, Offset(cx + gap, cy), Offset(cx + r, cy), strokeW, StrokeCap.Round)
                drawLine(reticleColor, Offset(cx, cy + gap), Offset(cx, cy + r), strokeW, StrokeCap.Round)
                drawCircle(reticleColor, radius = strokeW * 0.7f, center = Offset(cx, cy))
            }
            CrosshairStyle.CUSTOM_PNG -> {
                if (customBitmap != null) {
                    val side = (r * 2f).roundToInt().coerceAtLeast(16)
                    drawImage(
                        image = customBitmap,
                        dstOffset = IntOffset((cx - side / 2f).roundToInt(), (cy - side / 2f).roundToInt()),
                        dstSize = IntSize(side, side),
                        alpha = config.opacity
                    )
                } else {
                    drawCircle(reticleColor, radius = r * 0.4f, center = Offset(cx, cy))
                }
            }
        }
    }
}
