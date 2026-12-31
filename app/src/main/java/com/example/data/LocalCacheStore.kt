package com.example.data

import android.content.Context
import androidx.compose.ui.graphics.Color
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class OfflineSnapshot(
    val matches: List<Match> = emptyList(),
    val standings: Map<String, List<StandingRow>> = emptyMap(),
    val leaders: Map<String, LeagueLeadersData> = emptyMap(),
    val news: List<NewsArticle> = emptyList(),
    val transfers: List<TransferItem> = emptyList(),
    val newsLanguageCode: String? = null,
    val lastUpdatedLabel: String? = null
)

class LocalCacheStore(private val context: Context) {

    private val cacheFile: File
        get() {
            listOf(
                "gl_live_offline_cache_v1.json",
                "gl_live_offline_cache_v2.json",
                "gl_live_offline_cache_v3.json",
                "gl_live_offline_cache_v4.json",
                "gl_live_offline_cache_v5.json",
                "gl_live_offline_cache_v6.json"
            ).forEach { old ->
                val f = File(context.filesDir, old)
                if (f.exists()) runCatching { f.delete() }
            }
            return File(context.filesDir, "gl_live_offline_cache_v7.json")
        }

    suspend fun loadSnapshot(): OfflineSnapshot? = withContext(Dispatchers.IO) {
        runCatching {
            val file = cacheFile
            if (!file.exists()) return@runCatching null
            val raw = file.readText()
            if (raw.isBlank()) return@runCatching null
            val root = JSONObject(raw)

            // 1. Restore dynamic teams first so matches/standings/leaders resolve real names & crests offline
            val teamsArr = root.optJSONArray("dynamicTeams") ?: JSONArray()
            for (i in 0 until teamsArr.length()) {
                val obj = teamsArr.optJSONObject(i) ?: continue
                val league = SportsRepository.leagueById(obj.optString("leagueId"))
                val team = Team(
                    id = obj.optString("id"),
                    nameAr = obj.optString("nameAr"),
                    nameEn = obj.optString("nameEn"),
                    shortNameAr = obj.optString("shortNameAr"),
                    shortNameEn = obj.optString("shortNameEn"),
                    countryAr = league.countryAr,
                    countryEn = league.countryEn,
                    leagueId = league.id,
                    primaryColor = Color(obj.optLong("primaryColor", Color(0xFF0A2536).value.toLong()).toULong()),
                    secondaryColor = league.secondaryColor,
                    accentColor = Color.White,
                    monogram = obj.optString("monogram", "FC"),
                    crestStyle = CrestStyle.CIRCLE,
                    isTrending = false,
                    stadiumAr = obj.optString("stadiumAr", league.countryAr),
                    stadiumEn = obj.optString("stadiumEn", league.countryEn),
                    coachAr = "المدير الفني",
                    coachEn = "Head Coach",
                    founded = 1900,
                    squadSize = 25,
                    foreignPlayers = 10,
                    averageAge = 26.0f,
                    marketValue = "—",
                    seasonGoals = 0,
                    goalsConceded = 0,
                    matchesPlayed = 0,
                    penaltyGoals = 0,
                    missedPenalties = 0,
                    cleanSheets = 0,
                    yellowCards = 0,
                    redCards = 0,
                    disallowedGoals = 0,
                    ownGoals = 0,
                    hitCrossbar = 0,
                    lastFive = listOf(FormResult.W, FormResult.D, FormResult.W, FormResult.L, FormResult.W),
                    logoUrl = obj.optString("logoUrl").ifBlank { null }
                )
                if (team.id.isNotBlank()) SportsRepository.restoreDynamicTeam(team)
            }

            // 2. Matches
            val matches = mutableListOf<Match>()
            val mArr = root.optJSONArray("matches") ?: JSONArray()
            for (i in 0 until mArr.length()) {
                val obj = mArr.optJSONObject(i) ?: continue
                val status = runCatching { MatchStatus.valueOf(obj.optString("status")) }
                    .getOrDefault(MatchStatus.UPCOMING)
                matches.add(
                    Match(
                        id = obj.optString("id"),
                        leagueId = obj.optString("leagueId"),
                        homeTeamId = obj.optString("homeTeamId"),
                        awayTeamId = obj.optString("awayTeamId"),
                        dayOffset = obj.optInt("dayOffset", 0),
                        hour24 = obj.optInt("hour24", 20),
                        minute = obj.optInt("minute", 0),
                        dateLabel = obj.optString("dateLabel"),
                        status = status,
                        liveMinute = obj.optInt("liveMinute", 0),
                        homeScore = if (obj.has("homeScore") && !obj.isNull("homeScore")) obj.optInt("homeScore") else null,
                        awayScore = if (obj.has("awayScore") && !obj.isNull("awayScore")) obj.optInt("awayScore") else null,
                        roundAr = obj.optString("roundAr"),
                        roundEn = obj.optString("roundEn"),
                        stadiumAr = obj.optString("stadiumAr"),
                        stadiumEn = obj.optString("stadiumEn"),
                        channels = emptyList(),
                        refereeAr = obj.optString("refereeAr"),
                        refereeEn = obj.optString("refereeEn"),
                        homeFormation = obj.optString("homeFormation", "4-3-3"),
                        awayFormation = obj.optString("awayFormation", "4-3-3"),
                        homeLineup = parseLineup(obj.optJSONArray("homeLineup")),
                        awayLineup = parseLineup(obj.optJSONArray("awayLineup")),
                        events = parseEvents(obj.optJSONArray("events")),
                        countdownSeconds = obj.optInt("countdownSeconds", 0),
                        externalEventId = obj.optString("externalEventId").ifBlank { null },
                        isFromApi = obj.optBoolean("isFromApi", true)
                    )
                )
            }

            // 3. Standings
            val standings = mutableMapOf<String, List<StandingRow>>()
            val sObj = root.optJSONObject("standings")
            if (sObj != null) {
                val keys = sObj.keys()
                while (keys.hasNext()) {
                    val lgId = keys.next()
                    val arr = sObj.optJSONArray(lgId) ?: continue
                    val list = mutableListOf<StandingRow>()
                    for (i in 0 until arr.length()) {
                        val r = arr.optJSONObject(i) ?: continue
                        list.add(
                            StandingRow(
                                rank = r.optInt("rank"),
                                teamId = r.optString("teamId"),
                                played = r.optInt("played"),
                                won = r.optInt("won"),
                                drawn = r.optInt("drawn"),
                                lost = r.optInt("lost"),
                                goalsFor = r.optInt("gf"),
                                goalsAgainst = r.optInt("ga"),
                                points = r.optInt("pts"),
                                zone = r.optString("zone", "none")
                            )
                        )
                    }
                    if (list.isNotEmpty()) standings[lgId] = list
                }
            }

            // 4. League Leaders (scorers & assists)
            val leaders = mutableMapOf<String, LeagueLeadersData>()
            val lObj = root.optJSONObject("leaders")
            if (lObj != null) {
                val keys = lObj.keys()
                while (keys.hasNext()) {
                    val lgId = keys.next()
                    val data = lObj.optJSONObject(lgId) ?: continue
                    val scorers = parseScorerList(data.optJSONArray("scorers"))
                    val assists = parseScorerList(data.optJSONArray("assists"))
                    if (scorers.isNotEmpty() || assists.isNotEmpty()) {
                        leaders[lgId] = LeagueLeadersData(scorers = scorers, assists = assists)
                    }
                }
            }

            // 5. News
            val news = mutableListOf<NewsArticle>()
            val nArr = root.optJSONArray("news") ?: JSONArray()
            val fallbackImgs = listOf(
                R.drawable.img_news_hero_1798042454973,
                R.drawable.img_news_match_1798042454959,
                R.drawable.img_news_transfer_1798042456046
            )
            for (i in 0 until nArr.length()) {
                val obj = nArr.optJSONObject(i) ?: continue
                val tIds = mutableListOf<String>()
                val tArr = obj.optJSONArray("teamIds")
                if (tArr != null) {
                    for (j in 0 until tArr.length()) tIds.add(tArr.optString(j))
                }
                news.add(
                    NewsArticle(
                        id = obj.optString("id"),
                        titleAr = obj.optString("titleAr"),
                        titleEn = obj.optString("titleEn"),
                        summaryAr = obj.optString("summaryAr"),
                        summaryEn = obj.optString("summaryEn"),
                        bodyAr = obj.optString("bodyAr"),
                        bodyEn = obj.optString("bodyEn"),
                        timeAgoAr = obj.optString("timeAgoAr"),
                        timeAgoEn = obj.optString("timeAgoEn"),
                        category = obj.optString("category", "matches"),
                        teamIds = tIds,
                        imageRes = fallbackImgs[i % fallbackImgs.size],
                        isHero = obj.optBoolean("isHero", false),
                        imageUrl = obj.optString("imageUrl").ifBlank { null },
                        articleUrl = obj.optString("articleUrl").ifBlank { null },
                        isFromApi = obj.optBoolean("isFromApi", true)
                    )
                )
            }

            // 6. Transfers
            val transfers = mutableListOf<TransferItem>()
            val trArr = root.optJSONArray("transfers") ?: JSONArray()
            for (i in 0 until trArr.length()) {
                val obj = trArr.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                if (id.isBlank()) continue
                transfers.add(
                    TransferItem(
                        id = id,
                        playerNameAr = obj.optString("playerNameAr"),
                        playerNameEn = obj.optString("playerNameEn"),
                        fromTeamId = obj.optString("fromTeamId"),
                        toTeamId = obj.optString("toTeamId"),
                        fee = obj.optString("fee"),
                        dateLabel = obj.optString("dateLabel"),
                        isConfirmed = obj.optBoolean("isConfirmed", false),
                        contractUntil = obj.optString("contractUntil")
                    )
                )
            }

            OfflineSnapshot(
                matches = matches,
                standings = standings,
                leaders = leaders,
                news = news,
                transfers = transfers,
                newsLanguageCode = root.optString("newsLanguageCode").ifBlank { null },
                lastUpdatedLabel = root.optString("lastUpdatedLabel").ifBlank { null }
            )
        }.getOrNull()
    }

    suspend fun saveSnapshot(
        matches: List<Match>,
        standings: Map<String, List<StandingRow>>,
        leaders: Map<String, LeagueLeadersData>,
        news: List<NewsArticle>,
        newsLanguageCode: String?,
        lastUpdatedLabel: String?,
        transfers: List<TransferItem> = emptyList()
    ) = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject()
            root.put("lastUpdatedLabel", lastUpdatedLabel ?: "")
            root.put("newsLanguageCode", newsLanguageCode ?: "")

            val teamsArr = JSONArray()
            SportsRepository.dynamicTeamsSnapshot().forEach { t ->
                teamsArr.put(
                    JSONObject().apply {
                        put("id", t.id)
                        put("leagueId", t.leagueId)
                        put("nameAr", t.nameAr)
                        put("nameEn", t.nameEn)
                        put("shortNameAr", t.shortNameAr)
                        put("shortNameEn", t.shortNameEn)
                        put("monogram", t.monogram)
                        put("stadiumAr", t.stadiumAr)
                        put("stadiumEn", t.stadiumEn)
                        put("logoUrl", t.logoUrl ?: "")
                        put("primaryColor", t.primaryColor.value.toLong())
                    }
                )
            }
            root.put("dynamicTeams", teamsArr)

            val mArr = JSONArray()
            matches.filter { it.isFromApi }.take(120).forEach { m ->
                mArr.put(
                    JSONObject().apply {
                        put("id", m.id)
                        put("leagueId", m.leagueId)
                        put("homeTeamId", m.homeTeamId)
                        put("awayTeamId", m.awayTeamId)
                        put("dayOffset", m.dayOffset)
                        put("hour24", m.hour24)
                        put("minute", m.minute)
                        put("dateLabel", m.dateLabel)
                        put("status", m.status.name)
                        put("liveMinute", m.liveMinute)
                        put("homeScore", m.homeScore ?: JSONObject.NULL)
                        put("awayScore", m.awayScore ?: JSONObject.NULL)
                        put("roundAr", m.roundAr)
                        put("roundEn", m.roundEn)
                        put("stadiumAr", m.stadiumAr)
                        put("stadiumEn", m.stadiumEn)
                        put("refereeAr", m.refereeAr)
                        put("refereeEn", m.refereeEn)
                        put("homeFormation", m.homeFormation)
                        put("awayFormation", m.awayFormation)
                        put("homeLineup", encodeLineup(m.homeLineup))
                        put("awayLineup", encodeLineup(m.awayLineup))
                        put("events", encodeEvents(m.events))
                        put("countdownSeconds", m.countdownSeconds)
                        put("externalEventId", m.externalEventId ?: "")
                        put("isFromApi", m.isFromApi)
                    }
                )
            }
            root.put("matches", mArr)

            val sObj = JSONObject()
            standings.forEach { (lgId, rows) ->
                val arr = JSONArray()
                rows.forEach { r ->
                    arr.put(
                        JSONObject().apply {
                            put("rank", r.rank)
                            put("teamId", r.teamId)
                            put("played", r.played)
                            put("won", r.won)
                            put("drawn", r.drawn)
                            put("lost", r.lost)
                            put("gf", r.goalsFor)
                            put("ga", r.goalsAgainst)
                            put("pts", r.points)
                            put("zone", r.zone)
                        }
                    )
                }
                sObj.put(lgId, arr)
            }
            root.put("standings", sObj)

            val lObj = JSONObject()
            leaders.forEach { (lgId, data) ->
                lObj.put(
                    lgId,
                    JSONObject().apply {
                        put("scorers", encodeScorerList(data.scorers))
                        put("assists", encodeScorerList(data.assists))
                    }
                )
            }
            root.put("leaders", lObj)

            val nArr = JSONArray()
            news.filter { it.isFromApi }.take(25).forEach { art ->
                nArr.put(
                    JSONObject().apply {
                        put("id", art.id)
                        put("titleAr", art.titleAr)
                        put("titleEn", art.titleEn)
                        put("summaryAr", art.summaryAr)
                        put("summaryEn", art.summaryEn)
                        put("bodyAr", art.bodyAr)
                        put("bodyEn", art.bodyEn)
                        put("timeAgoAr", art.timeAgoAr)
                        put("timeAgoEn", art.timeAgoEn)
                        put("category", art.category)
                        put("teamIds", JSONArray(art.teamIds))
                        put("isHero", art.isHero)
                        put("imageUrl", art.imageUrl ?: "")
                        put("articleUrl", art.articleUrl ?: "")
                        put("isFromApi", art.isFromApi)
                    }
                )
            }
            root.put("news", nArr)

            val trArr = JSONArray()
            transfers.take(40).forEach { tr ->
                trArr.put(
                    JSONObject().apply {
                        put("id", tr.id)
                        put("playerNameAr", tr.playerNameAr)
                        put("playerNameEn", tr.playerNameEn)
                        put("fromTeamId", tr.fromTeamId)
                        put("toTeamId", tr.toTeamId)
                        put("fee", tr.fee)
                        put("dateLabel", tr.dateLabel)
                        put("isConfirmed", tr.isConfirmed)
                        put("contractUntil", tr.contractUntil)
                    }
                )
            }
            root.put("transfers", trArr)

            cacheFile.writeText(root.toString())
        }
    }

    private fun parseScorerList(arr: JSONArray?): List<ScorerStat> {
        if (arr == null) return emptyList()
        val list = mutableListOf<ScorerStat>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list.add(
                ScorerStat(
                    rank = o.optInt("rank", i + 1),
                    playerId = o.optString("playerId").ifBlank { null },
                    nameAr = o.optString("nameAr"),
                    nameEn = o.optString("nameEn"),
                    teamId = o.optString("teamId"),
                    value = o.optInt("value", 0),
                    espnAthleteId = o.optString("espnAthleteId").ifBlank { null },
                    headshotUrl = o.optString("headshotUrl").ifBlank { null }
                )
            )
        }
        return list
    }

    suspend fun mergeTodayMatches(
        freshMatches: List<Match>,
        lastUpdatedLabel: String
    ) = withContext(Dispatchers.IO) {
        if (freshMatches.isEmpty()) return@withContext
        runCatching {
            val existing = loadSnapshot()
            val mergedById = LinkedHashMap<String, Match>()
            existing?.matches.orEmpty().forEach { mergedById[it.id] = it }
            freshMatches.forEach { fresh ->
                val prev = mergedById[fresh.id]
                mergedById[fresh.id] = fresh.copy(
                    homeLineup = fresh.homeLineup.ifEmpty { prev?.homeLineup.orEmpty() },
                    awayLineup = fresh.awayLineup.ifEmpty { prev?.awayLineup.orEmpty() },
                    events = fresh.events.ifEmpty { prev?.events.orEmpty() },
                    homeFormation = fresh.homeFormation.ifBlank { prev?.homeFormation ?: "4-3-3" },
                    awayFormation = fresh.awayFormation.ifBlank { prev?.awayFormation ?: "4-3-3" }
                )
            }
            saveSnapshot(
                matches = mergedById.values.toList(),
                standings = existing?.standings.orEmpty(),
                leaders = existing?.leaders.orEmpty(),
                news = existing?.news.orEmpty(),
                newsLanguageCode = existing?.newsLanguageCode,
                lastUpdatedLabel = lastUpdatedLabel,
                transfers = existing?.transfers.orEmpty()
            )
        }
    }

    private fun parseEvents(arr: JSONArray?): List<MatchEvent> {
        if (arr == null) return emptyList()
        val list = mutableListOf<MatchEvent>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list.add(
                MatchEvent(
                    minute = o.optInt("m", 0),
                    isHome = o.optBoolean("ih", true),
                    type = o.optString("t", "goal"),
                    playerAr = o.optString("pa"),
                    playerEn = o.optString("pe"),
                    assistName = o.optString("as").ifBlank { null },
                    clockLabel = o.optString("cl").ifBlank { null },
                    detailText = o.optString("dt").ifBlank { null }
                )
            )
        }
        return list
    }

    private fun encodeEvents(list: List<MatchEvent>): JSONArray {
        val arr = JSONArray()
        list.take(60).forEach { ev ->
            arr.put(
                JSONObject().apply {
                    put("m", ev.minute)
                    put("ih", ev.isHome)
                    put("t", ev.type)
                    put("pa", ev.playerAr)
                    put("pe", ev.playerEn)
                    if (!ev.assistName.isNullOrBlank()) put("as", ev.assistName)
                    if (!ev.clockLabel.isNullOrBlank()) put("cl", ev.clockLabel)
                    if (!ev.detailText.isNullOrBlank()) put("dt", ev.detailText)
                }
            )
        }
        return arr
    }

    private fun parseLineup(arr: JSONArray?): List<PitchPlayerNode> {
        if (arr == null) return emptyList()
        val list = mutableListOf<PitchPlayerNode>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val statsArr = o.optJSONArray("ms")
            val stats = mutableListOf<Pair<String, String>>()
            if (statsArr != null) {
                for (j in 0 until statsArr.length()) {
                    val s = statsArr.optJSONObject(j) ?: continue
                    val k = s.optString("k")
                    val v = s.optString("v")
                    if (k.isNotBlank()) stats.add(k to v)
                }
            }
            list.add(
                PitchPlayerNode(
                    playerId = o.optString("pid").ifBlank { null },
                    nameAr = o.optString("na"),
                    nameEn = o.optString("ne"),
                    number = o.optInt("num", 0),
                    positionCode = o.optString("pos", "MF"),
                    xFraction = o.optDouble("x", 0.5).toFloat(),
                    yFraction = o.optDouble("y", 0.5).toFloat(),
                    isCaptain = o.optBoolean("cap", false),
                    espnAthleteId = o.optString("aid").ifBlank { null },
                    headshotUrl = o.optString("hs").ifBlank { null },
                    fullNameEn = o.optString("fn").ifBlank { null },
                    matchStats = stats
                )
            )
        }
        return list
    }

    private fun encodeLineup(list: List<PitchPlayerNode>): JSONArray {
        val arr = JSONArray()
        list.take(15).forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("pid", p.playerId ?: "")
                    put("na", p.nameAr)
                    put("ne", p.nameEn)
                    put("num", p.number)
                    put("pos", p.positionCode)
                    put("x", p.xFraction.toDouble())
                    put("y", p.yFraction.toDouble())
                    put("cap", p.isCaptain)
                    put("aid", p.espnAthleteId ?: "")
                    put("hs", p.headshotUrl ?: "")
                    put("fn", p.fullNameEn ?: "")
                    if (p.matchStats.isNotEmpty()) {
                        val msArr = JSONArray()
                        p.matchStats.take(14).forEach { (k, v) ->
                            msArr.put(JSONObject().put("k", k).put("v", v))
                        }
                        put("ms", msArr)
                    }
                }
            )
        }
        return arr
    }

    private fun encodeScorerList(list: List<ScorerStat>): JSONArray {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("rank", s.rank)
                    put("playerId", s.playerId ?: "")
                    put("nameAr", s.nameAr)
                    put("nameEn", s.nameEn)
                    put("teamId", s.teamId)
                    put("value", s.value)
                    put("espnAthleteId", s.espnAthleteId ?: "")
                    put("headshotUrl", s.headshotUrl ?: "")
                }
            )
        }
        return arr
    }
}
