package com.crunchy.cero.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crunchy.cero.ui.theme.CeroTheme
import com.crunchy.cero.ui.theme.Sizes

@Composable
fun CeroIcon(
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    size: Dp = Sizes.icon,
    contentDescription: String? = null,
    tint: Color = CeroTheme.colors.textPrimary,
) {
    Icon(
        painter = painterResource(icon),
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier.size(size),
    )
}

@Composable
fun CircleIconButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    bordered: Boolean = true,
    size: Dp = Sizes.iconButton,
    iconSize: Dp = 20.dp,
) {
    val colors = CeroTheme.colors
    val base = modifier
        .size(size)
        .clip(CircleShape)
    Box(
        modifier = (if (bordered) base.border(1.dp, colors.border, CircleShape) else base)
            .clickable(onClick = withHaptic(CeroHaptic.Tap, onClick)),
        contentAlignment = Alignment.Center,
    ) {
        CeroIcon(icon = icon, size = iconSize, contentDescription = contentDescription)
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = Sizes.mainButtonHeight,
    @DrawableRes leadingIcon: Int? = null,
    enabled: Boolean = true,
) {
    val colors = CeroTheme.colors
    Row(
        modifier = modifier
            .height(height)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(CircleShape)
            .background(colors.accent)
            .clickable(enabled = enabled, onClick = withHaptic(CeroHaptic.Confirm, onClick)),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            CeroIcon(icon = leadingIcon, size = 18.dp, tint = colors.onAccent)
        }
        Text(text = text, style = CeroTheme.type.button, color = colors.onAccent)
    }
}

@Composable
fun OutlinePillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CeroTheme.colors
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(CircleShape)
            .border(1.dp, colors.borderStrong, CircleShape)
            .clickable(onClick = withHaptic(CeroHaptic.Tap, onClick))
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = CeroTheme.type.bodySmall.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
            color = colors.textPrimary,
        )
    }
}

@Composable
fun CaptionText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = CeroTheme.type.caption,
        color = CeroTheme.colors.textSecondary,
        modifier = modifier,
    )
}

@Composable
fun ScreenTopBar(
    title: String,
    @DrawableRes icon: Int,
    iconDescription: String,
    onIconClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        CircleIconButton(icon = icon, contentDescription = iconDescription, onClick = onIconClick)
        CaptionText(title)
        Spacer(Modifier.size(Sizes.iconButton))
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        CaptionText(title)
        trailing()
    }
}

@Composable
fun ListRow(
    modifier: Modifier = Modifier,
    height: Dp = 60.dp,
    onClick: (() -> Unit)? = null,
    leading: @Composable () -> Unit,
    trailing: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    Column(modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = Sizes.hairline, color = CeroTheme.colors.hairline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(height - Sizes.hairline)
                .then(if (onClick != null) Modifier.clickable(onClick = withHaptic(CeroHaptic.Tap, onClick)) else Modifier),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            leading()
            Box(Modifier.weight(1f)) { content() }
            trailing()
        }
    }
}

@Composable
fun TitleSubtitle(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(text = title, style = CeroTheme.type.body, color = CeroTheme.colors.textPrimary)
        Text(text = subtitle, style = CeroTheme.type.secondary, color = CeroTheme.colors.textSecondary)
    }
}
