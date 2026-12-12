package com.crunchy.cero.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import com.crunchy.cero.ui.theme.CeroTheme

private const val RING_START = 50f
private const val RING_SWEEP = 259.7f
private const val PIECE_START = -34.7f
private const val PIECE_SWEEP = 69.7f

data class CeroMarkColors(val ring: Color, val piece: Color)

@Composable
fun ceroMarkColors(): CeroMarkColors {
    val colors = CeroTheme.colors
    return if (colors.isDark) CeroMarkColors(colors.accent, colors.textPrimary) else CeroMarkColors(colors.textPrimary, colors.accent)
}

fun DrawScope.drawCeroMark(
    colors: CeroMarkColors,
    ringProgress: Float = 1f,
    pieceProgress: Float = 1f,
    strokeRatio: Float = 0.16f,
    radiusRatio: Float = 0.30f,
) {
    val stroke = size.minDimension * strokeRatio
    val radius = size.minDimension * radiusRatio
    val topLeft = Offset(center.x - radius, center.y - radius)
    val arcSize = Size(radius * 2, radius * 2)
    val ring = RING_SWEEP * ringProgress.coerceIn(0f, 1f)
    if (ring > 0f) {
        drawArc(colors.ring, startAngle = RING_START, sweepAngle = ring, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
    }
    val piece = PIECE_SWEEP * pieceProgress.coerceIn(0f, 1f)
    if (piece > 0f) {
        val start = PIECE_START + (PIECE_SWEEP - piece) / 2f
        drawArc(colors.piece, startAngle = start, sweepAngle = piece, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
    }
}

@Composable
fun SpinningCeroMark(
    modifier: Modifier = Modifier,
    strokeRatio: Float = 0.18f,
    radiusRatio: Float = 0.32f,
) {
    val colors = ceroMarkColors()
    val spin = rememberInfiniteTransition(label = "ceroSpin")
    val rotation by spin.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "rotation",
    )
    Canvas(modifier.graphicsLayer { rotationZ = rotation }) {
        drawCeroMark(colors, strokeRatio = strokeRatio, radiusRatio = radiusRatio)
    }
}
