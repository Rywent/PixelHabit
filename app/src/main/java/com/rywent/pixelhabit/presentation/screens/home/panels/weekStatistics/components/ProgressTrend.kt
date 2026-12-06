package com.rywent.pixelhabit.presentation.screens.home.panels.weekStatistics.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rywent.pixelhabit.presentation.screens.home.panels.weekStatistics.PeriodStatistics
import com.rywent.pixelhabit.presentation.screens.home.panels.weekStatistics.runningTotal
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
internal fun ProgressTrend(
    period: PeriodStatistics,
    currentLabel: String,
    comparisonLabel: String,
    title: String = "Completions over time"
) {
    val current = runningTotal(period.days.map { it.completions })
    val previous = runningTotal(period.comparison)
    val latest = current.indexOfLast { it != null }
    if (latest < 0) return

    var selection by rememberSaveable(period.start.toString()) { mutableIntStateOf(-1) }
    var dragPosition by remember(period.start) { mutableFloatStateOf(Float.NaN) }
    val restingDay = if (selection < 0) latest else selection.coerceIn(0, latest)
    val markerDay = if (dragPosition.isNaN()) restingDay.toFloat() else dragPosition
    val selectedDay = markerDay.roundToInt().coerceIn(0, latest)
    val date = period.days[selectedDay].date.format(trendSelectionFormat)
    val currentTotal = current[selectedDay] ?: 0
    val previousTotal = previous.getOrNull(selectedDay)
    val scheme = MaterialTheme.colorScheme
    val peak = maxOf(
        current.filterNotNull().maxOrNull() ?: 0,
        previous.filterNotNull().maxOrNull() ?: 0,
        2
    )
    val scale = peak + peak % 2

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = scheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    "Running total",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    modifier = Modifier.widthIn(min = 24.dp).height(150.dp).padding(vertical = 2.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf(scale, scale / 2, 0).forEach { value ->
                        Text(value.toString(), style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant)
                    }
                }
                Canvas(
                    modifier = Modifier.weight(1f).height(150.dp)
                        .pointerInput(current.size, latest) {
                            detectTapGestures { point ->
                                selection = chartDay(point.x, size.width.toFloat(), 8.dp.toPx(), current.lastIndex, latest)
                                    .roundToInt()
                            }
                        }
                        .pointerInput(current.size, latest) {
                            val inset = 8.dp.toPx()
                            detectHorizontalDragGestures(
                                onDragStart = { point ->
                                    dragPosition = chartDay(point.x, size.width.toFloat(), inset, current.lastIndex, latest)
                                },
                                onDragEnd = {
                                    if (!dragPosition.isNaN()) selection = dragPosition.roundToInt()
                                    dragPosition = Float.NaN
                                },
                                onDragCancel = { dragPosition = Float.NaN },
                                onHorizontalDrag = { change, _ ->
                                    dragPosition = chartDay(
                                        change.position.x, size.width.toFloat(), inset, current.lastIndex, latest
                                    )
                                    change.consume()
                                }
                            )
                        }
                        .semantics {
                            contentDescription = "$date. $currentLabel: $currentTotal completions."
                            customActions = listOfNotNull(
                                if (selectedDay > 0) CustomAccessibilityAction("Previous day") {
                                    selection = selectedDay - 1
                                    true
                                } else null,
                                if (selectedDay < latest) CustomAccessibilityAction("Next day") {
                                    selection = selectedDay + 1
                                    true
                                } else null
                            )
                        }
                ) {
                    val inset = 8.dp.toPx()
                    val width = (size.width - 2 * inset).coerceAtLeast(1f)
                    val height = (size.height - 2 * inset).coerceAtLeast(1f)
                    val bottom = inset + height
                    val daySteps = current.lastIndex.coerceAtLeast(1)
                    fun position(index: Float, value: Float): Offset =
                        Offset(inset + width * index / daySteps, bottom - height * value / scale)

                    repeat(3) { grid ->
                        val y = inset + height * grid / 2
                        drawLine(scheme.outlineVariant, Offset(inset, y), Offset(inset + width, y), 1.dp.toPx())
                    }

                    val currentPoints = current.mapIndexedNotNull { index, value ->
                        value?.let { position(index.toFloat(), it.toFloat()) }
                    }
                    val previousPoints = previous.mapIndexedNotNull { index, value ->
                        value?.let { position(index.toFloat(), it.toFloat()) }
                    }
                    if (currentPoints.size > 1) {
                        val area = linePath(currentPoints).apply {
                            lineTo(currentPoints.last().x, bottom)
                            lineTo(currentPoints.first().x, bottom)
                            close()
                        }
                        drawPath(
                            path = area,
                            brush = Brush.verticalGradient(
                                colors = listOf(scheme.primary.copy(alpha = 0.2f), scheme.primary.copy(alpha = 0.01f)),
                                startY = inset,
                                endY = bottom
                            )
                        )
                    }

                    drawTrendLine(previousPoints, scheme.tertiary, dashed = true)
                    drawTrendLine(currentPoints, scheme.primary, dashed = false)

                    val lower = markerDay.toInt().coerceIn(0, latest)
                    val upper = (lower + 1).coerceAtMost(latest)
                    val from = current[lower] ?: 0
                    val to = current[upper] ?: from
                    val marker = position(markerDay, from + (to - from) * (markerDay - lower))
                    drawLine(scheme.outline, Offset(marker.x, inset), Offset(marker.x, bottom), 1.dp.toPx())
                    drawCircle(scheme.surfaceContainer, radius = 7.dp.toPx(), center = marker)
                    drawCircle(scheme.primary, radius = 5.dp.toPx(), center = marker)
                }
            }

            Row(Modifier.fillMaxWidth().padding(start = 32.dp, end = 8.dp)) {
                listOf(0, period.days.lastIndex / 2, period.days.lastIndex).forEachIndexed { index, day ->
                    Text(
                        text = period.days[day].date.format(trendAxisFormat),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        textAlign = when (index) {
                            0 -> TextAlign.Start
                            1 -> TextAlign.Center
                            else -> TextAlign.End
                        }
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(date, style = MaterialTheme.typography.titleSmall)
                TrendValue(currentLabel, currentTotal, scheme.primary, dashed = false)
                if (previous.isNotEmpty()) TrendValue(comparisonLabel, previousTotal, scheme.tertiary, dashed = true)
            }
        }
    }
}

@Composable
private fun TrendValue(label: String, value: Int?, color: Color, dashed: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(Modifier.size(width = 20.dp, height = 8.dp)) {
            drawTrendLine(listOf(Offset(0f, center.y), Offset(size.width, center.y)), color, dashed)
        }
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value?.toString() ?: "—", style = MaterialTheme.typography.titleSmall)
    }
}

private fun chartDay(x: Float, width: Float, inset: Float, lastIndex: Int, latest: Int): Float =
    ((x - inset) * lastIndex / (width - 2 * inset).coerceAtLeast(1f)).coerceIn(0f, latest.toFloat())

private fun linePath(points: List<Offset>): Path = Path().apply {
    moveTo(points.first().x, points.first().y)
    points.drop(1).forEach { lineTo(it.x, it.y) }
}

private fun DrawScope.drawTrendLine(points: List<Offset>, color: Color, dashed: Boolean) {
    if (points.size == 1) drawCircle(color, radius = 3.dp.toPx(), center = points.single())
    if (points.size < 2) return
    drawPath(
        path = linePath(points),
        color = color,
        style = Stroke(
            width = (if (dashed) 2.dp else 3.dp).toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
            pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx())) else null
        )
    )
}

private val trendAxisFormat = DateTimeFormatter.ofPattern("d MMM")
private val trendSelectionFormat = DateTimeFormatter.ofPattern("EEE, d MMM")
