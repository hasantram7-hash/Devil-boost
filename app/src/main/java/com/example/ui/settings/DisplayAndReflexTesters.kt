package com.example.ui.settings

import android.content.Context
import android.hardware.display.DisplayManager
import android.view.Choreographer
import android.view.Display
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.BloodRed
import com.example.ui.theme.DevilBlack
import com.example.ui.theme.DevilSurface
import com.example.ui.theme.DevilSurfaceElevated
import com.example.ui.theme.SpecularHairline
import com.example.ui.theme.StatusOptimal
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.devilSpringPress
import com.example.ui.theme.tnum
import kotlinx.coroutines.delay
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Interactive Touch Sampling & 120Hz Screen Refresh Tester.
 * Measures Display.refreshRate, live Choreographer frame rate, and real pointer inter-event Hz.
 */
@Composable
fun TouchSamplingTesterDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val displayRate = remember {
        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        (dm.getDisplay(Display.DEFAULT_DISPLAY)?.refreshRate ?: 60f).roundToInt()
    }

    var liveFps by remember { mutableIntStateOf(displayRate) }
    var currentTouchHz by remember { mutableIntStateOf(0) }
    var peakTouchHz by remember { mutableIntStateOf(0) }
    val trailPoints = remember { mutableStateListOf<Offset>() }
    var lastEventNanos by remember { mutableLongStateOf(0L) }

    DisposableEffect(Unit) {
        var lastNs = 0L
        var frames = 0
        var winStart = System.nanoTime()
        val cb = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (lastNs != 0L) {
                    frames++
                    val elapsed = frameTimeNanos - winStart
                    if (elapsed >= 500_000_000L) {
                        liveFps = ((frames * 1_000_000_000.0) / elapsed).roundToInt()
                        frames = 0
                        winStart = frameTimeNanos
                    }
                }
                lastNs = frameTimeNanos
                Choreographer.getInstance().postFrameCallback(this)
            }
        }
        Choreographer.getInstance().postFrameCallback(cb)
        onDispose { Choreographer.getInstance().removeFrameCallback(cb) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(18.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(DevilSurface)
                .border(0.6.dp, SpecularHairline, RoundedCornerShape(26.dp))
                .padding(16.dp)
                .testTag("touch_sampling_tester_dialog"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Touch & Refresh Tester", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text("Swipe rapidly inside the pad to measure touch rate", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = TextPrimary)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(DevilBlack.copy(alpha = 0.5f))
                    .border(0.6.dp, SpecularHairline, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TesterMetric("DISPLAY", "$displayRate Hz", TextPrimary)
                TesterMetric("RENDER FPS", "$liveFps Hz", StatusOptimal)
                TesterMetric("TOUCH RATE", "${currentTouchHz} Hz", BloodRed)
                TesterMetric("PEAK TOUCH", "${peakTouchHz} Hz", TextPrimary)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(DevilBlack)
                    .border(0.6.dp, SpecularHairline, RoundedCornerShape(20.dp))
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { start ->
                                lastEventNanos = System.nanoTime()
                                trailPoints.clear()
                                trailPoints.add(start)
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val now = System.nanoTime()
                                val dt = now - lastEventNanos
                                if (dt > 1_000_000L) {
                                    val hz = (1_000_000_000.0 / dt).roundToInt().coerceIn(30, 1000)
                                    currentTouchHz = hz
                                    if (hz > peakTouchHz) peakTouchHz = hz
                                }
                                lastEventNanos = now
                                trailPoints.add(change.position)
                                if (trailPoints.size > 48) trailPoints.removeAt(0)
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                if (trailPoints.isEmpty()) {
                    Text(
                        text = "Touch & drag rapidly here",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (trailPoints.size >= 2) {
                        val path = Path().apply {
                            moveTo(trailPoints.first().x, trailPoints.first().y)
                            for (i in 1 until trailPoints.size) {
                                lineTo(trailPoints[i].x, trailPoints[i].y)
                            }
                        }
                        drawPath(
                            path = path,
                            color = BloodRed,
                            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    trailPoints.lastOrNull()?.let { pt ->
                        drawCircle(Color.White, radius = 6.dp.toPx(), center = pt)
                    }
                }
            }
        }
    }
}

/**
 * 30s Aim Reflex Warm-up Drill inside the app.
 * Tracks reaction time (ms), hits, and accuracy with tactile haptic pulses.
 */
@Composable
fun AimReflexDrillDialog(
    onDismiss: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var running by remember { mutableStateOf(false) }
    var timeLeft by remember { mutableIntStateOf(30) }
    var hits by remember { mutableIntStateOf(0) }
    var totalTaps by remember { mutableIntStateOf(0) }
    var targetNormX by remember { mutableFloatStateOf(0.5f) }
    var targetNormY by remember { mutableFloatStateOf(0.5f) }
    var targetSpawnMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var lastReactionMs by remember { mutableLongStateOf(0L) }
    var totalReactionMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        timeLeft = 30
        hits = 0
        totalTaps = 0
        lastReactionMs = 0L
        totalReactionMs = 0L
        targetSpawnMs = System.currentTimeMillis()
        while (timeLeft > 0 && running) {
            delay(1000L)
            timeLeft--
        }
        running = false
    }

    val avgReaction = if (hits > 0) (totalReactionMs / hits) else 0L
    val accuracy = if (totalTaps > 0) ((hits * 100f) / totalTaps).roundToInt() else 100

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(18.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(DevilSurface)
                .border(0.6.dp, SpecularHairline, RoundedCornerShape(26.dp))
                .padding(16.dp)
                .testTag("aim_reflex_drill_dialog"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("30s Aim Reflex Drill", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text("Tap targets as fast as possible", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = TextPrimary)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(DevilBlack.copy(alpha = 0.5f))
                    .border(0.6.dp, SpecularHairline, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TesterMetric("TIME", "${timeLeft}s", if (timeLeft <= 5 && running) BloodRed else TextPrimary)
                TesterMetric("HITS", "$hits", StatusOptimal)
                TesterMetric("AVG REACT", "${avgReaction} ms", TextPrimary)
                TesterMetric("ACCURACY", "$accuracy%", TextPrimary)
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(DevilBlack)
                    .border(0.6.dp, SpecularHairline, RoundedCornerShape(20.dp))
                    .pointerInput(running, targetNormX, targetNormY) {
                        detectTapGestures { tap ->
                            if (!running) return@detectTapGestures
                            totalTaps++
                            val tx = size.width * targetNormX
                            val ty = size.height * targetNormY
                            val hitRadius = 26.dp.toPx()
                            if (hypot(tap.x - tx, tap.y - ty) <= hitRadius) {
                                val reaction = (System.currentTimeMillis() - targetSpawnMs).coerceAtLeast(1L)
                                hits++
                                lastReactionMs = reaction
                                totalReactionMs += reaction
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                targetNormX = Random.nextFloat() * 0.72f + 0.14f
                                targetNormY = Random.nextFloat() * 0.72f + 0.14f
                                targetSpawnMs = System.currentTimeMillis()
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (running) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width * targetNormX, size.height * targetNormY)
                        drawCircle(BloodRed.copy(alpha = 0.25f), radius = 26.dp.toPx(), center = center)
                        drawCircle(BloodRed, radius = 16.dp.toPx(), center = center)
                        drawCircle(Color.White, radius = 5.dp.toPx(), center = center)
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (hits > 0) "Finished: $hits hits • Avg $avgReaction ms" else "Ready to warm up",
                            style = MaterialTheme.typography.titleMedium.tnum(),
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        if (lastReactionMs > 0L) {
                            Text("Last reaction: $lastReactionMs ms", style = MaterialTheme.typography.bodySmall.tnum(), color = TextSecondary)
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(if (running) DevilSurfaceElevated else TextPrimary)
                    .border(0.6.dp, SpecularHairline, CircleShape)
                    .devilSpringPress { running = !running },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (running) "Stop Drill" else "Start 30s Drill",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = if (running) TextPrimary else DevilBlack
                )
            }
        }
    }
}

@Composable
private fun TesterMetric(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.titleMedium.tnum(), color = color)
    }
}
