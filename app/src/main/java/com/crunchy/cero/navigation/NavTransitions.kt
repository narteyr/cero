package com.crunchy.cero.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.navigation3.scene.Scene

private const val PushDurationMs = 420
private const val ParallaxDivisor = 4
private const val CoveredAlpha = 0.55f
private val EmphasizedEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

private fun <T> pushSpec() = tween<T>(PushDurationMs, easing = EmphasizedEasing)

fun <T : Any> pushTransition(): AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform = {
    slideInHorizontally(pushSpec()) { it } togetherWith
        (slideOutHorizontally(pushSpec()) { -it / ParallaxDivisor } + fadeOut(pushSpec(), targetAlpha = CoveredAlpha))
}

fun <T : Any> popTransition(): AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform = {
    (slideInHorizontally(pushSpec()) { -it / ParallaxDivisor } + fadeIn(pushSpec(), initialAlpha = CoveredAlpha))
        .togetherWith(slideOutHorizontally(pushSpec()) { it })
        .apply { targetContentZIndex = -1f }
}

fun <T : Any> predictivePopTransition(): AnimatedContentTransitionScope<Scene<T>>.(Int) -> ContentTransform = {
    popTransition<T>()()
}
