package com.rywent.pixelhabit

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import com.rywent.pixelhabit.presentation.screens.habits.components.QuestData
import com.rywent.pixelhabit.presentation.screens.habits.components.QuestSort
import com.rywent.pixelhabit.presentation.screens.habits.components.questOverview
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class QuestOverviewTest {
    private val today = LocalDate.of(2026, 12, 6)
    private val icon = ImageVector.Builder("Quest", Dp(24f), Dp(24f), 24f, 24f).build()

    @Test
    fun keepsTheLastCheckInInTodaysProgressWhenTheQuestFinishes() {
        val running = quest("running")
        val checkedIn = quest("checked-in").copy(checkInDates = setOf(today))
        val beforeFinalCheckIn = quest("finishing").copy(daysLeft = 1)
        val quests = listOf(running, checkedIn, beforeFinalCheckIn)
        val before = questOverview(quests, today, QuestSort.Schedule)
        val finished = beforeFinalCheckIn.copy(daysLeft = 0, isCompleted = true, checkInDates = setOf(today))
        val after = questOverview(quests.dropLast(1) + finished, today, QuestSort.Schedule)

        assertEquals(3, before.dueToday)
        assertEquals(1, before.checkedInToday.size)
        assertEquals(3, after.dueToday)
        assertEquals(listOf(running), after.pendingToday)
        assertEquals(listOf(checkedIn, finished), after.checkedInToday)
        assertTrue(after.completedHistory.isEmpty())
    }

    @Test
    fun separatesUpcomingAndOlderQuestsFromTodaysChecklist() {
        val upcoming = quest("upcoming").copy(startDate = today.plusDays(2).toString())
        val complete = quest("complete").copy(isCompleted = true, lastCompletionDate = "05.12.2026")
        val failed = quest("failed").copy(isFailed = true)
        val overview = questOverview(listOf(upcoming, complete, failed), today, QuestSort.Schedule)

        assertEquals(0, overview.dueToday)
        assertEquals(listOf(upcoming), overview.upcoming)
        assertEquals(listOf(complete), overview.completedHistory)
        assertEquals(listOf(failed), overview.failedHistory)
    }

    @Test
    fun countsActualCheckInsAcrossStatusesWithNoDuplicateLegacyDates() {
        val firstDay = today.minusDays(6)
        val first = quest("first").copy(
            startDate = firstDay.minusDays(1).toString(),
            checkInDates = setOf(firstDay.minusDays(1), firstDay, today, today.plusDays(1)),
            lastCompletionDate = "06.12.2026"
        )
        val second = quest("second").copy(isFailed = true, lastCompletionDate = "05.12.2026")
        val third = quest("third").copy(
            startDate = firstDay.toString(),
            isCompleted = true,
            checkInDates = setOf(firstDay, today.minusDays(1))
        )
        val series = questOverview(listOf(first, second, third), today, QuestSort.Schedule).recentCheckIns

        assertEquals(firstDay, series.first().date)
        assertEquals(today, series.last().date)
        assertEquals(listOf(2, 0, 0, 0, 0, 2, 1), series.map { it.count })
    }

    @Test
    fun sortsPendingQuestsByTheSelectedOrder() {
        val near = quest("near").copy(completionPercent = 0.1f, endDate = "07.12.2026", createdAt = 3)
        val far = quest("far").copy(completionPercent = 0.8f, endDate = "2026-12-12", createdAt = 2)
        val quests = listOf(far, near)
        assertEquals(listOf(near, far), questOverview(quests, today, QuestSort.Schedule).pendingToday)
        assertEquals(listOf(far, near), questOverview(quests, today, QuestSort.Progress).pendingToday)
        assertEquals(listOf(near, far), questOverview(quests, today, QuestSort.Newest).pendingToday)
    }

    private fun quest(id: String) = QuestData(
        id = id,
        name = id,
        icon = icon,
        iconColor = Color.Unspecified,
        totalDays = 7,
        currentDay = 1,
        daysLeft = 7,
        startDate = today.minusDays(2).toString(),
        endDate = today.plusDays(4).toString(),
        isCompleted = false,
        completionPercent = 0f
    )
}
