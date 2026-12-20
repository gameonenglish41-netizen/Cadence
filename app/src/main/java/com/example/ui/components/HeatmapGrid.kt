package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.DayKey
import com.example.domain.HeatmapDayCell
import com.example.domain.HeatmapWeekColumn
import com.example.ui.theme.LocalCadenceExtras

/**
 * Full-year GitHub-style 53-week x 7-day contribution heatmap with month labels,
 * weekday axis, auto-scroll to current week, and tap-to-inspect day details.
 */
@Composable
fun ContributionHeatmap(
    weeks: List<HeatmapWeekColumn>,
    onJumpToDay: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = LocalCadenceExtras.current
    val levels = extras.heatmapLevels
    val scrollState = rememberScrollState()
    var selectedCell by remember { mutableStateOf<HeatmapDayCell?>(null) }

    // Scroll to the rightmost (most recent) week on first render
    LaunchedEffect(weeks.size) {
        if (weeks.isNotEmpty()) {
            scrollState.scrollTo(scrollState.maxValue)
        }
    }

    val cellSize = 13.dp
    val cellGap = 3.dp
    val stepWidth = cellSize + cellGap

    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            // Sticky weekday initials axis
            Column(
                modifier = Modifier
                    .padding(top = 20.dp, end = 6.dp),
                verticalArrangement = Arrangement.spacedBy(cellGap)
            ) {
                listOf("M", "", "W", "", "F", "", "S").forEach { label ->
                    Box(
                        modifier = Modifier.height(cellSize),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Horizontally scrollable 53-week grid
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(scrollState)
                    .testTag("year_heatmap_scroll"),
                horizontalArrangement = Arrangement.spacedBy(cellGap)
            ) {
                weeks.forEach { week ->
                    Column(
                        verticalArrangement = Arrangement.spacedBy(cellGap),
                        horizontalAlignment = Alignment.Start
                    ) {
                        // Month header
                        Box(
                            modifier = Modifier
                                .width(cellSize)
                                .height(16.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (week.monthLabel != null) {
                                Text(
                                    text = week.monthLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    softWrap = false,
                                    maxLines = 1,
                                    modifier = Modifier.width(stepWidth * 3)
                                )
                            }
                        }

                        // 7 day squares
                        week.days.forEach { cell ->
                            val fillColor = if (cell.isFuture) {
                                Color.Transparent
                            } else {
                                levels[cell.level.coerceIn(0, 4)]
                            }
                            val isSelected = selectedCell?.epochDay == cell.epochDay
                            val borderColor = when {
                                isSelected -> MaterialTheme.colorScheme.onSurface
                                cell.isToday -> MaterialTheme.colorScheme.primary
                                cell.isFuture -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                                else -> Color.Transparent
                            }
                            val borderWidth = if (isSelected || cell.isToday) 1.5.dp else 1.dp

                            Box(
                                modifier = Modifier
                                    .size(cellSize)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(fillColor)
                                    .then(
                                        if (borderColor != Color.Transparent) {
                                            Modifier.border(
                                                width = borderWidth,
                                                color = borderColor,
                                                shape = RoundedCornerShape(3.dp)
                                            )
                                        } else Modifier
                                    )
                                    .clickable(enabled = !cell.isFuture) {
                                        selectedCell = if (isSelected) null else cell
                                    }
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Legend row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Tap any day to inspect",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "Less",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 3.dp)
                )
                levels.forEach { color ->
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(2.5.dp))
                            .background(color)
                    )
                }
                Text(
                    text = "More",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 3.dp)
                )
            }
        }

        // Selected day inspector strip
        AnimatedVisibility(visible = selectedCell != null) {
            val cell = selectedCell ?: return@AnimatedVisibility
            val dateParts = DayKey.toDateParts(cell.epochDay)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${DayKey.dayOfWeekShort(cell.epochDay)}, ${dateParts.formatLong()}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${cell.completedCount}/${cell.totalScheduled} completed",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.WaterDrop,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(2.dp))
                                Text(
                                    text = "${cell.waterMl} ml",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                    TextButton(
                        onClick = { onJumpToDay(cell.epochDay) },
                        modifier = Modifier.testTag("heatmap_jump_day_button")
                    ) {
                        Text("Open day")
                    }
                }
            }
        }
    }
}
