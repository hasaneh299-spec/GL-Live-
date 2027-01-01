package com.example.ui.components

import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.ads.AdMobConfig
import com.example.ads.AdMobConsentManager
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import kotlinx.coroutines.delay

private val BANNER_RETRY_DELAYS_MS = longArrayOf(30_000L, 60_000L, 120_000L)
private const val BANNER_MAX_RETRIES = 3

@Composable
fun AdMobBanner(
    modifier: Modifier = Modifier,
    adUnitId: String = AdMobConfig.bannerUnitId()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isAdsReady by AdMobConfig.isInitialized.collectAsStateWithLifecycle()
    val canRequestAds by AdMobConsentManager.canRequestAds.collectAsStateWithLifecycle()
    var isAdLoaded by remember(adUnitId) { mutableStateOf(false) }
    var hasRequestedLoad by remember(adUnitId) { mutableStateOf(false) }
    var retryAttempt by remember(adUnitId) { mutableIntStateOf(0) }
    var retryTrigger by remember(adUnitId) { mutableIntStateOf(0) }

    val adView = remember(context, adUnitId) {
        AdView(context).apply {
            setAdSize(AdSize.BANNER)
            this.adUnitId = adUnitId
            adListener = object : AdListener() {
                override fun onAdLoaded() {
                    isAdLoaded = true
                    retryAttempt = 0
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    isAdLoaded = false
                    if (BuildConfig.DEBUG) {
                        Log.d("AdMobBanner", "Banner failed to load: ${error.code} - ${error.message}")
                    }
                    if (retryAttempt < BANNER_MAX_RETRIES) {
                        retryAttempt += 1
                        retryTrigger += 1
                    }
                }
            }
        }
    }

    LaunchedEffect(isAdsReady, canRequestAds, adView) {
        if (isAdsReady && canRequestAds && !hasRequestedLoad) {
            hasRequestedLoad = true
            adView.loadAd(AdRequest.Builder().build())
        }
    }

    LaunchedEffect(retryTrigger, isAdsReady, canRequestAds, adView) {
        if (retryTrigger > 0 && isAdsReady && canRequestAds && !isAdLoaded) {
            val delayIndex = (retryTrigger - 1).coerceIn(0, BANNER_RETRY_DELAYS_MS.lastIndex)
            delay(BANNER_RETRY_DELAYS_MS[delayIndex])
            adView.loadAd(AdRequest.Builder().build())
        }
    }

    DisposableEffect(lifecycleOwner, adView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> adView.pause()
                Lifecycle.Event.ON_RESUME -> adView.resume()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            adView.destroy()
        }
    }

    // Keep the AdView mounted so it can load asynchronously, expanding only once loaded
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .testTag("admob_banner_container"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedVisibility(
            visible = isAdLoaded,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
        }
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            AndroidView(factory = { adView })
        }
    }
}
