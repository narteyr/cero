package com.crunchy.cero.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.crunchy.cero.ui.theme.CeroTheme

@Composable
fun <T> SegmentedPills(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    itemHeight: Dp = 36.dp,
    itemPadding: Dp = 14.dp,
    outerPadding: Dp = 4.dp,
    spacing: Dp = 4.dp,
    textStyle: TextStyle = CeroTheme.type.secondary,
) {
    val colors = CeroTheme.colors
    val density = LocalDensity.current
    val bounds = remember { mutableStateMapOf<T, Pair<Int, Int>>() }
    val target = bounds[selected]
    val spec = spring<Dp>(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
    val indicatorX by animateDpAsState(with(density) { (target?.first ?: 0).toDp() }, spec, label = "segmentX")
    val indicatorW by animateDpAsState(with(density) { (target?.second ?: 0).toDp() }, spec, label = "segmentW")
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(colors.surface)
            .border(1.dp, colors.hairline, CircleShape)
            .padding(outerPadding),
    ) {
        if (target != null) {
            Box(
                Modifier
                    .offset(x = indicatorX)
                    .width(indicatorW)
                    .height(itemHeight)
                    .clip(CircleShape)
                    .background(colors.textPrimary),
            )
        }
        Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
            options.forEach { option ->
                val isSelected = option == selected
                val textColor by animateColorAsState(
                    if (isSelected) colors.background else colors.textSecondary,
                    tween(220),
                    label = "segmentText",
                )
                Box(
                    modifier = Modifier
                        .onPlaced { bounds[option] = it.positionInParent().x.toInt() to it.size.width }
                        .height(itemHeight)
                        .clip(CircleShape)
                        .selectable(
                            selected = isSelected,
                            role = Role.Tab,
                            onClick = withHaptic(CeroHaptic.Select) { onSelect(option) },
                        )
                        .padding(horizontal = itemPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label(option),
                        style = textStyle.copy(fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium),
                        color = textColor,
                    )
                }
            }
        }
    }
}
