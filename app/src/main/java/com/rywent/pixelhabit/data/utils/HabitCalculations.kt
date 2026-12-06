package com.rywent.pixelhabit.data.utils

import com.rywent.pixelhabit.data.local.entity.HabitCompletionEntity
import com.rywent.pixelhabit.data.local.entity.HabitEntity
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

private val weekdays = DayOfWeek.entries.associateBy { it.getDisplayName(TextStyle.SHORT, Locale.US) }

internal class HabitSchedule(habit: HabitEntity) {
    private val currentDays = habit.customDays?.takeUnless { it.isBlank() } ?: when (habit.frequency) {
        "Every day" -> "Mon,Tue,Wed,Thu,Fri,Sat,Sun"
        "Weekdays" -> "Mon,Tue,Wed,Thu,Fri"
        "Weekends" -> "Sat,Sun"
        "Every other day" -> "Mon,Wed,Fri,Sun"
        else -> ""
    }

    private fun parseDays(days: String) = days.split(',').mapNotNull { weekdays[it.trim()] }.toSet()

    private val current = parseDays(currentDays)
    private val serializedHistory = habit.scheduleHistory
    private val history = serializedHistory.orEmpty().lineSequence().mapNotNull { entry ->
        val parts = entry.split('=', limit = 2)
        if (parts.size != 2) return@mapNotNull null
        val end = runCatching { LocalDate.parse(parts[0]) }.getOrNull() ?: return@mapNotNull null
        end to parseDays(parts[1])
    }.sortedBy { it.first }.toList()

    fun includes(date: LocalDate): Boolean {
        val days = history.firstOrNull { (end, _) -> date.isBefore(end) }?.second ?: current
        return date.dayOfWeek in days
    }

    fun nextHistory(updated: HabitEntity, effectiveDate: LocalDate): String? {
        if (current == HabitSchedule(updated).current) return serializedHistory
        val lastEnd = history.lastOrNull()?.first
        if (lastEnd != null && !lastEnd.isBefore(effectiveDate)) return serializedHistory
        return listOfNotNull(serializedHistory, "$effectiveDate=$currentDays").joinToString("\n")
    }
}

fun isScheduledDay(habit: HabitEntity, date: LocalDate): Boolean = HabitSchedule(habit).includes(date)

fun shouldResetWeeklyProgress(habit: HabitEntity, today: LocalDate): Boolean {
    val startOfWeek = today.with(java.time.DayOfWeek.MONDAY)
    val lastUpdate = java.time.Instant.ofEpochMilli(habit.updatedAt)
        .atZone(java.time.ZoneId.systemDefault())
        .toLocalDate()

    return lastUpdate.isBefore(startOfWeek)
}

fun calculateWeeklyProgress(weeklyDone: Int, weeklyGoal: Int): Float {
    return if (weeklyGoal > 0) {
        weeklyDone.toFloat() / weeklyGoal
    } else 0f
}

data class DayStatus(
    val isCompleted: Boolean,
    val isPostponed: Boolean,
    val isScheduled: Boolean
)

fun getDayStatus(
    habit: HabitEntity,
    date: LocalDate,
    completion: HabitCompletionEntity?
): DayStatus {
    val isScheduled = isScheduledDay(habit, date)
    val isCompleted = completion?.completed == true
    val isPostponed = completion?.isPostponed == true

    return DayStatus(
        isCompleted = isCompleted,
        isPostponed = isPostponed,
        isScheduled = isScheduled
    )
}
