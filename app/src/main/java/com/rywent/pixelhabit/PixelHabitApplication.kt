package com.rywent.pixelhabit

import android.app.Application
import android.content.res.Configuration
import com.rywent.pixelhabit.data.repository.HabitRepository
import com.rywent.pixelhabit.data.repository.UserRepository
import com.rywent.pixelhabit.notifications.NotificationChannels
import com.rywent.pixelhabit.notifications.habit.HabitNotificationManager
import com.rywent.pixelhabit.notifications.habit.HabitNotificationScheduler
import com.rywent.pixelhabit.notifications.motivation.MotivationNotificationManager
import com.rywent.pixelhabit.notifications.motivation.MotivationNotificationScheduler
import com.rywent.pixelhabit.widgets.HabitWidgetUpdater
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class PixelHabitApplication : Application() {
    @Inject
    lateinit var habitNotificationManager: HabitNotificationManager

    @Inject
    lateinit var habitNotificationScheduler: HabitNotificationScheduler

    @Inject
    lateinit var habitRepository: HabitRepository

    @Inject
    lateinit var userRepository: UserRepository

    @Inject
    lateinit var motivationNotificationManager: MotivationNotificationManager

    @Inject
    lateinit var motivationNotificationScheduler: MotivationNotificationScheduler
    @Inject
    lateinit var widgetUpdater: HabitWidgetUpdater


    override fun onCreate() {
        super.onCreate()

        NotificationChannels.createChannels(this)
        widgetUpdater.start()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        widgetUpdater.requestRefresh()
    }
}
