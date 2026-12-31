package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stadium
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.AppStrings
import com.example.data.League
import com.example.data.Match
import com.example.data.MatchFilterMode
import com.example.data.MatchStatus
import com.example.data.SortMatchesMode
import com.example.data.SportsRepository
import com.example.data.matchesNormalizedQuery
import com.example.data.UserSettings
import com.example.ui.components.AnimatedLivePulseDot
import com.example.ui.components.BalaShootLogo
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LeagueBadge
import com.example.ui.components.MatchDramaRadarCard
import com.example.ui.components.TeamCrest
import com.example.ui.theme.DisplayLatinFontFamily
import com.example.ui.theme.GoldStar
import com.example.ui.theme.LiveCoral
import com.example.viewmodel.MainUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchesScreen(
    uiState: MainUiState,
    settings: UserSettings,
    strings: AppStrings,
    onSelectDay: (Int) -> Unit,
    onSelectFilter: (MatchFilterMode) -> Unit,
    onSelectLeagueFilter: (String?) -> Unit = {},
    onSearchChange: (String) -> Unit,
    onMatchClick: (String) -> Unit,
    onLeagueClick: (String) -> Unit,
    onToggleMatchAlert: (Match) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenGlobalSearch: () -> Unit = {},
    onRefresh: () -> Unit = {},
    formatTime: (Int, Int) -> String
) {
    val unreadCount = settings.alertInbox.count { !it.isRead }
    val lang = settings.language
    val haptic = LocalHapticFeedback.current
    var showInlineFilter by remember { mutableStateOf(false) }
    var collapsedLeagueIds by remember { mutableStateOf(setOf<String>()) }
    val hasLiveMatches = remember(uiState.matches) {
        uiState.matches.any { it.status == MatchStatus.LIVE || it.status == MatchStatus.HALFTIME }
    }
    val summaryCounts = remember(uiState.matches, uiState.selectedDayOffset) {
        val liveCount = uiState.matches.count { it.status == MatchStatus.LIVE || it.status == MatchStatus.HALFTIME }
        val dayPool = uiState.matches.filter { it.dayOffset == uiState.selectedDayOffset }
        val upcomingCount = dayPool.count { it.status == MatchStatus.UPCOMING }
        val finishedCount = dayPool.count { it.status == MatchStatus.FINISHED }
        Triple(liveCount, upcomingCount, finishedCount)
    }

    val favoritesCount = remember(uiState.matches, uiState.selectedDayOffset, settings.favoriteTeamIds, settings.alertedMatchIds) {
        uiState.matches.count { m ->
            m.dayOffset == uiState.selectedDayOffset && (
                settings.favoriteTeamIds.contains(m.homeTeamId) ||
                    settings.favoriteTeamIds.contains(m.awayTeamId) ||
                    settings.alertedMatchIds.contains(m.id)
                )
        }
    }

    val dayMatches = remember(uiState.matches, uiState.selectedDayOffset, uiState.matchFilter, uiState.selectedLeagueFilterId, uiState.matchSearchQuery, settings.favoriteTeamIds, settings.alertedMatchIds, settings.sortMode, lang) {
        uiState.matches
            .filter { m ->
                val dayOk = if (uiState.matchFilter == MatchFilterMode.LIVE) true else m.dayOffset == uiState.selectedDayOffset
                val leagueFilterOk = uiState.selectedLeagueFilterId == null || m.leagueId == uiState.selectedLeagueFilterId
                val filterOk = when (uiState.matchFilter) {
                    MatchFilterMode.ALL -> true
                    MatchFilterMode.LIVE -> m.status == MatchStatus.LIVE || m.status == MatchStatus.HALFTIME
                    MatchFilterMode.UPCOMING -> m.status == MatchStatus.UPCOMING
                    MatchFilterMode.FINISHED -> m.status == MatchStatus.FINISHED
                    MatchFilterMode.FAVORITES -> settings.favoriteTeamIds.contains(m.homeTeamId) ||
                        settings.favoriteTeamIds.contains(m.awayTeamId) ||
                        settings.alertedMatchIds.contains(m.id)
                }
                val queryOk = if (uiState.matchSearchQuery.isBlank()) true else {
                    val h = SportsRepository.teamById(m.homeTeamId)
                    val a = SportsRepository.teamById(m.awayTeamId)
                    val l = SportsRepository.leagueById(m.leagueId)
                    matchesNormalizedQuery(
                        uiState.matchSearchQuery,
                        h.nameAr, h.nameEn, h.shortNameAr, h.shortNameEn,
                        a.nameAr, a.nameEn, a.shortNameAr, a.shortNameEn,
                        l.nameAr, l.nameEn
                    )
                }
                dayOk && leagueFilterOk && filterOk && queryOk
            }
            .sortedWith(
                when (settings.sortMode) {
                    SortMatchesMode.BY_TIME -> compareBy({ it.hour24 }, { it.minute })
                    SortMatchesMode.FAVORITES_FIRST -> compareByDescending<Match> {
                        settings.favoriteTeamIds.contains(it.homeTeamId) || settings.favoriteTeamIds.contains(it.awayTeamId)
                    }.thenBy { SportsRepository.leagueById(it.leagueId).priority }
                    SortMatchesMode.BY_LEAGUE -> compareBy<Match> {
                        SportsRepository.leagueById(it.leagueId).priority
                    }.thenBy { it.hour24 }
                }
            )
    }

    val grouped = remember(dayMatches) {
        dayMatches.groupBy { it.leagueId }.entries.toList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                BalaShootLogo(size = 34.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = strings.appName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            val refreshTransition = rememberInfiniteTransition(label = "matches_refresh_spin")
            val refreshAngle by refreshTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 850, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "matches_refresh_angle"
            )
            IconButton(
                onClick = onRefresh,
                modifier = Modifier.testTag("matches_refresh_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = if (lang == AppLanguage.AR) "تحديث المباريات" else "Refresh matches",
                    tint = if (uiState.isLoadingMatches) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    modifier = if (uiState.isLoadingMatches) Modifier.rotate(refreshAngle) else Modifier
                )
            }
            IconButton(
                onClick = onOpenGlobalSearch,
                modifier = Modifier.testTag("matches_search_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = strings.globalSearchTitle,
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(
                onClick = onOpenNotifications,
                modifier = Modifier.testTag("matches_notif_button")
            ) {
                BadgedBox(
                    badge = {
                        if (unreadCount > 0) {
                            Badge(containerColor = LiveCoral, contentColor = Color.White) {
                                Text(unreadCount.toString(), fontSize = 9.sp)
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = strings.notifications,
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Always-Visible Quick Filter Chips + Inline Search Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    MatchFilterMode.ALL to strings.all,
                    MatchFilterMode.LIVE to if (summaryCounts.first > 0) "${strings.live} (${summaryCounts.first})" else strings.live,
                    MatchFilterMode.FAVORITES to if (favoritesCount > 0) "${strings.favoritesOnly} ($favoritesCount)" else strings.favoritesOnly,
                    MatchFilterMode.UPCOMING to if (summaryCounts.second > 0) "${strings.upcoming} (${summaryCounts.second})" else strings.upcoming,
                    MatchFilterMode.FINISHED to if (summaryCounts.third > 0) "${strings.finished} (${summaryCounts.third})" else strings.finished
                ).forEach { (mode, label) ->
                    val isSelected = uiState.matchFilter == mode
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectFilter(mode) },
                        label = { Text(label, fontWeight = FontWeight.SemiBold, fontSize = 12.sp) },
                        leadingIcon = when {
                            mode == MatchFilterMode.LIVE && hasLiveMatches -> {
                                { AnimatedLivePulseDot(size = 7.dp, color = if (isSelected) Color.White else LiveCoral) }
                            }
                            mode == MatchFilterMode.FAVORITES -> {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = if (isSelected) Color.White else Color(0xFFF5A623),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            else -> null
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (mode == MatchFilterMode.LIVE) LiveCoral else MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("filter_chip_${mode.name.lowercase()}")
                    )
                }
            }
            if (grouped.size > 1) {
                val allCollapsed = grouped.all { (lgId, _) -> collapsedLeagueIds.contains(lgId) }
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        collapsedLeagueIds = if (allCollapsed) emptySet() else grouped.map { it.key }.toSet()
                    },
                    modifier = Modifier.testTag("matches_toggle_all_leagues")
                ) {
                    Icon(
                        imageVector = if (allCollapsed) Icons.Rounded.UnfoldMore else Icons.Rounded.UnfoldLess,
                        contentDescription = if (lang == AppLanguage.AR) {
                            if (allCollapsed) "توسيع كل البطولات" else "طي كل البطولات"
                        } else {
                            if (allCollapsed) "Expand all leagues" else "Collapse all leagues"
                        },
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(
                onClick = {
                    if (showInlineFilter && uiState.matchSearchQuery.isNotEmpty()) {
                        onSearchChange("")
                    }
                    showInlineFilter = !showInlineFilter
                },
                modifier = Modifier.testTag("matches_inline_filter_toggle")
            ) {
                Icon(
                    imageVector = if (showInlineFilter || uiState.matchSearchQuery.isNotBlank()) Icons.Rounded.Close else Icons.Rounded.FilterList,
                    contentDescription = if (lang == AppLanguage.AR) "تصفية المباريات" else "Filter matches",
                    tint = if (showInlineFilter || uiState.matchSearchQuery.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        AnimatedVisibility(visible = showInlineFilter || uiState.matchSearchQuery.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                OutlinedTextField(
                    value = uiState.matchSearchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(
                            text = if (lang == AppLanguage.AR) "ابحث باسم الفريق أو البطولة..." else "Filter by team or league...",
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (uiState.matchSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = if (lang == AppLanguage.AR) "مسح" else "Clear", modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("matches_inline_search_input")
                )
            }
        }

        if (uiState.isLoadingMatches) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().height(2.5.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }

        // One-Tap 7-Day Calendar Strip
        val locale = remember(lang) { if (lang == AppLanguage.AR) java.util.Locale("ar") else java.util.Locale.US }
        val dayMetaList = remember(uiState.matches, lang) {
            (-3..3).map { offset ->
                val cal = java.util.Calendar.getInstance().apply {
                    add(java.util.Calendar.DAY_OF_YEAR, offset)
                }
                val num = java.text.SimpleDateFormat("d", java.util.Locale.US).format(cal.time)
                val shortLabel = when (offset) {
                    -1 -> strings.yesterday
                    0 -> strings.today
                    1 -> strings.tomorrow
                    else -> java.text.SimpleDateFormat("EEE", locale).format(cal.time)
                }
                val hasLive = uiState.matches.any {
                    it.dayOffset == offset && (it.status == MatchStatus.LIVE || it.status == MatchStatus.HALFTIME)
                }
                val count = uiState.matches.count { it.dayOffset == offset }
                Triple(offset, shortLabel to num, hasLive to count)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(top = 2.dp, bottom = 6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                dayMetaList.forEach { (offset, labels, meta) ->
                    val (shortLabel, dayNum) = labels
                    val (hasLive, matchCount) = meta
                    val selected = uiState.selectedDayOffset == offset
                    val bgColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f)
                    val primaryText = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                    val secondaryText = if (selected) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = bgColor,
                        modifier = Modifier
                            .width(62.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                width = if (selected) 0.dp else 1.dp,
                                color = if (hasLive && !selected) LiveCoral.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectDay(offset)
                            }
                            .testTag("day_pill_$offset")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = dayNum,
                                fontFamily = DisplayLatinFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = primaryText
                            )
                            Row(
                                modifier = Modifier.height(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                if (hasLive) {
                                    AnimatedLivePulseDot(
                                        size = 5.dp,
                                        color = if (selected) Color(0xFFFFD166) else LiveCoral
                                    )
                                } else if (matchCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .size(4.dp)
                                            .clip(CircleShape)
                                            .background(if (selected) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val showOfflineBanner = (!uiState.isLiveDataLoaded || uiState.matchesError != null) &&
                (uiState.lastUpdatedLabel != null || uiState.matches.isNotEmpty())
            if (showOfflineBanner) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GoldStar.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .border(1.dp, GoldStar.copy(alpha = 0.42f), RoundedCornerShape(12.dp))
                        .testTag("offline_cache_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = if (lang == AppLanguage.AR) "وضع عدم الاتصال" else "Offline mode",
                            tint = GoldStar,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (lang == AppLanguage.AR) {
                                "وضع عدم الاتصال • آخر تحديث ${uiState.lastUpdatedLabel ?: "—"}"
                            } else {
                                "Offline mode • Last updated ${uiState.lastUpdatedLabel ?: "—"}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onRefresh()
                                }
                                .padding(horizontal = 4.dp)
                                .testTag("offline_retry_button")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .height(32.dp)
                                    .border(1.dp, GoldStar.copy(alpha = 0.5f), CircleShape)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = if (lang == AppLanguage.AR) "إعادة المحاولة" else "Retry",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = if (lang == AppLanguage.AR) "إعادة" else "Retry",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if ((uiState.isLiveDataLoaded && uiState.lastUpdatedLabel != null) || uiState.selectedDayOffset != 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (uiState.isLiveDataLoaded && uiState.lastUpdatedLabel != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            AnimatedLivePulseDot(size = 6.dp)
                            Text(
                                text = if (lang == AppLanguage.AR) "بث النتائج المباشر • آخر تحديث ${uiState.lastUpdatedLabel}" else "Live feed active • Updated ${uiState.lastUpdatedLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (uiState.selectedDayOffset == 0) {
                            if (settings.dataSaverMode) {
                                Text(
                                    text = if (lang == AppLanguage.AR) "توفير البيانات" else "Data Saver",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            } else if (settings.autoLiveRefresh && uiState.isLiveDataLoaded) {
                                Text(
                                    text = if (lang == AppLanguage.AR) "تحديث تلقائي" else "Auto 35s",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectDay(0)
                                    }
                                    .testTag("back_to_today_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Today, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                    Text(
                                        text = if (lang == AppLanguage.AR) "العودة لليوم" else "Back to Today",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Spotlight Matches Carousel (up to 4 top live/upcoming matches)
        val spotlightMatches = remember(dayMatches, uiState.matchSearchQuery) {
            if (uiState.matchSearchQuery.isNotBlank()) emptyList()
            else dayMatches
                .filter { it.status == MatchStatus.LIVE || it.status == MatchStatus.HALFTIME || it.status == MatchStatus.UPCOMING }
                .sortedWith(
                    compareByDescending<Match> { it.status == MatchStatus.LIVE || it.status == MatchStatus.HALFTIME }
                        .thenBy { SportsRepository.leagueById(it.leagueId).priority }
                )
                .take(4)
        }
        val availableLeagues = remember(uiState.matches, uiState.selectedDayOffset) {
            SportsRepository.leagues.filter { lg ->
                uiState.matches.any { it.leagueId == lg.id && (uiState.matchFilter == MatchFilterMode.LIVE || it.dayOffset == uiState.selectedDayOffset) }
            }
        }

        PullToRefreshBox(
            isRefreshing = uiState.isLoadingMatches,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Offline status banner displaying last saved cache timestamp
                    if (uiState.isOffline) {
                        item(key = "offline_banner") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("matches_offline_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    val updatedSuffix = uiState.lastUpdatedLabel?.let { lbl ->
                                        if (lang == AppLanguage.AR) " • آخر تحديث $lbl" else " • Updated $lbl"
                                    }.orEmpty()
                                    Text(
                                        text = if (lang == AppLanguage.AR) {
                                            "وضع عدم الاتصال — عرض آخر بيانات محفوظة$updatedSuffix"
                                        } else {
                                            "Offline mode — showing saved data$updatedSuffix"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // League Quick-Jump Crest Strip
                    if (availableLeagues.size > 1) {
                        item(key = "league_quick_filter") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (uiState.selectedLeagueFilterId == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .border(
                                            1.dp,
                                            if (uiState.selectedLeagueFilterId == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                            CircleShape
                                        )
                                        .clickable { onSelectLeagueFilter(null) }
                                ) {
                                    Text(
                                        text = strings.allLeagues,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (uiState.selectedLeagueFilterId == null) Color.White else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                    )
                                }
                                availableLeagues.forEach { lg ->
                                    val selected = uiState.selectedLeagueFilterId == lg.id
                                    Surface(
                                        shape = CircleShape,
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .border(
                                                1.dp,
                                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                CircleShape
                                            )
                                            .clickable { onSelectLeagueFilter(if (selected) null else lg.id) }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.padding(start = 8.dp, end = 12.dp, top = 6.dp, bottom = 6.dp)
                                        ) {
                                            LeagueBadge(league = lg, size = 22.dp)
                                            Text(
                                                text = lg.displayName(lang),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (uiState.matchSearchQuery.isBlank() && dayMatches.isNotEmpty()) {
                        item(key = "live_drama_radar") {
                            MatchDramaRadarCard(
                                matches = dayMatches,
                                language = lang,
                                onMatchClick = onMatchClick
                            )
                        }
                    }

                    if (spotlightMatches.isNotEmpty() && uiState.matchFilter != MatchFilterMode.FINISHED && uiState.selectedLeagueFilterId == null) {
                        item(key = "spotlight_carousel") {
                            val pagerState = rememberPagerState(pageCount = { spotlightMatches.size })
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                HorizontalPager(
                                    state = pagerState,
                                    pageSpacing = 12.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) { page ->
                                    val m = spotlightMatches[page]
                                    FeaturedMatchHeroCard(
                                        match = m,
                                        language = lang,
                                        strings = strings,
                                        isAlerted = settings.alertedMatchIds.contains(m.id),
                                        formatTime = formatTime,
                                        onToggleAlert = { onToggleMatchAlert(m) },
                                        onClick = { onMatchClick(m.id) }
                                    )
                                }
                                if (spotlightMatches.size > 1) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        repeat(spotlightMatches.size) { i ->
                                            val active = pagerState.currentPage == i
                                            Box(
                                                modifier = Modifier
                                                    .padding(horizontal = 3.dp)
                                                    .height(5.dp)
                                                    .width(if (active) 18.dp else 5.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (active) MaterialTheme.colorScheme.primary
                                                        else MaterialTheme.colorScheme.outline
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (grouped.isEmpty()) {
                        item(key = "empty_matches") {
                            when {
                                uiState.isLoadingMatches -> {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 48.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        androidx.compose.material3.CircularProgressIndicator(
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = if (lang == AppLanguage.AR) "جاري جلب النتائج المباشرة..." else "Fetching live scores...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                uiState.matchesError != null -> {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 12.dp)
                                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Text(
                                                text = uiState.matchesError,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                textAlign = TextAlign.Center
                                            )
                                            androidx.compose.material3.Button(
                                                onClick = onRefresh,
                                                modifier = Modifier.testTag("matches_retry_button")
                                            ) {
                                                Text(if (lang == AppLanguage.AR) "إعادة المحاولة" else "Retry")
                                            }
                                        }
                                    }
                                }
                                uiState.matchFilter == MatchFilterMode.FAVORITES -> {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 12.dp)
                                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Star,
                                                contentDescription = null,
                                                tint = Color(0xFFF5A623),
                                                modifier = Modifier.size(32.dp)
                                            )
                                            Text(
                                                text = if (lang == AppLanguage.AR) "لا توجد مباريات لفرقك المفضلة اليوم" else "No favorite matches today",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center
                                            )
                                            Text(
                                                text = if (lang == AppLanguage.AR) "فعّل جرس أي مباراة أو أضف فريقاً للمفضلة لعرضها هنا بسرعة" else "Alert any match or add a favorite club to see it here",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )
                                            androidx.compose.material3.Button(
                                                onClick = { onSelectFilter(MatchFilterMode.ALL) },
                                                modifier = Modifier.testTag("favorites_empty_show_all_button")
                                            ) {
                                                Text(if (lang == AppLanguage.AR) "عرض كل المباريات" else "Show all matches")
                                            }
                                        }
                                    }
                                }
                                else -> {
                                    EmptyStateCard(title = strings.noMatchesTitle, subtitle = strings.noMatchesSubtitle)
                                }
                            }
                        }
                    } else {
                        if (grouped.size > 1) {
                            item(key = "leagues_toolbar") {
                                val allCollapsed = grouped.all { collapsedLeagueIds.contains(it.key) }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (lang == AppLanguage.AR) {
                                            "${dayMatches.size} مباراة في ${grouped.size} بطولة"
                                        } else {
                                            "${dayMatches.size} matches in ${grouped.size} leagues"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                            .clickable {
                                                collapsedLeagueIds = if (allCollapsed) emptySet()
                                                else grouped.map { it.key }.toSet()
                                            }
                                            .testTag("matches_collapse_all_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (allCollapsed) Icons.Rounded.UnfoldMore else Icons.Rounded.UnfoldLess,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = if (allCollapsed) {
                                                    if (lang == AppLanguage.AR) "توسيع الكل" else "Expand all"
                                                } else {
                                                    if (lang == AppLanguage.AR) "طي الكل" else "Collapse all"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        items(grouped, key = { it.key }) { (leagueId, leagueMatches) ->
                            val league = SportsRepository.leagueById(leagueId)
                            val isCollapsed = collapsedLeagueIds.contains(leagueId)
                            LeagueMatchesCard(
                                league = league,
                                matches = leagueMatches,
                                language = lang,
                                strings = strings,
                                alertedIds = settings.alertedMatchIds,
                                favoriteTeamIds = settings.favoriteTeamIds,
                                isCollapsed = isCollapsed,
                                onToggleCollapse = {
                                    collapsedLeagueIds = if (isCollapsed) collapsedLeagueIds - leagueId
                                    else collapsedLeagueIds + leagueId
                                },
                                formatTime = formatTime,
                                onLeagueClick = { onLeagueClick(league.id) },
                                onMatchClick = onMatchClick,
                                onToggleAlert = onToggleMatchAlert
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeaturedMatchHeroCard(
    match: Match,
    language: AppLanguage,
    strings: AppStrings,
    isAlerted: Boolean,
    formatTime: (Int, Int) -> String,
    onToggleAlert: () -> Unit,
    onClick: () -> Unit
) {
    val league = SportsRepository.leagueById(match.leagueId)
    val home = SportsRepository.teamById(match.homeTeamId)
    val away = SportsRepository.teamById(match.awayTeamId)
    val isLive = match.status == MatchStatus.LIVE || match.status == MatchStatus.HALFTIME

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF0A2536),
                        Color(0xFF0D4454),
                        Color(0xFF0FA391)
                    )
                )
            )
            .clickable(onClick = onClick)
            .padding(16.dp)
            .testTag("featured_match_hero")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    LeagueBadge(league = league, size = 22.dp)
                    Text(
                        text = league.displayName(language),
                        color = Color.White.copy(alpha = 0.92f),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (isLive) LiveCoral else Color.White.copy(alpha = 0.16f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        if (isLive) {
                            AnimatedLivePulseDot(size = 6.dp, color = Color.White)
                        }
                        Text(
                            text = when (match.status) {
                                MatchStatus.LIVE -> "${strings.live} • ${match.liveMinute}'"
                                MatchStatus.HALFTIME -> strings.halftime
                                else -> strings.upcoming
                            },
                            color = Color.White,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onToggleAlert) {
                        Icon(
                            imageVector = if (isAlerted) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                            contentDescription = strings.notifications,
                            tint = if (isAlerted) Color(0xFFFFD166) else Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        TeamCrest(team = home, size = 40.dp)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = home.displayShortName(language),
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(
                    modifier = Modifier.width(104.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (isLive || match.status == MatchStatus.FINISHED) {
                        Text(
                            text = "${match.homeScore ?: 0} - ${match.awayScore ?: 0}",
                            fontFamily = DisplayLatinFontFamily,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    } else {
                        Text(
                            text = formatTime(match.hour24, match.minute),
                            fontFamily = DisplayLatinFontFamily,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        if (match.countdownSeconds > 0) {
                            val h = (match.countdownSeconds / 3600).toString().padStart(2, '0')
                            val m = ((match.countdownSeconds % 3600) / 60).toString().padStart(2, '0')
                            Text(
                                text = "$h:$m",
                                fontFamily = DisplayLatinFontFamily,
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.78f),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        TeamCrest(team = away, size = 40.dp)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = away.displayShortName(language),
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isLive) {
                Spacer(Modifier.height(12.dp))
                val progress = (match.liveMinute / 90f).coerceIn(0.05f, 1f)
                LinearProgressIndicator(
                    progress = { progress },
                    color = Color(0xFFFFD166),
                    trackColor = Color.White.copy(alpha = 0.18f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                )
            } else {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Stadium,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = match.displayStadium(language),
                        color = Color.White.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun LeagueMatchesCard(
    league: League,
    matches: List<Match>,
    language: AppLanguage,
    strings: AppStrings,
    alertedIds: Set<String>,
    favoriteTeamIds: Set<String> = emptySet(),
    isCollapsed: Boolean = false,
    onToggleCollapse: () -> Unit = {},
    formatTime: (Int, Int) -> String,
    onLeagueClick: () -> Unit,
    onMatchClick: (String) -> Unit,
    onToggleAlert: (Match) -> Unit
) {
    val liveInside = matches.count { it.status == MatchStatus.LIVE || it.status == MatchStatus.HALFTIME }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
    ) {
        // League Header Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(start = 12.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onLeagueClick)
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LeagueBadge(league = league, size = 26.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = league.displayName(language),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f, fill = false),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(8.dp))
                if (liveInside > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(LiveCoral.copy(alpha = 0.14f))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        AnimatedLivePulseDot(size = 5.dp, color = LiveCoral)
                        Text(
                            text = liveInside.toString(),
                            color = LiveCoral,
                            fontFamily = DisplayLatinFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = matches.size.toString(),
                        fontFamily = DisplayLatinFontFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(
                onClick = onToggleCollapse,
                modifier = Modifier.testTag("league_collapse_${league.id}")
            ) {
                Icon(
                    imageVector = if (isCollapsed) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                    contentDescription = if (isCollapsed) "Expand" else "Collapse",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (!isCollapsed) {
            matches.forEachIndexed { idx, match ->
                MatchRowItem(
                    match = match,
                    language = language,
                    strings = strings,
                    isAlerted = alertedIds.contains(match.id),
                    isFavoriteMatch = favoriteTeamIds.contains(match.homeTeamId) || favoriteTeamIds.contains(match.awayTeamId),
                    formatTime = formatTime,
                    onClick = { onMatchClick(match.id) },
                    onToggleAlert = { onToggleAlert(match) }
                )
                if (idx < matches.lastIndex) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                            .height(1.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                }
            }
        }
    }
}

@Composable
fun MatchRowItem(
    match: Match,
    language: AppLanguage,
    strings: AppStrings,
    isAlerted: Boolean,
    isFavoriteMatch: Boolean = false,
    formatTime: (Int, Int) -> String,
    onClick: () -> Unit,
    onToggleAlert: () -> Unit
) {
    val home = SportsRepository.teamById(match.homeTeamId)
    val away = SportsRepository.teamById(match.awayTeamId)
    val hasScore = match.status == MatchStatus.LIVE || match.status == MatchStatus.HALFTIME || match.status == MatchStatus.FINISHED
    val homeScoreVal = match.homeScore ?: 0
    val awayScoreVal = match.awayScore ?: 0
    val homeWinning = hasScore && homeScoreVal > awayScoreVal
    val awayWinning = hasScore && awayScoreVal > homeScoreVal
    val scorerPreview = remember(match.events, language) {
        match.events
            .filter { it.type == "goal" || it.type == "own_goal" || it.type == "red" || it.type == "second_yellow" }
            .take(3)
    }

    val isLiveNow = match.status == MatchStatus.LIVE || match.status == MatchStatus.HALFTIME
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isLiveNow) Modifier.background(
                    Brush.horizontalGradient(
                        listOf(LiveCoral.copy(alpha = 0.06f), Color.Transparent, LiveCoral.copy(alpha = 0.04f))
                    )
                ) else Modifier
            )
            .clickable(onClick = onClick)
            .padding(start = 10.dp, end = 4.dp, top = 10.dp, bottom = if (scorerPreview.isNotEmpty()) 8.dp else 10.dp)
            .testTag("match_row_${match.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Home side
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = home.displayShortName(language),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (homeWinning) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = if (awayWinning && match.status == MatchStatus.FINISHED) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.width(8.dp))
                TeamCrest(team = home, size = 32.dp)
            }

            // Center Score / Time Pill
            Column(
                modifier = Modifier.width(84.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (match.status) {
                    MatchStatus.LIVE, MatchStatus.HALFTIME -> {
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = LiveCoral.copy(alpha = 0.11f),
                            modifier = Modifier.border(0.8.dp, LiveCoral.copy(alpha = 0.28f), RoundedCornerShape(9.dp))
                        ) {
                            Text(
                                text = "$homeScoreVal - $awayScoreVal",
                                fontFamily = DisplayLatinFontFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = 15.5.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(LiveCoral.copy(alpha = 0.13f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            AnimatedLivePulseDot(size = 6.dp)
                            Text(
                                text = if (match.status == MatchStatus.HALFTIME) strings.halftime else "${match.liveMinute}'",
                                color = LiveCoral,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    MatchStatus.FINISHED -> {
                        Text(
                            text = "$homeScoreVal  -  $awayScoreVal",
                            fontFamily = DisplayLatinFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = strings.finished,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    MatchStatus.UPCOMING -> {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Text(
                                text = formatTime(match.hour24, match.minute),
                                fontFamily = DisplayLatinFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Away side
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                TeamCrest(team = away, size = 32.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = away.displayShortName(language),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (awayWinning) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = if (homeWinning && match.status == MatchStatus.FINISHED) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }

            // Quick Favorite indicator + Notification Bell
            if (isFavoriteMatch) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = strings.favorites,
                    tint = GoldStar,
                    modifier = Modifier
                        .padding(end = 2.dp)
                        .size(13.dp)
                )
            }
            IconButton(onClick = onToggleAlert) {
                Icon(
                    imageVector = if (isAlerted) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                    contentDescription = strings.notifications,
                    tint = if (isAlerted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        if (scorerPreview.isNotEmpty()) {
            Spacer(Modifier.height(5.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                scorerPreview.forEachIndexed { idx, ev ->
                    val assist = ev.assistName?.takeIf { it.isNotBlank() && (ev.type == "goal") }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.8f))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        HeaderEventMiniIcon(ev = ev)
                        Text(
                            text = "${ev.displayPlayer(language)} ${ev.displayClock()}",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (ev.type == "red" || ev.type == "second_yellow" || ev.type == "own_goal") {
                                LiveCoral
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1
                        )
                        if (assist != null) {
                            AssistBootIcon(
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(9.5.dp)
                            )
                            Text(
                                text = assist,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                    }
                    if (idx < scorerPreview.lastIndex) {
                        Spacer(Modifier.width(5.dp))
                    }
                }
            }
        }

        if (match.channels.isNotEmpty()) {
            val (channelName, commentator) = match.channels.first()
            val broadcastLabel = if (commentator.isNotBlank() && commentator != "—") {
                "$channelName • $commentator"
            } else {
                channelName
            }
            if (broadcastLabel.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LiveTv,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = broadcastLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (match.status == MatchStatus.LIVE || match.status == MatchStatus.HALFTIME) {
            val liveProgress = if (match.status == MatchStatus.HALFTIME) 0.5f else (match.liveMinute / 90f).coerceIn(0.04f, 1f)
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .height(2.5.dp)
                    .clip(CircleShape)
                    .background(LiveCoral.copy(alpha = 0.14f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(liveProgress)
                        .height(2.5.dp)
                        .clip(CircleShape)
                        .background(LiveCoral)
                )
            }
        }
    }
}
