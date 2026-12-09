package com.rywent.pixelhabit.data.utils

import com.rywent.pixelhabit.data.local.entity.HabitCompletionEntity
import com.rywent.pixelhabit.data.local.entity.HabitEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal fun lostStreakOnRefresh(
    previousStreak: Int,
    currentStreak: Int,
    previousUpdateDate: LocalDate,
    today: LocalDate
): Int? = previousStreak.takeIf { it > 0 && currentStreak == 0 && previousUpdateDate.isBefore(today) }

internal data class StreakDayProgress(val scheduled: Int, val completed: Int) {
    val goal: Int get() = (scheduled + 1) / 2
}

internal class HabitStreaks(
    habits: List<HabitEntity>,
    completions: List<HabitCompletionEntity>,
    private val today: LocalDate,
    zone: ZoneId
) {
    private val marks = completions.groupBy { it.habitId }.mapValues { (_, entries) ->
        entries.mapNotNull { mark ->
            runCatching { LocalDate.parse(mark.date) }.getOrNull()?.let { it to mark }
        }.toMap()
    }

    private val schedules = habits.associate { habit ->
        val dates = marks[habit.id].orEmpty()
        val createdOn = Instant.ofEpochMilli(habit.createdAt).atZone(zone).toLocalDate()
        val firstDay = minOf(createdOn, dates.keys.minOrNull() ?: createdOn)
        habit.id to Schedule(HabitSchedule(habit), firstDay, dates)
    }

    fun forHabit(habitId: String): Int {
        val schedule = schedules[habitId] ?: return 0
        val firstMark = schedule.marks.keys.minOrNull() ?: return 0
        return countStreak(firstMark) { date ->
            val mark = schedule.marks[date]
            when {
                !schedule.requiresCheckIn(date) -> Day.Neutral
                mark?.completed == true -> Day.Counts
                mark?.isPostponed == true -> Day.Neutral
                else -> Day.Missed
            }
        }
    }

    fun forUser(): Int {
        val firstMark = schedules.values.mapNotNull { it.marks.keys.minOrNull() }.minOrNull() ?: return 0
        return countStreak(firstMark) { date ->
            val progress = progressOn(date)
            when {
                progress.scheduled == 0 -> Day.Neutral
                progress.completed >= progress.goal -> Day.Counts
                else -> Day.Missed
            }
        }
    }

    fun progressOn(date: LocalDate): StreakDayProgress {
        var scheduled = 0
        var completed = 0
        for (schedule in schedules.values) {
            if (!schedule.requiresCheckIn(date)) continue
            val mark = schedule.marks[date]
            if (mark?.isPostponed == true && !mark.completed) continue
            scheduled++
            if (mark?.completed == true) completed++
        }
        return StreakDayProgress(scheduled, completed)
    }

    private inline fun countStreak(firstMark: LocalDate, status: (LocalDate) -> Day): Int {
        var date = today
        var streak = 0
        while (!date.isBefore(firstMark)) {
            when (status(date)) {
                Day.Counts -> streak++
                Day.Missed -> if (date != today) break
                Day.Neutral -> Unit
            }
            date = date.minusDays(1)
        }
        return streak
    }

    private class Schedule(
        val schedule: HabitSchedule,
        val firstDay: LocalDate,
        val marks: Map<LocalDate, HabitCompletionEntity>
    ) {
        fun requiresCheckIn(date: LocalDate): Boolean =
            !date.isBefore(firstDay) && schedule.requiresCheckIn(date)
    }

    private enum class Day { Counts, Neutral, Missed }
}
