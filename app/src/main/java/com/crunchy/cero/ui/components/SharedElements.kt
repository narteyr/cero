package com.crunchy.cero.ui.components

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.navigation3.ui.LocalNavAnimatedContentScope

val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

const val FIND_FRIENDS_SEARCH_KEY = "find-friends-search"

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedSearchBounds(key: String?): Modifier {
    val shared = LocalSharedTransitionScope.current
    if (key == null || shared == null) return this
    val animated = LocalNavAnimatedContentScope.current
    return with(shared) {
        this@sharedSearchBounds.sharedBounds(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = animated,
            boundsTransform = { _, _ -> spring(dampingRatio = 0.86f, stiffness = 420f) },
            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
            clipInOverlayDuringTransition = OverlayClip(CircleShape),
        )
    }
}
