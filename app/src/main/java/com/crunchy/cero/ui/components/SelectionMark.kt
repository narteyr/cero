package com.crunchy.cero.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.crunchy.cero.R
import com.crunchy.cero.ui.theme.CeroTheme

@Composable
fun SelectionMark(selected: Boolean) {
    val colors = CeroTheme.colors
    val fill by animateColorAsState(if (selected) colors.accent else Color.Transparent, tween(180), label = "markFill")
    val ring by animateColorAsState(if (selected) colors.accent else colors.borderStrong, tween(180), label = "markRing")
    val checkScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
        label = "markCheck",
    )
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(fill)
            .border(1.5.dp, ring, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        CeroIcon(
            icon = R.drawable.ic_check,
            size = 14.dp,
            tint = colors.onAccent,
            modifier = Modifier.graphicsLayer {
                scaleX = checkScale
                scaleY = checkScale
                alpha = checkScale.coerceIn(0f, 1f)
            },
        )
    }
}
