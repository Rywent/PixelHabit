package com.rywent.pixelhabit.presentation.components.panels

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rywent.pixelhabit.data.utils.HabitTarget
import com.rywent.pixelhabit.data.utils.HabitTargetPeriod
import com.rywent.pixelhabit.presentation.components.habit.HabitData
import com.rywent.pixelhabit.presentation.screens.habits.components.LifestyleData
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LifestyleInfoPanel(
    lifestyle: LifestyleData,
    habits: List<HabitData>,
    otherHabits: List<HabitData>,
    isMoving: Boolean,
    moveError: String?,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTogglePin: () -> Unit,
    onAddHabit: () -> Unit,
    onOpenHabit: (String) -> Unit,
    onMoveHabits: (List<String>) -> Unit
) {
    var showDeleteDialog by remember(lifestyle.id) { mutableStateOf(false) }
    var choosingHabits by remember(lifestyle.id) { mutableStateOf(false) }
    var selectedIds by remember(lifestyle.id) { mutableStateOf(emptySet<String>()) }
    val availableIds = remember(otherHabits) { otherHabits.mapTo(mutableSetOf()) { it.id } }
    val pendingIds = selectedIds.intersect(availableIds)
    val scheme = MaterialTheme.colorScheme

    LaunchedEffect(pendingIds, isMoving, moveError) {
        if (selectedIds.isNotEmpty() && pendingIds.isEmpty() && !isMoving && moveError == null) {
            choosingHabits = false
            selectedIds = emptySet()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = scheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.size(56.dp),
                    shape = CircleShape,
                    color = lifestyle.iconColor.copy(alpha = 0.15f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(lifestyle.icon, null, tint = lifestyle.iconColor, modifier = Modifier.size(28.dp))
                    }
                }
                Text(
                    text = lifestyle.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(onClick = onTogglePin) {
                    Icon(
                        imageVector = if (lifestyle.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                        contentDescription = if (lifestyle.isPinned) "Unpin lifestyle" else "Pin lifestyle",
                        tint = if (lifestyle.isPinned) scheme.primary else scheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, "Close")
                }
            }

            if (lifestyle.description.isNotBlank()) {
                Text(lifestyle.description, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onAddHabit, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add habit")
                }
                if (otherHabits.isNotEmpty() && !choosingHabits) {
                    FilledTonalButton(
                        onClick = { choosingHabits = true },
                        modifier = Modifier.weight(1f)
                    ) { Text("Move habits") }
                }
            }

            if (choosingHabits && otherHabits.isNotEmpty()) {
                Text("Move habits here", style = MaterialTheme.typography.titleMedium)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (habit in otherHabits) {
                        val checked = habit.id in selectedIds
                        Surface(shape = RoundedCornerShape(16.dp), color = scheme.surfaceContainerHigh) {
                            Row(
                                modifier = Modifier.fillMaxWidth().toggleable(
                                    value = checked,
                                    enabled = !isMoving,
                                    role = Role.Checkbox,
                                    onValueChange = { selected ->
                                        selectedIds = if (selected) selectedIds + habit.id else selectedIds - habit.id
                                    }
                                ).padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Checkbox(checked = checked, onCheckedChange = null, enabled = !isMoving)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(habit.name, style = MaterialTheme.typography.titleSmall)
                                    if (habit.lifestyleName.isNotBlank()) {
                                        Text(
                                            habit.lifestyleName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = scheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (moveError != null) Text(moveError, color = scheme.error, style = MaterialTheme.typography.bodySmall)
                Row(modifier = Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            choosingHabits = false
                            selectedIds = emptySet()
                        },
                        enabled = !isMoving
                    ) { Text("Cancel") }
                    FilledTonalButton(
                        onClick = { onMoveHabits(pendingIds.toList()) },
                        enabled = pendingIds.isNotEmpty() && !isMoving
                    ) {
                        Text(if (isMoving) "Moving…" else "Move ${pendingIds.size}")
                    }
                }
            } else {
                LifestyleOverview(habits, lifestyle.iconColor)
                Text("Habits", style = MaterialTheme.typography.titleMedium)
                if (habits.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = scheme.surfaceContainerHigh
                    ) {
                        Text(
                            "No habits in this lifestyle yet.",
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (habit in habits) {
                            Surface(
                                onClick = { onOpenHabit(habit.id) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                color = scheme.surfaceContainerHigh
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(habit.icon, null, tint = habit.habitColor, modifier = Modifier.size(24.dp))
                                    Text(habit.name, style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Edit")
                }
                TextButton(onClick = { showDeleteDialog = true }) {
                    Icon(Icons.Default.Delete, null, tint = scheme.error, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete", color = scheme.error)
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete lifestyle?") },
            text = {
                Text(
                    when {
                        habits.isEmpty() -> "Remove ${lifestyle.name}?"
                        lifestyle.id == "default_other" -> "Habits in ${lifestyle.name} will become uncategorized."
                        else -> "Habits in ${lifestyle.name} will move to Other."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    onDelete()
                }) { Text("Delete", color = scheme.error) }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun LifestyleOverview(habits: List<HabitData>, accent: Color) {
    val colors = MaterialTheme.colorScheme
    val today = LocalDate.now()
    val monthlyTargets = habits.mapNotNull { habit ->
        val target = HabitTarget.parse(habit.frequency) ?: return@mapNotNull null
        if (target.period != HabitTargetPeriod.Month) return@mapNotNull null
        val goal = target.goalFor(today)
        minOf(habit.monthlyDone, goal) to goal
    }
    val monthlyGoal = monthlyTargets.sumOf { it.second }
    val monthlyDone = monthlyTargets.sumOf { it.first }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Overview", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LifestyleMetric(habits.size, "Habits", Modifier.weight(1f))
                LifestyleMetric(habits.count { it.isCompletedToday }, "Done today", Modifier.weight(1f))
                LifestyleMetric(habits.sumOf { it.weeklyDone }, "Weekly check-ins", Modifier.weight(1f))
            }
            if (habits.isNotEmpty()) {
                HorizontalDivider(color = colors.outlineVariant)
                Text(
                    text = "${habits.sumOf { it.monthlyDone }} check-ins this month",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (monthlyGoal > 0) {
                    Text(
                        text = "Monthly goals · $monthlyDone of $monthlyGoal",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant
                    )
                    LinearProgressIndicator(
                        progress = { monthlyDone.toFloat() / monthlyGoal },
                        modifier = Modifier.fillMaxWidth(),
                        color = accent
                    )
                }
            }
        }
    }
}

@Composable
private fun LifestyleMetric(value: Int, label: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(value.toString(), style = MaterialTheme.typography.headlineMedium)
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
