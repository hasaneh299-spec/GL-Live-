package com.example

import com.example.data.MatchAlertPrefs
import com.example.data.OfflineSnapshot
import com.example.data.TransferItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchAlertPrefsTest {

    @Test
    fun encodeAndDecodeAllEnabledMatchesDefaults() {
        val prefs = MatchAlertPrefs()
        assertEquals("1,1,1,1", prefs.encodeCompact())
        assertEquals(prefs, MatchAlertPrefs.decodeCompact("1,1,1,1"))
        assertTrue(prefs.hasAnyEnabled)
    }

    @Test
    fun encodeAndDecodeMixedFlagsRoundTripsExactly() {
        val prefs = MatchAlertPrefs(
            kickoff15m = true,
            goals = false,
            redCards = true,
            fullTime = false
        )
        assertEquals("1,0,1,0", prefs.encodeCompact())
        assertEquals(prefs, MatchAlertPrefs.decodeCompact("1,0,1,0"))
        assertTrue(prefs.hasAnyEnabled)
    }

    @Test
    fun allDisabledReportsNoEnabledAlerts() {
        val prefs = MatchAlertPrefs(
            kickoff15m = false,
            goals = false,
            redCards = false,
            fullTime = false
        )
        assertEquals("0,0,0,0", prefs.encodeCompact())
        assertFalse(prefs.hasAnyEnabled)
        assertEquals(prefs, MatchAlertPrefs.decodeCompact("0,0,0,0"))
    }

    @Test
    fun decodeRejectsMalformedPayloads() {
        assertNull(MatchAlertPrefs.decodeCompact(""))
        assertNull(MatchAlertPrefs.decodeCompact("1,0,1"))
        assertNull(MatchAlertPrefs.decodeCompact("1,2,0,1"))
        assertNull(MatchAlertPrefs.decodeCompact("true,false,true,false"))
    }

    @Test
    fun offlineSnapshotCarriesTransfersCleanly() {
        val item = TransferItem(
            id = "tr_test_1",
            playerNameAr = "لاعب اختبار",
            playerNameEn = "Test Player",
            fromTeamId = "rm",
            toTeamId = "fcb",
            fee = "€10M",
            dateLabel = "2026-12-31",
            isConfirmed = true,
            contractUntil = "2030"
        )
        val snapshot = OfflineSnapshot(transfers = listOf(item))
        assertEquals(1, snapshot.transfers.size)
        assertEquals("tr_test_1", snapshot.transfers.first().id)
    }
}
