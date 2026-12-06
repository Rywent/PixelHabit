package com.rywent.pixelhabit.presentation.screens.habits.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.rywent.pixelhabit.ui.theme.SurfaceElevation

enum class LifestyleSort(val label: String) {
    Name("Name"),
    Newest("Newest")
}

@Composable
fun <T> ListSortButton(selected: T, options: List<T>, label: (T) -> String, onSelect: (T) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val optionShape = RoundedCornerShape(16.dp)
    Box {
        FilledTonalButton(onClick = { expanded = true }) {
            Icon(Icons.Default.Sort, contentDescription = "Sort", modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(label(selected))
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.widthIn(min = 168.dp),
            offset = DpOffset(0.dp, 6.dp),
            shape = RoundedCornerShape(24.dp),
            containerColor = colors.surfaceContainerHigh,
            shadowElevation = SurfaceElevation.Floating.depth
        ) {
            for (option in options) {
                val isSelected = option == selected
                val contentColor = if (isSelected) colors.onSecondaryContainer else colors.onSurface
                DropdownMenuItem(
                    text = { Text(label(option), color = contentColor) },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    },
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                        .clip(optionShape)
                        .background(if (isSelected) colors.secondaryContainer else Color.Transparent)
                        .semantics { this.selected = isSelected },
                    trailingIcon = {
                        Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                            if (isSelected) Icon(Icons.Default.Check, contentDescription = null, tint = contentColor)
                        }
                    }
                )
            }
        }
    }
}
