package com.rywent.pixelhabit.presentation.screens.habits

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rywent.pixelhabit.data.local.entity.HabitCompletionEntity
import com.rywent.pixelhabit.data.local.entity.LifestyleEntity
import com.rywent.pixelhabit.data.mapper.toEntity
import com.rywent.pixelhabit.data.mapper.toHabitData
import com.rywent.pixelhabit.data.mapper.toLifestyleData
import com.rywent.pixelhabit.data.mapper.toPath
import com.rywent.pixelhabit.data.mapper.toQuestData
import com.rywent.pixelhabit.data.repository.FocusRepository
import com.rywent.pixelhabit.data.repository.HabitRepository
import com.rywent.pixelhabit.data.repository.LifestyleRepository
import com.rywent.pixelhabit.data.repository.QuestRepository
import com.rywent.pixelhabit.data.utils.isScheduledDay
import com.rywent.pixelhabit.notifications.habit.HabitNotificationScheduler
import com.rywent.pixelhabit.presentation.components.habit.HabitData
import com.rywent.pixelhabit.presentation.screens.habits.components.HabitsFilter
import com.rywent.pixelhabit.presentation.screens.habits.components.LifestyleData
import com.rywent.pixelhabit.presentation.screens.habits.components.LifestyleSort
import com.rywent.pixelhabit.presentation.screens.habits.components.QuestData
import com.rywent.pixelhabit.presentation.screens.habits.components.QuestSort
import com.rywent.pixelhabit.presentation.screens.habits.components.QuestStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class HabitsViewModel @Inject constructor(
    private val habitRepository: HabitRepository,
    private val lifestyleRepository: LifestyleRepository,
    private val questRepository: QuestRepository,
    private val focusRepository: FocusRepository,
    private val notificationScheduler: HabitNotificationScheduler
) : ViewModel() {
    private val _uiState = MutableStateFlow(HabitsUIState())
    val uiState: StateFlow<HabitsUIState> = _uiState.asStateFlow()

    private val userId = "default_user"
    private var habitDataJob: Job? = null
    private var habitsDate: LocalDate? = null

    init {
        loadData()
        refreshHabitsForToday()
        observeFocusStats()
    }

    private fun observeFocusStats() {
        viewModelScope.launch {
            focusRepository.getTodayFocusSeconds().collect { sec ->
                val minutes = sec / 60
                _uiState.update { it.copy(avgFocusTime = minutes) }
            }
        }
    }

    fun onTabSelected(index: Int) {
        _uiState.update { it.copy(selectedTabIndex = index) }
    }

    fun onHabitClick(habitId: String) {
        viewModelScope.launch {
            val habit = habitRepository.getHabitByIdByUserId(habitId, userId)
            val completions = habitRepository.getCompletionsForHabit(habitId).first()

            val todayFocus = focusRepository.getTodayFocusSecondsForHabit(habitId).firstOrNull() ?: 0
            val weeklyFocus = focusRepository.getWeeklyFocusSecondsForHabit(habitId).firstOrNull() ?: 0

            val habitData = habit?.toHabitData()?.withPeriodCounts(completions, LocalDate.now())

            _uiState.update {
                it.copy(
                    selectedHabitId = habitId,
                    selectedHabit = habitData,
                    selectedHabitCompletions = completions,
                    selectedHabitTodayFocusSeconds = todayFocus,
                    selectedHabitWeeklyFocusSeconds = weeklyFocus,
                    showHabitDetailsPanel = true
                )
            }
        }
    }

    fun onHabitDelete(habit: HabitData) {
        viewModelScope.launch {
            habitRepository.deleteHabit(habit.id)
            notificationScheduler.cancelHabitReminders(habit.id)
            onHabitDetailDismiss()
        }
    }

    fun onHabitDetailDismiss() {
        _uiState.update {
            it.copy(
                showHabitDetailsPanel = false,
                selectedHabitId = null,
                selectedHabit = null,
                selectedHabitCompletions = emptyList(),
                selectedHabitTodayFocusSeconds = 0,
                selectedHabitWeeklyFocusSeconds = 0
            )
        }
    }

    fun onHabitEditClick(habit: HabitData) {
        _uiState.update { it.copy(
            showEditHabitPanel = true,
            editingHabit = habit
        )}
    }

    fun onDismissEditHabitPanel() {
        _uiState.update { it.copy(
            showEditHabitPanel = false,
            editingHabit = null
        )}
    }

    fun updateHabit(updatedHabit: HabitData) {
        viewModelScope.launch {
            val habitEntity = habitRepository.updateHabit(updatedHabit.toEntity(userId)) ?: return@launch
            notificationScheduler.scheduleHabitReminder(habitEntity)

            onDismissEditHabitPanel()

            if (_uiState.value.showHabitDetailsPanel && _uiState.value.selectedHabitId != null) {
                val freshHabit = habitRepository.getHabitByIdByUserId(
                    _uiState.value.selectedHabitId!!,
                    userId
                )
                val completions = habitRepository.getCompletionsForHabit(
                    _uiState.value.selectedHabitId!!
                ).first()

                _uiState.update { state ->
                    state.copy(
                        selectedHabit = freshHabit?.toHabitData()?.withPeriodCounts(completions, LocalDate.now()),
                        selectedHabitCompletions = completions
                    )
                }
            }
        }
    }

    fun onFilterClick() {
        _uiState.update { it.copy(showFilterPanel = true) }
    }

    fun onFilterDismiss() {
        _uiState.update { it.copy(showFilterPanel = false) }
    }

    fun onFilterSelected(filter: HabitsFilter) {
        _uiState.update { it.copy(
            currentFilter = filter,
            showFilterPanel = false
        )}
    }

    fun sortLifestyles(sort: LifestyleSort) {
        _uiState.update { it.copy(lifestyleSort = sort) }
    }

    fun sortQuests(sort: QuestSort) {
        _uiState.update { it.copy(questSort = sort) }
    }

    fun onLifestyleClick(lifestyleId: String) {
        _uiState.update { state ->
            val lifestyle = state.lifestyles.firstOrNull { it.id == lifestyleId } ?: return@update state
            state.copy(
                selectedLifestyleId = lifestyleId,
                selectedLifestyle = lifestyle,
                showLifestyleDetailsPanel = true,
                lifestyleError = null
            )
        }
    }

    fun onLifestyleEditClick(lifestyle: LifestyleData) {
        _uiState.update { it.copy(showEditLifestylePanel = true, editingLifestyle = lifestyle) }
    }

    fun onDismissEditLifestylePanel() {
        _uiState.update { it.copy(showEditLifestylePanel = false, editingLifestyle = null) }
    }

    fun setLifestylePinned(lifestyle: LifestyleData) {
        viewModelScope.launch {
            lifestyleRepository.setPinned(userId, lifestyle.id, !lifestyle.isPinned)
        }
    }

    fun moveLifestyleHabits(lifestyleId: String, habitIds: List<String>) {
        if (_uiState.value.isMovingLifestyleHabits || habitIds.isEmpty()) return
        _uiState.update { it.copy(isMovingLifestyleHabits = true, lifestyleError = null) }
        viewModelScope.launch {
            try {
                lifestyleRepository.moveHabits(userId, lifestyleId, habitIds)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update { it.copy(lifestyleError = "Couldn’t move the habits. Try again.") }
            } finally {
                _uiState.update { it.copy(isMovingLifestyleHabits = false) }
            }
        }
    }

    fun onLifestyleDelete(lifestyle: LifestyleData) {
        viewModelScope.launch {
            val fallback = LifestyleEntity(
                id = "default_other",
                name = "Other",
                description = "Default category for uncategorized habits",
                iconPath = Icons.Default.QuestionMark.toPath(),
                iconColorArgb = Color(0xFF9E9E9E).value.toLong(),
                category = "General",
                isActive = true,
                userId = userId
            )
            lifestyleRepository.deleteLifestyle(lifestyle.id, fallback)
            onLifestyleDetailDismiss()
        }
    }

    fun onLifestyleDetailDismiss() {
        _uiState.update {
            it.copy(
                showLifestyleDetailsPanel = false,
                selectedLifestyleId = null,
                selectedLifestyle = null,
                lifestyleError = null
            )
        }
    }

    fun updateLifestyle(updatedLifestyle: LifestyleData) {
        viewModelScope.launch {
            lifestyleRepository.updateLifestyle(updatedLifestyle.toEntity(userId))
            onDismissEditLifestylePanel()
        }
    }

    fun refreshQuestSchedules() {
        viewModelScope.launch {
            questRepository.refreshQuestSchedules(userId)
            _uiState.update { it.copy(questDate = LocalDate.now()) }
        }
    }

    fun onQuestClick(questId: String) {
        viewModelScope.launch {
            questRepository.refreshQuestSchedules(userId)
            val questEntity = questRepository.getQuestById(questId)
            _uiState.update {
                it.copy(
                    selectedQuestId = questId,
                    selectedQuest = questEntity?.toQuestData(),
                    showQuestDetailsPanel = questEntity != null,
                    questDate = LocalDate.now()
                )
            }
        }
    }

    fun onQuestDetailDismiss() {
        _uiState.update {
            it.copy(
                showQuestDetailsPanel = false,
                selectedQuestId = null,
                selectedQuest = null
            )
        }
    }

    fun onIncrementQuestProgress(questId: String) {
        val state = _uiState.value
        val today = LocalDate.now()
        val quest = state.quests.firstOrNull { it.id == questId } ?: return
        if (state.questDate != today) {
            refreshQuestSchedules()
            return
        }
        if (questId in state.checkingInQuestIds || quest.statusOn(today) != QuestStatus.Active ||
            quest.checkedInOn(today)
        ) return
        _uiState.update {
            it.copy(
                checkingInQuestIds = it.checkingInQuestIds + questId,
                questCheckInErrors = it.questCheckInErrors - questId
            )
        }
        viewModelScope.launch {
            try {
                questRepository.incrementQuestProgress(questId, today)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update { it.copy(questCheckInErrors = it.questCheckInErrors + questId) }
            } finally {
                _uiState.update { it.copy(checkingInQuestIds = it.checkingInQuestIds - questId) }
            }
        }
    }

    fun onRunQuestAgain(quest: QuestData) {
        onQuestDetailDismiss()
        _uiState.update {
            it.copy(showCreateQuestPanel = true, questTemplate = quest, questSaveError = null)
        }
    }

    fun onQuestDelete(quest: QuestData) {
        viewModelScope.launch {
            questRepository.deleteQuest(quest.id)
            onQuestDetailDismiss()
        }
    }

    fun onHabitCreateClick(lifestyleId: String? = null) {
        _uiState.update { it.copy(showCreateHabitPanel = true, newHabitLifestyleId = lifestyleId) }
    }

    fun onLifestyleCreateClick() {
        _uiState.update { it.copy(showCreateLifestylePanel = true) }
    }

    fun onQuestCreateClick() {
        _uiState.update { it.copy(showCreateQuestPanel = true, questTemplate = null, questSaveError = null) }
    }

    fun onDismissCreateHabitPanel() {
        _uiState.update { it.copy(showCreateHabitPanel = false, newHabitLifestyleId = null) }
    }

    fun onDismissCreateLifestylePanel() {
        _uiState.update { it.copy(showCreateLifestylePanel = false) }
    }

    fun onQuestEditClick(quest: QuestData) {
        _uiState.update { it.copy(editingQuest = quest, questSaveError = null) }
    }

    fun onDismissQuestForm() {
        _uiState.update {
            if (it.isSavingQuest) it else it.copy(
                showCreateQuestPanel = false,
                editingQuest = null,
                questTemplate = null,
                questSaveError = null
            )
        }
    }

    fun createHabit(habit: HabitData) {
        viewModelScope.launch {
            val habitEntity = habit.toEntity(userId)
            habitRepository.insertHabit(habitEntity)

            notificationScheduler.scheduleHabitReminder(habitEntity)
        }
    }

    fun createLifestyle(lifestyle: LifestyleData) {
        viewModelScope.launch {
            createHabitCategory(lifestyle)
        }
    }

    suspend fun createHabitCategory(category: LifestyleData) {
        lifestyleRepository.insertLifestyle(category.toEntity(userId))
    }

    fun saveQuest(quest: QuestData) {
        val state = _uiState.value
        if (state.isSavingQuest) return
        val editing = state.editingQuest != null
        _uiState.update { it.copy(isSavingQuest = true, questSaveError = null) }

        viewModelScope.launch {
            try {
                val draft = quest.toEntity(userId)
                val saved = if (editing) questRepository.updateQuest(draft) else {
                    questRepository.insertQuest(draft)
                    draft
                }
                if (saved == null) {
                    _uiState.update {
                        it.copy(isSavingQuest = false, questSaveError = "The schedule changed. Open the quest again to edit it.")
                    }
                    return@launch
                }
                _uiState.update {
                    it.copy(
                        isSavingQuest = false,
                        showCreateQuestPanel = false,
                        editingQuest = null,
                        questTemplate = null,
                        selectedQuest = if (it.selectedQuestId == saved.id) saved.toQuestData() else it.selectedQuest
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update { it.copy(isSavingQuest = false, questSaveError = "Couldn’t save the quest. Try again.") }
            }
        }
    }

    private fun loadData() {
        viewModelScope.launch {
            lifestyleRepository.getLifestylesByUserId(userId).collect { lifestyles ->
                val mapped = lifestyles.map { it.toLifestyleData() }
                _uiState.update { state ->
                    state.copy(
                        lifestyles = mapped,
                        selectedLifestyle = mapped.firstOrNull { it.id == state.selectedLifestyleId }
                    )
                }
            }
        }

        viewModelScope.launch {
            questRepository.getAllQuests(userId).collect { quests ->
                val mapped = quests.map { it.toQuestData() }
                _uiState.update { state ->
                    state.copy(
                        quests = mapped,
                        questsLoaded = true,
                        selectedQuest = mapped.firstOrNull { it.id == state.selectedQuestId }
                    )
                }
            }
        }
    }

    fun refreshHabitsForToday() {
        val today = LocalDate.now()
        if (habitsDate == today && habitDataJob?.isActive == true) return
        habitsDate = today
        habitDataJob?.cancel()
        habitDataJob = viewModelScope.launch {
            habitRepository.resetWeeklyProgressIfNeeded(userId)
            habitRepository.refreshStreaks(userId)
            val todayString = today.toString()
            val rangeStart = minOf(today.with(DayOfWeek.MONDAY), today.withDayOfMonth(1)).toString()

            combine(
                habitRepository.getAllHabits(userId),
                habitRepository.getCompletionsByDate(todayString),
                habitRepository.getWeekCompletionsFlow(rangeStart, todayString)
            ) { habits, todayCompletions, periodCompletions ->
                val completedIds = todayCompletions.filter { it.completed }.map { it.habitId }.toSet()
                val completionsByHabit = periodCompletions.groupBy { it.habitId }
                habits.map { entity ->
                    entity.toHabitData().withPeriodCounts(
                        completionsByHabit[entity.id].orEmpty(),
                        today
                    ).copy(
                        isCompletedToday = entity.id in completedIds,
                        isScheduledToday = isScheduledDay(entity, today)
                    )
                }
            }.collect { allHabits ->
                _uiState.update { it.copy(allHabits = allHabits) }
                calculateStats(allHabits)
            }
        }
    }

    private fun HabitData.withPeriodCounts(
        completions: List<HabitCompletionEntity>,
        today: LocalDate
    ): HabitData {
        val todayString = today.toString()
        val weekStart = today.with(DayOfWeek.MONDAY).toString()
        val monthStart = today.withDayOfMonth(1).toString()
        val weekCount = completions.count { it.completed && it.date in weekStart..todayString }
        return copy(
            weeklyDone = weekCount,
            weeklyProgress = if (weeklyGoal > 0) (weekCount.toFloat() / weeklyGoal).coerceAtMost(1f) else 0f,
            monthlyDone = completions.count { it.completed && it.date in monthStart..todayString }
        )
    }

    private fun calculateStats(habits: List<HabitData>) {
        val totalHabitCount = habits.size
        val weeklyHabits = habits.filter { it.weeklyGoal > 0 }
        val habitsCompleted = weeklyHabits.count { it.weeklyDone >= it.weeklyGoal }
        val totalWeeklyGoal = weeklyHabits.sumOf { it.weeklyGoal }
        val totalWeeklyDone = weeklyHabits.sumOf { minOf(it.weeklyDone, it.weeklyGoal) }
        val completionRate = if (totalWeeklyGoal > 0) {
            ((totalWeeklyDone.toFloat() / totalWeeklyGoal) * 100).coerceIn(0f, 100f)
        } else 0f

        _uiState.update {
            it.copy(
                totalHabitCount = totalHabitCount,
                habitsCompleted = habitsCompleted,
                completionRate = completionRate
            )
        }
    }
}
