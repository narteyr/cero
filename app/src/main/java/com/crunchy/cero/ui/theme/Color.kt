package com.crunchy.cero.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class CeroColors(
    val background: Color,
    val surface: Color,
    val hairline: Color,
    val border: Color,
    val borderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val onAccent: Color,
    val accentText: Color,
    val dialTick: Color,
    val dialBand: Color,
    val error: Color,
    val onError: Color,
    val errorSurface: Color,
    val errorText: Color,
    val raisedSurface: Color,
    val statusSurface: Color,
    val isDark: Boolean,
)

val DarkCeroColors = CeroColors(
    background = Color(0xFF1A1B1A),
    surface = Color(0xFF232523),
    hairline = Color(0xFF2B2D2B),
    border = Color(0xFF363936),
    borderStrong = Color(0xFF454844),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFA6A9A3),
    textMuted = Color(0xFF7C8078),
    accent = Color(0xFFC6F24E),
    onAccent = Color(0xFF1A1B1A),
    accentText = Color(0xFFC6F24E),
    dialTick = Color(0xFF3B3E3A),
    dialBand = Color.Transparent,
    error = Color(0xFFFF8A66),
    onError = Color(0xFF000000),
    errorSurface = Color(0xFF2A0F0C),
    errorText = Color(0xFFFF8A66),
    raisedSurface = Color(0xFF161616),
    statusSurface = Color(0xFF242424),
    isDark = true,
)

val LightCeroColors = CeroColors(
    background = Color(0xFFF4F5F1),
    surface = Color(0xFFEAECE5),
    hairline = Color(0xFFE2E4DD),
    border = Color(0xFFD7DAD0),
    borderStrong = Color(0xFFB9BDB0),
    textPrimary = Color(0xFF1A1B1A),
    textSecondary = Color(0xFF5E615A),
    textMuted = Color(0xFF878B7F),
    accent = Color(0xFFA3D40F),
    onAccent = Color(0xFF1A1B1A),
    accentText = Color(0xFF4F6B00),
    dialTick = Color(0xFFC9CCC1),
    dialBand = Color(0xFF1A1B1A),
    error = Color(0xFFC8401F),
    onError = Color(0xFFFFFFFF),
    errorSurface = Color(0xFFFDECEA),
    errorText = Color(0xFFB5381A),
    raisedSurface = Color(0xFFFFFFFF),
    statusSurface = Color(0xFFF0F0EE),
    isDark = false,
)

object Palette {
    val Lime = Color(0xFFC6F24E)
    val Lilac = Color(0xFFC3B2F8)
    val Pink = Color(0xFFF5B8C4)
    val Butter = Color(0xFFF4E58A)
    val Mint = Color(0xFFA8E0C2)
    val Sky = Color(0xFF8FCDF3)
    val Apricot = Color(0xFFF7C08A)
    val Ink = Color(0xFF1A1B1A)
    val Paper = Color(0xFFF4F5F1)
    val PaperLine = Color(0xFFB9BDB0)
}

object AvatarColors {
    val Apricot = Palette.Apricot
    val Lilac = Palette.Lilac
    val Sky = Palette.Sky
    val Butter = Palette.Butter
    val Pink = Palette.Pink
    val Mint = Palette.Mint

    val all = listOf(Apricot, Lilac, Sky, Butter, Pink, Mint)

    fun forKey(key: String): Color = all[Math.floorMod(key.hashCode(), all.size)]
}
