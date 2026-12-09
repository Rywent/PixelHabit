package com.rywent.pixelhabit.presentation.screens.home

import com.rywent.pixelhabit.presentation.components.habit.TodayHabitData
import com.rywent.pixelhabit.presentation.screens.habits.components.LifestyleData
import com.rywent.pixelhabit.presentation.screens.home.components.DayStat
import java.time.LocalDate

data class HomeUiState(
    val isLoading: Boolean = true,
    val userName: String = "",
    val currentDate: String = "",

    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val isStreakReset: Boolean = false,

    val showStreakPanel: Boolean = false,
    val showSettingsPanel: Boolean = false,
    val showCreateHabitPanel: Boolean = false,
    val showAboutSheet: Boolean = false,

    val showStatisticsPanel: Boolean = false,

    val streakPanelValue: Int = 0,

    val hasHabits: Boolean = false,
    val todayHabits: List<TodayHabitData> = emptyList(),
    val starterHabit: HomeStarterHabit? = null,
    val todayHabitsDate: LocalDate? = null,
    val isTodayHabitsExpanded: Boolean = false,

    val showPostponeSheet: Boolean = false,
    val selectedHabitId: String? = null,


    val weekStat: List<DayStat> = emptyList(),
    val lifestyles: List<LifestyleData> = emptyList(),
)

data class HomeStarterHabit(val id: String, val name: String, val scheduledToday: Boolean)
