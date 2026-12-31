package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Stadium
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.AppStrings
import com.example.data.FanComment
import com.example.data.LeagueLeadersData
import com.example.data.LiveRosterPlayer
import com.example.data.Match
import com.example.data.MatchStatus
import com.example.data.MatchSummaryData
import com.example.data.PitchPlayerNode
import com.example.data.PlayerPositionGroup
import com.example.data.SportsRepository
import com.example.data.StandingRow
import com.example.data.UserSettings
import com.example.ui.components.AnimatedLivePulseDot
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FootballPitchView
import com.example.ui.components.FormResultRow
import com.example.ui.components.H2HRowItem
import com.example.ui.components.H2HSummaryBar
import com.example.ui.components.LeagueBadge
import com.example.ui.components.LineupComparisonCard
import com.example.ui.components.LineupGroupedListView
import com.example.ui.components.LineupPlayerQuickSheet
import com.example.ui.components.MatchClockTimelineBar
import com.example.ui.components.MatchEventsSummaryStrip
import com.example.ui.components.MatchLineupShimmerSkeleton
import com.example.ui.components.MatchListShimmerSkeleton
import com.example.ui.components.MatchMomentumChartCard
import com.example.ui.components.MatchShareBottomSheet
import com.example.ui.components.MatchStatsShimmerSkeleton
import com.example.ui.components.MatchTopRatingsPodiumCard
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.PlayerDuelRadarCard
import com.example.ui.components.PreMatchSummaryCard
import com.example.ui.components.ShareCardStyle
import com.example.ui.components.SubPlayerRow
import com.example.ui.components.TeamCrest
import com.example.data.MatchAlertPrefs
import com.example.ui.components.MatchAlertSettingsDialog
import com.example.ui.components.safeAddMatchToCalendar
import com.example.ui.components.shareMatchCardImage
import com.example.ui.theme.DisplayLatinFontFamily
import com.example.ui.theme.LiveCoral
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchDetailScreen(
    match: Match,
    comments: List<FanComment>,
    liveStandings: List<StandingRow>? = null,
    liveLeaders: LeagueLeadersData? = null,
    matchSummary: MatchSummaryData? = null,
    isLoadingSummary: Boolean = false,
    settings: UserSettings,
    strings: AppStrings,
    formatTime: (Int, Int) -> String,
    onBack: () -> Unit,
    onToggleAlert: (Match) -> Unit,
    onTeamClick: (String) -> Unit,
    onPlayerClick: (String) -> Unit,
    onLeagueClick: (String) -> Unit,
    onAddComment: (String) -> Unit,
    onVoteMatch: (String) -> Unit = {},
    onSavePrediction: (Int, Int) -> Unit = { _, _ -> },
    onLoadStandings: () -> Unit = {},
    onLoadSummary: () -> Unit = {},
    onForceRefreshSummary: () -> Unit = {},
    onUpdateMatchAlertPrefs: (Match, MatchAlertPrefs) -> Unit = { _, _ -> }
) {
    BackHandler(onBack = onBack)
    LaunchedEffect(match.leagueId) { onLoadStandings() }
    LaunchedEffect(match.id) { onLoadSummary() }

    val context = LocalContext.current
    val lang = settings.language
    val league = SportsRepository.leagueById(match.leagueId)
    val home = SportsRepository.teamById(match.homeTeamId)
    val away = SportsRepository.teamById(match.awayTeamId)
    val isAlerted = settings.alertedMatchIds.contains(match.id)
    val currentMatchAlertPrefs = settings.matchAlertPrefs[match.id] ?: MatchAlertPrefs(
        kickoff15m = settings.kickoffAlerts,
        goals = settings.goalAlerts,
        redCards = settings.redCardAlerts,
        fullTime = settings.kickoffAlerts
    )

    var selectedTab by remember { mutableIntStateOf(0) }
    var lineupViewScope by remember { mutableIntStateOf(1) } // 1 = Home, 2 = Away
    var lineupAsList by remember { mutableStateOf(false) }
    var commentDraft by remember { mutableStateOf("") }
    var selectedScorerPlayer by remember { mutableStateOf<Pair<LiveRosterPlayer, String>?>(null) }
    var selectedPitchNode by remember { mutableStateOf<Pair<PitchPlayerNode, Boolean>?>(null) }
    var showShareSheet by remember { mutableStateOf(false) }
    var showAlertPrefsDialog by remember { mutableStateOf(false) }

    val rawEvents = matchSummary?.events?.takeIf { it.isNotEmpty() } ?: match.events
    val effectiveEvents = remember(rawEvents) {
        rawEvents.filterNot { ev ->
            (ev.type == "goal" || ev.type == "own_goal") &&
                ev.playerEn.equals("Goal", ignoreCase = true) &&
                ev.playerAr.equals("Goal", ignoreCase = true)
        }
    }
    val effectiveHomeLineup = matchSummary?.homeLineup?.takeIf { it.isNotEmpty() } ?: match.homeLineup
    val effectiveAwayLineup = matchSummary?.awayLineup?.takeIf { it.isNotEmpty() } ?: match.awayLineup
    val effectiveHomeFormation = matchSummary?.homeFormation ?: match.homeFormation
    val effectiveAwayFormation = matchSummary?.awayFormation ?: match.awayFormation
    val stadiumText = matchSummary?.venue ?: match.displayStadium(lang)
    val isMatchStarted = match.status != MatchStatus.UPCOMING
    val statusBadgeLabel = when (match.status) {
        MatchStatus.LIVE -> "${match.liveMinute}' • ${strings.live}"
        MatchStatus.HALFTIME -> strings.halftime
        MatchStatus.FINISHED -> strings.finished
        MatchStatus.UPCOMING -> match.dateLabel
    }

    val openCalendarReminder = {
        safeAddMatchToCalendar(
            context = context,
            match = match,
            league = league,
            home = home,
            away = away,
            stadiumText = stadiumText,
            appName = strings.appName,
            lang = lang
        )
    }

    val tabs = listOf(
        strings.details to Icons.Rounded.Info,
        strings.matchEvents to Icons.Rounded.SportsSoccer,
        strings.statistics to Icons.Rounded.BarChart,
        strings.probableLineups to Icons.Rounded.Groups,
        strings.standings to Icons.Rounded.Leaderboard,
        strings.scorers to Icons.Rounded.EmojiEvents
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Match Top Header Card with subtle dual-team ambient glow
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                home.primaryColor.copy(alpha = 0.11f),
                                Color.Transparent,
                                away.primaryColor.copy(alpha = 0.11f)
                            )
                        )
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onLeagueClick(league.id) },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LeagueBadge(league = league, size = 22.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = league.displayName(lang),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (match.status == MatchStatus.UPCOMING) {
                        IconButton(
                            onClick = openCalendarReminder,
                            modifier = Modifier.testTag("match_add_calendar_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EventAvailable,
                                contentDescription = if (lang == AppLanguage.AR) "إضافة للتقويم" else "Add to calendar",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    IconButton(
                        onClick = { onToggleAlert(match) },
                        modifier = Modifier.testTag("match_alert_bell_button")
                    ) {
                        Icon(
                            imageVector = if (isAlerted) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                            contentDescription = strings.notifications,
                            tint = if (isAlerted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = { showAlertPrefsDialog = true },
                        modifier = Modifier.testTag("match_alert_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = if (lang == AppLanguage.AR) "تخصيص تنبيهات المباراة" else "Customize match alerts",
                            tint = if (settings.matchAlertPrefs.containsKey(match.id)) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { showShareSheet = true },
                        modifier = Modifier.testTag("match_share_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share")
                    }
                }

                // Teams & Score / Countdown
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onTeamClick(home.id) }
                    ) {
                        Text(
                            text = home.displayShortName(lang),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(8.dp))
                        TeamCrest(team = home, size = 56.dp)
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(124.dp)
                    ) {
                        when (match.status) {
                            MatchStatus.LIVE, MatchStatus.HALFTIME -> {
                                Text(
                                    text = "${match.homeScore ?: 0}  -  ${match.awayScore ?: 0}",
                                    fontFamily = DisplayLatinFontFamily,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(LiveCoral.copy(alpha = 0.14f))
                                        .padding(horizontal = 10.dp, vertical = 3.dp)
                                ) {
                                    AnimatedLivePulseDot(size = 7.dp)
                                    Text(
                                        text = statusBadgeLabel,
                                        color = LiveCoral,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            MatchStatus.FINISHED -> {
                                Text(
                                    text = "${match.homeScore ?: 0}  -  ${match.awayScore ?: 0}",
                                    fontFamily = DisplayLatinFontFamily,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(strings.finished, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                            }
                            MatchStatus.UPCOMING -> {
                                Text(
                                    text = formatTime(match.hour24, match.minute),
                                    fontFamily = DisplayLatinFontFamily,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(6.dp))
                                val h = (match.countdownSeconds / 3600).toString().padStart(2, '0')
                                val m = ((match.countdownSeconds % 3600) / 60).toString().padStart(2, '0')
                                val s = (match.countdownSeconds % 60).toString().padStart(2, '0')
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = "$h : $m : $s",
                                        fontFamily = DisplayLatinFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onTeamClick(away.id) }
                    ) {
                        Text(
                            text = away.displayShortName(lang),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(8.dp))
                        TeamCrest(team = away, size = 56.dp)
                    }
                }

                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    edgePadding = 12.dp,
                    containerColor = MaterialTheme.colorScheme.surface,
                    indicator = { tabPositions ->
                        if (selectedTab < tabPositions.size) {
                            SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                ) {
                    tabs.forEachIndexed { idx, (title, icon) ->
                        val isSelected = selectedTab == idx
                        val tabColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        Tab(
                            selected = isSelected,
                            onClick = { selectedTab = idx },
                            modifier = Modifier.testTag("match_detail_tab_$idx"),
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = title,
                                        tint = tabColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        title,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = tabColor,
                                        maxLines = 1
                                    )
                                    if (idx == 1 && effectiveEvents.isNotEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = effectiveEvents.size.toString(),
                                                fontFamily = DisplayLatinFontFamily,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }

        PullToRefreshBox(
            isRefreshing = isLoadingSummary,
            onRefresh = onForceRefreshSummary,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 700.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            // Pre-match calendar reminder card for upcoming matches
                            if (match.status == MatchStatus.UPCOMING) {
                                item(key = "prematch_reminder") {
                                    PreMatchReminderCard(
                                        lang = lang,
                                        isAlerted = isAlerted,
                                        kickoffTimeText = formatTime(match.hour24, match.minute),
                                        onAddToCalendar = openCalendarReminder,
                                        onToggleAlert = { onToggleAlert(match) }
                                    )
                                }
                            }

                            val h2h = matchSummary?.headToHead.orEmpty()
                            val hForm = matchSummary?.homeForm?.takeIf { it.isNotEmpty() } ?: home.lastFive
                            val aForm = matchSummary?.awayForm?.takeIf { it.isNotEmpty() } ?: away.lastFive

                            if (match.status == MatchStatus.UPCOMING) {
                                item(key = "prematch_summary") {
                                    PreMatchSummaryCard(
                                        competitionName = league.displayName(lang),
                                        roundLabel = match.displayRound(lang),
                                        stadiumText = stadiumText,
                                        refereeText = matchSummary?.referee ?: match.displayReferee(lang),
                                        kickoffTimeText = formatTime(match.hour24, match.minute),
                                        dateLabel = match.dateLabel,
                                        channels = match.channels,
                                        homeTeam = home,
                                        awayTeam = away,
                                        homeForm = hForm,
                                        awayForm = aForm,
                                        h2h = h2h,
                                        lang = lang,
                                        onLeagueClick = { onLeagueClick(league.id) }
                                    )
                                }
                                if (h2h.isNotEmpty()) {
                                    item(key = "prematch_h2h_list") {
                                        Text(strings.headToHead, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Spacer(Modifier.height(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                        ) {
                                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                h2h.forEachIndexed { idx, h ->
                                                    H2HRowItem(h)
                                                    if (idx < h2h.lastIndex) {
                                                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                val quickStats = matchSummary?.stats.orEmpty()
                                if (quickStats.isNotEmpty()) {
                                    item(key = "overview_quick_stats_strip") {
                                        QuickMatchStatsStrip(
                                            stats = quickStats,
                                            homeColor = MaterialTheme.colorScheme.primary,
                                            awayColor = MaterialTheme.colorScheme.secondary,
                                            lang = lang,
                                            onViewAll = { selectedTab = 2 }
                                        )
                                    }
                                }

                                // Match Details Info Rows (Live / Finished)
                                item {
                                    Text(strings.details, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                                item { InfoDetailCard(strings.competition, league.displayName(lang), clickable = true) { onLeagueClick(league.id) } }
                                item { InfoDetailCard(strings.round, match.displayRound(lang)) }
                                item { InfoDetailCard(strings.stadium, stadiumText) }
                                item { InfoDetailCard(strings.referee, matchSummary?.referee ?: match.displayReferee(lang)) }
                                matchSummary?.attendance?.let { att ->
                                    item { InfoDetailCard(strings.attendance, String.format(Locale.US, "%,d", att)) }
                                }
                                item { InfoDetailCard(strings.time, formatTime(match.hour24, match.minute)) }
                                item { InfoDetailCard(strings.date, match.dateLabel) }

                                if (match.channels.isNotEmpty()) {
                                    item {
                                        Spacer(Modifier.height(4.dp))
                                        Text(strings.channelsAndCommentators, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    }
                                    items(match.channels) { (channel, commentator) ->
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(channel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                                Text(commentator, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }

                                // Real Head-to-Head History
                                if (h2h.isNotEmpty()) {
                                    item {
                                        Spacer(Modifier.height(4.dp))
                                        Text(strings.headToHead, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Spacer(Modifier.height(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                        ) {
                                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                H2HSummaryBar(
                                                    h2h = h2h,
                                                    homeTeam = home,
                                                    awayTeam = away,
                                                    lang = lang
                                                )
                                                h2h.forEachIndexed { idx, h ->
                                                    H2HRowItem(h)
                                                    if (idx < h2h.lastIndex) {
                                                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Last 5 Matches
                                item {
                                    Spacer(Modifier.height(4.dp))
                                    Text(strings.lastFiveMatches, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            FormResultRow(hForm)
                                            FormResultRow(aForm)
                                        }
                                    }
                                }
                            }

                            // Fan Comments
                            if (settings.viewComments) {
                                item {
                                    Spacer(Modifier.height(6.dp))
                                    Text(strings.fanComments, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(8.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedTextField(
                                            value = commentDraft,
                                            onValueChange = { commentDraft = it },
                                            placeholder = { Text(strings.addCommentHint, fontSize = 13.sp) },
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                                unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                            ),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        IconButton(
                                            onClick = {
                                                if (commentDraft.isNotBlank()) {
                                                    onAddComment(commentDraft)
                                                    commentDraft = ""
                                                }
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary)
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = strings.send, tint = Color.White, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                                items(comments.filter { it.matchId == match.id }, key = { it.id }) { cm ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(cm.author, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                                Text(if (lang == AppLanguage.AR) cm.timeAgoAr else cm.timeAgoEn, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(if (lang == AppLanguage.AR) cm.textAr else cm.textEn, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            // Dedicated Match Events Tab (90-min clock + Summary strip + Full Events Timeline)
                            if (effectiveEvents.isEmpty() && match.status == MatchStatus.UPCOMING) {
                                item(key = "events_empty") {
                                    EmptyStateCard(
                                        title = if (lang == AppLanguage.AR) "لا توجد أحداث بعد" else "No events yet",
                                        subtitle = if (lang == AppLanguage.AR) {
                                            "ستظهر الأهداف وصنّاعها والبطاقات والتبديلات فور انطلاق المباراة."
                                        } else {
                                            "Goals, assists, cards, and substitutions will appear here once kickoff begins."
                                        }
                                    )
                                }
                            } else {
                                if (effectiveEvents.isNotEmpty() || match.status == MatchStatus.LIVE || match.status == MatchStatus.FINISHED) {
                                    item(key = "events_clock_bar") {
                                        MatchClockTimelineBar(
                                            events = effectiveEvents,
                                            status = match.status,
                                            liveMinute = match.liveMinute,
                                            homeColor = MaterialTheme.colorScheme.primary,
                                            awayColor = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                                if (effectiveEvents.isNotEmpty()) {
                                    item(key = "events_summary_strip_item") {
                                        MatchEventsSummaryStrip(events = effectiveEvents, lang = lang)
                                    }
                                    item(key = "events_timeline_full") {
                                        MatchEventsTimelineCard(events = effectiveEvents, lang = lang)
                                    }
                                } else {
                                    item(key = "events_none_so_far") {
                                        EmptyStateCard(
                                            title = if (lang == AppLanguage.AR) "لا توجد أحداث مسجّلة حتى الآن" else "No events recorded so far",
                                            subtitle = if (lang == AppLanguage.AR) {
                                                "اسحب للأسفل لتحديث الأهداف والبطاقات والتبديلات مباشرة."
                                            } else {
                                                "Pull down to refresh live goals, cards, and substitutions."
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        2 -> {
                            val stats = matchSummary?.stats.orEmpty()
                            if (isLoadingSummary && stats.isEmpty()) {
                                item(key = "stats_shimmer") { MatchStatsShimmerSkeleton() }
                            } else {
                                // Momentum Chart
                                if (isMatchStarted && (effectiveEvents.isNotEmpty() || stats.isNotEmpty())) {
                                    item(key = "momentum_chart_tab1") {
                                        MatchMomentumChartCard(
                                            homeTeam = home,
                                            awayTeam = away,
                                            events = effectiveEvents,
                                            stats = stats,
                                            status = match.status,
                                            liveMinute = match.liveMinute,
                                            language = lang,
                                            homeColor = MaterialTheme.colorScheme.primary,
                                            awayColor = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }

                                // Top 3 MVP Podium
                                if (isMatchStarted && (effectiveHomeLineup.isNotEmpty() || effectiveAwayLineup.isNotEmpty())) {
                                    item(key = "mvp_podium_tab1") {
                                        MatchTopRatingsPodiumCard(
                                            homeTeam = home,
                                            awayTeam = away,
                                            homeLineup = effectiveHomeLineup,
                                            awayLineup = effectiveAwayLineup,
                                            events = effectiveEvents,
                                            isMatchStarted = true,
                                            homeScore = match.homeScore,
                                            awayScore = match.awayScore,
                                            language = lang,
                                            onPlayerNodeClick = { node, isH -> selectedPitchNode = node to isH }
                                        )
                                    }
                                }

                                if (stats.isEmpty()) {
                                    item {
                                        EmptyStateCard(title = strings.statsEmptyTitle, subtitle = strings.statsEmptySubtitle)
                                    }
                                } else {
                                    item {
                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(16.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        TeamCrest(home, size = 26.dp)
                                                        Text(home.displayShortName(lang), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                                    }
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        Text(away.displayShortName(lang), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                                                        TeamCrest(away, size = 26.dp)
                                                    }
                                                }
                                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                                stats.forEach { st ->
                                                    MatchStatComparisonRow(
                                                        stat = st,
                                                        language = lang,
                                                        homeColor = MaterialTheme.colorScheme.primary,
                                                        awayColor = MaterialTheme.colorScheme.secondary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        3 -> {
                            val bothAvailable = effectiveHomeLineup.isNotEmpty() && effectiveAwayLineup.isNotEmpty()
                            val effectiveScope = when {
                                lineupViewScope == 1 && effectiveHomeLineup.isEmpty() && effectiveAwayLineup.isNotEmpty() -> 2
                                lineupViewScope == 2 && effectiveAwayLineup.isEmpty() && effectiveHomeLineup.isNotEmpty() -> 1
                                else -> lineupViewScope
                            }
                            val selectedNodeKey = selectedPitchNode?.let { (n, isH) ->
                                "${if (isH) "h" else "a"}_${n.number}_${n.nameEn}"
                            }

                            // 2-way Home/Away selector + Pitch/List toggle
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainer)
                                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                                            .padding(3.dp),
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        val scopeOptions = listOf(
                                            Triple(1, home.displayShortName(lang), home),
                                            Triple(2, away.displayShortName(lang), away)
                                        )
                                        scopeOptions.forEach { (scopeId, label, teamOpt) ->
                                            val isEnabled = if (scopeId == 1) effectiveHomeLineup.isNotEmpty() else effectiveAwayLineup.isNotEmpty()
                                            val selected = effectiveScope == scopeId
                                            val chipBg by animateColorAsState(
                                                targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                                animationSpec = tween(220),
                                                label = "scope_bg_$scopeId"
                                            )
                                            val chipText by animateColorAsState(
                                                targetValue = when {
                                                    selected -> Color.White
                                                    !isEnabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                },
                                                animationSpec = tween(220),
                                                label = "scope_txt_$scopeId"
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .clip(RoundedCornerShape(11.dp))
                                                    .background(chipBg)
                                                    .clickable(enabled = isEnabled) { lineupViewScope = scopeId }
                                                    .padding(horizontal = 6.dp)
                                                    .testTag("lineup_scope_$scopeId"),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                TeamCrest(team = teamOpt, size = 18.dp)
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = label,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    color = chipText
                                                )
                                            }
                                        }
                                    }

                                    val toggleRot by animateFloatAsState(
                                        targetValue = if (lineupAsList) 180f else 0f,
                                        animationSpec = spring(dampingRatio = 0.7f, stiffness = 420f),
                                        label = "lineup_list_rot"
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (lineupAsList) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                                            .clickable { lineupAsList = !lineupAsList }
                                            .testTag("lineup_view_mode_toggle")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (lineupAsList) Icons.Rounded.Stadium else Icons.Rounded.FormatListBulleted,
                                                contentDescription = if (lang == AppLanguage.AR) "تبديل عرض الملعب/القائمة" else "Toggle Pitch/List",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier
                                                    .size(21.dp)
                                                    .graphicsLayer { rotationY = toggleRot }
                                            )
                                        }
                                    }
                                }
                            }

                            // Main Lineup Canvas or Shimmer
                            item {
                                if (isLoadingSummary && effectiveHomeLineup.isEmpty() && effectiveAwayLineup.isEmpty()) {
                                    MatchLineupShimmerSkeleton()
                                } else if (effectiveHomeLineup.isEmpty() && effectiveAwayLineup.isEmpty()) {
                                    EmptyStateCard(
                                        title = strings.probableLineups,
                                        subtitle = if (lang == AppLanguage.AR) "التشكيلة الرسمية ستظهر فور صدورها" else "Official lineup will appear once confirmed"
                                    )
                                } else {
                                    AnimatedContent(
                                        targetState = Pair(effectiveScope, lineupAsList),
                                        transitionSpec = {
                                            (fadeIn(tween(260)) + scaleIn(tween(260), initialScale = 0.96f))
                                                .togetherWith(fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.97f))
                                        },
                                        label = "lineup_canvas_transition"
                                    ) { (scopeState, asListState) ->
                                        val isHomeView = scopeState != 2
                                        val activeTeam = if (isHomeView) home else away
                                        val lineup = if (isHomeView) effectiveHomeLineup else effectiveAwayLineup
                                        val formation = if (isHomeView) effectiveHomeFormation else effectiveAwayFormation
                                        val teamCol = if (activeTeam.primaryColor == Color.White) activeTeam.accentColor else activeTeam.primaryColor
                                        if (!asListState) {
                                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                                FootballPitchView(
                                                    players = lineup,
                                                    formationLabel = formation,
                                                    language = lang,
                                                    teamColor = teamCol,
                                                    onPlayerClick = onPlayerClick,
                                                    teamHint = activeTeam.nameEn,
                                                    activeTeam = activeTeam,
                                                    isHome = isHomeView,
                                                    events = effectiveEvents,
                                                    showRatings = isMatchStarted,
                                                    homeScore = match.homeScore,
                                                    awayScore = match.awayScore,
                                                    selectedNodeKey = selectedNodeKey,
                                                    onNodeClick = { node, isH -> selectedPitchNode = node to isH }
                                                )
                                            }
                                        } else {
                                            LineupGroupedListView(
                                                players = lineup,
                                                isHome = isHomeView,
                                                events = effectiveEvents,
                                                teamColor = teamCol,
                                                teamHint = activeTeam.nameEn,
                                                language = lang,
                                                showRatings = isMatchStarted,
                                                homeScore = match.homeScore,
                                                awayScore = match.awayScore,
                                                selectedNodeKey = selectedNodeKey,
                                                onPlayerClick = onPlayerClick,
                                                onNodeClick = { node, isH -> selectedPitchNode = node to isH }
                                            )
                                        }
                                    }
                                }
                            }

                            // Top 3 MVP Podium below the pitch when match started
                            if (isMatchStarted && bothAvailable) {
                                item(key = "mvp_podium_tab3") {
                                    MatchTopRatingsPodiumCard(
                                        homeTeam = home,
                                        awayTeam = away,
                                        homeLineup = effectiveHomeLineup,
                                        awayLineup = effectiveAwayLineup,
                                        events = effectiveEvents,
                                        isMatchStarted = true,
                                        homeScore = match.homeScore,
                                        awayScore = match.awayScore,
                                        language = lang,
                                        onPlayerNodeClick = { node, isH -> selectedPitchNode = node to isH }
                                    )
                                }
                            }

                            // Unique Star Duel 5-Axis Spider Radar
                            if (bothAvailable) {
                                item(key = "star_duel_radar_tab3") {
                                    PlayerDuelRadarCard(
                                        homeTeam = home,
                                        awayTeam = away,
                                        homeLineup = effectiveHomeLineup,
                                        awayLineup = effectiveAwayLineup,
                                        events = effectiveEvents,
                                        showRatings = isMatchStarted,
                                        homeScore = match.homeScore,
                                        awayScore = match.awayScore,
                                        language = lang,
                                        onPlayerNodeClick = { node, isH -> selectedPitchNode = node to isH }
                                    )
                                }
                            }

                            // Head-to-head Lineup Comparison Card
                            if (bothAvailable) {
                                item(key = "lineup_comparison_card") {
                                    LineupComparisonCard(
                                        homeTeam = home,
                                        awayTeam = away,
                                        homeLineup = effectiveHomeLineup,
                                        awayLineup = effectiveAwayLineup,
                                        homeFormation = effectiveHomeFormation,
                                        awayFormation = effectiveAwayFormation,
                                        homeBenchCount = matchSummary?.homeSubs?.size ?: 0,
                                        awayBenchCount = matchSummary?.awaySubs?.size ?: 0,
                                        events = effectiveEvents,
                                        language = lang,
                                        showRatings = isMatchStarted,
                                        homeScore = match.homeScore,
                                        awayScore = match.awayScore
                                    )
                                }
                            }

                            // Real Injuries & Suspensions Card from ESPN summary
                            item(key = "match_absences_tab3") {
                                MatchAbsencesCard(
                                    homeTeam = home,
                                    awayTeam = away,
                                    homeAbsences = matchSummary?.homeAbsences.orEmpty(),
                                    awayAbsences = matchSummary?.awayAbsences.orEmpty(),
                                    lang = lang
                                )
                            }

                            // Coaches Card(s)
                            item {
                                val teamsForCoach = when (effectiveScope) {
                                    1 -> listOf(home)
                                    2 -> listOf(away)
                                    else -> listOf(home, away)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    teamsForCoach.forEach { teamObj ->
                                        val coach = teamObj.displayCoach(lang)
                                        val coachEn = teamObj.coachEn
                                        val teamAccent = if (teamObj.primaryColor == Color.White) teamObj.accentColor else teamObj.primaryColor
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            modifier = Modifier
                                                .weight(1f)
                                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(Brush.horizontalGradient(listOf(teamAccent.copy(alpha = 0.12f), Color.Transparent)))
                                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                PlayerAvatar(
                                                    headshotUrl = null,
                                                    contentDescription = coach,
                                                    playerName = coachEn.ifBlank { coach },
                                                    size = 36.dp,
                                                    modifier = Modifier.border(1.5.dp, teamAccent.copy(alpha = 0.7f), CircleShape)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(strings.coach, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                                    Text(coach, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Substitutes Bench
                            val homeSubs = matchSummary?.homeSubs.orEmpty()
                            val awaySubs = matchSummary?.awaySubs.orEmpty()
                            val subsSections = when (effectiveScope) {
                                1 -> listOf(Triple(home, homeSubs, true))
                                2 -> listOf(Triple(away, awaySubs, false))
                                else -> listOf(Triple(home, homeSubs, true), Triple(away, awaySubs, false))
                            }.filter { it.second.isNotEmpty() }

                            subsSections.forEach { (teamObj, subsList, isHomeTeam) ->
                                item(key = "subs_${teamObj.id}") {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                                    ) {
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.65f))
                                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                TeamCrest(team = teamObj, size = 20.dp)
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = "${strings.substitutes} • ${teamObj.displayShortName(lang)}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    modifier = Modifier.weight(1f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                                                        .padding(horizontal = 9.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = subsList.size.toString(),
                                                        fontFamily = DisplayLatinFontFamily,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                                subsList.forEachIndexed { idx, sub ->
                                                    val subKey = "${if (isHomeTeam) "h" else "a"}_${sub.number}_${sub.name}"
                                                    SubPlayerRow(
                                                        sub = sub,
                                                        teamHint = teamObj.nameEn,
                                                        isSelected = selectedNodeKey != null && selectedNodeKey == subKey,
                                                        onClick = {
                                                            selectedPitchNode = PitchPlayerNode(
                                                                playerId = null,
                                                                nameAr = sub.name,
                                                                nameEn = sub.name,
                                                                number = sub.number,
                                                                positionCode = sub.position,
                                                                xFraction = 0.5f,
                                                                yFraction = 0.5f,
                                                                isCaptain = false,
                                                                espnAthleteId = sub.espnAthleteId,
                                                                headshotUrl = sub.headshotUrl,
                                                                fullNameEn = sub.fullNameEn,
                                                                matchStats = sub.matchStats
                                                            ) to isHomeTeam
                                                        }
                                                    )
                                                    if (idx < subsList.lastIndex) {
                                                        HorizontalDivider(
                                                            thickness = 0.5.dp,
                                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                                            modifier = Modifier.padding(vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        4 -> {
                            val rows = liveStandings.orEmpty()
                            if (rows.isEmpty()) {
                                item(key = "empty_match_standings") {
                                    EmptyStateCard(
                                        title = strings.standings,
                                        subtitle = if (lang == AppLanguage.AR) "لا يوجد ترتيب مباشر متاح حالياً" else "No live standings available right now"
                                    )
                                }
                            } else {
                                item { StandingsTableHeader(strings) }
                                items(rows, key = { "${it.rank}_${it.teamId}" }) { row ->
                                    StandingTableRowItem(
                                        row = row,
                                        language = lang,
                                        highlight = row.teamId == match.homeTeamId || row.teamId == match.awayTeamId,
                                        onClick = { onTeamClick(row.teamId) }
                                    )
                                }
                            }
                        }

                        5 -> {
                            val scorers = liveLeaders?.scorers.orEmpty()
                            if (scorers.isEmpty()) {
                                item(key = "empty_match_scorers") {
                                    EmptyStateCard(
                                        title = strings.scorers,
                                        subtitle = if (lang == AppLanguage.AR) "لا توجد إحصاءات هدافين مباشرة متاحة حالياً" else "No live scorers data available right now"
                                    )
                                }
                            }
                            items(scorers, key = { "msc_${it.rank}_${it.nameEn}" }) { sc ->
                                val team = SportsRepository.teamById(sc.teamId)
                                MatchScorerRowCard(
                                    sc = sc,
                                    team = team,
                                    lang = lang,
                                    onClick = {
                                        if (sc.espnAthleteId != null) {
                                            selectedScorerPlayer = LiveRosterPlayer(
                                                id = sc.espnAthleteId,
                                                name = sc.displayName(lang),
                                                number = 0,
                                                position = strings.attackers,
                                                positionGroup = PlayerPositionGroup.ATTACKER,
                                                age = null,
                                                nationality = "",
                                                headshotUrl = sc.headshotUrl
                                            ) to sc.teamId
                                        } else {
                                            sc.playerId?.let(onPlayerClick)
                                        }
                                    }
                                )
                            }
                        }
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }

    if (showShareSheet) {
        val timeText = formatTime(match.hour24, match.minute)
        MatchShareBottomSheet(
            hasLineup = effectiveHomeLineup.isNotEmpty() || effectiveAwayLineup.isNotEmpty(),
            lang = lang,
            onDismiss = { showShareSheet = false },
            onShareResultCard = { isStory ->
                shareMatchCardImage(
                    context = context,
                    style = ShareCardStyle.RESULT,
                    match = match,
                    league = league,
                    home = home,
                    away = away,
                    homeLineup = effectiveHomeLineup,
                    awayLineup = effectiveAwayLineup,
                    homeFormation = effectiveHomeFormation,
                    awayFormation = effectiveAwayFormation,
                    events = effectiveEvents,
                    stadiumText = stadiumText,
                    timeLabel = timeText,
                    statusLabel = statusBadgeLabel,
                    lang = lang,
                    isStoryFormat = isStory
                )
            },
            onShareLineupCard = { isStory ->
                shareMatchCardImage(
                    context = context,
                    style = ShareCardStyle.LINEUP,
                    match = match,
                    league = league,
                    home = home,
                    away = away,
                    homeLineup = effectiveHomeLineup,
                    awayLineup = effectiveAwayLineup,
                    homeFormation = effectiveHomeFormation,
                    awayFormation = effectiveAwayFormation,
                    events = effectiveEvents,
                    stadiumText = stadiumText,
                    timeLabel = timeText,
                    statusLabel = statusBadgeLabel,
                    lang = lang,
                    isStoryFormat = isStory
                )
            },
            onSharePlainText = {
                val scorePart = when (match.status) {
                    MatchStatus.LIVE, MatchStatus.HALFTIME -> " ${match.homeScore ?: 0} - ${match.awayScore ?: 0} ($statusBadgeLabel)"
                    MatchStatus.FINISHED -> " ${match.homeScore ?: 0} - ${match.awayScore ?: 0} (${strings.finished})"
                    MatchStatus.UPCOMING -> " • $timeText"
                }
                val shareText = "${strings.shareMatchText}\n${home.displayShortName(lang)} vs ${away.displayShortName(lang)}$scorePart\n${league.displayName(lang)} • $stadiumText\n— ${strings.appName}"
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareText)
                }
                context.startActivity(Intent.createChooser(intent, strings.appName))
            }
        )
    }

    selectedScorerPlayer?.let { (lp, tId) ->
        LivePlayerStatsBottomSheet(
            player = lp,
            team = SportsRepository.teamById(tId),
            leagueSlug = league.espnSlug,
            settings = settings,
            strings = strings,
            onDismiss = { selectedScorerPlayer = null }
        )
    }

    selectedPitchNode?.let { (node, isH) ->
        LineupPlayerQuickSheet(
            node = node,
            team = if (isH) home else away,
            isHome = isH,
            events = effectiveEvents,
            isMatchStarted = isMatchStarted,
            homeScore = match.homeScore,
            awayScore = match.awayScore,
            language = lang,
            leagueSlug = league.espnSlug,
            onDismiss = { selectedPitchNode = null },
            onOpenFullProfile = onPlayerClick
        )
    }

    if (showAlertPrefsDialog) {
        MatchAlertSettingsDialog(
            matchTitle = "${home.displayShortName(lang)} × ${away.displayShortName(lang)}",
            initialPrefs = currentMatchAlertPrefs,
            language = lang,
            onDismiss = { showAlertPrefsDialog = false },
            onSave = { prefs ->
                onUpdateMatchAlertPrefs(match, prefs)
                showAlertPrefsDialog = false
            }
        )
    }
}
