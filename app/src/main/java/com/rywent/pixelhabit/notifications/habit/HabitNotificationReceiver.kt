package com.rywent.pixelhabit.notifications.habit

import android.Manifest
import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.rywent.pixelhabit.PixelHabitApplication
import com.rywent.pixelhabit.data.repository.UserRepository
import com.rywent.pixelhabit.data.utils.habitReminderTime
import com.rywent.pixelhabit.data.utils.isScheduledDay
import com.rywent.pixelhabit.data.utils.parseHabitTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class HabitNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as PixelHabitApplication
        val refresh = intent.action in setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        )
        val habitId = intent.getStringExtra("habit_id")
        if (!refresh && habitId == null) return

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (refresh) {
                    app.habitNotificationScheduler.refreshHabitReminders()
                } else if (habitId != null) {
                    deliver(app, intent, habitId)
                }
            } catch (error: Exception) {
                Log.e("HabitReminder", "Could not handle habit reminder", error)
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun deliver(app: PixelHabitApplication, intent: Intent, habitId: String) {
        val userId = UserRepository.DEFAULT_USER_ID
        val habit = app.habitRepository.getHabitByIdByUserId(habitId, userId) ?: return
        app.habitNotificationScheduler.scheduleHabitReminder(habit)

        val today = LocalDate.now()
        val time = habitReminderTime(habit.specificTime, habit.timeOfDay) ?: return
        val date = intent.getStringExtra("scheduled_date")
        if (date != null && date != today.toString()) return
        if (parseHabitTime(intent.getStringExtra("scheduled_time")) != time || !isScheduledDay(habit, today)) return
        if (!app.userRepository.getNotificationSettings(userId).first) return
        if (ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return

        app.habitNotificationManager.showHabitReminder(
            habitName = habit.name,
            habitId = habit.id,
            scheduledTime = time.toString(),
            notificationId = habit.id.hashCode()
        )
    }
}
