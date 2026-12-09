package com.rywent.pixelhabit.presentation.screens.home


import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.rywent.pixelhabit.presentation.components.habit.HabitStarter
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
import java.time.temporal.ChronoUnit
import com.rywent.pixelhabit.ui.theme.surfaceShadow
import kotlin.math.roundToInt

@OptIn(ExperimentalTextApi::class)
@Composable
fun HomeScreen(
    navController: NavController,
    starterHabit: HabitStarter? = null,
    onStarterDismiss: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val homeHeader by viewModel.homeHeader.collectAsStateWithLifecycle()
    val aboutViewModel: AboutViewModel = hiltViewModel()
    val aboutState by aboutViewModel.uiState.collectAsStateWithLifecycle()
    val firstHabit = uiState.starterHabit
    var hour by remember { mutableIntStateOf(ZonedDateTime.now().hour) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hour = ZonedDateTime.now().hour
        viewModel.refreshToday()
    }
    LaunchedEffect(viewModel) {
        while (isActive) {
            val now = ZonedDateTime.now()
            hour = now.hour
            viewModel.refreshToday()
            val nextHour = now.truncatedTo(ChronoUnit.HOURS).plusHours(1)
            delay(Duration.between(now, nextHour).toMillis().coerceAtLeast(1))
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
                    greeting = if (homeHeader.timedGreeting) greetingForHour(hour) else "Welcome",
                    name = if (homeHeader.personalGreeting) uiState.userName else "",
                    subtitle = uiState.currentDate.takeIf { homeHeader.showDate }
                )
            }
            item {
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    StreakCard(
                        currentStreak = uiState.currentStreak,
                        modifier = Modifier.padding(top = 88.dp).offset(x = (-20).dp),
                        onStreakClick = {}
                    )
                    AddHabitButton(
                        modifier = Modifier.align(Alignment.TopEnd),
                        onAddHabit = { viewModel.onAddHabit() }
                    )
                }
            }
            item {

                Spacer(modifier = Modifier.height(20.dp))
                WeekStatistics(
                    data = uiState.weekStat,
                    showWeekTotal = true,
                    onWeekClick = { navController.navigate(Screen.WeekStatistics.route) }
                )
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

            if (firstHabit != null && !firstHabit.scheduledToday) {
                item {
                    Text(
                        "${firstHabit.name} was added. It will show here on its scheduled days.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (uiState.todayHabits.isEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(60.dp))
                    NoHabitsToday()
                }
            } else {
                val sorted = uiState.todayHabits.sortedWith(
                    compareBy<TodayHabitData> { it.isCompleted }
                        .thenBy { it.id != firstHabit?.id }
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
                    if (firstHabit?.id == habit.id && !habit.isCompleted && !habit.isPostponed) {
                        Text(
                            "Tap the check mark when you’re done.",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    }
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
            key(uiState.streakPanelValue, uiState.isStreakReset) {
                SwipeableStreakPanel(
                    streak = uiState.streakPanelValue,
                    isReset = uiState.isStreakReset,
                    onDismiss = viewModel::hideStreakPanel
                )
            }
        }

        if(uiState.showAboutSheet){
            AboutScreen(onBackPressed = viewModel::onDismissAbout, viewModel = aboutViewModel)
        }

        if (uiState.showCreateHabitPanel || starterHabit != null) {
            CreateHabitPanel(
                onDismiss = {
                    viewModel.onDismissCreateHabitPanel()
                    if (starterHabit != null) onStarterDismiss()
                },
                lifestyles = uiState.lifestyles,
                onCreateLifestyle = viewModel::createHabitCategory,
                starter = starterHabit,
                onHabitCreated = { habit -> viewModel.createHabit(habit, fromWelcome = starterHabit != null) }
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

@Composable
private fun SwipeableStreakPanel(streak: Int, isReset: Boolean, onDismiss: () -> Unit) {
    val dismissDistance = with(LocalDensity.current) { 64.dp.toPx() }
    val dismissVelocity = with(LocalDensity.current) { 600.dp.toPx() }
    var displacement by remember { mutableFloatStateOf(0f) }
    val shape = RoundedCornerShape(16.dp)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .offset { IntOffset(0, displacement.roundToInt()) }
            .surfaceShadow(shape)
            .draggable(
                orientation = Orientation.Vertical,
                state = rememberDraggableState { delta ->
                    displacement = (displacement + delta).coerceAtMost(0f)
                },
                onDragStopped = { velocity ->
                    if (displacement <= -dismissDistance || (displacement < 0 && velocity < -dismissVelocity)) {
                        onDismiss()
                    } else {
                        animate(displacement, 0f, animationSpec = tween(180)) { value, _ ->
                            displacement = value
                        }
                    }
                }
            ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = shape
    ) {
        Box {
            StreakPanel(streak = streak, isResetMode = isReset)
            IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.TopEnd)) {
                Icon(Icons.Rounded.Close, contentDescription = "Dismiss streak")
            }
        }
    }
}


data class UserData(
    val id: String,
    val name: String,
    val currentStreak: Int,
    val bestStreak: Int
)
