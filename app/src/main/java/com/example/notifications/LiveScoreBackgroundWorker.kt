package com.example.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.AppLanguage
import com.example.data.LiveSportsApi
import com.example.data.LocalCacheStore
import com.example.data.Match
import com.example.data.MatchStatus
import com.example.data.NotificationType
import com.example.data.PreferencesStore
import com.example.data.SportsRepository
import com.example.widget.GlLiveAppWidgetProvider
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Play-policy-compliant background worker using WorkManager to check today's live scores,
 * persist fresh snapshots into LocalCacheStore, update the home screen widget, and notify
 * the user of goals, red cards, confirmed lineups, kickoffs, and full-time results for
 * alerted matches and favorite clubs.
 */
class LiveScoreBackgroundWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return runCatching {
            val settings = PreferencesStore(applicationContext).settingsFlow.first()
            val matches = LiveSportsApi.fetchMatchesForDayOffset(0, forceRefresh = true)
            if (matches.isEmpty()) return Result.success()

            val timeLabel = SimpleDateFormat("HH:mm", Locale.US).format(Date())

            // Sync fresh matches directly into the offline cache so opening the app is instant
            val enrichedMatches = mutableListOf<Match>()
            val prefs = applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val prevRaw = prefs.getString(KEY_SNAPSHOTS, null)
            val prevJson = if (!prevRaw.isNullOrBlank()) {
                runCatching { JSONObject(prevRaw) }.getOrDefault(JSONObject())
            } else {
                null
            }
            val nextJson = JSONObject()
            val lang = settings.language
            val canNotify = NotificationHelper.hasNotificationPermission(applicationContext)

            val nowCal = java.util.Calendar.getInstance()
            val nowMinutesOfDay = nowCal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + nowCal.get(java.util.Calendar.MINUTE)

            // Fetch summaries only for tracked matches when lineup or red-card alerts are enabled
            var summaryFetches = 0
            matches.forEach { rawMatch ->
                var m = rawMatch
                val isFavoriteMatch = settings.favoriteTeamIds.contains(m.homeTeamId) ||
                    settings.favoriteTeamIds.contains(m.awayTeamId)
                val matchPrefs = settings.matchAlertPrefs[m.id]
                val hasCustomPrefs = matchPrefs != null && matchPrefs.hasAnyEnabled
                val isTracked = if (settings.favoritesOnlyAlerts) {
                    isFavoriteMatch || hasCustomPrefs
                } else {
                    isFavoriteMatch || settings.alertedMatchIds.contains(m.id) || hasCustomPrefs
                }

                val allowKickoff15m = matchPrefs?.kickoff15m ?: settings.kickoffAlerts
                val allowGoals = matchPrefs?.goals ?: settings.goalAlerts
                val allowRed = matchPrefs?.redCards ?: settings.redCardAlerts
                val allowFullTime = matchPrefs?.fullTime ?: settings.kickoffAlerts

                val needSummaryCheck = isTracked && canNotify && prevJson != null &&
                    (settings.lineupAlerts || allowRed) &&
                    m.externalEventId != null &&
                    m.status != MatchStatus.FINISHED &&
                    summaryFetches < 4

                if (needSummaryCheck) {
                    val prevObj = prevJson?.optJSONObject(m.id)
                    val lineupAlreadySeen = prevObj?.optBoolean("lu", false) == true
                    val shouldCheckLineup = settings.lineupAlerts && !lineupAlreadySeen
                    val shouldCheckRed = allowRed && m.status == MatchStatus.LIVE
                    if (shouldCheckLineup || shouldCheckRed) {
                        summaryFetches++
                        val league = SportsRepository.leagueById(m.leagueId)
                        val summary = runCatching {
                            LiveSportsApi.fetchMatchSummary(league, m.externalEventId!!, m.homeTeamId)
                        }.getOrNull()
                        if (summary != null) {
                            m = m.copy(
                                events = summary.events.ifEmpty { m.events },
                                homeLineup = summary.homeLineup.ifEmpty { m.homeLineup },
                                awayLineup = summary.awayLineup.ifEmpty { m.awayLineup },
                                homeFormation = summary.homeFormation ?: m.homeFormation,
                                awayFormation = summary.awayFormation ?: m.awayFormation
                            )
                        }
                    }
                }
                enrichedMatches.add(m)

                val hScore = m.homeScore ?: -1
                val aScore = m.awayScore ?: -1
                val redCount = m.events.count { it.type == "red" }
                val hasLineup = m.homeLineup.isNotEmpty() || m.awayLineup.isNotEmpty()
                val prevObj = prevJson?.optJSONObject(m.id)
                var firedK15 = prevObj?.optBoolean("k15", false) == true
                var firedFt = prevObj?.optBoolean("ft", false) == true

                val homeName = SportsRepository.teamById(m.homeTeamId).displayShortName(lang)
                val awayName = SportsRepository.teamById(m.awayTeamId).displayShortName(lang)

                // Independent 15-minute pre-kickoff reminder (can fire even on first appearance if upcoming soon)
                val kickoffMinutesOfDay = m.hour24 * 60 + m.minute
                val minsUntilKickoff = kickoffMinutesOfDay - nowMinutesOfDay
                if (canNotify && isTracked && allowKickoff15m && !firedK15 &&
                    m.status == MatchStatus.UPCOMING && minsUntilKickoff in 0..15
                ) {
                    val title = if (lang == AppLanguage.AR) "تبدأ خلال $minsUntilKickoff دقيقة!" else "Kickoff in $minsUntilKickoff min!"
                    val body = "$homeName × $awayName"
                    NotificationHelper.sendInstantNotification(
                        context = applicationContext,
                        type = NotificationType.KICKOFF,
                        title = title,
                        body = body,
                        matchId = m.id,
                        language = lang
                    )
                    firedK15 = true
                }

                if (canNotify && isTracked && prevJson != null && prevObj != null) {
                    val prevStatus = prevObj.optString("s")
                    val prevH = prevObj.optInt("h", -1)
                    val prevA = prevObj.optInt("a", -1)
                    val prevRc = prevObj.optInt("rc", 0)
                    val prevLu = prevObj.optBoolean("lu", false)

                    when {
                        allowGoals && hScore >= 0 && aScore >= 0 && prevH >= 0 && prevA >= 0 &&
                            (hScore > prevH || aScore > prevA) -> {
                            val scorerSide = if (hScore > prevH) homeName else awayName
                            val title = if (lang == AppLanguage.AR) "هدف! $scorerSide" else "GOAL! $scorerSide"
                            val body = "$homeName $hScore - $aScore $awayName (${m.liveMinute}')"
                            NotificationHelper.sendInstantNotification(
                                context = applicationContext,
                                type = NotificationType.GOAL,
                                title = title,
                                body = body,
                                matchId = m.id,
                                language = lang,
                                goalSoundMode = settings.goalSoundMode
                            )
                        }
                        allowRed && redCount > prevRc -> {
                            val lastRed = m.events.lastOrNull { it.type == "red" }
                            val side = when {
                                lastRed == null -> "$homeName vs $awayName"
                                lastRed.isHome -> homeName
                                else -> awayName
                            }
                            val player = lastRed?.displayPlayer(lang).orEmpty()
                            val title = if (lang == AppLanguage.AR) "بطاقة حمراء! $side" else "Red Card! $side"
                            val body = if (player.isNotBlank()) {
                                "$player (${lastRed?.minute ?: m.liveMinute}') • $homeName ${m.homeScore ?: 0} - ${m.awayScore ?: 0} $awayName"
                            } else {
                                "$homeName ${m.homeScore ?: 0} - ${m.awayScore ?: 0} $awayName"
                            }
                            NotificationHelper.sendInstantNotification(
                                context = applicationContext,
                                type = NotificationType.RED_CARD,
                                title = title,
                                body = body,
                                matchId = m.id,
                                language = lang
                            )
                        }
                        settings.lineupAlerts && hasLineup && !prevLu && m.status != MatchStatus.FINISHED -> {
                            val title = if (lang == AppLanguage.AR) "صدرت التشكيلة الرسمية" else "Official Lineups Confirmed"
                            val body = "$homeName (${m.homeFormation}) vs $awayName (${m.awayFormation})"
                            NotificationHelper.sendInstantNotification(
                                context = applicationContext,
                                type = NotificationType.LINEUP,
                                title = title,
                                body = body,
                                matchId = m.id,
                                language = lang
                            )
                        }
                        settings.kickoffAlerts && prevStatus == MatchStatus.UPCOMING.name && m.status == MatchStatus.LIVE -> {
                            val title = if (lang == AppLanguage.AR) "انطلاق المباراة" else "Kickoff!"
                            val body = "$homeName vs $awayName"
                            NotificationHelper.sendInstantNotification(
                                context = applicationContext,
                                type = NotificationType.KICKOFF,
                                title = title,
                                body = body,
                                matchId = m.id,
                                language = lang
                            )
                        }
                        allowFullTime && !firedFt && prevStatus != MatchStatus.FINISHED.name && m.status == MatchStatus.FINISHED -> {
                            val title = if (lang == AppLanguage.AR) "نهاية المباراة" else "Full Time"
                            val body = "$homeName ${m.homeScore ?: 0} - ${m.awayScore ?: 0} $awayName"
                            NotificationHelper.sendInstantNotification(
                                context = applicationContext,
                                type = NotificationType.KICKOFF,
                                title = title,
                                body = body,
                                matchId = m.id,
                                language = lang
                            )
                            firedFt = true
                        }
                    }
                }

                val entry = JSONObject()
                    .put("s", m.status.name)
                    .put("h", hScore)
                    .put("a", aScore)
                    .put("rc", redCount)
                    .put("lu", hasLineup)
                    .put("k15", firedK15)
                    .put("ft", firedFt)
                nextJson.put(m.id, entry)
            }

            // Persist merged matches into offline cache & refresh widget
            LocalCacheStore(applicationContext).mergeTodayMatches(enrichedMatches, timeLabel)
            GlLiveAppWidgetProvider.updateFromMatches(
                context = applicationContext,
                matches = enrichedMatches,
                favoriteTeamIds = settings.favoriteTeamIds,
                language = settings.language,
                lastUpdatedLabel = timeLabel
            )

            prefs.edit().putString(KEY_SNAPSHOTS, nextJson.toString()).apply()
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "gl_live_background_scores"
        private const val PREFS_NAME = "gl_live_bg_snapshots"
        private const val KEY_SNAPSHOTS = "today_snapshots"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<LiveScoreBackgroundWorker>(
                15, TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
