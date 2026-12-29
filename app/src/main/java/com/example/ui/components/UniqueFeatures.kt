package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.Match
import com.example.data.MatchEvent
import com.example.data.MatchStatus
import com.example.data.PitchPlayerNode
import com.example.data.SportsRepository
import com.example.data.Team
import com.example.ui.theme.DisplayLatinFontFamily
import com.example.ui.theme.GoldStar
import com.example.ui.theme.LiveCoral
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class DramaEntry(
    val match: Match,
    val score: Int,
    val reasonAr: String,
    val reasonEn: String
)

private fun computeDramaEntry(match: Match): DramaEntry {
    val homeS = match.homeScore ?: 0
    val awayS = match.awayScore ?: 0
    val totalGoals = (homeS + awayS).coerceAtLeast(match.events.count { it.type == "goal" })
    val redCards = match.events.count { it.type == "red" }
    val yellowCards = match.events.count { it.type == "yellow" }
    val lateGoals = match.events.count { it.type == "goal" && it.minute >= 78 }
    val diff = abs(homeS - awayS)

    var score = 18
    score += (totalGoals * 15).coerceAtMost(45)
    score += (redCards * 16).coerceAtMost(30)
    score += (yellowCards * 4).coerceAtMost(12)
    if (diff == 0 && (match.status == MatchStatus.LIVE || totalGoals > 0)) score += 16
    else if (diff == 1) score += 14
    if (lateGoals > 0) score += 12
    if (match.status == MatchStatus.LIVE && match.liveMinute >= 70 && diff <= 1) score += 14
    if (match.status == MatchStatus.LIVE && totalGoals == 0 && yellowCards == 0) score = score.coerceAtMost(42)

    val finalScore = score.coerceIn(10, 99)

    val tagsAr = mutableListOf<String>()
    val tagsEn = mutableListOf<String>()
    if (totalGoals > 0) {
        tagsAr.add(if (totalGoals == 1) "هدف واحد" else "$totalGoals أهداف")
        tagsEn.add(if (totalGoals == 1) "1 goal" else "$totalGoals goals")
    }
    if (redCards > 0) {
        tagsAr.add(if (redCards == 1) "بطاقة حمراء" else "$redCards حمراء")
        tagsEn.add(if (redCards == 1) "Red card" else "$redCards reds")
    }
    if (lateGoals > 0) {
        tagsAr.add("دراما اللحظات الأخيرة")
        tagsEn.add("Late drama")
    } else if (diff == 0 && match.status == MatchStatus.LIVE) {
        tagsAr.add("تعادل مشتعل")
        tagsEn.add("Level thriller")
    } else if (diff == 1 && (match.status == MatchStatus.LIVE || match.status == MatchStatus.FINISHED)) {
        tagsAr.add("فارق هدف واحد")
        tagsEn.add("1-goal margin")
    }
    if (tagsAr.isEmpty()) {
        tagsAr.add("إيقاع متوازن")
        tagsEn.add("Balanced tempo")
    }

    return DramaEntry(
        match = match,
        score = finalScore,
        reasonAr = tagsAr.take(3).joinToString(" • "),
        reasonEn = tagsEn.take(3).joinToString(" • ")
    )
}

/**
 * Unique Feature #1: Live Drama & Excitement Radar.
 * Automatically scores active matches (0-99) from real goals, cards, close margins,
 * and late-minute tension so fans immediately know which game is hottest right now.
 */
@Composable
fun MatchDramaRadarCard(
    matches: List<Match>,
    language: AppLanguage,
    onMatchClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ranked = remember(matches) {
        val pool = matches.filter { it.status == MatchStatus.LIVE || it.status == MatchStatus.HALFTIME }
            .ifEmpty { matches.filter { it.status == MatchStatus.FINISHED && (it.homeScore != null || it.events.isNotEmpty()) } }
        pool.map(::computeDramaEntry)
            .sortedByDescending { it.score }
            .take(3)
    }
    val top = ranked.firstOrNull() ?: return
    if (top.score < 35) return

    val isLiveTop = top.match.status == MatchStatus.LIVE || top.match.status == MatchStatus.HALFTIME
    val home = SportsRepository.teamById(top.match.homeTeamId)
    val away = SportsRepository.teamById(top.match.awayTeamId)
    val accent = when {
        top.score >= 78 -> LiveCoral
        top.score >= 58 -> Color(0xFFF59E0B)
        else -> MaterialTheme.colorScheme.primary
    }

    val pulseTransition = rememberInfiniteTransition(label = "drama_pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drama_pulse_val"
    )
    val gaugeAnim = remember(top.match.id, top.score) { Animatable(0f) }
    LaunchedEffect(top.match.id, top.score) {
        gaugeAnim.animateTo(top.score / 100f, tween(800, easing = FastOutSlowInEasing))
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .fillMaxWidth()
            .border(1.2.dp, accent.copy(alpha = 0.42f + pulse * 0.2f), RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .clickable { onMatchClick(top.match.id) }
            .testTag("drama_radar_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            accent.copy(alpha = 0.12f),
                            Color.Transparent,
                            accent.copy(alpha = 0.05f)
                        )
                    )
                )
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live Drama Radial Gauge
                Box(modifier = Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(54.dp)) {
                        val stroke = 5.5.dp.toPx()
                        drawArc(
                            color = accent.copy(alpha = 0.16f),
                            startAngle = 135f,
                            sweepAngle = 270f,
                            useCenter = false,
                            topLeft = Offset(stroke / 2f, stroke / 2f),
                            size = Size(size.width - stroke, size.height - stroke),
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            brush = Brush.sweepGradient(listOf(GoldStar, accent, LiveCoral)),
                            startAngle = 135f,
                            sweepAngle = 270f * gaugeAnim.value,
                            useCenter = false,
                            topLeft = Offset(stroke / 2f, stroke / 2f),
                            size = Size(size.width - stroke, size.height - stroke),
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = top.score.toString(),
                            fontFamily = DisplayLatinFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            color = accent
                        )
                        Text(
                            text = if (language == AppLanguage.AR) "إثارة" else "HOT",
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (top.score >= 72) Icons.Rounded.LocalFireDepartment else Icons.Rounded.Radar,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (isLiveTop) {
                                if (language == AppLanguage.AR) "رادار الإثارة المباشر • الأعلى الآن" else "Live Drama Radar • Hottest Now"
                            } else {
                                if (language == AppLanguage.AR) "أكثر مباراة إثارة اليوم" else "Match of the Day Drama"
                            },
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TeamCrest(team = home, size = 18.dp)
                        Text(
                            text = "${home.displayShortName(language)} ${top.match.homeScore ?: 0} - ${top.match.awayScore ?: 0} ${away.displayShortName(language)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        TeamCrest(team = away, size = 18.dp)
                    }
                    Text(
                        text = if (language == AppLanguage.AR) top.reasonAr else top.reasonEn,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }

            if (ranked.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    ranked.drop(1).forEach { entry ->
                        val hT = SportsRepository.teamById(entry.match.homeTeamId)
                        val aT = SportsRepository.teamById(entry.match.awayTeamId)
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                .clip(CircleShape)
                                .clickable { onMatchClick(entry.match.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = "${entry.score}",
                                    fontFamily = DisplayLatinFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (entry.score >= 70) LiveCoral else MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${hT.displayShortName(language).take(6)} ${entry.match.homeScore ?: 0}-${entry.match.awayScore ?: 0} ${aT.displayShortName(language).take(6)}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class DuelProfile(
    val node: PitchPlayerNode,
    val rating: Float,
    val attack: Float,    // 0..100
    val tactics: Float,   // 0..100
    val discipline: Float,// 0..100
    val presence: Float   // 0..100
) {
    fun radarArray(): List<Float> = listOf(
        ((rating / 10f) * 100f).coerceIn(30f, 99f),
        attack.coerceIn(25f, 99f),
        tactics.coerceIn(30f, 99f),
        discipline.coerceIn(20f, 99f),
        presence.coerceIn(30f, 99f)
    )
}

private fun buildDuelProfile(
    node: PitchPlayerNode,
    isHome: Boolean,
    events: List<MatchEvent>,
    homeScore: Int?,
    awayScore: Int?,
    showRatings: Boolean
): DuelProfile {
    val ev = matchEventsForPlayer(node, isHome, events)
    val rawRating = computeLivePlayerRating(node, ev, isHome, homeScore, awayScore, showRatings)
        ?: when {
            node.isCaptain -> 7.4f
            node.positionCode.startsWith("F", true) || node.positionCode.startsWith("S", true) -> 7.1f
            else -> 6.9f
        }

    val pos = node.positionCode.uppercase()
    val posAttackBase = when {
        pos.startsWith("F") || pos.startsWith("S") || pos.startsWith("W") || pos.startsWith("L") || pos.startsWith("R") && !pos.contains("B") -> 76f
        pos.startsWith("M") || pos.startsWith("C") && pos.contains("M") || pos.startsWith("A") -> 66f
        pos.startsWith("D") || pos.contains("B") -> 48f
        else -> 36f
    }
    val attack = (posAttackBase + ev.goals * 16f + (rawRating - 6.5f) * 6f).coerceIn(28f, 99f)

    val tacticalBase = when {
        pos.startsWith("M") -> 82f
        pos.startsWith("D") || pos.contains("B") -> 76f
        pos.startsWith("G") -> 74f
        else -> 72f
    }
    val tactics = (tacticalBase + (if (node.isCaptain) 12f else 0f) + (rawRating - 6.5f) * 5f).coerceIn(35f, 99f)
    val discipline = (94f - ev.yellowCards * 20f - if (ev.redCards > 0) 48f else 0f).coerceIn(22f, 99f)
    val presence = (64f + node.matchStats.size * 5f + (if (node.isCaptain) 11f else 0f) + ev.goals * 8f + (rawRating - 6.4f) * 9f).coerceIn(38f, 99f)

    return DuelProfile(
        node = node,
        rating = rawRating,
        attack = attack,
        tactics = tactics,
        discipline = discipline,
        presence = presence
    )
}

/**
 * Unique Feature #2: Head-to-Head Star Duel 5-Axis Radar Chart.
 * Compares any Home player vs Away player live using real ratings, position role,
 * goals, discipline, and match involvement — rendered on an animated pentagon Canvas.
 */
@Composable
fun PlayerDuelRadarCard(
    homeTeam: Team,
    awayTeam: Team,
    homeLineup: List<PitchPlayerNode>,
    awayLineup: List<PitchPlayerNode>,
    events: List<MatchEvent>,
    showRatings: Boolean,
    homeScore: Int?,
    awayScore: Int?,
    language: AppLanguage,
    onPlayerNodeClick: (PitchPlayerNode, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    if (homeLineup.isEmpty() || awayLineup.isEmpty()) return

    val defaultHomeIdx = remember(homeLineup, events, homeScore, awayScore, showRatings) {
        homeLineup.indices.maxByOrNull { idx ->
            val p = homeLineup[idx]
            val ev = matchEventsForPlayer(p, true, events)
            (computeLivePlayerRating(p, ev, true, homeScore, awayScore, showRatings) ?: 6.5f) +
                (if (p.isCaptain) 0.4f else 0f) + ev.goals * 1.2f
        } ?: 0
    }
    val defaultAwayIdx = remember(awayLineup, events, homeScore, awayScore, showRatings) {
        awayLineup.indices.maxByOrNull { idx ->
            val p = awayLineup[idx]
            val ev = matchEventsForPlayer(p, false, events)
            (computeLivePlayerRating(p, ev, false, homeScore, awayScore, showRatings) ?: 6.5f) +
                (if (p.isCaptain) 0.4f else 0f) + ev.goals * 1.2f
        } ?: 0
    }

    var homeIdx by remember(homeLineup.size, defaultHomeIdx) { mutableIntStateOf(defaultHomeIdx) }
    var awayIdx by remember(awayLineup.size, defaultAwayIdx) { mutableIntStateOf(defaultAwayIdx) }
    var showPickers by remember { mutableStateOf(false) }

    val safeHome = homeLineup[homeIdx.coerceIn(0, homeLineup.lastIndex)]
    val safeAway = awayLineup[awayIdx.coerceIn(0, awayLineup.lastIndex)]

    val homeProfile = remember(safeHome, events, homeScore, awayScore, showRatings) {
        buildDuelProfile(safeHome, true, events, homeScore, awayScore, showRatings)
    }
    val awayProfile = remember(safeAway, events, homeScore, awayScore, showRatings) {
        buildDuelProfile(safeAway, false, events, homeScore, awayScore, showRatings)
    }

    val homeColor = if (homeTeam.primaryColor == Color.White) homeTeam.accentColor else homeTeam.primaryColor
    val awayColor = if (awayTeam.primaryColor == Color.White) awayTeam.accentColor else awayTeam.primaryColor

    val axes = if (language == AppLanguage.AR) {
        listOf("التقييم", "الهجوم", "التكتيك", "الانضباط", "الحضور")
    } else {
        listOf("Rating", "Attack", "Tactics", "Discipline", "Impact")
    }
    val hVals = homeProfile.radarArray()
    val aVals = awayProfile.radarArray()
    val hAvg = hVals.average().roundToInt()
    val aAvg = aVals.average().roundToInt()

    val anim = remember(safeHome.number, safeAway.number) { Animatable(0f) }
    LaunchedEffect(safeHome.number, safeAway.number) {
        anim.snapTo(0f)
        anim.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .testTag("player_duel_radar_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Radar, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (language == AppLanguage.AR) "مبارزة النجوم وجهاً لوجه" else "Star Duel Radar",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = if (showPickers) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable { showPickers = !showPickers }
                        .testTag("duel_toggle_pickers")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                        Text(
                            text = if (language == AppLanguage.AR) "تغيير اللاعبين" else "Swap",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Players Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DuelPlayerBadge(
                    node = safeHome,
                    team = homeTeam,
                    color = homeColor,
                    avgScore = hAvg,
                    leading = hAvg >= aAvg,
                    language = language,
                    onClick = { onPlayerNodeClick(safeHome, true) },
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "VS",
                    fontFamily = DisplayLatinFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
                DuelPlayerBadge(
                    node = safeAway,
                    team = awayTeam,
                    color = awayColor,
                    avgScore = aAvg,
                    leading = aAvg >= hAvg,
                    language = language,
                    onClick = { onPlayerNodeClick(safeAway, false) },
                    modifier = Modifier.weight(1f)
                )
            }

            AnimatedVisibility(visible = showPickers) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        homeLineup.forEachIndexed { idx, p ->
                            val sel = idx == homeIdx
                            Surface(
                                shape = CircleShape,
                                color = if (sel) homeColor else MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { homeIdx = idx }
                            ) {
                                Text(
                                    text = "${p.number} ${p.displayName(language).substringAfterLast(" ")}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        awayLineup.forEachIndexed { idx, p ->
                            val sel = idx == awayIdx
                            Surface(
                                shape = CircleShape,
                                color = if (sel) awayColor else MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { awayIdx = idx }
                            ) {
                                Text(
                                    text = "${p.number} ${p.displayName(language).substringAfterLast(" ")}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 5-Axis Spider Radar Chart
            val gridColor = MaterialTheme.colorScheme.outlineVariant
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(164.dp)) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val maxR = size.minDimension * 0.42f
                    val count = 5

                    fun pt(i: Int, frac: Float): Offset {
                        val angle = (-PI / 2.0) + (2.0 * PI * i / count)
                        return Offset(
                            x = cx + (maxR * frac * cos(angle)).toFloat(),
                            y = cy + (maxR * frac * sin(angle)).toFloat()
                        )
                    }

                    // Concentric pentagon grid rings
                    listOf(0.33f, 0.66f, 1f).forEach { ring ->
                        val path = Path().apply {
                            for (i in 0 until count) {
                                val p = pt(i, ring)
                                if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                            }
                            close()
                        }
                        drawPath(path, color = gridColor.copy(alpha = if (ring == 1f) 0.7f else 0.4f), style = Stroke(1.4f))
                    }
                    // Axis spokes
                    for (i in 0 until count) {
                        drawLine(gridColor.copy(alpha = 0.45f), Offset(cx, cy), pt(i, 1f), strokeWidth = 1.2f)
                    }

                    fun drawPolygon(vals: List<Float>, color: Color) {
                        val path = Path().apply {
                            vals.forEachIndexed { i, v ->
                                val p = pt(i, (v / 100f) * anim.value)
                                if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                            }
                            close()
                        }
                        drawPath(path, color = color.copy(alpha = 0.22f))
                        drawPath(path, color = color, style = Stroke(width = 2.6f))
                        vals.forEachIndexed { i, v ->
                            val p = pt(i, (v / 100f) * anim.value)
                            drawCircle(color = color, radius = 4.2f, center = p)
                            drawCircle(color = Color.White, radius = 1.8f, center = p)
                        }
                    }

                    drawPolygon(hVals, homeColor)
                    drawPolygon(aVals, awayColor)
                }

                // Clean positioned axis labels around pentagon
                Text(axes[0], fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.TopCenter))
                Text(axes[1], fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 6.dp, bottom = 36.dp))
                Text(axes[2], fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.BottomEnd).padding(end = 26.dp, bottom = 4.dp))
                Text(axes[3], fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.BottomStart).padding(start = 26.dp, bottom = 4.dp))
                Text(axes[4], fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterStart).padding(start = 6.dp, bottom = 36.dp))
            }

            // Compact Metric Comparison Rows
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                axes.forEachIndexed { i, label ->
                    val hv = hVals[i].roundToInt()
                    val av = aVals[i].roundToInt()
                    val total = (hv + av).coerceAtLeast(1)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (i == 0) String.format(Locale.US, "%.1f", homeProfile.rating) else hv.toString(),
                            fontFamily = DisplayLatinFontFamily,
                            fontSize = 11.sp,
                            fontWeight = if (hv >= av) FontWeight.Black else FontWeight.Medium,
                            color = if (hv >= av) homeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(28.dp),
                            textAlign = TextAlign.End
                        )
                        Row(
                            modifier = Modifier.weight(1f).height(5.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(Modifier.weight(hv.toFloat() / total).height(5.dp).clip(CircleShape).background(if (hv >= av) homeColor else homeColor.copy(alpha = 0.4f)))
                            Box(Modifier.weight(av.toFloat() / total).height(5.dp).clip(CircleShape).background(if (av >= hv) awayColor else awayColor.copy(alpha = 0.4f)))
                        }
                        Text(
                            text = label,
                            fontSize = 9.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(46.dp),
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                        Text(
                            text = if (i == 0) String.format(Locale.US, "%.1f", awayProfile.rating) else av.toString(),
                            fontFamily = DisplayLatinFontFamily,
                            fontSize = 11.sp,
                            fontWeight = if (av >= hv) FontWeight.Black else FontWeight.Medium,
                            color = if (av >= hv) awayColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(28.dp),
                            textAlign = TextAlign.Start
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DuelPlayerBadge(
    node: PitchPlayerNode,
    team: Team,
    color: Color,
    avgScore: Int,
    leading: Boolean,
    language: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = if (leading) 0.12f else 0.05f))
            .border(1.dp, if (leading) color.copy(alpha = 0.55f) else color.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        PlayerAvatar(
            headshotUrl = node.headshotUrl,
            contentDescription = node.displayName(language),
            playerName = node.fullNameEn ?: node.nameEn,
            teamHint = team.nameEn,
            size = 34.dp,
            modifier = Modifier.border(1.5.dp, color, CircleShape)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = node.displayName(language).substringAfterLast(" "),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$avgScore PWR",
                fontFamily = DisplayLatinFontFamily,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}
