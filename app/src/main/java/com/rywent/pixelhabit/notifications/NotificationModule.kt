package com.rywent.pixelhabit.notifications

import android.content.Context
import androidx.work.WorkManager
import com.rywent.pixelhabit.data.repository.HabitRepository
import com.rywent.pixelhabit.data.repository.UserRepository
import com.rywent.pixelhabit.notifications.focus.FocusNotificationManager
import com.rywent.pixelhabit.notifications.habit.HabitNotificationManager
import com.rywent.pixelhabit.notifications.habit.HabitNotificationScheduler
import com.rywent.pixelhabit.notifications.motivation.MotivationNotificationManager
import com.rywent.pixelhabit.notifications.motivation.MotivationNotificationScheduler
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NotificationModule {

    @Provides
    @Singleton
    fun provideHabitNotificationManager(
        @ApplicationContext context: Context
    ): HabitNotificationManager = HabitNotificationManager(context)

    @Provides
    @Singleton
    fun provideHabitNotificationScheduler(
        @ApplicationContext context: Context,
        habitRepository: HabitRepository,
        userRepository: UserRepository
    ): HabitNotificationScheduler = HabitNotificationScheduler(context, habitRepository, userRepository)

    @Provides
    @Singleton
    fun provideWorkManager(
        @ApplicationContext context: Context
    ): WorkManager = WorkManager.getInstance(context)

    @Provides
    @Singleton
    fun provideMotivationNotificationManager(
        @ApplicationContext context: Context
    ): MotivationNotificationManager = MotivationNotificationManager(context)

    @Provides
    @Singleton
    fun provideMotivationNotificationScheduler(
        @ApplicationContext context: Context,
        userRepository: UserRepository
    ): MotivationNotificationScheduler = MotivationNotificationScheduler(context, userRepository)

    @Provides
    @Singleton
    fun provideFocusNotificationManager(
        @ApplicationContext context: Context
    ): FocusNotificationManager = FocusNotificationManager(context)
}
