package com.rywent.pixelhabit.presentation.components.panels

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rywent.pixelhabit.data.utils.QuestUtils
import com.rywent.pixelhabit.presentation.components.customElements.ErrorPanel
import com.rywent.pixelhabit.presentation.components.customElements.PixelSliderProgress
import com.rywent.pixelhabit.presentation.screens.habits.components.QuestData
import com.rywent.pixelhabit.presentation.screens.habits.creationPanels.habits.ColorPickerScreen
import com.rywent.pixelhabit.presentation.screens.habits.creationPanels.habits.FullIconPicker
import com.rywent.pixelhabit.presentation.screens.habits.creationPanels.quests.FailureMode
import com.rywent.pixelhabit.presentation.screens.habits.creationPanels.quests.QuestDatePickerContent
import com.rywent.pixelhabit.presentation.screens.habits.creationPanels.quests.QuickDaysContent
import com.rywent.pixelhabit.presentation.screens.habits.creationPanels.quests.StepQuestFailureMode
import com.rywent.pixelhabit.presentation.screens.habits.creationPanels.quests.StepQuestNameAndIcon
import com.rywent.pixelhabit.presentation.screens.habits.creationPanels.quests.StepNavigationBar
import com.rywent.pixelhabit.presentation.screens.habits.creationPanels.quests.StepQuestDescription
import com.rywent.pixelhabit.presentation.screens.habits.creationPanels.quests.StepQuestDuration
import com.rywent.pixelhabit.presentation.screens.habits.creationPanels.quests.StepQuestPreview
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateQuestPanel(
    onDismiss: () -> Unit,
    onSaveQuest: (QuestData) -> Unit,
    editingQuest: QuestData? = null,
    template: QuestData? = null,
    isSaving: Boolean = false,
    saveError: String? = null
) {
    val isEditing = editingQuest != null
    val isFinished = editingQuest?.let { it.isCompleted || it.isFailed } == true
    val steps = when {
        !isEditing -> listOf(0, 1, 2, 3, 4)
        isFinished -> listOf(0, 1, 4)
        else -> listOf(0, 1, 2, 4)
    }
    val pagerState = rememberPagerState(pageCount = { steps.size })
    val coroutineScope = rememberCoroutineScope()
    val currentStep = pagerState.currentPage
    val page = steps[currentStep]
    val today = LocalDate.now()
    val originalStart = editingQuest?.startDate?.let(QuestUtils::parseSavedDate) ?: today
    val defaultColor = MaterialTheme.colorScheme.primary
    val initial = editingQuest ?: template

    var questName by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var questDescription by remember(initial?.id) { mutableStateOf(initial?.description.orEmpty()) }
    var selectedIcon by remember(initial?.id) { mutableStateOf(initial?.icon ?: Icons.Outlined.Explore) }
    var selectedColor by remember(initial?.id) { mutableStateOf(initial?.iconColor ?: defaultColor) }
    var totalDays by remember(initial?.id) { mutableIntStateOf(initial?.totalDays ?: 7) }
    var startDate by remember(initial?.id) { mutableStateOf(originalStart) }
    var failureMode by remember(initial?.id) { mutableStateOf(initial?.failureMode ?: FailureMode.SHIFT) }
    val questId = remember(initial?.id) { editingQuest?.id ?: UUID.randomUUID().toString() }
    val completedDays = editingQuest?.completedDays ?: 0
    val minimumDuration = (completedDays + 1).coerceAtMost(365)
    val canChangeStart = QuestUtils.canEditStartDate(
        originalStart, completedDays, editingQuest?.skippedDays ?: 0, isFinished, today
    )
    val endDate = if (editingQuest != null && startDate == originalStart && totalDays == editingQuest.totalDays) {
        editingQuest.endDate
    } else {
        startDate.plusDays(totalDays - 1L + (editingQuest?.skippedDays ?: 0)).toString()
    }
    val draft = QuestData(
        id = questId,
        name = questName.trim().ifBlank { "New Quest" },
        description = questDescription,
        icon = selectedIcon,
        iconColor = selectedColor,
        totalDays = totalDays,
        currentDay = editingQuest?.currentDay ?: 1,
        daysLeft = totalDays - completedDays,
        startDate = startDate.toString(),
        endDate = endDate,
        isCompleted = editingQuest?.isCompleted == true,
        completionPercent = QuestUtils.calculateCompletionPercent(completedDays, totalDays),
        failureMode = failureMode,
        isFailed = editingQuest?.isFailed == true,
        lastCompletionDate = editingQuest?.lastCompletionDate,
        skippedDays = editingQuest?.skippedDays ?: 0,
        checkInDates = editingQuest?.checkInDates.orEmpty()
    )

    var showIconPicker by remember { mutableStateOf(false) }
    var showColorPicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showQuickDaysDialog by remember { mutableStateOf(false) }
    var showError by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    val hasChanges = questName != initial?.name.orEmpty() ||
        questDescription != initial?.description.orEmpty() ||
        selectedIcon != (initial?.icon ?: Icons.Outlined.Explore) ||
        selectedColor != (initial?.iconColor ?: defaultColor) ||
        totalDays != (initial?.totalDays ?: 7) ||
        startDate != originalStart ||
        failureMode != (initial?.failureMode ?: FailureMode.SHIFT)

    DraftFormSheet(
        onDismiss = onDismiss,
        hasChanges = hasChanges,
        isSaving = isSaving,
        onPreviousStep = if (currentStep > 0) {
            { coroutineScope.launch { pagerState.animateScrollToPage(currentStep - 1) } }
        } else null
    ) { requestClose ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (page) {
                        0 -> if (isEditing) "Edit Quest" else "New Quest"
                        1 -> "Description"
                        2 -> "Duration"
                        3 -> "Quest Rules"
                        else -> "Ready?"
                    },
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Medium
                )
                IconButton(onClick = requestClose, enabled = !isSaving) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            PixelSliderProgress(
                currentStep = currentStep,
                totalSteps = steps.size,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (showError || saveError != null) {
                ErrorPanel(
                    message = if (showError) errorMessage else saveError.orEmpty(),
                    autoHide = saveError == null,
                    onDismissed = {
                        showError = false
                        errorMessage = ""
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            HorizontalPager(
                state = pagerState,
                userScrollEnabled = false,
                modifier = Modifier.weight(1f)
            ) { pageIndex ->
                when (steps[pageIndex]) {
                    0 -> StepQuestNameAndIcon(
                        name = questName,
                        onNameChange = {
                            questName = it
                            if (it.isNotBlank()) {
                                showError = false
                                errorMessage = ""
                            }
                        },
                        selectedIcon = selectedIcon,
                        selectedColor = selectedColor,
                        onIconSelected = { selectedIcon = it },
                        onColorSelected = { selectedColor = it },
                        onMoreIconsClick = { showIconPicker = true },
                        onMoreColorsClick = { showColorPicker = true }
                    )

                    1 -> StepQuestDescription(
                        description = questDescription,
                        onDescriptionChange = { questDescription = it },
                        color = selectedColor
                    )

                    2 -> StepQuestDuration(
                        totalDays = totalDays,
                        onTotalDaysChange = { totalDays = it.coerceIn(minimumDuration, 365) },
                        minimumDuration = minimumDuration,
                        startDate = startDate,
                        onStartDateClick = if (canChangeStart) ({ showDatePicker = true }) else null,
                        onQuickSelectClick = { showQuickDaysDialog = true },
                        color = selectedColor
                    )

                    3 -> StepQuestFailureMode(
                        selectedMode = failureMode,
                        onModeSelected = { failureMode = it },
                        color = selectedColor
                    )

                    4 -> StepQuestPreview(
                        quest = draft,
                        isEditing = isEditing,
                        isSaving = isSaving,
                        onSaveClick = {
                            if (questName.isBlank()) {
                                errorMessage = "Enter quest name"
                                showError = true
                            } else if (canChangeStart && startDate.isBefore(LocalDate.now())) {
                                errorMessage = "Choose a start date from today onwards"
                                showError = true
                            } else {
                                onSaveQuest(draft)
                            }
                        }
                    )
                }
            }

            StepNavigationBar(
                currentStep = currentStep,
                totalSteps = steps.size,
                onNext = {
                    var canProceed = true

                    when (page) {
                        0 -> {
                            if (questName.isBlank()) {
                                errorMessage = "Enter quest name"
                                showError = true
                                canProceed = false
                            } else {
                                showError = false
                                errorMessage = ""
                            }
                        }

                        1 -> {
                            if (questDescription.length > 200) {
                                errorMessage = "Description is too long (max 200 chars)"
                                showError = true
                                canProceed = false
                            } else {
                                showError = false
                                errorMessage = ""
                            }
                        }

                        2 -> {
                            if (totalDays !in minimumDuration..365) {
                                errorMessage = "Choose a duration from $minimumDuration to 365 days"
                                showError = true
                                canProceed = false
                            } else {
                                showError = false
                                errorMessage = ""
                            }
                        }
                    }

                    if (canProceed && currentStep < steps.lastIndex) {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(currentStep + 1)
                        }
                    }
                },
                onBack = {
                    if (!isSaving && currentStep > 0) {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(currentStep - 1)
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showIconPicker) {
        ModalBottomSheet(
            onDismissRequest = { showIconPicker = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            dragHandle = null
        ) {
            FullIconPicker(
                selectedIcon = selectedIcon,
                selectedColor = selectedColor,
                onIconSelected = {
                    selectedIcon = it
                    showIconPicker = false
                },
                onDismiss = { showIconPicker = false }
            )
        }
    }

    if (showColorPicker) {
        ModalBottomSheet(
            onDismissRequest = { showColorPicker = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            dragHandle = null
        ) {
            ColorPickerScreen(
                selectedColor = selectedColor,
                onColorSelected = {
                    selectedColor = it
                    showColorPicker = false
                },
                onDismiss = { showColorPicker = false }
            )
        }
    }

    if (showDatePicker) {
        ModalBottomSheet(
            onDismissRequest = { showDatePicker = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            dragHandle = null
        ) {
            QuestDatePickerContent(
                initialDate = startDate,
                onDateSelected = {
                    startDate = it
                    showDatePicker = false
                },
                onDismiss = { showDatePicker = false }
            )
        }
    }

    if (showQuickDaysDialog) {
        ModalBottomSheet(
            onDismissRequest = { showQuickDaysDialog = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            dragHandle = null
        ) {
            QuickDaysContent(
                onDaysSelected = {
                    totalDays = it.coerceIn(minimumDuration, 365)
                    showQuickDaysDialog = false
                },
                onDismiss = { showQuickDaysDialog = false }
            )
        }
    }
}
