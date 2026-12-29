package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.AppLanguage
import com.example.data.LiveSportsApi
import com.example.data.Match
import com.example.data.MatchStatus
import com.example.data.PreferencesStore
import com.example.data.SportsRepository
import com.example.notifications.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GlLiveAppWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WIDGET_REFRESH) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val settings = PreferencesStore(context).settingsFlow.first()
                    val matches = LiveSportsApi.fetchMatchesForDayOffset(0, forceRefresh = true)
                    if (matches.isNotEmpty()) {
                        val label = SimpleDateFormat("HH:mm", Locale.US).format(Date())
                        updateFromMatches(
                            context = context,
                            matches = matches,
                            favoriteTeamIds = settings.favoriteTeamIds,
                            language = settings.language,
                            lastUpdatedLabel = label
                        )
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rowsRaw = prefs.getString(KEY_ROWS_JSON, null)
        val league = prefs.getString(KEY_LEAGUE, null) ?: "افتح GL Live لتحميل المباريات"
        val updated = prefs.getString(KEY_UPDATED, "") ?: ""
        val status = prefs.getString(KEY_STATUS, null) ?: "مباشر"

        val parsedRows = mutableListOf<WidgetRow>()
        if (!rowsRaw.isNullOrBlank()) {
            runCatching {
                val arr = JSONArray(rowsRaw)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    parsedRows.add(
                        WidgetRow(
                            matchId = obj.optString("id"),
                            home = obj.optString("h"),
                            away = obj.optString("a"),
                            score = obj.optString("s"),
                            status = obj.optString("st"),
                            isLive = obj.optBoolean("lv", false),
                            isFav = obj.optBoolean("fv", false)
                        )
                    )
                }
            }
        }

        // Fallback if upgrading from older single-match cache
        if (parsedRows.isEmpty()) {
            val oldHome = prefs.getString(KEY_HOME, null)
            if (!oldHome.isNullOrBlank()) {
                parsedRows.add(
                    WidgetRow(
                        matchId = prefs.getString(KEY_MATCH_ID, "").orEmpty(),
                        home = oldHome,
                        away = prefs.getString(KEY_AWAY, "").orEmpty(),
                        score = prefs.getString(KEY_SCORE, "—").orEmpty(),
                        status = status
                    )
                )
            }
        }

        val rowIds = listOf(
            Triple(R.id.widget_row_1, R.id.widget_home_team, R.id.widget_away_team) to R.id.widget_score,
            Triple(R.id.widget_row_2, R.id.widget_home_team_2, R.id.widget_away_team_2) to R.id.widget_score_2,
            Triple(R.id.widget_row_3, R.id.widget_home_team_3, R.id.widget_away_team_3) to R.id.widget_score_3
        )

        for (widgetId in appWidgetIds) {
            val hasLiveRow = parsedRows.any { it.isLive }
            val views = RemoteViews(context.packageName, R.layout.widget_gl_live).apply {
                setTextViewText(R.id.widget_status, status)
                setTextColor(R.id.widget_status, if (hasLiveRow) 0xFFFF5A5F.toInt() else 0xFFFFD166.toInt())
                setTextViewText(R.id.widget_league, league)
                setTextViewText(R.id.widget_updated, updated)

                val refreshIntent = Intent(context, GlLiveAppWidgetProvider::class.java).apply {
                    action = ACTION_WIDGET_REFRESH
                }
                val refreshPending = PendingIntent.getBroadcast(
                    context,
                    widgetId + 1000,
                    refreshIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPending)

                val rootOpenIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val rootPending = PendingIntent.getActivity(
                    context,
                    widgetId,
                    rootOpenIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                setOnClickPendingIntent(R.id.widget_root, rootPending)

                if (parsedRows.isEmpty()) {
                    setTextViewText(R.id.widget_home_team, "GL Live")
                    setTextViewText(R.id.widget_away_team, "")
                    setTextViewText(R.id.widget_score, "—")
                    setViewVisibility(R.id.widget_row_2, View.GONE)
                    setViewVisibility(R.id.widget_row_3, View.GONE)
                } else {
                    rowIds.forEachIndexed { idx, (ids, scoreId) ->
                        val row = parsedRows.getOrNull(idx)
                        if (row == null) {
                            setViewVisibility(ids.first, View.GONE)
                        } else {
                            setViewVisibility(ids.first, View.VISIBLE)
                            val homeLabel = if (row.isFav) "★ ${row.home}" else row.home
                            setTextViewText(ids.second, homeLabel)
                            setTextViewText(ids.third, row.away)
                            setTextViewText(scoreId, if (row.isLive) "${row.score}" else row.score)
                            val scoreColor = when {
                                row.isLive -> 0xFFFF5A5F.toInt()
                                idx == 0 -> 0xFFFFD166.toInt()
                                else -> 0xFFFFFFFF.toInt()
                            }
                            setTextColor(scoreId, scoreColor)

                            val matchIntent = Intent(context, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                if (row.matchId.isNotBlank()) {
                                    putExtra(NotificationHelper.EXTRA_MATCH_ID, row.matchId)
                                }
                            }
                            val matchPending = PendingIntent.getActivity(
                                context,
                                widgetId * 10 + idx + 1,
                                matchIntent,
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                            )
                            setOnClickPendingIntent(ids.first, matchPending)
                        }
                    }
                }
            }
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }

    private data class WidgetRow(
        val matchId: String,
        val home: String,
        val away: String,
        val score: String,
        val status: String,
        val isLive: Boolean = false,
        val isFav: Boolean = false
    )

    companion object {
        const val ACTION_WIDGET_REFRESH = "com.example.widget.ACTION_WIDGET_REFRESH"
        private const val PREFS_NAME = "gl_live_widget_prefs"
        private const val KEY_HOME = "home"
        private const val KEY_AWAY = "away"
        private const val KEY_SCORE = "score"
        private const val KEY_STATUS = "status"
        private const val KEY_LEAGUE = "league"
        private const val KEY_UPDATED = "updated"
        private const val KEY_MATCH_ID = "match_id"
        private const val KEY_ROWS_JSON = "rows_json"

        fun updateFromMatches(
            context: Context,
            matches: List<Match>,
            favoriteTeamIds: Set<String>,
            language: AppLanguage,
            lastUpdatedLabel: String?
        ) {
            if (matches.isEmpty()) return

            val prioritized = matches
                .sortedWith(
                    compareByDescending<Match> {
                        (it.status == MatchStatus.LIVE || it.status == MatchStatus.HALFTIME) &&
                            (favoriteTeamIds.contains(it.homeTeamId) || favoriteTeamIds.contains(it.awayTeamId))
                    }.thenByDescending {
                        it.status == MatchStatus.LIVE || it.status == MatchStatus.HALFTIME
                    }.thenByDescending {
                        favoriteTeamIds.contains(it.homeTeamId) || favoriteTeamIds.contains(it.awayTeamId)
                    }.thenByDescending {
                        it.dayOffset == 0
                    }.thenBy {
                        SportsRepository.leagueById(it.leagueId).priority
                    }
                )
                .take(3)

            val spotlight = prioritized.first()
            val arr = JSONArray()
            prioritized.forEach { m ->
                val isLive = m.status == MatchStatus.LIVE || m.status == MatchStatus.HALFTIME
                val isFav = favoriteTeamIds.contains(m.homeTeamId) || favoriteTeamIds.contains(m.awayTeamId)
                val obj = JSONObject()
                    .put("id", m.id)
                    .put("h", SportsRepository.teamById(m.homeTeamId).displayShortName(language))
                    .put("a", SportsRepository.teamById(m.awayTeamId).displayShortName(language))
                    .put("s", formatScore(m))
                    .put("st", formatStatus(m, language))
                    .put("lv", isLive)
                    .put("fv", isFav)
                arr.put(obj)
            }

            val league = SportsRepository.leagueById(spotlight.leagueId).displayName(language)
            val status = formatStatus(spotlight, language)
            val updated = if (!lastUpdatedLabel.isNullOrBlank()) {
                if (language == AppLanguage.AR) "تحديث $lastUpdatedLabel" else "Upd $lastUpdatedLabel"
            } else ""

            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putString(KEY_HOME, SportsRepository.teamById(spotlight.homeTeamId).displayShortName(language))
                .putString(KEY_AWAY, SportsRepository.teamById(spotlight.awayTeamId).displayShortName(language))
                .putString(KEY_SCORE, formatScore(spotlight))
                .putString(KEY_STATUS, status)
                .putString(KEY_LEAGUE, league)
                .putString(KEY_UPDATED, updated)
                .putString(KEY_MATCH_ID, spotlight.id)
                .putString(KEY_ROWS_JSON, arr.toString())
                .apply()

            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, GlLiveAppWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                val intent = Intent(context, GlLiveAppWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            }
        }

        private fun formatScore(match: Match): String {
            return if (match.homeScore != null && match.awayScore != null) {
                "${match.homeScore} - ${match.awayScore}"
            } else {
                "${match.hour24.toString().padStart(2, '0')}:${match.minute.toString().padStart(2, '0')}"
            }
        }

        private fun formatStatus(match: Match, lang: AppLanguage): String = when (match.status) {
            MatchStatus.LIVE -> "${match.liveMinute}' ${if (lang == AppLanguage.AR) "مباشر" else "LIVE"}"
            MatchStatus.HALFTIME -> if (lang == AppLanguage.AR) "شوط أول" else "HT"
            MatchStatus.FINISHED -> if (lang == AppLanguage.AR) "انتهت" else "FT"
            MatchStatus.UPCOMING -> if (lang == AppLanguage.AR) "قادمة" else "SOON"
        }
    }
}
