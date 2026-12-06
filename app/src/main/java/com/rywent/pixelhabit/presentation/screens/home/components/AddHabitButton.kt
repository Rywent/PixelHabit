package com.rywent.pixelhabit.presentation.screens.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.rywent.pixelhabit.ui.theme.SurfaceElevation
import com.rywent.pixelhabit.ui.theme.surfaceShadow

@Composable
fun AddHabitButton(
    modifier: Modifier = Modifier,
    onAddHabit: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(110.dp)
            .surfaceShadow(CircleShape, SurfaceElevation.Prominent)
            .clip(CircleShape)
            .background(scheme.primary)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(
                    color = scheme.onPrimary.copy(alpha = 0.2f),
                    bounded = true
                ),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onAddHabit()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            tint = scheme.onPrimary,
            modifier = Modifier.size(42.dp)
        )
    }
}