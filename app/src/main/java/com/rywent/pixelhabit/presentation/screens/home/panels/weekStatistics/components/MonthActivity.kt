package com.rywent.pixelhabit.presentation.screens.home.panels.weekStatistics.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rywent.pixelhabit.presentation.components.customElements.ActivityCalendar
import com.rywent.pixelhabit.presentation.components.customElements.CalendarDay
import com.rywent.pixelhabit.presentation.components.customElements.CalendarDaySummary
import com.rywent.pixelhabit.presentation.components.customElements.CalendarDayTone
import com.rywent.pixelhabit.presentation.screens.home.panels.weekStatistics.PeriodStatistics
import java.time.YearMonth

@Composable
internal fun MonthActivity(period: PeriodStatistics) {
    val scheme = MaterialTheme.colorScheme
    var selection by rememberSaveable(period.start.toString()) { mutableIntStateOf(-1) }
    val selectedDay = period.days.getOrNull(selection)
        ?: period.days.lastOrNull { it.completions != null }
    val peak = period.days.maxOfOrNull { it.completions ?: 0 }?.coerceAtLeast(1) ?: 1
    val days = period.days.associate { day ->
        val count = day.completions
        day.date to when {
            count == null -> CalendarDay("Upcoming", CalendarDayTone.Muted)
            count == 0 -> CalendarDay("No completions")
            else -> CalendarDay(completionLabel(count), CalendarDayTone.Activity, count.toFloat() / peak)
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = scheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Activity", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = if (period.activeDays == 1) "1 active day" else "${period.activeDays} active days",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
            }
            ActivityCalendar(
                month = YearMonth.from(period.start),
                days = days,
                selectedDate = selectedDay?.date,
                onSelectDate = { selection = it.dayOfMonth - 1 }
            )
            if (selectedDay != null) {
                HorizontalDivider()
                CalendarDaySummary(selectedDay.date, days.getValue(selectedDay.date).label)
            }
        }
    }
}

private fun completionLabel(count: Int): String =
    if (count == 1) "1 completion" else "$count completions"
