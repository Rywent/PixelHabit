package com.rywent.pixelhabit

import com.rywent.pixelhabit.data.local.entity.HabitCompletionEntity
import com.rywent.pixelhabit.data.local.entity.HabitEntity
import com.rywent.pixelhabit.ui.theme.ThemeMode
import com.rywent.pixelhabit.widgets.WIDGET_ACTIVITY_WEEKS
import com.rywent.pixelhabit.widgets.WidgetBounds
import com.rywent.pixelhabit.widgets.habitWidgetData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class HabitWidgetDataTest {
    private val today = LocalDate.of(2026, 12, 2)
    private val zone = ZoneId.of("Europe/Moscow")

    @Test
    fun usesTheSameStreakThresholdAndExcusesAsHome() {
        val habits = listOf(habit("read"), habit("run"), habit("study"), habit("plan"))
        val marks = listOf(
            mark("read", 1), mark("run", 1),
            mark("read", 0), mark("run", 0, postponed = true)
        )

        val pending = habitWidgetData(habits, marks, today, zone)
        assertEquals(1, pending.streak)
        assertEquals(3, pending.todayProgress.scheduled)
        assertEquals(2, pending.todayProgress.goal)
        assertEquals(1, pending.todayProgress.completed)

        val passed = habitWidgetData(habits, marks + mark("study", 0), today, zone)
        assertEquals(2, passed.streak)
        assertEquals(2, passed.todayProgress.completed)
    }

    @Test
    fun weekStartsOnMondayAndFutureDaysAreBlank() {
        val data = habitWidgetData(
            listOf(habit("read"), habit("run")),
            listOf(mark("read", 3), mark("read", 2), mark("read", 0), mark("run", 0), mark("run", -1)),
            today,
            zone
        )

        assertEquals(LocalDate.of(2026, 11, 30), data.week.first().date)
        assertEquals(listOf(1, 0, 2, null, null, null, null), data.week.map { it.count })
        assertEquals(3, data.weeklyCompletions)
    }

    @Test
    fun heatmapAlignsWeeksAndIncludesOnlyActualMarks() {
        val marks = listOf(mark("read", 0), mark("read", 14), mark("read", 1, postponed = true), mark("other", 2))
        val data = habitWidgetData(listOf(habit("read")), marks, today, zone)

        assertEquals(WIDGET_ACTIVITY_WEEKS * 7, data.activity.size)
        assertEquals(data.week.first().date.minusWeeks(WIDGET_ACTIVITY_WEEKS - 1L), data.activity.first().date)
        assertEquals(2, data.activeDays)
        assertEquals(0, data.activity.first { it.date == today.minusDays(1) }.count)
        assertNull(data.activity.last().count)
    }

    @Test
    fun emptyDatasetAndSavedThemeResolveWithoutAProfile() {
        val data = habitWidgetData(emptyList(), emptyList(), today, zone)
        assertEquals(0, data.streak)
        assertEquals(0, data.todayProgress.goal)
        assertEquals(0, data.activeDays)
        assertEquals(ThemeMode.System, ThemeMode.fromPreference("obsolete"))
        assertFalse(ThemeMode.Light.isDark(true))
        assertTrue(ThemeMode.Dark.isDark(false))
        assertTrue(ThemeMode.System.isDark(true))
    }

    @Test
    fun heatmapUsesSquareCellsWithinBothWidgetDimensions() {
        assertEquals(7, WidgetBounds(180, 108).heatmapCellDp())
        assertEquals(10, WidgetBounds(240, 130).heatmapCellDp())
        assertEquals(7, WidgetBounds(340, 108).heatmapCellDp())
        assertEquals(14, WidgetBounds(460, 220).heatmapCellDp())
    }

    private fun habit(id: String) = HabitEntity(
        id = id,
        name = id,
        iconPath = "",
        timeOfDayIconPath = "",
        lifestyleIconPath = null,
        colorArgb = 0,
        lifestyleColorArgb = 0,
        frequency = "Every day",
        timeOfDay = "",
        lifestyleName = "",
        weeklyProgress = 0f,
        weeklyDone = 0,
        weeklyGoal = 7,
        currentStreak = 0,
        bestStreak = 0,
        createdAt = today.minusDays(90).atStartOfDay(zone).toInstant().toEpochMilli(),
        userId = "default_user"
    )

    private fun mark(habitId: String, daysAgo: Long, postponed: Boolean = false) = HabitCompletionEntity(
        habitId = habitId,
        date = today.minusDays(daysAgo).toString(),
        completed = !postponed,
        isPostponed = postponed
    )
}
