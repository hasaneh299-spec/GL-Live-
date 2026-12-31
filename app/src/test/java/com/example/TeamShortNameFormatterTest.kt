package com.example

import com.example.data.AppLanguage
import com.example.data.TeamShortNameFormatter
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class TeamShortNameFormatterTest {

    private var originalForceEnglish = true

    @Before
    fun setUp() {
        originalForceEnglish = TeamShortNameFormatter.forceEnglishShortNames
    }

    @After
    fun tearDown() {
        TeamShortNameFormatter.forceEnglishShortNames = originalForceEnglish
    }

    @Test
    fun formatEnglishExactClubs() {
        assertEquals("PSG", TeamShortNameFormatter.format("Paris Saint-Germain", AppLanguage.EN))
        assertEquals("Man City", TeamShortNameFormatter.format("Manchester City", AppLanguage.EN))
        assertEquals("Man Utd", TeamShortNameFormatter.format("Manchester United", AppLanguage.EN))
        assertEquals("Dortmund", TeamShortNameFormatter.format("Borussia Dortmund", AppLanguage.EN))
    }

    @Test
    fun formatArabicExactClubs() {
        assertEquals("باريس", TeamShortNameFormatter.format("باريس سان جيرمان", AppLanguage.AR))
        assertEquals("مان سيتي", TeamShortNameFormatter.format("مانشستر سيتي", AppLanguage.AR))
        assertEquals("إنتر", TeamShortNameFormatter.format("إنتر ميلان", AppLanguage.AR))
        assertEquals("وولفز", TeamShortNameFormatter.format("وولفرهامبتون واندررز", AppLanguage.AR))
    }

    @Test
    fun formatTeamRespectsForceEnglishToggle() {
        TeamShortNameFormatter.forceEnglishShortNames = true
        assertEquals(
            "PSG",
            TeamShortNameFormatter.formatTeam(
                shortNameAr = "باريس سان جيرمان",
                shortNameEn = "Paris Saint-Germain",
                monogram = "PSG",
                lang = AppLanguage.AR
            )
        )

        TeamShortNameFormatter.forceEnglishShortNames = false
        assertEquals(
            "باريس",
            TeamShortNameFormatter.formatTeam(
                shortNameAr = "باريس سان جيرمان",
                shortNameEn = "Paris Saint-Germain",
                monogram = "PSG",
                lang = AppLanguage.AR
            )
        )
    }

    @Test
    fun formatTeamMapsArabicOnlyClubToEnglish() {
        TeamShortNameFormatter.forceEnglishShortNames = true
        assertEquals(
            "Al Hilal",
            TeamShortNameFormatter.formatTeam(
                shortNameAr = "الهلال",
                shortNameEn = "",
                monogram = "HIL",
                lang = AppLanguage.AR
            )
        )
    }

    @Test
    fun formatTeamFallsBackToMonogramWhenUnknownArabicOnly() {
        TeamShortNameFormatter.forceEnglishShortNames = true
        assertEquals(
            "XYZ",
            TeamShortNameFormatter.formatTeam(
                shortNameAr = "فريق غير معروف تماما",
                shortNameEn = "",
                monogram = "xyz",
                lang = AppLanguage.AR
            )
        )
    }

    @Test
    fun formatStripsPrefixesAndSuffixes() {
        assertEquals("Liverpool", TeamShortNameFormatter.format("Liverpool FC", AppLanguage.EN))
        assertEquals("Chelsea", TeamShortNameFormatter.format("FC Chelsea", AppLanguage.EN))
    }
}
