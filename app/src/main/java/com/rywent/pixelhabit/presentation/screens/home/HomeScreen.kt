package com.rywent.pixelhabit.presentation.screens.home


import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.rywent.pixelhabit.presentation.components.habit.HabitTodayCard
import com.rywent.pixelhabit.presentation.components.habit.TodayHabitData
import com.rywent.pixelhabit.presentation.components.panels.CreateHabitPanel
import com.rywent.pixelhabit.presentation.components.panels.PostponeBottomSheet
import com.rywent.pixelhabit.presentation.components.panels.StreakPanel
import com.rywent.pixelhabit.presentation.navigation.Screen
import com.rywent.pixelhabit.presentation.screens.about.AboutScreen
import com.rywent.pixelhabit.presentation.screens.about.AboutViewModel
import com.rywent.pixelhabit.presentation.screens.home.components.AddHabitButton
import com.rywent.pixelhabit.presentation.screens.home.components.HeaderButtons
import com.rywent.pixelhabit.presentation.screens.home.components.NoHabitsToday
import com.rywent.pixelhabit.presentation.screens.home.components.StreakCard
import com.rywent.pixelhabit.presentation.screens.home.components.TodayHabitsHeader
import com.rywent.pixelhabit.presentation.screens.home.components.WeekStatistics
import com.rywent.pixelhabit.presentation.screens.home.components.WelcomeHeader
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.time.Duration
import java.time.ZonedDateTime
import com.rywent.pixelhabit.ui.theme.surfaceShadow

@OptIn(ExperimentalTextApi::class)
@Composable
fun HomeScreen(
    navController: NavController,
    paddingValues: PaddingValues,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val aboutViewModel: AboutViewModel = hiltViewModel()
    val aboutState by aboutViewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshToday()
    }
    LaunchedEffect(viewModel) {
        while (isActive) {
            val now = ZonedDateTime.now()
            val midnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
            delay(Duration.between(now, midnight).toMillis().coerceAtLeast(1))
            viewModel.refreshToday()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 20.dp, end = 20.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(135.dp))
                WelcomeHeader(
                    name = uiState.userName,
                    subtitle = uiState.currentDate
                )
            }
            item {
                Spacer(modifier = Modifier.height(70.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    StreakCard(
                        currentStreak = uiState.currentStreak,
                        modifier = Modifier.offset(x = (-20).dp),
                        onStreakClick = {}
                    )
                    AddHabitButton(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 0.dp, y = (-88).dp),
                        onAddHabit = { viewModel.onAddHabit() }
                    )
                }
            }
            item {

                Spacer(modifier = Modifier.height(20.dp))
                WeekStatistics(data = uiState.weekStat, onWeekClick = {
                    navController.navigate(Screen.WeekStatistics.route)
                })
            }
            item {
                Spacer(modifier = Modifier.height(40.dp))
                TodayHabitsHeader(
                    totalCount = uiState.todayHabits.size,
                    isExpanded = uiState.isTodayHabitsExpanded,
                    onToggleClick = { viewModel.onToggleExpandTodayHabits() }
                )
                Spacer(modifier = Modifier.height(20.dp))
            }

            if (uiState.todayHabits.isEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(60.dp))
                    NoHabitsToday()
                }
            } else {
                val sorted = uiState.todayHabits.sortedWith(
                    compareBy<TodayHabitData> { it.isCompleted }
                        .thenBy { it.name.lowercase() }
                )
                val displayHabits = if (uiState.isTodayHabitsExpanded) sorted else sorted.take(5)

                items(
                    items = displayHabits,
                    key = { it.id }
                ) { habit ->
                    val date = uiState.todayHabitsDate
                    HabitTodayCard(
                        modifier = Modifier.animateItem(
                            fadeInSpec = tween(300),
                            fadeOutSpec = tween(300)
                        ),
                        name = habit.name,
                        description = habit.description,
                        streak = habit.streak,
                        icon = habit.icon,
                        isCompleted = habit.isCompleted,
                        isPostponed = habit.isPostponed,
                        onCheckedChange = { completed ->
                            viewModel.onHabitCheckboxClicked(habit.id, completed, date)
                        },
                        onPostpone = {
                            if (habit.isPostponed) {
                                viewModel.cancelPostponeHabit(habit.id, date)
                            } else {
                                viewModel.onPostponeHabit(habit.id, date)
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            item {
                Spacer(modifier = Modifier.height(40.dp))
            }
        }


        HeaderButtons(
            version = aboutState.versions.firstOrNull()?.version,
            onClickSettings = {navController.navigate(Screen.Settings.route)},
            onClickAppVersion = {viewModel.onAboutClicked()},
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(start = 10.dp, end = 10.dp, top = 8.dp)
        )

        AnimatedVisibility(
            visible = uiState.showStreakPanel,
            enter = slideInVertically(
                initialOffsetY = { -it },
                animationSpec = tween(
                    durationMillis = 500,
                    easing = FastOutSlowInEasing
                )
            ) + fadeIn(animationSpec = tween(500)),
            exit = slideOutVertically(
                targetOffsetY = { -it },
                animationSpec = tween(
                    durationMillis = 500,
                    easing = FastOutSlowInEasing
                )
            ) + fadeOut(animationSpec = tween(500)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 0.dp)
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .surfaceShadow(RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                key(uiState.streakPanelValue, uiState.isStreakReset) {
                    StreakPanel(streak = uiState.streakPanelValue, isResetMode = uiState.isStreakReset)
                }
            }
        }

        if(uiState.showAboutSheet){
            AboutScreen(onBackPressed = viewModel::onDismissAbout, viewModel = aboutViewModel)
        }

        if (uiState.showCreateHabitPanel) {
            CreateHabitPanel(
                onDismiss = { viewModel.onDismissCreateHabitPanel() },
                lifestyles = uiState.lifestyles,
                onCreateLifestyle = viewModel::createHabitCategory,
                onHabitCreated = { habit ->
                    viewModel.createHabit(habit)
                }
            )
        }

        if (uiState.showPostponeSheet) {
            PostponeBottomSheet(
                onDismiss = { viewModel.onDismissPostponeSheet() },
                onConfirm = { reason ->
                    viewModel.confirmPostponeHabit(reason)
                }
            )
        }
    }
}


data class UserData(
    val id: String,
    val name: String,
    val currentStreak: Int,
    val bestStreak: Int
)
