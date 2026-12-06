package com.rywent.pixelhabit.presentation.screens.habits.components

import com.rywent.pixelhabit.data.utils.QuestUtils
import java.time.LocalDate

internal data class QuestDayCount(val date: LocalDate, val count: Int)

internal data class QuestOverview(
    val pendingToday: List<QuestData>,
    val checkedInToday: List<QuestData>,
    val upcoming: List<QuestData>,
    val completedHistory: List<QuestData>,
    val failedHistory: List<QuestData>,
    val recentCheckIns: List<QuestDayCount>
) {
    val dueToday: Int get() = pendingToday.size + checkedInToday.size
}

internal fun questOverview(quests: List<QuestData>, today: LocalDate, sort: QuestSort): QuestOverview {
    val byStatus = quests.groupBy { it.statusOn(today) }.mapValues { (status, items) ->
        val byDate = when (status) {
            QuestStatus.Upcoming -> compareBy<QuestData> { QuestUtils.parseSavedDate(it.startDate) }
            QuestStatus.Active -> compareBy<QuestData> { QuestUtils.parseSavedDate(it.endDate) }
            else -> compareByDescending<QuestData> { QuestUtils.parseSavedDate(it.endDate) }
        }
        val order = when (sort) {
            QuestSort.Schedule -> byDate
            QuestSort.Progress -> compareByDescending<QuestData> { it.completionPercent }.then(byDate)
            QuestSort.Newest -> compareByDescending<QuestData> { it.createdAt }.then(byDate)
        }
        items.sortedWith(order.thenBy { it.id })
    }

    val (activeChecked, pending) = byStatus[QuestStatus.Active].orEmpty().partition { it.checkedInOn(today) }
    val (finishedToday, earlierFinished) = byStatus[QuestStatus.Completed].orEmpty().partition { it.checkedInOn(today) }
    val recent = List(7) { index ->
        val date = today.minusDays(6L - index)
        QuestDayCount(date, quests.count { it.checkedInOn(date) })
    }
    return QuestOverview(
        pendingToday = pending,
        checkedInToday = activeChecked + finishedToday,
        upcoming = byStatus[QuestStatus.Upcoming].orEmpty(),
        completedHistory = earlierFinished,
        failedHistory = byStatus[QuestStatus.Failed].orEmpty(),
        recentCheckIns = recent
    )
}
