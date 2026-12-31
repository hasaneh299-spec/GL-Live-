package com.example.ads

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

object AdMobConfig {
    private const val TAG = "AdMobConfig"
    private const val PREFS_NAME = "gl_live_admob_prefs"
    private const val KEY_TEST_DEVICE_IDS = "test_device_ids"

    /** Real AdMob App ID configured in AndroidManifest.xml */
    const val APP_ID: String = "ca-app-pub-8578270421229564~9208817627"

    /** User's production AdMob ad unit ID */
    const val RELEASE_BANNER_UNIT_ID: String = "ca-app-pub-8578270421229564/9031210889"

    /** Official Google test banner unit ID used automatically in debug builds */
    const val TEST_BANNER_UNIT_ID: String = "ca-app-pub-3940256099942544/6300978111"

    private val initialized = AtomicBoolean(false)
    private val initScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun bannerUnitId(): String =
        if (BuildConfig.DEBUG) TEST_BANNER_UNIT_ID else RELEASE_BANNER_UNIT_ID

    fun isReleaseUnitActive(): Boolean = !BuildConfig.DEBUG

    fun getTestDeviceIds(context: Context): List<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_TEST_DEVICE_IDS, "").orEmpty()
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        return (listOf(AdRequest.DEVICE_ID_EMULATOR) + saved).distinct()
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
            val requestConfig = RequestConfiguration.Builder()
                .setTestDeviceIds(testIds)
                .build()
            MobileAds.setRequestConfiguration(requestConfig)
            Log.d(TAG, "AdMob test device IDs configured (${testIds.size})")
        }.onFailure { err ->
            Log.w(TAG, "Failed to apply test device config: ${err.message}")
        }
    }

    fun initialize(context: Context) {
        if (!initialized.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        initScope.launch {
            runCatching {
                configureTestDevices(appContext)
                MobileAds.initialize(appContext) { status ->
                    Log.d(TAG, "MobileAds initialized: ${status.adapterStatusMap.keys}")
                }
            }.onFailure { err ->
                Log.w(TAG, "MobileAds init skipped: ${err.message}")
            }
        }
    }
}
