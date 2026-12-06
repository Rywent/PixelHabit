package com.rywent.pixelhabit.widgets

import com.rywent.pixelhabit.data.local.entity.HabitCompletionEntity
import com.rywent.pixelhabit.data.local.entity.HabitEntity
import com.rywent.pixelhabit.data.utils.HabitStreaks
import com.rywent.pixelhabit.data.utils.StreakDayProgress
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

internal data class WidgetDay(val date: LocalDate, val count: Int?)

internal data class HabitWidgetData(
    val today: LocalDate,
    val streak: Int,
    val todayProgress: StreakDayProgress,
    val week: List<WidgetDay>,
    val activity: List<WidgetDay>
) {
    val weeklyCompletions: Int get() = week.sumOf { it.count ?: 0 }
    val activeDays: Int get() = activity.count { (it.count ?: 0) > 0 }
}

internal const val WIDGET_ACTIVITY_WEEKS = 16

internal fun habitWidgetData(
    habits: List<HabitEntity>,
    marks: List<HabitCompletionEntity>,
    today: LocalDate,
    zone: ZoneId
): HabitWidgetData {
    val habitIds = habits.mapTo(mutableSetOf()) { it.id }
    val history = marks.filter { it.habitId in habitIds }
    val streaks = HabitStreaks(habits, history, today, zone)
    val counts = history.asSequence()
        .filter { it.completed }
        .mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }
        .filter { !it.isAfter(today) }
        .groupingBy { it }
        .eachCount()
    val monday = today.with(DayOfWeek.MONDAY)

    fun day(date: LocalDate) = WidgetDay(date, if (date.isAfter(today)) null else counts[date] ?: 0)

    return HabitWidgetData(
        today = today,
        streak = streaks.forUser(),
        todayProgress = streaks.progressOn(today),
        week = List(7) { day(monday.plusDays(it.toLong())) },
        activity = List(WIDGET_ACTIVITY_WEEKS * 7) { offset ->
            day(monday.minusWeeks(WIDGET_ACTIVITY_WEEKS - 1L).plusDays(offset.toLong()))
        }
    )
}
