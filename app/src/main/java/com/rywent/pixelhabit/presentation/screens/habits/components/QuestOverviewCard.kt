package com.rywent.pixelhabit.presentation.screens.habits.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.rywent.pixelhabit.presentation.components.customElements.PixelSliderProgress
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
internal fun QuestOverviewCard(overview: QuestOverview, today: LocalDate) {
    val colors = MaterialTheme.colorScheme
    val done = overview.checkedInToday.size
    val total = overview.recentCheckIns.sumOf { it.count }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Today",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (overview.dueToday == 0) {
                    Text("Nothing due", style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
                } else {
                    Text(
                        text = "$done/${overview.dueToday}",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.primary,
                        modifier = Modifier.clearAndSetSemantics {
                            contentDescription = "$done of ${overview.dueToday} check-ins today"
                        }
                    )
                }
            }
            if (overview.dueToday > 0) {
                val segments = overview.dueToday.coerceAtMost(7)
                PixelSliderProgress(
                    currentStep = done * segments / overview.dueToday - 1,
                    totalSteps = segments,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            HorizontalDivider(color = colors.outlineVariant)
            if (total == 0) {
                Text(
                    "No check-ins in the last 7 days",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Last 7 days", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = if (total == 1) "1 check-in" else "$total check-ins",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onSurfaceVariant
                    )
                }
                QuestCheckInChart(overview.recentCheckIns, today)
            }
        }
    }
}

@Composable
private fun QuestCheckInChart(days: List<QuestDayCount>, today: LocalDate) {
    val colors = MaterialTheme.colorScheme
    val maxCount = days.maxOf { it.count }.coerceAtLeast(1)
    val dayOfWeek = DateTimeFormatter.ofPattern("EEE")
    val accessibleDate = DateTimeFormatter.ofPattern("EEEE, MMMM d")
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (day in days) {
            val isToday = day.date == today
            Column(
                modifier = Modifier.weight(1f).clearAndSetSemantics {
                    val amount = if (day.count == 1) "1 check-in" else "${day.count} check-ins"
                    contentDescription = "${day.date.format(accessibleDate)}, $amount"
                },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(36.dp), contentAlignment = Alignment.BottomCenter) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().height((36.dp * (day.count.toFloat() / maxCount)).coerceAtLeast(4.dp)),
                        shape = RoundedCornerShape(8.dp),
                        color = when {
                            day.count == 0 -> colors.surfaceVariant
                            isToday -> colors.primary
                            else -> colors.primaryContainer
                        }
                    ) {}
                }
                Text(
                    text = day.date.format(dayOfWeek),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isToday) colors.primary else colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
