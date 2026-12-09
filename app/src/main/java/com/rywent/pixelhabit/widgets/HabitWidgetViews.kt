package com.rywent.pixelhabit.widgets

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import com.rywent.pixelhabit.MainActivity
import com.rywent.pixelhabit.R
import com.rywent.pixelhabit.ui.theme.StreakArtwork
import com.rywent.pixelhabit.ui.theme.SurfaceElevation
import com.rywent.pixelhabit.ui.theme.pixelShadowColor
import com.rywent.pixelhabit.ui.theme.weekBarColors
import com.rywent.pixelhabit.ui.theme.weekBarFraction
import java.time.format.DateTimeFormatter
import kotlin.math.ceil
import kotlin.math.roundToInt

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
    colors: ColorScheme,
    bounds: WidgetBounds
): RemoteViews = RemoteViews(context.packageName, widget.layout).apply {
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

    if (widget == HabitWidget.Streak) {
        setViewVisibility(R.id.widget_streak_message, if (data == null) View.VISIBLE else View.GONE)
        if (data != null) {
            setImageViewBitmap(R.id.widget_streak_artwork, streakArtwork(context, data.streak, colors, bounds))
            val progress = data.todayProgress
            val remaining = progress.goal - progress.completed
            val status = when {
                progress.scheduled == 0 -> context.getString(R.string.widget_no_habits_due)
                remaining <= 0 -> context.getString(R.string.widget_streak_secured)
                else -> context.getString(R.string.widget_streak_remaining, remaining)
            }
            setContentDescription(
                android.R.id.background,
                context.getString(R.string.widget_streak_summary, data.streak, status)
            )
        }
        return@apply
    }

    val surface = if (widget == HabitWidget.Week) colors.surfaceContainer else colors.surfaceContainerHigh
    setInt(R.id.widget_surface_tint, "setColorFilter", surface.toArgb())
    setInt(R.id.widget_icon, "setColorFilter", colors.primary.toArgb())
    setTextColor(R.id.widget_title, colors.onSurface.toArgb())
    setTextColor(R.id.widget_value, colors.primary.toArgb())
    setTextColor(R.id.widget_value_label, colors.onSurfaceVariant.toArgb())
    removeAllViews(R.id.widget_plot)

    if (data == null) {
        setTextViewText(R.id.widget_title, context.getString(R.string.widget_unavailable))
        setTextViewText(R.id.widget_value, "")
        return@apply
    }

    if (widget == HabitWidget.Week) {
        setTextViewText(R.id.widget_value, data.weeklyCompletions.toString())
        setTextViewText(R.id.widget_value_label, context.getString(R.string.widget_completed_this_week))
        showWeek(context, data, colors, bounds)
    } else {
        setTextViewText(R.id.widget_value, data.activeDays.toString())
        setTextViewText(
            R.id.widget_value_label,
            context.resources.getQuantityString(R.plurals.widget_active_days, data.activeDays)
        )
        showActivity(context, data, colors, bounds.heatmapCellDp())
        setContentDescription(
            R.id.widget_plot,
            context.resources.getQuantityString(
                R.plurals.widget_heatmap_summary, data.activeDays, data.activeDays, WIDGET_ACTIVITY_WEEKS
            )
        )
    }
}

private fun RemoteViews.showWeek(context: Context, data: HabitWidgetData, colors: ColorScheme, bounds: WidgetBounds) {
    val peak = data.week.maxOfOrNull { it.count ?: 0 } ?: 0
    val showCounts = bounds.heightDp >= 126
    val abbreviated = DateTimeFormatter.ofPattern("EEE")
    val fullName = DateTimeFormatter.ofPattern("EEEE")
    for (day in data.week) {
        val today = day.date == data.today
        val count = day.count
        val palette = colors.weekBarColors(today, count == null)
        addView(R.id.widget_plot, RemoteViews(context.packageName, R.layout.widget_week_day).apply {
            setViewVisibility(R.id.widget_day_count, if (showCounts) View.VISIBLE else View.GONE)
            setTextViewText(R.id.widget_day_count, count?.toString() ?: "–")
            setTextColor(R.id.widget_day_count, palette.label.toArgb())
            setTextViewText(R.id.widget_day_label, day.date.format(abbreviated))
            setTextColor(R.id.widget_day_label, palette.label.toArgb())
            setInt(R.id.widget_day_track, "setColorFilter", palette.track.toArgb())
            setInt(R.id.widget_day_bar, "setColorFilter", palette.fill.toArgb())
            setInt(R.id.widget_day_bar, "setImageLevel", (10_000 * weekBarFraction(count, peak)).roundToInt())
            val name = day.date.format(fullName)
            setContentDescription(
                R.id.widget_day_label,
                if (count == null) {
                    context.getString(R.string.widget_week_day_upcoming, name)
                } else context.getString(R.string.widget_week_day_summary, name, count)
            )
        })
    }
}

private val heatCells = intArrayOf(
    R.id.widget_cell_0, R.id.widget_cell_1, R.id.widget_cell_2, R.id.widget_cell_3,
    R.id.widget_cell_4, R.id.widget_cell_5, R.id.widget_cell_6
)

private fun RemoteViews.showActivity(context: Context, data: HabitWidgetData, colors: ColorScheme, cellDp: Int) {
    val palette = listOf(
        colors.surfaceVariant,
        lerp(colors.surfaceVariant, colors.primary, 0.33f),
        lerp(colors.surfaceVariant, colors.primary, 0.56f),
        lerp(colors.surfaceVariant, colors.primary, 0.76f),
        colors.primary
    ).map { it.toArgb() }
    for (week in data.activity.chunked(7)) {
        addView(R.id.widget_plot, RemoteViews(context.packageName, R.layout.widget_activity_column).apply {
            for ((index, day) in week.withIndex()) {
                val id = heatCells[index]
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setViewLayoutWidth(id, cellDp.toFloat(), TypedValue.COMPLEX_UNIT_DIP)
                    setViewLayoutHeight(id, cellDp.toFloat(), TypedValue.COMPLEX_UNIT_DIP)
                }
                val count = day.count
                setViewVisibility(id, if (count == null) View.INVISIBLE else View.VISIBLE)
                if (count == null) continue
                val isToday = day.date == data.today
                if (isToday) setImageViewResource(id, R.drawable.widget_heat_today)
                val tint = if (isToday && count == 0) palette[2] else palette[count.coerceIn(0, palette.lastIndex)]
                setInt(id, "setColorFilter", tint)
            }
        })
    }
}

private fun streakArtwork(context: Context, streak: Int, colors: ColorScheme, bounds: WidgetBounds): Bitmap {
    val artwork = StreakArtwork
    val density = context.resources.displayMetrics.density
    val scale = (minOf(bounds.widthDp / artwork.width, bounds.heightDp / artwork.height) * density * 1.12f)
        .coerceIn(0.35f, 1.75f)
    val bitmap = Bitmap.createBitmap(ceil(artwork.width * scale).toInt(), ceil(artwork.height * scale).toInt(), Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap).apply { scale(scale, scale) }
    val centerX = artwork.width / 2
    val centerY = artwork.height / 2
    val left = centerX - artwork.pillWidth / 2
    val right = centerX + artwork.pillWidth / 2
    val top = centerY - artwork.pillHeight / 2
    val bottom = centerY + artwork.pillHeight / 2
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colors.surfaceContainerHigh.toArgb()
        setShadowLayer(SurfaceElevation.Prominent.depth.value, 0f, 3f, pixelShadowColor(colors.surface).toArgb())
        shader = LinearGradient(
            right, top, left, bottom, artwork.gradient(colors).map { it.toArgb() }.toIntArray(), null, Shader.TileMode.CLAMP
        )
    }
    canvas.save()
    canvas.rotate(artwork.pillAngle, centerX, centerY)
    canvas.drawRoundRect(left, top, right, bottom, artwork.pillRadius, artwork.pillRadius, paint)
    canvas.restore()

    val flameLeft = (centerX + artwork.flameOffsetX - artwork.flameSize / 2).toInt()
    val flameTop = (centerY + artwork.flameOffsetY - artwork.flameSize / 2).toInt()
    val flameSize = artwork.flameSize.toInt()
    context.getDrawable(R.drawable.widget_fire)?.mutate()?.apply {
        setTint(colors.primary.toArgb())
        setBounds(flameLeft, flameTop, flameLeft + flameSize, flameTop + flameSize)
        draw(canvas)
    }

    val digits = streak.toString().map { it.toString() }
    paint.shader = null
    paint.clearShadowLayer()
    paint.color = colors.primary.toArgb()
    paint.typeface = Typeface.create(Typeface.create("sans-serif", Typeface.NORMAL), 800, false)
    paint.textSize = artwork.numberSize(streak)
    val widths = digits.map(paint::measureText)
    var x = centerX + artwork.numberOffsetX - (widths.sum() + artwork.letterSpacing * (digits.size - 1)) / 2
    val baseline = centerY + artwork.numberOffsetY - (paint.ascent() + paint.descent()) / 2
    digits.forEachIndexed { index, digit ->
        canvas.drawText(digit, x, baseline, paint)
        x += widths[index] + artwork.letterSpacing
    }
    return bitmap
}
