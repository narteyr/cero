package com.crunchy.cero.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

val LocalCeroColors = staticCompositionLocalOf { DarkCeroColors }
val LocalCeroTypography = staticCompositionLocalOf { CeroTypography() }

private fun CeroColors.toColorScheme(): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accent,
        onPrimaryContainer = onAccent,
        secondary = textSecondary,
        onSecondary = background,
        tertiary = accentText,
        background = background,
        onBackground = textPrimary,
        surface = background,
        onSurface = textPrimary,
        surfaceVariant = surface,
        onSurfaceVariant = textSecondary,
        surfaceContainer = surface,
        surfaceContainerLow = surface,
        surfaceContainerHigh = surface,
        surfaceContainerHighest = surface,
        outline = borderStrong,
        outlineVariant = hairline,
        error = error,
        onError = onError,
        errorContainer = errorSurface,
        onErrorContainer = error,
    )
}

@Composable
fun CeroTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val target = if (darkTheme) DarkCeroColors else LightCeroColors
    val colors = CeroColors(
        background = animateColorAsState(target.background, ThemeFade, label = "background").value,
        surface = animateColorAsState(target.surface, ThemeFade, label = "surface").value,
        hairline = animateColorAsState(target.hairline, ThemeFade, label = "hairline").value,
        border = animateColorAsState(target.border, ThemeFade, label = "border").value,
        borderStrong = animateColorAsState(target.borderStrong, ThemeFade, label = "borderStrong").value,
        textPrimary = animateColorAsState(target.textPrimary, ThemeFade, label = "textPrimary").value,
        textSecondary = animateColorAsState(target.textSecondary, ThemeFade, label = "textSecondary").value,
        textMuted = animateColorAsState(target.textMuted, ThemeFade, label = "textMuted").value,
        accent = animateColorAsState(target.accent, ThemeFade, label = "accent").value,
        onAccent = animateColorAsState(target.onAccent, ThemeFade, label = "onAccent").value,
        accentText = animateColorAsState(target.accentText, ThemeFade, label = "accentText").value,
        dialTick = animateColorAsState(target.dialTick, ThemeFade, label = "dialTick").value,
        dialBand = animateColorAsState(target.dialBand, ThemeFade, label = "dialBand").value,
        error = animateColorAsState(target.error, ThemeFade, label = "error").value,
        onError = animateColorAsState(target.onError, ThemeFade, label = "onError").value,
        errorSurface = animateColorAsState(target.errorSurface, ThemeFade, label = "errorSurface").value,
        errorText = animateColorAsState(target.errorText, ThemeFade, label = "errorText").value,
        raisedSurface = animateColorAsState(target.raisedSurface, ThemeFade, label = "raisedSurface").value,
        statusSurface = animateColorAsState(target.statusSurface, ThemeFade, label = "statusSurface").value,
        isDark = target.isDark,
    )

    CompositionLocalProvider(
        LocalCeroColors provides colors,
        LocalCeroTypography provides CeroTypography(),
    ) {
        MaterialTheme(
            colorScheme = colors.toColorScheme(),
            typography = Typography,
            shapes = Shapes,
            content = content
        )
    }
}

private val ThemeFade = tween<Color>(durationMillis = 380)

object CeroTheme {
    val colors: CeroColors
        @Composable
        @ReadOnlyComposable
        get() = LocalCeroColors.current

    val type: CeroTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalCeroTypography.current
}
