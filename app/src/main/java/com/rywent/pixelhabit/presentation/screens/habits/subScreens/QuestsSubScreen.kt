package com.rywent.pixelhabit.presentation.screens.habits.subScreens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rywent.pixelhabit.presentation.screens.habits.HabitsUIState
import com.rywent.pixelhabit.presentation.screens.habits.components.NoQuests
import com.rywent.pixelhabit.presentation.screens.habits.components.QuestCard
import com.rywent.pixelhabit.presentation.screens.habits.components.QuestStatus

@Composable
fun QuestsSubScreen(
    navigateToQuestDetails: (String) -> Unit,
    uiState: HabitsUIState,
    modifier: Modifier = Modifier
) {
    val today = uiState.questDate
    val byStatus = uiState.quests.groupBy { it.statusOn(today) }
    Column(
        modifier = modifier.padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (byStatus.isEmpty()) {
            NoQuests()
        }
        QuestStatus.entries.forEach { status ->
            val quests = byStatus[status].orEmpty()
            if (quests.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = status.label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    quests.forEach { quest ->
                        QuestCard(
                            quest = quest,
                            onClick = { navigateToQuestDetails(quest.id) },
                            today = today
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(64.dp))
    }
}
