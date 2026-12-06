package com.rywent.pixelhabit.widgets

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.widget.RemoteViews
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import com.rywent.pixelhabit.MainActivity
import com.rywent.pixelhabit.R
import java.time.format.DateTimeFormatter

internal enum class HabitWidget(
    val provider: Class<out HabitWidgetProvider>,
    val layout: Int,
    val destination: HabitWidgetDestination
) {
    Streak(StreakWidgetProvider::class.java, R.layout.widget_streak, HabitWidgetDestination.Streak),
    Week(WeekStatisticsWidgetProvider::class.java, R.layout.widget_week, HabitWidgetDestination.Week),
    Activity(ActivityHeatmapWidgetProvider::class.java, R.layout.widget_activity, HabitWidgetDestination.Activity)
}

internal fun habitWidgetViews(
    context: Context,
    widget: HabitWidget,
    data: HabitWidgetData?,
    colors: ColorScheme
): RemoteViews = RemoteViews(context.packageName, widget.layout).apply {
    setInt(R.id.widget_surface_tint, "setColorFilter", colors.surfaceContainerHigh.toArgb())
    setInt(R.id.widget_icon, "setColorFilter", colors.primary.toArgb())
    setTextColor(R.id.widget_title, colors.onSurface.toArgb())
    setTextColor(R.id.widget_value, colors.primary.toArgb())
    setTextColor(R.id.widget_value_label, colors.onSurfaceVariant.toArgb())
    setOnClickPendingIntent(
        android.R.id.background,
        PendingIntent.getActivity(
            context,
            widget.ordinal,
            Intent(context, MainActivity::class.java).setAction(widget.destination.action)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    )

    if (data == null) {
        setTextViewText(R.id.widget_title, context.getString(R.string.widget_unavailable))
        setTextViewText(R.id.widget_value, "")
        return@apply
    }

    when (widget) {
        HabitWidget.Streak -> {
            val progress = data.todayProgress
            val remaining = progress.goal - progress.completed
            val status = when {
                progress.scheduled == 0 -> context.getString(R.string.widget_no_habits_due)
                remaining <= 0 -> context.getString(R.string.widget_streak_secured)
                else -> context.getString(R.string.widget_streak_remaining, remaining)
            }
            setTextViewText(R.id.widget_value, data.streak.toString())
            setTextViewText(R.id.widget_value_label, context.resources.getQuantityString(R.plurals.widget_days, data.streak))
            setTextViewText(R.id.widget_status, status)
            setTextColor(R.id.widget_status, colors.onSurfaceVariant.toArgb())
            if (progress.goal > 0) {
                setImageViewBitmap(R.id.widget_plot, streakPlot(progress.completed, progress.goal, colors))
                setContentDescription(
                    R.id.widget_plot,
                    context.getString(R.string.widget_streak_progress, progress.completed.coerceAtMost(progress.goal), progress.goal)
                )
            }
        }
        HabitWidget.Week -> {
            setTextViewText(R.id.widget_value, data.weeklyCompletions.toString())
            setTextViewText(R.id.widget_value_label, context.getString(R.string.widget_completed_this_week))
            setImageViewBitmap(R.id.widget_plot, weekPlot(data, colors))
            val dayFormat = DateTimeFormatter.ofPattern("EEE")
            setContentDescription(R.id.widget_plot, data.week.filter { it.count != null }.joinToString(", ") {
                "${it.date.format(dayFormat)} ${it.count}"
            })
        }
        HabitWidget.Activity -> {
            setTextViewText(R.id.widget_value, data.activeDays.toString())
            setTextViewText(
                R.id.widget_value_label,
                context.resources.getQuantityString(R.plurals.widget_active_days, data.activeDays)
            )
            setImageViewBitmap(R.id.widget_plot, activityPlot(data, colors))
            setContentDescription(
                R.id.widget_plot,
                context.resources.getQuantityString(
                    R.plurals.widget_heatmap_summary, data.activeDays, data.activeDays, WIDGET_ACTIVITY_WEEKS
                )
            )
        }
    }
}

private fun streakPlot(completed: Int, goal: Int, colors: ColorScheme) = plot(144, 8) { canvas, paint ->
    val segments = goal.coerceAtMost(7)
    val filled = completed.coerceAtMost(goal) * segments / goal
    val gap = 4f
    val width = (144f - gap * (segments - 1)) / segments
    repeat(segments) { index ->
        val x = index * (width + gap)
        paint.color = (if (index < filled) colors.primary else colors.surfaceVariant).toArgb()
        canvas.drawRoundRect(x, 0f, x + width, 8f, 4f, 4f, paint)
    }
}

private fun weekPlot(data: HabitWidgetData, colors: ColorScheme) = plot(280, 56) { canvas, paint ->
    val max = (data.week.mapNotNull { it.count }.maxOrNull() ?: 0).coerceAtLeast(1)
    val format = DateTimeFormatter.ofPattern("EEE")
    val previousColor = lerp(colors.primaryContainer, colors.primary, 0.56f).toArgb()
    paint.textAlign = Paint.Align.CENTER
    paint.textSize = 10f
    paint.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)

    data.week.forEachIndexed { index, day ->
        val x = index * 40f + 20f
        val count = day.count
        val today = day.date == data.today
        val height = if (count == null) 2f else (32f * count / max).coerceAtLeast(4f)
        paint.color = when {
            count == null -> colors.outlineVariant.toArgb()
            today && count > 0 -> colors.primary.toArgb()
            count > 0 -> previousColor
            else -> colors.surfaceVariant.toArgb()
        }
        canvas.drawRoundRect(x - 9f, 36f - height, x + 9f, 36f, 5f, 5f, paint)
        paint.color = (if (today) colors.primary else colors.onSurfaceVariant).toArgb()
        canvas.drawText(day.date.format(format), x, 51f, paint)
    }
}

private fun activityPlot(data: HabitWidgetData, colors: ColorScheme) = plot(224, 96) { canvas, paint ->
    val shades = listOf(
        colors.surfaceVariant,
        lerp(colors.surfaceVariant, colors.primary, 0.33f),
        lerp(colors.surfaceVariant, colors.primary, 0.56f),
        lerp(colors.surfaceVariant, colors.primary, 0.76f),
        colors.primary
    ).map { it.toArgb() }
    data.activity.forEachIndexed { index, day ->
        val count = day.count ?: return@forEachIndexed
        val x = (index / 7) * 14f + 1.5f
        val y = (index % 7) * 14f + 1f
        paint.color = shades[count.coerceIn(0, shades.lastIndex)]
        canvas.drawRoundRect(x, y, x + 11f, y + 11f, 2.8f, 2.8f, paint)
        if (day.date == data.today) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.2f
            paint.color = (if (count >= 3) colors.onPrimary else colors.primary).toArgb()
            canvas.drawRoundRect(x + 1f, y + 1f, x + 10f, y + 10f, 2f, 2f, paint)
            paint.style = Paint.Style.FILL
        }
    }
}

private inline fun plot(width: Int, height: Int, draw: (Canvas, Paint) -> Unit): Bitmap {
    val bitmap = Bitmap.createBitmap(width * 2, height * 2, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap).apply { scale(2f, 2f) }
    draw(canvas, Paint(Paint.ANTI_ALIAS_FLAG))
    return bitmap
}
