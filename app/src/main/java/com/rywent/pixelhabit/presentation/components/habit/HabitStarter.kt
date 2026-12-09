package com.rywent.pixelhabit.presentation.components.habit

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.ui.graphics.vector.ImageVector

enum class HabitStarter(val habitName: String, val icon: ImageVector) {
    Blank("", Icons.Default.Favorite),
    Reading("Read", Icons.AutoMirrored.Filled.MenuBook),
    Walking("Take a walk", Icons.AutoMirrored.Filled.DirectionsRun),
    Water("Drink water", Icons.Default.WaterDrop)
}
