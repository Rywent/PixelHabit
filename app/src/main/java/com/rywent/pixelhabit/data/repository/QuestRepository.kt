package com.rywent.pixelhabit.data.repository

import androidx.room.withTransaction
import com.rywent.pixelhabit.data.local.AppDatabase
import com.rywent.pixelhabit.data.local.entity.QuestEntity
import com.rywent.pixelhabit.data.utils.QuestUtils
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class QuestRepository(
    private val database: AppDatabase
) {
    private val questDao = database.questDao()

    fun getAllQuests(userId: String): Flow<List<QuestEntity>> {
        return questDao.getAllQuests(userId)
    }

    fun getActiveQuests(userId: String): Flow<List<QuestEntity>> {
        return questDao.getActiveQuests(userId)
    }

    fun getCompletedQuests(userId: String): Flow<List<QuestEntity>> {
        return questDao.getCompletedQuests(userId)
    }

    suspend fun getQuestById(questId: String): QuestEntity? {
        return questDao.getQuestById(questId)
    }

    suspend fun insertQuest(quest: QuestEntity) {
        questDao.insertQuest(quest)
    }

    suspend fun updateQuest(draft: QuestEntity): QuestEntity? = database.withTransaction {
        val current = questDao.getQuestByIdAndUserId(draft.userId, draft.id) ?: return@withTransaction null
        val updated = QuestUtils.applyEdits(current, draft, LocalDate.now(), System.currentTimeMillis())
            ?: return@withTransaction null
        questDao.updateQuest(updated)
        updated
    }

    suspend fun deleteQuest(questId: String) {
        questDao.deleteQuest(questId)
    }

    suspend fun incrementQuestProgress(questId: String, date: LocalDate = LocalDate.now()) {
        database.withTransaction {
            if (date != LocalDate.now()) return@withTransaction
            val quest = questDao.getQuestById(questId) ?: return@withTransaction
            val updated = QuestUtils.checkIn(quest, date, System.currentTimeMillis())
            if (updated != quest) questDao.updateQuest(updated)
        }
    }

    suspend fun refreshQuestSchedules(userId: String) {
        database.withTransaction {
            val today = LocalDate.now()
            questDao.getAllQuestsOnce(userId).forEach { quest ->
                val updated = QuestUtils.refreshSchedule(quest, today)
                if (updated != quest) questDao.updateQuest(updated)
            }
        }
    }
}
