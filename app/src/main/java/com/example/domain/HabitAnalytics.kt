package com.example.domain

import com.example.data.HabitEntity
import com.example.data.HabitFrequency
import com.example.data.HabitLogEntity
import com.example.data.HydrationSettings
import com.example.data.WaterLogEntity

data class HabitTodayItem(
    val habit: HabitEntity,
    val frequency: HabitFrequency,
    val todayCount: Int,
    val weekCount: Int,
    val weekDaysCompleted: Int,
    val isCompletedToday: Boolean,
    val isGoalMetForPeriod: Boolean,
    val currentStreak: Int,
    val bestStreak: Int,
    val completionRate30d: Float
)

data class HeatmapDayCell(
    val epochDay: Long,
    val completedCount: Int,
    val totalScheduled: Int,
    val waterMl: Int,
    val waterGoalMet: Boolean,
    val level: Int, // 0..4 GitHub intensity level
    val isFuture: Boolean,
    val isToday: Boolean
)

data class HeatmapWeekColumn(
    val weekStartEpochDay: Long,
    val monthLabel: String?,
    val days: List<HeatmapDayCell>
)

data class TrendPoint(
    val label: String,
    val subLabel: String,
    val rate: Float, // 0f..1f
    val completedCount: Int,
    val totalCount: Int
)

data class WaterDaySummary(
    val epochDay: Long,
    val label: String,
    val totalMl: Int,
    val goalMl: Int
) {
    val progress: Float
        get() = if (goalMl <= 0) 0f else (totalMl.toFloat() / goalMl.toFloat()).coerceIn(0f, 1.25f)
    val goalMet: Boolean
        get() = totalMl >= goalMl
}

data class InsightsSnapshot(
    val overallCurrentStreak: Int,
    val overallBestStreak: Int,
    val activeDaysYear: Int,
    val totalCompletionsYear: Int,
    val completionRate7d: Float,
    val completionRate30d: Float,
    val completionRateYear: Float,
    val heatmapWeeks: List<HeatmapWeekColumn>,
    val dailyTrend14d: List<TrendPoint>,
    val weeklyTrend12w: List<TrendPoint>,
    val hydrationStreak: Int,
    val hydrationBestStreak: Int,
    val hydrationAvg7dMl: Int,
    val hydrationDaysMetYear: Int,
    val waterLast7Days: List<WaterDaySummary>,
    val habitBreakdown: List<HabitTodayItem>
)

object HabitAnalytics {

    fun buildTodayItems(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        selectedDay: Long
    ): List<HabitTodayItem> {
        val logMap = buildLogMap(logs)
        val weekStart = DayKey.startOfWeek(selectedDay)
        val weekEnd = weekStart + 6

        return habits.map { habit ->
            val freq = HabitFrequency.fromName(habit.frequency)
            val habitLogs = logMap[habit.id].orEmpty()
            val todayCount = habitLogs[selectedDay] ?: 0
            var weekDaysDone = 0
            var weekTotal = 0
            for (d in weekStart..weekEnd) {
                val c = habitLogs[d] ?: 0
                if (c > 0) weekDaysDone++
                weekTotal += c
            }

            val isCompletedToday = if (freq == HabitFrequency.DAILY) {
                todayCount >= habit.targetPerPeriod
            } else {
                todayCount > 0
            }
            val isGoalMetForPeriod = if (freq == HabitFrequency.DAILY) {
                todayCount >= habit.targetPerPeriod
            } else {
                weekDaysDone >= habit.targetPerPeriod
            }

            val (curStreak, bestStreak) = if (freq == HabitFrequency.DAILY) {
                computeDailyHabitStreaks(habit, habitLogs, selectedDay)
            } else {
                computeWeeklyHabitStreaks(habit, habitLogs, selectedDay)
            }

            val rate30d = computeHabit30DayRate(habit, habitLogs, selectedDay)

            HabitTodayItem(
                habit = habit,
                frequency = freq,
                todayCount = todayCount,
                weekCount = weekTotal,
                weekDaysCompleted = weekDaysDone,
                isCompletedToday = isCompletedToday,
                isGoalMetForPeriod = isGoalMetForPeriod,
                currentStreak = curStreak,
                bestStreak = bestStreak,
                completionRate30d = rate30d
            )
        }
    }

    fun buildInsights(
        habits: List<HabitEntity>,
        habitLogs: List<HabitLogEntity>,
        waterLogs: List<WaterLogEntity>,
        hydrationSettings: HydrationSettings,
        today: Long
    ): InsightsSnapshot {
        val todayItems = buildTodayItems(habits, habitLogs, today)
        val logMap = buildLogMap(habitLogs)
        val waterByDay = waterLogs.groupBy { it.epochDay }
            .mapValues { (_, list) -> list.sumOf { it.amountMl } }

        val dailyHabits = habits.filter { HabitFrequency.fromName(it.frequency) == HabitFrequency.DAILY }
        val weeklyHabits = habits.filter { HabitFrequency.fromName(it.frequency) == HabitFrequency.WEEKLY }
        val goalMl = hydrationSettings.dailyGoalMl
        val includeWater = hydrationSettings.includeWaterInHeatmap

        // Build 53-week GitHub-style calendar grid ending with the current week
        val currentWeekStart = DayKey.startOfWeek(today)
        val gridStart = currentWeekStart - (52L * 7L)
        val weeks = ArrayList<HeatmapWeekColumn>(53)
        var lastMonthSeen = -1
        var activeDaysYear = 0
        var totalCompletionsYear = 0
        var hydrationDaysMetYear = 0

        for (w in 0..52) {
            val wStart = gridStart + w * 7L
            val firstDayParts = DayKey.toDateParts(wStart)
            val monthLabel = if (firstDayParts.month != lastMonthSeen) {
                lastMonthSeen = firstDayParts.month
                firstDayParts.monthShort
            } else {
                null
            }

            val cells = (0..6).map { offset ->
                val day = wStart + offset
                val isFuture = day > today
                val waterMl = waterByDay[day] ?: 0
                val waterGoalMet = waterMl >= goalMl
                if (!isFuture && waterGoalMet) hydrationDaysMetYear++

                var completed = 0
                var scheduled = 0
                if (!isFuture) {
                    dailyHabits.forEach { habit ->
                        scheduled++
                        val c = logMap[habit.id]?.get(day) ?: 0
                        if (c >= habit.targetPerPeriod) completed++
                    }
                    // Weekly habits count toward daily cell if user logged activity that day
                    weeklyHabits.forEach { habit ->
                        val c = logMap[habit.id]?.get(day) ?: 0
                        if (c > 0) {
                            scheduled++
                            completed++
                        }
                    }
                    if (includeWater) {
                        scheduled++
                        if (waterGoalMet) completed++
                    }
                    if (completed > 0) {
                        activeDaysYear++
                        totalCompletionsYear += completed
                    }
                }

                val level = when {
                    isFuture -> 0
                    completed == 0 && (waterMl > 0 && includeWater) -> {
                        if (waterMl >= (goalMl * 0.5f)) 1 else 0
                    }
                    completed == 0 -> 0
                    scheduled <= 1 -> 4
                    else -> {
                        val ratio = completed.toFloat() / scheduled.toFloat()
                        when {
                            ratio >= 0.99f -> 4
                            ratio >= 0.70f -> 3
                            ratio >= 0.40f -> 2
                            else -> 1
                        }
                    }
                }

                HeatmapDayCell(
                    epochDay = day,
                    completedCount = completed,
                    totalScheduled = scheduled,
                    waterMl = waterMl,
                    waterGoalMet = waterGoalMet,
                    level = level,
                    isFuture = isFuture,
                    isToday = day == today
                )
            }
            weeks.add(HeatmapWeekColumn(wStart, monthLabel, cells))
        }

        // Day activity predicate for overall streak: at least 1 scheduled habit completed (or water goal met if included)
        val allCellsByDay = weeks.flatMap { it.days }.associateBy { it.epochDay }
        val activeDayPredicate: (Long) -> Boolean = { d ->
            val cell = allCellsByDay[d]
            cell != null && !cell.isFuture && cell.completedCount > 0
        }
        val (overallCurrentStreak, overallBestStreak) = computeStreak(
            startDay = gridStart,
            today = today,
            isActive = activeDayPredicate
        )

        val (hydrationStreak, hydrationBestStreak) = computeStreak(
            startDay = gridStart,
            today = today,
            isActive = { d -> (waterByDay[d] ?: 0) >= goalMl }
        )

        // Completion rates
        val rate7d = computeOverallRate(dailyHabits, logMap, waterByDay, goalMl, includeWater, today - 6, today)
        val rate30d = computeOverallRate(dailyHabits, logMap, waterByDay, goalMl, includeWater, today - 29, today)
        val earliestHabitDay = habits.minOfOrNull { it.createdEpochDay } ?: today
        val yearRateStart = maxOf(gridStart, minOf(earliestHabitDay, today))
        val rateYear = computeOverallRate(dailyHabits, logMap, waterByDay, goalMl, includeWater, yearRateStart, today)

        // Daily trend (last 14 days)
        val dailyTrend14d = (today - 13..today).map { d ->
            val parts = DayKey.toDateParts(d)
            val (done, total) = dayCompletionPair(dailyHabits, logMap, waterByDay, goalMl, includeWater, d)
            val rate = if (total == 0) 0f else (done.toFloat() / total.toFloat()).coerceIn(0f, 1f)
            TrendPoint(
                label = DayKey.dayOfWeekInitial(d),
                subLabel = "${parts.monthShort} ${parts.day}",
                rate = rate,
                completedCount = done,
                totalCount = total
            )
        }

        // Weekly trend (last 12 weeks)
        val weeklyTrend12w = (11 downTo 0).map { weeksAgo ->
            val ws = currentWeekStart - weeksAgo * 7L
            val we = minOf(ws + 6L, today)
            var doneSum = 0
            var totalSum = 0
            for (d in ws..we) {
                val (done, total) = dayCompletionPair(dailyHabits, logMap, waterByDay, goalMl, includeWater, d)
                doneSum += done
                totalSum += total
            }
            val wsParts = DayKey.toDateParts(ws)
            TrendPoint(
                label = "${wsParts.monthShort} ${wsParts.day}",
                subLabel = "Week of ${wsParts.formatShort()}",
                rate = if (totalSum == 0) 0f else (doneSum.toFloat() / totalSum.toFloat()).coerceIn(0f, 1f),
                completedCount = doneSum,
                totalCount = totalSum
            )
        }

        val waterLast7 = (today - 6..today).map { d ->
            val total = waterByDay[d] ?: 0
            WaterDaySummary(
                epochDay = d,
                label = DayKey.dayOfWeekShort(d),
                totalMl = total,
                goalMl = goalMl
            )
        }
        val avg7dMl = (waterLast7.sumOf { it.totalMl } / 7f).toInt()

        return InsightsSnapshot(
            overallCurrentStreak = overallCurrentStreak,
            overallBestStreak = overallBestStreak,
            activeDaysYear = activeDaysYear,
            totalCompletionsYear = totalCompletionsYear,
            completionRate7d = rate7d,
            completionRate30d = rate30d,
            completionRateYear = rateYear,
            heatmapWeeks = weeks,
            dailyTrend14d = dailyTrend14d,
            weeklyTrend12w = weeklyTrend12w,
            hydrationStreak = hydrationStreak,
            hydrationBestStreak = hydrationBestStreak,
            hydrationAvg7dMl = avg7dMl,
            hydrationDaysMetYear = hydrationDaysMetYear,
            waterLast7Days = waterLast7,
            habitBreakdown = todayItems
        )
    }

    private fun buildLogMap(logs: List<HabitLogEntity>): Map<Long, Map<Long, Int>> {
        val map = HashMap<Long, HashMap<Long, Int>>()
        for (log in logs) {
            val inner = map.getOrPut(log.habitId) { HashMap() }
            inner[log.epochDay] = log.count
        }
        return map
    }

    private fun computeDailyHabitStreaks(
        habit: HabitEntity,
        habitLogs: Map<Long, Int>,
        today: Long
    ): Pair<Int, Int> {
        val earliest = minOf(habit.createdEpochDay, habitLogs.keys.minOrNull() ?: today)
        return computeStreak(
            startDay = maxOf(earliest, today - 370),
            today = today,
            isActive = { d -> (habitLogs[d] ?: 0) >= habit.targetPerPeriod }
        )
    }

    private fun computeWeeklyHabitStreaks(
        habit: HabitEntity,
        habitLogs: Map<Long, Int>,
        today: Long
    ): Pair<Int, Int> {
        val currentWeekStart = DayKey.startOfWeek(today)
        val startWeek = currentWeekStart - 52L * 7L
        val weekMet: (Long) -> Boolean = { ws ->
            var daysDone = 0
            for (d in ws..ws + 6) {
                if ((habitLogs[d] ?: 0) > 0) daysDone++
            }
            daysDone >= habit.targetPerPeriod
        }

        var best = 0
        var run = 0
        var ws = startWeek
        while (ws <= currentWeekStart) {
            if (weekMet(ws)) {
                run++
                if (run > best) best = run
            } else {
                run = 0
            }
            ws += 7L
        }

        var current = 0
        var cursor = if (weekMet(currentWeekStart)) currentWeekStart else currentWeekStart - 7L
        while (cursor >= startWeek && weekMet(cursor)) {
            current++
            cursor -= 7L
        }
        return current to best
    }

    private fun computeStreak(
        startDay: Long,
        today: Long,
        isActive: (Long) -> Boolean
    ): Pair<Int, Int> {
        var best = 0
        var running = 0
        for (d in startDay..today) {
            if (isActive(d)) {
                running++
                if (running > best) best = running
            } else {
                running = 0
            }
        }
        var current = 0
        var cursor = if (isActive(today)) today else today - 1
        while (cursor >= startDay && isActive(cursor)) {
            current++
            cursor--
        }
        return current to best
    }

    private fun computeHabit30DayRate(
        habit: HabitEntity,
        habitLogs: Map<Long, Int>,
        today: Long
    ): Float {
        val freq = HabitFrequency.fromName(habit.frequency)
        val start = maxOf(habit.createdEpochDay, today - 29)
        if (freq == HabitFrequency.DAILY) {
            val totalDays = (today - start + 1).coerceAtLeast(1)
            var met = 0
            for (d in start..today) {
                if ((habitLogs[d] ?: 0) >= habit.targetPerPeriod) met++
            }
            return (met.toFloat() / totalDays.toFloat()).coerceIn(0f, 1f)
        } else {
            val weeksCount = (((today - start + 1) / 7f).coerceAtLeast(1f)).toInt()
            var totalTarget = 0
            var totalDone = 0
            val curWs = DayKey.startOfWeek(today)
            for (i in 0 until weeksCount) {
                val ws = curWs - i * 7L
                var weekDone = 0
                for (d in ws..minOf(ws + 6L, today)) {
                    if ((habitLogs[d] ?: 0) > 0) weekDone++
                }
                totalDone += weekDone.coerceAtMost(habit.targetPerPeriod)
                totalTarget += habit.targetPerPeriod
            }
            return if (totalTarget == 0) 0f else (totalDone.toFloat() / totalTarget.toFloat()).coerceIn(0f, 1f)
        }
    }

    private fun dayCompletionPair(
        dailyHabits: List<HabitEntity>,
        logMap: Map<Long, Map<Long, Int>>,
        waterByDay: Map<Long, Int>,
        goalMl: Int,
        includeWater: Boolean,
        day: Long
    ): Pair<Int, Int> {
        var done = 0
        var total = 0
        for (habit in dailyHabits) {
            if (day >= habit.createdEpochDay) {
                total++
                if ((logMap[habit.id]?.get(day) ?: 0) >= habit.targetPerPeriod) done++
            }
        }
        if (includeWater) {
            total++
            if ((waterByDay[day] ?: 0) >= goalMl) done++
        }
        return done to total
    }

    private fun computeOverallRate(
        dailyHabits: List<HabitEntity>,
        logMap: Map<Long, Map<Long, Int>>,
        waterByDay: Map<Long, Int>,
        goalMl: Int,
        includeWater: Boolean,
        startDay: Long,
        endDay: Long
    ): Float {
        if (endDay < startDay) return 0f
        var doneSum = 0
        var totalSum = 0
        for (d in startDay..endDay) {
            val (done, total) = dayCompletionPair(dailyHabits, logMap, waterByDay, goalMl, includeWater, d)
            doneSum += done
            totalSum += total
        }
        return if (totalSum == 0) 0f else (doneSum.toFloat() / totalSum.toFloat()).coerceIn(0f, 1f)
    }
}
