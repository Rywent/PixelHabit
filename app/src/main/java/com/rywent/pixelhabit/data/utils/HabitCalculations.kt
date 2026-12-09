package com.rywent.pixelhabit.data.utils

import com.rywent.pixelhabit.data.local.entity.HabitCompletionEntity
import com.rywent.pixelhabit.data.local.entity.HabitEntity
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

private val weekdays = DayOfWeek.entries.associateBy { it.getDisplayName(TextStyle.SHORT, Locale.US) }

internal class HabitSchedule(habit: HabitEntity) {
    private val currentDays = if (isFlexibleHabit(habit.frequency)) {
        NO_HABIT_SCHEDULE
    } else habit.customDays?.takeUnless { it.isBlank() } ?: when (habit.frequency) {
        "Every day" -> "Mon,Tue,Wed,Thu,Fri,Sat,Sun"
        "Weekdays" -> "Mon,Tue,Wed,Thu,Fri"
        "Weekends" -> "Sat,Sun"
        "Every other day" -> "Mon,Wed,Fri,Sun"
        else -> ""
    }

    private fun parseDays(days: String) = days.split(',').mapNotNull { weekdays[it.trim()] }.toSet()

    private val currentRule = Rule(currentDays)
    private val serializedHistory = habit.scheduleHistory
    private val history = serializedHistory.orEmpty().lineSequence().mapNotNull { entry ->
        val parts = entry.split('=', limit = 2)
        if (parts.size != 2) return@mapNotNull null
        val end = runCatching { LocalDate.parse(parts[0]) }.getOrNull() ?: return@mapNotNull null
        end to Rule(parts[1])
    }.sortedBy { it.first }.toList()

    private fun ruleOn(date: LocalDate): Rule =
        history.firstOrNull { (end, _) -> date.isBefore(end) }?.second ?: currentRule

    fun includes(date: LocalDate): Boolean =
        ruleOn(date).let { it.flexible || date.dayOfWeek in it.days }

    fun requiresCheckIn(date: LocalDate): Boolean = date.dayOfWeek in ruleOn(date).days

    fun nextHistory(updated: HabitEntity, effectiveDate: LocalDate): String? {
        val updatedRule = HabitSchedule(updated).currentRule
        if (currentRule.flexible == updatedRule.flexible && currentRule.days == updatedRule.days) {
            return serializedHistory
        }
        val lastEnd = history.lastOrNull()?.first
        if (lastEnd != null && !lastEnd.isBefore(effectiveDate)) return serializedHistory
        return listOfNotNull(serializedHistory, "$effectiveDate=$currentDays").joinToString("\n")
    }

    private inner class Rule(value: String) {
        val flexible = value == NO_HABIT_SCHEDULE
        val days = parseDays(value)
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
