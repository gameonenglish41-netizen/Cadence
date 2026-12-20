package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.TrendPoint
import com.example.domain.WaterDaySummary
import com.example.ui.theme.WaterBright
import com.example.ui.theme.WaterDeep
import com.example.ui.theme.WaterMid

/**
 * Smooth area-line completion rate trend chart drawn on Compose Canvas.
 */
@Composable
fun CompletionTrendChart(
    points: List<TrendPoint>,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return

    var selectedIndex by remember(points) { mutableIntStateOf(points.lastIndex) }
    val selected = points.getOrNull(selectedIndex) ?: points.last()
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val surfaceColor = MaterialTheme.colorScheme.surface

    Column(modifier = modifier.fillMaxWidth()) {
        // Highlighted point callout
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text(
                    text = selected.subLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${(selected.rate * 100f).toInt()}%",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = accentColor
                )
            }
            Text(
                text = "${selected.completedCount} / ${selected.totalCount} completed",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(10.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .semantics {
                    contentDescription = "Completion rate trend chart ending at ${(selected.rate * 100f).toInt()} percent"
                }
        ) {
            val topPad = 12.dp.toPx()
            val bottomPad = 12.dp.toPx()
            val leftPad = 6.dp.toPx()
            val rightPad = 6.dp.toPx()
            val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
            val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

            // Reference horizontal lines: 100%, 50%, 0%
            val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
            listOf(0f, 0.5f, 1f).forEach { frac ->
                val y = topPad + chartH * (1f - frac)
                drawLine(
                    color = gridColor,
                    start = Offset(leftPad, y),
                    end = Offset(size.width - rightPad, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = if (frac == 0f) null else dash
                )
            }

            val stepX = if (points.size > 1) chartW / (points.size - 1) else 0f
            val coords = points.mapIndexed { idx, p ->
                val x = leftPad + idx * stepX
                val y = topPad + chartH * (1f - p.rate.coerceIn(0f, 1f))
                Offset(x, y)
            }

            // Smooth cubic line path
            val linePath = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                for (i in 0 until coords.lastIndex) {
                    val p0 = coords[i]
                    val p1 = coords[i + 1]
                    val cx = (p0.x + p1.x) / 2f
                    cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                }
            }

            // Gradient fill under the line
            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(coords.last().x, topPad + chartH)
                lineTo(coords.first().x, topPad + chartH)
                close()
            }
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(accentColor.copy(alpha = 0.28f), accentColor.copy(alpha = 0.02f)),
                    startY = topPad,
                    endY = topPad + chartH
                )
            )

            drawPath(
                path = linePath,
                color = accentColor,
                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Data dots
            coords.forEachIndexed { idx, pt ->
                val isSel = idx == selectedIndex
                if (isSel) {
                    drawCircle(
                        color = accentColor.copy(alpha = 0.2f),
                        radius = 10.dp.toPx(),
                        center = pt
                    )
                }
                drawCircle(
                    color = if (isSel) accentColor else surfaceColor,
                    radius = if (isSel) 5.dp.toPx() else 3.2.dp.toPx(),
                    center = pt
                )
                drawCircle(
                    color = accentColor,
                    radius = if (isSel) 5.dp.toPx() else 3.2.dp.toPx(),
                    center = pt,
                    style = Stroke(width = 1.8.dp.toPx())
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // Selectable axis labels (even spacing)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val labelIndices = if (points.size <= 7) {
                points.indices.toList()
            } else {
                listOf(0, points.size / 4, points.size / 2, (points.size * 3) / 4, points.lastIndex).distinct()
            }
            labelIndices.forEach { idx ->
                val pt = points[idx]
                val active = idx == selectedIndex
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (active) accentColor.copy(alpha = 0.14f) else Color.Transparent,
                    modifier = Modifier.clickable { selectedIndex = idx }
                ) {
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

/**
 * 7-day hydration intake bar chart with a dashed daily goal target line.
 */
@Composable
fun WaterWeekBarChart(
    days: List<WaterDaySummary>,
    modifier: Modifier = Modifier
) {
    if (days.isEmpty()) return
    val goalLineColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
    val trackColor = MaterialTheme.colorScheme.surfaceContainer

    val maxVal = maxOf(days.maxOfOrNull { it.goalMl } ?: 2500, days.maxOfOrNull { it.totalMl } ?: 2500)
        .coerceAtLeast(1)

    Column(modifier = modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Goal dashed line positioned across the bars
            val goalFrac = ((days.first().goalMl.toFloat() / maxVal.toFloat()).coerceIn(0.1f, 1f))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            ) {
                val y = size.height * (1f - goalFrac)
                drawLine(
                    color = goalLineColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                days.forEach { day ->
                    val fillFrac = (day.totalMl.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier = Modifier.weight(1f)
                    ) {
                        Canvas(
                            modifier = Modifier
                                .width(22.dp)
                                .height(104.dp)
                                .semantics {
                                    contentDescription = "${day.label}: ${day.totalMl} milliliters"
                                }
                        ) {
                            drawRoundRect(
                                color = trackColor,
                                cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                            )
                            val barH = size.height * fillFrac
                            if (barH > 0f) {
                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        colors = if (day.goalMet) listOf(WaterBright, WaterDeep)
                                        else listOf(WaterMid.copy(alpha = 0.72f), WaterMid.copy(alpha = 0.48f)),
                                        startY = size.height - barH,
                                        endY = size.height
                                    ),
                                    topLeft = Offset(0f, size.height - barH),
                                    size = Size(size.width, barH),
                                    cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            days.forEach { day ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = day.label.take(2),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (day.goalMet) MaterialTheme.colorScheme.secondary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (day.goalMet) FontWeight.Bold else FontWeight.Medium
                    )
                    Text(
                        text = if (day.totalMl >= 1000) "%.1fL".format(day.totalMl / 1000f) else "${day.totalMl}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                    )
                }
            }
        }
    }
}
