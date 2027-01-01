package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.MatchEvent
import com.example.data.MatchStatItem
import com.example.data.MatchStatus
import com.example.data.PitchPlayerNode
import com.example.data.Team
import com.example.ui.theme.DisplayLatinFontFamily
import com.example.ui.theme.GoldStar
import com.example.ui.theme.LiveCoral
import java.util.Locale
import kotlin.math.abs

/**
 * Broadcast-style 90-minute Match Momentum Chart built from real match events
 * (goals, cards, subs) and real possession / shots stats when available.
 */
@Composable
fun MatchMomentumChartCard(
    homeTeam: Team,
    awayTeam: Team,
    events: List<MatchEvent>,
    stats: List<MatchStatItem>,
    status: MatchStatus,
    liveMinute: Int,
    language: AppLanguage,
    homeColor: Color,
    awayColor: Color,
    modifier: Modifier = Modifier
) {
    val maxMin = when (status) {
        MatchStatus.FINISHED -> 90
        MatchStatus.HALFTIME -> 45
        MatchStatus.LIVE -> liveMinute.coerceIn(5, 90)
        MatchStatus.UPCOMING -> return
    }
    if (events.isEmpty() && stats.isEmpty()) return

    val possessionBias = remember(stats) {
        val poss = stats.firstOrNull {
            it.labelEn.contains("Possession", true) || it.labelAr.contains("استحواذ")
        }
        if (poss != null && poss.homeValue + poss.awayValue > 0f) {
            ((poss.homeValue - poss.awayValue) / (poss.homeValue + poss.awayValue)) * 0.45f
        } else 0f
    }

    val bins = 18 // 5-minute windows across 90 minutes
    val values = remember(events, possessionBias, maxMin) {
        FloatArray(bins) { idx ->
            val startMin = idx * 5
            val endMin = startMin + 5
            if (startMin > maxMin) 0f
            else {
                var v = possessionBias
                events.forEach { ev ->
                    val dist = abs((ev.minute) - (startMin + 2.5f))
                    val weight = when (ev.type) {
                        "goal" -> 0.85f
                        "own_goal" -> -0.78f // own goal swings momentum to opponent
                        "missed_pen" -> -0.45f
                        "red", "second_yellow" -> -0.58f // sending off hurts that team
                        "yellow" -> -0.16f
                        "sub" -> 0.22f
                        "var" -> 0.12f
                        else -> 0.10f
                    }
                    val influence = when {
                        ev.minute in startMin..endMin -> weight
                        dist <= 10f -> weight * (1f - dist / 12f) * 0.45f
                        else -> 0f
                    }
                    v += if (ev.isHome) influence else -influence
                }
                v.coerceIn(-1f, 1f)
            }
        }
    }

    val reveal = remember(maxMin, events.size) { Animatable(0f) }
    LaunchedEffect(maxMin, events.size) {
        reveal.animateTo(1f, animationSpec = tween(750, easing = FastOutSlowInEasing))
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .testTag("match_momentum_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.AutoGraph, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (language == AppLanguage.AR) "زخم المباراة والسيطرة" else "Attack Momentum",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(homeColor))
                        Text(homeTeam.displayShortName(language).take(8), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = homeColor)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(awayColor))
                        Text(awayTeam.displayShortName(language).take(8), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = awayColor)
                    }
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            ) {
                val w = size.width
                val h = size.height
                val midY = h / 2f
                val stepX = w / (bins - 1).coerceAtLeast(1)
                val visibleBins = ((bins) * reveal.value).toInt().coerceAtLeast(2)

                // Center baseline
                drawLine(
                    color = Color.Gray.copy(alpha = 0.28f),
                    start = Offset(0f, midY),
                    end = Offset(w, midY),
                    strokeWidth = 1.5f
                )
                // Half-time dashed vertical line
                drawLine(
                    color = Color.Gray.copy(alpha = 0.35f),
                    start = Offset(w * 0.5f, 4f),
                    end = Offset(w * 0.5f, h - 4f),
                    strokeWidth = 1.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                )

                // Home area (above baseline) & Away area (below baseline)
                val homePath = Path().apply { moveTo(0f, midY) }
                val awayPath = Path().apply { moveTo(0f, midY) }
                val wavePath = Path()

                for (i in 0 until visibleBins) {
                    val x = i * stepX
                    val v = values[i]
                    val y = midY - v * (midY - 12f)
                    if (i == 0) wavePath.moveTo(x, y) else {
                        val prevX = (i - 1) * stepX
                        val prevY = midY - values[i - 1] * (midY - 12f)
                        val cx = (prevX + x) / 2f
                        wavePath.cubicTo(cx, prevY, cx, y, x, y)
                    }
                    // Bars for punchy broadcast readability
                    val barW = (stepX * 0.56f).coerceAtLeast(4f)
                    if (v >= 0f) {
                        val barH = (v * (midY - 12f)).coerceAtLeast(3f)
                        drawLine(
                            brush = Brush.verticalGradient(listOf(homeColor.copy(alpha = 0.85f), homeColor.copy(alpha = 0.22f))),
                            start = Offset(x, midY),
                            end = Offset(x, midY - barH),
                            strokeWidth = barW,
                            cap = StrokeCap.Round
                        )
                    } else {
                        val barH = (abs(v) * (midY - 12f)).coerceAtLeast(3f)
                        drawLine(
                            brush = Brush.verticalGradient(listOf(awayColor.copy(alpha = 0.22f), awayColor.copy(alpha = 0.85f))),
                            start = Offset(x, midY),
                            end = Offset(x, midY + barH),
                            strokeWidth = barW,
                            cap = StrokeCap.Round
                        )
                    }
                }
                homePath.close()
                awayPath.close()

                // Subtle trend line overlay
                drawPath(
                    path = wavePath,
                    color = Color.White.copy(alpha = 0.35f),
                    style = Stroke(width = 1.6f, cap = StrokeCap.Round)
                )

                // Goal, own goal, red & second yellow card milestone pins
                events.filter { it.type == "goal" || it.type == "own_goal" || it.type == "red" || it.type == "second_yellow" }.forEach { ev ->
                    val frac = (ev.minute / 90f).coerceIn(0.02f, 0.98f)
                    if (frac > reveal.value) return@forEach
                    val px = frac * w
                    val py = if (ev.isHome) 9f else h - 9f
                    val pinColor = when {
                        ev.type == "red" || ev.type == "second_yellow" || ev.type == "own_goal" -> LiveCoral
                        ev.isHome -> homeColor
                        else -> awayColor
                    }
                    drawCircle(color = pinColor, radius = 6.5f, center = Offset(px, py))
                    drawCircle(color = Color.White, radius = 6.5f, center = Offset(px, py), style = Stroke(1.8f))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("0'", fontFamily = DisplayLatinFontFamily, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("HT 45'", fontFamily = DisplayLatinFontFamily, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                Text("90'", fontFamily = DisplayLatinFontFamily, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private data class RatedLineupEntry(
    val node: PitchPlayerNode,
    val team: Team,
    val isHome: Boolean,
    val rating: Float,
    val goals: Int
)

/**
 * Top 3 MVP Podium showing highest-rated performers across both lineups.
 * Tapping any player card opens the detailed player stats modal.
 */
@Composable
fun MatchTopRatingsPodiumCard(
    homeTeam: Team,
    awayTeam: Team,
    homeLineup: List<PitchPlayerNode>,
    awayLineup: List<PitchPlayerNode>,
    events: List<MatchEvent>,
    isMatchStarted: Boolean,
    homeScore: Int?,
    awayScore: Int?,
    language: AppLanguage,
    onPlayerNodeClick: (PitchPlayerNode, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isMatchStarted || (homeLineup.isEmpty() && awayLineup.isEmpty())) return

    val topThree = remember(homeLineup, awayLineup, events, homeScore, awayScore, isMatchStarted) {
        val list = mutableListOf<RatedLineupEntry>()
        homeLineup.forEach { n ->
            val ev = matchEventsForPlayer(n, true, events)
            val r = computeLivePlayerRating(n, ev, true, homeScore, awayScore, true) ?: return@forEach
            list.add(RatedLineupEntry(n, homeTeam, true, r, ev.goals))
        }
        awayLineup.forEach { n ->
            val ev = matchEventsForPlayer(n, false, events)
            val r = computeLivePlayerRating(n, ev, false, homeScore, awayScore, true) ?: return@forEach
            list.add(RatedLineupEntry(n, awayTeam, false, r, ev.goals))
        }
        list.sortedWith(compareByDescending<RatedLineupEntry> { it.rating }.thenByDescending { it.goals }).take(3)
    }

    if (topThree.size < 3) return
    val ordered = listOf(topThree[1] to 2, topThree[0] to 1, topThree[2] to 3) // Silver - Gold - Bronze

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, GoldStar.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
            .testTag("match_top_ratings_podium")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = GoldStar, modifier = Modifier.size(19.dp))
                Text(
                    text = if (language == AppLanguage.AR) "أفضل 3 تقييمات في المباراة" else "Top 3 Match Performers",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                ordered.forEach { (entry, rank) ->
                    val isMvp = rank == 1
                    val medalColor = when (rank) {
                        1 -> GoldStar
                        2 -> Color(0xFF94A3B8)
                        else -> Color(0xFFD97706)
                    }
                    val pedestalHeight = when (rank) {
                        1 -> 44.dp
                        2 -> 30.dp
                        else -> 22.dp
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onPlayerNodeClick(entry.node, entry.isHome) }
                            .padding(top = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(contentAlignment = Alignment.BottomCenter) {
                            PlayerAvatar(
                                headshotUrl = entry.node.headshotUrl,
                                contentDescription = entry.node.displayName(language),
                                playerName = entry.node.fullNameEn ?: entry.node.nameEn,
                                teamHint = entry.team.nameEn,
                                size = if (isMvp) 56.dp else 46.dp,
                                containerColor = Color.White,
                                fallbackText = if (entry.node.number > 0) entry.node.number.toString() else entry.node.positionCode.take(2),
                                modifier = Modifier
                                    .border(if (isMvp) 2.5.dp else 2.dp, medalColor, CircleShape)
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(ratingBadgeColor(entry.rating))
                                    .border(1.dp, Color.White, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%.1f", entry.rating),
                                    fontFamily = DisplayLatinFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = entry.node.displayName(language).substringAfterLast(" "),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isMvp) FontWeight.ExtraBold else FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            TeamCrest(team = entry.team, size = 13.dp)
                            if (entry.goals > 0) {
                                Text("⚽${entry.goals}", fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(pedestalHeight)
                                .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(medalColor.copy(alpha = 0.28f), medalColor.copy(alpha = 0.10f))
                                    )
                                )
                                .border(
                                    width = 1.dp,
                                    color = medalColor.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "#$rank",
                                fontFamily = DisplayLatinFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (isMvp) 16.sp else 13.sp,
                                color = medalColor
                            )
                        }
                    }
                }
            }
        }
    }
}
