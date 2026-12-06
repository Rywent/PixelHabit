package com.rywent.pixelhabit.presentation.screens.home.panels.weekStatistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rywent.pixelhabit.data.local.dao.DailyCompletionCount
import com.rywent.pixelhabit.data.local.dao.DailyFocusTime
import com.rywent.pixelhabit.data.repository.FocusRepository
import com.rywent.pixelhabit.data.repository.HabitRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import javax.inject.Inject

internal enum class StatisticsPeriod(val title: String, val isMonthly: Boolean = false) {
    THIS_WEEK("THIS WEEK"),
    LAST_WEEK("LAST WEEK"),
    THIS_MONTH("THIS MONTH", isMonthly = true),
    LAST_MONTH("LAST MONTH", isMonthly = true),
    BEST_WEEK("BEST WEEK")
}

internal data class PeriodStatistics(
    val start: LocalDate,
    val end: LocalDate,
    val days: List<StatisticsDay>,
    val comparison: List<Int?> = emptyList()
) {
    val completions = days.sumOf { it.completions ?: 0 }
    val focusSeconds = days.sumOf { it.focusSeconds }
    val activeDays = days.count { (it.completions ?: 0) > 0 }
    val busiestDay = days.maxByOrNull { it.completions ?: 0 }
}

internal data class StatisticsDay(
    val date: LocalDate,
    val completions: Int?,
    val focusSeconds: Long
)

internal data class StatisticsOverview(
    val periods: Map<StatisticsPeriod, PeriodStatistics?>,
    val topWeeks: List<PeriodStatistics>
)

internal fun runningTotal(values: List<Int?>): List<Int?> {
    var total = 0
    return values.map { value ->
        if (value == null) null else {
            total += value
            total
        }
    }
}

internal sealed interface StatisticsState {
    data object Loading : StatisticsState
    data object Error : StatisticsState
    data class Ready(val overview: StatisticsOverview) : StatisticsState
}

@HiltViewModel
internal class StatisticsViewModel @Inject constructor(
    private val habitRepository: HabitRepository,
    private val focusRepository: FocusRepository
) : ViewModel() {
    private val today = MutableStateFlow(LocalDate.now())
    private val _state = MutableStateFlow<StatisticsState>(StatisticsState.Loading)
    val state = _state.asStateFlow()
    private var loadJob: Job? = null

    init {
        load()
    }

    fun refreshDate() {
        today.value = LocalDate.now()
    }

    fun load() {
        loadJob?.cancel()
        _state.value = StatisticsState.Loading
        loadJob = viewModelScope.launch {
            combine(
                habitRepository.observeDailyCompletionCounts("default_user"),
                focusRepository.observeDailyFocusTime(),
                today,
                ::calculateStatistics
            ).catch {
                _state.value = StatisticsState.Error
            }.collect { overview ->
                _state.value = StatisticsState.Ready(overview)
            }
        }
    }
}

internal fun calculateStatistics(
    habitCounts: List<DailyCompletionCount>,
    focusTimes: List<DailyFocusTime>,
    today: LocalDate
): StatisticsOverview {
    val counts = habitCounts.mapNotNull { item ->
        parseDate(item.date)?.takeIf { !it.isAfter(today) }?.let { it to item.count }
    }.toMap()
    val focus = focusTimes.mapNotNull { item ->
        parseDate(item.date)?.let { it to item.seconds }
    }.toMap()

    val topWeekStarts = counts.entries
        .groupingBy { it.key.with(DayOfWeek.MONDAY) }
        .fold(0) { count, entry -> count + entry.value }
        .entries
        .sortedWith(compareByDescending<Map.Entry<LocalDate, Int>> { it.value }.thenByDescending { it.key })
        .take(3)
        .map { it.key }
    val thisWeek = today.with(DayOfWeek.MONDAY)
    val thisMonth = YearMonth.from(today)

    fun summarize(
        start: LocalDate,
        end: LocalDate,
        previousStart: LocalDate? = null,
        previousEnd: LocalDate? = null
    ): PeriodStatistics {
        val offsets = 0..ChronoUnit.DAYS.between(start, end)
        val days = offsets.map { offset ->
            val date = start.plusDays(offset)
            if (date.isAfter(today)) StatisticsDay(date, null, 0)
            else StatisticsDay(date, counts[date] ?: 0, focus[date] ?: 0)
        }
        val comparison = if (previousStart != null && previousEnd != null) {
            offsets.map { offset ->
                val date = previousStart.plusDays(offset)
                if (date.isAfter(previousEnd)) null else counts[date] ?: 0
            }.takeIf { values -> values.any { (it ?: 0) > 0 } }.orEmpty()
        } else emptyList()
        return PeriodStatistics(start, end, days, comparison)
    }

    val lastMonth = thisMonth.minusMonths(1)
    val twoMonthsAgo = thisMonth.minusMonths(2)
    val lastWeek = thisWeek.minusWeeks(1)
    val topWeeks = topWeekStarts.map { summarize(it, it.plusDays(6)) }
    val periods = mapOf(
        StatisticsPeriod.BEST_WEEK to topWeeks.firstOrNull(),
        StatisticsPeriod.THIS_WEEK to summarize(thisWeek, thisWeek.plusDays(6), lastWeek, thisWeek.minusDays(1)),
        StatisticsPeriod.LAST_WEEK to summarize(lastWeek, thisWeek.minusDays(1), lastWeek.minusWeeks(1), lastWeek.minusDays(1)),
        StatisticsPeriod.THIS_MONTH to summarize(
            thisMonth.atDay(1), thisMonth.atEndOfMonth(), lastMonth.atDay(1), lastMonth.atEndOfMonth()
        ),
        StatisticsPeriod.LAST_MONTH to summarize(
            lastMonth.atDay(1), lastMonth.atEndOfMonth(), twoMonthsAgo.atDay(1), twoMonthsAgo.atEndOfMonth()
        )
    )
    return StatisticsOverview(periods, topWeeks)
}

private fun parseDate(date: String): LocalDate? = runCatching { LocalDate.parse(date) }.getOrNull()
