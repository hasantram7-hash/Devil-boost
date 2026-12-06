package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.model.OverlaySettings
import com.example.data.repository.DevilBoostRepository
import com.example.data.system.SoundAndHapticFeedback
import com.example.ui.navigation.DevilBoostNavGraph
import com.example.ui.onboarding.HowToUseGuideScreen
import com.example.ui.onboarding.PermissionsOnboardingScreen
import com.example.ui.splash.SplashScreen
import com.example.ui.theme.DevilBlack
import com.example.ui.theme.DevilBoostTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

private enum class LaunchStage {
    LOADING,
    SPLASH,
    GUIDE,
    ONBOARDING,
    MAIN
}

/**
 * Main Activity hosting DevilBoost's splash sequence, permissions onboarding, and adaptive Compose shell.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var repository: DevilBoostRepository
    @Inject lateinit var feedback: SoundAndHapticFeedback

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            val settings by repository.settingsFlow.collectAsStateWithLifecycle(
                initialValue = OverlaySettings()
            )
            val scope = rememberCoroutineScope()
            var stage by remember { mutableStateOf(LaunchStage.LOADING) }
            var initialFirstLaunch by remember { mutableStateOf(true) }
            var initialSoundEnabled by remember { mutableStateOf(true) }
            var initialHapticsEnabled by remember { mutableStateOf(true) }
            var initialGuideDone by remember { mutableStateOf(false) }
            var initialOnboardingDone by remember { mutableStateOf(false) }

            LaunchedEffect(Unit) {
                val snapshot = repository.settingsFlow.first()
                initialFirstLaunch = !snapshot.firstLaunchCompleted
                initialSoundEnabled = snapshot.soundEnabled
                initialHapticsEnabled = snapshot.hapticsEnabled
                initialGuideDone = snapshot.guideCompleted
                initialOnboardingDone = snapshot.onboardingCompleted
                stage = LaunchStage.SPLASH
            }

            DevilBoostTheme(glassOpacity = settings.glassOpacity) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(DevilBlack)
                ) {
                    Crossfade(
                        targetState = stage,
                        animationSpec = tween(durationMillis = 360),
                        label = "root_stage_transition"
                    ) { currentStage ->
                        when (currentStage) {
                            LaunchStage.LOADING -> {
                                Box(modifier = Modifier.fillMaxSize().background(DevilBlack))
                            }
                            LaunchStage.SPLASH -> {
                                SplashScreen(
                                    isFirstLaunch = initialFirstLaunch,
                                    soundEnabled = initialSoundEnabled,
                                    hapticsEnabled = initialHapticsEnabled,
                                    feedback = feedback,
                                    onFinished = {
                                        scope.launch { repository.markFirstLaunchCompleted() }
                                        stage = when {
                                            !initialGuideDone -> LaunchStage.GUIDE
                                            !initialOnboardingDone -> LaunchStage.ONBOARDING
                                            else -> LaunchStage.MAIN
                                        }
                                    }
                                )
                            }
                            LaunchStage.GUIDE -> {
                                HowToUseGuideScreen(
                                    onDone = {
                                        scope.launch { repository.markGuideCompleted() }
                                        stage = if (initialOnboardingDone) {
                                            LaunchStage.MAIN
                                        } else {
                                            LaunchStage.ONBOARDING
                                        }
                                    }
                                )
                            }
                            LaunchStage.ONBOARDING -> {
                                PermissionsOnboardingScreen(
                                    checkPermissions = { repository.checkPermissions() },
                                    onContinue = {
                                        scope.launch { repository.markOnboardingCompleted() }
                                        stage = LaunchStage.MAIN
                                    }
                                )
                            }
                            LaunchStage.MAIN -> {
                                DevilBoostNavGraph(
                                    checkPermissions = { repository.checkPermissions() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
