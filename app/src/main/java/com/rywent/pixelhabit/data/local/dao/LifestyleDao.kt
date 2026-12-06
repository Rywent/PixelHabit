package com.rywent.pixelhabit.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.rywent.pixelhabit.data.local.entity.HabitEntity
import com.rywent.pixelhabit.data.local.entity.LifestyleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LifestyleDao {

    @Query("select * from lifestyles where id = :lifestyleId")
    suspend fun getLifestyleById(lifestyleId: String) : LifestyleEntity?

    @Query("UPDATE lifestyles SET isPinned = :pinned WHERE id = :id AND userId = :userId")
    suspend fun updatePin(id: String, userId: String, pinned: Boolean)

    @Query("select * from lifestyles where userId =:userId")
    fun getLifestylesByUserId(userId: String) : Flow<List<LifestyleEntity>>

    @Query("select * from lifestyles where userId =:userId and id = :id")
    suspend fun getLifestyleByIdAndByUserId(userId: String, id: String): LifestyleEntity?

    @Query("select * from lifestyles where name = :name and userId = :userId limit 1")
    suspend fun getLifestyleByNameAndUserId(name: String, userId: String): LifestyleEntity?

    @Query("select * from lifestyles where id = 'default_other' and userId = :userId limit 1")
    suspend fun getDefaultOtherLifestyle(userId: String): LifestyleEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertLifestyle(lifestyle: LifestyleEntity)

    @Update
    suspend fun updateLifestyle(lifestyle: LifestyleEntity)

    @Query("delete from lifestyles where id = :id")
    suspend fun deleteLifestyle(id: String)

    @Query("delete from lifestyles")
    suspend fun deleteAll()
}
