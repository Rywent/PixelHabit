package com.rywent.pixelhabit.presentation.screens.home.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rywent.pixelhabit.ui.theme.weekBarColors
import com.rywent.pixelhabit.ui.theme.weekBarFraction
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun WeekStatistics(
    data: List<DayStat>,
    onWeekClick: (() -> Unit)? = null,
    header: String = "This week",
    modifier: Modifier = Modifier,
    showWeekTotal: Boolean = false,
    today: LocalDate = LocalDate.now()
) {
    val colors = MaterialTheme.colorScheme
    val peak = data.maxOfOrNull { it.count ?: 0 } ?: 0
    val action = if (onWeekClick != null) {
        Modifier.clickable(role = Role.Button, onClickLabel = "Open statistics", onClick = onWeekClick)
    } else Modifier

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = colors.surfaceContainer
    ) {
        Column(
            modifier = Modifier.then(action).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(header, style = MaterialTheme.typography.titleMedium)
                    if (showWeekTotal) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = if (data.isEmpty()) "—" else data.sumOf { it.count ?: 0 }.toString(),
                                modifier = Modifier.alignByBaseline(),
                                style = MaterialTheme.typography.headlineLarge,
                                color = colors.primary
                            )
                            Text(
                                text = "check-ins",
                                modifier = Modifier.alignByBaseline(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                }
                if (onWeekClick != null) {
                    Surface(
                        modifier = Modifier.size(40.dp),
                        shape = CircleShape,
                        color = colors.secondaryContainer,
                        contentColor = colors.onSecondaryContainer
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 126.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (day in data) {
                    key(day.date) {
                        WeekBar(day, day.date == today, peak, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekBar(day: DayStat, today: Boolean, peak: Int, modifier: Modifier) {
    val locale = Locale.getDefault()
    val weekday = day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
    val fullName = day.date.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
    val palette = MaterialTheme.colorScheme.weekBarColors(today, day.count == null)
    val target = weekBarFraction(day.count, peak)
    val fraction = remember { Animatable(0f) }
    LaunchedEffect(target) {
        fraction.animateTo(target, tween(375, easing = FastOutSlowInEasing))
    }

    Column(
        modifier = modifier.clearAndSetSemantics {
            contentDescription = if (day.count == null) "$fullName, upcoming" else "$fullName, ${day.count} check-ins"
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = day.count?.toString() ?: "–",
            style = MaterialTheme.typography.labelMedium,
            color = palette.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier.widthIn(max = 26.dp).fillMaxWidth(.7f).height(84.dp)
                .background(palette.track, CircleShape),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().fillMaxHeight(fraction.value)
                    .background(palette.fill, CircleShape)
            )
        }
        Text(
            text = weekday,
            style = MaterialTheme.typography.labelSmall,
            color = palette.label,
            fontWeight = if (today) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

data class DayStat(
    val date: LocalDate,
    val count: Int?
)
