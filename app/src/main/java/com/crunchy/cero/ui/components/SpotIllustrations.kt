package com.crunchy.cero.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crunchy.cero.R
import com.crunchy.cero.ui.theme.CeroTheme
import com.crunchy.cero.ui.theme.Palette

private const val RECEIPT_PAPER = "M45 8h60v100l-7.5-6-7.5 6-7.5-6-7.5 6-7.5-6-7.5 6-7.5-6-7.5 6z"
private const val RECEIPT_LINES = "M55 26h40M55 40h26M55 54h34M55 82h18"
private const val RECEIPT_TOTAL = "M85 82h10"
private const val RECEIPT_SCAN = "M28 66h94"
private const val RECEIPT_CORNERS = "M24 30V18h12M126 30V18h-12M24 96v12h12M126 96v12h-12"

private fun svgPath(data: String): Path = PathParser().parsePathString(data).toPath()

@Composable
fun ReceiptScanIllustration(modifier: Modifier = Modifier) {
    val colors = CeroTheme.colors
    val paths = remember {
        listOf(RECEIPT_PAPER, RECEIPT_LINES, RECEIPT_TOTAL, RECEIPT_SCAN, RECEIPT_CORNERS).map(::svgPath)
    }
    val paper = if (colors.isDark) Palette.Paper else colors.raisedSurface
    val outline = colors.border
    val scan = colors.accent
    val corners = colors.textPrimary
    val isDark = colors.isDark
    Canvas(modifier.size(width = 150.dp, height = 120.dp)) {
        scale(size.width / 150f, size.height / 120f, pivot = Offset.Zero) {
            drawPath(paths[0], paper)
            if (!isDark) drawPath(paths[0], outline, style = lineStyle(1.5f))
            drawPath(paths[1], Palette.PaperLine, style = lineStyle(4f))
            drawPath(paths[2], Palette.Ink, style = lineStyle(4f))
            drawPath(paths[3], scan, style = lineStyle(4f))
            drawPath(paths[4], corners, style = lineStyle(3f))
        }
    }
}

private fun lineStyle(width: Float) = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round)

@Composable
fun BringFriendsIllustration(modifier: Modifier = Modifier, ring: Color = CeroTheme.colors.surface) {
    Box(modifier.size(width = 228.dp, height = 84.dp)) {
        RingedAvatar(AvatarAnimal.Cat, 64.dp, ring, Modifier.align(Alignment.CenterStart))
        RingedAvatar(AvatarAnimal.Fox, 76.dp, ring, Modifier.align(Alignment.CenterStart).offset(x = 54.dp))
        RingedAvatar(AvatarAnimal.Frog, 64.dp, ring, Modifier.align(Alignment.CenterStart).offset(x = 120.dp))
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = 180.dp)
                .size(48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(ring)
                .padding(4.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Palette.Lime),
            contentAlignment = Alignment.Center,
        ) {
            CeroIcon(icon = R.drawable.ic_plus, size = 20.dp, tint = Palette.Ink)
        }
    }
}

@Composable
private fun RingedAvatar(animal: AvatarAnimal, size: Dp, ring: Color, modifier: Modifier) {
    Box(
        modifier = modifier
            .size(size + 8.dp)
            .clip(CircleShape)
            .background(ring)
            .padding(4.dp),
    ) {
        Avatar(animal = animal, size = size)
    }
}

@Composable
fun SpotCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    illustration: @Composable () -> Unit,
    footer: @Composable () -> Unit = {},
) {
    val colors = CeroTheme.colors
    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.border, shape)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
            contentAlignment = Alignment.Center,
        ) {
            illustration()
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                style = CeroTheme.type.body.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
            )
            Text(
                text = body,
                style = CeroTheme.type.secondary.copy(fontSize = 13.sp, lineHeight = 18.sp),
                color = colors.textSecondary,
            )
        }
        footer()
    }
}
