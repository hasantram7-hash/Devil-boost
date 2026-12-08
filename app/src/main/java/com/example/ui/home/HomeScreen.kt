package com.example.ui.home

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.model.BoostResult
import com.example.core.model.CrosshairStyle
import com.example.core.model.DeviceStats
import com.example.core.model.GameApp
import com.example.core.model.PerformanceMode
import com.example.ui.components.AdBannerCard
import com.example.ui.components.DevilCyberVisorEmblem
import com.example.ui.theme.BloodRed
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.DevilBlack
import com.example.ui.theme.DevilGlassCard
import com.example.ui.theme.DevilIosSegmentedControl
import com.example.ui.theme.DevilIosSwitch
import com.example.ui.theme.DevilSurface
import com.example.ui.theme.DevilSurfaceElevated
import com.example.ui.theme.SpecularHairline
import com.example.ui.theme.StatusOptimal
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.devilSpringPress
import com.example.ui.theme.tnum
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenPermissions: () -> Unit,
    onOpenGuide: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    var showAddGameSheet by remember { mutableStateOf(false) }
    var editingGame by remember { mutableStateOf<GameApp?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissionsAndGames()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val corePermissionsReady = state.permissions.overlayGranted && state.permissions.usageStatsGranted

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Header: DEVIL / BOOST on left, compact Guide + Access/Permissions pills on right
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DevilCyberVisorEmblem(size = 24.dp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "DEVIL",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp
                                ),
                                color = TextPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = " / ",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = BloodRed,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = "BOOST",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp
                                ),
                                color = TextPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(DevilSurface.copy(alpha = 0.78f))
                                .border(0.6.dp, SpecularHairline, CircleShape)
                                .devilSpringPress(onClick = onOpenGuide)
                                .padding(horizontal = 9.dp, vertical = 6.dp)
                                .testTag("home_guide_pill"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                contentDescription = "How to Use Guide",
                                tint = TextPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Guide",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(DevilSurface.copy(alpha = 0.78f))
                                .border(0.6.dp, SpecularHairline, CircleShape)
                                .devilSpringPress(onClick = onOpenPermissions)
                                .padding(horizontal = 9.dp, vertical = 6.dp)
                                .testTag("permission_status_pill"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (corePermissionsReady) StatusOptimal else StatusWarning)
                            )
                            Text(
                                text = if (corePermissionsReady) "Access" else "Permissions",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            if (state.statusMessage != null) {
                item {
                    DevilGlassCard(
                        cornerRadius = 18.dp,
                        onClick = { viewModel.clearStatusMessage() }
                    ) {
                        Text(
                            text = state.statusMessage!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
            }

            // 3-Column Hero Telemetry & Boost Layout
            item {
                HeroTelemetryAndBoostSection(
                    isBoosting = state.isBoosting,
                    stats = state.stats,
                    lastResult = state.lastBoostResult,
                    onBoost = { viewModel.runBoost() }
                )
            }

            // In-Game Side Edge Handle Activation Card
            item {
                DevilGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    if (!corePermissionsReady) onOpenPermissions()
                                }
                        ) {
                            Text(
                                text = "In-Game Control Center",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = if (settings.overlayServiceEnabled) {
                                    "Side edge handle active on ${settings.handleSide.label.lowercase()} in games"
                                } else if (corePermissionsReady) {
                                    "Show curved side edge handle inside selected games"
                                } else {
                                    "Tap Permissions above to grant overlay and local usage access"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(DevilSurfaceElevated)
                                    .border(0.6.dp, SpecularHairline, CircleShape)
                                    .devilSpringPress { viewModel.previewOverlayHud() }
                                    .testTag("preview_hud_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Visibility,
                                    contentDescription = "Preview Control Center",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            DevilIosSwitch(
                                checked = settings.overlayServiceEnabled,
                                onCheckedChange = { viewModel.toggleOverlayService(it) },
                                modifier = Modifier.testTag("overlay_service_switch")
                            )
                        }
                    }
                }
            }

            // Selected Games Header + "+ Add Game" Pill
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.home_launcher_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )

                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(DevilSurface.copy(alpha = 0.8f))
                            .border(0.6.dp, SpecularHairline, CircleShape)
                            .devilSpringPress {
                                viewModel.loadAddableApps()
                                showAddGameSheet = true
                            }
                            .padding(horizontal = 13.dp, vertical = 7.dp)
                            .testTag("add_game_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add Game",
                            tint = TextPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = stringResource(R.string.home_add_game),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                    }
                }
            }

            if (state.games.isEmpty() && !state.isLoadingGames) {
                item {
                    DevilGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.SportsEsports,
                                contentDescription = "No games",
                                tint = TextSecondary,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No Games Selected",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tap + Add Game to add installed titles for auto-boost and in-game controls.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                // Clean 3-Column iOS App-Icon Grid
                val rows = state.games.chunked(3)
                items(rows) { rowGames ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowGames.forEach { game ->
                            IosGameIconTile(
                                game = game,
                                onLaunch = { viewModel.launchGame(game) },
                                onLongPress = { editingGame = game },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(3 - rowGames.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Non-intrusive bottom banner (well clear of games, Boost, and bottom nav pill)
            item {
                AdBannerCard(modifier = Modifier.padding(top = 6.dp))
            }
        }
    }

    // Add Game Modal Sheet
    if (showAddGameSheet) {
        var searchQuery by remember { mutableStateOf("") }
        val filtered = remember(state.addableApps, searchQuery) {
            if (searchQuery.isBlank()) state.addableApps
            else state.addableApps.filter {
                it.appName.contains(searchQuery, ignoreCase = true) ||
                    it.packageName.contains(searchQuery, ignoreCase = true)
            }
        }
        ModalBottomSheet(
            onDismissRequest = { showAddGameSheet = false },
            containerColor = DevilSurface,
            contentColor = TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = "Add Game or App",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search installed apps") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.White.copy(alpha = 0.35f),
                        unfocusedBorderColor = SpecularHairline,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(1),
                    modifier = Modifier.height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(DevilSurfaceElevated)
                                .clickable {
                                    viewModel.addCustomGame(app)
                                    showAddGameSheet = false
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AppDrawableIcon(drawable = app.icon, name = app.appName, size = 36)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.appName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = app.packageName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(Icons.Default.Add, contentDescription = "Add", tint = TextPrimary)
                        }
                    }
                }
            }
        }
    }

    // Long-Press Per-Game Settings Sheet
    editingGame?.let { game ->
        var autoBoost by remember(game) { mutableStateOf(game.autoBoostOnLaunch) }
        var dnd by remember(game) { mutableStateOf(game.dndEnabled) }
        var panel by remember(game) { mutableStateOf(game.panelEnabled) }
        var mode by remember(game) { mutableStateOf(game.performanceMode) }
        var rotLock by remember(game) { mutableStateOf(game.orientationLock) }
        var crosshairEnabled by remember(game) { mutableStateOf(game.crosshairEnabled) }
        var sensNotes by remember(game) { mutableStateOf(game.sensitivityNotes) }

        ModalBottomSheet(
            onDismissRequest = { editingGame = null },
            containerColor = DevilSurface,
            contentColor = TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AppDrawableIcon(drawable = game.icon, name = game.appName, size = 44)
                        Column {
                            Text(game.appName, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                            Text("Game Settings", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                    IconButton(onClick = {
                        viewModel.removeGame(game)
                        editingGame = null
                    }) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Remove game", tint = TextSecondary)
                    }
                }

                DevilIosSegmentedControl(
                    items = PerformanceMode.entries,
                    selectedItem = mode,
                    labelFor = { it.label },
                    onSelect = { mode = it },
                    modifier = Modifier.fillMaxWidth()
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(DevilSurfaceElevated)
                        .border(0.6.dp, SpecularHairline, RoundedCornerShape(18.dp))
                ) {
                    SheetSwitchRow("Auto-Clean on Launch", autoBoost) { autoBoost = it }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 0.6.dp)
                    SheetSwitchRow("In-Game Edge Handle", panel) { panel = it }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 0.6.dp)
                    SheetSwitchRow("Focus Mode (DND)", dnd) { dnd = it }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 0.6.dp)
                    SheetSwitchRow("Lock Screen Rotation", rotLock) { rotLock = it }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 0.6.dp)
                    SheetSwitchRow("Pro Crosshair", crosshairEnabled) { crosshairEnabled = it }
                }

                OutlinedTextField(
                    value = sensNotes,
                    onValueChange = { sensNotes = it },
                    label = { Text("Gyro & Sensitivity Notes") },
                    placeholder = { Text("e.g. Gyro 320%, ADS 95%, 4-finger claw") },
                    maxLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.White.copy(alpha = 0.35f),
                        unfocusedBorderColor = SpecularHairline,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(CircleShape)
                        .background(TextPrimary)
                        .devilSpringPress {
                            viewModel.saveQuickProfile(
                                game = game,
                                autoBoostOnLaunch = autoBoost,
                                dndEnabled = dnd,
                                panelEnabled = panel,
                                mode = mode,
                                orientationLock = rotLock,
                                crosshairEnabled = crosshairEnabled,
                                crosshairStyle = game.crosshairStyle,
                                sensitivityNotes = sensNotes
                            )
                            editingGame = null
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Save",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = DevilBlack
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroTelemetryAndBoostSection(
    isBoosting: Boolean,
    stats: DeviceStats,
    lastResult: BoostResult?,
    onBoost: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "boost_ring")
    val ringRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isBoosting) 650 else 5000, easing = LinearEasing)
        ),
        label = "ring_rot"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.50f,
        targetValue = 0.96f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_pulse"
    )

    val usedGb = stats.usedRamMb / 1024f
    val totalGb = stats.totalRamMb / 1024f
    val thermalWarn = stats.batteryTempCelsius >= 42f

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Left Column: RAM & Storage Dark Glass Cards
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HeroStatGlassCard(
                icon = Icons.Default.Memory,
                title = "RAM",
                value = String.format(Locale.US, "%.1f GB", usedGb),
                subValue = String.format(Locale.US, "/ %.0f GB", totalGb),
                accentTint = BloodRed,
                modifier = Modifier.fillMaxWidth()
            )
            HeroStatGlassCard(
                icon = Icons.Default.Storage,
                title = "Storage",
                value = "${stats.usedStoragePercent}%",
                subValue = String.format(Locale.US, "%.0f GB free", stats.freeStorageGb),
                accentTint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Center Column: Double Crimson Ring + Dark Glass Halo BOOST Button + Freed Memory Readout
        Column(
            modifier = Modifier.weight(1.22f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(134.dp)
                    .devilSpringPress(enabled = !isBoosting, strongHaptic = true, onClick = onBoost)
                    .testTag("hero_boost_button"),
                contentAlignment = Alignment.Center
            ) {
                // Dark glass halo & glowing double crimson ring (#E5101D)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val outerRadius = (size.minDimension / 2f) - 3.dp.toPx()
                    val innerRadius = outerRadius - 9.dp.toPx()

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                BloodRed.copy(alpha = 0.28f * pulseAlpha),
                                BloodRed.copy(alpha = 0.08f * pulseAlpha),
                                Color.Transparent
                            )
                        ),
                        radius = size.minDimension / 2f
                    )

                    // Outer crimson ring
                    drawCircle(
                        color = BloodRed.copy(alpha = 0.30f),
                        radius = outerRadius,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(
                                Color.Transparent,
                                BloodRed.copy(alpha = pulseAlpha),
                                CrimsonGlow
                            )
                        ),
                        startAngle = ringRotation,
                        sweepAngle = 250f,
                        useCenter = false,
                        topLeft = androidx.compose.ui.geometry.Offset(
                            center.x - outerRadius,
                            center.y - outerRadius
                        ),
                        size = androidx.compose.ui.geometry.Size(outerRadius * 2, outerRadius * 2),
                        style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Inner counter-rotating crimson ring
                    drawCircle(
                        color = BloodRed.copy(alpha = 0.24f),
                        radius = innerRadius,
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(
                                CrimsonGlow.copy(alpha = 0.9f),
                                BloodRed.copy(alpha = 0.75f * pulseAlpha),
                                Color.Transparent
                            )
                        ),
                        startAngle = -ringRotation * 1.25f,
                        sweepAngle = 210f,
                        useCenter = false,
                        topLeft = androidx.compose.ui.geometry.Offset(
                            center.x - innerRadius,
                            center.y - innerRadius
                        ),
                        size = androidx.compose.ui.geometry.Size(innerRadius * 2, innerRadius * 2),
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Dark glass halo inner button
                Box(
                    modifier = Modifier
                        .size(102.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF241015),
                                    DevilSurfaceElevated.copy(alpha = 0.94f)
                                )
                            )
                        )
                        .border(0.8.dp, BloodRed.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = "Boost",
                            tint = BloodRed,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = if (isBoosting) "CLEANING" else "BOOST",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp
                            ),
                            color = TextPrimary
                        )
                    }
                }
            }

            val freedLabel = when {
                isBoosting -> "Freeing background RAM..."
                lastResult != null -> if (lastResult.freedRamMb >= 1024L) {
                    String.format(Locale.US, "%.1f GB RAM Freed", lastResult.freedRamMb / 1024f)
                } else {
                    "${lastResult.freedRamMb} MB RAM Freed"
                }
                else -> String.format(Locale.US, "%.1f GB Available", stats.availableRamMb / 1024f)
            }
            Text(
                text = freedLabel,
                style = MaterialTheme.typography.labelSmall.tnum(),
                color = if (lastResult != null && !isBoosting) StatusOptimal else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("boost_freed_label")
            )
        }

        // Right Column: Temp & Battery Dark Glass Cards
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HeroStatGlassCard(
                icon = Icons.Default.Thermostat,
                title = "Temp",
                value = String.format(Locale.US, "%.1f°C", stats.batteryTempCelsius),
                subValue = if (thermalWarn) "Warm" else "Optimal",
                accentTint = if (thermalWarn) StatusWarning else BloodRed,
                valueColor = if (thermalWarn) StatusWarning else TextPrimary,
                modifier = Modifier.fillMaxWidth()
            )
            HeroStatGlassCard(
                icon = if (stats.isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryFull,
                title = "Battery",
                value = "${stats.batteryLevelPercent}%",
                subValue = if (stats.isCharging) "Charging" else "Discharging",
                accentTint = if (stats.isCharging) StatusOptimal else Color.White.copy(alpha = 0.85f),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun HeroStatGlassCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    value: String,
    subValue: String,
    accentTint: Color,
    valueColor: Color = TextPrimary,
    modifier: Modifier = Modifier
) {
    DevilGlassCard(
        modifier = modifier,
        cornerRadius = 18.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentTint,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold).tnum(),
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subValue,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp).tnum(),
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun IosGameIconTile(
    game: GameApp,
    onLaunch: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = game.panelEnabled
    val cardShape = RoundedCornerShape(18.dp)
    DevilGlassCard(
        modifier = modifier
            .clip(cardShape)
            .border(
                width = if (active) 0.9.dp else 0.6.dp,
                color = if (active) BloodRed.copy(alpha = 0.45f) else SpecularHairline,
                shape = cardShape
            )
            .combinedClickable(
                onClick = onLaunch,
                onLongClick = onLongPress
            )
            .testTag("game_tile_${game.packageName}"),
        cornerRadius = 18.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 13.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppDrawableIcon(drawable = game.icon, name = game.appName, size = 54)
            Text(
                text = game.appName,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SheetSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
        DevilIosSwitch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun AppDrawableIcon(drawable: Drawable?, name: String, size: Int = 44) {
    val bitmap = remember(drawable) { drawable?.toSafeBitmap() }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = name,
            modifier = Modifier
                .size(size.dp)
                .clip(RoundedCornerShape((size * 0.24f).dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(size.dp)
                .clip(RoundedCornerShape((size * 0.24f).dp))
                .background(DevilSurfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.SportsEsports, contentDescription = name, tint = TextSecondary)
        }
    }
}

private fun Drawable.toSafeBitmap(): Bitmap? {
    if (this is BitmapDrawable && bitmap != null) return bitmap
    val w = intrinsicWidth.coerceAtLeast(64).coerceAtMost(192)
    val h = intrinsicHeight.coerceAtLeast(64).coerceAtMost(192)
    return runCatching {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        setBounds(0, 0, canvas.width, canvas.height)
        draw(canvas)
        bmp
    }.getOrNull()
}
