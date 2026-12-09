package com.rywent.pixelhabit.presentation.components.panels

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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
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
import com.rywent.pixelhabit.presentation.components.customElements.ErrorPanel
import com.rywent.pixelhabit.presentation.components.customElements.PixelSliderProgress
import com.rywent.pixelhabit.presentation.screens.habits.components.LifestyleData
import com.rywent.pixelhabit.presentation.screens.habits.creationPanels.habits.ColorPickerScreen
import com.rywent.pixelhabit.presentation.screens.habits.creationPanels.habits.FullIconPicker
import com.rywent.pixelhabit.presentation.screens.habits.creationPanels.lifestyles.StepCategoryAndDescription
import com.rywent.pixelhabit.presentation.screens.habits.creationPanels.lifestyles.StepNameAndIcon
import com.rywent.pixelhabit.presentation.screens.habits.creationPanels.lifestyles.StepNavigationBar
import com.rywent.pixelhabit.presentation.screens.habits.creationPanels.lifestyles.StepPreview
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LifestyleFormPanel(
    onDismiss: () -> Unit,
    onSave: suspend (LifestyleData) -> Unit,
    editingLifestyle: LifestyleData? = null,
    existingLifestyles: List<LifestyleData> = emptyList()
) {
    val isEditing = editingLifestyle != null
    val defaultColor = Color(0xFF4CAF50)

    var lifestyleName by remember(editingLifestyle) { mutableStateOf(editingLifestyle?.name ?: "") }
    var selectedIcon by remember(editingLifestyle) { mutableStateOf(editingLifestyle?.icon ?: Icons.Default.Favorite) }
    var selectedColor by remember(editingLifestyle) { mutableStateOf(editingLifestyle?.iconColor ?: defaultColor) }
    var lifestyleCategory by remember(editingLifestyle) { mutableStateOf(editingLifestyle?.category ?: "") }
    var lifestyleDescription by remember(editingLifestyle) { mutableStateOf(editingLifestyle?.description ?: "") }

    var showIconPicker by remember { mutableStateOf(false) }
    var showColorPicker by remember { mutableStateOf(false) }

    val pagerState = rememberPagerState(pageCount = { 3 })
    val totalSteps = 3
    val coroutineScope = rememberCoroutineScope()
    val currentStage = pagerState.currentPage

    var nameError by remember { mutableStateOf<String?>(null) }
    var isNameErrorShowing by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    fun isNameUnique(name: String): Boolean {
        if (name.isBlank()) return false
        return if (isEditing) {
            existingLifestyles.none { it.name.equals(name, ignoreCase = true) && it.id != editingLifestyle.id }
        } else {
            existingLifestyles.none { it.name.equals(name, ignoreCase = true) }
        }
    }

    val hasChanges = lifestyleName != editingLifestyle?.name.orEmpty() ||
        lifestyleDescription != editingLifestyle?.description.orEmpty() ||
        lifestyleCategory != editingLifestyle?.category.orEmpty() ||
        selectedIcon != (editingLifestyle?.icon ?: Icons.Default.Favorite) ||
        selectedColor != (editingLifestyle?.iconColor ?: defaultColor)

    DraftFormSheet(
        onDismiss = onDismiss,
        hasChanges = hasChanges,
        isSaving = isSaving
    ) { requestClose ->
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
                    text = if (isEditing) "Edit Lifestyle" else "New Lifestyle",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Medium
                )
                IconButton(onClick = requestClose, enabled = !isSaving) {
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

            PixelSliderProgress(
                currentStep = currentStage,
                totalSteps = totalSteps,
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
                            name = lifestyleName,
                            onNameChange = { newName ->
                                lifestyleName = newName
                                if (isNameUnique(newName) && newName.isNotBlank()) {
                                    nameError = null
                                    isNameErrorShowing = false
                                }
                            },
                            selectedIcon = selectedIcon,
                            selectedColor = selectedColor,
                            onIconSelected = { selectedIcon = it },
                            onColorSelected = { selectedColor = it },
                            onMoreIconsClick = { showIconPicker = true },
                            onMoreColorsClick = { showColorPicker = true }
                        )
                    }
                    1 -> {
                        StepCategoryAndDescription(
                            name = lifestyleName,
                            selectedIcon = selectedIcon,
                            selectedColor = selectedColor,
                            category = lifestyleCategory,
                            onCategoryChange = { lifestyleCategory = it },
                            description = lifestyleDescription,
                            onDescriptionChange = { lifestyleDescription = it }
                        )
                    }
                    2 -> {
                        StepPreview(
                            name = lifestyleName,
                            selectedIcon = selectedIcon,
                            selectedColor = selectedColor,
                            category = lifestyleCategory,
                            description = lifestyleDescription,
                            onSave = {
                                if (isSaving) return@StepPreview
                                if (!isNameUnique(lifestyleName.trim())) {
                                    nameError = "Lifestyle with name '$lifestyleName' already exists"
                                    isNameErrorShowing = true
                                    return@StepPreview
                                }

                                val lifestyle = LifestyleData(
                                    id = editingLifestyle?.id ?: UUID.randomUUID().toString(),
                                    name = lifestyleName.trim(),
                                    description = lifestyleDescription,
                                    icon = selectedIcon,
                                    iconColor = selectedColor,
                                    category = lifestyleCategory,
                                    createdDate = editingLifestyle?.createdDate
                                        ?: SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date()),
                                    isActive = editingLifestyle?.isActive ?: true
                                )
                                isSaving = true
                                coroutineScope.launch {
                                    try {
                                        onSave(lifestyle)
                                        onDismiss()
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (_: Exception) {
                                        nameError = "Couldn’t save the Lifestyle. Try again."
                                    } finally {
                                        isSaving = false
                                    }
                                }
                            },
                            isEditing = isEditing
                        )
                    }
                }
            }

            StepNavigationBar(
                currentStep = currentStage,
                totalSteps = totalSteps,
                onNext = {
                    var canProceed = true

                    when (currentStage) {
                        0 -> {
                            when {
                                lifestyleName.isBlank() -> {
                                    if (!isNameErrorShowing) {
                                        nameError = "Lifestyle name cannot be empty"
                                        isNameErrorShowing = true
                                    }
                                    canProceed = false
                                }
                                !isNameUnique(lifestyleName) -> {
                                    if (!isNameErrorShowing) {
                                        nameError = "Lifestyle with name '$lifestyleName' already exists"
                                        isNameErrorShowing = true
                                    }
                                    canProceed = false
                                }
                                else -> {
                                    nameError = null
                                    isNameErrorShowing = false
                                }
                            }
                        }
                    }

                    if (canProceed && currentStage < totalSteps - 1) {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(currentStage + 1)
                        }
                    }
                },
                onBack = {
                    if (isSaving) return@StepNavigationBar
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(currentStage - 1)
                    }
                },
                modifier = Modifier.padding(bottom = 20.dp)
            )
        }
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
fun CreateLifestylePanel(
    onDismiss: () -> Unit,
    onLifestyleCreated: suspend (LifestyleData) -> Unit,
    existingLifestyles: List<LifestyleData> = emptyList()
) {
    LifestyleFormPanel(
        onDismiss = onDismiss,
        onSave = onLifestyleCreated,
        editingLifestyle = null,
        existingLifestyles = existingLifestyles
    )
}