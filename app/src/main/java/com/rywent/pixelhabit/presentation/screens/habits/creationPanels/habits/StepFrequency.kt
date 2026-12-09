package com.rywent.pixelhabit.presentation.screens.habits.creationPanels.habits

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import com.rywent.pixelhabit.data.utils.HabitTargetPeriod
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

data class FrequencyOption(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector
)

@Composable
fun StepFrequency(
    selectedFrequency: String,
    selectedCustomDays: List<String>,
    targetCount: Int,
    onTargetCountChange: (Int) -> Unit,
    onFrequencySelected: (String) -> Unit,
    onCustomDaysSelected: (List<String>) -> Unit
) {
    val goalPeriod = when (selectedFrequency) {
        "weekly_goal" -> HabitTargetPeriod.Week
        "monthly_goal" -> HabitTargetPeriod.Month
        else -> null
    }
    val frequencies = remember {
        listOf(
            FrequencyOption("anytime", "Anytime", "Log it whenever you like", Icons.Default.Check),
            FrequencyOption("weekly_goal", "Weekly goal", "Choose how many days per week", Icons.Default.DateRange),
            FrequencyOption("monthly_goal", "Monthly goal", "Choose how many days per month", Icons.Default.Event),
            FrequencyOption("every_day", "Every day", "Repeat daily", Icons.Default.CalendarToday),
            FrequencyOption("weekdays", "Weekdays", "Monday — Friday", Icons.Default.Work),
            FrequencyOption("weekends", "Weekends", "Saturday & Sunday", Icons.Default.Weekend),
            FrequencyOption("every_other_day", "Every other day", "Skip one day", Icons.Default.SwapHoriz),
            FrequencyOption("custom", "Custom", "Choose specific days", Icons.Default.EditCalendar)
        )
    }

    val showCustomPicker = remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp)
    ) {
        Text(
            text = "How often?",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(vertical = 20.dp)
        )

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            frequencies.forEach { freq ->
                val isSelected = freq.id == selectedFrequency

                FrequencyCard(
                    frequency = freq,
                    isSelected = isSelected,
                    onClick = {
                        onFrequencySelected(freq.id)
                        if (freq.id == "custom") {
                            showCustomPicker.value = true
                        }
                    }
                )
                if (isSelected && goalPeriod != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onTargetCountChange(targetCount - 1) },
                            enabled = targetCount > 1
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Decrease goal")
                        }
                        Text(
                            text = "$targetCount per ${goalPeriod.unit}",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        IconButton(
                            onClick = { onTargetCountChange(targetCount + 1) },
                            enabled = targetCount < goalPeriod.max
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Increase goal")
                        }
                    }
                    if (goalPeriod == HabitTargetPeriod.Month) {
                        Slider(
                            value = targetCount.toFloat(),
                            onValueChange = { onTargetCountChange(it.toInt()) },
                            valueRange = 1f..goalPeriod.max.toFloat(),
                            steps = goalPeriod.max - 2
                        )
                    }
                    if (goalPeriod == HabitTargetPeriod.Month && targetCount > 28) {
                        Text(
                            text = "In shorter months, the goal is one check-in per day.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }

    if (showCustomPicker.value) {
        CustomDaysPicker(
            initiallySelectedDays = selectedCustomDays,
            onConfirm = { days ->
                onCustomDaysSelected(days)
                showCustomPicker.value = false
                if (days.size == 7) onFrequencySelected("every_day")
            },
            onDismiss = { showCustomPicker.value = false }
        )
    }
}