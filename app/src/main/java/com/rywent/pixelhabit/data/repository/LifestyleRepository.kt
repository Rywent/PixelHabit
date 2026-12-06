package com.rywent.pixelhabit.data.repository

import com.rywent.pixelhabit.data.local.dao.LifestyleDao
import com.rywent.pixelhabit.data.local.entity.LifestyleEntity
import kotlinx.coroutines.flow.Flow

class LifestyleRepository(
    private val lifestyleDao: LifestyleDao
) {
    suspend fun getLifestyleById(lifestyleId: String): LifestyleEntity? {
        return lifestyleDao.getLifestyleById(lifestyleId)
    }

    fun getLifestylesByUserId(userId: String): Flow<List<LifestyleEntity>> {
        return lifestyleDao.getLifestylesByUserId(userId)
    }

    suspend fun getLifestyleByNameAndUserId(name: String, userId: String): LifestyleEntity? {
        return lifestyleDao.getLifestyleByNameAndUserId(name, userId)
    }

    suspend fun getDefaultOtherLifestyle(userId: String): LifestyleEntity? {
        return lifestyleDao.getDefaultOtherLifestyle(userId)
    }

    suspend fun insertLifestyle(lifestyle: LifestyleEntity) {
        lifestyleDao.insertLifestyle(lifestyle)
    }

    suspend fun updateLifestyle(lifestyle: LifestyleEntity) {
        lifestyleDao.updateLifestyle(lifestyle)
    }

    suspend fun deleteLifestyle(lifestyleId: String) {
        lifestyleDao.deleteLifestyle(lifestyleId)
    }
}