package com.rywent.pixelhabit.presentation.screens.settings.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rywent.pixelhabit.presentation.screens.settings.BackupSummary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


sealed class ExportState {
    object Idle : ExportState()
    object Loading : ExportState()
    data class Success(val fileName: String) : ExportState()
    data class Error(val message: String) : ExportState()
}

sealed class ImportState {
    object Idle : ImportState()
    object Loading : ImportState()
    data class ReadyForImport(val backupSummary: BackupSummary) : ImportState()
    data object Success : ImportState()
    data class Error(val message: String) : ImportState()
    object Cancelled : ImportState()
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupPanel(
    isVisible: Boolean,
    onDismiss: () -> Unit,
    onExport: () -> Unit,
    onImportFileSelected: () -> Unit,
    importState: ImportState,
    exportState: ExportState,
    onApplyImport: () -> Unit,
    onCancelImport: () -> Unit
) {
    if (!isVisible) return

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        sheetGesturesEnabled = false,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = null
    ) {
        val preview = importState as? ImportState.ReadyForImport
        if (preview != null) {
            BackupDetails(
                summary = preview.backupSummary,
                onRestore = onApplyImport,
                onCancel = onCancelImport
            )
            return@ModalBottomSheet
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Backup & Restore",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close backup")
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Export a copy to Downloads before reinstalling, or restore from an existing backup.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = exportState !is ExportState.Loading) { onExport() },
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (exportState is ExportState.Loading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(28.dp),
                                        strokeWidth = 2.5.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    Icon(
                                        Icons.Rounded.CloudUpload,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Export Data",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Create a complete backup of all your habits, quests, and progress",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.Folder,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Saved to Downloads folder",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            when (val state = exportState) {
                is ExportState.Success -> {
                    item {
                        SuccessAlertCard(
                            title = "Backup Created Successfully",
                            message = "File: ${state.fileName}\nLocation: Downloads folder"
                        )
                    }
                }
                is ExportState.Error -> {
                    item {
                        ErrorAlertCard(
                            title = "Export Failed",
                            message = state.message
                        )
                    }
                }
                else -> {}
            }

            item {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = importState !is ImportState.Loading) { onImportFileSelected() },
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (importState is ImportState.Loading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(28.dp),
                                        strokeWidth = 2.5.dp,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                } else {
                                    Icon(
                                        Icons.Rounded.CloudDownload,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Restore from Backup",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Select a JSON backup file to restore your data",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.Warning,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.error,
                                        contentDescription = null
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        "This will replace all current data",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }

                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            when (val state = importState) {
                is ImportState.Success -> {
                    item {
                        SuccessAlertCard(
                            title = "Import Complete!",
                            message = "Data has been restored successfully.\nPlease restart the app to see changes."
                        )
                    }
                }
                is ImportState.Error -> {
                    item {
                        ErrorAlertCard(
                            title = "Import Failed",
                            message = state.message
                        )
                    }
                }
                else -> {}
            }
        }
    }
}

@Composable
private fun SuccessAlertCard(title: String, message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
private fun ErrorAlertCard(title: String, message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.2f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.Error,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Text(
                    message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
private fun BackupDetails(summary: BackupSummary, onRestore: () -> Unit, onCancel: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    var expandedSections by rememberSaveable(summary.metadata.exportDate) {
        mutableStateOf(arrayListOf<String>())
    }

    Column(
        modifier = Modifier.fillMaxWidth().fillMaxHeight(.9f).navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Backup details", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "Saved ${formatDate(summary.metadata.exportDate)}",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = colors.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BackupMetric(summary.totalHabits, "Habits", Modifier.weight(1f))
                        BackupMetric(summary.totalCompletions, "Check-ins", Modifier.weight(1f))
                        BackupMetric(summary.totalQuests, "Quests", Modifier.weight(1f))
                    }
                }
            }

            backupSections(summary, expandedSections) { title ->
                expandedSections = ArrayList(
                    if (title in expandedSections) expandedSections - title else expandedSections + title
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 10.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HorizontalDivider()
            Text(
                "Restoring replaces the current data on this device.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) { Text("Cancel") }
                Button(onClick = onRestore, modifier = Modifier.weight(1f)) { Text("Restore backup") }
            }
        }
    }
}

@Composable
private fun BackupMetric(value: Int, label: String, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value.toString(), style = MaterialTheme.typography.headlineMedium)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun LazyListScope.backupSections(
    backupSummary: BackupSummary,
    expandedSections: List<String>,
    onToggle: (String) -> Unit
) {
    backupSection(
        title = "Users",
        icon = Icons.Rounded.People,
        rows = backupSummary.users,
        count = backupSummary.users.size,
        expandedSections = expandedSections,
        onToggle = onToggle
    ) { user ->
        ListItem(
            headlineContent = { Text(user.name, fontWeight = FontWeight.Medium) },
            supportingContent = {
                Text("Current streak: ${user.currentStreak} days • Best streak: ${user.bestStreak} days")
            },
            leadingContent = {
                Icon(Icons.Rounded.Person, contentDescription = null)
            }
        )
    }

    backupSection(
        title = "Lifestyles",
        icon = Icons.Rounded.Category,
        rows = backupSummary.lifestyles,
        count = backupSummary.lifestyles.size,
        expandedSections = expandedSections,
        onToggle = onToggle
    ) { lifestyle ->
        ListItem(
            headlineContent = { Text(lifestyle.name, fontWeight = FontWeight.Medium) },
            supportingContent = {
                if (lifestyle.description.isNotEmpty()) {
                    Text(lifestyle.description.take(100), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            },
            leadingContent = {
                Icon(Icons.AutoMirrored.Rounded.Label, contentDescription = null)
            },
            trailingContent = {
                if (!lifestyle.isActive) {
                    Text("Inactive", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
            }
        )
    }

    backupSection(
        title = "Habits",
        icon = Icons.Rounded.CheckCircle,
        rows = backupSummary.habits,
        count = backupSummary.habits.size,
        expandedSections = expandedSections,
        onToggle = onToggle
    ) { habit ->
        ListItem(
            headlineContent = { Text(habit.name, fontWeight = FontWeight.Medium) },
            supportingContent = {
                Column {
                    Text("${habit.frequency} • ${habit.timeOfDay}", style = MaterialTheme.typography.bodySmall)
                    if (habit.weeklyGoal > 0) {
                        Text("Weekly progress: ${habit.weeklyDone}/${habit.weeklyGoal}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("Current streak: ${habit.currentStreak} days", style = MaterialTheme.typography.bodySmall)
                    if (habit.lifestyleName != null) {
                        Text("Lifestyle: ${habit.lifestyleName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            },
            leadingContent = {
                Icon(Icons.Rounded.Task, contentDescription = null)
            }
        )
    }

    backupSection(
        title = "Habit Completions",
        icon = Icons.Rounded.CalendarMonth,
        rows = backupSummary.completions,
        count = backupSummary.totalCompletions,
        expandedSections = expandedSections,
        onToggle = onToggle
    ) { completion ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatCompletionDate(completion.date),
                style = MaterialTheme.typography.bodyMedium
            )
            Badge(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Text("${completion.count} completed")
            }
        }
    }

    backupSection(
        title = "Quests",
        icon = Icons.Rounded.EmojiEvents,
        rows = backupSummary.quests,
        count = backupSummary.quests.size,
        expandedSections = expandedSections,
        onToggle = onToggle
    ) { quest ->
        ListItem(
            headlineContent = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(quest.name, fontWeight = FontWeight.Medium)
                    if (quest.isCompleted) {
                        Badge(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary
                        ) {
                            Text("Completed")
                        }
                    }
                }
            },
            supportingContent = {
                Column {
                    LinearProgressIndicator(
                        progress = { quest.completionPercent.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeCap = ProgressIndicatorDefaults.LinearStrokeCap,
                    )
                    Text("Progress: ${quest.currentDay}/${quest.totalDays} days", style = MaterialTheme.typography.bodySmall)
                    if (!quest.isCompleted && quest.daysLeft > 0) {
                        Text("${quest.daysLeft} days left", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                    }
                }
            },
            leadingContent = {
                Icon(
                    if (quest.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        )
    }

    if (backupSummary.focusSessionCount > 0 || backupSummary.focusPresetCount > 0) {
        item(key = "focus") {
            Text(
                text = "${backupSummary.focusSessionCount} focus sessions · ${backupSummary.focusPresetCount} presets",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    item(key = "format") {
        Text(
            text = "Backup format ${backupSummary.metadata.version}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 6.dp)
        )
    }
}

private fun <T> LazyListScope.backupSection(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    rows: List<T>,
    count: Int,
    expandedSections: List<String>,
    onToggle: (String) -> Unit,
    content: @Composable (T) -> Unit
) {
    if (rows.isEmpty()) return
    val expanded = title in expandedSections
    item(key = "section:$title", contentType = "backup-section") {
        BackupSectionHeader(title, icon, count, expanded) { onToggle(title) }
    }
    if (expanded) {
        items(count = rows.size, key = { "$title:$it" }, contentType = { title }) { index ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                content(rows[index])
            }
        }
    }
}

@Composable
private fun BackupSectionHeader(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    count: Int,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceContainer
    ) {
        ListItem(
            modifier = Modifier.clickable(
                onClickLabel = if (expanded) "Collapse $title" else "Expand $title",
                onClick = onToggle
            ),
            headlineContent = { Text(title) },
            leadingContent = { Icon(icon, contentDescription = null, tint = colors.onSurfaceVariant) },
            trailingContent = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(count.toString(), style = MaterialTheme.typography.labelLarge)
                    Icon(
                        if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null
                    )
                }
            },
            colors = ListItemDefaults.colors(containerColor = colors.surfaceContainer)
        )
    }
}

private fun formatDate(timestamp: Long): String {
    return if (timestamp > 0) {
        SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(timestamp))
    } else {
        "Unknown date"
    }
}

private fun formatCompletionDate(dateString: String): String {
    return try {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(dateString)
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(date ?: Date())
    } catch (e: Exception) {
        dateString
    }
}

