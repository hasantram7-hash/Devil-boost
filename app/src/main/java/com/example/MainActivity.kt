package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.model.OverlaySettings
import com.example.data.repository.DevilBoostRepository
import com.example.data.system.SoundAndHapticFeedback
import com.example.ui.navigation.DevilBoostNavGraph
import com.example.ui.theme.DevilBoostTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Main Activity hosting DevilBoost's adaptive Compose navigation shell starting on SplashScreen.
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

            DevilBoostTheme(glassOpacity = settings.glassOpacity) {
                DevilBoostNavGraph(
                    settings = settings,
                    feedback = feedback,
                    checkPermissions = { repository.checkPermissions() },
                    onSplashFinished = {
                        scope.launch { repository.markFirstLaunchCompleted() }
                    }
                )
            }
        }
    }
}
