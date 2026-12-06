package com.rywent.pixelhabit.presentation.screens.habits.subScreens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rywent.pixelhabit.presentation.screens.habits.HabitsUIState
import com.rywent.pixelhabit.presentation.screens.habits.components.ListSortButton
import com.rywent.pixelhabit.presentation.screens.habits.components.NoQuests
import com.rywent.pixelhabit.presentation.screens.habits.components.QuestCard
import com.rywent.pixelhabit.presentation.screens.habits.components.QuestData
import com.rywent.pixelhabit.presentation.screens.habits.components.QuestOverviewCard
import com.rywent.pixelhabit.presentation.screens.habits.components.QuestSort
import com.rywent.pixelhabit.presentation.screens.habits.components.questOverview

@Composable
fun QuestsSubScreen(
    navigateToQuestDetails: (String) -> Unit,
    uiState: HabitsUIState,
    onSort: (QuestSort) -> Unit,
    onCheckIn: (String) -> Unit,
    onCreate: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!uiState.questsLoaded) {
        Box(
            modifier = modifier.fillMaxWidth().padding(top = 32.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val today = uiState.questDate
    val overview = remember(uiState.quests, today, uiState.questSort) {
        questOverview(uiState.quests, today, uiState.questSort)
    }
    var historyExpanded by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val showHistory = historyExpanded ?: (overview.dueToday == 0 && overview.upcoming.isEmpty())
    val renderCard: @Composable (QuestData) -> Unit = { quest ->
        QuestCard(
            quest = quest,
            onClick = { navigateToQuestDetails(quest.id) },
            today = today,
            onCheckIn = { onCheckIn(quest.id) },
            isCheckingIn = quest.id in uiState.checkingInQuestIds,
            checkInFailed = quest.id in uiState.questCheckInErrors
        )
    }

    Column(
        modifier = modifier.padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (uiState.quests.isEmpty()) {
            NoQuests(onCreate)
        } else {
            QuestOverviewCard(overview, today)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Quests", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                ListSortButton(uiState.questSort, QuestSort.entries, QuestSort::label, onSort)
            }
            QuestGroup("To check in", overview.pendingToday, renderCard)
            QuestGroup("Checked in today", overview.checkedInToday, renderCard)
            QuestGroup("Upcoming", overview.upcoming, renderCard)

            if (overview.completedHistory.isNotEmpty() || overview.failedHistory.isNotEmpty()) {
                val counts = listOfNotNull(
                    overview.completedHistory.size.takeIf { it > 0 }?.let { "$it completed" },
                    overview.failedHistory.size.takeIf { it > 0 }?.let { "$it failed" }
                ).joinToString(", ")
                QuestHistoryHeader(counts, showHistory, onToggle = { historyExpanded = !showHistory })
                if (showHistory) {
                    QuestGroup("Completed", overview.completedHistory, renderCard)
                    QuestGroup("Failed", overview.failedHistory, renderCard)
                }
            }
        }
        Spacer(modifier = Modifier.height(64.dp))
    }
}

@Composable
private fun QuestGroup(title: String, quests: List<QuestData>, renderCard: @Composable (QuestData) -> Unit) {
    if (quests.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        for (quest in quests) {
            key(quest.id) { renderCard(quest) }
        }
    }
}

@Composable
private fun QuestHistoryHeader(counts: String, expanded: Boolean, onToggle: () -> Unit) {
    Surface(
        onClick = onToggle,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Quest history", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = counts,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Collapse quest history" else "Expand quest history"
            )
        }
    }
}
