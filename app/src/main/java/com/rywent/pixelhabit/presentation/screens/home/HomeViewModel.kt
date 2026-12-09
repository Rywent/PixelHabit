package com.rywent.pixelhabit.presentation.screens.home

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rywent.pixelhabit.data.local.entity.HabitCompletionEntity
import com.rywent.pixelhabit.data.mapper.toEntity
import com.rywent.pixelhabit.data.mapper.toLifestyleData
import com.rywent.pixelhabit.data.mapper.toTodayHabitData
import com.rywent.pixelhabit.data.repository.HabitRepository
import com.rywent.pixelhabit.data.repository.LifestyleRepository
import com.rywent.pixelhabit.data.repository.UserRepository
import com.rywent.pixelhabit.data.utils.isScheduledDay
import com.rywent.pixelhabit.notifications.habit.HabitNotificationScheduler
import com.rywent.pixelhabit.presentation.components.habit.HabitData
import com.rywent.pixelhabit.presentation.screens.habits.components.LifestyleData
import com.rywent.pixelhabit.presentation.screens.home.components.DayStat
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import com.rywent.pixelhabit.ui.theme.AppearancePreferences
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val habitRepository: HabitRepository,
    private val lifestyleRepository: LifestyleRepository,
    private val notificationScheduler: HabitNotificationScheduler,
    appearance: AppearancePreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()
    val homeHeader = appearance.homeHeader

    private val userId = UserRepository.DEFAULT_USER_ID
    private var previousStreak: Int? = null
    private var streakPanelJob: Job? = null
    private var todayHabitsJob: Job? = null
    private var loadedDate: LocalDate? = null

    companion object {
        private const val STREAK_PANEL_DISPLAY_DURATION = 4000L
        private const val STREAK_RESET_PANEL_DURATION = 7000L
    }

    init {
        collectLifestyles()
        collectUserStreak()
        refreshToday()
    }

    private fun collectLifestyles() {
        viewModelScope.launch {
            lifestyleRepository.getLifestylesByUserId(userId).collect { lifestyles ->
                _uiState.update {
                    it.copy(lifestyles = lifestyles.map { it.toLifestyleData() })
                }
            }
        }
    }

    private fun collectUserStreak() {
        viewModelScope.launch {
            userRepository.getUserFlow(userId).collect { user ->
                if (user != null) {
                    _uiState.update { it.copy(userName = user.name) }
                    handleStreakUpdate(user.currentStreak, user.bestStreak)
                }
            }
        }
    }

    private fun handleStreakUpdate(newStreak: Int, bestStreak: Int) {
        val previous = previousStreak
        previousStreak = newStreak

        _uiState.update {
            it.copy(
                currentStreak = newStreak,
                bestStreak = bestStreak
            )
        }

        when {
            previous == null -> Unit
            newStreak > previous -> showStreakPanel(newStreak, isResetMode = false)
            newStreak < previous && !_uiState.value.isStreakReset -> hideStreakPanel()
        }
    }

    fun refreshToday() {
        val today = LocalDate.now()
        if (today == loadedDate) return
        loadedDate = today
        todayHabitsJob?.cancel()
        onDismissPostponeSheet()
        todayHabitsJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    currentDate = homeDateLabel(today),
                    starterHabit = null
                )
            }
            userRepository.ensureDefaultUser()
            habitRepository.resetWeeklyProgressIfNeeded(userId)
            habitRepository.refreshStreaks(userId)?.let { lostStreak ->
                showStreakPanel(lostStreak, isResetMode = true)
            }

            launch { collectWeekCompletions(today) }
            collectTodayHabits(today)
        }
    }

    fun onPostponeHabit(habitId: String, date: LocalDate?) {
        if (date != LocalDate.now()) {
            refreshToday()
            return
        }
        _uiState.update {
            it.copy(
                showPostponeSheet = true,
                selectedHabitId = habitId
            )
        }
    }
    fun cancelPostponeHabit(habitId: String, date: LocalDate?) {
        date ?: return
        refreshToday()
        viewModelScope.launch { habitRepository.postponeHabit(habitId, date.toString(), null, false) }
    }

    fun onDismissPostponeSheet() {
        _uiState.update {
            it.copy(
                showPostponeSheet = false,
                selectedHabitId = null
            )
        }
    }

    fun confirmPostponeHabit(reason: String, isPostponed: Boolean = true) {
        val state = _uiState.value
        val habitId = state.selectedHabitId ?: return
        val date = state.todayHabitsDate ?: return
        onDismissPostponeSheet()
        refreshToday()
        viewModelScope.launch {
            habitRepository.postponeHabit(habitId, date.toString(), reason.ifBlank { null }, isPostponed)
        }
    }


    private suspend fun collectWeekCompletions(today: LocalDate) {
        val start = today.with(DayOfWeek.MONDAY)
        val end = today.with(DayOfWeek.SUNDAY)
        habitRepository.getWeekCompletionsFlow(start.toString(), end.toString()).collect { completions ->
            _uiState.update { it.copy(weekStat = calculateWeekStats(completions, today)) }
        }
    }

    private suspend fun collectTodayHabits(today: LocalDate) {
        habitRepository.getHabitsForToday(userId, today.toString()).collect { habits ->
            val todayHabits = habits
                .filter { isScheduledDay(it.habit, today) }
                .map { it.toTodayHabitData() }

            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    hasHabits = habits.isNotEmpty(),
                    todayHabits = todayHabits,
                    todayHabitsDate = today,
                    starterHabit = state.starterHabit?.takeIf { starter ->
                        habits.any { it.habit.id == starter.id }
                    }
                )
            }
        }
    }


    fun onHabitCheckboxClicked(id: String, isCompleted: Boolean, date: LocalDate?) {
        if (date != LocalDate.now()) {
            refreshToday()
            return
        }
        viewModelScope.launch {
            habitRepository.toggleCompletion(id, date.toString(), isCompleted)
            if (isCompleted && _uiState.value.starterHabit?.id == id) {
                _uiState.update { it.copy(starterHabit = null) }
            }
        }
    }

    suspend fun createHabitCategory(category: LifestyleData) {
        lifestyleRepository.insertLifestyle(category.toEntity(userId))
    }

    suspend fun createHabit(habit: HabitData, fromWelcome: Boolean) {
        val entity = habit.toEntity(userId)
        val showFirstHabit = fromWelcome || !_uiState.value.hasHabits
        habitRepository.insertHabit(entity)
        if (showFirstHabit) {
            val starter = HomeStarterHabit(entity.id, entity.name, isScheduledDay(entity, LocalDate.now()))
            _uiState.update { it.copy(starterHabit = starter) }
        }
        viewModelScope.launch {
            try {
                notificationScheduler.scheduleHabitReminder(entity)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("HomeViewModel", "Could not schedule the habit reminder", e)
            }
        }
    }

    fun onWeekStatisticsClicked(){
        _uiState.update { it.copy(showStatisticsPanel = true) }
    }
    fun onDismissWeekStatistics(){
        _uiState.update { it.copy(showStatisticsPanel = false) }
    }
    fun onAboutClicked() {
        _uiState.update { it.copy(showAboutSheet = true) }
    }

    fun onDismissAbout() {
        _uiState.update { it.copy(showAboutSheet = false) }
    }

    fun onAddHabit() {
        _uiState.update { it.copy(showCreateHabitPanel = true) }
    }

    fun onDismissCreateHabitPanel() {
        _uiState.update { it.copy(showCreateHabitPanel = false) }
    }

    fun onToggleExpandTodayHabits() {
        _uiState.update { it.copy(isTodayHabitsExpanded = !it.isTodayHabitsExpanded) }
    }

    private fun showStreakPanel(streak: Int, isResetMode: Boolean) {
        streakPanelJob?.cancel()
        _uiState.update {
            it.copy(showStreakPanel = true, streakPanelValue = streak, isStreakReset = isResetMode)
        }

        streakPanelJob = viewModelScope.launch {
            val duration = if (isResetMode) STREAK_RESET_PANEL_DURATION else STREAK_PANEL_DISPLAY_DURATION
            delay(duration)
            _uiState.update { it.copy(showStreakPanel = false) }
        }
    }

    fun hideStreakPanel() {
        streakPanelJob?.cancel()
        _uiState.update { it.copy(showStreakPanel = false) }
    }

    private fun calculateWeekStats(
        completions: List<HabitCompletionEntity>,
        today: LocalDate
    ): List<DayStat> {
        val monday = today.with(DayOfWeek.MONDAY)
        val counts = completions.groupingBy { it.date }.eachCount()
        return List(7) { index ->
            val date = monday.plusDays(index.toLong())
            DayStat(date, if (date.isAfter(today)) null else counts[date.toString()] ?: 0)
        }
    }
}
