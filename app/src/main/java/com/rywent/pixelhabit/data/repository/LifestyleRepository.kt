package com.rywent.pixelhabit.data.repository

import androidx.room.withTransaction
import com.rywent.pixelhabit.data.local.AppDatabase
import com.rywent.pixelhabit.data.local.entity.LifestyleEntity
import kotlinx.coroutines.flow.Flow

class LifestyleRepository(
    private val database: AppDatabase
) {
    private val lifestyleDao = database.lifestyleDao()
    private val habitDao = database.habitDao()
    fun getLifestylesByUserId(userId: String): Flow<List<LifestyleEntity>> {
        return lifestyleDao.getLifestylesByUserId(userId)
    }

    suspend fun getLifestyleByNameAndUserId(name: String, userId: String): LifestyleEntity? {
        return lifestyleDao.getLifestyleByNameAndUserId(name, userId)
    }

    suspend fun insertLifestyle(lifestyle: LifestyleEntity) {
        lifestyleDao.insertLifestyle(lifestyle)
    }

    suspend fun updateLifestyle(lifestyle: LifestyleEntity) = database.withTransaction {
        val saved = lifestyleDao.getLifestyleById(lifestyle.id)
            ?.takeIf { it.userId == lifestyle.userId } ?: return@withTransaction
        val updated = lifestyle.copy(createdDate = saved.createdDate, isPinned = saved.isPinned)
        lifestyleDao.updateLifestyle(updated)
        val habitIds = habitDao.getHabitsByLifestyleIdOnce(updated.id, updated.userId).map { it.id }
        assignHabits(updated, habitIds)
    }

    suspend fun setPinned(userId: String, lifestyleId: String, pinned: Boolean) {
        lifestyleDao.updatePin(lifestyleId, userId, pinned)
    }

    suspend fun moveHabits(userId: String, lifestyleId: String, habitIds: List<String>) = database.withTransaction {
        val target = lifestyleDao.getLifestyleById(lifestyleId)
            ?.takeIf { it.userId == userId } ?: return@withTransaction
        assignHabits(target, habitIds)
    }

    suspend fun deleteLifestyle(lifestyleId: String, fallback: LifestyleEntity) = database.withTransaction {
        val saved = lifestyleDao.getLifestyleById(lifestyleId)
            ?.takeIf { it.userId == fallback.userId } ?: return@withTransaction
        val habitIds = habitDao.getHabitsByLifestyleIdOnce(saved.id, saved.userId).map { it.id }
        if (saved.id != fallback.id && habitIds.isNotEmpty()) {
            val other = lifestyleDao.getDefaultOtherLifestyle(saved.userId)
                ?: fallback.also { lifestyleDao.insertLifestyle(it) }
            assignHabits(other, habitIds)
        }
        lifestyleDao.deleteLifestyle(saved.id)
    }

    private suspend fun assignHabits(lifestyle: LifestyleEntity, habitIds: List<String>) {
        for (ids in habitIds.chunked(500)) {
            habitDao.assignLifestyle(
                userId = lifestyle.userId,
                habitIds = ids,
                lifestyleId = lifestyle.id,
                name = lifestyle.name,
                iconPath = lifestyle.iconPath,
                colorArgb = lifestyle.iconColorArgb
            )
        }
    }
}
