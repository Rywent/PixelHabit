package com.rywent.pixelhabit.data.utils

import java.time.LocalDate

internal const val NO_HABIT_SCHEDULE = "Anytime"

internal enum class HabitTargetPeriod(val unit: String, val max: Int) {
    Week("week", 7),
    Month("month", 31)
}

internal data class HabitTarget(val count: Int, val period: HabitTargetPeriod) {
    fun label(): String = "$count ${if (count == 1) "time" else "times"} per ${period.unit}"

    fun goalFor(date: LocalDate): Int =
        if (period == HabitTargetPeriod.Month) count.coerceAtMost(date.lengthOfMonth()) else count

    companion object {
        private val pattern = Regex("(\\d{1,2}) times? per (week|month)")

        fun parse(frequency: String): HabitTarget? {
            val (count, unit) = pattern.matchEntire(frequency)?.destructured ?: return null
            val period = HabitTargetPeriod.entries.first { it.unit == unit }
            return count.toInt().takeIf { it in 1..period.max }?.let { HabitTarget(it, period) }
        }
    }
}

internal fun isFlexibleHabit(frequency: String): Boolean =
    frequency == NO_HABIT_SCHEDULE || HabitTarget.parse(frequency) != null
