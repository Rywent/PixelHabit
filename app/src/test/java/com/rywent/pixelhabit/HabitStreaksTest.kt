package com.rywent.pixelhabit

import com.rywent.pixelhabit.data.local.entity.HabitCompletionEntity
import com.rywent.pixelhabit.data.local.entity.HabitEntity
import com.rywent.pixelhabit.data.utils.HabitSchedule
import com.rywent.pixelhabit.data.utils.HabitStreaks
import com.rywent.pixelhabit.data.utils.lostStreakOnRefresh
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class HabitStreaksTest {
    private val zone = ZoneId.of("Europe/Moscow")
    private val today = LocalDate.of(2026, 12, 6)

    @Test
    fun longStreakAndUndoKeepTheFullHistory() {
        val habit = habit()
        val marks = (0L..39L).map { mark(habit, it) }
        assertStreaks(40, listOf(habit), marks)
        assertStreaks(39, listOf(habit), marks.drop(1))
    }

    @Test
    fun postponedDayKeepsTheSeriesWithoutCountingAnExtraDay() {
        val habit = habit()
        val earlier = mark(habit, 2)
        val postponed = mark(habit, 1, postponed = true)
        assertStreaks(2, listOf(habit), listOf(earlier, postponed, mark(habit, 0)))
        assertStreaks(1, listOf(habit), listOf(earlier, postponed))
        assertStreaks(0, listOf(habit), listOf(postponed, mark(habit, 0, postponed = true)))
    }

    @Test
    fun missedScheduledDayBreaksTheStreakButAnOpenDayDoesNot() {
        val habit = habit()
        assertStreaks(1, listOf(habit), listOf(mark(habit, 1)))
        assertStreaks(0, listOf(habit), listOf(mark(habit, 2)))
        assertStreaks(1, listOf(habit), listOf(mark(habit, 2), mark(habit, 0)))
    }

    @Test
    fun streakSkipsUnscheduledDaysAcrossMultipleWeeks() {
        val habit = habit().copy(customDays = "Sun")
        val marks = (0L..10L).map { mark(habit, it * 7) }
        assertStreaks(11, listOf(habit), marks + mark(habit, 1))
    }

    @Test
    fun globalStreakRequiresHalfOfTheHabitsThatWereNotExcused() {
        val habit = habit()
        val second = habit("second")
        val third = habit("third")
        val habits = listOf(habit, second, third)
        assertEquals(0, streaks(habits, listOf(mark(habit, 0))).forUser())
        assertEquals(1, streaks(habits, listOf(mark(habit, 0), mark(third, 0, postponed = true))).forUser())
    }

    @Test
    fun habitsCreatedAfterLocalMidnightDoNotChangeYesterdaysThreshold() {
        val habit = habit()
        val habits = listOf(habit, habit("new-1", today), habit("new-2", today))
        assertStreaks(1, habits, listOf(mark(habit, 1)))
    }

    @Test
    fun newSchedulesKeepEarlierDatesAndTheFirstEditOnTheSameDay() {
        val original = habit()
        val sunday = original.copy(customDays = "Sun")
        val firstEdit = sunday.copy(scheduleHistory = HabitSchedule(original).nextHistory(sunday, today))
        val friday = firstEdit.copy(customDays = "Fri")
        val secondEdit = friday.copy(scheduleHistory = HabitSchedule(firstEdit).nextHistory(friday, today))
        assertStreaks(2, listOf(secondEdit), listOf(mark(original, 1), mark(original, 2)))
        assertEquals(false, HabitSchedule(secondEdit).includes(today))
        val tomorrow = today.plusDays(1)
        val updatedTomorrow = sunday.copy(scheduleHistory = HabitSchedule(original).nextHistory(sunday, tomorrow))
        assertStreaks(2, listOf(updatedTomorrow), listOf(mark(original, 0), mark(original, 1)))
    }

    @Test
    fun existingMarksCanRecoverHistoryBeforeAnIncorrectCreationDate() {
        val habit = habit(createdOn = today)
        assertStreaks(2, listOf(habit), listOf(mark(habit, 1), mark(habit, 2)))
    }

    @Test
    fun anInvalidImportedDateDoesNotBlockStreakCalculation() {
        val habit = habit()
        val valid = mark(habit, 1)
        assertStreaks(1, listOf(habit), listOf(valid, valid.copy(date = "2026-00-01")))
    }

    @Test
    fun removingTwoCheckInsRollsBackFiveToFourWithoutReportingALoss() {
        val habits = listOf(habit(), habit("second"), habit("third"))
        val past = (1L..4L).flatMap { day -> habits.map { mark(it, day) } }
        val reached = streaks(habits, past + habits.take(2).map { mark(it, 0) }).forUser()
        val rolledBack = streaks(habits, past).forUser()
        assertEquals(5, reached)
        assertEquals(4, rolledBack)
        assertNull(lostStreakOnRefresh(reached, rolledBack, today, today))
        assertNull(lostStreakOnRefresh(1, 0, today, today))
    }

    @Test
    fun aClosedMissedDayCanReportAnActualLoss() {
        val dayBefore = today.minusDays(1)
        assertEquals(5, lostStreakOnRefresh(5, 0, dayBefore, today))
        assertNull(lostStreakOnRefresh(5, 4, dayBefore, today))
        assertNull(lostStreakOnRefresh(0, 0, dayBefore, today))
    }

    private fun assertStreaks(expected: Int, habits: List<HabitEntity>, marks: List<HabitCompletionEntity>) {
        val result = streaks(habits, marks)
        assertEquals(expected, result.forHabit(habits.first().id))
        assertEquals(expected, result.forUser())
    }

    private fun streaks(habits: List<HabitEntity>, marks: List<HabitCompletionEntity>) =
        HabitStreaks(habits, marks, today, zone)

    private fun habit(id: String = "habit", createdOn: LocalDate = today.minusDays(100)) = HabitEntity(
        id = id, name = id, iconPath = "", timeOfDayIconPath = "", lifestyleIconPath = null,
        colorArgb = 0, lifestyleColorArgb = 0, frequency = "Every day", timeOfDay = "",
        lifestyleName = "", weeklyProgress = 0f, weeklyDone = 0, weeklyGoal = 7,
        currentStreak = 0, bestStreak = 0, userId = "default_user",
        createdAt = createdOn.atTime(0, 30).atZone(zone).toInstant().toEpochMilli()
    )

    private fun mark(habit: HabitEntity, daysAgo: Long, postponed: Boolean = false) = HabitCompletionEntity(
        habitId = habit.id, date = today.minusDays(daysAgo).toString(),
        completed = !postponed, isPostponed = postponed
    )
}
