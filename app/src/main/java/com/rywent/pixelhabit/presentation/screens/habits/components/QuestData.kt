package com.rywent.pixelhabit.presentation.screens.habits.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.rywent.pixelhabit.data.utils.QuestUtils
import com.rywent.pixelhabit.presentation.screens.habits.creationPanels.quests.FailureMode
import java.time.LocalDate

enum class QuestSort(val label: String) {
    Schedule("By date"),
    Progress("Progress"),
    Newest("Newest")
}

enum class QuestStatus(val label: String) {
    Active("In progress"),
    Upcoming("Upcoming"),
    Completed("Completed"),
    Failed("Failed")
}

data class QuestData(
    val id: String,
    val name: String,
    val description: String = "",
    val icon: ImageVector,
    val iconColor: Color,
    val totalDays: Int,
    val currentDay: Int,
    val daysLeft: Int,
    val failureMode: FailureMode = FailureMode.SHIFT,
    val isFailed: Boolean = false,
    val lastCompletionDate: String? = null,
    val skippedDays: Int = 0,
    val startDate: String,
    val endDate: String,
    val isCompleted: Boolean,
    val completionPercent: Float,
    val checkInDates: Set<LocalDate> = emptySet(),
    val createdAt: Long = 0
) {
    val completedDays: Int
        get() = if (isCompleted) totalDays else (totalDays - daysLeft).coerceIn(0, totalDays)

    fun checkedInOn(date: LocalDate): Boolean =
        date in checkInDates || lastCompletionDate?.let(QuestUtils::parseSavedDate) == date

    fun statusOn(today: LocalDate): QuestStatus = when {
        isCompleted -> QuestStatus.Completed
        isFailed -> QuestStatus.Failed
        today.isBefore(QuestUtils.parseSavedDate(startDate)) -> QuestStatus.Upcoming
        else -> QuestStatus.Active
    }
}
