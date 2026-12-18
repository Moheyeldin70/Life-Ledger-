package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.HabitLog
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.WarmAmberSecondary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DonutSlice(
    val label: String,
    val value: Double,
    val color: Color
)

data class HeatmapDayCell(
    val isoDate: String,
    val status: String?, // "CLEAN", "RELAPSE", or null
    val weekIndex: Int,
    val dayOfWeekRow: Int
)

/**
 * Pure helper to build a 12-week (84-day) consistency heatmap matrix ending at [endDateIso].
 */
fun buildHabitHeatmapMatrix(
    logs: List<HabitLog>,
    endDateIso: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
    weeks: Int = 12
): List<List<HeatmapDayCell>> {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val endDate = runCatching { fmt.parse(endDateIso) }.getOrNull() ?: Date()
    val byDate = logs.associateBy { it.date }
    val totalDays = weeks * 7
    val columns = mutableListOf<List<HeatmapDayCell>>()
    val baseCal = Calendar.getInstance().apply {
        time = endDate
        add(Calendar.DAY_OF_YEAR, -(totalDays - 1))
    }
    for (w in 0 until weeks) {
        val col = mutableListOf<HeatmapDayCell>()
        for (d in 0 until 7) {
            val iso = fmt.format(baseCal.time)
            col.add(
                HeatmapDayCell(
                    isoDate = iso,
                    status = byDate[iso]?.status,
                    weekIndex = w,
                    dayOfWeekRow = d
                )
            )
            baseCal.add(Calendar.DAY_OF_YEAR, 1)
        }
        columns.add(col)
    }
    return columns
}

@Composable
fun LifeScoreRing(
    score: Int?,
    activePillars: Int,
    totalPillars: Int,
    modifier: Modifier = Modifier,
    size: Dp = 92.dp,
    strokeWidth: Dp = 9.dp,
    trackColor: Color = Color.White.copy(alpha = 0.18f),
    labelColor: Color = Color.White,
    onClick: (() -> Unit)? = null
) {
    val targetFraction = if (score != null) (score / 100f).coerceIn(0f, 1f) else 0f
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "lifeScoreArc"
    )
    val ringColor = when {
        score == null -> Color.White.copy(alpha = 0.35f)
        score >= 75 -> EmeraldSuccess
        score >= 45 -> Color(0xFFFB923C)
        else -> CrimsonError
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (animatedFraction > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(ringColor, ringColor.copy(alpha = 0.78f), ringColor)
                    ),
                    startAngle = -90f,
                    sweepAngle = animatedFraction * 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = score?.toString() ?: "—",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = labelColor
            )
            Text(
                text = "$activePillars/$totalPillars",
                style = MaterialTheme.typography.labelSmall,
                color = labelColor.copy(alpha = 0.78f)
            )
        }
    }
}

@Composable
fun AnimatedProgressCapsule(
    progress: Float,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
    height: Dp = 8.dp,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 260f),
        label = "capsuleProgress"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(trackColor)
    ) {
        if (animatedProgress > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .height(height)
                    .clip(RoundedCornerShape(height / 2))
                    .background(color)
            )
        }
    }
}

@Composable
fun EnhancedBarComparisonChart(
    incomeTotal: Double,
    expenseTotal: Double,
    incomeLabel: String,
    expenseLabel: String,
    currency: String,
    modifier: Modifier = Modifier
) {
    val maxVal = maxOf(incomeTotal, expenseTotal, 1.0)
    val incomeAnim by animateFloatAsState(
        targetValue = (incomeTotal / maxVal).toFloat().coerceIn(0f, 1f),
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "incomeBar"
    )
    val expenseAnim by animateFloatAsState(
        targetValue = (expenseTotal / maxVal).toFloat().coerceIn(0f, 1f),
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "expenseBar"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        BarMetricRow(
            label = incomeLabel,
            valueText = "${String.format(Locale.US, "%,.0f", incomeTotal)} $currency",
            fraction = incomeAnim,
            color = EmeraldSuccess
        )
        BarMetricRow(
            label = expenseLabel,
            valueText = "${String.format(Locale.US, "%,.0f", expenseTotal)} $currency",
            fraction = expenseAnim,
            color = CoralAccent
        )
    }
}

@Composable
private fun BarMetricRow(
    label: String,
    valueText: String,
    fraction: Float,
    color: Color
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
                Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                color = color
            )
        }
        Canvas(modifier = Modifier.fillMaxWidth().height(12.dp)) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(color = trackColor, size = size, cornerRadius = radius)
            if (fraction > 0f) {
                val barW = (size.width * fraction).coerceAtLeast(size.height)
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(color, color.copy(alpha = 0.78f))),
                    size = Size(barW, size.height),
                    cornerRadius = radius
                )
            }
        }
    }
}

@Composable
fun CategoryDonutChart(
    slices: List<DonutSlice>,
    centerLabel: String,
    centerValue: String,
    modifier: Modifier = Modifier,
    ringSize: Dp = 132.dp
) {
    val total = slices.sumOf { it.value.coerceAtLeast(0.0) }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    val sweepAnim by animateFloatAsState(
        targetValue = if (total > 0.0) 1f else 0f,
        animationSpec = tween(750, easing = FastOutSlowInEasing),
        label = "donutSweep"
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(ringSize)) {
            Canvas(modifier = Modifier.size(ringSize)) {
                val strokePx = 18.dp.toPx()
                val inset = strokePx / 2f
                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx)
                )
                if (total > 0.0) {
                    var start = -90f
                    slices.filter { it.value > 0.0 }.forEach { slice ->
                        val sweep = ((slice.value / total) * 360.0).toFloat() * sweepAnim
                        drawArc(
                            color = slice.color,
                            startAngle = start,
                            sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                        )
                        start += sweep
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = centerValue,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1
                )
                Text(
                    text = centerLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            slices.take(6).forEach { slice ->
                val pct = if (total > 0.0) (slice.value / total) * 100.0 else 0.0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(slice.color))
                        Text(
                            text = slice.label,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${String.format(Locale.US, "%.0f", pct)}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun SmoothTrendChart(
    values: List<Double>,
    lineColor: Color,
    modifier: Modifier = Modifier,
    valueFormatter: (Double) -> String = { String.format(Locale.US, "%.1f", it) }
) {
    if (values.size < 2) return
    val minV = values.minOrNull() ?: 0.0
    val maxV = values.maxOrNull() ?: 1.0
    val span = (maxV - minV).takeIf { it > 0.001 } ?: 1.0
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    val latest = values.last()

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = "Min ${valueFormatter(minV)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Latest ${valueFormatter(latest)}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = lineColor
            )
            Text(
                text = "Max ${valueFormatter(maxV)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp)
        ) {
            val padX = 14f
            val padY = 14f
            val w = size.width - padX * 2
            val h = size.height - padY * 2

            for (i in 0..2) {
                val y = padY + (h / 2f) * i
                drawLine(gridColor, Offset(padX, y), Offset(padX + w, y), strokeWidth = 1.5f)
            }

            val pts = values.mapIndexed { idx, v ->
                val x = padX + (w * idx / (values.size - 1).coerceAtLeast(1))
                val norm = ((v - minV) / span).toFloat()
                val y = padY + h - (norm * h)
                Offset(x, y)
            }

            val linePath = Path().apply {
                moveTo(pts.first().x, pts.first().y)
                for (i in 1 until pts.size) {
                    val prev = pts[i - 1]
                    val curr = pts[i]
                    val midX = (prev.x + curr.x) / 2f
                    cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                }
            }
            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(pts.last().x, padY + h)
                lineTo(pts.first().x, padY + h)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.02f)),
                    startY = padY,
                    endY = padY + h
                )
            )
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 5f, cap = StrokeCap.Round)
            )
            pts.forEachIndexed { idx, pt ->
                val isLast = idx == pts.lastIndex
                drawCircle(color = lineColor, radius = if (isLast) 9f else 5.5f, center = pt)
                if (isLast) {
                    drawCircle(color = Color.White, radius = 4f, center = pt)
                }
            }
        }
    }
}

@Composable
fun HabitCalendarHeatmap(
    logs: List<HabitLog>,
    discreteMode: Boolean,
    onToggleDate: (String, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val columns = remember(logs) { buildHabitHeatmapMatrix(logs = logs, weeks = 12) }
    val emptyColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    val scrollState = rememberScrollState()

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            columns.forEach { weekCol ->
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    weekCol.forEach { cell ->
                        val color = when (cell.status) {
                            "CLEAN" -> EmeraldSuccess
                            "RELAPSE" -> if (discreteMode) WarmAmberSecondary else CrimsonError
                            else -> emptyColor
                        }
                        Box(
                            modifier = Modifier
                                .size(19.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(color.copy(alpha = if (cell.status == null) 0.7f else 0.92f))
                                .clickable { onToggleDate(cell.isoDate, cell.status) }
                        )
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            LegendDot(color = EmeraldSuccess, label = if (discreteMode) "Target Met" else "Clean")
            LegendDot(color = if (discreteMode) WarmAmberSecondary else CrimsonError, label = if (discreteMode) "Reset" else "Reset")
            LegendDot(color = emptyColor, label = "—")
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
