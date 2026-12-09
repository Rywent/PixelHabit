package com.rywent.pixelhabit.presentation.screens.home

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val DISPLAY_NAME_LIMIT = 40

internal fun limitDisplayName(name: String): String {
    val count = name.codePointCount(0, name.length)
    return name.substring(0, name.offsetByCodePoints(0, minOf(count, DISPLAY_NAME_LIMIT)))
}

internal fun normalizeDisplayName(name: String): String = limitDisplayName(name.trim()).trimEnd()

internal fun homeDateLabel(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault()))
        .replaceFirstChar { it.uppercase() }

internal fun greetingForHour(hour: Int): String = when (hour) {
    in 5..11 -> "Good morning"
    in 12..17 -> "Good afternoon"
    in 18..21 -> "Good evening"
    else -> "Good night"
}
