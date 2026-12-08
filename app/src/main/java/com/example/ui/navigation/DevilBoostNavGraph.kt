package com.example.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.core.model.OverlaySettings
import com.example.core.model.PermissionStatus
import com.example.data.system.SoundAndHapticFeedback
import com.example.ui.gallery.RecorderGalleryScreen
import com.example.ui.home.HomeScreen
import com.example.ui.onboarding.HowToUseGuideScreen
import com.example.ui.onboarding.PermissionsOnboardingScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.splash.SplashScreen
import com.example.ui.theme.BloodRed
import com.example.ui.theme.DevilBlack
import com.example.ui.theme.DevilSurface
import com.example.ui.theme.LocalGlassOpacity
import com.example.ui.theme.LocalHazeState
import com.example.ui.theme.SpecularHairline
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild
import kotlinx.serialization.Serializable

@Serializable object SplashRoute
@Serializable object GamesRoute
@Serializable object ClipsRoute
@Serializable object SettingsRoute
@Serializable object PermissionsRoute
@Serializable object GuideRoute

private data class PillTab<T : Any>(
    val route: T,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

/**
 * Navigation shell starting on SplashRoute every time the app opens, transitioning smoothly to
 * HomeScreen (GamesRoute) with a floating translucent iOS pill switcher across Games, Clips, and Settings.
 */
@Composable
fun DevilBoostNavGraph(
    settings: OverlaySettings,
    feedback: SoundAndHapticFeedback,
    checkPermissions: () -> PermissionStatus,
    onSplashFinished: () -> Unit
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val hazeState = remember { HazeState() }
    val glassOpacity = LocalGlassOpacity.current

    val tabs = listOf(
        PillTab(GamesRoute, R.string.nav_games, Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports, "nav_games"),
        PillTab(ClipsRoute, R.string.nav_clips, Icons.Filled.PhotoLibrary, Icons.Outlined.PhotoLibrary, "nav_clips"),
        PillTab(SettingsRoute, R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
    )

    val hideNavChrome = currentDestination == null ||
        currentDestination.hasRoute<SplashRoute>() ||
        currentDestination.hasRoute<PermissionsRoute>() ||
        currentDestination.hasRoute<GuideRoute>()

    fun navigateTab(route: Any) {
        navController.navigate(route) {
            popUpTo<GamesRoute> {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(DevilBlack)
    ) {
        val useRail = maxWidth >= 600.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .haze(state = hazeState)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF141418),
                            DevilBlack
                        ),
                        center = Offset(500f, 320f),
                        radius = 1200f
                    )
                )
        )

        CompositionLocalProvider(LocalHazeState provides hazeState) {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useRail && !hideNavChrome) {
                            NavigationRail(
                                containerColor = DevilSurface.copy(alpha = glassOpacity),
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .statusBarsPadding()
                            ) {
                                tabs.forEach { tab ->
                                    val selected = currentDestination?.hierarchy?.any {
                                        it.hasRoute(tab.route::class)
                                    } == true
                                    val label = stringResource(tab.labelRes)
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateTab(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = label
                                            )
                                        },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = TextPrimary,
                                            selectedTextColor = TextPrimary,
                                            indicatorColor = BloodRed.copy(alpha = 0.25f),
                                            unselectedIconColor = TextMuted,
                                            unselectedTextColor = TextMuted
                                        ),
                                        modifier = Modifier.testTag(tab.tag)
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = SplashRoute,
                                enterTransition = { fadeIn(tween(260)) },
                                exitTransition = { fadeOut(tween(220)) }
                            ) {
                                composable<SplashRoute> {
                                    SplashScreen(
                                        soundEnabled = settings.soundEnabled,
                                        hapticsEnabled = settings.hapticsEnabled,
                                        feedback = feedback,
                                        onFinished = {
                                            onSplashFinished()
                                            navController.navigate(GamesRoute) {
                                                popUpTo<SplashRoute> { inclusive = true }
                                            }
                                        }
                                    )
                                }
                                composable<GamesRoute> {
                                    HomeScreen(
                                        onOpenPermissions = { navController.navigate(PermissionsRoute) },
                                        onOpenGuide = { navController.navigate(GuideRoute) }
                                    )
                                }
                                composable<ClipsRoute> {
                                    RecorderGalleryScreen()
                                }
                                composable<SettingsRoute> {
                                    SettingsScreen(
                                        onOpenPermissions = { navController.navigate(PermissionsRoute) }
                                    )
                                }
                                composable<PermissionsRoute> {
                                    PermissionsOnboardingScreen(
                                        checkPermissions = checkPermissions,
                                        onContinue = { navController.popBackStack() }
                                    )
                                }
                                composable<GuideRoute> {
                                    HowToUseGuideScreen(
                                        onOpenPermissions = { navController.navigate(PermissionsRoute) },
                                        onDone = { navController.popBackStack() }
                                    )
                                }
                            }
                        }
                    }

                    // Minimal Floating iOS Glass Pill Switcher at Bottom (3 Tabs: Games, Clips, Settings)
                    if (!useRail && !hideNavChrome) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(bottom = 14.dp, start = 16.dp, end = 16.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .hazeChild(
                                        state = hazeState,
                                        style = HazeStyle(
                                            backgroundColor = DevilSurface.copy(alpha = 0.78f),
                                            tint = HazeTint(DevilSurface.copy(alpha = 0.65f)),
                                            blurRadius = 24.dp,
                                            noiseFactor = 0.02f
                                        )
                                    )
                                    .border(0.6.dp, SpecularHairline, CircleShape)
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                tabs.forEach { tab ->
                                    val selected = currentDestination?.hierarchy?.any {
                                        it.hasRoute(tab.route::class)
                                    } == true
                                    val label = stringResource(tab.labelRes)
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(
                                                if (selected) Color.White.copy(alpha = 0.14f)
                                                else Color.Transparent
                                            )
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null
                                            ) { navigateTab(tab.route) }
                                            .padding(horizontal = 12.dp, vertical = 9.dp)
                                            .testTag(tab.tag),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = label,
                                            tint = if (selected) TextPrimary else TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                            ),
                                            color = if (selected) TextPrimary else TextSecondary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
