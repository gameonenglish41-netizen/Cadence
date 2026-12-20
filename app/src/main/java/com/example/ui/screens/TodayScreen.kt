package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.HabitEntity
import com.example.domain.DayKey
import com.example.domain.HabitStyleRegistry
import com.example.domain.HabitTodayItem
import com.example.ui.CadenceUiState
import com.example.ui.components.WaterMiniGauge

@Composable
fun TodayScreen(
    state: CadenceUiState,
    onSelectDay: (Long) -> Unit,
    onToggleHabit: (HabitEntity) -> Unit,
    onAdjustHabitCount: (Long, Int) -> Unit,
    onEditHabit: (HabitEntity) -> Unit,
    onAddHabit: () -> Unit,
    onAddStarterHabits: () -> Unit,
    onQuickLogWater: (Int, String) -> Unit,
    onOpenWaterTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isToday = state.selectedDay == state.todayEpochDay
    val currentStreak = state.insights?.overallCurrentStreak ?: 0
    val bestStreak = state.insights?.overallBestStreak ?: 0

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("today_screen_list"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Editorial header + date pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isToday) DayKey.formatGreeting() else "Viewing past day",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = DayKey.formatHeaderDate(state.selectedDay),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Current streak flame pill
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = stringResource(R.string.content_desc_streak),
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${currentStreak}d",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }
        }

        // Interactive 7-day calendar strip
        item {
            WeekDayStrip(
                today = state.todayEpochDay,
                selectedDay = state.selectedDay,
                onSelectDay = onSelectDay
            )
        }

        // Today summary bento row (progress + current + best streak)
        item {
            val done = state.completedTodayCount
            val total = state.totalScheduledTodayCount.coerceAtLeast(1)
            val progress by animateFloatAsState(
                targetValue = (done.toFloat() / total.toFloat()).coerceIn(0f, 1f),
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy),
                label = "dailyProgress"
            )

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Daily rhythm",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "$done of $total goals completed",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${(progress * 100f).toInt()}%",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MiniStatPill(
                            icon = Icons.Rounded.LocalFireDepartment,
                            label = "Streak",
                            value = "$currentStreak days",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.weight(1f)
                        )
                        MiniStatPill(
                            icon = Icons.Rounded.WorkspacePremium,
                            label = "Best",
                            value = "$bestStreak days",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Integrated Water Tracker Card with quick +150 / +250 / +500 buttons
        item {
            WaterQuickCard(
                currentMl = state.todayWaterMl,
                goalMl = state.hydrationSettings.dailyGoalMl,
                remindersEnabled = state.hydrationSettings.remindersEnabled,
                onQuickLog = onQuickLogWater,
                onOpenWaterTab = onOpenWaterTab
            )
        }

        // Habits section
        if (state.habitsToday.isEmpty()) {
            item {
                EmptyHabitsCard(
                    onAddHabit = onAddHabit,
                    onAddStarterHabits = onAddStarterHabits
                )
            }
        } else {
            if (state.dailyHabits.isNotEmpty()) {
                item {
                    SectionLabel(
                        title = "Daily habits",
                        trailing = "${state.dailyHabits.count { it.isCompletedToday }}/${state.dailyHabits.size}"
                    )
                }
                items(state.dailyHabits, key = { it.habit.id }) { item ->
                    HabitRowCard(
                        item = item,
                        onToggle = { onToggleHabit(item.habit) },
                        onAdjust = { delta -> onAdjustHabitCount(item.habit.id, delta) },
                        onClick = { onEditHabit(item.habit) }
                    )
                }
            }

            if (state.weeklyHabits.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(2.dp))
                    SectionLabel(
                        title = "Weekly goals",
                        trailing = "${state.weeklyHabits.count { it.isGoalMetForPeriod }}/${state.weeklyHabits.size} met"
                    )
                }
                items(state.weeklyHabits, key = { it.habit.id }) { item ->
                    WeeklyHabitRowCard(
                        item = item,
                        onToggleToday = { onToggleHabit(item.habit) },
                        onClick = { onEditHabit(item.habit) }
                    )
                }
            }
        }
    }
}

@Composable
private fun WeekDayStrip(
    today: Long,
    selectedDay: Long,
    onSelectDay: (Long) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        for (offset in -6..0) {
            val day = today + offset
            val parts = DayKey.toDateParts(day)
            val isSelected = day == selectedDay
            val bgColor by animateColorAsState(
                targetValue = when {
                    isSelected -> MaterialTheme.colorScheme.primary
                    day == today -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    else -> MaterialTheme.colorScheme.surface
                },
                label = "dayBg"
            )
            val contentColor = when {
                isSelected -> MaterialTheme.colorScheme.onPrimary
                day == today -> MaterialTheme.colorScheme.onPrimaryContainer
                else -> MaterialTheme.colorScheme.onSurface
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelectDay(day) }
                    .testTag("day_strip_$offset"),
                shape = RoundedCornerShape(16.dp),
                color = bgColor,
                border = if (!isSelected && day != today) {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                } else null
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = DayKey.dayOfWeekInitial(day),
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor.copy(alpha = if (isSelected) 0.85f else 0.65f)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${parts.day}",
                        style = MaterialTheme.typography.titleSmall,
                        color = contentColor,
                        fontWeight = if (isSelected || day == today) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniStatPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun WaterQuickCard(
    currentMl: Int,
    goalMl: Int,
    remindersEnabled: Boolean,
    onQuickLog: (Int, String) -> Unit,
    onOpenWaterTab: () -> Unit
) {
    val remaining = (goalMl - currentMl).coerceAtLeast(0)
    val goalReached = currentMl >= goalMl

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenWaterTab() }
            .testTag("today_water_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WaterMiniGauge(currentMl = currentMl, goalMl = goalMl, diameter = 66.dp)
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.WaterDrop,
                            contentDescription = stringResource(R.string.content_desc_water_drop),
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Hydration",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (remindersEnabled) {
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = stringResource(R.string.content_desc_notifications),
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "$currentMl / $goalMl ml",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = if (goalReached) "Daily hydration goal reached!" else "$remaining ml left today",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Open water tracker",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(150 to "Sip", 250 to "Glass", 500 to "Bottle").forEach { (ml, label) ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onQuickLog(ml, label) }
                            .testTag("quick_water_$ml"),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "+$ml ml",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(title: String, trailing: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = trailing,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HabitRowCard(
    item: HabitTodayItem,
    onToggle: () -> Unit,
    onAdjust: (Int) -> Unit,
    onClick: () -> Unit
) {
    val accent = HabitStyleRegistry.colorFor(item.habit.colorKey)
    val isMulti = item.habit.targetPerPeriod > 1
    val checkScale by animateFloatAsState(
        targetValue = if (item.isCompletedToday) 1f else 0.92f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "checkScale"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("habit_card_${item.habit.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (item.isCompletedToday) {
                accent.copy(alpha = 0.08f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (item.isCompletedToday) accent.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        )
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = HabitStyleRegistry.iconFor(item.habit.iconKey),
                        contentDescription = stringResource(R.string.content_desc_habit_icon),
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.habit.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val goalText = if (isMulti) {
                            "${item.todayCount}/${item.habit.targetPerPeriod} ${item.habit.unitLabel}"
                        } else if (item.habit.description.isNotBlank()) {
                            item.habit.description
                        } else {
                            "Daily goal"
                        }
                        Text(
                            text = goalText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (item.currentStreak > 0) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "${item.currentStreak}d",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }
                }

                if (isMulti) {
                    IconButton(
                        onClick = { onAdjust(-1) },
                        enabled = item.todayCount > 0,
                        modifier = Modifier.testTag("habit_dec_${item.habit.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = stringResource(R.string.content_desc_decrement),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = { onAdjust(1) },
                        modifier = Modifier.testTag("habit_inc_${item.habit.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(if (item.isCompletedToday) accent else accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (item.isCompletedToday) Icons.Rounded.Check else Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.content_desc_increment),
                                tint = if (item.isCompletedToday) Color.White else accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { onToggle() }
                            .semantics {
                                contentDescription = if (item.isCompletedToday) {
                                    "Mark ${item.habit.name} incomplete"
                                } else {
                                    "Mark ${item.habit.name} complete"
                                }
                            }
                            .testTag("habit_toggle_${item.habit.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .scale(checkScale)
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(
                                    if (item.isCompletedToday) accent
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (item.isCompletedToday) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (isMulti) {
                Spacer(Modifier.height(8.dp))
                val progress = (item.todayCount.toFloat() / item.habit.targetPerPeriod.toFloat()).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50.dp)),
                    color = accent,
                    trackColor = MaterialTheme.colorScheme.surfaceContainer
                )
            }
        }
    }
}

@Composable
private fun WeeklyHabitRowCard(
    item: HabitTodayItem,
    onToggleToday: () -> Unit,
    onClick: () -> Unit
) {
    val accent = HabitStyleRegistry.colorFor(item.habit.colorKey)
    val target = item.habit.targetPerPeriod.coerceAtLeast(1)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("weekly_habit_card_${item.habit.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (item.isGoalMetForPeriod) accent.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        )
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = HabitStyleRegistry.iconFor(item.habit.iconKey),
                        contentDescription = stringResource(R.string.content_desc_habit_icon),
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.habit.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.weekDaysCompleted}/$target days this week • ${item.currentStreak}w streak",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onToggleToday() }
                        .testTag("weekly_toggle_${item.habit.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(
                                if (item.isCompletedToday) accent
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (item.isCompletedToday) Icons.Rounded.Check else Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.content_desc_check_habit),
                            tint = if (item.isCompletedToday) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Segmented weekly progress bars
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                repeat(target.coerceAtMost(7)) { idx ->
                    val filled = idx < item.weekDaysCompleted
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(50.dp))
                            .background(if (filled) accent else MaterialTheme.colorScheme.surfaceContainer)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyHabitsCard(
    onAddHabit: () -> Unit,
    onAddStarterHabits: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_habits),
                contentDescription = stringResource(R.string.content_desc_empty_habits),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(156.dp)
                    .clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.empty_habits_title),
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.empty_habits_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onAddHabit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("empty_create_habit_button"),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.empty_habits_cta))
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onAddStarterHabits,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("load_starter_habits_button")
            ) {
                Text("Start with 4 suggested habits")
            }
        }
    }
}
