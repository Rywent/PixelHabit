package com.rywent.pixelhabit.presentation.screens.habits.subScreens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rywent.pixelhabit.presentation.screens.habits.HabitsUIState
import com.rywent.pixelhabit.presentation.screens.habits.components.LifestyleCard
import com.rywent.pixelhabit.presentation.screens.habits.components.LifestyleData
import com.rywent.pixelhabit.presentation.screens.habits.components.LifestyleSort
import com.rywent.pixelhabit.presentation.screens.habits.components.ListSortButton
import com.rywent.pixelhabit.presentation.screens.habits.components.NoLifestyle

@Composable
fun LifestyleSubScreen(
    navigateToLifestyleDetails: (String) -> Unit,
    uiState: HabitsUIState,
    onSort: (LifestyleSort) -> Unit,
    modifier: Modifier = Modifier
) {
    val lifestyles = remember(uiState.lifestyles, uiState.allHabits, uiState.lifestyleSort) {
        val counts = uiState.allHabits.groupingBy { it.lifestyleId }.eachCount()
        val pinnedFirst = compareByDescending<LifestyleData> { it.isPinned }
        val byName = compareBy<LifestyleData, String>(String.CASE_INSENSITIVE_ORDER) { it.name }
        val order = when (uiState.lifestyleSort) {
            LifestyleSort.Name -> byName
            LifestyleSort.Newest -> compareByDescending<LifestyleData> { it.createdAt }.then(byName)
        }
        uiState.lifestyles.sortedWith(pinnedFirst.then(order).thenBy { it.id }).map {
            it.copy(habitCount = counts[it.id] ?: 0)
        }
    }

    Column(
        modifier = modifier
            .padding(top = 8.dp)
    ) {
        if (lifestyles.isEmpty()) {
            NoLifestyle()
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("All lifestyles", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                ListSortButton(uiState.lifestyleSort, LifestyleSort.entries, LifestyleSort::label, onSort)
            }

            lifestyles.chunked(2).forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LifestyleCard(
                        modifier = Modifier
                            .weight(1f)
                            .height(176.dp),
                        lifestyle = row[0],
                        onClick = {
                            navigateToLifestyleDetails(row[0].id)
                        }
                    )

                    if (row.size > 1) {
                        LifestyleCard(
                            modifier = Modifier
                                .weight(1f)
                                .height(176.dp),
                            lifestyle = row[1],
                            onClick = {
                                navigateToLifestyleDetails(row[1].id)
                            }
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(80.dp))
    }
}
