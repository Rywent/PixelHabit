package com.rywent.pixelhabit.presentation.screens.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.rywent.pixelhabit.ui.theme.ThemeMode
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val ThemeAnimationMillis = 420
private val nightStars = listOf(
    Offset(.19f, .22f) to 4f, Offset(.31f, .13f) to 2f, Offset(.25f, .46f) to 6f,
    Offset(.43f, .10f) to 3f, Offset(.64f, .13f) to 5f, Offset(.77f, .28f) to 7f,
    Offset(.87f, .46f) to 2f, Offset(.69f, .55f) to 4f, Offset(.15f, .58f) to 2f
)

@Composable
internal fun ThemePicker(
    mode: ThemeMode,
    onSelect: (ThemeMode) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("App theme", style = MaterialTheme.typography.displaySmall)
        Text(
            "Choose a look for PixelHabit.",
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant
        )
        ThemeOrbit(
            dark = mode.isDark(isSystemInDarkTheme()),
            modifier = Modifier.fillMaxWidth().height(194.dp)
        )
        Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (option in ThemeMode.entries) {
                val checked = option == mode
                val container by animateColorAsState(
                    if (checked) colors.secondaryContainer else colors.surfaceContainerHigh,
                    tween(240),
                    label = "Theme option"
                )
                val top = if (option == ThemeMode.System) 24.dp else 8.dp
                val bottom = if (option == ThemeMode.Dark) 24.dp else 8.dp
                val shape = if (checked) RoundedCornerShape(24.dp) else RoundedCornerShape(top, top, bottom, bottom)
                val icon = when (option) {
                    ThemeMode.System -> Icons.Rounded.BrightnessAuto
                    ThemeMode.Light -> Icons.Rounded.LightMode
                    ThemeMode.Dark -> Icons.Rounded.DarkMode
                }
                ListItem(
                    modifier = Modifier.clip(shape)
                        .selectable(selected = checked, role = Role.RadioButton, onClick = { onSelect(option) }),
                    headlineContent = { Text(option.label) },
                    leadingContent = { Icon(icon, contentDescription = null) },
                    trailingContent = { RadioButton(selected = checked, onClick = null) },
                    colors = ListItemDefaults.colors(containerColor = container)
                )
            }
        }
    }
}

@Composable
private fun ThemeOrbit(dark: Boolean, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val phase by animateFloatAsState(
        targetValue = if (dark) 0f else 1f,
        animationSpec = tween(ThemeAnimationMillis, easing = FastOutSlowInEasing),
        label = "Day and night orbit"
    )
    val celestialColor by animateColorAsState(colors.primary, tween(ThemeAnimationMillis), label = "Sun and moon")
    val detailColor by animateColorAsState(colors.tertiary, tween(ThemeAnimationMillis), label = "Sky details")
    val lightColor by animateColorAsState(colors.primaryContainer, tween(ThemeAnimationMillis), label = "Light")

    Canvas(modifier) {
        val orbitX = size.width * .42f
        val orbitY = size.height * .44f
        val origin = Offset(center.x, size.height * .79f)
        fun position(degrees: Float): Offset {
            val radians = degrees * PI.toFloat() / 180f
            return origin + Offset(cos(radians) * orbitX, sin(radians) * orbitY)
        }

        val radius = size.minDimension * .155f
        val moonCenter = position(-90f + 106f * phase)
        val sunCenter = position(-196f + 106f * phase)
        if (phase < 1f) {
            val night = 1f - phase
            for ((point, dp) in nightStars) {
                drawSkyStar(Offset(size.width * point.x, size.height * point.y), dp.dp.toPx(), detailColor, night)
            }
            val disc = Path().apply { addOval(Rect(moonCenter, radius)) }
            val cutout = Path().apply {
                addOval(Rect(moonCenter + Offset(radius * .46f, -radius * .32f), radius * .86f))
            }
            val crescent = Path.combine(PathOperation.Difference, disc, cutout)
            drawPath(crescent, celestialColor, alpha = night)
            clipPath(crescent) {
                drawCircle(lightColor, radius * .13f, moonCenter + Offset(-radius * .56f, radius * .19f), alpha = night * .55f)
                drawCircle(lightColor, radius * .07f, moonCenter + Offset(-radius * .34f, radius * .48f), alpha = night * .55f)
            }
        }
        if (phase > 0f) {
            drawCloud(Offset(size.width * .20f, size.height * .52f), radius * .42f, detailColor, phase * .22f)
            drawCloud(Offset(size.width * .78f, size.height * .59f), radius * .57f, detailColor, phase * .22f)
            drawCircle(lightColor, radius * 1.52f, sunCenter, alpha = phase * .32f)
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(detailColor, celestialColor),
                    start = sunCenter - Offset(radius, radius),
                    end = sunCenter + Offset(radius, radius)
                ),
                radius = radius * .79f,
                center = sunCenter,
                alpha = phase
            )
            repeat(12) { index ->
                val angle = index * PI.toFloat() / 6f
                val direction = Offset(cos(angle), sin(angle))
                drawLine(
                    color = celestialColor,
                    start = sunCenter + direction * radius * 1.01f,
                    end = sunCenter + direction * radius * (if (index % 2 == 0) 1.34f else 1.21f),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    alpha = phase
                )
            }
        }
    }
}

private fun DrawScope.drawSkyStar(at: Offset, r: Float, color: Color, alpha: Float) {
    val star = Path().apply {
        moveTo(at.x - r, at.y)
        quadraticTo(at.x, at.y - r * .24f, at.x, at.y - r)
        quadraticTo(at.x + r * .24f, at.y, at.x + r, at.y)
        quadraticTo(at.x, at.y + r * .24f, at.x, at.y + r)
        quadraticTo(at.x - r * .24f, at.y, at.x - r, at.y)
        close()
    }
    drawPath(star, color, alpha = alpha)
}

private fun DrawScope.drawCloud(at: Offset, r: Float, color: Color, alpha: Float) {
    val cloud = Path().apply {
        moveTo(at.x - 1.5f * r, at.y + .46f * r)
        cubicTo(at.x - 2.2f * r, at.y + .46f * r, at.x - 2.1f * r, at.y - .54f * r, at.x - 1.35f * r, at.y - .4f * r)
        cubicTo(at.x - 1.2f * r, at.y - 1.5f * r, at.x + .28f * r, at.y - 1.65f * r, at.x + .55f * r, at.y - .63f * r)
        cubicTo(at.x + 1.52f * r, at.y - 1.02f * r, at.x + 2.08f * r, at.y + .46f * r, at.x + 1.08f * r, at.y + .46f * r)
        close()
    }
    drawPath(cloud, color, alpha = alpha)
}
