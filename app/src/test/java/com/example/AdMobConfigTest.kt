package com.example

import com.example.ads.AdMobConfig
import com.example.ads.InterstitialFrequencyGate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdMobConfigTest {

    @Test
    fun appIdAndReleaseUnitIds_matchExpectedProductionIds() {
        assertEquals("ca-app-pub-8578270421229564~8880566447", AdMobConfig.APP_ID)
        assertEquals("ca-app-pub-8578270421229564/5383797268", AdMobConfig.RELEASE_BANNER_UNIT_ID)
        assertEquals("ca-app-pub-8578270421229564/2729713760", AdMobConfig.RELEASE_INTERSTITIAL_UNIT_ID)
    }

    @Test
    fun debugVariant_usesTestAdUnitsAndDisablesReleaseFlag() {
        // JVM unit tests run against the Debug build variant by default
        assertTrue(BuildConfig.DEBUG)
        assertFalse(BuildConfig.USE_REAL_ADS)
        assertFalse(AdMobConfig.isReleaseUnitActive())
        assertEquals(
            "ca-app-pub-3940256099942544/6300978111",
            AdMobConfig.bannerUnitId()
        )
        assertEquals(
            "ca-app-pub-3940256099942544/1033173712",
            AdMobConfig.interstitialUnitId()
        )
        assertNotEquals(
            AdMobConfig.RELEASE_BANNER_UNIT_ID,
            AdMobConfig.bannerUnitId()
        )
        assertNotEquals(
            AdMobConfig.RELEASE_INTERSTITIAL_UNIT_ID,
            AdMobConfig.interstitialUnitId()
        )
    }

    @Test
    fun interstitialFrequencyGate_blocksDuringInitialGracePeriod() {
        val gate = InterstitialFrequencyGate()
        gate.markSessionStarted(nowMs = 1_000L)

        // Even after 3 transitions, block within the 45s grace period
        assertFalse(gate.recordTransitionAndShouldShow(nowMs = 10_000L, isAdReady = true))
        assertFalse(gate.recordTransitionAndShouldShow(nowMs = 20_000L, isAdReady = true))
        assertFalse(gate.recordTransitionAndShouldShow(nowMs = 45_999L, isAdReady = true))
        assertTrue(gate.recordTransitionAndShouldShow(nowMs = 46_000L, isAdReady = true))
    }

    @Test
    fun interstitialFrequencyGate_requiresMinActionsAndCooldownAndCapsPerSession() {
        val gate = InterstitialFrequencyGate()
        gate.markSessionStarted(nowMs = 0L)

        // First ad needs 3 transitions after 45s grace period
        assertFalse(gate.recordTransitionAndShouldShow(nowMs = 50_000L, isAdReady = true))
        assertFalse(gate.recordTransitionAndShouldShow(nowMs = 51_000L, isAdReady = true))
        // Blocks when ad is not ready
        assertFalse(gate.recordTransitionAndShouldShow(nowMs = 52_000L, isAdReady = false))
        // Ready on 4th transition -> show #1
        assertTrue(gate.recordTransitionAndShouldShow(nowMs = 53_000L, isAdReady = true))
        gate.markAdShown(nowMs = 53_000L)

        // Second ad requires 4 transitions AND 3 minutes (180_000ms) cooldown
        assertFalse(gate.recordTransitionAndShouldShow(nowMs = 60_000L, isAdReady = true))
        assertFalse(gate.recordTransitionAndShouldShow(nowMs = 70_000L, isAdReady = true))
        assertFalse(gate.recordTransitionAndShouldShow(nowMs = 80_000L, isAdReady = true))
        assertFalse(gate.recordTransitionAndShouldShow(nowMs = 232_999L, isAdReady = true))
        // After cooldown -> show #2
        assertTrue(gate.recordTransitionAndShouldShow(nowMs = 233_000L, isAdReady = true))
        gate.markAdShown(nowMs = 233_000L)

        // Show #3
        assertFalse(gate.recordTransitionAndShouldShow(nowMs = 420_000L, isAdReady = true))
        assertFalse(gate.recordTransitionAndShouldShow(nowMs = 421_000L, isAdReady = true))
        assertFalse(gate.recordTransitionAndShouldShow(nowMs = 422_000L, isAdReady = true))
        assertTrue(gate.recordTransitionAndShouldShow(nowMs = 423_000L, isAdReady = true))
        gate.markAdShown(nowMs = 423_000L)

        // Session cap reached (max 3 per session)
        repeat(6) { idx ->
            assertFalse(gate.recordTransitionAndShouldShow(nowMs = 1_000_000L + idx * 1_000L, isAdReady = true))
        }

        // Reset restores initial state
        gate.reset()
        gate.markSessionStarted(nowMs = 0L)
        assertFalse(gate.recordTransitionAndShouldShow(nowMs = 50_000L, isAdReady = true))
        assertFalse(gate.recordTransitionAndShouldShow(nowMs = 51_000L, isAdReady = true))
        assertTrue(gate.recordTransitionAndShouldShow(nowMs = 52_000L, isAdReady = true))
    }
}
