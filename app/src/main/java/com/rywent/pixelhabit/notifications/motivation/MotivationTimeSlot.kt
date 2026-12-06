package com.rywent.pixelhabit.notifications.motivation

import java.time.LocalTime
import java.time.ZonedDateTime

internal enum class MotivationTimeSlot(
    val messagePeriod: String,
    val time: LocalTime,
    val notificationId: Int
) {
    Morning("morning", LocalTime.of(9, 0), 1001),
    Evening("evening", LocalTime.of(19, 0), 1002);

    fun nextAfter(now: ZonedDateTime): ZonedDateTime {
        val today = now.toLocalDate()
        val target = today.atTime(time).atZone(now.zone)
        return if (target.isAfter(now)) target else today.plusDays(1).atTime(time).atZone(now.zone)
    }

    fun isDue(scheduledDate: String, now: ZonedDateTime): Boolean =
        scheduledDate == now.toLocalDate().toString() && !now.toLocalTime().isBefore(time)
}
