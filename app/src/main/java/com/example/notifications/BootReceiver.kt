package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.WaterPreferences

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val prefs = WaterPreferences(context.applicationContext)
            val settings = prefs.settings.value
            if (settings.remindersEnabled) {
                WaterReminderScheduler.schedule(context.applicationContext, settings)
            }
        }
    }
}
