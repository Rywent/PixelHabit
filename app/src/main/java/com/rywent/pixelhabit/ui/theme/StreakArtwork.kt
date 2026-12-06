package com.rywent.pixelhabit.ui.theme

import androidx.compose.material3.ColorScheme

internal object StreakArtwork {
    const val width = 290f
    const val height = 240f
    const val pillWidth = 270f
    const val pillHeight = 170f
    const val pillAngle = -36f
    const val pillRadius = 100f
    const val flameSize = 115f
    const val flameOffsetX = -35f
    const val flameOffsetY = 28f
    const val numberOffsetX = 40f
    const val numberOffsetY = -20f
    const val letterSpacing = -4f

    fun numberSize(streak: Int): Float = when {
        streak < 1_000 -> 65f
        streak < 10_000 -> 50f
        else -> 38f
    }

    fun gradient(colors: ColorScheme) = listOf(
        colors.surfaceContainerHigh,
        colors.surfaceContainerHighest,
        colors.surfaceContainerLow
    )
}
