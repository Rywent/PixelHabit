package com.rywent.pixelhabit.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.rywent.pixelhabit.data.local.entity.QuestEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface QuestDao {

    @Query("select * from quests where userId = :userId order by createdAt desc")
    fun getAllQuests(userId: String): Flow<List<QuestEntity>>

    @Query("select * from quests where userId = :userId order by createdAt desc")
    suspend fun getAllQuestsOnce(userId: String): List<QuestEntity>

    @Query("select * from quests where userId = :userId and isCompleted = 0 and isFailed = 0 order by daysLeft asc")
    fun getActiveQuests(userId: String): Flow<List<QuestEntity>>

    @Query("select * from quests where userId = :userId and isCompleted = 1 order by endDate desc")
    fun getCompletedQuests(userId: String): Flow<List<QuestEntity>>

    @Query("select * from quests where id = :questId")
    suspend fun getQuestById(questId: String): QuestEntity?

    @Query("select * from quests where userId = :userId and id = :id")
    suspend fun getQuestByIdAndUserId(userId: String, id: String): QuestEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuest(quest: QuestEntity)

    @Update
    suspend fun updateQuest(quest: QuestEntity)

    @Query("delete from quests where id = :id")
    suspend fun deleteQuest(id: String)

    @Query("delete from quests")
    suspend fun deleteAll()
}
