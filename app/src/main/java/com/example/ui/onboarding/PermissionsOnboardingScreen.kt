package com.example.ui.onboarding

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.core.model.PermissionStatus
import com.example.ui.theme.BloodRed
import com.example.ui.theme.DevilBlack
import com.example.ui.theme.DevilGlassCard
import com.example.ui.theme.DevilSurface
import com.example.ui.theme.DevilSurfaceElevated
import com.example.ui.theme.SpecularHairline
import com.example.ui.theme.StatusOptimal
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.devilSpringPress

private enum class DisclosureKind {
    OVERLAY,
    USAGE_ACCESS
}

private data class IosPermissionRow(
    val id: String,
    val title: String,
    val detail: String,
    val icon: ImageVector,
    val granted: Boolean,
    val onAllow: () -> Unit
)

/**
 * Clean 1-screen Apple iOS-style Permission Sheet with grouped frosted rows.
 */
@Composable
fun PermissionsOnboardingScreen(
    checkPermissions: () -> PermissionStatus,
    onContinue: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var status by remember { mutableStateOf(checkPermissions()) }
    var pendingDisclosure by remember { mutableStateOf<DisclosureKind?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                status = checkPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { status = checkPermissions() }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { status = checkPermissions() }

    val rows = listOf(
        IosPermissionRow(
            id = "overlay",
            title = "Display Over Other Apps",
            detail = "Shows the user-triggered In-Game Control Center edge handle over selected games",
            icon = Icons.Default.Layers,
            granted = status.overlayGranted,
            onAllow = { pendingDisclosure = DisclosureKind.OVERLAY }
        ),
        IosPermissionRow(
            id = "usage",
            title = "Usage Access (Local Only)",
            detail = "Processed 100% on-device solely to detect when selected games open; never transmitted",
            icon = Icons.Default.QueryStats,
            granted = status.usageStatsGranted,
            onAllow = { pendingDisclosure = DisclosureKind.USAGE_ACCESS }
        ),
        IosPermissionRow(
            id = "dnd",
            title = "Focus Mode (DND)",
            detail = "Silences calls and notifications during gameplay",
            icon = Icons.Default.DoNotDisturbOn,
            granted = status.dndAccessGranted,
            onAllow = { openDndPolicySettings(context) }
        ),
        IosPermissionRow(
            id = "notifications",
            title = "Notifications",
            detail = "Keeps the foreground game handle service active",
            icon = Icons.Default.Notifications,
            granted = status.notificationsGranted,
            onAllow = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        ),
        IosPermissionRow(
            id = "mic",
            title = "Microphone",
            detail = "Optional voice audio during screen recording",
            icon = Icons.Default.Mic,
            granted = status.micGranted,
            onAllow = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) }
        ),
        IosPermissionRow(
            id = "write_settings",
            title = "Brightness Control",
            detail = "Allows adjusting display brightness from Control Center",
            icon = Icons.Default.Brightness6,
            granted = status.writeSettingsGranted,
            onAllow = { openWriteSettings(context) }
        )
    )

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
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(22.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("DEVIL", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = BloodRed)
                Text(" / ", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = BloodRed)
                Text("BOOST", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.permissions_title),
                style = MaterialTheme.typography.displayMedium,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.permissions_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(20.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                item {
                    DevilGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 22.dp
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            rows.forEachIndexed { idx, item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(DevilSurfaceElevated),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = item.title,
                                            tint = if (item.granted) StatusOptimal else TextPrimary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = item.detail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }

                                    if (item.granted) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Allowed",
                                            tint = StatusOptimal,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(DevilSurfaceElevated)
                                                .border(0.6.dp, SpecularHairline, CircleShape)
                                                .devilSpringPress(onClick = item.onAllow)
                                                .padding(horizontal = 14.dp, vertical = 7.dp)
                                                .testTag("grant_${item.id}_button")
                                        ) {
                                            Text(
                                                text = stringResource(R.string.permissions_grant),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = TextPrimary
                                            )
                                        }
                                    }
                                }
                                if (idx < rows.lastIndex) {
                                    HorizontalDivider(
                                        color = Color.White.copy(alpha = 0.08f),
                                        thickness = 0.6.dp,
                                        modifier = Modifier.padding(start = 64.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
                    .height(52.dp)
                    .clip(CircleShape)
                    .background(TextPrimary)
                    .devilSpringPress(onClick = onContinue)
                    .testTag("permissions_continue_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.permissions_continue),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = DevilBlack
                )
            }
        }
    }

    pendingDisclosure?.let { kind ->
        ProminentDisclosureDialog(
            kind = kind,
            onDismiss = { pendingDisclosure = null },
            onConfirm = {
                pendingDisclosure = null
                when (kind) {
                    DisclosureKind.OVERLAY -> openOverlaySettings(context)
                    DisclosureKind.USAGE_ACCESS -> openUsageAccessSettings(context)
                }
            }
        )
    }
}

@Composable
private fun ProminentDisclosureDialog(
    kind: DisclosureKind,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val isUsage = kind == DisclosureKind.USAGE_ACCESS
    val title = if (isUsage) "Usage Access Disclosure" else "Display Overlay Disclosure"
    val icon = if (isUsage) Icons.Default.QueryStats else Icons.Default.Layers
    val body = if (isUsage) {
        "DevilBoost requests Usage Access (PACKAGE_USAGE_STATS) solely to detect when a game you selected in the Game Launcher enters the foreground, so the In-Game Control Center side handle can appear automatically.\n\nAll app detection runs 100% locally on your device. DevilBoost does not collect, store externally, or transmit your app usage history."
    } else {
        "DevilBoost requests Display Over Other Apps (SYSTEM_ALERT_WINDOW) solely to render the user-triggered side edge handle, slide-out In-Game Control Center, and optional reticle while a selected game is open.\n\nOverlay rendering runs locally on-device and never covers system permission dialogs or injects ads."
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(DevilSurface)
                .border(0.6.dp, SpecularHairline, RoundedCornerShape(26.dp))
                .padding(20.dp)
                .testTag("prominent_disclosure_dialog"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(DevilSurfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = BloodRed,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
            }

            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(DevilSurfaceElevated)
                        .border(0.6.dp, SpecularHairline, CircleShape)
                        .devilSpringPress(onClick = onDismiss)
                        .testTag("disclosure_cancel_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(TextPrimary)
                        .devilSpringPress(onClick = onConfirm)
                        .testTag("disclosure_confirm_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Continue",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = DevilBlack
                    )
                }
            }
        }
    }
}

fun openOverlaySettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

fun openUsageAccessSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

fun openDndPolicySettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

fun openWriteSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(
                Settings.ACTION_MANAGE_WRITE_SETTINGS,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
