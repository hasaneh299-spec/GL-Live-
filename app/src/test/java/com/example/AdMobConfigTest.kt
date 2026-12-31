package com.example

import com.example.ads.AdMobConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdMobConfigTest {

    @Test
    fun appIdAndReleaseUnitId_matchExpectedProductionIds() {
        assertEquals("ca-app-pub-8578270421229564~9208817627", AdMobConfig.APP_ID)
        assertEquals("ca-app-pub-8578270421229564/8106395030", AdMobConfig.RELEASE_BANNER_UNIT_ID)
    }

    @Test
    fun debugVariant_usesTestAdUnitAndDisablesReleaseFlag() {
        // JVM unit tests run against the Debug build variant by default
        assertTrue(BuildConfig.DEBUG)
        assertFalse(BuildConfig.USE_REAL_ADS)
        assertFalse(AdMobConfig.isReleaseUnitActive())
        assertEquals(
            "ca-app-pub-3940256099942544/6300978111",
            AdMobConfig.bannerUnitId()
        )
        assertNotEquals(
            AdMobConfig.RELEASE_BANNER_UNIT_ID,
            AdMobConfig.bannerUnitId()
        )
    }
}
