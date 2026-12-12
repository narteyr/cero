package com.crunchy.cero.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.key
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
fun Modifier.riseIn(
    delayMillis: Long = 0L,
    enabled: Boolean = true,
    lift: Dp = 14.dp,
): Modifier {
    val progress = remember { Animatable(if (enabled) 0f else 1f) }
    val liftPx = with(LocalDensity.current) { lift.toPx() }
    LaunchedEffect(Unit) {
        if (progress.value < 1f) {
            delay(delayMillis)
            progress.animateTo(1f, spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow))
        }
    }
    return graphicsLayer {
        val p = progress.value
        alpha = p.coerceIn(0f, 1f)
        translationY = liftPx * (1f - p)
        val scale = 0.97f + 0.03f * p
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun RollingText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    rollUp: Boolean = true,
) {
    Row(modifier) {
        text.forEachIndexed { index, char ->
            key(text.length - index) {
                AnimatedContent(
                    targetState = char,
                    transitionSpec = {
                        val dir = if (rollUp) 1 else -1
                        (slideInVertically(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) { it * dir / 2 } + fadeIn(tween(140)))
                            .togetherWith(slideOutVertically(tween(160)) { -it * dir / 2 } + fadeOut(tween(100)))
                            .using(SizeTransform(clip = false))
                    },
                    label = "rollingChar",
                ) { c ->
                    Text(text = c.toString(), style = style, color = color, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}
