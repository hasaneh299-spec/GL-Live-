package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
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
import com.example.data.ScorerStat
import com.example.data.Team
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.TeamCrest
import com.example.ui.theme.DisplayLatinFontFamily
import com.example.ui.theme.GoldStar
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.WinGreen

@Composable
internal fun PreMatchReminderCard(
    lang: AppLanguage,
    isAlerted: Boolean,
    kickoffTimeText: String,
    onAddToCalendar: () -> Unit,
    onToggleAlert: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (lang == AppLanguage.AR) "لا تفوّت صافرة البداية" else "Don't miss kickoff",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (lang == AppLanguage.AR) "أضف المباراة للتقويم لتصلك منبهة دقيقة قبل $kickoffTimeText"
                        else "Add to your calendar for an exact alert before $kickoffTimeText",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onAddToCalendar)
                        .testTag("prematch_calendar_btn")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.EventAvailable, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (lang == AppLanguage.AR) "تذكير بالتقويم" else "Add to Calendar",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isAlerted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(
                            1.dp,
                            if (isAlerted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable(onClick = onToggleAlert)
                        .testTag("prematch_alert_btn")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isAlerted) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                            contentDescription = null,
                            tint = if (isAlerted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isAlerted) {
                                if (lang == AppLanguage.AR) "التنبيه مفعّل" else "Alert Active"
                            } else {
                                if (lang == AppLanguage.AR) "تفعيل التنبيه" else "Notify Me"
                            },
                            color = if (isAlerted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun MatchEventsTimelineCard(
    events: List<MatchEvent>,
    lang: AppLanguage
) {
    val sortedAll = remember(events) {
        events.sortedWith(compareBy({ it.minute }, { it.clockLabel.orEmpty() }))
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .testTag("match_events_timeline_card")
    ) {
        Column(
            modifier = Modifier
                .animateContentSize(animationSpec = tween(260, easing = FastOutSlowInEasing))
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            if (sortedAll.isEmpty()) {
                Text(
                    text = if (lang == AppLanguage.AR) "لا توجد أحداث مسجّلة حتى الآن." else "No events recorded yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 12.dp)
                )
            } else {
                var insertedHt = false
                sortedAll.forEachIndexed { idx, ev ->
                    // Show clean HT divider between first and second half
                    if (!insertedHt && ev.minute > 45 && idx > 0 && sortedAll[idx - 1].minute <= 45) {
                        insertedHt = true
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(Modifier.weight(1f).height(0.8.dp).background(MaterialTheme.colorScheme.outlineVariant))
                            Text(
                                text = if (lang == AppLanguage.AR) "نهاية الشوط الأول (HT)" else "HT • 45'",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                            Box(Modifier.weight(1f).height(0.8.dp).background(MaterialTheme.colorScheme.outlineVariant))
                        }
                    }

                    val badgeColor = when (ev.type) {
                        "goal" -> WinGreen
                        "own_goal", "red", "second_yellow" -> LiveCoral
                        "missed_pen" -> Color(0xFFEA580C)
                        "sub" -> MaterialTheme.colorScheme.secondary
                        "var" -> Color(0xFF6366F1)
                        else -> GoldStar
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Home side
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (ev.isHome) {
                                EventDetailsColumn(
                                    ev = ev,
                                    lang = lang,
                                    alignEnd = true,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(Modifier.width(6.dp))
                                EventTypeBadgeIcon(ev = ev, badgeColor = badgeColor)
                            }
                        }

                        // Exact minute clock pill
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .clip(CircleShape)
                                .background(badgeColor.copy(alpha = 0.14f))
                                .border(1.dp, badgeColor.copy(alpha = 0.40f), CircleShape)
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = ev.displayClock(),
                                fontFamily = DisplayLatinFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = badgeColor
                            )
                        }

                        // Away side
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.Start,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!ev.isHome) {
                                EventTypeBadgeIcon(ev = ev, badgeColor = badgeColor)
                                Spacer(Modifier.width(6.dp))
                                EventDetailsColumn(
                                    ev = ev,
                                    lang = lang,
                                    alignEnd = false,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                        }
                    }

                    if (idx < sortedAll.lastIndex) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .width(1.dp)
                                .height(6.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EventTypeBadgeIcon(ev: MatchEvent, badgeColor: Color) {
    when (ev.type) {
        "goal", "own_goal", "missed_pen" -> Icon(
            imageVector = Icons.Rounded.SportsSoccer,
            contentDescription = ev.type,
            tint = badgeColor,
            modifier = Modifier.size(16.dp)
        )
        "sub" -> Icon(
            imageVector = Icons.Rounded.SwapHoriz,
            contentDescription = "sub",
            tint = badgeColor,
            modifier = Modifier.size(16.dp)
        )
        "var" -> Icon(
            imageVector = Icons.Rounded.Videocam,
            contentDescription = "VAR",
            tint = badgeColor,
            modifier = Modifier.size(16.dp)
        )
        "second_yellow" -> Box(modifier = Modifier.size(width = 14.dp, height = 14.dp)) {
            Box(
                Modifier
                    .size(width = 8.dp, height = 12.dp)
                    .align(Alignment.TopStart)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(GoldStar)
            )
            Box(
                Modifier
                    .size(width = 8.dp, height = 12.dp)
                    .align(Alignment.BottomEnd)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(LiveCoral)
                    .border(0.6.dp, Color.White, RoundedCornerShape(1.5.dp))
            )
        }
        else -> Box(
            Modifier
                .size(width = 9.dp, height = 13.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(badgeColor)
        )
    }
}

@Composable
private fun EventDetailsColumn(
    ev: MatchEvent,
    lang: AppLanguage,
    alignEnd: Boolean,
    modifier: Modifier = Modifier
) {
    val alignment = if (alignEnd) Alignment.End else Alignment.Start
    val textAlign = if (alignEnd) TextAlign.End else TextAlign.Start
    val tagLabel = when (ev.detailText) {
        "PEN" -> if (lang == AppLanguage.AR) "ركلة جزاء" else "Pen"
        "OG" -> if (lang == AppLanguage.AR) "هدف عكسي" else "OG"
        "MISS" -> if (lang == AppLanguage.AR) "ضربة ضائعة" else "Missed"
        "2Y" -> if (lang == AppLanguage.AR) "إنذار ثانٍ وطرد" else "2nd Yellow"
        "VAR" -> if (lang == AppLanguage.AR) "قرار VAR" else "VAR"
        else -> null
    }
    val isScoring = ev.type == "goal" || ev.type == "own_goal"

    Column(
        modifier = if (isScoring) {
            modifier
                .clip(RoundedCornerShape(10.dp))
                .background((if (ev.type == "own_goal") LiveCoral else WinGreen).copy(alpha = 0.08f))
                .padding(horizontal = 7.dp, vertical = 4.dp)
        } else {
            modifier
        },
        horizontalAlignment = alignment,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (ev.type == "sub") {
                Icon(Icons.Rounded.ArrowUpward, contentDescription = null, tint = WinGreen, modifier = Modifier.size(11.dp))
            }
            Text(
                text = ev.displayPlayer(lang),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (isScoring) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (ev.type == "sub") WinGreen else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = textAlign,
                modifier = Modifier.weight(1f, fill = false)
            )
        }

        // Secondary paired line: Assist maker (with cleat/boot icon — NO ball!) OR Subbed-out player OR Event tag (Pen/OG/VAR)
        val assist = ev.assistName?.takeIf { it.isNotBlank() }
        if (assist != null || tagLabel != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (ev.type == "sub" && assist != null) {
                    Icon(Icons.Rounded.ArrowDownward, contentDescription = null, tint = LiveCoral, modifier = Modifier.size(10.dp))
                    Text(
                        text = assist,
                        fontSize = 9.5.sp,
                        color = LiveCoral.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = textAlign
                    )
                } else if (assist != null && isScoring) {
                    val assistColor = MaterialTheme.colorScheme.primary
                    if (!alignEnd) {
                        AssistBootIcon(color = assistColor, modifier = Modifier.size(11.5.dp))
                    }
                    Text(
                        text = assist,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = assistColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = textAlign,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (alignEnd) {
                        AssistBootIcon(color = assistColor, modifier = Modifier.size(11.5.dp))
                    }
                } else if (tagLabel != null) {
                    Text(
                        text = tagLabel,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = when (ev.detailText) {
                            "OG", "2Y" -> LiveCoral
                            "MISS" -> Color(0xFFEA580C)
                            "VAR" -> Color(0xFF6366F1)
                            else -> MaterialTheme.colorScheme.primary
                        },
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Custom football cleat/boot icon symbolizing a goal assist (NOT a football).
 * Clean side-profile silhouette with collar, sole, studs, and diagonal lace detail.
 */
@Composable
internal fun AssistBootIcon(
    color: Color,
    modifier: Modifier = Modifier.size(12.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Boot upper silhouette (side profile facing right)
        val bootPath = Path().apply {
            moveTo(w * 0.14f, h * 0.24f)
            lineTo(w * 0.36f, h * 0.24f)
            lineTo(w * 0.44f, h * 0.46f)
            quadraticTo(w * 0.62f, h * 0.50f, w * 0.86f, h * 0.60f)
            quadraticTo(w * 0.96f, h * 0.65f, w * 0.92f, h * 0.74f)
            lineTo(w * 0.12f, h * 0.74f)
            quadraticTo(w * 0.06f, h * 0.72f, w * 0.08f, h * 0.58f)
            lineTo(w * 0.10f, h * 0.28f)
            close()
        }
        drawPath(path = bootPath, color = color)

        // Subtle pass-accent diagonal line / lace mark
        drawLine(
            color = Color.White.copy(alpha = 0.85f),
            start = Offset(w * 0.45f, h * 0.50f),
            end = Offset(w * 0.62f, h * 0.58f),
            strokeWidth = (w * 0.075f).coerceAtLeast(1f),
            cap = StrokeCap.Round
        )

        // Cleat studs along the sole
        val studTop = h * 0.74f
        val studBot = h * 0.90f
        val studW = (w * 0.095f).coerceAtLeast(1.1f)
        drawLine(color = color, start = Offset(w * 0.18f, studTop), end = Offset(w * 0.18f, studBot), strokeWidth = studW, cap = StrokeCap.Round)
        drawLine(color = color, start = Offset(w * 0.34f, studTop), end = Offset(w * 0.34f, studBot), strokeWidth = studW, cap = StrokeCap.Round)
        drawLine(color = color, start = Offset(w * 0.72f, studTop), end = Offset(w * 0.72f, studBot), strokeWidth = studW, cap = StrokeCap.Round)
        drawLine(color = color, start = Offset(w * 0.86f, studTop), end = Offset(w * 0.86f, studBot), strokeWidth = studW, cap = StrokeCap.Round)
    }
}

@Composable
internal fun HeaderKeyEventItem(
    ev: MatchEvent,
    lang: AppLanguage,
    alignEnd: Boolean
) {
    val isRedCard = ev.type == "red" || ev.type == "second_yellow"
    val isOwnGoal = ev.type == "own_goal"
    val eventColor = if (isRedCard || isOwnGoal) LiveCoral else MaterialTheme.colorScheme.onSurfaceVariant
    val clock = ev.displayClock()
    val suffixTag = when (ev.detailText) {
        "PEN" -> if (lang == AppLanguage.AR) "(ج)" else "(P)"
        "OG" -> if (lang == AppLanguage.AR) "(ع)" else "(OG)"
        else -> ""
    }
    val textAlign = if (alignEnd) TextAlign.End else TextAlign.Start
    val assist = ev.assistName?.takeIf { it.isNotBlank() && !isRedCard && !isOwnGoal }

    Column(
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (!alignEnd) {
                HeaderEventMiniIcon(ev = ev)
            }
            val label = if (alignEnd) {
                "${ev.displayPlayer(lang)}${if (suffixTag.isNotEmpty()) " $suffixTag" else ""} $clock"
            } else {
                "$clock ${ev.displayPlayer(lang)}${if (suffixTag.isNotEmpty()) " $suffixTag" else ""}"
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.5.sp,
                fontWeight = if (!isRedCard) FontWeight.SemiBold else FontWeight.Medium,
                color = eventColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = textAlign,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (alignEnd) {
                HeaderEventMiniIcon(ev = ev)
            }
        }
        if (assist != null) {
            val assistColor = MaterialTheme.colorScheme.primary
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (!alignEnd) {
                    AssistBootIcon(color = assistColor, modifier = Modifier.size(10.dp))
                }
                Text(
                    text = assist,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium,
                    color = assistColor.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = textAlign,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (alignEnd) {
                    AssistBootIcon(color = assistColor, modifier = Modifier.size(10.dp))
                }
            }
        }
    }
}

@Composable
internal fun HeaderEventMiniIcon(ev: MatchEvent) {
    when (ev.type) {
        "red" -> Box(
            Modifier
                .size(width = 7.dp, height = 10.dp)
                .clip(RoundedCornerShape(1.5.dp))
                .background(LiveCoral)
        )
        "second_yellow" -> Box(Modifier.size(width = 10.dp, height = 11.dp)) {
            Box(
                Modifier
                    .size(width = 6.dp, height = 9.dp)
                    .align(Alignment.TopStart)
                    .clip(RoundedCornerShape(1.dp))
                    .background(GoldStar)
            )
            Box(
                Modifier
                    .size(width = 6.dp, height = 9.dp)
                    .align(Alignment.BottomEnd)
                    .clip(RoundedCornerShape(1.dp))
                    .background(LiveCoral)
                    .border(0.5.dp, Color.White, RoundedCornerShape(1.dp))
            )
        }
        else -> Icon(
            imageVector = Icons.Rounded.SportsSoccer,
            contentDescription = ev.type,
            tint = if (ev.type == "own_goal") LiveCoral else WinGreen,
            modifier = Modifier.size(11.dp)
        )
    }
}

@Composable
internal fun InfoDetailCard(
    label: String,
    value: String,
    clickable: Boolean = false,
    onClick: () -> Unit = {}
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .let { if (clickable) it.clickable(onClick = onClick) else it }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(116.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Start
            )
            if (clickable) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
internal fun QuickMatchStatsStrip(
    stats: List<MatchStatItem>,
    homeColor: Color,
    awayColor: Color,
    lang: AppLanguage,
    onViewAll: () -> Unit
) {
    val findByEn: (String) -> MatchStatItem? = { key ->
        stats.firstOrNull { it.labelEn.equals(key, ignoreCase = true) }
    }
    val possession = findByEn("Possession")
    val onTarget = findByEn("Shots on Target")
    val totalShots = findByEn("Total Shots")
    val corners = findByEn("Corners")
    if (possession == null && onTarget == null && totalShots == null && corners == null) return

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onViewAll)
            .testTag("quick_stats_strip_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (lang == AppLanguage.AR) "ملخص الإحصائيات السريع" else "Quick Stats",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (lang == AppLanguage.AR) "كل الإحصائيات" else "All Stats",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = if (lang == AppLanguage.AR) "عرض كل الإحصائيات" else "View all stats",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (possession != null) {
                val sum = (possession.homeValue + possession.awayValue).coerceAtLeast(1f)
                val homeFrac = (possession.homeValue / sum).coerceIn(0.10f, 0.90f)
                val awayFrac = 1f - homeFrac
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = possession.homeDisplay,
                            fontFamily = DisplayLatinFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = homeColor
                        )
                        Text(
                            text = if (lang == AppLanguage.AR) "الاستحواذ" else "Possession",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = possession.awayDisplay,
                            fontFamily = DisplayLatinFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = awayColor
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(homeFrac)
                                .height(8.dp)
                                .clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp))
                                .background(homeColor)
                        )
                        Box(
                            modifier = Modifier
                                .weight(awayFrac)
                                .height(8.dp)
                                .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                                .background(awayColor)
                        )
                    }
                }
            }

            val miniItems = listOfNotNull(
                onTarget?.let { Triple(if (lang == AppLanguage.AR) "على المرمى" else "On Target", it.homeDisplay, it.awayDisplay) },
                totalShots?.let { Triple(if (lang == AppLanguage.AR) "التسديدات" else "Shots", it.homeDisplay, it.awayDisplay) },
                corners?.let { Triple(if (lang == AppLanguage.AR) "الركنيات" else "Corners", it.homeDisplay, it.awayDisplay) }
            )
            if (miniItems.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    miniItems.forEach { (label, hv, av) ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = hv,
                                        fontFamily = DisplayLatinFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        color = homeColor
                                    )
                                    Text(
                                        text = "-",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = av,
                                        fontFamily = DisplayLatinFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        color = awayColor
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

@Composable
internal fun MatchStatComparisonRow(
    stat: MatchStatItem,
    language: AppLanguage,
    homeColor: Color,
    awayColor: Color
) {
    val total = (stat.homeValue + stat.awayValue).coerceAtLeast(1f)
    val isEven = stat.homeValue == stat.awayValue
    val homeLeading = stat.homeValue > stat.awayValue
    val awayLeading = stat.awayValue > stat.homeValue
    val targetHomeFrac = if (stat.homeValue + stat.awayValue == 0f) 0.5f else (stat.homeValue / total).coerceIn(0.06f, 0.94f)
    val animatedHomeFrac by animateFloatAsState(
        targetValue = targetHomeFrac,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "stat_home_frac_${stat.labelEn}"
    )
    val animatedAwayFrac = (1f - animatedHomeFrac).coerceIn(0.06f, 0.94f)

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stat.homeDisplay,
                fontFamily = DisplayLatinFontFamily,
                fontWeight = if (homeLeading) FontWeight.Black else FontWeight.SemiBold,
                fontSize = 13.5.sp,
                color = if (homeLeading) homeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = if (homeLeading) {
                    Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(homeColor.copy(alpha = 0.14f))
                        .padding(horizontal = 7.dp, vertical = 1.dp)
                } else Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
            )
            Text(
                text = stat.displayLabel(language),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = stat.awayDisplay,
                fontFamily = DisplayLatinFontFamily,
                fontWeight = if (awayLeading) FontWeight.Black else FontWeight.SemiBold,
                fontSize = 13.5.sp,
                color = if (awayLeading) awayColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = if (awayLeading) {
                    Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(awayColor.copy(alpha = 0.14f))
                        .padding(horizontal = 7.dp, vertical = 1.dp)
                } else Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(animatedHomeFrac)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(if (homeLeading || isEven) homeColor else homeColor.copy(alpha = 0.40f))
            )
            Box(
                modifier = Modifier
                    .weight(animatedAwayFrac)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(if (awayLeading || isEven) awayColor else awayColor.copy(alpha = 0.40f))
            )
        }
    }
}

@Composable
internal fun MatchScorerRowCard(
    sc: ScorerStat,
    team: Team,
    lang: AppLanguage,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = sc.espnAthleteId != null || sc.playerId != null, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(sc.rank.toString(), fontFamily = DisplayLatinFontFamily, fontWeight = FontWeight.Bold, modifier = Modifier.width(24.dp))
            PlayerAvatar(
                headshotUrl = sc.headshotUrl,
                contentDescription = sc.displayName(lang),
                playerName = sc.nameEn,
                teamHint = team.nameEn,
                size = 42.dp
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(sc.displayName(lang), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    TeamCrest(team = team, size = 16.dp)
                    Text(team.displayShortName(lang), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(sc.value.toString(), fontFamily = DisplayLatinFontFamily, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
internal fun MatchAbsencesCard(
    homeTeam: Team,
    awayTeam: Team,
    homeAbsences: List<com.example.data.InjuredPlayerItem>,
    awayAbsences: List<com.example.data.InjuredPlayerItem>,
    lang: AppLanguage
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .testTag("match_absences_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(LiveCoral.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("+", color = LiveCoral, fontWeight = FontWeight.Black, fontSize = 14.sp)
                }
                Text(
                    text = if (lang == AppLanguage.AR) "الغيابات والإصابات" else "Injuries & Suspensions",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            if (homeAbsences.isEmpty() && awayAbsences.isEmpty()) {
                Text(
                    text = if (lang == AppLanguage.AR) "لا توجد إصابات أو إيقافات معلنة لهذه المباراة حالياً." else "No confirmed injuries or suspensions reported yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                listOf(homeTeam to homeAbsences, awayTeam to awayAbsences).forEach { (teamObj, list) ->
                    if (list.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                TeamCrest(team = teamObj, size = 18.dp)
                                Text(
                                    text = teamObj.displayShortName(lang),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            list.forEach { absItem ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainer)
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = absItem.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = absItem.reason,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (absItem.isSuspended) LiveCoral else GoldStar,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background((if (absItem.isSuspended) LiveCoral else GoldStar).copy(alpha = 0.14f))
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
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

