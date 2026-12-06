package com.rywent.pixelhabit.presentation.screens.home.components


import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rywent.pixelhabit.R
import com.rywent.pixelhabit.ui.theme.StreakArtwork
import com.rywent.pixelhabit.ui.theme.SurfaceElevation
import com.rywent.pixelhabit.ui.theme.surfaceShadow


@Composable
fun StreakCard(
    currentStreak: Int,
    modifier: Modifier = Modifier,
    onStreakClick: () -> Unit = {}
) {
    val scheme = MaterialTheme.colorScheme

    Box(
        modifier = modifier
            .size(width = StreakArtwork.width.dp, height = StreakArtwork.height.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(StreakArtwork.pillWidth.dp)
                .height(StreakArtwork.pillHeight.dp)
                .graphicsLayer {
                    rotationZ = StreakArtwork.pillAngle
                }
                .surfaceShadow(RoundedCornerShape(StreakArtwork.pillRadius.dp), SurfaceElevation.Prominent)
                .clip(RoundedCornerShape(StreakArtwork.pillRadius.dp))
                .background(
                    Brush.linearGradient(
                        start = Offset(Float.POSITIVE_INFINITY, 0f),
                        end = Offset(0f, Float.POSITIVE_INFINITY),
                        colors = StreakArtwork.gradient(scheme)
                    )
                )
        )

        Icon(
            painter = painterResource(R.drawable.widget_fire),
            contentDescription = null,
            tint = scheme.primary,
            modifier = Modifier
                .size(StreakArtwork.flameSize.dp)
                .offset(x = StreakArtwork.flameOffsetX.dp, y = StreakArtwork.flameOffsetY.dp)
        )

        Text(
            text = currentStreak.toString(),
            color = scheme.primary,
            fontSize = StreakArtwork.numberSize(currentStreak).sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = StreakArtwork.letterSpacing.sp,
            textAlign = TextAlign.Right,
            softWrap = false,
            modifier = Modifier
                .width(130.dp)
                .offset(x = StreakArtwork.numberOffsetX.dp, y = StreakArtwork.numberOffsetY.dp)
                .wrapContentWidth(Alignment.CenterHorizontally)
        )
    }
}
