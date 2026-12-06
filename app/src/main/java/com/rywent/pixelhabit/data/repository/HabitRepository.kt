package com.rywent.pixelhabit.data.repository

import androidx.room.withTransaction
import com.rywent.pixelhabit.data.local.AppDatabase
import com.rywent.pixelhabit.data.local.entity.HabitCompletionEntity
import com.rywent.pixelhabit.data.local.entity.HabitEntity
import com.rywent.pixelhabit.data.model.HabitWithCompletion
import com.rywent.pixelhabit.data.utils.calculateBestStreak
import com.rywent.pixelhabit.data.utils.calculateNewStreak
import com.rywent.pixelhabit.data.utils.calculateWeeklyProgress
import com.rywent.pixelhabit.data.utils.findPreviousScheduledDate
import com.rywent.pixelhabit.data.utils.isHabitScheduledForDate
import com.rywent.pixelhabit.data.utils.shouldResetWeeklyProgress
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

class HabitRepository(
    private val database: AppDatabase
) {
    private val habitDao = database.habitDao()
    private val completionDao = database.habitCompletionDao()

    fun getHabitsForToday(userId: String, today: String): Flow<List<HabitWithCompletion>> {
        return habitDao.getHabitsForToday(userId, today)
    }

    fun getAllHabits(userId: String): Flow<List<HabitEntity>> {
        return habitDao.getAllHabits(userId)
    }

    suspend fun getCompletion(habitId: String, date: String): HabitCompletionEntity? {
        return completionDao.getCompletion(habitId, date)
    }

    suspend fun getHabitsByLifestyleIdOnce(lifestyleId: String, userId: String): List<HabitEntity> {
        return habitDao.getHabitsByLifestyleIdOnce(lifestyleId, userId)
    }

    suspend fun getCompletionsBetween(startDate: String, endDate: String): List<HabitCompletionEntity> {
        return completionDao.getCompletionsBetween(startDate, endDate)
    }
    fun getCompletionsByDate(date: String): Flow<List<HabitCompletionEntity>> {
        return completionDao.getCompletionsByDate(date)
    }

    suspend fun getWeekCompletions(userId: String): List<HabitCompletionEntity> {
        val today = LocalDate.now()
        val startOfWeek = today.with(java.time.DayOfWeek.MONDAY)
        val endOfWeek = startOfWeek.plusDays(6)

        return completionDao.getCompletionsBetween(
            startDate = startOfWeek.toString(),
            endDate = endOfWeek.toString()
        )
    }

    fun getWeekCompletionsFlow(startDate: String, endDate: String): Flow<List<HabitCompletionEntity>> {
        return completionDao.getCompletionsBetweenFlow(startDate, endDate)
    }

    fun observeDailyCompletionCounts(userId: String) = completionDao.observeDailyCompletionCounts(userId)

    suspend fun toggleCompletion(habitId: String, date: String, completed: Boolean) {
        try {
            val completionDate = LocalDate.parse(date)
            database.withTransaction {
                val habit = habitDao.getHabitById(habitId) ?: return@withTransaction
                val previous = completionDao.getCompletion(habitId, date)
                val wasCompleted = previous?.completed == true
                if (wasCompleted == completed && previous?.isPostponed != true) return@withTransaction

                val now = System.currentTimeMillis()
                val mark = previous ?: HabitCompletionEntity(habitId = habitId, date = date)
                completionDao.upsertCompletion(
                    mark.copy(
                        completed = completed,
                        completedAt = if (completed) now else null,
                        isPostponed = false,
                        postponeReason = null
                    )
                )

                val today = LocalDate.now()
                val newDone = completionDao.countCompletedForHabit(
                    habitId,
                    start = today.with(DayOfWeek.MONDAY).toString(),
                    end = today.toString()
                )
                val newProgress = calculateWeeklyProgress(newDone, habit.weeklyGoal)
                habitDao.updateProgress(habitId, newProgress, newDone, now)

                if (completed) {
                    val previousScheduledDate = findPreviousScheduledDate(habit, completionDate)
                    val previousMark = previousScheduledDate?.let {
                        completionDao.getCompletion(habitId, it.toString())
                    }
                    val newStreak = calculateNewStreak(habit.currentStreak, previousMark?.completed == true)
                    val newBest = calculateBestStreak(newStreak, habit.bestStreak)
                    habitDao.updateStreak(habitId, newStreak, newBest, now)
                } else {
                    val newStreak = calculateCurrentStreak(habitId, date, habit)
                    habitDao.updateStreak(habitId, newStreak, habit.bestStreak, now)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun postponeHabit(habitId: String, date: String, reason: String?, isPostponed: Boolean = true) {
        try {
            database.withTransaction {
                val existing = completionDao.getCompletion(habitId, date)
                if (existing?.completed == true || (existing == null && !isPostponed)) return@withTransaction
                val mark = existing ?: HabitCompletionEntity(habitId = habitId, date = date)
                completionDao.upsertCompletion(
                    mark.copy(
                        isPostponed = isPostponed,
                        postponeReason = if (isPostponed) reason else null
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun checkAndResetStreaks(userId: String) {
        val today = LocalDate.now()
        val todayString = today.toString()
        val todayDayOfWeek = today.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US)

        val habits = habitDao.getAllHabitsOnce(userId)
        habits.forEach { habit ->
            val lastScheduledDate = findPreviousScheduledDate(habit, today)

            if (lastScheduledDate != null) {
                val lastScheduledCompletion = completionDao.getCompletion(
                    habit.id,
                    lastScheduledDate.toString()
                )

                val todayCompletion = completionDao.getCompletion(habit.id, todayString)
                val isScheduledToday = isHabitScheduledForDate(habit, todayString, todayDayOfWeek)

                val lastScheduledDone = lastScheduledCompletion?.completed == true ||
                        lastScheduledCompletion?.isPostponed == true

                if (!lastScheduledDone && habit.currentStreak > 0) {
                    if ((isScheduledToday && todayCompletion?.completed != true) || !isScheduledToday) {
                        habitDao.updateStreak(habit.id, 0, habit.bestStreak, System.currentTimeMillis())
                    }
                }
            }
        }
    }

    suspend fun resetWeeklyProgressIfNeeded(userId: String) {
        val today = LocalDate.now()

        val habits = habitDao.getAllHabitsOnce(userId)
        habits.forEach { habit ->
            if (shouldResetWeeklyProgress(habit, today)) {
                habitDao.updateProgress(
                    habitId = habit.id,
                    progress = 0f,
                    done = 0,
                    updatedAt = System.currentTimeMillis()
                )
            }
        }
    }

    suspend fun getHabitByIdByUserId(habitId: String, userId: String): HabitEntity? {
        return habitDao.getHabitByIdAndByUserId(userId, habitId)
    }

    fun getCompletionsForHabit(habitId: String): Flow<List<HabitCompletionEntity>> {
        return completionDao.getCompletionsForHabit(habitId)
    }

    suspend fun insertHabit(habit: HabitEntity) {
        habitDao.insertHabit(habit)
    }

    suspend fun updateHabit(habit: HabitEntity) {
        habitDao.updateHabit(habit)
    }

    suspend fun deleteHabit(habitId: String) {
        habitDao.deleteHabit(habitId)
    }

    private suspend fun calculateCurrentStreak(habitId: String, fromDate: String, habit: HabitEntity): Int {
        var streak = 0
        var currentDate = LocalDate.parse(fromDate).minusDays(1)
        var daysChecked = 0

        while (daysChecked < 30) {
            val dayOfWeek = currentDate.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US)
            val habitCreatedDate = LocalDate.ofEpochDay(habit.createdAt / 86400000)
            val habitExists = !habitCreatedDate.isAfter(currentDate)

            if (habitExists && isHabitScheduledForDate(habit, currentDate.toString(), dayOfWeek)) {
                val completion = completionDao.getCompletion(habitId, currentDate.toString())

                val isCompleted = completion?.completed == true
                val isPostponed = completion?.isPostponed == true

                if (isCompleted || isPostponed) {
                    streak++
                    currentDate = currentDate.minusDays(1)
                } else {
                    break
                }
            } else {
                currentDate = currentDate.minusDays(1)
            }
            daysChecked++
        }
        return streak
    }

    private fun isHabitExistsOnDate(habit: HabitEntity, date: LocalDate): Boolean {
        val habitCreatedDate = LocalDate.ofEpochDay(habit.createdAt / 86400000)
        return !habitCreatedDate.isAfter(date)
    }

    suspend fun calculateAndUpdateGlobalStreak(userId: String): Int {
        val today = LocalDate.now()
        val todayString = today.toString()
        val todayDayOfWeek = today.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US)

        val allHabits = habitDao.getAllHabitsOnce(userId)
        if (allHabits.isEmpty()) return 0

        val scheduledToday = allHabits.filter { habit ->
            isHabitExistsOnDate(habit, today) &&
                    isHabitScheduledForDate(habit, todayString, todayDayOfWeek)
        }

        if (scheduledToday.isEmpty()) {
            return calculateStreakBeforeToday(userId, today.minusDays(1), allHabits)
        }

        val completionsToday = completionDao.getCompletionsByDateOnce(todayString)

        val doneCountToday = scheduledToday.count { habit ->
            completionsToday.any {
                it.habitId == habit.id && (it.completed || it.isPostponed)
            }
        }

        val isTodayPassed = doneCountToday.toFloat() / scheduledToday.size >= 0.5f

        if (!isTodayPassed) {
            return calculateStreakBeforeToday(userId, today.minusDays(1), allHabits)
        }

        return 1 + calculateStreakBeforeToday(userId, today.minusDays(1), allHabits)
    }

    private suspend fun calculateStreakBeforeToday(
        userId: String,
        fromDate: LocalDate,
        allHabits: List<HabitEntity>
    ): Int {
        var streak = 0
        var currentDate = fromDate
        var daysChecked = 0
        val maxDays = 30

        while (daysChecked < maxDays && streak < maxDays) {
            val dateString = currentDate.toString()
            val dayOfWeek = currentDate.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US)

            val scheduled = allHabits.filter { habit ->
                isHabitExistsOnDate(habit, currentDate) &&
                        isHabitScheduledForDate(habit, dateString, dayOfWeek)
            }

            if (scheduled.isEmpty()) {
                currentDate = currentDate.minusDays(1)
                daysChecked++
                continue
            }

            val completions = completionDao.getCompletionsByDateOnce(dateString)

            val doneCount = scheduled.count { habit ->
                completions.any {
                    it.habitId == habit.id && (it.completed || it.isPostponed)
                }
            }

            if (doneCount.toFloat() / scheduled.size >= 0.5f) {
                streak++
                currentDate = currentDate.minusDays(1)
            } else {
                break
            }
            daysChecked++
        }

        return streak
    }
}
