package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.example.data.AppDatabase
import com.example.data.HabitRepository
import com.example.data.WaterPreferences
import com.example.domain.DayKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

class WaterReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(appContext)
                val prefs = WaterPreferences(appContext)
                val settings = prefs.settings.value

                if (intent.action == WaterNotificationHelper.ACTION_LOG_250) {
                    val repo = HabitRepository(db.habitDao(), db.waterDao())
                    repo.logWater(250, "Reminder Glass", DayKey.today())
                    NotificationManagerCompat.from(appContext)
                        .cancel(WaterNotificationHelper.NOTIFICATION_ID)
                } else {
                    if (!settings.remindersEnabled) return@launch
                    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                    val forceShow = intent.getBooleanExtra(EXTRA_FORCE_SHOW, false)
                    val withinWindow = hour in settings.reminderStartHour..settings.reminderEndHour
                    if (forceShow || withinWindow) {
                        val logsToday = db.waterDao().observeLogsForDay(DayKey.today()).first()
                        val totalMl = logsToday.sumOf { it.amountMl }
                        if (forceShow || totalMl < settings.dailyGoalMl) {
                            WaterNotificationHelper.showHydrationNotification(
                                context = appContext,
                                currentMl = totalMl,
                                goalMl = settings.dailyGoalMl
                            )
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_FORCE_SHOW = "extra_force_show"
    }
}
