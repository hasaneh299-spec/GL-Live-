package com.example.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import com.example.BuildConfig
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Pure, testable frequency-capping policy to guarantee interstitial ads remain
 * infrequent, respectful, and compliant with Google AdMob Better Ads guidelines.
 */
class InterstitialFrequencyGate(
    private val minActionsBeforeFirstAd: Int = DEFAULT_MIN_ACTIONS_BEFORE_FIRST_AD,
    private val minActionsBetweenAds: Int = DEFAULT_MIN_ACTIONS_BETWEEN_ADS,
    private val minIntervalMs: Long = DEFAULT_MIN_INTERVAL_MS,
    private val initialGracePeriodMs: Long = DEFAULT_INITIAL_GRACE_PERIOD_MS,
    private val maxAdsPerSession: Int = DEFAULT_MAX_ADS_PER_SESSION
) {
    private var sessionStartMs: Long = -1L
    private var lastShownMs: Long = -1L
    private var actionsSinceLastAd: Int = 0
    private var shownCountThisSession: Int = 0

    fun markSessionStarted(nowMs: Long) {
        if (sessionStartMs < 0L) {
            sessionStartMs = nowMs
        }
    }

    /**
     * Records a natural content transition and returns true if an interstitial
     * is permitted right now.
     */
    fun recordTransitionAndShouldShow(nowMs: Long, isAdReady: Boolean): Boolean {
        if (sessionStartMs < 0L) {
            sessionStartMs = nowMs
        }
        actionsSinceLastAd++
        if (shownCountThisSession >= maxAdsPerSession) return false
        if (nowMs - sessionStartMs < initialGracePeriodMs) return false
        val requiredActions = if (shownCountThisSession == 0) {
            minActionsBeforeFirstAd
        } else {
            minActionsBetweenAds
        }
        if (actionsSinceLastAd < requiredActions) return false
        if (lastShownMs >= 0L && nowMs - lastShownMs < minIntervalMs) return false
        return isAdReady
    }

    fun markAdShown(nowMs: Long) {
        lastShownMs = nowMs
        actionsSinceLastAd = 0
        shownCountThisSession++
    }

    fun reset() {
        sessionStartMs = -1L
        lastShownMs = -1L
        actionsSinceLastAd = 0
        shownCountThisSession = 0
    }

    companion object {
        const val DEFAULT_MIN_ACTIONS_BEFORE_FIRST_AD = 3
        const val DEFAULT_MIN_ACTIONS_BETWEEN_ADS = 4
        const val DEFAULT_MIN_INTERVAL_MS = 180_000L // 3 minutes
        const val DEFAULT_INITIAL_GRACE_PERIOD_MS = 45_000L // 45 seconds after launch
        const val DEFAULT_MAX_ADS_PER_SESSION = 3
    }
}

/**
 * Manages preloading, bounded retry backoff, and polite display of AdMob Interstitial ads
 * strictly on natural content transitions (never on launch, splash, back exit, or notifications).
 */
object InterstitialAdManager {
    private const val TAG = "InterstitialAdManager"
    private const val MAX_RETRY_ATTEMPTS = 3
    private val RETRY_DELAYS_MS = longArrayOf(30_000L, 60_000L, 120_000L)

    private val mainHandler = Handler(Looper.getMainLooper())
    private val isLoading = AtomicBoolean(false)
    private val isShowing = AtomicBoolean(false)
    private val gate = InterstitialFrequencyGate()

    @Volatile
    private var interstitialAd: InterstitialAd? = null
    private var retryAttempt = 0
    private var pendingRetryRunnable: Runnable? = null

    fun markSessionStarted() {
        gate.markSessionStarted(SystemClock.elapsedRealtime())
    }

    fun preload(context: Context) {
        val appContext = context.applicationContext
        if (!AdMobConfig.isInitialized.value) return
        if (!AdMobConsentManager.canRequestAdsNow(appContext)) return
        if (interstitialAd != null || !isLoading.compareAndSet(false, true)) return

        mainHandler.post {
            runCatching {
                val unitId = AdMobConfig.interstitialUnitId()
                InterstitialAd.load(
                    appContext,
                    unitId,
                    AdRequest.Builder().build(),
                    object : InterstitialAdLoadCallback() {
                        override fun onAdLoaded(ad: InterstitialAd) {
                            interstitialAd = ad
                            isLoading.set(false)
                            retryAttempt = 0
                            cancelPendingRetry()
                            if (BuildConfig.DEBUG) {
                                Log.d(TAG, "Interstitial loaded (unit=$unitId)")
                            }
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            interstitialAd = null
                            isLoading.set(false)
                            if (BuildConfig.DEBUG) {
                                Log.d(TAG, "Interstitial failed to load: ${error.code} - ${error.message}")
                            }
                            scheduleRetry(appContext)
                        }
                    }
                )
            }.onFailure { err ->
                interstitialAd = null
                isLoading.set(false)
                Log.w(TAG, "Interstitial load error: ${err.message}")
            }
        }
    }

    /**
     * Attempts to show a preloaded interstitial if consent, readiness, and strict
     * frequency caps allow it. Always invokes [onContinue] immediately if skipped
     * or once the ad closes/fails, ensuring navigation is never blocked.
     */
    fun showOnTransitionIfAllowed(
        activity: Activity?,
        onContinue: () -> Unit
    ) {
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            onContinue()
            return
        }
        val appContext = activity.applicationContext
        if (!AdMobConsentManager.canRequestAdsNow(appContext)) {
            onContinue()
            return
        }

        val currentAd = interstitialAd
        val nowMs = SystemClock.elapsedRealtime()
        val shouldShow = !isShowing.get() && gate.recordTransitionAndShouldShow(
            nowMs = nowMs,
            isAdReady = currentAd != null
        )

        if (!shouldShow || currentAd == null) {
            if (currentAd == null) {
                preload(appContext)
            }
            onContinue()
            return
        }

        if (!isShowing.compareAndSet(false, true)) {
            onContinue()
            return
        }

        interstitialAd = null
        val continued = AtomicBoolean(false)
        fun proceedOnce() {
            if (continued.compareAndSet(false, true)) {
                isShowing.set(false)
                onContinue()
            }
        }

        currentAd.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                gate.markAdShown(SystemClock.elapsedRealtime())
            }

            override fun onAdDismissedFullScreenContent() {
                proceedOnce()
                preload(appContext)
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "Interstitial failed to show: ${adError.code} - ${adError.message}")
                }
                proceedOnce()
                preload(appContext)
            }
        }

        runCatching {
            currentAd.show(activity)
        }.onFailure { err ->
            Log.w(TAG, "Interstitial show failed: ${err.message}")
            proceedOnce()
            preload(appContext)
        }
    }

    private fun scheduleRetry(appContext: Context) {
        if (retryAttempt >= MAX_RETRY_ATTEMPTS) return
        val delayMs = RETRY_DELAYS_MS[retryAttempt.coerceAtMost(RETRY_DELAYS_MS.lastIndex)]
        retryAttempt++
        cancelPendingRetry()
        val runnable = Runnable {
            pendingRetryRunnable = null
            preload(appContext)
        }
        pendingRetryRunnable = runnable
        mainHandler.postDelayed(runnable, delayMs)
    }

    private fun cancelPendingRetry() {
        pendingRetryRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingRetryRunnable = null
    }
}
