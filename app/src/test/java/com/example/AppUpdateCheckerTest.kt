package com.example

import com.example.data.AppUpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateCheckerTest {

    @Test
    fun normalizeRepoInputStripsUrlsAndGitSuffix() {
        assertEquals(
            "hasaneh299-spec/GL-Live-",
            AppUpdateChecker.normalizeRepoInput("https://github.com/hasaneh299-spec/GL-Live-.git/")
        )
        assertEquals(
            "hasaneh299-spec/GL-Live-",
            AppUpdateChecker.normalizeRepoInput("  github.com/hasaneh299-spec/GL-Live-/  ")
        )
        assertEquals(
            "owner/repo",
            AppUpdateChecker.normalizeRepoInput("http://github.com/owner/repo")
        )
    }

    @Test
    fun isNewerVersionComparesSemverCorrectly() {
        assertTrue(AppUpdateChecker.isNewerVersion("1.9", "1.8"))
        assertTrue(AppUpdateChecker.isNewerVersion("v2.0.0", "1.9.9"))
        assertTrue(AppUpdateChecker.isNewerVersion("1.8.1", "1.8"))
        assertFalse(AppUpdateChecker.isNewerVersion("1.8", "1.8"))
        assertFalse(AppUpdateChecker.isNewerVersion("1.8.0", "1.8"))
        assertFalse(AppUpdateChecker.isNewerVersion("1.7.9", "1.8"))
    }

    @Test
    fun formatBytesHandlesMbKbAndZero() {
        assertEquals("", AppUpdateChecker.formatBytes(0L, isAr = true))
        assertEquals("29.0 MB", AppUpdateChecker.formatBytes(29L * 1024L * 1024L, isAr = false))
        assertEquals("512 كيلوبايت", AppUpdateChecker.formatBytes(512L * 1024L, isAr = true))
    }

    @Test
    fun formatRelativeTimeHandlesEdgeCases() {
        assertEquals("Never checked", AppUpdateChecker.formatRelativeTime(0L, isAr = false))
        assertEquals("لم يتم الفحص بعد", AppUpdateChecker.formatRelativeTime(0L, isAr = true))
        assertEquals("Just now", AppUpdateChecker.formatRelativeTime(System.currentTimeMillis(), isAr = false))
    }

    @Test
    fun defaultRepoPointsToCurrentGitHubSlug() {
        assertEquals("hasaneh299-spec/GL-Live-", AppUpdateChecker.DEFAULT_GITHUB_REPO)
    }
}
