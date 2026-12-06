package com.rywent.pixelhabit.widgets

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.room.withTransaction
import com.rywent.pixelhabit.data.local.AppDatabase
import com.rywent.pixelhabit.data.repository.UserRepository
import com.rywent.pixelhabit.ui.theme.AppearancePreferences
import com.rywent.pixelhabit.ui.theme.pixelHabitColors
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HabitWidgetUpdater @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val database: AppDatabase,
    private val appearance: AppearancePreferences
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val updateLock = Mutex()
    private val widgetManager = AppWidgetManager.getInstance(context)
    private val alarmManager = context.getSystemService(AlarmManager::class.java)
    private var databaseObserver: Job? = null

    fun start() {
        requestRefresh()
        scope.launch {
            appearance.themeMode.drop(1).collect { refreshSafely() }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                WallpaperManager.getInstance(context).addOnColorsChangedListener({ _, which ->
                    if ((which and WallpaperManager.FLAG_SYSTEM) != 0) requestRefresh()
                }, Handler(Looper.getMainLooper()))
            }.onFailure { Log.w("HabitWidgets", "Could not observe wallpaper colors", it) }
        }
    }

    fun requestRefresh() {
        scope.launch { refreshSafely() }
    }

    fun refreshFromBroadcast(pending: BroadcastReceiver.PendingResult) {
        scope.launch {
            try {
                refreshSafely()
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun refreshSafely() {
        try {
            refreshWidgets()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e("HabitWidgets", "Could not refresh widgets", error)
        }
    }

    private suspend fun refreshWidgets() = updateLock.withLock {
        val installed = HabitWidget.entries.mapNotNull { widget ->
            val ids = widgetManager.getAppWidgetIds(ComponentName(context, widget.provider))
            if (ids.isEmpty()) null else widget to ids
        }
        if (installed.isEmpty()) {
            databaseObserver?.cancel()
            databaseObserver = null
            refreshIntent(PendingIntent.FLAG_NO_CREATE)?.let(alarmManager::cancel)
            return@withLock
        }

        if (databaseObserver?.isActive != true) {
            databaseObserver = scope.launch {
                database.invalidationTracker.createFlow("habits", "habit_completions")
                    .catch { Log.e("HabitWidgets", "Could not observe habit changes", it) }
                    .collect { refreshSafely() }
            }
        }

        val now = ZonedDateTime.now()
        val midnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
        val pending = checkNotNull(refreshIntent(PendingIntent.FLAG_UPDATE_CURRENT))
        alarmManager.set(AlarmManager.RTC, midnight.toInstant().toEpochMilli(), pending)

        val userId = UserRepository.DEFAULT_USER_ID
        val today = now.toLocalDate()
        val data = try {
            database.withTransaction {
                val habits = database.habitDao().getAllHabitsOnce(userId)
                val marks = database.habitCompletionDao().getStreakCompletions(userId, today.toString())
                habitWidgetData(habits, marks, today, now.zone)
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e("HabitWidgets", "Could not read the widget data", error)
            null
        }
        val night = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val colors = pixelHabitColors(context, appearance.themeMode.value.isDark(night == Configuration.UI_MODE_NIGHT_YES))
        for ((widget, ids) in installed) {
            val byBounds = ids.groupBy { id ->
                val options = widgetManager.getAppWidgetOptions(id)
                if (widget == HabitWidget.Streak) {
                    WidgetBounds(
                        options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 140),
                        options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 120)
                    )
                } else {
                    WidgetBounds(
                        options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 220),
                        options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 108)
                    )
                }
            }
            for ((bounds, widgetIds) in byBounds) {
                widgetManager.updateAppWidget(widgetIds.toIntArray(), habitWidgetViews(context, widget, data, colors, bounds))
            }
        }
    }

    private fun refreshIntent(flags: Int): PendingIntent? = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, WidgetRefreshReceiver::class.java).setAction("com.rywent.pixelhabit.widget.REFRESH"),
        flags or PendingIntent.FLAG_IMMUTABLE
    )
}
