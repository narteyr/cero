package com.crunchy.cero.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.crunchy.cero.ui.theme.CeroTheme

@Composable
fun Modifier.skeleton(shape: Shape = RoundedCornerShape(8.dp)): Modifier {
    val colors = CeroTheme.colors
    val base = colors.surface
    val glow = if (colors.isDark) colors.border else colors.raisedSurface
    val progress = rememberInfiniteTransition(label = "skeleton").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Restart),
        label = "skeletonSweep",
    )
    return clip(shape).drawBehind {
        drawRect(base)
        val band = 180.dp.toPx()
        val x = -band + progress.value * (size.width + band * 2)
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, glow.copy(alpha = 0.9f), Color.Transparent),
                start = Offset(x, 0f),
                end = Offset(x + band, 0f),
            ),
        )
    }
}
