package com.crunchy.cero.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.crunchy.cero.R
import com.crunchy.cero.ui.theme.CeroTheme
import kotlinx.coroutines.delay

private val FieldHeight = 54.dp
private val HaloSpread = 4.dp

@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    isSearching: Boolean = false,
    autoFocus: Boolean = false,
    sharedKey: String? = null,
) {
    val colors = CeroTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val active = focused || value.isNotEmpty()

    LaunchedEffect(autoFocus) {
        if (autoFocus) {
            delay(AUTO_FOCUS_DELAY_MS)
            focusRequester.requestFocus()
        }
    }

    val focusColor = if (colors.isDark) colors.accent else colors.textPrimary
    val borderColor by animateColorAsState(
        targetValue = if (focused) focusColor else colors.borderStrong,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "border",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (focused) 1.5.dp else 1.dp,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "borderWidth",
    )
    val fill by animateColorAsState(
        targetValue = if (focused && !colors.isDark) colors.raisedSurface else colors.surface,
        animationSpec = tween(220),
        label = "fill",
    )
    val halo by animateFloatAsState(
        targetValue = if (focused) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "halo",
    )
    val iconTint by animateColorAsState(
        targetValue = if (active) colors.textPrimary else colors.textSecondary,
        animationSpec = tween(220),
        label = "iconTint",
    )
    val iconScale by animateFloatAsState(
        targetValue = if (focused) 1.08f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "iconScale",
    )
    val haloColor = focusColor
    val haloAlpha = if (colors.isDark) 0.28f else 0.08f

    Row(
        modifier = modifier
            .sharedSearchBounds(sharedKey)
            .fillMaxWidth()
            .height(FieldHeight)
            .drawBehind {
                if (halo > 0.01f) {
                    val spread = HaloSpread.toPx() * halo
                    drawRoundRect(
                        color = haloColor.copy(alpha = haloAlpha * halo.coerceIn(0f, 1f)),
                        topLeft = Offset(-spread, -spread),
                        size = Size(size.width + spread * 2, size.height + spread * 2),
                        cornerRadius = CornerRadius(size.height / 2 + spread),
                    )
                }
            }
            .clip(CircleShape)
            .background(fill)
            .border(borderWidth, borderColor, CircleShape)
            .clickable(interactionSource = null, indication = null) {
                focusRequester.requestFocus()
                keyboard?.show()
            }
            .padding(start = 18.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .scale(iconScale),
            contentAlignment = Alignment.Center,
        ) {
            Crossfade(targetState = isSearching, animationSpec = tween(200), label = "searchIcon") { searching ->
                if (searching) {
                    SpinningCeroMark(modifier = Modifier.size(18.dp))
                } else {
                    CeroIcon(icon = R.drawable.ic_search, size = 18.dp, tint = iconTint)
                }
            }
        }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (placeholder != null) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = value.isEmpty(),
                    enter = fadeIn(tween(180)) + slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 8 },
                    exit = fadeOut(tween(120)) + slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) { it / 8 },
                ) {
                    Text(
                        text = placeholder,
                        style = CeroTheme.type.body.copy(fontWeight = FontWeight.Normal),
                        color = colors.textMuted,
                        maxLines = 1,
                    )
                }
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                cursorBrush = SolidColor(focusColor),
                interactionSource = interaction,
                textStyle = CeroTheme.type.body.copy(fontWeight = FontWeight.Normal, color = colors.textPrimary),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Search,
                ),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
            )
        }
        ClearButton(
            visible = value.isNotEmpty(),
            onClear = {
                onValueChange("")
                focusRequester.requestFocus()
            },
        )
    }
}

@Composable
private fun ClearButton(visible: Boolean, onClear: () -> Unit) {
    val colors = CeroTheme.colors
    val description = stringResource(R.string.cd_clear_search)
    AnimatedVisibility(
        visible = visible,
        enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium), initialScale = 0.4f) + fadeIn(tween(120)),
        exit = scaleOut(tween(140), targetScale = 0.4f) + fadeOut(tween(120)),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = withHaptic(CeroHaptic.Tap, onClear))
                .semantics { contentDescription = description },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(colors.textMuted.copy(alpha = if (colors.isDark) 0.45f else 0.35f)),
                contentAlignment = Alignment.Center,
            ) {
                CeroIcon(icon = R.drawable.ic_close, size = 12.dp, tint = colors.textPrimary)
            }
        }
    }
}

private const val AUTO_FOCUS_DELAY_MS = 320L


@Composable
fun SearchLauncher(
    placeholder: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp,
    sharedKey: String? = null,
) {
    val colors = CeroTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "launcherPress",
    )
    Row(
        modifier = modifier
            .sharedSearchBounds(sharedKey)
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(colors.surface)
            .border(1.dp, colors.hairline, CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = withHaptic(CeroHaptic.Tap, onClick),
            )
            .semantics { contentDescription = placeholder }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CeroIcon(icon = R.drawable.ic_search, size = 18.dp, tint = colors.textSecondary)
        Text(
            text = placeholder,
            style = CeroTheme.type.body.copy(fontWeight = FontWeight.Normal, fontSize = 15.sp),
            color = colors.textMuted,
            maxLines = 1,
        )
    }
}
