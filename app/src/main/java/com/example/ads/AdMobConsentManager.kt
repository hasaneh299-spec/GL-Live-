package com.example.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Manages Google User Messaging Platform (UMP) consent gathering so GL Live
 * complies with GDPR, EEA/UK privacy rules, and Google AdMob consent policies.
 */
object AdMobConsentManager {
    private const val TAG = "AdMobConsent"

    private val isGathering = AtomicBoolean(false)

    private val _canRequestAds = MutableStateFlow(false)
    val canRequestAds: StateFlow<Boolean> = _canRequestAds.asStateFlow()

    private val _isPrivacyOptionsRequired = MutableStateFlow(false)
    val isPrivacyOptionsRequired: StateFlow<Boolean> = _isPrivacyOptionsRequired.asStateFlow()

    fun canRequestAdsNow(context: Context): Boolean {
        if (_canRequestAds.value) return true
        return runCatching {
            UserMessagingPlatform.getConsentInformation(context.applicationContext).canRequestAds()
        }.getOrDefault(false)
    }

    fun gatherConsent(
        activity: Activity,
        onComplete: (canRequestAds: Boolean) -> Unit
    ) {
        val consentInfo = runCatching {
            UserMessagingPlatform.getConsentInformation(activity)
        }.getOrElse { err ->
            Log.w(TAG, "UMP unavailable: ${err.message}")
            onComplete(false)
            return
        }

        // Reflect any previously stored consent immediately so returning users aren't blocked
        val previousCanRequest = consentInfo.canRequestAds()
        _canRequestAds.value = previousCanRequest
        updatePrivacyOptionsStatus(consentInfo)

        if (!isGathering.compareAndSet(false, true)) {
            onComplete(previousCanRequest)
            return
        }

        val params = ConsentRequestParameters.Builder()
            .setTagForUnderAgeOfConsent(false)
            .build()

        consentInfo.requestConsentInfoUpdate(
            activity,
            params,
            {
                if (activity.isFinishing || activity.isDestroyed) {
                    isGathering.set(false)
                    val allowed = consentInfo.canRequestAds()
                    _canRequestAds.value = allowed
                    updatePrivacyOptionsStatus(consentInfo)
                    onComplete(allowed)
                    return@requestConsentInfoUpdate
                }
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                    if (formError != null && BuildConfig.DEBUG) {
                        Log.d(TAG, "Consent form error (${formError.errorCode}): ${formError.message}")
                    }
                    val allowed = consentInfo.canRequestAds()
                    _canRequestAds.value = allowed
                    updatePrivacyOptionsStatus(consentInfo)
                    isGathering.set(false)
                    onComplete(allowed)
                }
            },
            { requestError ->
                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "Consent info update error (${requestError.errorCode}): ${requestError.message}")
                }
                val allowed = consentInfo.canRequestAds()
                _canRequestAds.value = allowed
                updatePrivacyOptionsStatus(consentInfo)
                isGathering.set(false)
                onComplete(allowed)
            }
        )
    }

    fun showPrivacyOptionsForm(
        activity: Activity,
        onDismissed: () -> Unit = {}
    ) {
        if (activity.isFinishing || activity.isDestroyed) {
            onDismissed()
            return
        }
        runCatching {
            UserMessagingPlatform.showPrivacyOptionsForm(activity) { formError ->
                if (formError != null && BuildConfig.DEBUG) {
                    Log.d(TAG, "Privacy options error (${formError.errorCode}): ${formError.message}")
                }
                runCatching {
                    val info = UserMessagingPlatform.getConsentInformation(activity)
                    _canRequestAds.value = info.canRequestAds()
                    updatePrivacyOptionsStatus(info)
                }
                onDismissed()
            }
        }.onFailure { err ->
            Log.w(TAG, "Failed to show privacy options form: ${err.message}")
            onDismissed()
        }
    }

    private fun updatePrivacyOptionsStatus(consentInfo: ConsentInformation) {
        _isPrivacyOptionsRequired.value =
            consentInfo.privacyOptionsRequirementStatus ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
    }
}
