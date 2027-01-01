package com.example.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

object AdMobConfig {
    private const val TAG = "AdMobConfig"
    private const val PREFS_NAME = "gl_live_admob_prefs"
    private const val KEY_TEST_DEVICE_IDS = "test_device_ids"

    /** Real AdMob App ID configured in AndroidManifest.xml */
    const val APP_ID: String = "ca-app-pub-8578270421229564~8880566447"

    /** Production AdMob Banner ad unit ID */
    const val RELEASE_BANNER_UNIT_ID: String = "ca-app-pub-8578270421229564/5383797268"

    /** Production AdMob Interstitial ad unit ID */
    const val RELEASE_INTERSTITIAL_UNIT_ID: String = "ca-app-pub-8578270421229564/2729713760"

    private val initialized = AtomicBoolean(false)
    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()
    private val initScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun bannerUnitId(): String = BuildConfig.ADMOB_BANNER_UNIT_ID

    fun interstitialUnitId(): String = BuildConfig.ADMOB_INTERSTITIAL_UNIT_ID

    fun isReleaseUnitActive(): Boolean = BuildConfig.USE_REAL_ADS && !BuildConfig.DEBUG

    fun getTestDeviceIds(context: Context): List<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_TEST_DEVICE_IDS, "").orEmpty()
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        return if (isReleaseUnitActive()) {
            saved.distinct()
        } else {
            (listOf(AdRequest.DEVICE_ID_EMULATOR) + saved).distinct()
        }
    }

    fun saveTestDeviceIds(context: Context, rawCommaSeparated: String) {
        val normalized = rawCommaSeparated
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString(",")
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TEST_DEVICE_IDS, normalized)
            .apply()
        configureTestDevices(context)
    }

    fun configureTestDevices(context: Context) {
        runCatching {
            val testIds = getTestDeviceIds(context.applicationContext)
            if (isReleaseUnitActive() && testIds.isEmpty()) {
                val requestConfig = RequestConfiguration.Builder()
                    .setTestDeviceIds(emptyList())
                    .build()
                MobileAds.setRequestConfiguration(requestConfig)
                return@runCatching
            }
            val requestConfig = RequestConfiguration.Builder()
                .setTestDeviceIds(testIds)
                .build()
            MobileAds.setRequestConfiguration(requestConfig)
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "AdMob test device IDs configured (${testIds.size})")
            }
        }.onFailure { err ->
            Log.w(TAG, "Failed to apply test device config: ${err.message}")
        }
    }

    /**
     * Gathers user consent via Google UMP and initializes MobileAds once consent permits.
     * Returning users with stored consent initialize immediately while consent refreshes.
     */
    fun initializeWithConsent(activity: Activity) {
        val appContext = activity.applicationContext
        if (AdMobConsentManager.canRequestAdsNow(appContext)) {
            initialize(appContext)
        }
        AdMobConsentManager.gatherConsent(activity) { canRequest ->
            if (canRequest) {
                initialize(appContext)
            }
        }
    }

    fun initialize(context: Context) {
        if (!initialized.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        initScope.launch {
            runCatching {
                configureTestDevices(appContext)
                MobileAds.initialize(appContext) { status ->
                    _isInitialized.value = true
                    InterstitialAdManager.preload(appContext)
                    if (BuildConfig.DEBUG) {
                        Log.d(
                            TAG,
                            "MobileAds initialized (releaseUnit=${isReleaseUnitActive()}, banner=${bannerUnitId()}, interstitial=${interstitialUnitId()}): ${status.adapterStatusMap.keys}"
                        )
                    }
                }
            }.onFailure { err ->
                initialized.set(false)
                Log.w(TAG, "MobileAds init skipped: ${err.message}")
            }
        }
    }
}
