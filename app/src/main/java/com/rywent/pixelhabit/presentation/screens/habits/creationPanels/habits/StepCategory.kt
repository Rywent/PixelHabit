package com.rywent.pixelhabit.presentation.screens.habits.creationPanels.habits

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rywent.pixelhabit.presentation.screens.habits.components.LifestyleData

@Composable
fun StepCategory(
    lifestyles: List<LifestyleData>,
    selectedCategoryId: String,
    onCategorySelected: (LifestyleData) -> Unit,
    onCreateCategory: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding()
    ) {
        Text(
            text = "Choose category",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(vertical = 16.dp)
        )

        FilledTonalButton(
            onClick = onCreateCategory,
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("New category")
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(lifestyles, key = { it.id }) { lifestyle ->
                val isSelected = lifestyle.id == selectedCategoryId

                CategoryChoiceCard(
                    lifestyle = lifestyle,
                    isSelected = isSelected,
                    onClick = { onCategorySelected(lifestyle) }
                )
            }
        }
    }
}