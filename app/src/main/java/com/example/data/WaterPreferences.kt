package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class HydrationSettings(
    val dailyGoalMl: Int = DEFAULT_GOAL_ML,
    val quickCupSmallMl: Int = 150,
    val quickCupMediumMl: Int = 250,
    val quickCupLargeMl: Int = 350,
    val quickCupBottleMl: Int = 500,
    val remindersEnabled: Boolean = false,
    val reminderIntervalMinutes: Int = 90,
    val reminderStartHour: Int = 8,
    val reminderEndHour: Int = 21,
    val includeWaterInHeatmap: Boolean = true
) {
    val quickAmounts: List<Pair<Int, String>>
        get() = listOf(
            quickCupSmallMl to "Sip",
            quickCupMediumMl to "Glass",
            quickCupLargeMl to "Mug",
            quickCupBottleMl to "Bottle"
        )

    companion object {
        const val DEFAULT_GOAL_ML = 2500
        const val MIN_GOAL_ML = 500
        const val MAX_GOAL_ML = 6000
        val INTERVAL_OPTIONS_MINUTES = listOf(30, 60, 90, 120, 180)
    }
}

class WaterPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<HydrationSettings> = _settings.asStateFlow()

    private fun readSettings(): HydrationSettings = HydrationSettings(
        dailyGoalMl = prefs.getInt(KEY_DAILY_GOAL, HydrationSettings.DEFAULT_GOAL_ML)
            .coerceIn(HydrationSettings.MIN_GOAL_ML, HydrationSettings.MAX_GOAL_ML),
        remindersEnabled = prefs.getBoolean(KEY_REMINDERS_ENABLED, false),
        reminderIntervalMinutes = prefs.getInt(KEY_INTERVAL_MINUTES, 90).coerceIn(15, 360),
        reminderStartHour = prefs.getInt(KEY_START_HOUR, 8).coerceIn(0, 22),
        reminderEndHour = prefs.getInt(KEY_END_HOUR, 21).coerceIn(1, 23),
        includeWaterInHeatmap = prefs.getBoolean(KEY_INCLUDE_IN_HEATMAP, true)
    )

    fun updateDailyGoal(goalMl: Int) {
        val clamped = goalMl.coerceIn(HydrationSettings.MIN_GOAL_ML, HydrationSettings.MAX_GOAL_ML)
        prefs.edit().putInt(KEY_DAILY_GOAL, clamped).apply()
        _settings.value = readSettings()
    }

    fun updateReminders(
        enabled: Boolean,
        intervalMinutes: Int = _settings.value.reminderIntervalMinutes,
        startHour: Int = _settings.value.reminderStartHour,
        endHour: Int = _settings.value.reminderEndHour
    ) {
        val safeStart = startHour.coerceIn(0, 22)
        val safeEnd = endHour.coerceIn(safeStart + 1, 23)
        prefs.edit()
            .putBoolean(KEY_REMINDERS_ENABLED, enabled)
            .putInt(KEY_INTERVAL_MINUTES, intervalMinutes.coerceIn(15, 360))
            .putInt(KEY_START_HOUR, safeStart)
            .putInt(KEY_END_HOUR, safeEnd)
            .apply()
        _settings.value = readSettings()
    }

    fun updateIncludeWaterInHeatmap(include: Boolean) {
        prefs.edit().putBoolean(KEY_INCLUDE_IN_HEATMAP, include).apply()
        _settings.value = readSettings()
    }

    companion object {
        private const val PREFS_NAME = "cadence_hydration_prefs"
        private const val KEY_DAILY_GOAL = "daily_goal_ml"
        private const val KEY_REMINDERS_ENABLED = "reminders_enabled"
        private const val KEY_INTERVAL_MINUTES = "interval_minutes"
        private const val KEY_START_HOUR = "start_hour"
        private const val KEY_END_HOUR = "end_hour"
        private const val KEY_INCLUDE_IN_HEATMAP = "include_water_in_heatmap"
    }
}
