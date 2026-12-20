package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.HabitEntity
import com.example.data.HabitFrequency
import com.example.data.HabitRepository
import com.example.data.HydrationSettings
import com.example.data.WaterLogEntity
import com.example.data.WaterPreferences
import com.example.domain.DayKey
import com.example.domain.HabitAnalytics
import com.example.domain.HabitTodayItem
import com.example.domain.InsightsSnapshot
import com.example.notifications.WaterNotificationHelper
import com.example.notifications.WaterReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CadenceUiState(
    val todayEpochDay: Long = DayKey.today(),
    val selectedDay: Long = DayKey.today(),
    val habitsToday: List<HabitTodayItem> = emptyList(),
    val dailyHabits: List<HabitTodayItem> = emptyList(),
    val weeklyHabits: List<HabitTodayItem> = emptyList(),
    val todayWaterMl: Int = 0,
    val todayWaterLogs: List<WaterLogEntity> = emptyList(),
    val hydrationSettings: HydrationSettings = HydrationSettings(),
    val insights: InsightsSnapshot? = null,
    val isLoaded: Boolean = false
) {
    val waterProgress: Float
        get() = if (hydrationSettings.dailyGoalMl <= 0) 0f
        else (todayWaterMl.toFloat() / hydrationSettings.dailyGoalMl.toFloat()).coerceIn(0f, 1.5f)

    val waterRemainingMl: Int
        get() = (hydrationSettings.dailyGoalMl - todayWaterMl).coerceAtLeast(0)

    val completedTodayCount: Int
        get() = dailyHabits.count { it.isCompletedToday } +
            (if (hydrationSettings.includeWaterInHeatmap && todayWaterMl >= hydrationSettings.dailyGoalMl) 1 else 0)

    val totalScheduledTodayCount: Int
        get() = dailyHabits.size + (if (hydrationSettings.includeWaterInHeatmap) 1 else 0)
}

class CadenceViewModel(
    private val repository: HabitRepository,
    private val waterPreferences: WaterPreferences
) : ViewModel() {

    private val todayEpochDay: Long = DayKey.today()
    private val yearWindowStart: Long = DayKey.startOfWeek(todayEpochDay) - 53L * 7L
    private val _selectedDay = MutableStateFlow(todayEpochDay)

    val uiState: StateFlow<CadenceUiState> = combine(
        repository.observeActiveHabits(),
        repository.observeHabitLogsSince(yearWindowStart),
        repository.observeWaterLogsSince(yearWindowStart),
        waterPreferences.settings,
        _selectedDay
    ) { habits, habitLogs, waterLogs, hydrationSettings, selectedDay ->
        val todayItems = HabitAnalytics.buildTodayItems(habits, habitLogs, selectedDay)
        val daily = todayItems.filter { it.frequency == HabitFrequency.DAILY }
        val weekly = todayItems.filter { it.frequency == HabitFrequency.WEEKLY }
        val selectedWaterLogs = waterLogs
            .filter { it.epochDay == selectedDay }
            .sortedByDescending { it.timestampMillis }
        val selectedWaterTotal = selectedWaterLogs.sumOf { it.amountMl }
        val insights = HabitAnalytics.buildInsights(
            habits = habits,
            habitLogs = habitLogs,
            waterLogs = waterLogs,
            hydrationSettings = hydrationSettings,
            today = todayEpochDay
        )

        CadenceUiState(
            todayEpochDay = todayEpochDay,
            selectedDay = selectedDay,
            habitsToday = todayItems,
            dailyHabits = daily,
            weeklyHabits = weekly,
            todayWaterMl = selectedWaterTotal,
            todayWaterLogs = selectedWaterLogs,
            hydrationSettings = hydrationSettings,
            insights = insights,
            isLoaded = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = CadenceUiState(todayEpochDay = todayEpochDay, selectedDay = todayEpochDay)
    )

    fun selectDay(epochDay: Long) {
        if (epochDay <= todayEpochDay) {
            _selectedDay.value = epochDay
        }
    }

    fun toggleHabit(habit: HabitEntity) {
        val day = _selectedDay.value
        viewModelScope.launch {
            repository.toggleOrIncrementHabit(habit, day)
        }
    }

    fun adjustHabitCount(habitId: Long, delta: Int) {
        val day = _selectedDay.value
        viewModelScope.launch {
            repository.adjustHabitCount(habitId, day, delta)
        }
    }

    fun saveHabit(
        existing: HabitEntity?,
        name: String,
        description: String,
        frequency: HabitFrequency,
        targetPerPeriod: Int,
        unitLabel: String,
        iconKey: String,
        colorKey: String
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            if (existing == null) {
                repository.addHabit(
                    name = name,
                    description = description,
                    frequency = frequency,
                    targetPerPeriod = targetPerPeriod,
                    unitLabel = unitLabel,
                    iconKey = iconKey,
                    colorKey = colorKey
                )
            } else {
                repository.updateHabit(
                    existing.copy(
                        name = name,
                        description = description,
                        frequency = frequency.name,
                        targetPerPeriod = targetPerPeriod,
                        unitLabel = unitLabel,
                        iconKey = iconKey,
                        colorKey = colorKey
                    )
                )
            }
        }
    }

    fun deleteHabit(habitId: Long) {
        viewModelScope.launch {
            repository.deleteHabit(habitId)
        }
    }

    fun addStarterHabits() {
        viewModelScope.launch {
            repository.addStarterHabits()
        }
    }

    fun logWater(amountMl: Int, label: String) {
        val day = _selectedDay.value
        viewModelScope.launch {
            repository.logWater(amountMl, label, day)
        }
    }

    fun undoLastWater() {
        val day = _selectedDay.value
        viewModelScope.launch {
            repository.undoLastWater(day)
        }
    }

    fun deleteWaterLog(logId: Long) {
        viewModelScope.launch {
            repository.deleteWaterLog(logId)
        }
    }

    fun updateWaterGoal(goalMl: Int) {
        waterPreferences.updateDailyGoal(goalMl)
    }

    fun updateIncludeWaterInHeatmap(include: Boolean) {
        waterPreferences.updateIncludeWaterInHeatmap(include)
    }

    fun updateReminders(
        context: Context,
        enabled: Boolean,
        intervalMinutes: Int = waterPreferences.settings.value.reminderIntervalMinutes,
        startHour: Int = waterPreferences.settings.value.reminderStartHour,
        endHour: Int = waterPreferences.settings.value.reminderEndHour
    ) {
        waterPreferences.updateReminders(
            enabled = enabled,
            intervalMinutes = intervalMinutes,
            startHour = startHour,
            endHour = endHour
        )
        val updated = waterPreferences.settings.value
        if (updated.remindersEnabled) {
            WaterReminderScheduler.schedule(context.applicationContext, updated)
        } else {
            WaterReminderScheduler.cancel(context.applicationContext)
        }
    }

    fun sendTestWaterNotification(context: Context) {
        val current = uiState.value
        WaterNotificationHelper.showHydrationNotification(
            context = context.applicationContext,
            currentMl = current.todayWaterMl,
            goalMl = current.hydrationSettings.dailyGoalMl
        )
    }
}
