package com.rywent.pixelhabit.notifications.motivation

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.rywent.pixelhabit.data.repository.UserRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.ZonedDateTime

class MotivationNotificationScheduler(
    private val context: Context,
    private val userRepository: UserRepository
) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)
    private val scheduleLock = Mutex()

    suspend fun refreshNotifications() = scheduleLock.withLock {
        val enabled = motivationEnabled()
        val now = ZonedDateTime.now()
        for (slot in MotivationTimeSlot.entries) {
            if (enabled) schedule(slot, now)
            else cancel(slot)
        }
    }

    internal suspend fun onAlarm(slot: MotivationTimeSlot, scheduledDate: String?): Boolean = scheduleLock.withLock {
        if (!motivationEnabled()) return@withLock false
        val now = ZonedDateTime.now()
        schedule(slot, now)
        slot.isDue(scheduledDate ?: now.toLocalDate().toString(), now)
    }

    private suspend fun motivationEnabled(): Boolean =
        userRepository.getNotificationSettings(UserRepository.DEFAULT_USER_ID).third

    private fun schedule(slot: MotivationTimeSlot, now: ZonedDateTime) {
        val next = slot.nextAfter(now)
        val intent = alarmIntent().apply {
            putExtra("notification_id", slot.notificationId)
            putExtra("scheduled_date", next.toLocalDate().toString())
        }
        val pending = PendingIntent.getBroadcast(
            context, slot.notificationId, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.toInstant().toEpochMilli(), pending)
    }

    private fun cancel(slot: MotivationTimeSlot) {
        val pending = PendingIntent.getBroadcast(
            context, slot.notificationId, alarmIntent(),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarmManager.cancel(pending)
        pending.cancel()
    }

    private fun alarmIntent() = Intent(context, MotivationNotificationReceiver::class.java)
}
