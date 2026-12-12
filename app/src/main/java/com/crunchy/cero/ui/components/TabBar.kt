package com.crunchy.cero.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crunchy.cero.R
import com.crunchy.cero.ui.theme.CeroTheme
import com.crunchy.cero.ui.theme.Spacing

val LocalHasNewActivity = compositionLocalOf { false }

enum class CeroTab(@StringRes val label: Int, @DrawableRes val icon: Int) {
    Home(R.string.tab_home, R.drawable.ic_home),
    Friends(R.string.tab_friends, R.drawable.ic_friends),
    Activity(R.string.tab_activity, R.drawable.ic_activity),
}

private val PillShape = RoundedCornerShape(32.dp)
private val LensShape = RoundedCornerShape(26.dp)

private data class TabBarStyle(
    val fill: Color,
    val border: Color,
    val lens: Color,
    val selected: Color,
    val unselected: Color,
)

@Composable
private fun tabBarStyle(): TabBarStyle {
    val colors = CeroTheme.colors
    return if (colors.isDark) {
        TabBarStyle(
            fill = colors.surface.copy(alpha = 0.94f),
            border = colors.border,
            lens = Color.White.copy(alpha = 0.12f),
            selected = colors.textPrimary,
            unselected = Color(0xFFC8C8C8),
        )
    } else {
        TabBarStyle(
            fill = colors.raisedSurface.copy(alpha = 0.94f),
            border = colors.border,
            lens = Color.Black.copy(alpha = 0.06f),
            selected = colors.textPrimary,
            unselected = colors.textSecondary,
        )
    }
}

@Composable
fun CeroTabBar(
    selected: CeroTab,
    onSelect: (CeroTab) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CeroTheme.colors
    val style = tabBarStyle()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, colors.background.copy(alpha = 0.9f)))),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.bottomBarMargin)
                .padding(top = Spacing.xl, bottom = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(62.dp)
                    .shadow(elevation = 18.dp, shape = PillShape, ambientColor = Color.Black, spotColor = Color.Black)
                    .clip(PillShape)
                    .background(style.fill)
                    .border(1.dp, style.border, PillShape)
                    .padding(5.dp)
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                val hasNewActivity = LocalHasNewActivity.current
                CeroTab.entries.forEach { tab ->
                    TabItem(
                        tab = tab,
                        isSelected = tab == selected,
                        showDot = tab == CeroTab.Activity && tab != selected && hasNewActivity,
                        style = style,
                        onClick = { onSelect(tab) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            AddButton(onClick = onAdd)
        }
    }
}

@Composable
private fun TabItem(
    tab: CeroTab,
    isSelected: Boolean,
    style: TabBarStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDot: Boolean = false,
) {
    val newDescription = stringResource(R.string.activity_cd_new)
    val lens by animateColorAsState(if (isSelected) style.lens else Color.Transparent, label = "lens")
    val content by animateColorAsState(if (isSelected) style.selected else style.unselected, label = "content")
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(LensShape)
            .background(lens)
            .selectable(selected = isSelected, role = Role.Tab, onClick = withHaptic(CeroHaptic.Select, onClick))
            .then(if (showDot) Modifier.semantics { stateDescription = newDescription } else Modifier),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box {
            CeroIcon(icon = tab.icon, size = 20.dp, tint = content)
            if (showDot) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 3.dp, y = (-2).dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(CeroTheme.colors.accent),
                )
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = stringResource(tab.label),
            color = content,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
private fun AddButton(onClick: () -> Unit) {
    val colors = CeroTheme.colors
    val description = stringResource(R.string.cd_add_cost)
    Box(
        modifier = Modifier
            .size(62.dp)
            .shadow(elevation = 12.dp, shape = CircleShape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(CircleShape)
            .background(colors.accent.copy(alpha = 0.94f))
            .clickable(role = Role.Button, onClick = withHaptic(CeroHaptic.Tap, onClick))
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        CeroIcon(icon = R.drawable.ic_plus, size = 24.dp, tint = colors.onAccent)
    }
}

@Composable
private fun TabBarPreviewContent() {
    Box(
        Modifier
            .fillMaxSize()
            .background(CeroTheme.colors.background),
        contentAlignment = Alignment.BottomCenter,
    ) {
        CeroTabBar(selected = CeroTab.Home, onSelect = {}, onAdd = {})
    }
}

@Preview(widthDp = 390, heightDp = 160)
@Composable
private fun TabBarDarkPreview() {
    CeroTheme(darkTheme = true) { TabBarPreviewContent() }
}

@Preview(widthDp = 390, heightDp = 160)
@Composable
private fun TabBarLightPreview() {
    CeroTheme(darkTheme = false) { TabBarPreviewContent() }
}
