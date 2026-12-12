package com.crunchy.cero.ui.theme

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
    val colors = if (darkTheme) DarkCeroColors else LightCeroColors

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
