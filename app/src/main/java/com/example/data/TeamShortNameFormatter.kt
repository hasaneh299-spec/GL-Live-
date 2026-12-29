package com.example.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Formats club names into crisp, readable short labels for match rows,
 * standings tables, lineup tabs, widgets, and share cards without altering
 * the underlying raw team names used for search and news matching.
 */
object TeamShortNameFormatter {

    /**
     * When true, club short names render in concise English even when the UI is in Arabic.
     */
    var forceEnglishShortNames: Boolean by mutableStateOf(true)

    private val arabicExactMap = mapOf(
        "باريس سان جيرمان" to "باريس",
        "باريس سان جرمان" to "باريس",
        "بوروسيا دورتموند" to "دورتموند",
        "بوروسيا مونشنغلادباخ" to "غلادباخ",
        "بوروسيا مونشن جلادباخ" to "غلادباخ",
        "اينتراخت فرانكفورت" to "فرانكفورت",
        "آينتراخت فرانكفورت" to "فرانكفورت",
        "توتنهام هوتسبير" to "توتنهام",
        "مانشستر سيتي" to "مان سيتي",
        "مانشستر يونايتد" to "مان يونايتد",
        "بايرن ميونخ" to "بايرن",
        "بايرن ميونيخ" to "بايرن",
        "باير ليفركوزن" to "ليفركوزن",
        "اتلتيكو مدريد" to "أتلتيكو",
        "أتلتيكو مدريد" to "أتلتيكو",
        "أتليتكو مدريد" to "أتلتيكو",
        "اتليتكو مدريد" to "أتلتيكو",
        "اتلتيك بيلباو" to "بيلباو",
        "أتلتيك بيلباو" to "بيلباو",
        "أتليتك بيلباو" to "بيلباو",
        "أتلتيك كلوب" to "بيلباو",
        "ريال سوسيداد" to "سوسيداد",
        "ريال بيتيس" to "بيتيس",
        "ريال مايوركا" to "مايوركا",
        "ريال بلد الوليد" to "بلد الوليد",
        "نيوكاسل يونايتد" to "نيوكاسل",
        "نوتينغهام فورست" to "نوتنغهام",
        "نوتنغهام فورست" to "نوتنغهام",
        "وست هام يونايتد" to "وست هام",
        "وست هام" to "وست هام",
        "كريستال بالاس" to "ك. بالاس",
        "وولفرهامبتون واندررز" to "وولفز",
        "وولفرهامبتون" to "وولفز",
        "وولفز" to "وولفز",
        "برايتون أند هوف ألبيون" to "برايتون",
        "برايتون اند هوف البيون" to "برايتون",
        "شيفيلد يونايتد" to "شيفيلد",
        "ليستر سيتي" to "ليستر",
        "إيبسويتش تاون" to "إيبسويتش",
        "ايبسويتش تاون" to "إيبسويتش",
        "ديبورتيفو ألافيس" to "ألافيس",
        "ديبورتيفو الافيس" to "ألافيس",
        "رايو فاليكانو" to "رايو",
        "سيلتا فيغو" to "سيلتا",
        "سلتا فيغو" to "سيلتا",
        "سبورتينغ لشبونة" to "سبورتينغ",
        "سبورتنج لشبونة" to "سبورتينغ",
        "أولمبيك مارسيليا" to "مارسيليا",
        "اولمبيك مارسيليا" to "مارسيليا",
        "أولمبيك ليون" to "ليون",
        "اولمبيك ليون" to "ليون",
        "إنتر ميلان" to "إنتر",
        "انتر ميلان" to "إنتر",
        "إنترناسيونالي" to "إنتر",
        "انترناسيونالي" to "إنتر",
        "إيه سي ميلان" to "ميلان",
        "آي سي ميلان" to "ميلان",
        "اي سي ميلان" to "ميلان",
        "أي سي ميلان" to "ميلان",
        "هيلاس فيرونا" to "فيرونا",
        "آر بي لايبزيغ" to "لايبزيغ",
        "آر بي لايبزيج" to "لايبزيغ",
        "ار بي لايبزيج" to "لايبزيغ",
        "لايبزيج" to "لايبزيغ",
        "فيردر بريمن" to "بريمن",
        "بي إس في آيندهوفن" to "آيندهوفن",
        "فاينورد روتردام" to "فاينورد",
        "أستون فيلا" to "فيلا",
        "استون فيلا" to "فيلا",
        "رد بول سالزبورغ" to "سالزبورغ",
        "سيلتك غلاسكو" to "سيلتيك"
    )

    private val englishExactMap = mapOf(
        "manchester city" to "Man City",
        "man city" to "Man City",
        "manchester united" to "Man Utd",
        "man united" to "Man Utd",
        "paris saint-germain" to "PSG",
        "paris saint germain" to "PSG",
        "borussia dortmund" to "Dortmund",
        "borussia monchengladbach" to "Gladbach",
        "borussia mönchengladbach" to "Gladbach",
        "eintracht frankfurt" to "Frankfurt",
        "tottenham hotspur" to "Spurs",
        "bayern munich" to "Bayern",
        "fc bayern" to "Bayern",
        "bayer leverkusen" to "Leverkusen",
        "atletico madrid" to "Atletico",
        "atlético madrid" to "Atletico",
        "athletic bilbao" to "Bilbao",
        "athletic club" to "Bilbao",
        "a.bilbao" to "Bilbao",
        "real sociedad" to "Sociedad",
        "real betis" to "Betis",
        "real mallorca" to "Mallorca",
        "real valladolid" to "Valladolid",
        "real madrid" to "R. Madrid",
        "deportivo alaves" to "Alaves",
        "deportivo alavés" to "Alaves",
        "rayo vallecano" to "Rayo",
        "celta vigo" to "Celta",
        "newcastle united" to "Newcastle",
        "nottingham forest" to "Nott'm",
        "west ham united" to "West Ham",
        "crystal palace" to "Palace",
        "wolverhampton wanderers" to "Wolves",
        "wolverhampton" to "Wolves",
        "brighton & hove albion" to "Brighton",
        "brighton and hove albion" to "Brighton",
        "leicester city" to "Leicester",
        "ipswich town" to "Ipswich",
        "sheffield united" to "Sheffield",
        "leeds united" to "Leeds",
        "aston villa" to "Villa",
        "southampton" to "S'hampton",
        "rb leipzig" to "Leipzig",
        "werder bremen" to "Bremen",
        "inter milan" to "Inter",
        "internazionale" to "Inter",
        "ac milan" to "Milan",
        "hellas verona" to "Verona",
        "olympique marseille" to "Marseille",
        "olympique lyonnais" to "Lyon",
        "sporting cp" to "Sporting",
        "sporting lisbon" to "Sporting",
        "sl benfica" to "Benfica",
        "fc porto" to "Porto",
        "psv eindhoven" to "PSV",
        "red bull salzburg" to "Salzburg",
        "barcelona" to "Barca",
        "liverpool" to "Liverpool",
        "arsenal" to "Arsenal",
        "chelsea" to "Chelsea",
        "juventus" to "Juve",
        "napoli" to "Napoli",
        "sevilla" to "Sevilla",
        "valencia" to "Valencia",
        "villarreal" to "Villarreal",
        "bournemouth" to "Bournemouth",
        "brentford" to "Brentford",
        "al hilal" to "Al Hilal",
        "al nassr" to "Al Nassr",
        "al ittihad" to "Al Ittihad",
        "al ahli" to "Al Ahli",
        "al shabab" to "Al Shabab",
        "al qadsiah" to "Qadsiah",
        "al riyadh" to "Al Riyadh",
        "al ettifaq" to "Ettifaq",
        "al taawoun" to "Taawoun",
        "al fateh" to "Al Fateh",
        "al raed" to "Al Raed",
        "al khaleej" to "Khaleej",
        "al fayha" to "Al Fayha"
    )

    private val arabicToEnglishMap = mapOf(
        "ريال مدريد" to "R. Madrid",
        "برشلونة" to "Barca",
        "أتلتيكو" to "Atletico",
        "أتلتيكو مدريد" to "Atletico",
        "بيلباو" to "Bilbao",
        "أتلتيك بيلباو" to "Bilbao",
        "سوسيداد" to "Sociedad",
        "ريال سوسيداد" to "Sociedad",
        "بيتيس" to "Betis",
        "ريال بيتيس" to "Betis",
        "مايوركا" to "Mallorca",
        "ريال مايوركا" to "Mallorca",
        "ألافيس" to "Alaves",
        "ديبورتيفو ألافيس" to "Alaves",
        "رايو" to "Rayo",
        "رايو فاليكانو" to "Rayo",
        "سيلتا" to "Celta",
        "سيلتا فيغو" to "Celta",
        "إشبيلية" to "Sevilla",
        "اشبيلية" to "Sevilla",
        "فالنسيا" to "Valencia",
        "فياريال" to "Villarreal",
        "خيتافي" to "Getafe",
        "جيرونا" to "Girona",
        "أوساسونا" to "Osasuna",
        "إسبانيول" to "Espanyol",
        "ليغانيس" to "Leganes",
        "بلد الوليد" to "Valladolid",
        "لاس بالماس" to "Las Palmas",
        "مان سيتي" to "Man City",
        "مانشستر سيتي" to "Man City",
        "مان يونايتد" to "Man Utd",
        "مانشستر يونايتد" to "Man Utd",
        "ليفربول" to "Liverpool",
        "أرسنال" to "Arsenal",
        "ارسنال" to "Arsenal",
        "تشيلسي" to "Chelsea",
        "توتنهام" to "Spurs",
        "توتنهام هوتسبير" to "Spurs",
        "نيوكاسل" to "Newcastle",
        "نيوكاسل يونايتد" to "Newcastle",
        "فيلا" to "Villa",
        "أستون فيلا" to "Villa",
        "استون فيلا" to "Villa",
        "نوتنغهام" to "Nott'm",
        "نوتينغهام فورست" to "Nott'm",
        "وست هام" to "West Ham",
        "وست هام يونايتد" to "West Ham",
        "ك. بالاس" to "Palace",
        "كريستال بالاس" to "Palace",
        "وولفز" to "Wolves",
        "وولفرهامبتون" to "Wolves",
        "برايتون" to "Brighton",
        "برينتفورد" to "Brentford",
        "بورنموث" to "Bournemouth",
        "فولهام" to "Fulham",
        "إيفرتون" to "Everton",
        "ليستر" to "Leicester",
        "إيبسويتش" to "Ipswich",
        "ساوثهامبتون" to "S'hampton",
        "باريس" to "PSG",
        "باريس سان جيرمان" to "PSG",
        "مارسيليا" to "Marseille",
        "ليون" to "Lyon",
        "موناكو" to "Monaco",
        "ليل" to "Lille",
        "نيس" to "Nice",
        "بايرن" to "Bayern",
        "بايرن ميونخ" to "Bayern",
        "دورتموند" to "Dortmund",
        "بوروسيا دورتموند" to "Dortmund",
        "ليفركوزن" to "Leverkusen",
        "باير ليفركوزن" to "Leverkusen",
        "لايبزيغ" to "Leipzig",
        "لايبزيج" to "Leipzig",
        "فرانكفورت" to "Frankfurt",
        "غلادباخ" to "Gladbach",
        "شتوتغارت" to "Stuttgart",
        "فرايبورغ" to "Freiburg",
        "بريمن" to "Bremen",
        "إنتر" to "Inter",
        "انتر" to "Inter",
        "إنتر ميلان" to "Inter",
        "ميلان" to "Milan",
        "يوفنتوس" to "Juve",
        "نابولي" to "Napoli",
        "روما" to "Roma",
        "لاتسيو" to "Lazio",
        "أتالانتا" to "Atalanta",
        "فيورنتينا" to "Fiorentina",
        "بولونيا" to "Bologna",
        "بنفيكا" to "Benfica",
        "بورتو" to "Porto",
        "سبورتينغ" to "Sporting",
        "أياكس" to "Ajax",
        "آيندهوفن" to "PSV",
        "فاينورد" to "Feyenoord",
        "سيلتيك" to "Celtic",
        "الهلال" to "Al Hilal",
        "النصر" to "Al Nassr",
        "الاتحاد" to "Al Ittihad",
        "الأهلي" to "Al Ahli",
        "الشباب" to "Al Shabab",
        "القادسية" to "Qadsiah",
        "الرياض" to "Al Riyadh",
        "الاتفاق" to "Ettifaq",
        "التعاون" to "Taawoun",
        "الفتح" to "Al Fateh",
        "الرائد" to "Al Raed",
        "الخليج" to "Khaleej",
        "الفيحاء" to "Al Fayha",
        "ضمك" to "Damac",
        "الوحدة" to "Al Wehda",
        "الأخدود" to "Okhdood",
        "الخلود" to "Al Kholood",
        "العروبة" to "Al Orobah"
    )

    private val arabicCharRegex = Regex("[\\u0600-\\u06FF]")

    private val arabicPrefixes = listOf(
        "نادي ", "فريق ", "إف سي ", "اف سي ", "أف سي ", "سي إف ", "سي اف ",
        "إس سي ", "اس سي ", "آر سي ", "ار سي ", "آيه سي ", "إيه سي ",
        "بوروسيا ", "أولمبيك ", "اولمبيك ", "ديبورتيفو ", "آينتراخت ", "اينتراخت "
    )

    private val arabicSuffixes = listOf(
        " لكرة القدم", " إف سي", " اف سي", " سي إف", " إس سي",
        " هوتسبير", " واندررز", " أند هوف ألبيون", " اند هوف البيون", " تاون", " روفرز"
    )

    private val englishPrefixesRegex = Regex(
        "^(fc|cf|sc|ac|as|rc|sl|rb|vfl|vfb|tsg|fsv|cd|ud|sd|rcd|afc|ssc|ss|us|ogc|sk|bk|fk|sv|1\\.)\\s+",
        RegexOption.IGNORE_CASE
    )
    private val englishSuffixesRegex = Regex(
        "\\s+(fc|cf|sc|afc|hotspur|wanderers|albion|rovers|town|athletic|united)$",
        RegexOption.IGNORE_CASE
    )

    fun formatTeam(
        shortNameAr: String,
        shortNameEn: String,
        monogram: String,
        lang: AppLanguage
    ): String {
        val useEnglish = lang == AppLanguage.EN || forceEnglishShortNames
        return if (useEnglish) {
            val enCandidate = shortNameEn.trim()
            val arCandidate = shortNameAr.trim()
            when {
                enCandidate.isNotBlank() && !arabicCharRegex.containsMatchIn(enCandidate) -> {
                    format(enCandidate, AppLanguage.EN)
                }
                else -> {
                    arabicToEnglishMap[arCandidate]
                        ?: arabicToEnglishMap[formatArabic(arCandidate)]
                        ?: monogram.take(3).uppercase().ifBlank { format(arCandidate, AppLanguage.AR) }
                }
            }
        } else {
            format(shortNameAr, AppLanguage.AR)
        }
    }

    fun format(raw: String, lang: AppLanguage): String {
        val trimmed = raw.trim().replace(Regex("\\s+"), " ")
        if (trimmed.isEmpty()) return trimmed

        return if (lang == AppLanguage.AR) {
            formatArabic(trimmed)
        } else {
            formatEnglish(trimmed)
        }
    }

    private fun formatArabic(name: String): String {
        arabicExactMap[name]?.let { return it }
        val normalized = name
            .replace("أ", "ا")
            .replace("إ", "ا")
            .replace("آ", "ا")
            .replace("ى", "ي")
        arabicExactMap[normalized]?.let { return it }

        var cleaned = name
        for (prefix in arabicPrefixes) {
            if (cleaned.startsWith(prefix) && cleaned.length > prefix.length + 2) {
                cleaned = cleaned.removePrefix(prefix).trim()
            }
        }
        arabicExactMap[cleaned]?.let { return it }

        for (suffix in arabicSuffixes) {
            if (cleaned.endsWith(suffix) && cleaned.length > suffix.length + 2) {
                cleaned = cleaned.removeSuffix(suffix).trim()
            }
        }
        arabicExactMap[cleaned]?.let { return it }

        if (cleaned.length > 12) {
            val words = cleaned.split(" ").filter { it.isNotBlank() }
            if (words.size >= 3) {
                val pair = "${words[0]} ${words[1]}"
                if (pair.length <= 12) return pair
            }
            if (words.size >= 2 && words[0].length <= 2) {
                return "${words[0]} ${words[1]}"
            }
        }
        return cleaned
    }

    private fun formatEnglish(name: String): String {
        val lower = name.lowercase()
        englishExactMap[lower]?.let { return it }

        var cleaned = name.replace(englishPrefixesRegex, "").trim()
        englishExactMap[cleaned.lowercase()]?.let { return it }

        val withoutSuffix = cleaned.replace(englishSuffixesRegex, "").trim()
        if (withoutSuffix.length >= 3) {
            cleaned = withoutSuffix
        }
        englishExactMap[cleaned.lowercase()]?.let { return it }

        if (cleaned.length > 12) {
            val words = cleaned.split(" ").filter { it.isNotBlank() }
            if (words.size >= 2) {
                val abbr = "${words[0].first()}. ${words.last()}"
                if (abbr.length <= 12) return abbr
            }
            return cleaned.take(11).trimEnd()
        }
        return cleaned
    }
}
