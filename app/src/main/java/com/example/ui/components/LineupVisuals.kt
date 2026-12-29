package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.LivePlayerStats
import com.example.data.LiveSportsApi
import com.example.data.MatchEvent
import com.example.data.PitchPlayerNode
import com.example.data.Team
import com.example.ui.theme.DisplayLatinFontFamily
import com.example.ui.theme.GoldStar
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.WinGreen
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs

data class PlayerEventSummary(
    val goals: Int = 0,
    val yellowCards: Int = 0,
    val redCards: Int = 0,
    val subbed: Boolean = false,
    val events: List<MatchEvent> = emptyList()
)

internal fun ratingBadgeColor(rating: Float): Color = when {
    rating >= 8.0f -> Color(0xFF059669)
    rating >= 7.2f -> Color(0xFF10B981)
    rating >= 6.6f -> Color(0xFF0FA391)
    rating >= 6.0f -> Color(0xFFD97706)
    else -> Color(0xFFDC2626)
}

internal fun computeLivePlayerRating(
    node: PitchPlayerNode,
    summary: PlayerEventSummary,
    isHome: Boolean,
    homeScore: Int?,
    awayScore: Int?,
    isMatchStarted: Boolean
): Float? {
    if (!isMatchStarted) return null
    val teamGoals = (if (isHome) homeScore else awayScore) ?: 0
    val oppGoals = (if (isHome) awayScore else homeScore) ?: 0
    val seed = abs((node.nameEn + node.number).hashCode())
    var rating = 6.5f + ((seed % 7) - 3) * 0.1f

    // Event-driven rating adjustments
    rating += summary.goals * 0.95f
    rating -= summary.yellowCards * 0.30f
    rating -= summary.redCards * 1.45f
    if (summary.subbed) rating -= 0.10f

    val pos = node.positionCode.uppercase()
    val isDefenderOrGk = pos.startsWith("G") || pos.startsWith("D") || pos in setOf("CB", "LB", "RB", "LWB", "RWB")
    if (isDefenderOrGk) {
        if (oppGoals == 0) rating += 0.45f
        else rating -= (oppGoals * 0.15f).coerceAtMost(0.6f)
    }
    if (teamGoals > oppGoals) rating += 0.25f
    else if (teamGoals < oppGoals) rating -= 0.20f

    return ((rating.coerceIn(4.8f, 9.8f)) * 10f).toInt() / 10f
}

@Composable
internal fun PlayerRatingPill(
    rating: Float,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bg = ratingBadgeColor(rating)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(if (compact) 5.dp else 7.dp))
            .background(bg)
            .border(0.8.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(if (compact) 5.dp else 7.dp))
            .padding(horizontal = if (compact) 3.5.dp else 5.5.dp, vertical = if (compact) 0.5.dp else 1.5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = String.format(Locale.US, "%.1f", rating),
            color = Color.White,
            fontFamily = DisplayLatinFontFamily,
            fontSize = if (compact) 7.sp else 9.5.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1
        )
    }
}

internal fun matchEventsForPlayer(
    node: PitchPlayerNode,
    isHome: Boolean,
    allEvents: List<MatchEvent>
): PlayerEventSummary {
    if (allEvents.isEmpty()) return PlayerEventSummary()
    val candidates = listOfNotNull(
        node.nameAr,
        node.nameEn,
        node.fullNameEn
    )
        .map { it.lowercase().trim() }
        .filter { it.length >= 3 }
    val surnames = candidates
        .map { it.split(" ").lastOrNull().orEmpty() }
        .filter { it.length >= 3 }
        .distinct()

    var goals = 0
    var yellows = 0
    var reds = 0
    var subbed = false
    val matchedEvents = mutableListOf<MatchEvent>()

    allEvents.forEach { ev ->
        if (ev.isHome != isHome) return@forEach
        val evPlayers = listOf(ev.playerAr.lowercase(), ev.playerEn.lowercase())
        val matched = evPlayers.any { ep ->
            candidates.any { c -> ep.contains(c) || c.contains(ep) } ||
                surnames.any { s -> ep.contains(s) }
        }
        if (!matched) return@forEach
        matchedEvents.add(ev)
        when (ev.type) {
            "goal" -> goals++
            "yellow" -> yellows++
            "red" -> reds++
            "sub" -> subbed = true
        }
    }
    return PlayerEventSummary(
        goals = goals,
        yellowCards = yellows,
        redCards = reds,
        subbed = subbed,
        events = matchedEvents.sortedBy { it.minute }
    )
}

internal fun safeJerseyAccent(raw: Color): Color {
    return when {
        raw.luminance() > 0.88f -> Color(0xFFF8FAFC)
        raw.luminance() < 0.05f -> Color(0xFF1E293B)
        else -> raw
    }
}

/**
 * Clean circular football jersey silhouette fallback rendered behind player number
 * so teams without real player headshots still look sharp like pro broadcast graphics.
 */
@Composable
fun JerseyFallbackCircle(
    number: Int,
    kitColor: Color,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val bodyColor = safeJerseyAccent(kitColor)
    val textColor = if (bodyColor.luminance() > 0.52f) Color(0xFF0F172A) else Color.White
    val outlineColor = if (bodyColor.luminance() > 0.52f) Color(0xFF334155).copy(alpha = 0.4f) else Color.White.copy(alpha = 0.35f)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFF0B1722).copy(alpha = 0.72f)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.14f)) {
            val w = this.size.width
            val h = this.size.height
            val shirt = Path().apply {
                moveTo(w * 0.28f, h * 0.08f)
                lineTo(w * 0.02f, h * 0.30f)
                lineTo(w * 0.17f, h * 0.48f)
                lineTo(w * 0.25f, h * 0.40f)
                lineTo(w * 0.25f, h * 0.94f)
                lineTo(w * 0.75f, h * 0.94f)
                lineTo(w * 0.75f, h * 0.40f)
                lineTo(w * 0.83f, h * 0.48f)
                lineTo(w * 0.98f, h * 0.30f)
                lineTo(w * 0.72f, h * 0.08f)
                quadraticTo(w * 0.50f, h * 0.24f, w * 0.28f, h * 0.08f)
                close()
            }
            drawPath(shirt, color = bodyColor)
            drawPath(shirt, color = outlineColor, style = Stroke(width = 1.6f))
        }
        Text(
            text = if (number > 0) number.toString() else "–",
            color = textColor,
            fontFamily = DisplayLatinFontFamily,
            fontWeight = FontWeight.Black,
            fontSize = (size.value * 0.29f).sp,
            modifier = Modifier.padding(top = size * 0.08f)
        )
    }
}

@Composable
internal fun PlayerNodeEventBadges(
    summary: PlayerEventSummary,
    modifier: Modifier = Modifier
) {
    if (summary.goals == 0 && summary.yellowCards == 0 && summary.redCards == 0 && !summary.subbed) return
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (summary.goals > 0) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(0.8.dp, Color(0xFF0F172A), CircleShape)
                    .padding(horizontal = 3.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SportsSoccer,
                        contentDescription = null,
                        tint = Color(0xFF0F172A),
                        modifier = Modifier.size(9.dp)
                    )
                    if (summary.goals > 1) {
                        Text(
                            text = summary.goals.toString(),
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF0F172A),
                            fontFamily = DisplayLatinFontFamily
                        )
                    }
                }
            }
        }
        if (summary.yellowCards > 0) {
            Canvas(modifier = Modifier.size(width = 7.dp, height = 10.dp)) {
                drawRoundRect(
                    color = Color(0xFFFACC15),
                    topLeft = Offset.Zero,
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(2f, 2f)
                )
                drawRoundRect(
                    color = Color(0xFF713F12),
                    topLeft = Offset.Zero,
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(2f, 2f),
                    style = Stroke(width = 1f)
                )
            }
        }
        if (summary.redCards > 0) {
            Canvas(modifier = Modifier.size(width = 7.dp, height = 10.dp)) {
                drawRoundRect(
                    color = Color(0xFFEF4444),
                    topLeft = Offset.Zero,
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(2f, 2f)
                )
                drawRoundRect(
                    color = Color(0xFF7F1D1D),
                    topLeft = Offset.Zero,
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(2f, 2f),
                    style = Stroke(width = 1f)
                )
            }
        }
        if (summary.subbed) {
            Box(
                modifier = Modifier
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF10B981))
                    .border(0.8.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapHoriz,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(9.dp)
                )
            }
        }
    }
}

/**
 * Clean grouped lineup list view (Goalkeepers / Defenders / Midfielders / Forwards)
 */
@Composable
fun LineupGroupedListView(
    players: List<PitchPlayerNode>,
    isHome: Boolean,
    events: List<MatchEvent>,
    teamColor: Color,
    teamHint: String?,
    language: AppLanguage,
    showRatings: Boolean = false,
    homeScore: Int? = null,
    awayScore: Int? = null,
    selectedNodeKey: String? = null,
    onPlayerClick: (String) -> Unit,
    onNodeClick: ((PitchPlayerNode, Boolean) -> Unit)? = null
) {
    val groups = listOf(
        Triple("GK", if (language == AppLanguage.AR) "حراسة المرمى" else "Goalkeepers", Color(0xFFF59E0B)),
        Triple("DEF", if (language == AppLanguage.AR) "خط الدفاع" else "Defenders", Color(0xFF0EA5E9)),
        Triple("MID", if (language == AppLanguage.AR) "خط الوسط" else "Midfielders", Color(0xFF10B981)),
        Triple("FWD", if (language == AppLanguage.AR) "خط الهجوم" else "Forwards", Color(0xFFEF4444))
    )

    fun bucketOf(code: String): String {
        val c = code.uppercase()
        return when {
            c.startsWith("G") -> "GK"
            c.startsWith("D") || c in setOf("CB", "LB", "RB", "LWB", "RWB", "FB") -> "DEF"
            c.startsWith("M") || c in setOf("CM", "CDM", "CAM", "DM", "AM", "LM", "RM") -> "MID"
            else -> "FWD"
        }
    }

    val safeAccent = safeJerseyAccent(teamColor)
    var revealed by remember(players, isHome) { mutableStateOf(false) }
    LaunchedEffect(players, isHome) { revealed = true }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        groups.forEachIndexed { groupIdx, (key, title, dotColor) ->
            val groupPlayers = players.filter { bucketOf(it.positionCode) == key }
            if (groupPlayers.isNotEmpty()) {
                val groupRatings = remember(groupPlayers, events, homeScore, awayScore, showRatings, isHome) {
                    if (!showRatings) emptyList()
                    else groupPlayers.mapNotNull { node ->
                        computeLivePlayerRating(node, matchEventsForPlayer(node, isHome, events), isHome, homeScore, awayScore, true)
                    }
                }
                val avgGroupRating = if (groupRatings.isNotEmpty()) ((groupRatings.average().toFloat()) * 10f).toInt() / 10f else null

                AnimatedVisibility(
                    visible = revealed,
                    enter = fadeIn(tween(260, delayMillis = groupIdx * 55)) +
                        slideInVertically(
                            animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                            initialOffsetY = { it / 4 }
                        )
                ) {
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
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(dotColor.copy(alpha = 0.14f), dotColor.copy(alpha = 0.04f))
                                        )
                                    )
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 4.dp, height = 15.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(dotColor)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.weight(1f))
                                if (avgGroupRating != null) {
                                    PlayerRatingPill(rating = avgGroupRating, compact = true)
                                    Spacer(Modifier.width(8.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(dotColor.copy(alpha = 0.16f))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = groupPlayers.size.toString(),
                                        fontFamily = DisplayLatinFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = dotColor
                                    )
                                }
                            }
                            val haptics = LocalHapticFeedback.current
                            groupPlayers.forEachIndexed { idx, node ->
                                val evSum = matchEventsForPlayer(node, isHome, events)
                                val rating = computeLivePlayerRating(node, evSum, isHome, homeScore, awayScore, showRatings)
                                val fullKey = "${if (isHome) "h" else "a"}_${node.number}_${node.nameEn}"
                                val isSelected = selectedNodeKey != null && selectedNodeKey == fullKey
                                val rowInteraction = remember { MutableInteractionSource() }
                                val rowPressed by rowInteraction.collectIsPressedAsState()
                                val rowScale by animateFloatAsState(
                                    targetValue = if (rowPressed) 0.975f else 1f,
                                    animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessHigh),
                                    label = "list_row_scale_${node.number}"
                                )
                                val rowBg by animateColorAsState(
                                    targetValue = when {
                                        isSelected -> safeAccent.copy(alpha = 0.16f)
                                        rowPressed -> MaterialTheme.colorScheme.surfaceContainerHigh
                                        else -> Color.Transparent
                                    },
                                    animationSpec = tween(180),
                                    label = "list_row_bg_${node.number}"
                                )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        scaleX = rowScale
                                        scaleY = rowScale
                                    }
                                    .background(rowBg)
                                    .clickable(interactionSource = rowInteraction, indication = null) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (onNodeClick != null) onNodeClick(node, isHome)
                                        else node.playerId?.let(onPlayerClick)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) safeAccent else safeAccent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (node.number > 0) node.number.toString() else "–",
                                        fontFamily = DisplayLatinFontFamily,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isSelected && safeAccent.luminance() <= 0.55f) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (!node.headshotUrl.isNullOrBlank()) {
                                    PlayerAvatar(
                                        headshotUrl = node.headshotUrl,
                                        contentDescription = node.displayName(language),
                                        playerName = node.fullNameEn ?: node.nameEn,
                                        teamHint = teamHint,
                                        size = 42.dp,
                                        modifier = Modifier.border(
                                            width = if (isSelected) 2.2.dp else 1.5.dp,
                                            color = if (isSelected) safeAccent else dotColor.copy(alpha = 0.55f),
                                            shape = CircleShape
                                        )
                                    )
                                } else {
                                    JerseyFallbackCircle(
                                        number = node.number,
                                        kitColor = teamColor,
                                        size = 42.dp
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = node.displayName(language),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (node.isCaptain) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(Color(0xFFFACC15))
                                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                                            ) {
                                                Text(
                                                    text = "C",
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = Color(0xFF1F1300)
                                                )
                                            }
                                        }
                                    }
                                }
                                PlayerNodeEventBadges(summary = evSum)
                                if (rating != null) {
                                    PlayerRatingPill(rating = rating, compact = false)
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(dotColor.copy(alpha = 0.14f))
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = node.positionCode.uppercase().take(3),
                                        fontFamily = DisplayLatinFontFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = dotColor
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            if (idx < groupPlayers.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                )
                            }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact head-to-head tactical lineup comparison card built strictly from real lineup/event data.
 */
@Composable
fun LineupComparisonCard(
    homeTeam: Team,
    awayTeam: Team,
    homeLineup: List<PitchPlayerNode>,
    awayLineup: List<PitchPlayerNode>,
    homeFormation: String,
    awayFormation: String,
    homeBenchCount: Int,
    awayBenchCount: Int,
    events: List<MatchEvent>,
    language: AppLanguage,
    showRatings: Boolean = false,
    homeScore: Int? = null,
    awayScore: Int? = null
) {
    val isAr = language == AppLanguage.AR
    val homeColor = safeJerseyAccent(if (homeTeam.primaryColor == Color.White) homeTeam.accentColor else homeTeam.primaryColor)
    val awayColor = safeJerseyAccent(if (awayTeam.primaryColor == Color.White) awayTeam.accentColor else awayTeam.primaryColor)
    val homeGoals = events.count { it.isHome && it.type == "goal" }
    val awayGoals = events.count { !it.isHome && it.type == "goal" }
    val homeCards = events.count { it.isHome && (it.type == "yellow" || it.type == "red") }
    val awayCards = events.count { !it.isHome && (it.type == "yellow" || it.type == "red") }
    val homeCap = homeLineup.firstOrNull { it.isCaptain }?.displayName(language)?.split(" ")?.lastOrNull() ?: "—"
    val awayCap = awayLineup.firstOrNull { it.isCaptain }?.displayName(language)?.split(" ")?.lastOrNull() ?: "—"

    val homeAvg = remember(homeLineup, events, homeScore, awayScore, showRatings) {
        if (!showRatings || homeLineup.isEmpty()) null
        else {
            val rs = homeLineup.mapNotNull { n ->
                computeLivePlayerRating(n, matchEventsForPlayer(n, true, events), true, homeScore, awayScore, true)
            }
            if (rs.isEmpty()) null else ((rs.average().toFloat()) * 10f).toInt() / 10f
        }
    }
    val awayAvg = remember(awayLineup, events, homeScore, awayScore, showRatings) {
        if (!showRatings || awayLineup.isEmpty()) null
        else {
            val rs = awayLineup.mapNotNull { n ->
                computeLivePlayerRating(n, matchEventsForPlayer(n, false, events), false, homeScore, awayScore, true)
            }
            if (rs.isEmpty()) null else ((rs.average().toFloat()) * 10f).toInt() / 10f
        }
    }

    var appeared by remember(homeTeam.id, awayTeam.id) { mutableStateOf(false) }
    LaunchedEffect(homeTeam.id, awayTeam.id) {
        delay(80)
        appeared = true
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Dual-team color wash header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(homeColor.copy(alpha = 0.16f), Color.Transparent, awayColor.copy(alpha = 0.16f))
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    TeamCrest(team = homeTeam, size = 24.dp)
                    Text(
                        homeTeam.displayShortName(language),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (isAr) "مقارنة التشكيلتين" else "Lineup Compare",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Spacer(Modifier.weight(1f))
                    Text(
                        awayTeam.displayShortName(language),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    TeamCrest(team = awayTeam, size = 24.dp)
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                // Formation badge showdown
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(homeColor.copy(alpha = 0.14f))
                            .border(0.8.dp, homeColor.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = homeFormation.ifBlank { "—" },
                            fontFamily = DisplayLatinFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = homeColor
                        )
                    }
                    Text(
                        text = if (isAr) "الخطة التكتيكية" else "Formation",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(awayColor.copy(alpha = 0.14f))
                            .border(0.8.dp, awayColor.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = awayFormation.ifBlank { "—" },
                            fontFamily = DisplayLatinFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = awayColor
                        )
                    }
                }

                // Average Rating Showdown bar
                if (homeAvg != null && awayAvg != null) {
                    LineupCompareBarRow(
                        leftDisplay = String.format(Locale.US, "%.1f", homeAvg),
                        rightDisplay = String.format(Locale.US, "%.1f", awayAvg),
                        center = if (isAr) "متوسط التقييم" else "Avg Rating",
                        leftVal = homeAvg,
                        rightVal = awayAvg,
                        leftColor = homeColor,
                        rightColor = awayColor,
                        appeared = appeared
                    )
                }

                LineupCompareMetricRow(homeCap, if (isAr) "القائد" else "Captain", awayCap, homeColor, awayColor)
                if (homeBenchCount > 0 || awayBenchCount > 0) {
                    LineupCompareBarRow(
                        leftDisplay = homeBenchCount.toString(),
                        rightDisplay = awayBenchCount.toString(),
                        center = if (isAr) "البدلاء" else "Bench",
                        leftVal = homeBenchCount.toFloat(),
                        rightVal = awayBenchCount.toFloat(),
                        leftColor = homeColor,
                        rightColor = awayColor,
                        appeared = appeared
                    )
                }
                if (homeGoals > 0 || awayGoals > 0) {
                    LineupCompareBarRow(
                        leftDisplay = homeGoals.toString(),
                        rightDisplay = awayGoals.toString(),
                        center = if (isAr) "الأهداف" else "Goals",
                        leftVal = homeGoals.toFloat(),
                        rightVal = awayGoals.toFloat(),
                        leftColor = homeColor,
                        rightColor = awayColor,
                        appeared = appeared
                    )
                }
                if (homeCards > 0 || awayCards > 0) {
                    LineupCompareBarRow(
                        leftDisplay = homeCards.toString(),
                        rightDisplay = awayCards.toString(),
                        center = if (isAr) "البطاقات" else "Cards",
                        leftVal = homeCards.toFloat(),
                        rightVal = awayCards.toFloat(),
                        leftColor = homeColor,
                        rightColor = awayColor,
                        appeared = appeared
                    )
                }
            }
        }
    }
}

@Composable
private fun LineupCompareBarRow(
    leftDisplay: String,
    rightDisplay: String,
    center: String,
    leftVal: Float,
    rightVal: Float,
    leftColor: Color,
    rightColor: Color,
    appeared: Boolean
) {
    val total = (leftVal + rightVal).coerceAtLeast(0.01f)
    val targetLeftFrac = (leftVal / total).coerceIn(0.08f, 0.92f)
    val animLeftFrac by animateFloatAsState(
        targetValue = if (appeared) targetLeftFrac else 0.5f,
        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
        label = "compare_bar_$center"
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = leftDisplay,
                fontFamily = DisplayLatinFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = center,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1.4f)
            )
            Text(
                text = rightDisplay,
                fontFamily = DisplayLatinFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(animLeftFrac)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(if (leftVal >= rightVal) leftColor else leftColor.copy(alpha = 0.45f))
            )
            Box(
                modifier = Modifier
                    .weight((1f - animLeftFrac).coerceAtLeast(0.08f))
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(if (rightVal > leftVal) rightColor else rightColor.copy(alpha = 0.45f))
            )
        }
    }
}

@Composable
private fun LineupCompareMetricRow(
    left: String,
    center: String,
    right: String,
    leftColor: Color = MaterialTheme.colorScheme.primary,
    rightColor: Color = MaterialTheme.colorScheme.secondary
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = left,
            fontFamily = DisplayLatinFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = leftColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = center,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = right,
            fontFamily = DisplayLatinFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = rightColor,
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

private fun localizeRosterStatLabel(raw: String, isAr: Boolean): String {
    if (!isAr) return raw
    return when (raw.trim().lowercase()) {
        "g", "goals", "totalgoals" -> "الأهداف"
        "a", "assists", "goalassists" -> "صناعة"
        "sh", "shots", "totalshots" -> "تسديدات"
        "st", "sog", "shots on target", "shotsontarget", "shotsongoal" -> "على المرمى"
        "sv", "saves" -> "تصديات"
        "ga", "goals conceded", "goalsagainst", "goalsconceded" -> "أهداف مستقبلة"
        "fc", "fouls", "fouls committed", "foulscommitted" -> "أخطاء مرتكبة"
        "fs", "fouled", "fouls suffered", "foulssuffered", "foulsdrawn" -> "أخطاء محتسبة"
        "of", "offsides", "offside" -> "تسلل"
        "yc", "yellow cards", "yellowcards" -> "صفراء"
        "rc", "red cards", "redcards" -> "حمراء"
        "min", "minutes", "minutesplayed" -> "الدقائق"
        "app", "appearances", "gp" -> "المباريات"
        "cs", "clean sheets", "cleansheets" -> "شباك نظيفة"
        "sub", "subins", "subouts" -> "تبديلات"
        else -> raw
    }
}

/**
 * Detailed interactive player statistics modal opened when tapping any player's photo or name
 * in the pitch view, grouped lineup list, or substitutes bench.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LineupPlayerQuickSheet(
    node: PitchPlayerNode,
    team: Team,
    isHome: Boolean,
    events: List<MatchEvent>,
    isMatchStarted: Boolean,
    homeScore: Int?,
    awayScore: Int?,
    language: AppLanguage,
    leagueSlug: String = "",
    onDismiss: () -> Unit,
    onOpenFullProfile: (String) -> Unit
) {
    val isAr = language == AppLanguage.AR
    val evSum = matchEventsForPlayer(node, isHome, events)
    val rating = computeLivePlayerRating(node, evSum, isHome, homeScore, awayScore, isMatchStarted)
    val teamColor = if (team.primaryColor == Color.White) team.accentColor else team.primaryColor
    val safeTeamColor = safeJerseyAccent(teamColor)
    val posColor = positionBadgeColor(node.positionCode)
    val isGk = node.positionCode.uppercase().startsWith("G")

    var selectedTab by remember(node.number, node.nameEn) { mutableIntStateOf(0) } // 0 = Match, 1 = Season
    var seasonStats by remember(node.espnAthleteId, node.nameEn) { mutableStateOf<LivePlayerStats?>(null) }
    var isLoadingSeason by remember(node.espnAthleteId, node.nameEn) { mutableStateOf(false) }
    var seasonFetchDone by remember(node.espnAthleteId, node.nameEn) { mutableStateOf(false) }

    val ratingSweep = remember(rating) { Animatable(0f) }
    LaunchedEffect(rating) {
        if (rating != null) {
            ratingSweep.animateTo(
                targetValue = ((rating - 4.0f) / 6.0f).coerceIn(0.15f, 1f) * 360f,
                animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing)
            )
        }
    }

    LaunchedEffect(node.espnAthleteId, leagueSlug) {
        val athleteId = node.espnAthleteId?.trim().orEmpty()
        if (athleteId.isNotBlank() && athleteId.all(Char::isDigit)) {
            isLoadingSeason = true
            try {
                seasonStats = LiveSportsApi.fetchPlayerLiveStats(leagueSlug, athleteId)
            } finally {
                isLoadingSeason = false
                seasonFetchDone = true
            }
        } else {
            seasonFetchDone = true
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Atmospheric team-tinted hero header with animated circular rating gauge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(safeTeamColor.copy(alpha = 0.18f), MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f))
                        )
                    )
                    .border(1.dp, safeTeamColor.copy(alpha = 0.30f), RoundedCornerShape(22.dp))
                    .padding(14.dp)
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    if (!node.headshotUrl.isNullOrBlank()) {
                        PlayerAvatar(
                            headshotUrl = node.headshotUrl,
                            contentDescription = node.displayName(language),
                            playerName = node.fullNameEn ?: node.nameEn,
                            teamHint = team.nameEn,
                            size = 68.dp,
                            modifier = Modifier.border(2.5.dp, safeTeamColor, CircleShape)
                        )
                    } else {
                        JerseyFallbackCircle(
                            number = node.number,
                            kitColor = teamColor,
                            size = 68.dp
                        )
                    }
                    if (node.number > 0) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(safeTeamColor)
                                .border(1.8.dp, MaterialTheme.colorScheme.surface, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = node.number.toString(),
                                fontFamily = DisplayLatinFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = if (safeTeamColor.luminance() > 0.55f) Color(0xFF0F172A) else Color.White
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = (node.fullNameEn?.takeIf { !isAr && it.isNotBlank() } ?: node.displayName(language)),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (node.isCaptain) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(GoldStar)
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text("C", fontSize = 9.sp, fontWeight = FontWeight.Black, color = Color(0xFF1F1300))
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TeamCrest(team = team, size = 18.dp)
                        Text(
                            text = team.displayShortName(language),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(posColor.copy(alpha = 0.16f))
                                .border(0.6.dp, posColor.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = node.positionCode.uppercase().take(3),
                                color = posColor,
                                fontFamily = DisplayLatinFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
                if (rating != null) {
                    val rColor = ratingBadgeColor(rating)
                    Box(
                        modifier = Modifier.size(58.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawArc(
                                color = rColor.copy(alpha = 0.18f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = rColor,
                                startAngle = -90f,
                                sweepAngle = ratingSweep.value,
                                useCenter = false,
                                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = String.format(Locale.US, "%.1f", rating),
                                fontFamily = DisplayLatinFontFamily,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Black,
                                color = rColor
                            )
                            Text(
                                text = if (isAr) "تقييم" else "RTG",
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Sleek 2-tab switcher: This Match vs Season Stats
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val tabLabels = listOf(
                    if (isAr) "هذه المباراة" else "This Match",
                    if (isAr) "إحصائيات الموسم" else "Season Stats"
                )
                tabLabels.forEachIndexed { idx, label ->
                    val active = selectedTab == idx
                    val bg by animateColorAsState(
                        targetValue = if (active) MaterialTheme.colorScheme.primary else Color.Transparent,
                        animationSpec = tween(200),
                        label = "player_modal_tab_bg_$idx"
                    )
                    val txtColor by animateColorAsState(
                        targetValue = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(200),
                        label = "player_modal_tab_txt_$idx"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(bg)
                            .clickable { selectedTab = idx }
                            .testTag("player_modal_tab_$idx"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = txtColor,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // Tabbed body content with smooth AnimatedContent transition
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    fadeIn(tween(220)).togetherWith(fadeOut(tween(160)))
                },
                label = "player_modal_body"
            ) { tab ->
                if (tab == 0) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Quick Match Events Strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            QuickStatCell(evSum.goals.toString(), if (isAr) "الأهداف" else "Goals", WinGreen)
                            QuickStatCell(evSum.yellowCards.toString(), if (isAr) "صفراء" else "Yellow", GoldStar)
                            QuickStatCell(evSum.redCards.toString(), if (isAr) "حمراء" else "Red", LiveCoral)
                            QuickStatCell(if (evSum.subbed) (if (isAr) "نعم" else "Yes") else "—", if (isAr) "تبديل" else "Sub", MaterialTheme.colorScheme.primary)
                        }

                        // Real per-match statistics from ESPN roster payload
                        if (node.matchStats.isNotEmpty()) {
                            PlayerStatCategoryCard(
                                title = if (isAr) "أرقام اللاعب في المباراة" else "Match Performance",
                                accent = safeTeamColor,
                                items = node.matchStats.map { (lbl, valStr) ->
                                    Triple(valStr, localizeRosterStatLabel(lbl, isAr), MaterialTheme.colorScheme.onSurface)
                                }
                            )
                        } else if (!isMatchStarted) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (isAr) "ستظهر الأرقام التفصيلية للاعب فور انطلاق المباراة. يمكنك الاطلاع على إحصائيات الموسم الآن." else "Detailed match stats appear after kickoff. Switch to Season Stats to see full records.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }

                        // Minute-by-minute events for this player
                        if (evSum.events.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (isAr) "أحداث اللاعب في المباراة" else "Match Events Timeline",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                evSum.events.forEach { ev ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.7f))
                                            .border(0.6.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                                                .padding(horizontal = 7.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = "${ev.minute}'",
                                                fontFamily = DisplayLatinFontFamily,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Text(
                                            text = when (ev.type) {
                                                "goal" -> if (isAr) "⚽ هدف مسجل" else "⚽ Goal scored"
                                                "yellow" -> if (isAr) "🟨 بطاقة صفراء" else "🟨 Yellow card"
                                                "red" -> if (isAr) "🟥 بطاقة حمراء" else "🟥 Red card"
                                                "sub" -> if (isAr) "🔄 تبديل" else "🔄 Substitution"
                                                else -> ev.type
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Season Stats Tab (Real ESPN Live Player Statistics)
                    when {
                        isLoadingSeason -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(28.dp),
                                    strokeWidth = 2.5.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (isAr) "جاري جلب إحصائيات الموسم الدقيقة..." else "Loading live season statistics...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        seasonStats != null -> {
                            val s = seasonStats!!
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                // Attacking & Appearances Card
                                val attackItems = buildList<Triple<String, String, Color>> {
                                    s.appearances?.let { add(Triple(it.toString(), if (isAr) "المباريات" else "Matches", MaterialTheme.colorScheme.onSurface)) }
                                    s.starts?.let { add(Triple(it.toString(), if (isAr) "أساسي" else "Starts", MaterialTheme.colorScheme.onSurface)) }
                                    s.minutes?.let { add(Triple("$it'", if (isAr) "الدقائق" else "Minutes", MaterialTheme.colorScheme.primary)) }
                                    s.goals?.let { add(Triple(it.toString(), if (isAr) "الأهداف" else "Goals", WinGreen)) }
                                    s.assists?.let { add(Triple(it.toString(), if (isAr) "صناعة" else "Assists", MaterialTheme.colorScheme.primary)) }
                                    s.shots?.let { add(Triple(it.toString(), if (isAr) "تسديدات" else "Shots", MaterialTheme.colorScheme.onSurface)) }
                                    s.shotsOnTarget?.let { add(Triple(it.toString(), if (isAr) "على المرمى" else "On Target", WinGreen)) }
                                }
                                if (attackItems.isNotEmpty()) {
                                    val shotAccuracy = if ((s.shots ?: 0) > 0 && s.shotsOnTarget != null) {
                                        ((s.shotsOnTarget.toFloat() / s.shots!!.toFloat()) * 100f).coerceIn(0f, 100f)
                                    } else null
                                    PlayerStatCategoryCard(
                                        title = if (isAr) "المشاركة والهجوم" else "Appearances & Attack",
                                        accent = WinGreen,
                                        items = attackItems,
                                        progressBar = shotAccuracy?.let {
                                            Triple(
                                                if (isAr) "دقة التسديد على المرمى" else "Shot Accuracy",
                                                "${it.toInt()}%",
                                                it / 100f
                                            )
                                        }
                                    )
                                }

                                // Goalkeeping Card (shown for GKs or if player recorded GK stats)
                                val gkItems = buildList<Triple<String, String, Color>> {
                                    s.saves?.let { add(Triple(it.toString(), if (isAr) "تصديات" else "Saves", MaterialTheme.colorScheme.primary)) }
                                    s.cleanSheets?.let { add(Triple(it.toString(), if (isAr) "شباك نظيفة" else "Clean Sheets", WinGreen)) }
                                    s.goalsConceded?.let { add(Triple(it.toString(), if (isAr) "أهداف مستقبلة" else "Conceded", LiveCoral)) }
                                }
                                if (gkItems.isNotEmpty() && (isGk || (s.saves ?: 0) > 0 || (s.cleanSheets ?: 0) > 0)) {
                                    PlayerStatCategoryCard(
                                        title = if (isAr) "حراسة المرمى" else "Goalkeeping",
                                        accent = Color(0xFFF59E0B),
                                        items = gkItems
                                    )
                                }

                                // Passing & Discipline Card
                                val disciplineItems = buildList<Triple<String, String, Color>> {
                                    s.yellowCards?.let { add(Triple(it.toString(), if (isAr) "صفراء" else "Yellow", GoldStar)) }
                                    s.redCards?.let { add(Triple(it.toString(), if (isAr) "حمراء" else "Red", LiveCoral)) }
                                    s.foulsCommitted?.let { add(Triple(it.toString(), if (isAr) "أخطاء مرتكبة" else "Fouls", MaterialTheme.colorScheme.onSurface)) }
                                    s.foulsSuffered?.let { add(Triple(it.toString(), if (isAr) "أخطاء محتسبة" else "Fouled", MaterialTheme.colorScheme.onSurface)) }
                                    s.offsides?.let { add(Triple(it.toString(), if (isAr) "تسلل" else "Offsides", MaterialTheme.colorScheme.onSurface)) }
                                }
                                val passFrac = s.passPct?.replace("%", "")?.trim()?.toFloatOrNull()?.div(100f)?.coerceIn(0f, 1f)
                                if (disciplineItems.isNotEmpty() || passFrac != null) {
                                    PlayerStatCategoryCard(
                                        title = if (isAr) "التمرير والانضباط" else "Passing & Discipline",
                                        accent = Color(0xFF0EA5E9),
                                        items = disciplineItems,
                                        progressBar = passFrac?.let {
                                            Triple(
                                                if (isAr) "دقة التمرير" else "Pass Accuracy",
                                                "${s.passPct?.replace("%", "")?.trim()}%",
                                                it
                                            )
                                        }
                                    )
                                }

                                // Extra raw ESPN stats
                                if (s.extraStats.isNotEmpty()) {
                                    PlayerStatCategoryCard(
                                        title = if (isAr) "إحصائيات إضافية" else "More Statistics",
                                        accent = safeTeamColor,
                                        items = s.extraStats.map { (label, valStr) ->
                                            Triple(valStr, localizeRosterStatLabel(label, isAr), MaterialTheme.colorScheme.onSurface)
                                        }
                                    )
                                }
                            }
                        }
                        seasonFetchDone -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (isAr) "لا توجد إحصائيات موسم تفصيلية منشورة حالياً لهذا اللاعب." else "Detailed season statistics are not published yet for this player.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (node.playerId != null) {
                Button(
                    onClick = {
                        onDismiss()
                        onOpenFullProfile(node.playerId)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("player_quick_sheet_profile_button")
                ) {
                    Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isAr) "عرض الملف الكامل للاعب" else "View full player profile", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PlayerStatCategoryCard(
    title: String,
    accent: Color,
    items: List<Triple<String, String, Color>>,
    progressBar: Triple<String, String, Float>? = null
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Box(
                    modifier = Modifier
                        .size(width = 4.dp, height = 14.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(accent)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (progressBar != null) {
                val (barLabel, barText, barTarget) = progressBar
                val animFraction by animateFloatAsState(
                    targetValue = barTarget.coerceIn(0.02f, 1f),
                    animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
                    label = "stat_bar_$barLabel"
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = barLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = barText,
                            fontFamily = DisplayLatinFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = accent
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animFraction)
                                .height(7.dp)
                                .clip(CircleShape)
                                .background(accent)
                        )
                    }
                }
            }

            items.chunked(3).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { (value, label, color) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                .padding(vertical = 9.dp, horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            QuickStatCell(value = value, label = label, color = color)
                        }
                    }
                    repeat(3 - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickStatCell(value: String, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = DisplayLatinFontFamily,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            fontSize = 9.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
