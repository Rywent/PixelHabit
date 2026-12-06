package com.rywent.pixelhabit.data.utils

import com.rywent.pixelhabit.data.local.entity.HabitEntity
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.Locale

private val savedTimePattern = Regex("""(\d{1,2}):(\d{2})(?:\s*([AP]M))?""")

internal fun parseHabitTime(value: String?): LocalTime? {
    val normalized = value?.trim()?.uppercase(Locale.ROOT)?.map { character ->
        character.digitToIntOrNull()?.digitToChar() ?: character
    }?.joinToString("") ?: return null
    val match = savedTimePattern.matchEntire(normalized) ?: return null
    val (hourText, minuteText, period) = match.destructured
    val hour = hourText.toInt()
    val minute = minuteText.toInt()
    if (minute !in 0..59) return null
    if (period.isEmpty()) return if (hour in 0..23) LocalTime.of(hour, minute) else null
    if (hour !in 1..12) return null
    return LocalTime.of(hour % 12 + if (period == "PM") 12 else 0, minute)
}

internal fun habitReminderTime(specificTime: String?, timeOfDay: String): LocalTime? {
    if (!specificTime.isNullOrBlank()) return parseHabitTime(specificTime)
    return when (timeOfDay.trim().lowercase(Locale.ROOT)) {
        "morning" -> LocalTime.of(8, 0)
        "afternoon" -> LocalTime.of(13, 0)
        "evening" -> LocalTime.of(19, 0)
        else -> null
    }
}

internal fun HabitEntity.nextReminder(now: ZonedDateTime): ZonedDateTime? {
    val time = habitReminderTime(specificTime, timeOfDay) ?: return null
    return (0L..7L).asSequence()
        .map { now.toLocalDate().plusDays(it) }
        .filter { isScheduledDay(this, it) }
        .map { it.atTime(time).atZone(now.zone) }
        .firstOrNull { it.isAfter(now) }
}
