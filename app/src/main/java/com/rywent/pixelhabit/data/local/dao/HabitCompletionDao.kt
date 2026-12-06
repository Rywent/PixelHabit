package com.rywent.pixelhabit.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.rywent.pixelhabit.data.local.entity.HabitCompletionEntity
import kotlinx.coroutines.flow.Flow

data class DailyCompletionCount(val date: String, val count: Int)

@Dao
interface HabitCompletionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCompletion(completion: HabitCompletionEntity)

    @Query("""
        UPDATE habit_completions 
        SET completed = :completed, 
            completedAt = :completedAt,
            isPostponed = :isPostponed,
            postponeReason = :postponeReason
        WHERE habitId = :habitId AND date = :date
    """)
    suspend fun updateCompletion(
        habitId: String,
        date: String,
        completed: Boolean,
        completedAt: Long?,
        isPostponed: Boolean = false,
        postponeReason: String? = null
    )

    @Query("select * from habit_completions where habitId = :habitId order by date desc")
    fun getCompletionsForHabit(habitId: String): Flow<List<HabitCompletionEntity>>

    @Query("""
    select * from habit_completions 
    where date between :startDate and :endDate 
    and completed = 1
""")
    suspend fun getCompletionsBetween(startDate: String, endDate: String): List<HabitCompletionEntity>

    @Query("""
    select * from habit_completions 
    where date between :startDate and :endDate 
    and completed = 1
""")
    fun getCompletionsBetweenFlow(startDate: String, endDate: String): Flow<List<HabitCompletionEntity>>

    @Query("""
        SELECT COUNT(*) FROM habit_completions
        WHERE habitId = :habitId AND completed = 1 AND date BETWEEN :start AND :end
    """)
    suspend fun countCompletedForHabit(habitId: String, start: String, end: String): Int


    @Query("select * from habit_completions where habitId = :habitId and date = :date")
    suspend fun getCompletion(habitId: String, date: String): HabitCompletionEntity?
    @Query("select * from habit_completions")
    suspend fun getAllCompletions(): List<HabitCompletionEntity>

    @Query("""
        SELECT completion.*
        FROM habit_completions AS completion
        JOIN habits AS habit ON habit.id = completion.habitId
        WHERE habit.userId = :userId AND completion.date <= :today
            AND (completion.completed = 1 OR completion.isPostponed = 1)
    """)
    suspend fun getStreakCompletions(userId: String, today: String): List<HabitCompletionEntity>

    @Query("""
        SELECT completion.date, COUNT(*) AS count
        FROM habit_completions AS completion
        JOIN habits AS habit ON habit.id = completion.habitId
        WHERE habit.userId = :userId AND completion.completed = 1
        GROUP BY completion.date
    """)
    fun observeDailyCompletionCounts(userId: String): Flow<List<DailyCompletionCount>>

    @Query("select * from habit_completions where date = :date")
    fun getCompletionsByDate(date: String): Flow<List<HabitCompletionEntity>>

    @Query("select * from habit_completions where date = :date")
    suspend fun getCompletionsByDateOnce(date: String): List<HabitCompletionEntity>

    @Query("select * from habit_completions where habitId = :habitId order by date desc")
    fun getCompletionsByHabit(habitId: String): Flow<List<HabitCompletionEntity>>

    @Query("delete from habit_completions where date < :beforeDate")
    suspend fun deleteOldCompletions(beforeDate: String)

    @Query("delete from habit_completions")
    suspend fun deleteAll()
}
