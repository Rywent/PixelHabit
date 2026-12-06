package com.rywent.pixelhabit.presentation.screens.habits.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rywent.pixelhabit.data.utils.QuestUtils
import com.rywent.pixelhabit.presentation.screens.habits.creationPanels.quests.FailureMode
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun QuestCard(
    quest: QuestData,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now(),
    onCheckIn: (() -> Unit)? = null,
    isCheckingIn: Boolean = false,
    checkInFailed: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    val scheme = MaterialTheme.colorScheme
    val status = quest.statusOn(today)
    val checkedIn = quest.checkedInOn(today)
    val color = if (status == QuestStatus.Failed) scheme.error else quest.iconColor
    val start = QuestUtils.parseSavedDate(quest.startDate)
    val end = QuestUtils.parseSavedDate(quest.endDate)
    val dates = DateTimeFormatter.ofPattern("d MMM")
    val action = if (onClick == null) Modifier else Modifier.clickable {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onClick()
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = scheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().then(action).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.size(52.dp),
                    shape = CircleShape,
                    color = color.copy(alpha = 0.12f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(quest.icon, contentDescription = null, tint = color, modifier = Modifier.size(26.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = quest.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (quest.failureMode == FailureMode.FAIL) "Strict" else "Flexible",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant
                    )
                    if (quest.description.isNotBlank()) {
                        Text(
                            text = quest.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { quest.completionPercent.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                color = color,
                trackColor = scheme.surfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (status == QuestStatus.Upcoming) {
                        "${quest.totalDays} check-ins"
                    } else {
                        "${quest.completedDays} of ${quest.totalDays} check-ins"
                    },
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = when (status) {
                        QuestStatus.Upcoming -> "Starts ${start.format(dates)}"
                        QuestStatus.Active -> {
                            if (checkedIn) "Checked in today"
                            else "Ends ${end.format(dates)}"
                        }
                        QuestStatus.Completed -> if (checkedIn) "Finished today" else {
                            val finished = quest.lastCompletionDate?.let(QuestUtils::parseSavedDate) ?: end
                            "Finished ${finished.format(dates)}"
                        }
                        QuestStatus.Failed -> "Missed a day"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (status == QuestStatus.Failed) color else scheme.onSurfaceVariant
                )
            }

            if (onCheckIn != null && status == QuestStatus.Active && !checkedIn) {
                FilledTonalButton(
                    onClick = onCheckIn,
                    enabled = !isCheckingIn,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(
                        text = when {
                            isCheckingIn -> "Checking in…"
                            quest.daysLeft == 1 -> "Finish quest"
                            else -> "Check in"
                        }
                    )
                }
                if (checkInFailed) {
                    Text("Couldn’t check in. Try again.", color = scheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
