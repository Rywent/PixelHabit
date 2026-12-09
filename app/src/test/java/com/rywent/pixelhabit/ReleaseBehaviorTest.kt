package com.rywent.pixelhabit

import androidx.compose.ui.graphics.Color
import com.rywent.pixelhabit.data.local.dao.DailyCompletionCount
import com.rywent.pixelhabit.data.local.dao.DailyFocusTime
import com.rywent.pixelhabit.data.local.entity.QuestEntity
import com.rywent.pixelhabit.data.local.entity.HabitEntity
import com.rywent.pixelhabit.data.mapper.toStoredColor
import com.rywent.pixelhabit.data.utils.QuestUtils
import com.rywent.pixelhabit.data.utils.habitReminderTime
import com.rywent.pixelhabit.data.utils.nextReminder
import com.rywent.pixelhabit.data.utils.parseHabitTime
import com.rywent.pixelhabit.presentation.screens.home.greetingForHour
import com.rywent.pixelhabit.presentation.screens.home.normalizeDisplayName
import com.rywent.pixelhabit.presentation.screens.home.panels.weekStatistics.StatisticsPeriod
import com.rywent.pixelhabit.presentation.screens.home.panels.weekStatistics.calculateStatistics
import com.rywent.pixelhabit.presentation.screens.home.panels.weekStatistics.runningTotal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

class ReleaseBehaviorTest {
    @Test
    fun displayNameTrimsWhitespaceAndKeepsWholeUnicodeCharacters() {
        assertEquals("", normalizeDisplayName(" \t "))
        assertEquals("Ирина", normalizeDisplayName("  Ирина  "))
        val name = "a".repeat(39) + "🌱"
        assertEquals(name, normalizeDisplayName(name + "b"))
    }

    @Test
    fun greetingChangesAtTheStartOfEachPartOfTheDay() {
        assertEquals("Good night", greetingForHour(4))
        assertEquals("Good morning", greetingForHour(5))
        assertEquals("Good morning", greetingForHour(11))
        assertEquals("Good afternoon", greetingForHour(12))
        assertEquals("Good afternoon", greetingForHour(17))
        assertEquals("Good evening", greetingForHour(18))
        assertEquals("Good evening", greetingForHour(21))
        assertEquals("Good night", greetingForHour(22))
    }

    @Test
    fun storedColorsAcceptRawAndComposeArgbValues() {
        val color = Color(0xFF64B5A7)
        assertEquals(color, 0xFF64B5A7L.toStoredColor())
        assertEquals(color, 0xFF64B5A7.toInt().toLong().toStoredColor())
        assertEquals(color, color.value.toLong().toStoredColor())
    }

    @Test
    fun questAcceptsExactlyOneCheckInPerDayAndFinishesOnLastCheckIn() {
        val firstDay = LocalDate.of(2026, 12, 1)
        val initial = quest("FAIL")
        assertEquals(initial, QuestUtils.checkIn(initial, firstDay.minusDays(1), 1L))

        val first = QuestUtils.checkIn(initial, firstDay, 2L)
        assertEquals(1, first.daysLeft)
        assertEquals(0.5f, first.completionPercent, 0f)
        assertEquals(first, QuestUtils.checkIn(first, firstDay, 3L))

        val last = QuestUtils.checkIn(first, firstDay.plusDays(1), 4L)
        assertTrue(last.isCompleted)
        assertEquals(0, last.daysLeft)
        assertEquals(1f, last.completionPercent, 0f)
        assertEquals("02.12.2026", last.lastCompletionDate)
        assertEquals("2026-12-01,2026-12-02", last.checkInDates)
    }

    @Test
    fun questAppliesItsRuleForMissedDays() {
        val afterTwoMissedDays = LocalDate.of(2026, 12, 3)
        val failed = QuestUtils.checkIn(quest("FAIL"), afterTwoMissedDays, 1L)
        assertTrue(failed.isFailed)
        assertNull(failed.lastCompletionDate)

        val shifted = QuestUtils.checkIn(quest("SHIFT"), afterTwoMissedDays, 1L)
        assertFalse(shifted.isFailed)
        assertEquals(2, shifted.skippedDays)
        assertEquals("04.12.2026", shifted.endDate)
        assertEquals("2026-12-03", shifted.checkInDates)
        assertEquals(shifted, QuestUtils.refreshSchedule(shifted, afterTwoMissedDays))
    }

    @Test
    fun editingActiveQuestKeepsItsCheckInsAndOriginalRule() {
        val today = LocalDate.of(2026, 12, 1)
        val quest = QuestUtils.checkIn(quest("FAIL"), today, 1L)
        val updated = checkNotNull(QuestUtils.applyEdits(
            quest, quest.copy(name = "Read a book", totalDays = 4, failureMode = "SHIFT"), today, 2L
        ))

        assertEquals("Read a book", updated.name)
        assertEquals("FAIL", updated.failureMode)
        assertEquals(3, updated.daysLeft)
        assertEquals("04.12.2026", updated.endDate)
        assertEquals(quest.checkInDates, updated.checkInDates)
        assertEquals(quest.lastCompletionDate, updated.lastCompletionDate)
        assertNull(QuestUtils.applyEdits(quest, quest.copy(startDate = "02.12.2026"), today, 2L))
        assertNull(QuestUtils.applyEdits(quest, quest.copy(totalDays = 1), today, 2L))
    }

    @Test
    fun scheduledQuestCanMoveButCompletedQuestKeepsItsSchedule() {
        val today = LocalDate.of(2026, 12, 1)
        val scheduled = quest("SHIFT").copy(startDate = "02.12.2026", endDate = "03.12.2026")
        val moved = checkNotNull(QuestUtils.applyEdits(
            scheduled, scheduled.copy(startDate = "05.12.2026"), today, 1L
        ))
        assertEquals("06.12.2026", moved.endDate)
        val finished = quest("SHIFT").copy(isCompleted = true, daysLeft = 0)
        assertNull(QuestUtils.applyEdits(finished, finished.copy(totalDays = 3), today, 2L))
        assertEquals(
            "Read",
            QuestUtils.applyEdits(finished, finished.copy(name = "Read"), today, 2L)?.name
        )
    }

    @Test
    fun habitRemindersPreserveAmPmAndUseTheSelectedPeriod() {
        assertEquals(LocalTime.of(19, 30), parseHabitTime("7:30 pm"))
        assertEquals(LocalTime.of(0, 15), parseHabitTime("12:15 AM"))
        assertEquals(LocalTime.of(12, 15), parseHabitTime("12:15 PM"))
        assertEquals(LocalTime.of(8, 45), parseHabitTime("٠٨:٤٥"))
        assertEquals(LocalTime.of(16, 20), parseHabitTime("16:20"))
        assertEquals(LocalTime.of(8, 0), habitReminderTime(null, "Morning"))
        assertEquals(LocalTime.of(13, 0), habitReminderTime(null, "Afternoon"))
        assertEquals(LocalTime.of(19, 0), habitReminderTime(null, "Evening"))
        assertNull(habitReminderTime(null, "Anytime"))
        assertNull(habitReminderTime("25:10", "Morning"))
    }

    @Test
    fun nextHabitReminderRespectsCustomDaysAndRollsToTheNextWeek() {
        val habit = HabitEntity(
            id = "habit", name = "Read", iconPath = "Book", timeOfDayIconPath = "Nightlight",
            lifestyleIconPath = null, colorArgb = 0, lifestyleColorArgb = 0,
            frequency = "Fr", timeOfDay = "Evening", specificTime = "7:30 PM", lifestyleName = "Other",
            customDays = "Fri", weeklyProgress = 0f, weeklyDone = 0, weeklyGoal = 1,
            currentStreak = 0, bestStreak = 0, userId = "default_user"
        )
        val now = ZonedDateTime.parse("2026-12-04T20:00+03:00[Europe/Moscow]")
        assertEquals(
            ZonedDateTime.parse("2026-12-11T19:30+03:00[Europe/Moscow]"),
            habit.nextReminder(now)
        )
    }

    @Test
    fun statisticsGroupMonthAndWeekBoundariesAndExcludeFutureRecords() {
        val today = LocalDate.of(2026, 1, 2)
        val periods = calculateStatistics(
            listOf(
                DailyCompletionCount("2025-12-27", 3),
                DailyCompletionCount("2025-12-30", 1),
                DailyCompletionCount("2026-01-02", 2),
                DailyCompletionCount("2026-01-03", 9)
            ),
            listOf(DailyFocusTime("2025-12-30", 120), DailyFocusTime("2026-01-02", 180)),
            today
        ).periods

        val thisWeek = checkNotNull(periods[StatisticsPeriod.THIS_WEEK])
        assertEquals(LocalDate.of(2025, 12, 29), thisWeek.start)
        assertEquals(3, thisWeek.completions)
        assertEquals(300L, thisWeek.focusSeconds)
        assertNull(thisWeek.days[5].completions)
        assertEquals(thisWeek.start, periods[StatisticsPeriod.BEST_WEEK]?.start)
        assertEquals(thisWeek.completions, periods[StatisticsPeriod.BEST_WEEK]?.completions)
        assertEquals(4, periods[StatisticsPeriod.LAST_MONTH]?.completions)
        assertEquals(2, periods[StatisticsPeriod.THIS_MONTH]?.days?.get(1)?.completions)
        assertNull(periods[StatisticsPeriod.THIS_MONTH]?.days?.get(2)?.completions)
    }

    @Test
    fun monthlyComparisonAlignsDaysWithoutExtendingAShorterMonth() {
        val periods = calculateStatistics(
            listOf(
                DailyCompletionCount("2026-02-02", 2),
                DailyCompletionCount("2026-02-28", 3),
                DailyCompletionCount("2026-03-01", 1),
                DailyCompletionCount("2026-03-03", 2)
            ),
            emptyList(),
            LocalDate.of(2026, 3, 5)
        ).periods
        val month = checkNotNull(periods[StatisticsPeriod.THIS_MONTH])
        assertEquals(listOf(1, 1, 3, 3, 3, null), runningTotal(month.days.map { it.completions }).take(6))
        val previous = runningTotal(month.comparison)
        assertEquals(2, previous[1])
        assertEquals(5, previous[27])
        assertEquals(listOf(null, null, null), previous.drop(28))
        assertEquals(2, month.activeDays)
    }

    @Test
    fun statisticsKeepFocusTimeEvenWhenNoHabitsWereCompleted() {
        val today = LocalDate.of(2026, 1, 2)
        val periods = calculateStatistics(
            emptyList(),
            listOf(DailyFocusTime(today.toString(), 900)),
            today
        ).periods
        assertNull(periods[StatisticsPeriod.BEST_WEEK])
        assertEquals(0, periods[StatisticsPeriod.THIS_WEEK]?.completions)
        assertEquals(900L, periods[StatisticsPeriod.THIS_WEEK]?.focusSeconds)
    }

    @Test
    fun ranksTopThreeWeeksByCompletionsThenRecency() {
        val overview = calculateStatistics(
            listOf(
                DailyCompletionCount("2026-11-02", 2),
                DailyCompletionCount("2026-11-09", 8),
                DailyCompletionCount("2026-11-18", 6),
                DailyCompletionCount("2026-11-20", 2),
                DailyCompletionCount("2026-11-23", 3),
                DailyCompletionCount("2026-12-01", 100)
            ),
            emptyList(),
            LocalDate.of(2026, 11, 30)
        )
        assertEquals(
            listOf("2026-11-16", "2026-11-09", "2026-11-23"),
            overview.topWeeks.map { it.start.toString() }
        )
        assertEquals(overview.topWeeks.first(), overview.periods[StatisticsPeriod.BEST_WEEK])
        assertEquals(2, overview.topWeeks.first().activeDays)
    }

    private fun quest(mode: String) = QuestEntity(
        id = "quest",
        name = "Read every day",
        iconPath = "book",
        iconColorArgb = 0,
        totalDays = 2,
        currentDay = 1,
        daysLeft = 2,
        startDate = "01.12.2026",
        endDate = "02.12.2026",
        isCompleted = false,
        completionPercent = 0f,
        failureMode = mode,
        userId = "default_user"
    )
}
