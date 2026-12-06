package com.rywent.pixelhabit.data.mapper

import androidx.compose.ui.graphics.Color

internal fun Long.toStoredColor(): Color =
    if (this in Int.MIN_VALUE.toLong()..0xFFFF_FFFFL) Color(this) else Color(toULong())
