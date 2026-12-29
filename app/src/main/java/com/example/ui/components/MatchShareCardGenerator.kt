package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.provider.CalendarContract
import android.widget.Toast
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
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Stadium
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.data.AppLanguage
import com.example.data.League
import com.example.data.Match
import com.example.data.MatchEvent
import com.example.data.MatchStatus
import com.example.data.PitchPlayerNode
import com.example.data.Team
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import android.graphics.Color as AColor

/**
 * Safely opens the device Calendar app pre-filled with match details & 15-min reminder.
 * Requires zero Android permissions (Play-policy compliant).
 */
fun safeAddMatchToCalendar(
    context: Context,
    match: Match,
    league: League,
    home: Team,
    away: Team,
    stadiumText: String,
    appName: String,
    lang: AppLanguage
) {
    val startCal = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, match.dayOffset)
        set(Calendar.HOUR_OF_DAY, match.hour24)
        set(Calendar.MINUTE, match.minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val startMillis = startCal.timeInMillis
    val endMillis = startMillis + 2L * 60L * 60L * 1000L
    val calIntent = Intent(Intent.ACTION_INSERT).apply {
        data = CalendarContract.Events.CONTENT_URI
        putExtra(CalendarContract.Events.TITLE, "${home.displayShortName(lang)} vs ${away.displayShortName(lang)}")
        putExtra(CalendarContract.Events.EVENT_LOCATION, stadiumText)
        putExtra(CalendarContract.Events.DESCRIPTION, "${league.displayName(lang)} • ${match.displayRound(lang)} — $appName")
        putExtra(CalendarContract.Events.HAS_ALARM, 1)
        putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
        putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
    }
    try {
        context.startActivity(calIntent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(
            context,
            if (lang == AppLanguage.AR) "لم يتم العثور على تطبيق تقويم" else "No calendar app found",
            Toast.LENGTH_SHORT
        ).show()
    } catch (_: Exception) {
        Toast.makeText(
            context,
            if (lang == AppLanguage.AR) "تعذر فتح التقويم" else "Could not open calendar",
            Toast.LENGTH_SHORT
        ).show()
    }
}

enum class ShareCardStyle {
    RESULT,
    LINEUP
}

suspend fun shareMatchCardImage(
    context: Context,
    style: ShareCardStyle,
    match: Match,
    league: League,
    home: Team,
    away: Team,
    homeLineup: List<PitchPlayerNode>,
    awayLineup: List<PitchPlayerNode>,
    homeFormation: String,
    awayFormation: String,
    events: List<MatchEvent>,
    stadiumText: String,
    timeLabel: String,
    statusLabel: String,
    lang: AppLanguage,
    isStoryFormat: Boolean = false
): Boolean = withContext(Dispatchers.Default) {
    runCatching {
        val bitmap = when (style) {
            ShareCardStyle.RESULT -> renderMatchResultCard(
                match, league, home, away, events, stadiumText, timeLabel, statusLabel, lang, isStoryFormat
            )
            ShareCardStyle.LINEUP -> renderLineupPitchCard(
                match, league, home, away, homeLineup, awayLineup, homeFormation, awayFormation, lang, isStoryFormat
            )
        }
        val dir = File(context.cacheDir, "share_cards").apply { mkdirs() }
        // Clean old generated cards to keep cache tidy
        dir.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 60_000L }?.forEach { it.delete() }
        val formatSuffix = if (isStoryFormat) "_story" else ""
        val file = File(dir, "gl_live_${style.name.lowercase()}_${match.id}$formatSuffix.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        withContext(Dispatchers.Main) {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_TEXT,
                    "${home.displayShortName(lang)} vs ${away.displayShortName(lang)} • ${league.displayName(lang)} — GL Live"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(
                    sendIntent,
                    if (lang == AppLanguage.AR) "مشاركة البطاقة" else "Share Card"
                )
            )
        }
        true
    }.getOrDefault(false)
}

private fun renderMatchResultCard(
    match: Match,
    league: League,
    home: Team,
    away: Team,
    events: List<MatchEvent>,
    stadiumText: String,
    timeLabel: String,
    statusLabel: String,
    lang: AppLanguage,
    isStoryFormat: Boolean = false
): Bitmap {
    val w = 1080
    val h = if (isStoryFormat) 1920 else 1350
    val topInset = if (isStoryFormat) 210f else 0f
    val bottomInset = if (isStoryFormat) 210f else 0f
    val yOffset = if (isStoryFormat) 245f else 0f
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)

    // Broadcast dark-emerald background gradient
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            intArrayOf(0xFF06201D.toInt(), 0xFF0A2E2B.toInt(), 0xFF041413.toInt()),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

    // Subtle team ambient glows
    val glowY = 540f + yOffset
    val homeGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            180f, glowY, 560f,
            intArrayOf(withAlpha(home.primaryColor.toArgb(), 88), AColor.TRANSPARENT),
            null, Shader.TileMode.CLAMP
        )
    }
    c.drawCircle(180f, glowY, 560f, homeGlow)
    val awayGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            w - 180f, glowY, 560f,
            intArrayOf(withAlpha(away.primaryColor.toArgb(), 88), AColor.TRANSPARENT),
            null, Shader.TileMode.CLAMP
        )
    }
    c.drawCircle(w - 180f, glowY, 560f, awayGlow)

    // Outer glass border card (keeps safe Story/TikTok UI margins when 9:16)
    val cardRect = RectF(56f, 64f + topInset, w - 56f, h - 64f - bottomInset)
    val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x550C3833.toInt() }
    val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x6616A394.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    c.drawRoundRect(cardRect, 48f, 48f, cardFill)
    c.drawRoundRect(cardRect, 48f, 48f, cardStroke)

    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }

    // Brand badge top
    val brandRect = RectF(w / 2f - 130f, 118f + yOffset, w / 2f + 130f, 178f + yOffset)
    c.drawRoundRect(brandRect, 30f, 30f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0FA391.toInt() })
    textPaint.color = AColor.WHITE
    textPaint.textSize = 30f
    textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    c.drawText("GL LIVE", w / 2f, 159f + yOffset, textPaint)

    // League & round
    textPaint.color = 0xFFD1FAE5.toInt()
    textPaint.textSize = 36f
    textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    c.drawText(league.displayName(lang), w / 2f, 250f + yOffset, textPaint)

    textPaint.color = 0xFF94A3B8.toInt()
    textPaint.textSize = 26f
    textPaint.typeface = Typeface.DEFAULT
    c.drawText(match.displayRound(lang), w / 2f, 294f + yOffset, textPaint)

    // Team crests (monogram circles)
    drawShareCrest(c, 260f, 520f + yOffset, 98f, home)
    drawShareCrest(c, w - 260f, 520f + yOffset, 98f, away)

    // Team names
    textPaint.color = AColor.WHITE
    textPaint.textSize = 38f
    textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    c.drawText(home.displayShortName(lang).take(14), 260f, 678f + yOffset, textPaint)
    c.drawText(away.displayShortName(lang).take(14), w - 260f, 678f + yOffset, textPaint)

    // Score or Kickoff time
    val scoreText = when (match.status) {
        MatchStatus.UPCOMING -> timeLabel
        else -> "${match.homeScore ?: 0}  -  ${match.awayScore ?: 0}"
    }
    textPaint.color = AColor.WHITE
    textPaint.textSize = if (match.status == MatchStatus.UPCOMING) 68f else 98f
    textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    c.drawText(scoreText, w / 2f, 548f + yOffset, textPaint)

    // Status pill
    val pillColor = when (match.status) {
        MatchStatus.LIVE, MatchStatus.HALFTIME -> 0xFFE11D48.toInt()
        MatchStatus.FINISHED -> 0xFF0FA391.toInt()
        MatchStatus.UPCOMING -> 0xFF334155.toInt()
    }
    val statusRect = RectF(w / 2f - 135f, 594f + yOffset, w / 2f + 135f, 648f + yOffset)
    c.drawRoundRect(statusRect, 27f, 27f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pillColor })
    textPaint.color = AColor.WHITE
    textPaint.textSize = 26f
    textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    c.drawText(statusLabel, w / 2f, 630f + yOffset, textPaint)

    // Divider line
    val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x33FFFFFF
        strokeWidth = 2f
    }
    c.drawLine(120f, 760f + yOffset, w - 120f, 760f + yOffset, divPaint)

    // Key goal scorers / red cards
    val keyEvents = events.filter { it.type == "goal" || it.type == "red" }.sortedBy { it.minute }.take(6)
    if (keyEvents.isNotEmpty()) {
        textPaint.color = 0xFF5EEAD4.toInt()
        textPaint.textSize = 26f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        c.drawText(if (lang == AppLanguage.AR) "أبرز الأحداث" else "KEY MOMENTS", w / 2f, 822f + yOffset, textPaint)

        var y = 880f + yOffset
        keyEvents.forEach { ev ->
            val icon = if (ev.type == "red") "🟥" else "⚽"
            val side = if (ev.isHome) home.displayShortName(lang) else away.displayShortName(lang)
            textPaint.color = 0xFFF1F5F9.toInt()
            textPaint.textSize = 29f
            textPaint.typeface = Typeface.DEFAULT
            c.drawText("$icon ${ev.minute}'  ${ev.displayPlayer(lang)}  ($side)", w / 2f, y, textPaint)
            y += 50f
        }
    } else {
        textPaint.color = 0xFF94A3B8.toInt()
        textPaint.textSize = 30f
        textPaint.typeface = Typeface.DEFAULT
        c.drawText(
            if (lang == AppLanguage.AR) "${home.displayName(lang)} × ${away.displayName(lang)}"
            else "${home.displayName(lang)} vs ${away.displayName(lang)}",
            w / 2f,
            890f + yOffset,
            textPaint
        )
        textPaint.textSize = 26f
        c.drawText(match.dateLabel, w / 2f, 944f + yOffset, textPaint)
    }

    // Bottom footer (stadium + watermark)
    val footerAnchor = h - bottomInset
    c.drawLine(120f, footerAnchor - 190f, w - 120f, footerAnchor - 190f, divPaint)
    textPaint.color = 0xFFCBD5E1.toInt()
    textPaint.textSize = 26f
    c.drawText(stadiumText.take(36), w / 2f, footerAnchor - 138f, textPaint)
    textPaint.color = 0xFF5EEAD4.toInt()
    textPaint.textSize = 22f
    textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    c.drawText(
        if (lang == AppLanguage.AR) "تغطية مباشرة عبر تطبيق GL Live" else "Live coverage on GL Live",
        w / 2f,
        footerAnchor - 94f,
        textPaint
    )
    return bmp
}

private fun renderLineupPitchCard(
    match: Match,
    league: League,
    home: Team,
    away: Team,
    homeLineup: List<PitchPlayerNode>,
    awayLineup: List<PitchPlayerNode>,
    homeFormation: String,
    awayFormation: String,
    lang: AppLanguage,
    isStoryFormat: Boolean = false
): Bitmap {
    val w = 1080
    val h = if (isStoryFormat) 1920 else 1350
    val topSafe = if (isStoryFormat) 210f else 0f
    val bottomSafe = if (isStoryFormat) 220f else 0f
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)

    // Outer stadium night backdrop
    c.drawColor(0xFF061B18.toInt())
    val tPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }

    // Header bar
    tPaint.color = 0xFF5EEAD4.toInt()
    tPaint.textSize = 26f
    tPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    c.drawText("GL LIVE • ${league.displayName(lang)}", w / 2f, 64f + topSafe, tPaint)

    tPaint.color = AColor.WHITE
    tPaint.textSize = 36f
    c.drawText(
        "${home.displayShortName(lang)} ($homeFormation)  vs  ${away.displayShortName(lang)} ($awayFormation)",
        w / 2f,
        118f + topSafe,
        tPaint
    )

    // Pitch rect
    val pLeft = 72f
    val pTop = 158f + topSafe
    val pRight = w - 72f
    val pBottom = h - 104f - bottomSafe
    val pW = pRight - pLeft
    val pH = pBottom - pTop
    val pitchRect = RectF(pLeft, pTop, pRight, pBottom)

    val grassPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val stripes = 12
    val stripeH = pH / stripes
    for (i in 0 until stripes) {
        grassPaint.color = if (i % 2 == 0) 0xFF145E3E.toInt() else 0xFF196E48.toInt()
        val top = pTop + i * stripeH
        c.drawRect(pLeft, top, pRight, top + stripeH + 1f, grassPaint)
    }

    // Crisp pitch lines
    val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xB3FFFFFF.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }
    c.drawRoundRect(pitchRect, 20f, 20f, linePaint)
    c.drawLine(pLeft, pTop + pH / 2f, pRight, pTop + pH / 2f, linePaint)
    c.drawCircle(pLeft + pW / 2f, pTop + pH / 2f, 96f, linePaint)
    // Penalty boxes
    c.drawRect(pLeft + pW * 0.22f, pTop, pRight - pW * 0.22f, pTop + pH * 0.14f, linePaint)
    c.drawRect(pLeft + pW * 0.22f, pBottom - pH * 0.14f, pRight - pW * 0.22f, pBottom, linePaint)

    // Draw Home players on TOP half, Away players on BOTTOM half
    val homeColor = if (home.primaryColor == Color.White) home.accentColor.toArgb() else home.primaryColor.toArgb()
    val awayColor = if (away.primaryColor == Color.White) away.accentColor.toArgb() else away.primaryColor.toArgb()

    homeLineup.forEach { p ->
        val px = pLeft + p.xFraction.coerceIn(0.08f, 0.92f) * pW
        // Home GK at top, attackers near center
        val py = pTop + (1f - p.yFraction.coerceIn(0.08f, 0.95f)) * (pH * 0.45f) + 34f
        drawPitchNode(c, px, py, p, homeColor, lang)
    }
    awayLineup.forEach { p ->
        val px = pLeft + (1f - p.xFraction.coerceIn(0.08f, 0.92f)) * pW
        // Away GK at bottom, attackers near center
        val py = pTop + pH * 0.50f + p.yFraction.coerceIn(0.08f, 0.95f) * (pH * 0.45f) + 10f
        drawPitchNode(c, px, py, p, awayColor, lang)
    }

    // Bottom footer
    tPaint.color = 0xFF94A3B8.toInt()
    tPaint.textSize = 24f
    tPaint.typeface = Typeface.DEFAULT
    c.drawText(
        if (lang == AppLanguage.AR) "تشكيلة المباراة • تطبيق GL Live" else "Match Lineups • GL Live App",
        w / 2f,
        h - 46f - bottomSafe,
        tPaint
    )
    return bmp
}

private fun drawPitchNode(
    c: Canvas,
    cx: Float,
    cy: Float,
    node: PitchPlayerNode,
    jerseyColor: Int,
    lang: AppLanguage
) {
    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = jerseyColor }
    val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AColor.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 3.5f
    }
    c.drawCircle(cx, cy, 24f, fill)
    c.drawCircle(cx, cy, 24f, ring)

    val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isLightColor(jerseyColor)) 0xFF0F172A.toInt() else AColor.WHITE
        textSize = 21f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    c.drawText(node.number.toString(), cx, cy + 7.5f, numPaint)

    val shortName = node.displayName(lang).trim().substringAfterLast(" ").take(11)
    val pillW = (shortName.length * 11.5f + 22f).coerceIn(84f, 150f)
    val pillRect = RectF(cx - pillW / 2f, cy + 28f, cx + pillW / 2f, cy + 54f)
    c.drawRoundRect(pillRect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCC061E1A.toInt() })
    val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AColor.WHITE
        textSize = 18f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    c.drawText(shortName, cx, cy + 47f, namePaint)
}

private fun drawShareCrest(c: Canvas, cx: Float, cy: Float, radius: Float, team: Team) {
    val bg = if (team.primaryColor == Color.White) team.accentColor.toArgb() else team.primaryColor.toArgb()
    c.drawCircle(cx, cy, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bg })
    c.drawCircle(cx, cy, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xCCFFFFFF.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 5f
    })
    val textP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isLightColor(bg)) 0xFF0F172A.toInt() else AColor.WHITE
        textSize = radius * 0.62f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    c.drawText(team.monogram.take(3), cx, cy + radius * 0.22f, textP)
}

private fun withAlpha(color: Int, alpha: Int): Int {
    return AColor.argb(alpha.coerceIn(0, 255), AColor.red(color), AColor.green(color), AColor.blue(color))
}

private fun isLightColor(color: Int): Boolean {
    val lum = 0.299 * AColor.red(color) + 0.587 * AColor.green(color) + 0.114 * AColor.blue(color)
    return lum > 175
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchShareBottomSheet(
    hasLineup: Boolean,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onShareResultCard: suspend (Boolean) -> Boolean,
    onShareLineupCard: suspend (Boolean) -> Boolean,
    onSharePlainText: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var busyStyle by remember { mutableStateOf<String?>(null) }
    var isStoryFormat by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (lang == AppLanguage.AR) "مشاركة المباراة" else "Share Match",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = if (lang == AppLanguage.AR) "اختر مقاس وتصميم البطاقة الجاهزة للمشاركة عبر واتساب وتيك توك وإنستغرام"
                else "Choose card size and style ready for WhatsApp, TikTok & Instagram",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Format toggle: 4:5 Feed vs 9:16 Story / TikTok
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    false to (if (lang == AppLanguage.AR) "منشور 4:5" else "Feed 4:5"),
                    true to (if (lang == AppLanguage.AR) "ستوري وتيك توك 9:16" else "Story / TikTok 9:16")
                ).forEach { (storyOption, label) ->
                    val selected = isStoryFormat == storyOption
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { isStoryFormat = storyOption }
                            .testTag(if (storyOption) "share_format_story" else "share_format_feed")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(2.dp))

            ShareOptionRow(
                icon = Icons.Rounded.Image,
                title = if (lang == AppLanguage.AR) "بطاقة النتيجة الاحترافية" else "Broadcast Score Card",
                subtitle = if (lang == AppLanguage.AR) {
                    if (isStoryFormat) "تصميم عمودي 9:16 بهوامش آمنة للستوري وتيك توك" else "صورة مصممة تتضمن الشعارات والنتيجة وأبرز الأحداث"
                } else {
                    if (isStoryFormat) "Vertical 9:16 PNG with safe Story/TikTok margins" else "Styled PNG with teams, score, stadium & key moments"
                },
                isLoading = busyStyle == "result",
                accent = MaterialTheme.colorScheme.primary,
                testTag = "share_result_card_option",
                onClick = {
                    if (busyStyle != null) return@ShareOptionRow
                    busyStyle = "result"
                    scope.launch {
                        onShareResultCard(isStoryFormat)
                        busyStyle = null
                        onDismiss()
                    }
                }
            )

            if (hasLineup) {
                ShareOptionRow(
                    icon = Icons.Rounded.Stadium,
                    title = if (lang == AppLanguage.AR) "بطاقة التشكيلة على الملعب" else "Tactical Lineup Card",
                    subtitle = if (lang == AppLanguage.AR) {
                        if (isStoryFormat) "ملعب عمودي 9:16 مناسب لنشر التشكيلة في ستوري وتيك توك" else "صورة كاملة للملعب بتوزيع الفريقين والأرقام والخطط"
                    } else {
                        if (isStoryFormat) "Vertical 9:16 pitch PNG ready for Stories & TikTok" else "Full stadium pitch PNG with formations & player numbers"
                    },
                    isLoading = busyStyle == "lineup",
                    accent = MaterialTheme.colorScheme.secondary,
                    testTag = "share_lineup_card_option",
                    onClick = {
                        if (busyStyle != null) return@ShareOptionRow
                        busyStyle = "lineup"
                        scope.launch {
                            onShareLineupCard(isStoryFormat)
                            busyStyle = null
                            onDismiss()
                        }
                    }
                )
            }

            ShareOptionRow(
                icon = Icons.Rounded.TextFields,
                title = if (lang == AppLanguage.AR) "مشاركة كنص سريع" else "Share Plain Text",
                subtitle = if (lang == AppLanguage.AR) "نسخة نصية مختصرة للمراسلة السريعة" else "Compact text summary for quick messaging",
                isLoading = false,
                accent = MaterialTheme.colorScheme.onSurfaceVariant,
                testTag = "share_plain_text_option",
                onClick = {
                    onDismiss()
                    onSharePlainText()
                }
            )
        }
    }
}

@Composable
private fun ShareOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isLoading: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = accent)
                } else {
                    Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            }
        }
    }
}
