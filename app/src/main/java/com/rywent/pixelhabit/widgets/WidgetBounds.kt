package com.rywent.pixelhabit.widgets

internal data class WidgetBounds(val widthDp: Int, val heightDp: Int) {
    fun heatmapCellDp(): Int = minOf((widthDp - 24) / WIDGET_ACTIVITY_WEEKS - 2, (heightDp - 44) / 7 - 2)
        .coerceIn(5, 14)
}
