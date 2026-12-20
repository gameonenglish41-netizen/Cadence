package com.example.data

import com.example.domain.DayKey
import kotlinx.coroutines.flow.Flow

class HabitRepository(
    private val habitDao: HabitDao,
    private val waterDao: WaterDao
) {
    fun observeActiveHabits(): Flow<List<HabitEntity>> = habitDao.observeActiveHabits()

    fun observeHabitLogsSince(sinceEpochDay: Long): Flow<List<HabitLogEntity>> =
        habitDao.observeLogsSince(sinceEpochDay)

    fun observeWaterLogsSince(sinceEpochDay: Long): Flow<List<WaterLogEntity>> =
        waterDao.observeLogsSince(sinceEpochDay)

    suspend fun addHabit(
        name: String,
        description: String,
        frequency: HabitFrequency,
        targetPerPeriod: Int,
        unitLabel: String,
        iconKey: String,
        colorKey: String
    ): Long {
        val currentCount = habitDao.countActiveHabits()
        val habit = HabitEntity(
            name = name.trim(),
            description = description.trim(),
            frequency = frequency.name,
            targetPerPeriod = targetPerPeriod.coerceIn(1, 99),
            unitLabel = unitLabel.trim().ifEmpty { "time" },
            iconKey = iconKey,
            colorKey = colorKey,
            sortOrder = currentCount,
            createdEpochDay = DayKey.today()
        )
        return habitDao.insertHabit(habit)
    }

    suspend fun updateHabit(habit: HabitEntity) {
        habitDao.updateHabit(
            habit.copy(
                name = habit.name.trim(),
                description = habit.description.trim(),
                targetPerPeriod = habit.targetPerPeriod.coerceIn(1, 99),
                unitLabel = habit.unitLabel.trim().ifEmpty { "time" }
            )
        )
    }

    suspend fun deleteHabit(habitId: Long) {
        habitDao.deleteHabitById(habitId)
    }

    suspend fun toggleOrIncrementHabit(habit: HabitEntity, epochDay: Long) {
        val existing = habitDao.getLog(habit.id, epochDay)
        val current = existing?.count ?: 0
        val freq = HabitFrequency.fromName(habit.frequency)
        val next = when {
            freq == HabitFrequency.DAILY && habit.targetPerPeriod <= 1 ->
                if (current >= 1) 0 else 1
            freq == HabitFrequency.DAILY ->
                if (current >= habit.targetPerPeriod) 0 else current + 1
            else ->
                if (current >= 1) 0 else 1
        }
        if (next <= 0) {
            habitDao.deleteLog(habit.id, epochDay)
        } else {
            habitDao.upsertLog(
                HabitLogEntity(
                    id = existing?.id ?: 0L,
                    habitId = habit.id,
                    epochDay = epochDay,
                    count = next
                )
            )
        }
    }

    suspend fun adjustHabitCount(habitId: Long, epochDay: Long, delta: Int) {
        val existing = habitDao.getLog(habitId, epochDay)
        val next = ((existing?.count ?: 0) + delta).coerceIn(0, 999)
        if (next <= 0) {
            habitDao.deleteLog(habitId, epochDay)
        } else {
            habitDao.upsertLog(
                HabitLogEntity(
                    id = existing?.id ?: 0L,
                    habitId = habitId,
                    epochDay = epochDay,
                    count = next
                )
            )
        }
    }

    suspend fun logWater(amountMl: Int, label: String, epochDay: Long = DayKey.today()) {
        val safeMl = amountMl.coerceIn(10, 5000)
        waterDao.insertWaterLog(
            WaterLogEntity(
                epochDay = epochDay,
                amountMl = safeMl,
                label = label.trim().ifEmpty { "Water" },
                timestampMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun undoLastWater(epochDay: Long = DayKey.today()): WaterLogEntity? {
        val latest = waterDao.getLatestForDay(epochDay) ?: return null
        waterDao.deleteWaterLog(latest)
        return latest
    }

    suspend fun deleteWaterLog(logId: Long) {
        waterDao.deleteWaterLogById(logId)
    }

    /** Creates an optional starter set of real habits with zero fake past completion history. */
    suspend fun addStarterHabits() {
        val today = DayKey.today()
        val existing = habitDao.countActiveHabits()
        if (existing > 0) return
        val starters = listOf(
            HabitEntity(
                name = "Morning Stretch",
                description = "10 minutes of gentle mobility",
                frequency = HabitFrequency.DAILY.name,
                targetPerPeriod = 1,
                unitLabel = "session",
                iconKey = "sun",
                colorKey = "amber",
                sortOrder = 0,
                createdEpochDay = today
            ),
            HabitEntity(
                name = "Read 20 Pages",
                description = "Books before screens at night",
                frequency = HabitFrequency.DAILY.name,
                targetPerPeriod = 20,
                unitLabel = "pages",
                iconKey = "book",
                colorKey = "indigo",
                sortOrder = 1,
                createdEpochDay = today
            ),
            HabitEntity(
                name = "Mindful Breathing",
                description = "Reset focus for 5 calm minutes",
                frequency = HabitFrequency.DAILY.name,
                targetPerPeriod = 1,
                unitLabel = "session",
                iconKey = "leaf",
                colorKey = "emerald",
                sortOrder = 2,
                createdEpochDay = today
            ),
            HabitEntity(
                name = "Strength or Run",
                description = "Move your body four times a week",
                frequency = HabitFrequency.WEEKLY.name,
                targetPerPeriod = 4,
                unitLabel = "workouts",
                iconKey = "fitness",
                colorKey = "coral",
                sortOrder = 3,
                createdEpochDay = today
            )
        )
        habitDao.insertHabits(starters)
    }
}
