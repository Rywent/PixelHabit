package com.rywent.pixelhabit.presentation.screens.habits.creationPanels.habits

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rywent.pixelhabit.data.utils.HabitTarget
import com.rywent.pixelhabit.data.utils.HabitTargetPeriod
import kotlin.math.roundToInt

data class FrequencyOption(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector
)

private val schedules = listOf(
    FrequencyOption("every_day", "Every day", "Repeat daily", Icons.Default.CalendarToday),
    FrequencyOption("weekdays", "Weekdays", "Monday to Friday", Icons.Default.Work),
    FrequencyOption("weekends", "Weekends", "Saturday and Sunday", Icons.Default.Weekend),
    FrequencyOption("every_other_day", "Every other day", "Leave a day between check-ins", Icons.Default.SwapHoriz),
    FrequencyOption("custom", "Custom days", "Choose days of the week", Icons.Default.EditCalendar)
)

@OptIn(ExperimentalMaterial3Api::class)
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
    val schedule = schedules.firstOrNull { it.id == selectedFrequency }
    var showGoal by remember { mutableStateOf(false) }
    var showSchedule by remember { mutableStateOf(false) }
    var showCustomDays by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "How often?",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(vertical = 8.dp)
        )
        FrequencyCard(
            frequency = FrequencyOption("anytime", "Anytime", "Check in whenever you like", Icons.Default.Check),
            isSelected = selectedFrequency == "anytime",
            onClick = { onFrequencySelected("anytime") }
        )
        FrequencyCard(
            frequency = FrequencyOption(
                "goal", "Weekly or monthly goal",
                goalPeriod?.let { HabitTarget(targetCount, it).label() } ?: "Choose a number of check-ins",
                Icons.Default.Flag
            ),
            isSelected = goalPeriod != null,
            onClick = { showGoal = true }
        )
        FrequencyCard(
            frequency = FrequencyOption(
                "schedule", "Repeat on a schedule",
                when {
                    selectedFrequency == "custom" && selectedCustomDays.isNotEmpty() -> selectedCustomDays.joinToString(", ")
                    schedule != null -> schedule.title
                    else -> "Daily or on specific days"
                },
                Icons.Default.CalendarToday
            ),
            isSelected = schedule != null,
            onClick = { showSchedule = true }
        )
    }

    if (showGoal) {
        FrequencyGoalSheet(
            initialPeriod = goalPeriod ?: HabitTargetPeriod.Week,
            initialCount = targetCount,
            onDismiss = { showGoal = false },
            onConfirm = { period, count ->
                onFrequencySelected(if (period == HabitTargetPeriod.Week) "weekly_goal" else "monthly_goal")
                onTargetCountChange(count)
                showGoal = false
            }
        )
    }

    if (showSchedule) {
        ModalBottomSheet(
            onDismissRequest = { showSchedule = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Choose a schedule", style = MaterialTheme.typography.headlineSmall)
                for (choice in schedules) {
                    FrequencyCard(choice, choice.id == selectedFrequency) {
                        showSchedule = false
                        if (choice.id == "custom") {
                            showCustomDays = true
                        } else {
                            onFrequencySelected(choice.id)
                        }
                    }
                }
            }
        }
    }

    if (showCustomDays) {
        CustomDaysPicker(
            initiallySelectedDays = selectedCustomDays,
            onConfirm = { days ->
                onFrequencySelected(if (days.size == 7) "every_day" else "custom")
                onCustomDaysSelected(days)
                showCustomDays = false
            },
            onDismiss = { showCustomDays = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FrequencyGoalSheet(
    initialPeriod: HabitTargetPeriod,
    initialCount: Int,
    onDismiss: () -> Unit,
    onConfirm: (HabitTargetPeriod, Int) -> Unit
) {
    var period by remember { mutableStateOf(initialPeriod) }
    var count by remember { mutableIntStateOf(initialCount.coerceIn(1, initialPeriod.max)) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Set a goal", style = MaterialTheme.typography.headlineSmall)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                for ((index, option) in HabitTargetPeriod.entries.withIndex()) {
                    SegmentedButton(
                        selected = period == option,
                        onClick = {
                            period = option
                            count = count.coerceAtMost(option.max)
                        },
                        shape = SegmentedButtonDefaults.itemShape(index, HabitTargetPeriod.entries.size)
                    ) { Text(if (option == HabitTargetPeriod.Week) "Weekly" else "Monthly") }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { count-- }, enabled = count > 1) {
                    Icon(Icons.Default.Remove, contentDescription = "Decrease goal")
                }
                Text(
                    text = HabitTarget(count, period).label(),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 10.dp)
                )
                IconButton(onClick = { count++ }, enabled = count < period.max) {
                    Icon(Icons.Default.Add, contentDescription = "Increase goal")
                }
            }
            Slider(
                value = count.toFloat(),
                onValueChange = { count = it.roundToInt() },
                valueRange = 1f..period.max.toFloat(),
                steps = period.max - 2
            )
            if (period == HabitTargetPeriod.Month && count > 28) {
                Text(
                    text = "In shorter months, the goal is one check-in per day.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(onClick = { onConfirm(period, count) }, modifier = Modifier.fillMaxWidth()) {
                Text("Use this goal")
            }
        }
    }
}
