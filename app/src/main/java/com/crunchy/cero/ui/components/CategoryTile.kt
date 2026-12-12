package com.crunchy.cero.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.crunchy.cero.ui.category.ExpenseCategory
import com.crunchy.cero.ui.theme.CeroTheme
import com.crunchy.cero.ui.theme.Palette

@Composable
fun CategoryTile(
    category: ExpenseCategory,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
) {
    val colors = CeroTheme.colors
    val shape = RoundedCornerShape(size * 0.3125f)
    val tint = category.tint
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .then(
                if (tint != null) {
                    Modifier.background(tint)
                } else {
                    Modifier
                        .background(colors.surface)
                        .border(1.dp, colors.border, shape)
                }
            ),
        contentAlignment = Alignment.Center,
    ) {
        CeroIcon(
            icon = category.icon,
            size = size * 0.47f,
            tint = if (tint != null) Palette.Ink else colors.textSecondary,
            contentDescription = stringResource(category.label),
        )
    }
}
