package com.rywent.pixelhabit.presentation.screens.home.panels.weekStatistics

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.rywent.pixelhabit.presentation.screens.habits.components.MiniStatisticCard
import com.rywent.pixelhabit.presentation.screens.habits.components.TabSwitcher
import com.rywent.pixelhabit.presentation.screens.habits.infoPanels.lifestyles.InfoRow
import com.rywent.pixelhabit.presentation.screens.home.components.DayStat
import com.rywent.pixelhabit.presentation.screens.home.components.WeekStatistics
import com.rywent.pixelhabit.presentation.screens.home.panels.weekStatistics.components.MonthActivity
import com.rywent.pixelhabit.presentation.screens.home.panels.weekStatistics.components.ProgressTrend
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun WeekStatisticsPanel(
    navController: NavController,
    initialPeriod: StatisticsPeriod = StatisticsPeriod.THIS_WEEK,
    viewModel: StatisticsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val periods = StatisticsPeriod.entries
    val pagerState = rememberPagerState(initialPage = initialPeriod.ordinal) {
        periods.size
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshDate()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = { navController.navigateUp() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "Statistics",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }

        TabSwitcher(
            tabs = periods.map { it.title },
            selectedIndex = pagerState.currentPage,
            onTabSelected = { index ->
                scope.launch {
                    pagerState.animateScrollToPage(
                        index,
                        animationSpec = tween(400, easing = FastOutSlowInEasing)
                    )
                }
            },
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        )

        when (val current = state) {
            StatisticsState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            StatisticsState.Error -> {
                Column(
                    Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Couldn't load statistics", style = MaterialTheme.typography.titleMedium)
                    Button(onClick = viewModel::load) { Text("Retry") }
                }
            }
            is StatisticsState.Ready -> {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) { page ->
                    val range = periods[page]
                    val period = current.overview.periods[range]
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                            .padding(horizontal = 15.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        when {
                            range == StatisticsPeriod.BEST_WEEK -> BestWeekContent(
                                best = period,
                                currentWeek = current.overview.periods[StatisticsPeriod.THIS_WEEK],
                                topWeeks = current.overview.topWeeks,
                                onGoHome = { navController.navigateUp() }
                            )
                            period != null -> StatisticsPeriodContent(period, range)
                            else -> Unit
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatisticsPeriodContent(period: PeriodStatistics, range: StatisticsPeriod) {
    val startFormat = if (period.start.year == period.end.year) shortDateFormat else dateFormat
    Text(
        text = "${period.start.format(startFormat)} – ${period.end.format(dateFormat)}",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MiniStatisticCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Outlined.CheckCircle,
            title = "Completions",
            value = period.completions.toString()
        )
        MiniStatisticCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Outlined.Timer,
            title = "Focus time",
            value = formatFocusTime(period.focusSeconds)
        )
    }

    val showTrend = period.completions > 0 || period.comparison.isNotEmpty()
    if (range == StatisticsPeriod.THIS_WEEK && showTrend) {
        ProgressTrend(period, "This week", "Last week")
    }
    if (range.isMonthly) {
        MonthActivity(period)
        if (showTrend) ProgressTrend(
            period,
            if (range == StatisticsPeriod.THIS_MONTH) "This month" else "Last month",
            if (range == StatisticsPeriod.THIS_MONTH) "Last month" else "Month before"
        )
    } else if (period.completions > 0) {
        DailyBars(period)
    } else {
        StatisticsMessage("No habits completed in this period.")
    }
    if (range == StatisticsPeriod.LAST_WEEK && showTrend) {
        ProgressTrend(period, "Last week", "Week before")
    }
}

@Composable
private fun DailyBars(period: PeriodStatistics, title: String = "Completions by day") {
    WeekStatistics(
        data = period.days.map { DayStat(it.date.format(weekdayFormat), it.completions ?: -1) },
        header = title
    )
}

@Composable
private fun BestWeekSummary(period: PeriodStatistics) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = scheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.size(48.dp),
                    shape = CircleShape,
                    color = scheme.primaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = scheme.onPrimaryContainer)
                    }
                }
                Column {
                    Text("Personal best", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${period.completions} completions",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        weekDateRange(period),
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant
                    )
                }
            }
            InfoRow(
                icon = Icons.Outlined.CalendarToday,
                label = "Active days",
                value = "${period.activeDays} of 7",
                color = scheme.primary
            )
            period.busiestDay?.let { day ->
                val count = day.completions ?: 0
                InfoRow(
                    icon = Icons.Outlined.CheckCircle,
                    label = "Best day",
                    value = "$count on ${day.date.format(fullWeekdayFormat)}",
                    color = scheme.primary
                )
            }
            if (period.focusSeconds > 0L) {
                InfoRow(
                    icon = Icons.Outlined.Timer,
                    label = "Focus time",
                    value = formatFocusTime(period.focusSeconds),
                    color = scheme.primary
                )
            }
        }
    }
}

@Composable
private fun BestWeekContent(
    best: PeriodStatistics?,
    currentWeek: PeriodStatistics?,
    topWeeks: List<PeriodStatistics>,
    onGoHome: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    if (best == null) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = scheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = scheme.primary)
                Text("Your best week", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Complete a habit to start tracking your weekly record.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
                Button(onClick = onGoHome) { Text("Go to Home") }
            }
        }
        return
    }

    BestWeekSummary(best)

    if (currentWeek != null) {
        val record = topWeeks.firstOrNull { it.start != currentWeek.start }
        if (record != null) {
            val label = if (record.start == best.start) "Best week" else "Previous best"
            ProgressTrend(
                period = currentWeek.copy(comparison = record.days.map { it.completions }),
                currentLabel = "This week",
                comparisonLabel = label,
                title = "This week vs record"
            )
        }
    }

    var selectedStart by rememberSaveable(best.start.toString()) { mutableLongStateOf(best.start.toEpochDay()) }
    val selected = topWeeks.firstOrNull { it.start.toEpochDay() == selectedStart } ?: best
    if (topWeeks.size > 1) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = scheme.surfaceContainer
        ) {
            Column {
                Text(
                    text = "Top weeks",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp)
                )
                topWeeks.forEachIndexed { index, week ->
                    if (index > 0) HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    Surface(
                        onClick = { selectedStart = week.start.toEpochDay() },
                        color = if (week.start == selected.start) scheme.secondaryContainer else Color.Transparent
                    ) {
                        ListItem(
                            headlineContent = { Text(weekDateRange(week)) },
                            supportingContent = {
                                Text(if (week.activeDays == 1) "1 active day" else "${week.activeDays} active days")
                            },
                            leadingContent = { Text("${index + 1}", style = MaterialTheme.typography.titleMedium) },
                            trailingContent = { Text(week.completions.toString(), style = MaterialTheme.typography.titleMedium) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                        )
                    }
                }
            }
        }
    }
    DailyBars(selected, "Week of ${selected.start.format(shortDateFormat)}")
}

private fun weekDateRange(period: PeriodStatistics): String =
    "${period.start.format(shortDateFormat)} – ${period.end.format(dateFormat)}"

@Composable
private fun StatisticsMessage(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(24.dp)
    ) {
        Text(
            text = message,
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private val dateFormat = DateTimeFormatter.ofPattern("d MMM uuuu", Locale.ENGLISH)
private val shortDateFormat = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
private val weekdayFormat = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)
private val fullWeekdayFormat = DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH)

private fun formatFocusTime(seconds: Long): String {
    val minutes = seconds / 60
    return when {
        seconds == 0L -> "0m"
        seconds < 60 -> "<1m"
        minutes < 60 -> "${minutes}m"
        minutes % 60 == 0L -> "${minutes / 60}h"
        else -> "${minutes / 60}h ${minutes % 60}m"
    }
}
