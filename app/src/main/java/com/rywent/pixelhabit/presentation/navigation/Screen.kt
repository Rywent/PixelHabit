package com.rywent.pixelhabit.presentation.navigation


sealed class Screen(val route: String){

    object Focus : Screen("focus")
    object Home : Screen("home")
    object Habits : Screen("habits")

    object Settings : Screen("settings")
    object WeekStatistics : Screen("week_statistics")

    object AboutVersions : Screen("about")

    object HabitDetail : Screen("habit_detail")

}
