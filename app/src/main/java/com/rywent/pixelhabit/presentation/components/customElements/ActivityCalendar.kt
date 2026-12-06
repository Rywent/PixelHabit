package com.rywent.pixelhabit.presentation.components.customElements

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

internal enum class CalendarDayTone {
    Neutral, Activity, Missed, Muted
}

internal data class CalendarDay(
    val label: String,
    val tone: CalendarDayTone = CalendarDayTone.Neutral,
    val intensity: Float = 1f
)

@Composable
internal fun ActivityCalendar(
    month: YearMonth,
    days: Map<LocalDate, CalendarDay>,
    selectedDate: LocalDate?,
    onSelectDate: (LocalDate) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val leading = month.atDay(1).dayOfWeek.value - 1
    val slots = ((leading + month.lengthOfMonth() + 6) / 7) * 7

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DayOfWeek.values().forEach { weekday ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = weekday.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).take(2),
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant
                    )
                }
            }
        }

        repeat(slots / 7) { week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                repeat(7) { column ->
                    val index = week * 7 + column - leading + 1
                    val cellModifier = Modifier.weight(1f).aspectRatio(1f)
                    if (index !in 1..month.lengthOfMonth()) {
                        Box(cellModifier)
                    } else {
                        val date = month.atDay(index)
                        val day = days[date]
                        if (day == null) {
                            Box(cellModifier)
                        } else {
                            val isSelected = date == selectedDate
                            val container = when (day.tone) {
                                CalendarDayTone.Activity -> lerp(
                                    scheme.surfaceContainerHigh,
                                    scheme.primaryContainer,
                                    (0.35f + 0.65f * day.intensity).coerceIn(0f, 1f)
                                )
                                CalendarDayTone.Missed -> scheme.errorContainer
                                CalendarDayTone.Neutral -> scheme.surfaceContainerHigh
                                CalendarDayTone.Muted -> Color.Transparent
                            }
                            val content = when (day.tone) {
                                CalendarDayTone.Activity -> scheme.onPrimaryContainer
                                CalendarDayTone.Missed -> scheme.onErrorContainer
                                CalendarDayTone.Neutral -> scheme.onSurface
                                CalendarDayTone.Muted -> scheme.onSurfaceVariant.copy(alpha = 0.65f)
                            }
                            Surface(
                                onClick = { onSelectDate(date) },
                                modifier = cellModifier.clearAndSetSemantics {
                                    selected = isSelected
                                    contentDescription = "${date.format(calendarDateFormat)}, ${day.label}"
                                    onClick {
                                        onSelectDate(date)
                                        true
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = container,
                                contentColor = content,
                                border = if (isSelected) BorderStroke(1.dp, scheme.primary) else null
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = index.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected || day.tone == CalendarDayTone.Activity) {
                                            FontWeight.SemiBold
                                        } else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CalendarDaySummary(date: LocalDate, status: String) {
    val scheme = MaterialTheme.colorScheme
    ListItem(
        headlineContent = { Text(date.format(calendarDateFormat)) },
        supportingContent = { Text(status) },
        leadingContent = {
            Surface(
                modifier = Modifier.size(36.dp),
                shape = CircleShape,
                color = scheme.primaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Outlined.CalendarToday,
                        contentDescription = null,
                        tint = scheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    )
}

private val calendarDateFormat = DateTimeFormatter.ofPattern("EEE, d MMM")
