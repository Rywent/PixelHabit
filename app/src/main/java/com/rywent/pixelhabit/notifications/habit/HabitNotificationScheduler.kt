package com.rywent.pixelhabit.notifications.habit

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import com.rywent.pixelhabit.data.local.entity.HabitEntity
import com.rywent.pixelhabit.data.repository.HabitRepository
import com.rywent.pixelhabit.data.repository.UserRepository
import com.rywent.pixelhabit.data.utils.habitReminderTime
import com.rywent.pixelhabit.data.utils.nextReminder
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.ZonedDateTime

class HabitNotificationScheduler(
    private val context: Context,
    private val habitRepository: HabitRepository,
    private val userRepository: UserRepository
) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)
    private val updates = Mutex()

    suspend fun refreshHabitReminders() = updates.withLock {
        val userId = UserRepository.DEFAULT_USER_ID
        val enabled = userRepository.getNotificationSettings(userId).first
        habitRepository.getAllHabits(userId).first().forEach { replaceReminder(it, enabled) }
    }

    suspend fun scheduleHabitReminder(habit: HabitEntity) = updates.withLock {
        val enabled = userRepository.getNotificationSettings(habit.userId).first
        val saved = habitRepository.getHabitByIdByUserId(habit.id, habit.userId)
        if (saved == null) cancelReminders(habit.id) else replaceReminder(saved, enabled)
    }

    suspend fun cancelHabitReminders(habitId: String) = updates.withLock {
        cancelReminders(habitId)
    }

    private fun replaceReminder(habit: HabitEntity, enabled: Boolean) {
        cancelReminders(habit.id)
        if (!enabled) return
        val time = habitReminderTime(habit.specificTime, habit.timeOfDay) ?: return
        val next = habit.nextReminder(ZonedDateTime.now()) ?: return
        val intent = reminderIntent(habit.id).apply {
            putExtra("habit_id", habit.id)
            putExtra("scheduled_date", next.toLocalDate().toString())
            putExtra("scheduled_time", time.toString())
        }
        val pending = PendingIntent.getBroadcast(
            context, habit.id.hashCode(), intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        ) ?: return
        val triggerAt = next.toInstant().toEpochMilli()

        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        }
        Log.d("HabitReminder", "Scheduled habit reminder for $next")
    }

    private fun cancelReminders(habitId: String) {
        cancel(reminderIntent(habitId), habitId.hashCode())
        val legacyIntent = Intent(context, HabitNotificationReceiver::class.java)
        for (day in 1..7) {
            cancel(legacyIntent, (habitId.hashCode() and 0x7FFFFFFF) + day)
        }
    }

    private fun cancel(intent: Intent, requestCode: Int) {
        val pending = PendingIntent.getBroadcast(
            context, requestCode, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE
        ) ?: return
        alarmManager.cancel(pending)
        pending.cancel()
    }

    private fun reminderIntent(habitId: String): Intent =
        Intent(context, HabitNotificationReceiver::class.java).apply {
            data = Uri.Builder().scheme("pixelhabit").authority("habit-reminder").appendPath(habitId).build()
        }
}
