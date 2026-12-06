package com.rywent.pixelhabit.notifications.motivation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.rywent.pixelhabit.PixelHabitApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MotivationNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as PixelHabitApplication
        val refresh = when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> true
            else -> false
        }
        val notificationId = intent.getIntExtra("notification_id", 0)
        val slot = MotivationTimeSlot.entries.firstOrNull { it.notificationId == notificationId }
        if (!refresh && slot == null) return

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (refresh) {
                    app.motivationNotificationScheduler.refreshNotifications()
                } else if (slot != null) {
                    val scheduledDate = intent.getStringExtra("scheduled_date")
                    if (app.motivationNotificationScheduler.onAlarm(slot, scheduledDate)) {
                        app.motivationNotificationManager.showMotivationNotification(slot.messagePeriod, slot.notificationId)
                    }
                }
            } catch (error: Exception) {
                Log.e("MotivationReminder", "Could not handle motivation reminder", error)
            } finally {
                pending.finish()
            }
        }
    }
}
