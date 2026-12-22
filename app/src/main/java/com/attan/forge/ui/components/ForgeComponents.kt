package com.attan.forge.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.attan.forge.core.theme.ForgeTheme
import com.attan.forge.core.theme.JetBrainsMonoFamily
import com.attan.forge.core.theme.OutfitFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Elevated Obsidian studio card with crisp specular 1dp hairline border.
 */
@Composable
fun ForgeCard(
    modifier: Modifier = Modifier,
    containerColor: Color = ForgeTheme.colors.surface,
    borderColor: Color = ForgeTheme.colors.border,
    cornerRadius: Dp = 22.dp,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .then(
                if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier
            ),
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun ForgePillBadge(
    text: String,
    accent: Color,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (filled) accent else accent.copy(alpha = 0.14f))
            .border(
                1.dp,
                if (filled) accent else accent.copy(alpha = 0.35f),
                RoundedCornerShape(50)
            )
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.6.sp,
            ),
            color = if (filled) ForgeTheme.colors.onLime else accent,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun ForgeSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = ForgeTheme.colors.textPrimary,
            )
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ForgeTheme.colors.textSecondary,
                )
            }
        }
        if (actionText != null && onAction != null) {
            Text(
                text = actionText,
                style = MaterialTheme.typography.labelLarge,
                color = ForgeTheme.colors.lime,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
fun ProgressRing(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    trackColor: Color = ForgeTheme.colors.surfaceHighlight,
    strokeWidth: Dp = 7.dp,
    centerContent: @Composable () -> Unit = {},
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = 0.8f),
        label = "ring_progress",
    )
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            val pad = strokeWidth.toPx() / 2f
            val arcSize = Size(size.width - strokeWidth.toPx(), size.height - strokeWidth.toPx())
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = stroke,
            )
            if (animated > 0.005f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        0f to color.copy(alpha = 0.65f),
                        0.5f to color,
                        1f to color,
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * animated,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = stroke,
                )
            }
        }
        centerContent()
    }
}

@Composable
fun OdometerText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = ForgeTheme.colors.textPrimary,
    fontSize: androidx.compose.ui.unit.TextUnit = 26.sp,
    mono: Boolean = true,
) {
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            (slideInVertically { it / 2 } + fadeIn(tween(180))) togetherWith
                (slideOutVertically { -it / 2 } + fadeOut(tween(150)))
        },
        modifier = modifier,
        label = "odometer",
    ) { value ->
        Text(
            text = value,
            color = color,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            fontFamily = if (mono) JetBrainsMonoFamily else OutfitFamily,
            maxLines = 1,
        )
    }
}

/**
 * Animated dual-series spline chart for Weight + 7-Day Rolling Average or Arm/Waist trends!
 */
@Composable
fun ForgeLineChart(
    primaryValues: List<Float?>,
    secondaryValues: List<Float?> = emptyList(),
    primaryColor: Color = ForgeTheme.colors.lime,
    secondaryColor: Color = ForgeTheme.colors.pullCyan,
    xLabels: List<String> = emptyList(),
    unitSuffix: String = "kg",
    modifier: Modifier = Modifier.fillMaxWidth().height(190.dp),
) {
    val allValid = (primaryValues + secondaryValues).filterNotNull()
    if (allValid.isEmpty()) {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(16.dp))
                .background(ForgeTheme.colors.surfaceElevated),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "Log 2+ check-ins to reveal your trend curve",
                style = MaterialTheme.typography.bodyMedium,
                color = ForgeTheme.colors.textMuted,
            )
        }
        return
    }

    val progress = remember(primaryValues, secondaryValues) { Animatable(0f) }
    LaunchedEffect(primaryValues, secondaryValues) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(700, easing = FastOutSlowInEasing))
    }

    val rawMin = allValid.minOrNull() ?: 0f
    val rawMax = allValid.maxOrNull() ?: 1f
    val span = (rawMax - rawMin).coerceAtLeast(1f)
    val minY = rawMin - span * 0.15f
    val maxY = rawMax + span * 0.15f
    val gridColor = ForgeTheme.colors.borderSubtle
    val labelColor = ForgeTheme.colors.textMuted

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Y-axis ticks
            Column(
                modifier = Modifier.width(42.dp).padding(end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    String.format(java.util.Locale.ENGLISH, "%.1f", maxY),
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    String.format(java.util.Locale.ENGLISH, "%.1f", (minY + maxY) / 2f),
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    String.format(java.util.Locale.ENGLISH, "%.1f", minY),
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor,
                )
            }
            Canvas(modifier = Modifier.weight(1f).fillMaxSize()) {
                val w = size.width
                val h = size.height
                val padV = 10.dp.toPx()
                val usableH = h - padV * 2

                // Horizontal gridlines
                for (i in 0..2) {
                    val y = padV + usableH * (i / 2f)
                    drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
                }

                fun xAt(index: Int, count: Int): Float =
                    if (count <= 1) w / 2f else (index.toFloat() / (count - 1)) * w

                fun yAt(v: Float): Float {
                    val norm = ((v - minY) / (maxY - minY)).coerceIn(0f, 1f)
                    return padV + usableH * (1f - norm)
                }

                fun drawSeries(values: List<Float?>, color: Color, drawArea: Boolean, strokeDp: Float) {
                    val pts = values.mapIndexedNotNull { idx, v ->
                        v?.let { Offset(xAt(idx, values.size), yAt(it)) }
                    }
                    if (pts.isEmpty()) return
                    val visibleCount = (pts.size * progress.value).toInt().coerceAtLeast(1)
                    val visible = pts.take(visibleCount)
                    if (visible.size >= 2) {
                        val path = Path().apply {
                            moveTo(visible.first().x, visible.first().y)
                            for (i in 1 until visible.size) {
                                val prev = visible[i - 1]
                                val curr = visible[i]
                                val cx = (prev.x + curr.x) / 2f
                                cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
                            }
                        }
                        if (drawArea) {
                            val area = Path().apply {
                                addPath(path)
                                lineTo(visible.last().x, h)
                                lineTo(visible.first().x, h)
                                close()
                            }
                            drawPath(
                                area,
                                brush = Brush.verticalGradient(
                                    listOf(color.copy(alpha = 0.25f), Color.Transparent)
                                )
                            )
                        }
                        drawPath(
                            path,
                            color = color,
                            style = Stroke(width = strokeDp.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )
                    }
                    visible.forEachIndexed { idx, pt ->
                        val isLast = idx == visible.lastIndex
                        drawCircle(color.copy(alpha = if (isLast) 0.35f else 0.18f), if (isLast) 7.dp.toPx() else 4.dp.toPx(), pt)
                        drawCircle(color, if (isLast) 4.dp.toPx() else 2.5.dp.toPx(), pt)
                    }
                }

                drawSeries(primaryValues, primaryColor, drawArea = true, strokeDp = 2.5f)
                if (secondaryValues.isNotEmpty()) {
                    drawSeries(secondaryValues, secondaryColor, drawArea = false, strokeDp = 2.2f)
                }
            }
        }
        if (xLabels.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 42.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(xLabels.first(), style = MaterialTheme.typography.labelSmall, color = labelColor)
                if (xLabels.size > 2) {
                    Text(xLabels[xLabels.size / 2], style = MaterialTheme.typography.labelSmall, color = labelColor)
                }
                Text(xLabels.last(), style = MaterialTheme.typography.labelSmall, color = labelColor)
            }
        }
    }
}

@Composable
fun ForgeBarChart(
    values: List<Float>,
    targetValue: Float? = null,
    barColor: Color = ForgeTheme.colors.pullCyan,
    labels: List<String> = emptyList(),
    modifier: Modifier = Modifier.fillMaxWidth().height(130.dp),
) {
    val maxV = maxOf(values.maxOrNull() ?: 1f, targetValue ?: 1f, 1f) * 1.12f
    val anim = remember(values) { Animatable(0f) }
    LaunchedEffect(values) {
        anim.snapTo(0f)
        anim.animateTo(1f, tween(600, easing = FastOutSlowInEasing))
    }
    val targetColor = ForgeTheme.colors.lime
    val trackColor = ForgeTheme.colors.surfaceHighlight
    val labelColor = ForgeTheme.colors.textMuted

    Column(modifier = modifier) {
        Canvas(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (values.isEmpty()) return@Canvas
            val gap = 6.dp.toPx()
            val barW = ((size.width - gap * (values.size - 1)) / values.size).coerceAtLeast(4.dp.toPx())
            values.forEachIndexed { i, v ->
                val x = i * (barW + gap)
                // Track
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, 0f),
                    size = Size(barW, size.height),
                    cornerRadius = CornerRadius(6.dp.toPx()),
                )
                val barH = (v / maxV).coerceIn(0f, 1f) * size.height * anim.value
                if (barH > 2f) {
                    val col = if (targetValue != null && v >= targetValue) targetColor else barColor
                    drawRoundRect(
                        color = col,
                        topLeft = Offset(x, size.height - barH),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(6.dp.toPx()),
                    )
                }
            }
            if (targetValue != null) {
                val ty = size.height * (1f - (targetValue / maxV).coerceIn(0f, 1f))
                drawLine(
                    color = targetColor.copy(alpha = 0.7f),
                    start = Offset(0f, ty),
                    end = Offset(size.width, ty),
                    strokeWidth = 1.5.dp.toPx(),
                )
            }
        }
        if (labels.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                labels.forEach { l ->
                    Text(l, style = MaterialTheme.typography.labelSmall, color = labelColor)
                }
            }
        }
    }
}

/**
 * Celebratory confetti / spark particle burst for PRs, level-ups, and workout completion!
 */
@Composable
fun ConfettiBurstOverlay(
    triggerKey: Int,
    modifier: Modifier = Modifier.fillMaxSize(),
) {
    if (triggerKey == 0) return
    val colors = listOf(
        ForgeTheme.colors.lime,
        ForgeTheme.colors.pullCyan,
        ForgeTheme.colors.pushOrange,
        ForgeTheme.colors.gold,
        ForgeTheme.colors.legsViolet,
        Color.White,
    )
    val particles = remember(triggerKey) {
        val rng = Random(triggerKey * 997 + 13)
        List(58) {
            val angle = rng.nextDouble(0.0, 2 * PI).toFloat()
            val speed = rng.nextFloat() * 0.75f + 0.25f
            Triple(
                Offset(cos(angle) * speed, sin(angle) * speed - 0.55f),
                colors[rng.nextInt(colors.size)],
                rng.nextFloat() * 8f + 5f,
            )
        }
    }
    val progress = remember(triggerKey) { Animatable(0f) }
    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(1750, easing = LinearEasing))
    }
    if (progress.value >= 1f) return

    Canvas(modifier = modifier) {
        val origin = Offset(size.width * 0.5f, size.height * 0.28f)
        val t = progress.value
        val alpha = (1f - t * t).coerceIn(0f, 1f)
        val radius = size.minDimension * 0.78f
        particles.forEachIndexed { idx, (vel, col, sz) ->
            val gravity = t * t * size.height * 0.52f
            val px = origin.x + vel.x * radius * t
            val py = origin.y + vel.y * radius * t + gravity
            rotate(degrees = t * (if (idx % 2 == 0) 420f else -360f), pivot = Offset(px, py)) {
                drawRoundRect(
                    color = col.copy(alpha = alpha),
                    topLeft = Offset(px - sz, py - sz * 0.55f),
                    size = Size(sz * 2f, sz * 1.1f),
                    cornerRadius = CornerRadius(2.dp.toPx()),
                )
            }
        }
    }
}

@Composable
fun XpLevelBar(
    level: Int,
    rankTitle: String,
    xp: Int,
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val animProg by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "xp_bar",
    )
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(ForgeTheme.colors.lime),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "$level",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = ForgeTheme.colors.onLime,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = rankTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = ForgeTheme.colors.textPrimary,
                )
            }
            Text(
                text = "$xp XP",
                style = MaterialTheme.typography.labelMedium,
                color = ForgeTheme.colors.lime,
            )
        }
        Spacer(Modifier.height(7.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(ForgeTheme.colors.surfaceHighlight)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animProg.coerceAtLeast(0.03f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            listOf(ForgeTheme.colors.lime, ForgeTheme.colors.pullCyan)
                        )
                    )
            )
        }
    }
}

@Composable
fun NoRippleClickableBox(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier.clickable(
            indication = null,
            interactionSource = remember { MutableInteractionSource() },
            onClick = onClick,
        ),
        contentAlignment = Alignment.Center,
    ) { content() }
}
