package com.crunchy.cero.ui.screens.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crunchy.cero.R
import com.crunchy.cero.ui.theme.BricolageGrotesque
import com.crunchy.cero.ui.theme.CeroTheme
import com.crunchy.cero.ui.theme.Inter
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

private val MarkSize = 132.dp
private val MarkRise = 47.dp
private val WordmarkOffset = 60.dp
private val EntryLift = 8.dp
private const val PieceStart = -34.7f
private const val PieceSweep = 69.7f
private const val LoopMillis = 4000

@Composable
fun SplashScreen(modifier: Modifier = Modifier) {
    val colors = CeroTheme.colors
    val ringColor = if (colors.isDark) colors.accent else colors.textPrimary
    val pieceColor = if (colors.isDark) colors.textPrimary else colors.accent

    val rise = remember { Animatable(0f) }
    val wordmark = remember { Animatable(0f) }
    val tagline = remember { Animatable(0f) }
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(Unit) {
        launch {
            rise.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        }
        launch {
            delay(250)
            wordmark.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
        }
        launch {
            delay(450)
            tagline.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
        }
    }

    val loop = rememberInfiniteTransition(label = "splash")
    val piece by loop.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = InfiniteRepeatableSpec(
            keyframes {
                durationMillis = LoopMillis
                1f at 900 using FastOutSlowInEasing
                0f at 1700
                0f at 2300 using FastOutSlowInEasing
                1f at 3100
            },
            RepeatMode.Restart,
        ),
        label = "piece",
    )
    val breathe by loop.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = InfiniteRepeatableSpec(
            keyframes {
                durationMillis = LoopMillis
                1f at 900 using FastOutSlowInEasing
                0.95f at 1700
                0.95f at 2300 using FastOutSlowInEasing
                1f at 3100
            },
            RepeatMode.Restart,
        ),
        label = "breathe",
    )

    LaunchedEffect(Unit) {
        snapshotFlow { piece >= 1f }
            .drop(1)
            .filter { it }
            .collect { haptics.performHapticFeedback(HapticFeedbackType.ToggleOn) }
    }

    val density = LocalDensity.current
    val riseOffsetPx = with(density) { MarkRise.toPx() }
    val liftPx = with(density) { EntryLift.toPx() }
    val wordmarkOffsetPx = with(density) { WordmarkOffset.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        SplashMark(
            ringColor = ringColor,
            pieceColor = pieceColor,
            piece = piece,
            modifier = Modifier
                .align(Alignment.Center)
                .size(MarkSize)
                .graphicsLayer {
                    translationY = -riseOffsetPx * rise.value
                    scaleX = breathe
                    scaleY = breathe
                },
        )
        Text(
            text = stringResource(R.string.logo_wordmark),
            fontFamily = BricolageGrotesque,
            fontWeight = FontWeight.Bold,
            fontSize = 46.sp,
            lineHeight = 46.sp,
            letterSpacing = (-1.4).sp,
            color = colors.textPrimary,
            modifier = Modifier
                .align(Alignment.Center)
                .graphicsLayer {
                    alpha = wordmark.value
                    translationY = wordmarkOffsetPx + liftPx * (1f - wordmark.value)
                },
        )
        Text(
            text = stringResource(R.string.splash_tagline),
            fontFamily = Inter,
            fontSize = 14.sp,
            color = colors.textSecondary,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 32.dp)
                .graphicsLayer {
                    alpha = tagline.value
                    translationY = liftPx * (1f - tagline.value)
                },
        )
    }
}

@Composable
private fun SplashMark(
    ringColor: Color,
    pieceColor: Color,
    piece: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        val stroke = size.minDimension * 0.16f
        val radius = size.minDimension * 0.30f
        val topLeft = Offset(center.x - radius, center.y - radius)
        val arcSize = Size(radius * 2, radius * 2)
        drawArc(ringColor, startAngle = 50f, sweepAngle = 259.7f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
        if (piece > 0f) {
            val sweep = PieceSweep * piece
            val start = PieceStart + (PieceSweep - sweep) / 2f
            drawArc(pieceColor, startAngle = start, sweepAngle = sweep, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
        }
    }
}
