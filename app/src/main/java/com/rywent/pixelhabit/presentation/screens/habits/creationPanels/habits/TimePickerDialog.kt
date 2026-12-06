package com.rywent.pixelhabit.presentation.screens.habits.creationPanels.habits


import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rywent.pixelhabit.data.utils.parseHabitTime
import java.time.LocalTime
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerDialog(
    initialTime: String?,
    defaultTime: LocalTime,
    onTimeSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val parsedTime = remember(initialTime) { parseHabitTime(initialTime) }
    var is24Hour by remember(initialTime) {
        mutableStateOf(parsedTime != null && initialTime?.any { it.isLetter() } == false)
    }
    var pickerStart by remember(initialTime, defaultTime) { mutableStateOf(parsedTime ?: defaultTime) }

    val timePickerState = key(is24Hour) {
        rememberTimePickerState(
            initialHour = pickerStart.hour,
            initialMinute = pickerStart.minute,
            is24Hour = is24Hour
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Select time",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (is24Hour) "24-hour" else "12-hour (AM/PM)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(
                        checked = is24Hour,
                        onCheckedChange = {
                            pickerStart = LocalTime.of(timePickerState.hour, timePickerState.minute)
                            is24Hour = it
                        }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                TimePicker(
                    state = timePickerState,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val hour = timePickerState.hour
                    val minute = timePickerState.minute

                    val formattedTime = if (is24Hour) {
                        String.format(Locale.ROOT, "%02d:%02d", hour, minute)
                    } else {
                        val period = if (hour < 12) "AM" else "PM"
                        val hour12 = when {
                            hour == 0 -> 12
                            hour > 12 -> hour - 12
                            else -> hour
                        }
                        String.format(Locale.ROOT, "%d:%02d %s", hour12, minute, period)
                    }

                    onTimeSelected(formattedTime)
                }
            ) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
