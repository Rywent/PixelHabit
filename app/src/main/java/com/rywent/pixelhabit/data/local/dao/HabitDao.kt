package com.rywent.pixelhabit.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.rywent.pixelhabit.data.local.entity.HabitEntity
import com.rywent.pixelhabit.data.model.HabitWithCompletion
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {

    @Query("select * from habits where userId = :userId")
    fun getAllHabits(userId: String): Flow<List<HabitEntity>>

    @Query("select * from habits where userId = :userId")
    suspend fun getAllHabitsOnce(userId: String): List<HabitEntity>

    @Query("select * from habits where id = :habitId")
    suspend fun getHabitById(habitId: String): HabitEntity?

    @Query("select * from habits where userId = :userId and id = :id")
    suspend fun getHabitByIdAndByUserId(userId: String, id: String) : HabitEntity?

    @Query("select * from habits where lifestyleId = :lifestyleId and userId = :userId")
    fun getHabitsByLifestyleId(lifestyleId: String, userId: String): Flow<List<HabitEntity>>

    @Query("select * from habits where lifestyleId = :lifestyleId and userId = :userId")
    suspend fun getHabitsByLifestyleIdOnce(lifestyleId: String, userId: String): List<HabitEntity>

    @Query("""
        UPDATE habits
        SET lifestyleId = :lifestyleId, lifestyleName = :name,
            lifestyleIconPath = :iconPath, lifestyleColorArgb = :colorArgb
        WHERE userId = :userId AND id IN (:habitIds)
    """)
    suspend fun assignLifestyle(
        userId: String,
        habitIds: List<String>,
        lifestyleId: String,
        name: String,
        iconPath: String,
        colorArgb: Long
    )

    @Query("""
        select h.*, 
               coalesce(c.completed, 0) as isCompleted,
               c.completedAt,
               c.isPostponed,
               c.postponeReason
        from habits h
        left join habit_completions c 
            on h.id = c.habitId and c.date = :today
        where h.userId = :userId
        group by h.id
        order by h.createdAt desc
    """)
    fun getHabitsForToday(userId: String, today: String): Flow<List<HabitWithCompletion>>

    @Query("""
    select h.*, 
           coalesce(c.completed, 0) as isCompleted,
           c.completedAt,
           coalesce(c.isPostponed, 0) as isPostponed,
           c.postponeReason
           
    from habits h
    left join habit_completions c 
        on h.id = c.habitId and c.date = :today
    where h.userId = :userId
    group by h.id
    order by h.createdAt desc
""")
    suspend fun getHabitsForTodayOnce(userId: String, today: String): List<HabitWithCompletion>

    @Query("select * from habits where userId = :userId and timeOfDay = :timeOfDay")
    fun getHabitsByTimeOfDay(userId: String, timeOfDay: String): Flow<List<HabitEntity>>

    @Query("update habits set weeklyProgress = :progress, weeklyDone = :done, updatedAt = :updatedAt where id = :habitId")
    suspend fun updateProgress(habitId: String, progress: Float, done: Int, updatedAt: Long)

    @Query("update habits set currentStreak = :streak, bestStreak = :bestStreak, updatedAt = :updatedAt where id = :habitId")
    suspend fun updateStreak(habitId: String, streak: Int, bestStreak: Int, updatedAt: Long)
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertHabit(habit: HabitEntity)

    @Update
    suspend fun updateHabit(habit: HabitEntity)

    @Query("delete from habits where id = :id")
    suspend fun deleteHabit(id: String)

    @Query("delete from habits")
    suspend fun deleteAll()
}
