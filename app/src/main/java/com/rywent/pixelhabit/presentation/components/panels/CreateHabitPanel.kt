package com.rywent.pixelhabit.presentation.components.panels

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rywent.pixelhabit.data.utils.HabitTarget
import com.rywent.pixelhabit.data.utils.HabitTargetPeriod
import com.rywent.pixelhabit.data.utils.NO_HABIT_SCHEDULE
import com.rywent.pixelhabit.presentation.components.customElements.ErrorPanel
import com.rywent.pixelhabit.presentation.components.customElements.PixelSliderProgress
import com.rywent.pixelhabit.presentation.components.habit.HabitData
import com.rywent.pixelhabit.presentation.screens.habits.components.LifestyleData
import com.rywent.pixelhabit.presentation.screens.habits.creationPanels.habits.ColorPickerScreen
import com.rywent.pixelhabit.presentation.screens.habits.creationPanels.habits.FullIconPicker
import com.rywent.pixelhabit.presentation.screens.habits.creationPanels.habits.StepCategory
import com.rywent.pixelhabit.presentation.screens.habits.creationPanels.habits.StepDescription
import com.rywent.pixelhabit.presentation.screens.habits.creationPanels.habits.StepFrequency
import com.rywent.pixelhabit.presentation.screens.habits.creationPanels.habits.StepNameAndIcon
import com.rywent.pixelhabit.presentation.screens.habits.creationPanels.habits.StepNavigationBar
import com.rywent.pixelhabit.presentation.screens.habits.creationPanels.habits.StepPreviewAndCreate
import com.rywent.pixelhabit.presentation.screens.habits.creationPanels.habits.StepTimeOfDay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitFormPanel(
    onDismiss: () -> Unit,
    lifestyles: List<LifestyleData>,
    onCreateLifestyle: suspend (LifestyleData) -> Unit,
    onSave: (HabitData) -> Unit,
    editingHabit: HabitData? = null,
    initialLifestyleId: String? = null
) {
    val isEditing = editingHabit != null
    val defaultCategory = lifestyles.firstOrNull { it.id == (editingHabit?.lifestyleId ?: initialLifestyleId) }
        ?: lifestyles.firstOrNull()
        ?: LifestyleData(
            id = "", name = "Other", description = "", icon = Icons.Default.Favorite,
            iconColor = Color(0xFF4CAF50), category = "", createdDate = "", isActive = true
        )


    var habitName by remember(editingHabit) { mutableStateOf(editingHabit?.name ?: "") }
    var habitDescription by remember(editingHabit) { mutableStateOf(editingHabit?.description ?: "") }
    var selectedIcon by remember(editingHabit) { mutableStateOf(editingHabit?.icon ?: Icons.Default.Favorite) }
    var selectedColor by remember(editingHabit) { mutableStateOf(editingHabit?.habitColor ?: Color(0xFF4CAF50)) }
    var selectedCategory by remember(editingHabit?.id, initialLifestyleId) {
        mutableStateOf(
            lifestyles.firstOrNull { it.id == editingHabit?.lifestyleId }
                ?: lifestyles.firstOrNull { it.name == editingHabit?.lifestyleName }
                ?: defaultCategory
        )
    }

    val initialTarget = HabitTarget.parse(editingHabit?.frequency.orEmpty())
    val initialFrequency = when {
        initialTarget?.period == HabitTargetPeriod.Week -> "weekly_goal"
        initialTarget?.period == HabitTargetPeriod.Month -> "monthly_goal"
        editingHabit?.frequency == NO_HABIT_SCHEDULE -> "anytime"
        editingHabit?.frequency == "Every day" -> "every_day"
        editingHabit?.frequency == "Weekdays" -> "weekdays"
        editingHabit?.frequency == "Weekends" -> "weekends"
        editingHabit?.frequency == "Every other day" -> "every_other_day"
        editingHabit?.customDays?.isNotBlank() == true || editingHabit?.frequency?.contains(",") == true -> "custom"
        else -> "anytime"
    }

    var selectedFrequency by remember(editingHabit) { mutableStateOf(initialFrequency) }
    var selectedCustomDays by remember(editingHabit) {
        mutableStateOf(
            editingHabit?.customDays?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
        )
    }

    var targetCount by remember(editingHabit) { mutableStateOf(initialTarget?.count ?: 3) }
    val habitId = remember(editingHabit?.id) { editingHabit?.id ?: UUID.randomUUID().toString() }
    val initialTimeOfDay = editingHabit?.timeOfDay?.lowercase() ?: "anytime"
    var selectedTimeOfDay by remember(editingHabit) { mutableStateOf(initialTimeOfDay) }
    var selectedSpecificTime by remember(editingHabit) { mutableStateOf(editingHabit?.specificTime) }

    var showIconPicker by remember { mutableStateOf(false) }
    var showColorPicker by remember { mutableStateOf(false) }
    var showNewCategory by remember { mutableStateOf(false) }
    var categoryDraft by remember { mutableStateOf("") }
    var categoryError by remember { mutableStateOf<String?>(null) }
    var savingCategory by remember { mutableStateOf(false) }

    val pagerState = rememberPagerState(pageCount = { 6 })
    val coroutineScope = rememberCoroutineScope()
    val currentStage = pagerState.currentPage

    var nameError by remember { mutableStateOf<String?>(null) }
    var frequencyError by remember { mutableStateOf<String?>(null) }
    var isNameErrorShowing by remember { mutableStateOf(false) }
    var isFrequencyErrorShowing by remember { mutableStateOf(false) }

    BackHandler(onBack = onDismiss)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        sheetGesturesEnabled = false,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isEditing) "Edit Habit" else "New Habit",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Medium
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            nameError?.let { error ->
                ErrorPanel(
                    message = error,
                    onDismissed = {
                        nameError = null
                        isNameErrorShowing = false
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            frequencyError?.let { error ->
                ErrorPanel(
                    message = error,
                    onDismissed = {
                        frequencyError = null
                        isFrequencyErrorShowing = false
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            PixelSliderProgress(
                currentStep = currentStage,
                totalSteps = 6,
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalPager(
                state = pagerState,
                userScrollEnabled = false,
                modifier = Modifier.weight(1f)
            ) { page ->
                when (page) {
                    0 -> {
                        StepNameAndIcon(
                            name = habitName,
                            onNameChange = {
                                habitName = it
                                if (it.isNotBlank()) nameError = null
                            },
                            selectedIcon = selectedIcon,
                            selectedColor = selectedColor,
                            onIconSelected = { selectedIcon = it },
                            onColorSelected = { selectedColor = it },
                            onMoreIconsClick = { showIconPicker = true },
                            onMoreColorsClick = { showColorPicker = true }
                        )
                    }
                    1 -> StepDescription(
                        selectedColor = selectedColor,
                        description = habitDescription,
                        onDescriptionChange = { habitDescription = it }
                    )

                    2 -> StepCategory(
                        lifestyles = lifestyles,
                        selectedCategoryId = selectedCategory.id,
                        onCategorySelected = { selectedCategory = it },
                        onCreateCategory = {
                            categoryDraft = ""
                            categoryError = null
                            showNewCategory = true
                        }
                    )

                    3 -> StepFrequency(
                        selectedFrequency = selectedFrequency,
                        selectedCustomDays = selectedCustomDays,
                        targetCount = targetCount,
                        onTargetCountChange = { targetCount = it },
                        onFrequencySelected = {
                            selectedFrequency = it
                            if (it == "weekly_goal") targetCount = targetCount.coerceAtMost(7)
                        },
                        onCustomDaysSelected = { selectedCustomDays = it }
                    )

                    4 -> StepTimeOfDay(
                        selectedTimeOfDay = selectedTimeOfDay,
                        selectedSpecificTime = selectedSpecificTime,
                        onTimeOfDaySelected = {
                            selectedTimeOfDay = it
                            if (it == "anytime") {
                                selectedSpecificTime = null
                            }
                        },
                        onSpecificTimeSelected = { selectedSpecificTime = it }
                    )

                    5 -> {
                        val target = when (selectedFrequency) {
                            "weekly_goal" -> HabitTarget(targetCount, HabitTargetPeriod.Week)
                            "monthly_goal" -> HabitTarget(targetCount, HabitTargetPeriod.Month)
                            else -> null
                        }
                        val days = when (selectedFrequency) {
                            "every_day" -> listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                            "weekdays" -> listOf("Mon", "Tue", "Wed", "Thu", "Fri")
                            "weekends" -> listOf("Sat", "Sun")
                            "every_other_day" -> listOf("Mon", "Wed", "Fri", "Sun")
                            "custom" -> selectedCustomDays
                            else -> emptyList()
                        }
                        val frequency = when (selectedFrequency) {
                            "every_day" -> "Every day"
                            "weekdays" -> "Weekdays"
                            "weekends" -> "Weekends"
                            "every_other_day" -> "Every other day"
                            "custom" -> days.take(3).joinToString(",") { it.take(2) } +
                                if (days.size > 3) ", +${days.size - 3}d" else ""
                            else -> target?.label() ?: NO_HABIT_SCHEDULE
                        }
                        val habit = HabitData(
                            id = habitId,
                            description = habitDescription,
                            name = habitName.trim(),
                            icon = selectedIcon,
                            frequency = frequency,
                            timeOfDay = selectedTimeOfDay.replaceFirstChar { it.uppercase() },
                            timeOfDayIcon = when (selectedTimeOfDay) {
                                "morning" -> Icons.Default.WbSunny
                                "afternoon" -> Icons.Default.WbTwilight
                                "evening" -> Icons.Default.NightlightRound
                                else -> Icons.Default.Schedule
                            },
                            specificTime = selectedSpecificTime,
                            customDays = days.joinToString(",").ifBlank { null },
                            lifestyleName = selectedCategory.name,
                            lifestyleId = selectedCategory.id.ifBlank { null },
                            lifestyleColor = selectedCategory.iconColor,
                            habitColor = selectedColor,
                            lifestyleIcon = selectedCategory.icon,
                            weeklyProgress = editingHabit?.weeklyProgress ?: 0f,
                            weeklyDone = editingHabit?.weeklyDone ?: 0,
                            weeklyGoal = if (target?.period == HabitTargetPeriod.Week) target.count else days.size,
                            currentStreak = editingHabit?.currentStreak ?: 0,
                            bestStreak = editingHabit?.bestStreak ?: 0,
                            createdAt = editingHabit?.createdAt ?: System.currentTimeMillis()
                        )
                        StepPreviewAndCreate(habit = habit, isEditing = isEditing) {
                            onSave(habit)
                            onDismiss()
                        }
                    }
                }
            }

            StepNavigationBar(
                currentStep = currentStage,
                totalSteps = 6,
                onNext = {
                    var canProceed = true

                    when (currentStage) {
                        0 -> {
                            if (habitName.isBlank()) {
                                if (!isNameErrorShowing) {
                                    nameError = "Habit name cannot be empty"
                                    isNameErrorShowing = true
                                }
                                canProceed = false
                            } else {
                                nameError = null
                                isNameErrorShowing = false
                            }
                        }
                        3 -> {
                            if (selectedFrequency == "custom" && selectedCustomDays.isEmpty()) {
                                if (!isFrequencyErrorShowing) {
                                    frequencyError = "Select at least one day"
                                    isFrequencyErrorShowing = true
                                }
                                canProceed = false
                            } else {
                                frequencyError = null
                                isFrequencyErrorShowing = false
                            }
                        }
                    }

                    if (canProceed && currentStage < 5) {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(currentStage + 1)
                        }
                    }
                },
                onBack = {
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(currentStage - 1)
                    }
                }
            )
        }
    }

    if (showNewCategory) {
        AlertDialog(
            onDismissRequest = { if (!savingCategory) showNewCategory = false },
            title = { Text("New category") },
            text = {
                OutlinedTextField(
                    value = categoryDraft,
                    onValueChange = {
                        categoryDraft = it.take(48)
                        categoryError = null
                    },
                    label = { Text("Category name") },
                    singleLine = true,
                    enabled = !savingCategory,
                    isError = categoryError != null,
                    supportingText = categoryError?.let { error -> { Text(error) } }
                )
            },
            confirmButton = {
                TextButton(
                    enabled = categoryDraft.isNotBlank() && !savingCategory,
                    onClick = {
                        val name = categoryDraft.trim()
                        if (lifestyles.any { it.name.equals(name, ignoreCase = true) }) {
                            categoryError = "This category already exists"
                        } else {
                            val category = LifestyleData(
                                id = UUID.randomUUID().toString(),
                                name = name,
                                icon = selectedIcon,
                                iconColor = selectedColor
                            )
                            savingCategory = true
                            coroutineScope.launch {
                                try {
                                    onCreateLifestyle(category)
                                    selectedCategory = category
                                    showNewCategory = false
                                } catch (error: CancellationException) {
                                    throw error
                                } catch (_: Exception) {
                                    categoryError = "Couldn't create the category. Try again."
                                } finally {
                                    savingCategory = false
                                }
                            }
                        }
                    }
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(
                    enabled = !savingCategory,
                    onClick = { showNewCategory = false }
                ) { Text("Cancel") }
            }
        )
    }

    if (showIconPicker) {
        ModalBottomSheet(
            onDismissRequest = { showIconPicker = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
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
}

@Composable
fun CreateHabitPanel(
    onDismiss: () -> Unit,
    lifestyles: List<LifestyleData>,
    onHabitCreated: (HabitData) -> Unit,
    onCreateLifestyle: suspend (LifestyleData) -> Unit,
    initialLifestyleId: String? = null
) {
    HabitFormPanel(
        onDismiss = onDismiss,
        lifestyles = lifestyles,
        onSave = onHabitCreated,
        onCreateLifestyle = onCreateLifestyle,
        initialLifestyleId = initialLifestyleId
    )
}
