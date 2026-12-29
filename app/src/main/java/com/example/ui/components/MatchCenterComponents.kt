package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sports
import androidx.compose.material.icons.rounded.Stadium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.FormResult
import com.example.data.H2HMatch
import com.example.data.MatchEvent
import com.example.data.MatchStatus
import com.example.data.SubPlayerItem
import com.example.data.Team
import com.example.ui.theme.DisplayLatinFontFamily
import com.example.ui.theme.GoldStar
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.WinGreen

@Composable
fun MatchClockTimelineBar(
    events: List<MatchEvent>,
    status: MatchStatus,
    liveMinute: Int,
    homeColor: Color,
    awayColor: Color
) {
    val progress = when (status) {
        MatchStatus.FINISHED -> 1f
        MatchStatus.HALFTIME -> 0.5f
        MatchStatus.LIVE -> (liveMinute / 90f).coerceIn(0.05f, 1f)
        MatchStatus.UPCOMING -> 0f
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("0'", fontFamily = DisplayLatinFontFamily, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                Text("HT 45'", fontFamily = DisplayLatinFontFamily, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                Text("90'", fontFamily = DisplayLatinFontFamily, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
            }
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                val trackWidth = maxWidth
                // Base track
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
                // Half-time tick
                Box(
                    modifier = Modifier
                        .offset(x = (trackWidth * 0.5f) - 1.dp)
                        .width(2.dp)
                        .height(12.dp)
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                )
                // Live / finished progress bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(homeColor.copy(alpha = 0.85f), MaterialTheme.colorScheme.primary)
                            )
                        )
                )
                // Exact minute-mapped markers
                events.filter { it.type == "goal" || it.type == "red" || it.type == "yellow" }.take(14).forEach { ev ->
                    val frac = (ev.minute / 90f).coerceIn(0.02f, 0.98f)
                    val markerSize = if (ev.type == "goal") 14.dp else 10.dp
                    val color = when (ev.type) {
                        "goal" -> if (ev.isHome) homeColor else awayColor
                        "red" -> LiveCoral
                        else -> GoldStar
                    }
                    val yOffset = if (ev.isHome) (-3).dp else 3.dp
                    Box(
                        modifier = Modifier
                            .offset(x = (trackWidth * frac) - (markerSize / 2), y = yOffset)
                            .size(markerSize)
                            .clip(if (ev.type == "goal") CircleShape else RoundedCornerShape(2.dp))
                            .background(color)
                            .border(1.5.dp, MaterialTheme.colorScheme.surface, if (ev.type == "goal") CircleShape else RoundedCornerShape(2.dp))
                    )
                }
            }
            if (events.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TimelineLegendDot(homeColor, "Goal (H)", true)
                    TimelineLegendDot(awayColor, "Goal (A)", true)
                    TimelineLegendDot(GoldStar, "YC", false)
                    TimelineLegendDot(LiveCoral, "RC", false)
                }
            }
        }
    }
}

@Composable
private fun TimelineLegendDot(color: Color, label: String, isCircle: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(if (isCircle) 8.dp else 7.dp)
                .clip(if (isCircle) CircleShape else RoundedCornerShape(2.dp))
                .background(color)
        )
        Text(
            text = label,
            fontSize = 9.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun H2HRowItem(item: H2HMatch) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(item.competition, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            Text(item.dateLabel, fontFamily = DisplayLatinFontFamily, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(item.homeName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Text(
                    text = item.scoreText,
                    fontFamily = DisplayLatinFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
            Text(item.awayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), textAlign = TextAlign.End, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * Broadcast-style Head-to-Head wins/draws/wins proportional bar parsed directly from real H2H matches.
 */
@Composable
fun H2HSummaryBar(
    h2h: List<H2HMatch>,
    homeTeam: Team,
    awayTeam: Team,
    lang: AppLanguage
) {
    val summary = remember(h2h, homeTeam.id, awayTeam.id) {
        var homeWins = 0
        var draws = 0
        var awayWins = 0
        var homeGoals = 0
        var awayGoals = 0
        val homeKeys = listOf(homeTeam.nameEn, homeTeam.shortNameEn, homeTeam.nameAr).map { it.lowercase().trim() }.filter { it.length >= 3 }
        val scoreRegex = Regex("(\\d+)\\s*[-:]\\s*(\\d+)")
        h2h.forEach { m ->
            val matchRes = scoreRegex.find(m.scoreText) ?: return@forEach
            val s1 = matchRes.groupValues[1].toIntOrNull() ?: return@forEach
            val s2 = matchRes.groupValues[2].toIntOrNull() ?: return@forEach
            val hLower = m.homeName.lowercase()
            val homeIsFirst = homeKeys.any { k -> hLower.contains(k) || k.contains(hLower.take(4)) }
            val gHome = if (homeIsFirst) s1 else s2
            val gAway = if (homeIsFirst) s2 else s1
            homeGoals += gHome
            awayGoals += gAway
            when {
                gHome > gAway -> homeWins++
                gAway > gHome -> awayWins++
                else -> draws++
            }
        }
        intArrayOf(homeWins, draws, awayWins, homeGoals, awayGoals)
    }
    val hWins = summary[0]
    val draws = summary[1]
    val aWins = summary[2]
    val totalGames = (hWins + draws + aWins).coerceAtLeast(1)
    if (hWins + draws + aWins == 0) return

    val hColor = MaterialTheme.colorScheme.primary
    val dColor = MaterialTheme.colorScheme.outline
    val aColor = MaterialTheme.colorScheme.secondary

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .testTag("h2h_summary_bar"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    text = hWins.toString(),
                    fontFamily = DisplayLatinFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    color = hColor
                )
                Text(
                    text = if (lang == AppLanguage.AR) "فوز ${homeTeam.displayShortName(lang)}" else "${homeTeam.displayShortName(lang)} Wins",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = draws.toString(),
                    fontFamily = DisplayLatinFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (lang == AppLanguage.AR) "تعادل" else "Draws",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = aWins.toString(),
                    fontFamily = DisplayLatinFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    color = aColor
                )
                Text(
                    text = if (lang == AppLanguage.AR) "فوز ${awayTeam.displayShortName(lang)}" else "${awayTeam.displayShortName(lang)} Wins",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainer),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (hWins > 0) Box(Modifier.weight(hWins.toFloat() / totalGames).height(8.dp).background(hColor))
            if (draws > 0) Box(Modifier.weight(draws.toFloat() / totalGames).height(8.dp).background(dColor.copy(alpha = 0.5f)))
            if (aWins > 0) Box(Modifier.weight(aWins.toFloat() / totalGames).height(8.dp).background(aColor))
        }
        Text(
            text = if (lang == AppLanguage.AR) {
                "إجمالي الأهداف في آخر ${hWins + draws + aWins} مواجهات: ${summary[3]} - ${summary[4]}"
            } else {
                "Total goals in last ${hWins + draws + aWins} meetings: ${summary[3]} - ${summary[4]}"
            },
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

/**
 * Compact key event numbers strip right above the full events timeline.
 */
@Composable
fun MatchEventsSummaryStrip(
    events: List<MatchEvent>,
    lang: AppLanguage
) {
    val goals = events.count { it.type == "goal" || it.type == "own_goal" }
    val assists = events.count { (it.type == "goal") && !it.assistName.isNullOrBlank() }
    val yellows = events.count { it.type == "yellow" }
    val reds = events.count { it.type == "red" || it.type == "second_yellow" }
    val subs = events.count { it.type == "sub" }
    val vars = events.count { it.type == "var" }

    val chips = buildList {
        add(Triple(goals, if (lang == AppLanguage.AR) "أهداف" else "Goals", WinGreen))
        if (assists > 0) add(Triple(assists, if (lang == AppLanguage.AR) "صناعة" else "Assists", MaterialTheme.colorScheme.primary))
        if (yellows > 0) add(Triple(yellows, if (lang == AppLanguage.AR) "صفراء" else "Yellow", GoldStar))
        if (reds > 0) add(Triple(reds, if (lang == AppLanguage.AR) "حمراء" else "Red", LiveCoral))
        if (subs > 0) add(Triple(subs, if (lang == AppLanguage.AR) "تبديلات" else "Subs", MaterialTheme.colorScheme.secondary))
        if (vars > 0) add(Triple(vars, "VAR", Color(0xFF6366F1)))
    }
    if (chips.isEmpty()) return

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("events_summary_strip"),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        chips.forEach { (count, label, accent) ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accent.copy(alpha = 0.11f),
                modifier = Modifier.border(0.8.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(10.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = count.toString(),
                        fontFamily = DisplayLatinFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp,
                        color = accent
                    )
                    Text(
                        text = label,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

@Composable
fun SubPlayerRow(
    sub: SubPlayerItem,
    teamHint: String? = null,
    isSelected: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val posColor = positionBadgeColor(sub.position)
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessHigh),
        label = "sub_scale_${sub.number}"
    )
    val bg by animateColorAsState(
        targetValue = when {
            isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
            pressed -> MaterialTheme.colorScheme.surfaceContainerHigh
            else -> Color.Transparent
        },
        animationSpec = tween(180),
        label = "sub_bg_${sub.number}"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .let { mod ->
                if (onClick != null) {
                    mod.clickable(interactionSource = interaction, indication = null) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                } else mod
            }
            .padding(vertical = 8.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (sub.number > 0) sub.number.toString() else "–",
                fontFamily = DisplayLatinFontFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
            )
        }
        PlayerAvatar(
            headshotUrl = sub.headshotUrl,
            contentDescription = sub.name,
            playerName = sub.fullNameEn ?: sub.name,
            teamHint = teamHint,
            size = 42.dp,
            modifier = Modifier.border(
                width = if (isSelected) 2.2.dp else 1.5.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else posColor.copy(alpha = 0.65f),
                shape = CircleShape
            )
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = sub.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (sub.position.isNotBlank()) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(posColor.copy(alpha = 0.14f))
                    .border(0.8.dp, posColor.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = sub.position.uppercase().take(3),
                    fontFamily = DisplayLatinFontFamily,
                    fontSize = 10.sp,
                    color = posColor,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        if (onClick != null) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * Unified Pre-Match Summary Card combining stadium, referee, kickoff, broadcast channels,
 * last-5 form comparison, and optional H2H summary bar inside one clean container.
 */
@Composable
fun PreMatchSummaryCard(
    competitionName: String,
    roundLabel: String,
    stadiumText: String,
    refereeText: String,
    kickoffTimeText: String,
    dateLabel: String,
    channels: List<Pair<String, String>>,
    homeTeam: Team,
    awayTeam: Team,
    homeForm: List<FormResult>,
    awayForm: List<FormResult>,
    h2h: List<H2HMatch>,
    lang: AppLanguage,
    onLeagueClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .testTag("prematch_summary_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (lang == AppLanguage.AR) "ملخص ما قبل المباراة" else "Pre-Match Summary",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onLeagueClick)
                ) {
                    Text(
                        text = competitionName,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Key facts grid
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.65f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PreMatchFactRow(Icons.Rounded.CalendarMonth, if (lang == AppLanguage.AR) "التاريخ" else "Date", "$dateLabel • $roundLabel")
                PreMatchFactRow(Icons.Rounded.Schedule, if (lang == AppLanguage.AR) "الوقت" else "Kickoff", kickoffTimeText)
                PreMatchFactRow(Icons.Rounded.Stadium, if (lang == AppLanguage.AR) "الملعب" else "Stadium", stadiumText)
                PreMatchFactRow(Icons.Rounded.Sports, if (lang == AppLanguage.AR) "الحكم" else "Referee", refereeText)
            }

            if (channels.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.LiveTv, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (lang == AppLanguage.AR) "القنوات والمعلّقون" else "Channels & Commentators",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                channels.forEach { (ch, comm) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(ch, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(comm, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            if (homeForm.isNotEmpty() || awayForm.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = if (lang == AppLanguage.AR) "مستوى آخر 5 مباريات" else "Last 5 Form",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(homeTeam.displayShortName(lang), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        FormResultRow(homeForm)
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(awayTeam.displayShortName(lang), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                        FormResultRow(awayForm)
                    }
                }
            }

            if (h2h.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                H2HSummaryBar(h2h = h2h, homeTeam = homeTeam, awayTeam = awayTeam, lang = lang)
            }
        }
    }
}

@Composable
private fun PreMatchFactRow(icon: ImageVector, label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(56.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}
