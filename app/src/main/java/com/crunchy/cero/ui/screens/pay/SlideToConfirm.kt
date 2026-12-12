package com.crunchy.cero.ui.screens.pay

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.crunchy.cero.R
import com.crunchy.cero.ui.components.CeroIcon
import com.crunchy.cero.ui.theme.CeroTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val KnobSize = 56.dp
private val TrackHeight = 64.dp
private const val CONFIRM_THRESHOLD = 0.85f
private const val NUDGE_INTERVAL_MS = 4_000L

private val SettleSpring = spring<Float>(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)
private val SnapSpring = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)

@Composable
internal fun SlideToConfirm(
    label: String,
    confirmed: Boolean,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CeroTheme.colors
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val currentOnConfirm by rememberUpdatedState(onConfirm)
    val scope = rememberCoroutineScope()
    var dragging by remember { mutableStateOf(false) }
    var armed by remember { mutableStateOf(false) }

    val fill by animateFloatAsState(
        targetValue = if (confirmed) 1f else 0f,
        animationSpec = tween(durationMillis = 380),
        label = "fill",
    )
    val knobScale by animateFloatAsState(
        targetValue = if (dragging) 1.06f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "knobScale",
    )
    val knobElevation by animateDpAsState(if (dragging) 10.dp else 4.dp, label = "knobElevation")

    val shimmer = rememberInfiniteTransition(label = "shimmer")
    val sweep by shimmer.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(tween(2_200, easing = LinearEasing), RepeatMode.Restart),
        label = "sweep",
    )
    val chevronShift by shimmer.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "chevronShift",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(TrackHeight)
            .clip(CircleShape)
            .background(colors.surface)
            .border(1.dp, colors.border, CircleShape),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = fill }
                .background(colors.accent),
        )
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .padding(4.dp),
        ) {
            val maxPx = with(density) { (maxWidth - KnobSize).toPx() }.coerceAtLeast(0f)
            val trackPx = with(density) { maxWidth.toPx() }
            val offset = remember { Animatable(if (confirmed) maxPx else 0f) }
            val progress = if (maxPx == 0f) 0f else (offset.value / maxPx).coerceIn(0f, 1f)

            LaunchedEffect(confirmed, maxPx) {
                offset.animateTo(if (confirmed) maxPx else 0f, if (confirmed) SnapSpring else SettleSpring)
            }
            LaunchedEffect(confirmed, dragging, maxPx) {
                if (confirmed || dragging || maxPx == 0f) return@LaunchedEffect
                val nudge = with(density) { 14.dp.toPx() }
                while (true) {
                    delay(NUDGE_INTERVAL_MS)
                    offset.animateTo(nudge, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow))
                    offset.animateTo(0f, SettleSpring)
                }
            }

            Box(
                Modifier
                    .width(KnobSize + with(density) { offset.value.toDp() })
                    .height(KnobSize)
                    .graphicsLayer { alpha = 1f - fill }
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            0f to colors.accent.copy(alpha = 0.06f),
                            1f to colors.accent.copy(alpha = 0.10f + 0.32f * progress),
                        )
                    ),
            )

            AnimatedContent(
                targetState = label to confirmed,
                transitionSpec = {
                    (fadeIn(tween(220, delayMillis = 120)) + slideInVertically { it / 3 }) togetherWith
                        (fadeOut(tween(140)) + slideOutVertically { -it / 3 })
                },
                label = "label",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = if (confirmed) 0.dp else KnobSize - 8.dp, end = if (confirmed) KnobSize else 0.dp)
                    .graphicsLayer { alpha = if (confirmed) 1f else (1f - progress * 1.5f).coerceIn(0f, 1f) },
                contentAlignment = Alignment.Center,
            ) { (text, isDone) ->
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val base = CeroTheme.type.bodySmall.copy(fontWeight = FontWeight.Medium)
                    Text(
                        text = text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = if (isDone) {
                            base.copy(color = colors.onAccent)
                        } else {
                            base.copy(brush = shimmerBrush(sweep, trackPx, colors.textSecondary, colors.textPrimary))
                        },
                    )
                    if (!isDone) {
                        CeroIcon(
                            icon = R.drawable.ic_pay_chevrons,
                            size = 20.dp,
                            tint = colors.textMuted,
                            modifier = Modifier.graphicsLayer {
                                translationX = chevronShift * 4.dp.toPx()
                                alpha = 0.45f + 0.55f * chevronShift
                            },
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .offset { IntOffset(offset.value.roundToInt(), 0) }
                    .size(KnobSize)
                    .graphicsLayer {
                        scaleX = knobScale
                        scaleY = knobScale
                    }
                    .shadow(knobElevation, CircleShape, ambientColor = colors.accent, spotColor = colors.accent)
                    .clip(CircleShape)
                    .background(if (confirmed) colors.onAccent else colors.accent)
                    .semantics {
                        contentDescription = label
                        role = Role.Button
                        if (!confirmed) {
                            onClick {
                                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                currentOnConfirm()
                                true
                            }
                        }
                    }
                    .pointerInput(confirmed, maxPx) {
                        if (confirmed) return@pointerInput
                        detectHorizontalDragGestures(
                            onDragStart = {
                                dragging = true
                                armed = false
                                haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                            },
                            onDragEnd = {
                                dragging = false
                                scope.launch {
                                    if (offset.value > maxPx * CONFIRM_THRESHOLD) {
                                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                        offset.animateTo(maxPx, SnapSpring)
                                        currentOnConfirm()
                                    } else {
                                        offset.animateTo(0f, SettleSpring)
                                    }
                                }
                            },
                            onDragCancel = {
                                dragging = false
                                scope.launch { offset.animateTo(0f, SettleSpring) }
                            },
                        ) { change, dragAmount ->
                            change.consume()
                            val next = (offset.value + dragAmount).coerceIn(0f, maxPx)
                            val nowArmed = next > maxPx * CONFIRM_THRESHOLD
                            if (nowArmed != armed) {
                                armed = nowArmed
                                haptics.performHapticFeedback(
                                    if (nowArmed) HapticFeedbackType.GestureThresholdActivate
                                    else HapticFeedbackType.SegmentTick
                                )
                            }
                            scope.launch { offset.snapTo(next) }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = confirmed,
                    transitionSpec = {
                        scaleIn(spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium), initialScale = 0.3f) +
                            fadeIn() togetherWith scaleOut(targetScale = 0.3f) + fadeOut()
                    },
                    label = "knobIcon",
                ) { done ->
                    CeroIcon(
                        icon = if (done) R.drawable.ic_check else R.drawable.ic_pay_arrow_right,
                        size = 22.dp,
                        tint = if (done) colors.accent else colors.onAccent,
                        modifier = Modifier.graphicsLayer {
                            if (!done) translationX = (if (armed) 3.dp else 0.dp).toPx()
                        },
                    )
                }
            }
        }
    }
}

private fun shimmerBrush(sweep: Float, widthPx: Float, base: Color, highlight: Color): Brush {
    val center = sweep * widthPx
    val band = widthPx * 0.25f
    return Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(center - band, 0f),
        end = Offset(center + band, 0f),
    )
}
