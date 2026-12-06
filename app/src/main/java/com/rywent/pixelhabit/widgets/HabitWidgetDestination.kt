package com.rywent.pixelhabit.widgets

internal enum class HabitWidgetDestination(val action: String) {
    Streak("com.rywent.pixelhabit.widget.STREAK"),
    Week("com.rywent.pixelhabit.widget.WEEK"),
    Activity("com.rywent.pixelhabit.widget.ACTIVITY");

    companion object {
        fun fromAction(action: String?): HabitWidgetDestination? = entries.firstOrNull { it.action == action }
    }
}
