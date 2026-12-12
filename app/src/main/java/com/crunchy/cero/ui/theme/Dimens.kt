package com.crunchy.cero.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object Spacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp

    val screenMargin = 24.dp
    val bottomBarMargin = 16.dp
}

object Sizes {
    val mainButtonHeight = 58.dp
    val iconButton = 44.dp
    val icon = 22.dp
    val iconStroke = 1.5.dp
    val listRowHeight = 64.dp
    val hairline = 1.dp
    val avatarList = 36.dp
    val avatarPicker = 40.dp
    val avatarHeader = 44.dp
    val dialArcThickness = 12.dp
    const val DIAL_MINOR_TICK_DEGREES = 3f
    const val DIAL_MAJOR_TICK_DEGREES = 30f
}

object CeroShapes {
    val pill = CircleShape
    val card = RoundedCornerShape(24.dp)
}

val Shapes = Shapes(
    extraSmall = CircleShape,
    small = CircleShape,
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)
