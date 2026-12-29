package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.AppLanguage
import com.example.data.MatchEvent
import com.example.data.PitchPlayerNode
import com.example.data.Team
import com.example.ui.theme.DisplayLatinFontFamily
import com.example.ui.theme.GoldStar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

internal fun positionBadgeColor(positionCode: String): Color {
    val code = positionCode.uppercase()
    return when {
        code.startsWith("G") -> Color(0xFFF59E0B)
        code.startsWith("D") || code in setOf("CB", "LB", "RB", "LWB", "RWB", "FB") -> Color(0xFF38BDF8)
        code.startsWith("M") || code in setOf("CM", "CDM", "CAM", "DM", "AM", "LM", "RM") -> Color(0xFF34D399)
        code.startsWith("F") || code in setOf("ST", "CF", "LW", "RW", "ATT", "SS") -> Color(0xFFF87171)
        else -> Color(0xFF94A3B8)
    }
}

/**
 * Draw an atmospheric UEFA / FotMob Pro-style stadium pitch with subtle checkerboard grass mowing,
 * warm corner floodlight cones, realistic hatched goal nets with drop shadow, crisp arcs,
 * tactical zone markers, and corner pennant flags.
 */
private fun DrawScope.drawBroadcastStadiumPitch(
    stripes: Int = 12,
    lightBreath: Float = 0.5f,
    ambientTint: Color = Color(0xFF6EE7B7)
) {
    val w = size.width
    val h = size.height

    // Outer stadium apron base
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF0A2F20), Color(0xFF0D442C), Color(0xFF0A2F20))
        ),
        size = Size(w, h)
    )

    val padX = w * 0.044f
    val padY = h * 0.032f
    val fieldW = w - padX * 2f
    val fieldH = h - padY * 2f

    // Mowed grass stripes with subtle checkerboard cross-cut
    val turfA = Color(0xFF168350)
    val turfB = Color(0xFF116F43)
    val turfC = Color(0xFF14794A)
    val stripeH = h / stripes
    val colW = w / 6f
    for (i in 0 until stripes) {
        val base = if (i % 2 == 0) turfA else turfB
        drawRect(
            color = base,
            topLeft = Offset(0f, i * stripeH),
            size = Size(w, stripeH + 1.5f)
        )
        // Subtle vertical mowing sheen alternating across columns
        for (c in 0 until 6) {
            if ((i + c) % 2 == 0) {
                drawRect(
                    color = turfC.copy(alpha = 0.22f),
                    topLeft = Offset(c * colW, i * stripeH),
                    size = Size(colW + 1f, stripeH + 1.5f)
                )
            }
        }
    }

    // Center stadium floodlight bloom with gentle breathing shimmer
    val bloomAlpha = 0.14f + (lightBreath * 0.05f)
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                ambientTint.copy(alpha = bloomAlpha),
                Color(0xFF34D399).copy(alpha = 0.04f),
                Color(0xFF041A10).copy(alpha = 0.36f)
            ),
            center = Offset(w * 0.5f, h * 0.48f),
            radius = h * 0.78f
        ),
        size = Size(w, h)
    )

    // Diagonal corner floodlight cones
    val cornerGlowAlpha = 0.07f + lightBreath * 0.035f
    listOf(Offset(0f, 0f), Offset(w, 0f), Offset(0f, h), Offset(w, h)).forEach { origin ->
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFE0F2FE).copy(alpha = cornerGlowAlpha), Color.Transparent),
                center = origin,
                radius = w * 0.62f
            ),
            radius = w * 0.62f,
            center = origin
        )
    }

    // Subtle darkened turf perimeter vignette outside touchlines
    drawRect(
        brush = Brush.horizontalGradient(
            0f to Color(0xFF03170E).copy(alpha = 0.38f),
            0.05f to Color.Transparent,
            0.95f to Color.Transparent,
            1f to Color(0xFF03170E).copy(alpha = 0.38f)
        ),
        size = Size(w, h)
    )

    // Faint tactical thirds lines for pro analyst feel
    val thirdColor = Color.White.copy(alpha = 0.06f)
    val dashThird = PathEffect.dashPathEffect(floatArrayOf(6f, 10f), 0f)
    drawLine(thirdColor, Offset(padX, padY + fieldH * 0.33f), Offset(w - padX, padY + fieldH * 0.33f), strokeWidth = 1.2f, pathEffect = dashThird)
    drawLine(thirdColor, Offset(padX, padY + fieldH * 0.67f), Offset(w - padX, padY + fieldH * 0.67f), strokeWidth = 1.2f, pathEffect = dashThird)

    val lineColor = Color.White.copy(alpha = 0.66f)
    val softLine = Color.White.copy(alpha = 0.30f)
    val stroke = Stroke(width = 2.3f)

    // Pitch touchlines with soft outer glow
    drawRoundRect(
        color = Color.White.copy(alpha = 0.14f),
        topLeft = Offset(padX - 1f, padY - 1f),
        size = Size(fieldW + 2f, fieldH + 2f),
        cornerRadius = CornerRadius(6f, 6f),
        style = Stroke(width = 5f)
    )
    drawRoundRect(
        color = lineColor,
        topLeft = Offset(padX, padY),
        size = Size(fieldW, fieldH),
        cornerRadius = CornerRadius(4f, 4f),
        style = stroke
    )

    // Halfway line & layered center circle
    drawLine(lineColor, Offset(padX, h / 2f), Offset(w - padX, h / 2f), strokeWidth = 2.3f)
    drawCircle(Color.White.copy(alpha = 0.06f), w * 0.145f, Offset(w / 2f, h / 2f))
    drawCircle(lineColor, w * 0.145f, Offset(w / 2f, h / 2f), style = stroke)
    drawCircle(Color.White.copy(alpha = 0.16f), w * 0.032f, Offset(w / 2f, h / 2f))
    drawCircle(Color.White.copy(alpha = 0.94f), 4.6f, Offset(w / 2f, h / 2f))

    val box18W = fieldW * 0.56f
    val box18H = fieldH * 0.145f
    val box6W = fieldW * 0.25f
    val box6H = fieldH * 0.054f
    val goalW = fieldW * 0.14f
    val goalH = padY * 0.64f
    val arcR = w * 0.095f

    fun drawGoalNet(left: Float, top: Float, netW: Float, netH: Float, isTop: Boolean) {
        // Depth shadow behind crossbar
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.28f),
            topLeft = Offset(left - 2f, top + if (isTop) -2f else 2f),
            size = Size(netW + 4f, netH + 2f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawRect(Color.White.copy(alpha = 0.14f), Offset(left, top), Size(netW, netH))
        val cols = 7
        for (c in 1 until cols) {
            val x = left + (netW / cols) * c
            drawLine(softLine, Offset(x, top), Offset(x, top + netH), strokeWidth = 0.9f)
        }
        val rows = 3
        for (r in 1 until rows) {
            val y = top + (netH / rows) * r
            drawLine(softLine, Offset(left, y), Offset(left + netW, y), strokeWidth = 0.9f)
        }
        drawRoundRect(
            color = Color.White.copy(alpha = 0.85f),
            topLeft = Offset(left, top),
            size = Size(netW, netH),
            cornerRadius = CornerRadius(3f, 3f),
            style = Stroke(width = 2.0f)
        )
    }

    // Top goal, boxes, spot, D-arc
    drawGoalNet((w - goalW) / 2f, padY - goalH, goalW, goalH, isTop = true)
    drawRect(lineColor, Offset((w - box18W) / 2f, padY), Size(box18W, box18H), style = stroke)
    drawRect(lineColor, Offset((w - box6W) / 2f, padY), Size(box6W, box6H), style = stroke)
    val topSpotY = padY + box18H * 0.72f
    drawCircle(Color.White.copy(alpha = 0.90f), 3.8f, Offset(w / 2f, topSpotY))
    drawArc(lineColor, 36f, 108f, false, Offset(w / 2f - arcR, topSpotY - arcR * 0.55f), Size(arcR * 2, arcR * 2), style = stroke)

    // Bottom goal, boxes, spot, D-arc
    drawGoalNet((w - goalW) / 2f, h - padY, goalW, goalH, isTop = false)
    drawRect(lineColor, Offset((w - box18W) / 2f, h - padY - box18H), Size(box18W, box18H), style = stroke)
    drawRect(lineColor, Offset((w - box6W) / 2f, h - padY - box6H), Size(box6W, box6H), style = stroke)
    val botSpotY = h - padY - box18H * 0.72f
    drawCircle(Color.White.copy(alpha = 0.90f), 3.8f, Offset(w / 2f, botSpotY))
    drawArc(lineColor, 216f, 108f, false, Offset(w / 2f - arcR, botSpotY - arcR * 1.45f), Size(arcR * 2, arcR * 2), style = stroke)

    // Corner arcs & tiny crisp corner pennant flags
    val cr = w * 0.032f
    drawArc(softLine, 0f, 90f, false, Offset(padX - cr, padY - cr), Size(cr * 2, cr * 2), style = stroke)
    drawArc(softLine, 90f, 90f, false, Offset(w - padX - cr, padY - cr), Size(cr * 2, cr * 2), style = stroke)
    drawArc(softLine, 270f, 90f, false, Offset(padX - cr, h - padY - cr), Size(cr * 2, cr * 2), style = stroke)
    drawArc(softLine, 180f, 90f, false, Offset(w - padX - cr, h - padY - cr), Size(cr * 2, cr * 2), style = stroke)

    fun drawCornerFlag(cx: Float, cy: Float, dirX: Float, dirY: Float) {
        val poleTip = Offset(cx + dirX * 5f, cy - 10f)
        drawLine(Color.White.copy(alpha = 0.75f), Offset(cx, cy), poleTip, strokeWidth = 1.6f, cap = StrokeCap.Round)
        val flagPath = Path().apply {
            moveTo(poleTip.x, poleTip.y)
            lineTo(poleTip.x + dirX * 8f, poleTip.y + dirY * 2.5f)
            lineTo(poleTip.x, poleTip.y + 5f)
            close()
        }
        drawPath(flagPath, Color(0xFFFACC15).copy(alpha = 0.92f))
    }

    drawCornerFlag(padX, padY, 1f, 0.5f)
    drawCornerFlag(w - padX, padY, -1f, 0.5f)
    drawCornerFlag(padX, h - padY, 1f, -0.5f)
    drawCornerFlag(w - padX, h - padY, -1f, -0.5f)
}

/** Animated dashed tactical geometry linking players in the same formation line + spine depth */
private fun DrawScope.drawTacticalLines(
    players: List<PitchPlayerNode>,
    revealAlpha: Float = 1f,
    accentColor: Color = Color.White,
    yTransform: (Float) -> Float = { it }
) {
    if (players.size < 4 || revealAlpha <= 0.01f) return
    val pts = players
        .map { it.xFraction.coerceIn(0.11f, 0.89f) to yTransform(it.yFraction.coerceIn(0.09f, 0.90f)) }
        .sortedBy { it.second }
    val rows = mutableListOf<MutableList<Pair<Float, Float>>>()
    pts.forEach { pt ->
        val last = rows.lastOrNull()
        if (last != null && abs(last.first().second - pt.second) < 0.095f) last.add(pt)
        else rows.add(mutableListOf(pt))
    }
    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
    val lineColor = Color.White.copy(alpha = 0.24f * revealAlpha)
    val glowColor = accentColor.copy(alpha = 0.14f * revealAlpha)

    // Horizontal line connections within each tactical bank
    rows.forEach { row ->
        if (row.size >= 2) {
            val ordered = row.sortedBy { it.first }
            for (i in 0 until ordered.lastIndex) {
                val start = Offset(ordered[i].first * size.width, ordered[i].second * size.height)
                val end = Offset(ordered[i + 1].first * size.width, ordered[i + 1].second * size.height)
                drawLine(glowColor, start, end, strokeWidth = 5.5f, cap = StrokeCap.Round)
                drawLine(lineColor, start, end, strokeWidth = 1.8f, pathEffect = dash, cap = StrokeCap.Round)
            }
        }
    }

    // Subtle central tactical axis spine between adjacent banks
    for (r in 0 until rows.lastIndex) {
        val avgA = rows[r].let { list -> Offset(list.map { it.first }.average().toFloat() * size.width, list.map { it.second }.average().toFloat() * size.height) }
        val avgB = rows[r + 1].let { list -> Offset(list.map { it.first }.average().toFloat() * size.width, list.map { it.second }.average().toFloat() * size.height) }
        drawLine(
            color = Color.White.copy(alpha = 0.10f * revealAlpha),
            start = avgA,
            end = avgB,
            strokeWidth = 1.3f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 11f), 0f)
        )
    }
}

private fun computeTeamAverageRating(
    players: List<PitchPlayerNode>,
    isHome: Boolean,
    events: List<MatchEvent>,
    homeScore: Int?,
    awayScore: Int?,
    showRatings: Boolean
): Float? {
    if (!showRatings || players.isEmpty()) return null
    val ratings = players.mapNotNull { node ->
        val evSum = matchEventsForPlayer(node, isHome, events)
        computeLivePlayerRating(node, evSum, isHome, homeScore, awayScore, true)
    }
    if (ratings.isEmpty()) return null
    return ((ratings.average().toFloat()) * 10f).toInt() / 10f
}

private fun findTopRatedKey(
    players: List<PitchPlayerNode>,
    isHome: Boolean,
    events: List<MatchEvent>,
    homeScore: Int?,
    awayScore: Int?,
    showRatings: Boolean
): Pair<String, Boolean>? {
    if (!showRatings || players.isEmpty()) return null
    var bestKey: String? = null
    var bestRating = 7.39f
    players.forEach { node ->
        val evSum = matchEventsForPlayer(node, isHome, events)
        val r = computeLivePlayerRating(node, evSum, isHome, homeScore, awayScore, true) ?: return@forEach
        if (r > bestRating) {
            bestRating = r
            bestKey = "${node.number}_${node.nameEn}"
        }
    }
    return bestKey?.let { it to isHome }
}

/**
 * UEFA / FotMob Pro-style animated broadcast player node:
 * - Staggered spring entrance scaling & settling onto tactical coordinates
 * - Smooth animated coordinate shifts on formation/team switch
 * - Press-down spring tactile feedback
 * - MVP golden pulsing halo & goal-scorer luminous ring
 * - Animated flip when switching between jersey number and position code
 */
@Composable
private fun BroadcastPlayerNode(
    node: PitchPlayerNode,
    isHome: Boolean,
    events: List<MatchEvent>,
    xFraction: Float,
    yFraction: Float,
    pitchW: Dp,
    pitchH: Dp,
    avatarSize: Dp,
    maxPillW: Dp,
    teamColor: Color,
    teamHint: String?,
    showPositionMode: Boolean,
    language: AppLanguage,
    compact: Boolean = false,
    showRatings: Boolean = false,
    isMvp: Boolean = false,
    isSelected: Boolean = false,
    hasAnySelected: Boolean = false,
    entranceIndex: Int = 0,
    mvpPulse: Float = 0f,
    homeScore: Int? = null,
    awayScore: Int? = null,
    useJerseys: Boolean = false,
    onPlayerClick: (String) -> Unit,
    onNodeClick: ((PitchPlayerNode, Boolean) -> Unit)? = null
) {
    val ring = safeJerseyAccent(teamColor)
    val posColor = positionBadgeColor(node.positionCode)
    val evSum = matchEventsForPlayer(node, isHome, events)
    val rating = computeLivePlayerRating(node, evSum, isHome, homeScore, awayScore, showRatings)
    val containerW = maxPillW + 8.dp
    val isLargeNode = avatarSize >= 46.dp

    val targetOffsetX = (pitchW * xFraction.coerceIn(0.095f, 0.905f)) - (containerW / 2)
    val targetOffsetY = (pitchH * yFraction.coerceIn(0.06f, 0.90f)) - (avatarSize / 2)

    val animatedX by animateDpAsState(
        targetValue = targetOffsetX,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "node_x_${node.number}"
    )
    val animatedY by animateDpAsState(
        targetValue = targetOffsetY,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "node_y_${node.number}"
    )

    // Staggered spring entrance animation
    val entranceProgress = remember(node.number, node.nameEn, isHome) { Animatable(0f) }
    LaunchedEffect(node.number, node.nameEn, isHome) {
        delay((entranceIndex.coerceAtMost(12) * 34L))
        entranceProgress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.68f,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    // Concentric radar burst + spotlight bounce on tap
    val scope = rememberCoroutineScope()
    val tapBurst = remember(node.number, node.nameEn) { Animatable(0f) }
    val tapLift = remember(node.number, node.nameEn) { Animatable(1f) }
    val focusAlpha by animateFloatAsState(
        targetValue = if (hasAnySelected && !isSelected) 0.70f else 1f,
        animationSpec = tween(220),
        label = "node_focus_alpha_${node.number}"
    )
    val selectedScale by animateFloatAsState(
        targetValue = if (isSelected) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
        label = "node_sel_scale_${node.number}"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessHigh),
        label = "node_press_${node.number}"
    )

    val haptics = LocalHapticFeedback.current
    val rawName = node.displayName(language).trim()
    val shortSurname = if (compact) {
        rawName.split(" ").lastOrNull().orEmpty().ifBlank { rawName }
    } else {
        val parts = rawName.split(" ").filter { it.isNotBlank() }
        if (parts.size >= 2 && rawName.length > (if (isLargeNode) 15 else 13)) parts.last() else rawName
    }

    val hasGoal = evSum.goals > 0
    val effectiveRing = when {
        isSelected -> Color(0xFF38BDF8)
        isMvp -> Color(0xFFFACC15)
        hasGoal -> Color(0xFF4ADE80)
        else -> ring
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .zIndex(if (isSelected) 10f else if (isMvp) 4f else 1f)
            .offset(x = animatedX, y = animatedY)
            .width(containerW)
            .graphicsLayer {
                val p = entranceProgress.value
                alpha = p.coerceIn(0f, 1f) * focusAlpha
                val s = (0.52f + 0.48f * p) * pressScale * tapLift.value * selectedScale
                scaleX = s
                scaleY = s
                translationY = (1f - p) * (if (isHome) 28f else -28f)
            }
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = onNodeClick != null || node.playerId != null
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                scope.launch {
                    tapBurst.snapTo(0f)
                    launch {
                        tapBurst.animateTo(1f, tween(durationMillis = 480, easing = FastOutSlowInEasing))
                    }
                    tapLift.animateTo(1.16f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessHigh))
                    tapLift.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium))
                }
                if (onNodeClick != null) onNodeClick(node, isHome)
                else node.playerId?.let(onPlayerClick)
            }
            .testTag("pitch_player_${if (isHome) "h" else "a"}_${node.number}")
    ) {
        Box(contentAlignment = Alignment.Center) {
            // Dynamic expanding concentric radar burst ring when tapped
            if (tapBurst.value > 0.001f && tapBurst.value < 0.999f) {
                val burstColor = if (isMvp) Color(0xFFFACC15) else ring
                val p = tapBurst.value
                Box(
                    modifier = Modifier
                        .size(avatarSize + 6.dp)
                        .graphicsLayer {
                            val sc = 1f + p * 1.15f
                            scaleX = sc
                            scaleY = sc
                            alpha = (1f - p) * 0.85f
                        }
                        .clip(CircleShape)
                        .border(2.8.dp, burstColor, CircleShape)
                        .background(burstColor.copy(alpha = 0.16f * (1f - p)))
                )
                if (p > 0.14f) {
                    val p2 = ((p - 0.14f) / 0.86f).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .size(avatarSize + 2.dp)
                            .graphicsLayer {
                                val sc2 = 1f + p2 * 0.72f
                                scaleX = sc2
                                scaleY = sc2
                                alpha = (1f - p2) * 0.55f
                            }
                            .clip(CircleShape)
                            .border(1.8.dp, Color.White, CircleShape)
                    )
                }
            }

            // Selected player luminous spotlight halo / MVP or Goal Scorer pulsing ring
            if (isSelected || isMvp || hasGoal) {
                val haloColor = when {
                    isSelected -> Color(0xFF38BDF8)
                    isMvp -> Color(0xFFFACC15)
                    else -> Color(0xFF4ADE80)
                }
                val haloScale = if (isSelected) 1.08f + mvpPulse * 0.14f else 1f + mvpPulse * 0.14f
                Box(
                    modifier = Modifier
                        .size(avatarSize + if (compact) 9.dp else 12.dp)
                        .graphicsLayer {
                            scaleX = haloScale
                            scaleY = haloScale
                            alpha = if (isSelected) 0.52f + (1f - mvpPulse) * 0.35f else 0.28f + (1f - mvpPulse) * 0.30f
                        }
                        .clip(CircleShape)
                        .border(if (isSelected) 2.8.dp else if (compact) 2.dp else 2.5.dp, haloColor, CircleShape)
                        .background(haloColor.copy(alpha = if (isSelected) 0.18f else 0.10f))
                )
            }

            if (!useJerseys && !node.headshotUrl.isNullOrBlank()) {
                PlayerAvatar(
                    headshotUrl = node.headshotUrl,
                    contentDescription = rawName,
                    playerName = node.fullNameEn ?: node.nameEn,
                    teamHint = teamHint,
                    size = avatarSize,
                    containerColor = Color(0xFFF8FAFC),
                    fallbackText = if (node.number > 0) node.number.toString() else node.positionCode.take(2),
                    modifier = Modifier
                        .shadow(if (isSelected || isMvp) 10.dp else 5.dp, CircleShape)
                        .border(if (isSelected) 2.8.dp else if (compact) 2.dp else 2.4.dp, effectiveRing, CircleShape)
                        .padding(1.dp)
                        .border(0.8.dp, Color(0xFF0A1419).copy(alpha = 0.55f), CircleShape)
                )
            } else {
                FootballJerseyIcon(
                    kitColor = teamColor,
                    number = node.number,
                    positionCode = node.positionCode,
                    showPositionMode = showPositionMode,
                    size = avatarSize + 4.dp
                )
            }

            // Captain armband or MVP star
            if (node.isCaptain) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = (-3).dp, y = (-3).dp)
                        .size(13.dp)
                        .shadow(2.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color(0xFFFDE047), Color(0xFFF59E0B))))
                        .border(0.7.dp, Color.White.copy(alpha = 0.85f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "C",
                        color = Color(0xFF1F1300),
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            } else if (isMvp) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = (-3).dp, y = (-3).dp)
                        .size(13.dp)
                        .shadow(2.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color(0xFFFDE047), Color(0xFFD97706))))
                        .border(0.7.dp, Color.White.copy(alpha = 0.85f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = Color(0xFF1F1300),
                        modifier = Modifier.size(8.5.dp)
                    )
                }
            }

            // Live events (goals / cards / sub)
            PlayerNodeEventBadges(
                summary = evSum,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 5.dp, y = (-3).dp)
            )

            // Live performance rating pill anchored cleanly above nameplate gap
            if (rating != null) {
                PlayerRatingPill(
                    rating = rating,
                    compact = true,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 6.dp, y = (-2).dp)
                        .shadow(2.dp, RoundedCornerShape(5.dp))
                )
            }
        }

        // Sleek frosted broadcast nameplate with player name only (jersey already displays the number)
        Box(
            modifier = Modifier
                .padding(top = 3.dp)
                .widthIn(max = maxPillW)
                .shadow(if (isSelected) 5.dp else 2.dp, RoundedCornerShape(6.dp))
                .clip(RoundedCornerShape(6.dp))
                .background(
                    Brush.verticalGradient(
                        if (isSelected) listOf(Color(0xF50E2F44), Color(0xF5091B29))
                        else listOf(Color(0xF0102028), Color(0xEC071116))
                    )
                )
                .border(
                    width = if (isSelected) 1.dp else 0.5.dp,
                    color = when {
                        isSelected -> Color(0xFF38BDF8)
                        isMvp -> GoldStar.copy(alpha = 0.72f)
                        else -> Color.White.copy(alpha = 0.16f)
                    },
                    shape = RoundedCornerShape(6.dp)
                )
                .padding(horizontal = if (compact) 3.5.dp else 5.dp, vertical = 1.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = shortSurname,
                color = Color.White,
                fontSize = if (compact) 7.8.sp else if (isLargeNode) 9.2.sp else 8.8.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PitchTeamRatingChip(rating: Float, compact: Boolean = false) {
    val bg = ratingBadgeColor(rating)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg.copy(alpha = 0.92f))
            .border(0.8.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
            .padding(horizontal = if (compact) 6.dp else 7.dp, vertical = if (compact) 2.dp else 3.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Star,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(if (compact) 9.dp else 10.dp)
        )
        Text(
            text = String.format(Locale.US, "%.1f", rating),
            color = Color.White,
            fontFamily = DisplayLatinFontFamily,
            fontSize = if (compact) 10.sp else 11.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
fun FootballPitchView(
    players: List<PitchPlayerNode>,
    formationLabel: String,
    language: AppLanguage,
    teamColor: Color,
    onPlayerClick: (String) -> Unit,
    teamHint: String? = null,
    activeTeam: Team? = null,
    isHome: Boolean = true,
    events: List<MatchEvent> = emptyList(),
    showRatings: Boolean = false,
    homeScore: Int? = null,
    awayScore: Int? = null,
    selectedNodeKey: String? = null,
    onNodeClick: ((PitchPlayerNode, Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val accent by animateColorAsState(
        targetValue = safeJerseyAccent(teamColor),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "pitch_single_accent"
    )

    val lineReveal = remember(activeTeam?.id, isHome) { Animatable(0f) }
    LaunchedEffect(activeTeam?.id, isHome) {
        lineReveal.animateTo(1f, tween(durationMillis = 680, easing = FastOutSlowInEasing))
    }

    val infiniteTransition = rememberInfiniteTransition(label = "pitch_ambient")
    val lightBreath by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "light_breath"
    )
    val mvpPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mvp_pulse"
    )

    val avgRating = remember(players, events, homeScore, awayScore, showRatings, isHome) {
        computeTeamAverageRating(players, isHome, events, homeScore, awayScore, showRatings)
    }
    val topRated = remember(players, events, homeScore, awayScore, showRatings, isHome) {
        findTopRatedKey(players, isHome, events, homeScore, awayScore, showRatings)
    }
    val laidOut = remember(players, formationLabel) {
        layoutYallaShootFormation(
            players = players,
            formationLabel = formationLabel,
            isTopHalf = false,
            isFullPitch = true
        )
    }
    val orderedByDepth = remember(laidOut) { laidOut.sortedByDescending { it.y } }
    val laidOutForLines = remember(laidOut) {
        laidOut.map { it.node.copy(xFraction = it.x, yFraction = it.y) }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .shadow(10.dp, RoundedCornerShape(18.dp))
                .clip(RoundedCornerShape(18.dp))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
                .background(Color(0xFF071117))
        ) {
            // Compact broadcast header bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(accent.copy(alpha = 0.34f), Color(0xFF0E1D27), Color(0xFF091319))
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (activeTeam != null) {
                    Box(
                        modifier = Modifier
                            .shadow(3.dp, CircleShape)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .padding(2.dp)
                    ) {
                        TeamCrest(team = activeTeam, size = 22.dp)
                    }
                    Spacer(Modifier.width(8.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeTeam?.displayShortName(language) ?: (teamHint ?: ""),
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val coachText = activeTeam?.displayCoach(language).orEmpty()
                    if (coachText.isNotBlank()) {
                        Text(
                            text = coachText,
                            color = Color.White.copy(alpha = 0.68f),
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (avgRating != null) {
                        PitchTeamRatingChip(rating = avgRating, compact = true)
                    }
                    if (formationLabel.isNotBlank()) {
                        Text(
                            text = formationLabel,
                            color = Color.White,
                            fontFamily = DisplayLatinFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(accent.copy(alpha = 0.30f))
                                .border(1.dp, accent.copy(alpha = 0.80f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Compact, unobstructed stadium pitch with fluid container-based sizing
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.84f)
            ) {
                val pitchW = maxWidth
                val pitchH = maxHeight
                val maxOutfieldRow = remember(laidOut) {
                    laidOut.filter { it.rowIndex > 0 }.maxOfOrNull { it.rowSize } ?: 4
                }
                val baseAvatar = (pitchW * if (maxOutfieldRow >= 5) 0.100f else 0.112f).coerceIn(32.dp, 46.dp)

                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawBroadcastStadiumPitch(
                        stripes = 10,
                        lightBreath = lightBreath,
                        ambientTint = accent.copy(alpha = 0.5f)
                    )
                    drawTacticalLines(
                        players = laidOutForLines,
                        revealAlpha = lineReveal.value,
                        accentColor = accent
                    )
                }

                orderedByDepth.forEachIndexed { idx, laid ->
                    val node = laid.node
                    val nodeKey = "${node.number}_${node.nameEn}"
                    val fullKey = "${if (isHome) "h" else "a"}_$nodeKey"
                    val isMvp = topRated != null && topRated.first == nodeKey && topRated.second == isHome
                    val isSel = selectedNodeKey != null && selectedNodeKey == fullKey
                    val rowScale = if (laid.rowSize >= 5) 0.92f else 1f
                    val nodeAvatar = baseAvatar * rowScale
                    val dynPillW = when {
                        laid.rowSize >= 5 -> (pitchW * 0.175f).coerceIn(52.dp, 78.dp)
                        laid.rowSize == 4 -> (pitchW * 0.215f).coerceIn(64.dp, 94.dp)
                        laid.rowSize == 3 -> (pitchW * 0.265f).coerceIn(76.dp, 110.dp)
                        else -> (pitchW * 0.28f).coerceIn(82.dp, 116.dp)
                    }
                    BroadcastPlayerNode(
                        node = node,
                        isHome = isHome,
                        events = events,
                        xFraction = laid.x,
                        yFraction = laid.y,
                        pitchW = pitchW,
                        pitchH = pitchH,
                        avatarSize = nodeAvatar,
                        maxPillW = dynPillW,
                        teamColor = teamColor,
                        teamHint = teamHint,
                        showPositionMode = false,
                        language = language,
                        compact = laid.rowSize >= 5,
                        showRatings = showRatings,
                        isMvp = isMvp,
                        isSelected = isSel,
                        hasAnySelected = selectedNodeKey != null,
                        entranceIndex = idx,
                        mvpPulse = mvpPulse,
                        homeScore = homeScore,
                        awayScore = awayScore,
                        useJerseys = true,
                        onPlayerClick = onPlayerClick,
                        onNodeClick = onNodeClick
                    )
                }
            }
        }
    }
}

private data class LaidOutNode(
    val node: PitchPlayerNode,
    val x: Float,
    val y: Float,
    val rowSize: Int,
    val rowIndex: Int
)

private fun playerDepthRank(p: PitchPlayerNode): Float {
    val c = p.positionCode.uppercase().trim()
    val roleBase = when {
        c.startsWith("G") -> 0.0f
        c in setOf("CB", "CD", "CD-L", "CD-R", "LCB", "RCB", "D", "DF") -> 1.0f
        c in setOf("LB", "RB", "FB") -> 1.15f
        c in setOf("LWB", "RWB", "WB") -> 1.38f
        c in setOf("CDM", "DM", "DM-L", "DM-R") -> 2.00f
        c in setOf("CM", "MC", "CM-L", "CM-R", "M", "MF", "MID") -> 2.55f
        c in setOf("LM", "ML", "RM", "MR") -> 2.75f
        c in setOf("CAM", "AM", "AM-L", "AM-C", "AM-R", "SS") -> 3.22f
        c in setOf("LW", "RW", "LF", "RF", "W") -> 3.65f
        c in setOf("ST", "CF", "CF-L", "CF-R", "F", "FW", "ATT") -> 4.00f
        else -> 2.55f
    }
    // Use API yFraction (where smaller y = more attacking) as a gentle tie-breaker within the same role
    val apiDepthHint = (1f - p.yFraction.coerceIn(0f, 1f)) * 0.42f
    return roleBase + apiDepthHint
}

private fun playerLaneRank(p: PitchPlayerNode): Float {
    val c = p.positionCode.uppercase().trim()
    val laneBase = when {
        c in setOf("LB", "LWB", "LM", "ML", "LW", "LF") -> 0.05f
        c in setOf("LCB", "CD-L", "DM-L", "CM-L", "AM-L", "CF-L") -> 0.28f
        c in setOf("RCB", "CD-R", "DM-R", "CM-R", "AM-R", "CF-R") -> 0.72f
        c in setOf("RB", "RWB", "RM", "MR", "RW", "RF") -> 0.95f
        else -> 0.50f
    }
    // Combine role lane with original xFraction so feeds with real lateral coords stay faithful
    return laneBase * 0.85f + p.xFraction.coerceIn(0f, 1f) * 0.15f
}

/**
 * Unified tactical formation engine for both dual-team and single-team pitches.
 * Supports 4-3-3, 4-4-2, 4-1-4-1, 4-2-3-1, 3-5-2, 3-4-3, 5-3-2, 5-4-1, 4-3-1-2, etc.
 * Places every player by real tactical role & lateral lane (LB left, CB center, RB right, CDM pivot, etc.)
 * with guaranteed horizontal & vertical clearances so names and ratings never collide.
 */
private fun layoutYallaShootFormation(
    players: List<PitchPlayerNode>,
    formationLabel: String,
    isTopHalf: Boolean,
    isFullPitch: Boolean = false
): List<LaidOutNode> {
    if (players.isEmpty()) return emptyList()

    val gk = players.firstOrNull {
        it.positionCode.uppercase().startsWith("G")
    } ?: players.maxByOrNull { it.yFraction } ?: players.first()

    val outfield = players.filter { it !== gk }
        .sortedBy { playerDepthRank(it) } // deepest defenders first -> strikers last

    val parsedCounts = Regex("\\d+")
        .findAll(formationLabel)
        .mapNotNull { it.value.toIntOrNull() }
        .filter { it in 1..6 }
        .toList()

    val rows: MutableList<List<PitchPlayerNode>> = mutableListOf(listOf(gk))

    if (parsedCounts.isNotEmpty() && parsedCounts.sum() == outfield.size) {
        var cursor = 0
        parsedCounts.forEach { count ->
            rows.add(outfield.subList(cursor, cursor + count))
            cursor += count
        }
    } else if (outfield.isNotEmpty()) {
        // Fallback: authentic role-based DEF / (DM) / MID / ATT grouping
        val def = outfield.filter {
            val c = it.positionCode.uppercase()
            c.startsWith("D") || c in setOf("CB", "LB", "RB", "LWB", "RWB", "FB", "LCB", "RCB", "CD-L", "CD-R")
        }
        val dm = outfield.filter {
            val c = it.positionCode.uppercase()
            c in setOf("CDM", "DM", "DM-L", "DM-R")
        }
        val att = outfield.filter {
            val c = it.positionCode.uppercase()
            c.startsWith("F") || c in setOf("ST", "CF", "LW", "RW", "ATT", "SS", "LF", "RF", "CF-L", "CF-R")
        }
        val mid = outfield.filter { it !in def && it !in dm && it !in att }

        if (def.isNotEmpty()) rows.add(def)
        if (dm.isNotEmpty() && mid.size >= 3) {
            // Preserve natural 4-1-4-1 / 4-2-3-1 depth when defensive mids are explicitly tagged
            rows.add(dm)
            rows.add(mid)
        } else {
            val combinedMid = (dm + mid).sortedBy { playerDepthRank(it) }
            if (combinedMid.isNotEmpty()) rows.add(combinedMid)
        }
        if (att.isNotEmpty()) rows.add(att)
        if (rows.size == 1) rows.add(outfield)
    }

    val totalOutfieldRows = (rows.size - 1).coerceAtLeast(1)
    val result = mutableListOf<LaidOutNode>()

    rows.forEachIndexed { rowIdx, rowPlayers ->
        // Mirror top half horizontally so each team's real LB faces the opponent's RW
        val sortedRow = if (isTopHalf && !isFullPitch) {
            rowPlayers.sortedByDescending { playerLaneRank(it) }
        } else {
            rowPlayers.sortedBy { playerLaneRank(it) }
        }

        val baseY = when {
            isFullPitch -> {
                if (rowIdx == 0) 0.875f
                else {
                    val anchors = when (totalOutfieldRows) {
                        1 -> listOf(0.45f)
                        2 -> listOf(0.64f, 0.24f)
                        3 -> listOf(0.635f, 0.385f, 0.135f)
                        4 -> listOf(0.690f, 0.502f, 0.314f, 0.126f)
                        else -> (0 until totalOutfieldRows).map { i ->
                            0.69f - (0.56f * i / (totalOutfieldRows - 1).coerceAtLeast(1))
                        }
                    }
                    anchors[(rowIdx - 1).coerceIn(0, anchors.lastIndex)]
                }
            }
            isTopHalf -> {
                if (rowIdx == 0) 0.056f
                else {
                    val anchors = when (totalOutfieldRows) {
                        1 -> listOf(0.28f)
                        2 -> listOf(0.19f, 0.38f)
                        3 -> listOf(0.168f, 0.292f, 0.412f)
                        4 -> listOf(0.146f, 0.240f, 0.334f, 0.422f)
                        else -> (0 until totalOutfieldRows).map { i ->
                            0.145f + (0.275f * i / (totalOutfieldRows - 1).coerceAtLeast(1))
                        }
                    }
                    anchors[(rowIdx - 1).coerceIn(0, anchors.lastIndex)]
                }
            }
            else -> {
                if (rowIdx == 0) 0.924f
                else {
                    val anchors = when (totalOutfieldRows) {
                        1 -> listOf(0.70f)
                        2 -> listOf(0.79f, 0.60f)
                        3 -> listOf(0.810f, 0.688f, 0.568f)
                        4 -> listOf(0.832f, 0.740f, 0.648f, 0.558f)
                        else -> (0 until totalOutfieldRows).map { i ->
                            0.832f - (0.274f * i / (totalOutfieldRows - 1).coerceAtLeast(1))
                        }
                    }
                    anchors[(rowIdx - 1).coerceIn(0, anchors.lastIndex)]
                }
            }
        }

        // Direction toward opponent goal: +1 for top half, -1 for bottom / full pitch
        val attackDir = if (isTopHalf && !isFullPitch) 1f else -1f
        val n = sortedRow.size
        val hasSinglePivot = (rowIdx == 2 && totalOutfieldRows == 3 && n == 3 && sortedRow.any {
            it.positionCode.uppercase() in setOf("CDM", "DM")
        })

        sortedRow.forEachIndexed { colIdx, p ->
            val x = when (n) {
                1 -> 0.50f
                2 -> if (colIdx == 0) 0.33f else 0.67f
                3 -> 0.18f + colIdx * 0.32f
                4 -> 0.13f + colIdx * 0.2467f
                5 -> 0.105f + colIdx * 0.1975f
                else -> 0.10f + colIdx * (0.80f / (n - 1).coerceAtLeast(1))
            }

            val code = p.positionCode.uppercase()
            val arcScale = if (isFullPitch) 0.72f else 0.62f
            val tacticalCurve = when {
                // Fullbacks slightly pushed higher than center-backs
                rowIdx == 1 && n == 4 && (colIdx == 0 || colIdx == 3) -> 0.018f * attackDir * arcScale
                // Wingbacks slightly higher than 3 center-backs
                rowIdx == 1 && n == 5 && (colIdx == 0 || colIdx == 4) -> 0.026f * attackDir * arcScale
                // 4-3-3 lone holding pivot tucked slightly deeper in midfield triangle
                hasSinglePivot && code in setOf("CDM", "DM") -> -0.024f * attackDir * arcScale
                // 4-3-3 wingers slightly behind central striker
                rowIdx == totalOutfieldRows && n == 3 && (colIdx == 0 || colIdx == 2) -> -0.018f * attackDir * arcScale
                // 4-1-4-1 / 4-4-2 wide midfielders slightly higher than central pair
                rowIdx >= 2 && rowIdx < totalOutfieldRows && n == 4 && (colIdx == 0 || colIdx == 3) -> 0.014f * attackDir * arcScale
                else -> 0f
            }

            val finalY = (baseY + tacticalCurve).coerceIn(
                if (isFullPitch) 0.105f else if (isTopHalf) 0.052f else 0.545f,
                if (isFullPitch) 0.895f else if (isTopHalf) 0.435f else 0.930f
            )
            result.add(LaidOutNode(p, x, finalY, rowSize = n, rowIndex = rowIdx))
        }
    }
    return result
}

/**
 * Miniature realistic football jersey icon drawn cleanly on Canvas (sleeves, collar, shadow & chest number).
 */
@Composable
private fun FootballJerseyIcon(
    kitColor: Color,
    number: Int,
    positionCode: String,
    showPositionMode: Boolean,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val isGk = positionCode.uppercase().startsWith("G")
    val baseColor = when {
        isGk -> Color(0xFFF59E0B)
        else -> kitColor
    }
    val brightness = baseColor.red * 0.299f + baseColor.green * 0.587f + baseColor.blue * 0.114f
    val isLightKit = brightness > 0.66f
    val outlineColor = if (isLightKit) Color(0xFF0F172A).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.96f)
    val trimColor = if (isGk) Color(0xFF1F2937) else if (isLightKit) Color(0xFF1E293B) else Color.White.copy(alpha = 0.92f)
    val textColor = if (isLightKit) Color(0xFF0F172A) else Color.White
    val textShadowColor = if (isLightKit) Color.White.copy(alpha = 0.65f) else Color.Black.copy(alpha = 0.72f)
    val sleeveShade = Color(
        red = (baseColor.red * 0.72f).coerceIn(0f, 1f),
        green = (baseColor.green * 0.72f).coerceIn(0f, 1f),
        blue = (baseColor.blue * 0.72f).coerceIn(0f, 1f),
        alpha = 1f
    )
    val highlightColor = Color(
        red = (baseColor.red * 0.78f + 0.22f).coerceIn(0f, 1f),
        green = (baseColor.green * 0.78f + 0.22f).coerceIn(0f, 1f),
        blue = (baseColor.blue * 0.78f + 0.22f).coerceIn(0f, 1f),
        alpha = 1f
    )

    val numFontSp = (size.value * (if (showPositionMode) 0.24f else 0.34f)).coerceIn(9.5f, 18.5f).sp

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height

            // Grounded contact shadow beneath shirt for crisp depth over grass
            drawOval(
                color = Color.Black.copy(alpha = 0.40f),
                topLeft = Offset(w * 0.14f, h * 0.86f),
                size = Size(w * 0.72f, h * 0.13f)
            )

            // Fuller, athletic silhouette spanning nearly the full box so jerseys look big & clear
            val shirtPath = Path().apply {
                moveTo(w * 0.32f, h * 0.05f)
                quadraticTo(w * 0.50f, h * 0.21f, w * 0.68f, h * 0.05f) // curved collar opening
                lineTo(w * 0.82f, h * 0.10f)
                lineTo(w * 0.98f, h * 0.36f) // right sleeve outer
                lineTo(w * 0.83f, h * 0.51f) // right sleeve cuff
                lineTo(w * 0.77f, h * 0.39f) // right armpit
                lineTo(w * 0.77f, h * 0.91f) // right hem
                lineTo(w * 0.23f, h * 0.91f) // bottom hem
                lineTo(w * 0.23f, h * 0.39f) // left armpit
                lineTo(w * 0.17f, h * 0.51f) // left sleeve cuff
                lineTo(w * 0.02f, h * 0.36f) // left sleeve outer
                lineTo(w * 0.18f, h * 0.10f)
                close()
            }

            // 3D top-lit jersey fill
            drawPath(
                path = shirtPath,
                brush = Brush.verticalGradient(
                    colors = listOf(highlightColor, baseColor, sleeveShade),
                    startY = h * 0.05f,
                    endY = h * 0.92f
                )
            )

            // Soft sculpted chest sheen panel
            val sheenPath = Path().apply {
                moveTo(w * 0.31f, h * 0.20f)
                lineTo(w * 0.45f, h * 0.20f)
                lineTo(w * 0.41f, h * 0.89f)
                lineTo(w * 0.27f, h * 0.89f)
                close()
            }
            drawPath(
                path = sheenPath,
                color = Color.White.copy(alpha = if (isLightKit) 0.28f else 0.14f)
            )

            // Crisp sleeve cuffs
            drawLine(
                color = trimColor.copy(alpha = 0.82f),
                start = Offset(w * 0.04f, h * 0.36f),
                end = Offset(w * 0.18f, h * 0.49f),
                strokeWidth = (w * 0.048f).coerceAtLeast(2.6f),
                cap = StrokeCap.Round
            )
            drawLine(
                color = trimColor.copy(alpha = 0.82f),
                start = Offset(w * 0.96f, h * 0.36f),
                end = Offset(w * 0.82f, h * 0.49f),
                strokeWidth = (w * 0.048f).coerceAtLeast(2.6f),
                cap = StrokeCap.Round
            )

            // Bold neck collar band
            val collarPath = Path().apply {
                moveTo(w * 0.31f, h * 0.06f)
                quadraticTo(w * 0.50f, h * 0.23f, w * 0.69f, h * 0.06f)
            }
            drawPath(
                path = collarPath,
                color = trimColor,
                style = Stroke(width = (w * 0.056f).coerceAtLeast(3.0f), cap = StrokeCap.Round)
            )

            // High-contrast outer silhouette stroke
            drawPath(
                path = shirtPath,
                color = outlineColor,
                style = Stroke(width = (w * 0.046f).coerceAtLeast(2.6f))
            )
        }

        // Bold, high-legibility chest number or short position code
        Text(
            text = if (showPositionMode) positionCode.uppercase().take(3)
            else if (number > 0) number.toString() else "—",
            color = textColor,
            fontFamily = DisplayLatinFontFamily,
            fontSize = numFontSp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            style = androidx.compose.ui.text.TextStyle(
                shadow = androidx.compose.ui.graphics.Shadow(
                    color = textShadowColor,
                    offset = Offset(0f, 1.4f),
                    blurRadius = 2.8f
                )
            ),
            modifier = Modifier.padding(top = size * 0.11f)
        )
    }
}





