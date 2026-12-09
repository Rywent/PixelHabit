package com.rywent.pixelhabit.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

internal data class WeekBarColors(val track: Color, val fill: Color, val label: Color)

internal fun ColorScheme.weekBarColors(today: Boolean, upcoming: Boolean): WeekBarColors =
    WeekBarColors(
        track = when {
            today -> primaryContainer
            upcoming -> surfaceContainerHigh
            else -> surfaceVariant
        },
        fill = if (today) primary else secondary,
        label = when {
            today -> primary
            upcoming -> onSurfaceVariant.copy(alpha = 0.72f)
            else -> onSurfaceVariant
        }
    )

internal fun weekBarFraction(count: Int?, peak: Int): Float =
    if (count == null || count <= 0 || peak <= 0) 0f
    else (count.toFloat() / peak).coerceIn(0.1f, 1f)
