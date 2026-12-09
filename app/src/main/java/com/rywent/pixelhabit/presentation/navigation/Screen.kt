package com.rywent.pixelhabit.presentation.navigation


sealed class Screen(val route: String){

    object Focus : Screen("focus")
    object Home : Screen("home")
    object Habits : Screen("habits")

    object Settings : Screen("settings")
    object AppTheme : Screen("settings/theme")
    object WelcomeGuide : Screen("settings/welcome")
    object WeekStatistics : Screen("week_statistics") {
        const val PERIOD = "period"
        val routePattern = "$route?$PERIOD={$PERIOD}"

        fun forPeriod(period: String) = "$route?$PERIOD=$period"
    }

    object AboutVersions : Screen("about")

    object HabitDetail : Screen("habit_detail")

}
