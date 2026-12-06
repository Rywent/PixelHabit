package com.rywent.pixelhabit.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal enum class SurfaceElevation(val depth: Dp) {
    Floating(6.dp),
    Prominent(10.dp)
}

internal fun pixelShadowColor(surface: Color): Color =
    Color.Black.copy(alpha = if (surface.luminance() < 0.5f) 0.64f else 0.30f)

@Composable
internal fun Modifier.surfaceShadow(
    shape: Shape,
    elevation: SurfaceElevation = SurfaceElevation.Floating
): Modifier {
    val color = pixelShadowColor(MaterialTheme.colorScheme.surface)
    return shadow(
        elevation = elevation.depth,
        shape = shape,
        clip = false,
        ambientColor = color,
        spotColor = color
    )
}
