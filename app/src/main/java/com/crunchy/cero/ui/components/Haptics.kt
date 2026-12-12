package com.crunchy.cero.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

object CeroHaptic {
    val Tap = HapticFeedbackType.VirtualKey
    val Select = HapticFeedbackType.SegmentTick
    val Confirm = HapticFeedbackType.Confirm
    val Reject = HapticFeedbackType.Reject
    val ToggleOn = HapticFeedbackType.ToggleOn
    val ToggleOff = HapticFeedbackType.ToggleOff
    val LongPress = HapticFeedbackType.LongPress
}

@Composable
fun withHaptic(type: HapticFeedbackType = CeroHaptic.Tap, onClick: () -> Unit): () -> Unit {
    val haptics = LocalHapticFeedback.current
    val latest by rememberUpdatedState(onClick)
    return remember(haptics, type) {
        {
            haptics.performHapticFeedback(type)
            latest()
        }
    }
}

@Composable
fun rememberHaptic(): (HapticFeedbackType) -> Unit {
    val haptics = LocalHapticFeedback.current
    return remember(haptics) { { type -> haptics.performHapticFeedback(type) } }
}
