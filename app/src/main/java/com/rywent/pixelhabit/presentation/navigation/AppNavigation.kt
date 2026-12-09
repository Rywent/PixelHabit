package com.rywent.pixelhabit.presentation.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.rywent.pixelhabit.presentation.components.habit.HabitStarter
import com.rywent.pixelhabit.presentation.screens.home.HomeScreen
import com.rywent.pixelhabit.presentation.screens.focus.FocusScreen
import com.rywent.pixelhabit.presentation.screens.habits.HabitsScreen
import androidx.compose.ui.unit.IntOffset
import com.rywent.pixelhabit.presentation.screens.home.panels.weekStatistics.WeekStatisticsPanel
import com.rywent.pixelhabit.presentation.screens.home.panels.weekStatistics.StatisticsPeriod
import com.rywent.pixelhabit.presentation.screens.settings.SettingsScreen
import com.rywent.pixelhabit.presentation.screens.settings.SettingsViewModel
import com.rywent.pixelhabit.presentation.screens.settings.ThemeSettingsScreen
import com.rywent.pixelhabit.presentation.screens.settings.WelcomeGuideScreen

private const val BOTTOM_NAV_TRANSITION_DURATION = 350

private val MAIN_ROOT_TRANSITION_SPEC =
    tween<IntOffset>(durationMillis = BOTTOM_NAV_TRANSITION_DURATION, easing = FastOutSlowInEasing)

private val MAIN_ROOT_FADE_SPEC =
    tween<Float>(durationMillis = BOTTOM_NAV_TRANSITION_DURATION, easing = FastOutSlowInEasing)

private fun mainRootDirection(
    fromRoute: String?,
    toRoute: String?
): MainRootDirection? {
    val fromIndex = mainRouteIndex(fromRoute) ?: return null
    val toIndex = mainRouteIndex(toRoute) ?: return null
    if (fromIndex == toIndex) return null
    return if (toIndex > fromIndex) MainRootDirection.FORWARD else MainRootDirection.BACKWARD
}

private enum class MainRootDirection {
    FORWARD,
    BACKWARD
}

private fun mainRootEnterTransition(
    fromRoute: String?,
    toRoute: String?
): EnterTransition = when (mainRootDirection(fromRoute, toRoute)) {
    MainRootDirection.FORWARD -> {
        slideInHorizontally(
            animationSpec = MAIN_ROOT_TRANSITION_SPEC,
            initialOffsetX = { it }
        ) + fadeIn(animationSpec = MAIN_ROOT_FADE_SPEC)
    }
    MainRootDirection.BACKWARD -> {
        slideInHorizontally(
            animationSpec = MAIN_ROOT_TRANSITION_SPEC,
            initialOffsetX = { -it }
        ) + fadeIn(animationSpec = MAIN_ROOT_FADE_SPEC)
    }
    null -> fadeIn(animationSpec = MAIN_ROOT_FADE_SPEC)
}

private fun mainRootExitTransition(
    fromRoute: String?,
    toRoute: String?
): ExitTransition = when (mainRootDirection(fromRoute, toRoute)) {
    MainRootDirection.FORWARD -> {
        slideOutHorizontally(
            animationSpec = MAIN_ROOT_TRANSITION_SPEC,
            targetOffsetX = { -it }
        ) + fadeOut(animationSpec = MAIN_ROOT_FADE_SPEC)
    }
    MainRootDirection.BACKWARD -> {
        slideOutHorizontally(
            animationSpec = MAIN_ROOT_TRANSITION_SPEC,
            targetOffsetX = { it }
        ) + fadeOut(animationSpec = MAIN_ROOT_FADE_SPEC)
    }
    null -> fadeOut(animationSpec = MAIN_ROOT_FADE_SPEC)
}

private fun NavGraphBuilder.mainTab(route: String, content: @Composable () -> Unit) {
    composable(
        route = route,
        enterTransition = { mainRootEnterTransition(initialState.destination.route, targetState.destination.route) },
        exitTransition = { mainRootExitTransition(initialState.destination.route, targetState.destination.route) },
        popEnterTransition = { mainRootEnterTransition(initialState.destination.route, targetState.destination.route) },
        popExitTransition = { mainRootExitTransition(initialState.destination.route, targetState.destination.route) }
    ) {
        content()
    }
}

private const val SETTINGS_TRANSITION_DURATION = 450

private val EmphasizedEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

private fun settingsEnterTransition(): EnterTransition =
    slideInHorizontally(
        initialOffsetX = { (it * 0.25).toInt() },
        animationSpec = tween(SETTINGS_TRANSITION_DURATION, easing = EmphasizedEasing)
    ) + fadeIn(tween(SETTINGS_TRANSITION_DURATION, easing = EmphasizedEasing)) +
            scaleIn(
                initialScale = 0.92f,
                transformOrigin = TransformOrigin(0.5f, 0.5f),
                animationSpec = tween(SETTINGS_TRANSITION_DURATION, easing = EmphasizedEasing)
            )

private fun settingsExitTransition(): ExitTransition =
    slideOutHorizontally(
        targetOffsetX = { -(it * 0.25).toInt() },
        animationSpec = tween(SETTINGS_TRANSITION_DURATION, easing = EmphasizedEasing)
    ) + fadeOut(tween(SETTINGS_TRANSITION_DURATION, easing = EmphasizedEasing)) +
            scaleOut(
                targetScale = 0.95f,
                transformOrigin = TransformOrigin(0.5f, 0.5f),
                animationSpec = tween(SETTINGS_TRANSITION_DURATION, easing = EmphasizedEasing)
            )

private fun settingsPopEnterTransition(): EnterTransition =
    slideInHorizontally(
        initialOffsetX = { -(it * 0.25).toInt() },
        animationSpec = tween(SETTINGS_TRANSITION_DURATION, easing = EmphasizedEasing)
    ) + fadeIn(tween(SETTINGS_TRANSITION_DURATION, easing = EmphasizedEasing)) +
            scaleIn(
                initialScale = 0.95f,
                transformOrigin = TransformOrigin(0.5f, 0.5f),
                animationSpec = tween(SETTINGS_TRANSITION_DURATION, easing = EmphasizedEasing)
            )

private fun settingsPopExitTransition(): ExitTransition =
    slideOutHorizontally(
        targetOffsetX = { (it * 0.25).toInt() },
        animationSpec = tween(SETTINGS_TRANSITION_DURATION, easing = EmphasizedEasing)
    ) + fadeOut(tween(SETTINGS_TRANSITION_DURATION, easing = EmphasizedEasing)) +
            scaleOut(
                targetScale = 0.92f,
                transformOrigin = TransformOrigin(0.5f, 0.5f),
                animationSpec = tween(SETTINGS_TRANSITION_DURATION, easing = EmphasizedEasing)
            )

private fun NavGraphBuilder.detailPage(
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    content: @Composable (NavBackStackEntry) -> Unit
) {
    composable(
        route = route,
        arguments = arguments,
        enterTransition = { settingsEnterTransition() },
        exitTransition = { settingsExitTransition() },
        popEnterTransition = { settingsPopEnterTransition() },
        popExitTransition = { settingsPopExitTransition() }
    ) { entry -> content(entry) }
}

@Composable
fun AppNavigation(
    navController: NavHostController,
    paddingValues: PaddingValues,
    starterHabit: MutableState<HabitStarter?>,
    onCheckUpdates: () -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Home.route,
        modifier = Modifier.padding(paddingValues)
    ) {
        mainTab(Screen.Home.route) {
            HomeScreen(
                navController = navController,
                starterHabit = starterHabit.value,
                onStarterDismiss = { starterHabit.value = null }
            )
        }

        mainTab(Screen.Focus.route) {
            FocusScreen(navController, paddingValues)
        }

        mainTab(Screen.Habits.route) {
            HabitsScreen(navController, paddingValues)
        }

        detailPage(Screen.Settings.route) {
            SettingsScreen(navController = navController, onCheckUpdates = onCheckUpdates)
        }

        detailPage(Screen.AppTheme.route) { entry ->
            val owner = remember(entry) { navController.getBackStackEntry(Screen.Settings.route) }
            ThemeSettingsScreen(
                viewModel = hiltViewModel<SettingsViewModel>(owner),
                onDismiss = { navController.navigateUp() }
            )
        }

        detailPage(Screen.WelcomeGuide.route) { entry ->
            val owner = remember(entry) { navController.getBackStackEntry(Screen.Settings.route) }
            WelcomeGuideScreen(
                paddingValues = paddingValues,
                viewModel = hiltViewModel<SettingsViewModel>(owner),
                onDismiss = { navController.navigateUp() },
                onCreateHabit = { starter ->
                    starterHabit.value = starter
                    navController.popBackStack(Screen.Home.route, inclusive = false)
                }
            )
        }

        composable("journal") {
            LaunchedEffect(navController) {
                navController.navigate(Screen.Home.route) {
                    popUpTo("journal") { inclusive = true }
                    launchSingleTop = true
                }
            }
        }

        detailPage(
            route = Screen.WeekStatistics.routePattern,
            arguments = listOf(navArgument(Screen.WeekStatistics.PERIOD) {
                defaultValue = StatisticsPeriod.THIS_WEEK.name
            })
        ) { entry ->
            val requestedPeriod = entry.arguments?.getString(Screen.WeekStatistics.PERIOD)
            val period = StatisticsPeriod.entries.firstOrNull { it.name == requestedPeriod } ?: StatisticsPeriod.THIS_WEEK
            WeekStatisticsPanel(navController, initialPeriod = period)
        }


    }
}
