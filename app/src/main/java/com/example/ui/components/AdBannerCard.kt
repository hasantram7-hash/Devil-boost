package com.example.ui.components

import android.graphics.Color
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.DevilGlassCard
import com.example.ui.theme.TextMuted
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError

private const val ADMOB_BANNER_UNIT_ID = "ca-app-pub-1352153538954102/7136905240"

/**
 * Non-intrusive adaptive AdMob Banner placed at the bottom of scroll content
 * (never over games, splash, or action controls). Auto-collapses if offline or unfilled.
 */
@Composable
fun AdBannerCard(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var adFailed by remember { mutableStateOf(false) }
    var adLoaded by remember { mutableStateOf(false) }

    AnimatedVisibility(
        visible = !adFailed,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        DevilGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admob_banner_card"),
            cornerRadius = 18.dp
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                val widthDp = maxWidth.value.toInt().coerceAtLeast(320)
                val adaptiveSize = remember(widthDp) {
                    AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp)
                }

                val adView = remember(widthDp) {
                    AdView(context).apply {
                        adUnitId = ADMOB_BANNER_UNIT_ID
                        setAdSize(adaptiveSize)
                        setBackgroundColor(Color.TRANSPARENT)
                        adListener = object : AdListener() {
                            override fun onAdLoaded() {
                                adLoaded = true
                                adFailed = false
                            }

                            override fun onAdFailedToLoad(error: LoadAdError) {
                                adLoaded = false
                                adFailed = true
                            }
                        }
                        loadAd(AdRequest.Builder().build())
                    }
                }

                DisposableEffect(lifecycleOwner, adView) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_RESUME -> adView.resume()
                            Lifecycle.Event.ON_PAUSE -> adView.pause()
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                        adView.destroy()
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (adLoaded) {
                        Text(
                            text = "SPONSORED",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                letterSpacing = 1.sp
                            ),
                            color = TextMuted,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                    AndroidView(
                        factory = { adView },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
