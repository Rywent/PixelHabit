package com.rywent.pixelhabit.data.repository

import androidx.room.withTransaction
import com.rywent.pixelhabit.data.local.AppDatabase
import com.rywent.pixelhabit.data.local.entity.HabitCompletionEntity
import com.rywent.pixelhabit.data.local.entity.HabitEntity
import com.rywent.pixelhabit.data.model.HabitWithCompletion
import com.rywent.pixelhabit.data.utils.HabitSchedule
import com.rywent.pixelhabit.data.utils.HabitStreaks
import com.rywent.pixelhabit.data.utils.calculateWeeklyProgress
import com.rywent.pixelhabit.data.utils.isScheduledDay
import com.rywent.pixelhabit.data.utils.lostStreakOnRefresh
import com.rywent.pixelhabit.data.utils.shouldResetWeeklyProgress
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class HabitRepository(
    private val database: AppDatabase
) {
    private val habitDao = database.habitDao()
    private val completionDao = database.habitCompletionDao()
    private val userDao = database.userDao()

    fun getHabitsForToday(userId: String, today: String): Flow<List<HabitWithCompletion>> {
        return habitDao.getHabitsForToday(userId, today)
    }

    fun getAllHabits(userId: String): Flow<List<HabitEntity>> {
        return habitDao.getAllHabits(userId)
    }

    suspend fun getCompletion(habitId: String, date: String): HabitCompletionEntity? {
        return completionDao.getCompletion(habitId, date)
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
            database.withTransaction {
                val habit = habitDao.getHabitById(habitId) ?: return@withTransaction
                val today = LocalDate.now()
                if (date != today.toString() || !isScheduledDay(habit, today)) return@withTransaction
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

                val newDone = completionDao.countCompletedForHabit(
                    habitId,
                    start = today.with(DayOfWeek.MONDAY).toString(),
                    end = today.toString()
                )
                val newProgress = calculateWeeklyProgress(newDone, habit.weeklyGoal)
                habitDao.updateProgress(habitId, newProgress, newDone, now)

                updateStreaks(habit.userId, today, habitId)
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
                val habit = habitDao.getHabitById(habitId) ?: return@withTransaction
                val today = LocalDate.now()
                if (date != today.toString() || !isScheduledDay(habit, today)) return@withTransaction
                val existing = completionDao.getCompletion(habitId, date)
                if (existing?.completed == true || (existing == null && !isPostponed)) return@withTransaction
                val mark = existing ?: HabitCompletionEntity(habitId = habitId, date = date)
                completionDao.upsertCompletion(
                    mark.copy(
                        isPostponed = isPostponed,
                        postponeReason = if (isPostponed) reason else null
                    )
                )
                updateStreaks(habit.userId, today, habitId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun refreshStreaks(userId: String): Int? = database.withTransaction {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val previous = userDao.getUserById(userId)
        val current = updateStreaks(userId, today)
        previous?.let {
            val updatedOn = Instant.ofEpochMilli(it.updatedAt).atZone(zone).toLocalDate()
            lostStreakOnRefresh(it.currentStreak, current, updatedOn, today)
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
        database.withTransaction {
            habitDao.insertHabit(habit)
            updateStreaks(habit.userId, LocalDate.now(), habit.id)
        }
    }

    suspend fun updateHabit(habit: HabitEntity): HabitEntity? = database.withTransaction {
        val saved = habitDao.getHabitByIdAndByUserId(habit.userId, habit.id) ?: return@withTransaction null
        val today = LocalDate.now()
        val mark = completionDao.getCompletion(saved.id, today.toString())
        val effectiveDate = if (mark?.completed == true || mark?.isPostponed == true) {
            today.plusDays(1)
        } else today
        val updated = habit.copy(
            createdAt = saved.createdAt,
            weeklyProgress = calculateWeeklyProgress(saved.weeklyDone, habit.weeklyGoal),
            weeklyDone = saved.weeklyDone,
            currentStreak = saved.currentStreak,
            bestStreak = saved.bestStreak,
            scheduleHistory = saved.scheduleHistory
        )
        val withHistory = updated.copy(scheduleHistory = HabitSchedule(saved).nextHistory(updated, effectiveDate))
        habitDao.updateHabit(withHistory)
        updateStreaks(habit.userId, today, habit.id)
            habitDao.getHabitById(habit.id)
    }

    suspend fun deleteHabit(habitId: String) {
        database.withTransaction {
            val habit = habitDao.getHabitById(habitId) ?: return@withTransaction
            habitDao.deleteHabit(habitId)
            updateStreaks(habit.userId, LocalDate.now(), habit.id)
        }
    }

    private suspend fun updateStreaks(userId: String, today: LocalDate, habitId: String? = null): Int {
        val habits = habitDao.getAllHabitsOnce(userId)
        val completions = completionDao.getStreakCompletions(userId, today.toString())
        val streaks = HabitStreaks(habits, completions, today, ZoneId.systemDefault())
        val now = System.currentTimeMillis()
        for (habit in habits) {
            if (habitId != null && habit.id != habitId) continue
            val streak = streaks.forHabit(habit.id)
            val best = maxOf(streak, habit.bestStreak)
            if (streak != habit.currentStreak || best != habit.bestStreak) {
                habitDao.updateStreak(habit.id, streak, best, now)
            }
        }
        val current = streaks.forUser()
        userDao.updateStreak(userId, current, now)
        return current
    }
}
