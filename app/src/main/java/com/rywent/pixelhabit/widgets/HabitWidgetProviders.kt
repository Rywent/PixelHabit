package com.rywent.pixelhabit.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.rywent.pixelhabit.PixelHabitApplication

abstract class HabitWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = refresh(context)

    override fun onDisabled(context: Context) = refresh(context)

    private fun refresh(context: Context) {
        val app = context.applicationContext as PixelHabitApplication
        app.widgetUpdater.refreshFromBroadcast(goAsync())
    }
}

class StreakWidgetProvider : HabitWidgetProvider()
class WeekStatisticsWidgetProvider : HabitWidgetProvider()
class ActivityHeatmapWidgetProvider : HabitWidgetProvider()

class WidgetRefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as PixelHabitApplication
        app.widgetUpdater.refreshFromBroadcast(goAsync())
    }
}
