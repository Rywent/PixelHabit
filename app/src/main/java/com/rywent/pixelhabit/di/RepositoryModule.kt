package com.rywent.pixelhabit.di

import com.rywent.pixelhabit.data.local.dao.FocusPresetDao
import com.rywent.pixelhabit.data.local.dao.FocusSessionDao
import com.rywent.pixelhabit.data.local.dao.LifestyleDao
import com.rywent.pixelhabit.data.local.AppDatabase
import com.rywent.pixelhabit.data.local.dao.UserDao
import com.rywent.pixelhabit.data.repository.FocusRepository
import com.rywent.pixelhabit.data.repository.HabitRepository
import com.rywent.pixelhabit.data.repository.LifestyleRepository
import com.rywent.pixelhabit.data.repository.QuestRepository
import com.rywent.pixelhabit.data.repository.UserRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideHabitRepository(database: AppDatabase): HabitRepository {
        return HabitRepository(database)
    }

    @Provides
    @Singleton
    fun provideUserRepository(userDao: UserDao): UserRepository {
        return UserRepository(userDao)
    }

    @Provides
    @Singleton
    fun provideLifestyleRepository(lifestyleDao: LifestyleDao): LifestyleRepository {
        return LifestyleRepository(lifestyleDao)
    }

    @Provides
    @Singleton
    fun provideQuestRepository(database: AppDatabase): QuestRepository {
        return QuestRepository(database)
    }

    @Provides
    @Singleton
    fun provideFocusRepository(
        sessionDao: FocusSessionDao,
        presetDao: FocusPresetDao
    ): FocusRepository {
        return FocusRepository(sessionDao, presetDao)
    }
}
