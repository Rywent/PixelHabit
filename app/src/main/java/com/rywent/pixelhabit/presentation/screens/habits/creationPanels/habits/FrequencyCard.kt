package com.rywent.pixelhabit.presentation.screens.habits.creationPanels.habits

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun FrequencyCard(
    frequency: FrequencyOption,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val accent = if (isSelected) colors.onSecondaryContainer else colors.onSurfaceVariant
    Surface(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = if (isSelected) colors.secondaryContainer else colors.surfaceContainerHigh,
        contentColor = if (isSelected) colors.onSecondaryContainer else colors.onSurface
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.size(38.dp),
                color = if (isSelected) colors.surface.copy(alpha = .55f) else colors.surface,
                shape = CircleShape
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(frequency.icon, null, modifier = Modifier.size(20.dp), tint = accent)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(frequency.title, style = MaterialTheme.typography.titleSmall)
                Text(frequency.subtitle, style = MaterialTheme.typography.bodySmall, color = accent)
            }
            if (isSelected || frequency.id != "anytime") {
                Icon(
                    imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = if (isSelected) "Selected" else null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
