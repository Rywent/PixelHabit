package com.rywent.pixelhabit.presentation.screens.habits.infoPanels.quests

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rywent.pixelhabit.data.utils.QuestUtils
import com.rywent.pixelhabit.presentation.components.customElements.ActivityCalendar
import com.rywent.pixelhabit.presentation.components.customElements.CalendarDay
import com.rywent.pixelhabit.presentation.components.customElements.CalendarDaySummary
import com.rywent.pixelhabit.presentation.components.customElements.CalendarDayTone
import com.rywent.pixelhabit.presentation.screens.habits.components.QuestData
import com.rywent.pixelhabit.presentation.screens.habits.components.QuestStatus
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun QuestTimeline(quest: QuestData, today: LocalDate) {
    val start = QuestUtils.parseSavedDate(quest.startDate)
    val end = QuestUtils.parseSavedDate(quest.endDate).coerceAtLeast(start)
    val status = quest.statusOn(today)
    val lastCheckIn = quest.lastCompletionDate?.let(QuestUtils::parseSavedDate)
    val knownDays = quest.checkInDates + listOfNotNull(lastCheckIn)
    val firstKnown = knownDays.minOrNull()
    val hasMissingHistory = knownDays.size < quest.completedDays
    val terminalDate = when (status) {
        QuestStatus.Completed -> lastCheckIn
        QuestStatus.Failed -> start.plusDays(quest.completedDays.toLong())
        else -> null
    }
    val defaultDate = (terminalDate ?: today).coerceIn(start, end)
    var selectedEpochDay by rememberSaveable(quest.id) { mutableLongStateOf(defaultDate.toEpochDay()) }
    val selectedDate = LocalDate.ofEpochDay(selectedEpochDay).coerceIn(start, end)
    val month = YearMonth.from(selectedDate)
    val scheme = MaterialTheme.colorScheme
    val days = (1..month.lengthOfMonth())
        .map(month::atDay)
        .filter { it in start..end }
        .associateWith { date ->
            when {
                date in knownDays -> CalendarDay("Checked in", CalendarDayTone.Activity)
                terminalDate != null && date > terminalDate -> CalendarDay("Quest ended", CalendarDayTone.Muted)
                date > today -> CalendarDay("Upcoming", CalendarDayTone.Muted)
                date == today && status == QuestStatus.Active -> CalendarDay("Ready to check in")
                hasMissingHistory && (firstKnown == null || date < firstKnown) -> {
                    CalendarDay("No saved check-in history", CalendarDayTone.Muted)
                }
                else -> CalendarDay("Missed", CalendarDayTone.Missed)
            }
        }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = scheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        selectedEpochDay = month.minusMonths(1).atEndOfMonth().coerceAtLeast(start).toEpochDay()
                    },
                    enabled = month.isAfter(YearMonth.from(start))
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
                }
                Text(month.format(questMonthFormat), style = MaterialTheme.typography.titleMedium)
                IconButton(
                    onClick = {
                        selectedEpochDay = month.plusMonths(1).atDay(1).coerceAtMost(end).toEpochDay()
                    },
                    enabled = month.isBefore(YearMonth.from(end))
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
                }
            }

            ActivityCalendar(
                month = month,
                days = days,
                selectedDate = selectedDate,
                onSelectDate = { selectedEpochDay = it.toEpochDay() }
            )
            HorizontalDivider()
            CalendarDaySummary(selectedDate, days.getValue(selectedDate).label)
        }
    }
}

private val questMonthFormat = DateTimeFormatter.ofPattern("MMMM uuuu")
