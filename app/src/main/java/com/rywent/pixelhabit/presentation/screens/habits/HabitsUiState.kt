package com.rywent.pixelhabit.presentation.screens.habits

import com.rywent.pixelhabit.data.local.entity.HabitCompletionEntity
import com.rywent.pixelhabit.presentation.components.habit.HabitData
import com.rywent.pixelhabit.presentation.screens.habits.components.HabitsFilter
import com.rywent.pixelhabit.presentation.screens.habits.components.LifestyleData
import com.rywent.pixelhabit.presentation.screens.habits.components.LifestyleSort
import com.rywent.pixelhabit.presentation.screens.habits.components.QuestData
import com.rywent.pixelhabit.presentation.screens.habits.components.QuestSort
import java.time.LocalDate


data class HabitsUIState(
    val selectedTabIndex: Int = 0,  // 0 = Habits, 1 = Lifestyle, 2 = Quests
    val selectedHabitId: String? = null,
    val selectedLifestyleId: String? = null,
    val selectedQuestId: String? = null,

    val showCreateHabitPanel: Boolean = false,
    val showCreateLifestylePanel: Boolean = false,
    val showCreateQuestPanel: Boolean = false,
    val showHabitDetailsPanel: Boolean = false,
    val showLifestyleDetailsPanel: Boolean = false,
    val showQuestDetailsPanel: Boolean = false,
    val showEditHabitPanel: Boolean = false,
    val showEditLifestylePanel: Boolean = false,
    val showFilterPanel: Boolean = false,

    val allHabits: List<HabitData> = emptyList(),
    val lifestyles: List<LifestyleData> = emptyList(),
    val quests: List<QuestData> = emptyList(),
    val questsLoaded: Boolean = false,
    val questDate: LocalDate = LocalDate.now(),

    val selectedHabit: HabitData? = null,
    val selectedHabitCompletions: List<HabitCompletionEntity> = emptyList(),
    val selectedHabitTodayFocusSeconds: Int = 0,
    val selectedHabitWeeklyFocusSeconds: Int = 0,
    val editingHabit: HabitData? = null,
    val currentFilter: HabitsFilter = HabitsFilter.all(),

    val selectedLifestyle: LifestyleData? = null,
    val editingLifestyle: LifestyleData? = null,
    val lifestyleSort: LifestyleSort = LifestyleSort.Name,
    val newHabitLifestyleId: String? = null,
    val isMovingLifestyleHabits: Boolean = false,
    val lifestyleError: String? = null,

    val selectedQuest: QuestData? = null,
    val editingQuest: QuestData? = null,
    val questTemplate: QuestData? = null,
    val questSort: QuestSort = QuestSort.Schedule,
    val checkingInQuestIds: Set<String> = emptySet(),
    val questCheckInErrors: Set<String> = emptySet(),
    val isSavingQuest: Boolean = false,
    val questSaveError: String? = null,


    val completionRate: Float = 0f,
    val totalHabitCount: Int = 0,
    val habitsCompleted: Int = 0,
    val avgFocusTime: Int = 0,


    val isLoading: Boolean = false,
    val error: String? = null
) {
    val isFormOpen: Boolean
        get() = showCreateHabitPanel || showCreateLifestylePanel || showCreateQuestPanel ||
            showEditHabitPanel || showEditLifestylePanel || editingQuest != null
}
