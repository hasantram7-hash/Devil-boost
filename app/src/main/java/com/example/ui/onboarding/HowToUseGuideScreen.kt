package com.example.ui.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BloodRed
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.DevilBlack
import com.example.ui.theme.DevilGlassCard
import com.example.ui.theme.DevilSurface
import com.example.ui.theme.DevilSurfaceElevated
import com.example.ui.theme.SpecularHairline
import com.example.ui.theme.StatusOptimal
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.devilSpringPress
import kotlinx.coroutines.launch

/**
 * Interactive 3-card iOS horizontal pager guide explaining permissions,
 * selecting games, and using the blink-to-thin in-game side handle.
 */
@Composable
fun HowToUseGuideScreen(
    onOpenPermissions: (() -> Unit)? = null,
    onDone: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DevilBlack)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "DEVIL",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Text(
                        text = " / ",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = BloodRed
                    )
                    Text(
                        text = "GUIDE",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(DevilSurface.copy(alpha = 0.8f))
                        .border(0.6.dp, SpecularHairline, CircleShape)
                        .devilSpringPress(onClick = onDone)
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                        .testTag("guide_skip_button")
                ) {
                    Text(
                        text = "Skip",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
            }

            // 3-Card iOS Pager
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 18.dp),
                pageSpacing = 14.dp
            ) { page ->
                DevilGlassCard(
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = 26.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "STEP ${page + 1} OF 3",
                            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp),
                            color = BloodRed
                        )

                        // Visual Diagram
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            when (page) {
                                0 -> Step1PermissionsDiagram(onOpenPermissions)
                                1 -> Step2SelectGamesDiagram()
                                else -> Step3SwipeHandleDiagram()
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = when (page) {
                                    0 -> "Grant Permissions"
                                    1 -> "Select Your Games"
                                    else -> "Swipe In-Game"
                                },
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = when (page) {
                                    0 -> "Enable Display Over Other Apps and local-only Usage Access so the side handle can appear automatically over your games."
                                    1 -> "Tap + Add Game on the Home screen to pick which installed titles launch DevilBoost's In-Game Control Center."
                                    else -> "When your game starts, watch the crimson edge handle blink once on the side—swipe it inward anytime to open Control Center."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Page Dots + Primary CTA
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(3) { idx ->
                        val active = pagerState.currentPage == idx
                        val w by animateDpAsState(
                            targetValue = if (active) 24.dp else 8.dp,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "guide_dot_w"
                        )
                        val color by animateColorAsState(
                            targetValue = if (active) BloodRed else Color.White.copy(alpha = 0.22f),
                            label = "guide_dot_c"
                        )
                        Box(
                            modifier = Modifier
                                .width(w)
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                    }
                }

                val isLast = pagerState.currentPage == 2
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(CircleShape)
                        .background(TextPrimary)
                        .devilSpringPress {
                            if (isLast) {
                                onDone()
                            } else {
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            }
                        }
                        .testTag("guide_next_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isLast) "Get Started" else "Next",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = DevilBlack
                    )
                }
            }
        }
    }
}

@Composable
private fun Step1PermissionsDiagram(onOpenPermissions: (() -> Unit)?) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(DevilBlack.copy(alpha = 0.5f))
            .border(0.6.dp, SpecularHairline, RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        DiagramPermRow(
            icon = Icons.Default.Layers,
            title = "Display Over Other Apps",
            subtitle = "Shows Control Center overlay"
        )
        DiagramPermRow(
            icon = Icons.Default.QueryStats,
            title = "Usage Access (100% Local)",
            subtitle = "Detects selected games locally"
        )
        if (onOpenPermissions != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(CircleShape)
                    .background(DevilSurfaceElevated)
                    .border(0.6.dp, SpecularHairline, CircleShape)
                    .devilSpringPress(onClick = onOpenPermissions),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Open Permissions Sheet",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary
                )
            }
        }
    }
}

@Composable
private fun DiagramPermRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(DevilSurfaceElevated)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = title, tint = TextPrimary, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = StatusOptimal, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun Step2SelectGamesDiagram() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(DevilBlack.copy(alpha = 0.5f))
            .border(0.6.dp, SpecularHairline, RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Game Launcher", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(BloodRed.copy(alpha = 0.22f))
                    .border(0.6.dp, BloodRed.copy(alpha = 0.7f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(14.dp))
                Text("Add Game", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            repeat(3) { idx ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(DevilSurfaceElevated)
                        .padding(vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SportsEsports,
                        contentDescription = null,
                        tint = if (idx == 0) BloodRed else TextPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = "Title ${idx + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun Step3SwipeHandleDiagram() {
    Canvas(
        modifier = Modifier
            .width(210.dp)
            .height(175.dp)
    ) {
        // Phone outline
        drawRoundRect(
            color = Color(0xFF1C1C1E),
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx())
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.22f),
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
            style = Stroke(width = 1.dp.toPx())
        )

        // Expanded Control Center preview card sliding inward from right
        val cardW = size.width * 0.62f
        val cardH = size.height * 0.72f
        val cardLeft = size.width - cardW - 14.dp.toPx()
        val cardTop = (size.height - cardH) / 2f
        drawRoundRect(
            color = Color(0xFF2C2C2E),
            topLeft = Offset(cardLeft, cardTop),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.16f),
            topLeft = Offset(cardLeft, cardTop),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
            style = Stroke(width = 0.8.dp.toPx())
        )

        // Glowing crimson blink-to-thin edge handle on right edge
        val handleW = 10.dp.toPx()
        val handleH = 44.dp.toPx()
        val handleX = size.width - handleW
        val handleY = size.height * 0.22f
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(CrimsonGlow, BloodRed)),
            topLeft = Offset(handleX, handleY),
            size = Size(handleW, handleH),
            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
        )

        // Swipe arrow indicator inward
        val arrowY = handleY + handleH / 2f
        drawLine(
            color = Color.White.copy(alpha = 0.85f),
            start = Offset(handleX - 6.dp.toPx(), arrowY),
            end = Offset(handleX - 28.dp.toPx(), arrowY),
            strokeWidth = 2.dp.toPx()
        )
    }
}
