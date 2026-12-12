package com.crunchy.cero.ui.screens.creategroup

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.crunchy.cero.ui.components.RollingText
import com.crunchy.cero.ui.components.riseIn
import kotlinx.coroutines.delay
import com.crunchy.cero.ui.components.SelectionMark
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.crunchy.cero.R
import com.crunchy.cero.ui.components.Avatar
import com.crunchy.cero.ui.components.AvatarStack
import com.crunchy.cero.ui.components.CeroIcon
import com.crunchy.cero.ui.components.CurrencyPickerSheet
import com.crunchy.cero.ui.components.ListRow
import com.crunchy.cero.ui.components.PrimaryButton
import com.crunchy.cero.ui.components.ScreenTopBar
import com.crunchy.cero.ui.components.SectionHeader
import com.crunchy.cero.ui.components.TitleSubtitle
import com.crunchy.cero.ui.components.currencySymbol
import com.crunchy.cero.ui.components.memberSummary
import com.crunchy.cero.ui.theme.BricolageGrotesque
import com.crunchy.cero.ui.theme.CeroTheme
import com.crunchy.cero.ui.theme.Sizes
import com.crunchy.cero.ui.theme.Spacing

@Composable
fun CreateGroupScreen(
    modifier: Modifier = Modifier,
    viewModel: CreateGroupScreenViewModel = hiltViewModel(),
    onClose: () -> Unit = {},
    onAddByUsername: () -> Unit = {},
    onCreate: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    if (state.isPickingCurrency) {
        CurrencyPickerSheet(
            selected = state.currency,
            onSelect = viewModel::selectCurrency,
            onDismiss = viewModel::closeCurrencyPicker,
        )
    }
    CreateGroupContent(
        state = state,
        modifier = modifier,
        onClose = onClose,
        onGroupNameChange = viewModel::onGroupNameChange,
        onCurrency = viewModel::openCurrencyPicker,
        onToggleFriend = viewModel::toggleFriend,
        onAddByUsername = onAddByUsername,
        onCreate = { viewModel.createGroup(onCreated = onCreate) },
    )
}

@Composable
fun CreateGroupContent(
    state: CreateGroupUiState,
    modifier: Modifier = Modifier,
    onClose: () -> Unit = {},
    onGroupNameChange: (String) -> Unit = {},
    onCurrency: () -> Unit = {},
    onToggleFriend: (String) -> Unit = {},
    onAddByUsername: () -> Unit = {},
    onCreate: () -> Unit = {},
) {
    val colors = CeroTheme.colors
    var introPlayed by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(CREATE_GROUP_INTRO_MILLIS)
        introPlayed = true
    }
    val animateIn = remember { !introPlayed }
    val previousCount = remember { mutableIntStateOf(state.memberCount) }
    val countUp = state.memberCount >= previousCount.intValue
    SideEffect { previousCount.intValue = state.memberCount }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding(),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screenMargin)
                .padding(top = Spacing.lg),
        ) {
            ScreenTopBar(
                title = stringResource(R.string.new_group),
                icon = R.drawable.ic_close,
                iconDescription = stringResource(R.string.cd_close),
                onIconClick = onClose,
            )
            GroupNameField(
                value = state.groupName,
                onValueChange = onGroupNameChange,
                modifier = Modifier.padding(top = 26.dp),
            )
            ListRow(
                height = 58.dp,
                onClick = onCurrency,
                modifier = Modifier.padding(top = 14.dp),
                leading = {},
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.currency_code_symbol, state.currency, currencySymbol(state.currency)),
                            style = CeroTheme.type.bodySmall.copy(fontSize = 14.sp),
                            color = colors.textSecondary,
                        )
                        CeroIcon(icon = R.drawable.ic_chevron_right, size = 16.dp, tint = colors.textSecondary)
                    }
                },
            ) {
                TitleSubtitle(
                    title = stringResource(R.string.group_currency),
                    subtitle = stringResource(R.string.group_currency_locked),
                )
            }
            Row(
                modifier = Modifier.padding(top = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AvatarStack(
                    animals = listOf(state.myAvatar) + state.selected.map { it.avatar },
                    keys = listOf<Any>("me") + state.selected.map { it.id },
                )
                AnimatedContent(
                    targetState = memberSummary(state.selected.map { it.name }),
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                    label = "memberSummary",
                ) { summary ->
                    Text(
                        text = summary,
                        style = CeroTheme.type.bodySmall.copy(fontSize = 14.sp),
                        color = colors.textPrimary,
                    )
                }
            }
            SectionHeader(
                title = stringResource(R.string.add_from_friends),
                modifier = Modifier.padding(top = 26.dp),
            ) {
                RollingText(
                    text = stringResource(R.string.selected_count, state.selectedIds.size),
                    style = CeroTheme.type.secondary,
                    color = colors.textSecondary,
                    rollUp = countUp,
                )
            }
            state.friends.forEachIndexed { index, friend ->
                val selected = friend.id in state.selectedIds
                ListRow(
                    onClick = { onToggleFriend(friend.id) },
                    modifier = Modifier.riseIn(delayMillis = 120L + index * 45L, enabled = animateIn),
                    leading = { Avatar(animal = friend.avatar, size = Sizes.avatarPicker) },
                    trailing = { SelectionMark(selected) },
                ) {
                    TitleSubtitle(title = friend.name, subtitle = stringResource(R.string.username_handle, friend.username))
                }
            }
            ListRow(
                onClick = onAddByUsername,
                leading = { DashedAddCircle() },
            ) {
                Text(text = stringResource(R.string.add_someone_by_username), style = CeroTheme.type.body, color = colors.textPrimary)
            }
        }
        var lastError by remember { mutableStateOf(state.errorRes) }
        if (state.errorRes != null) lastError = state.errorRes
        AnimatedVisibility(
            visible = state.errorRes != null,
            enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
            exit = shrinkVertically(tween(200)) + fadeOut(tween(150)),
        ) {
            lastError?.let { error ->
                Text(
                    text = stringResource(error),
                    style = CeroTheme.type.secondary,
                    color = colors.errorText,
                    modifier = Modifier.padding(horizontal = Spacing.screenMargin, vertical = Spacing.sm),
                )
            }
        }
        PrimaryButton(
            text = stringResource(R.string.create_group_of, state.memberCount),
            rollingText = true,
            rollUp = countUp,
            onClick = onCreate,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.bottomBarMargin)
                .padding(top = Spacing.sm, bottom = Spacing.lg),
        )
    }
}

@Composable
private fun GroupNameField(value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = CeroTheme.colors
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(text = stringResource(R.string.group_name_label), style = CeroTheme.type.secondary, color = colors.textSecondary)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            cursorBrush = SolidColor(colors.accent),
            textStyle = CeroTheme.type.title.copy(
                fontFamily = BricolageGrotesque,
                fontWeight = FontWeight.SemiBold,
                fontSize = 38.sp,
                lineHeight = 44.sp,
                letterSpacing = (-1).sp,
                color = colors.textPrimary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
        )
        HorizontalDivider(thickness = 1.dp, color = colors.borderStrong, modifier = Modifier.padding(top = 0.dp))
    }
}

@Composable
private fun DashedAddCircle() {
    val color = CeroTheme.colors.textMuted
    Box(
        modifier = Modifier
            .size(Sizes.avatarPicker)
            .drawBehind {
                drawRoundRect(
                    color = color,
                    cornerRadius = CornerRadius(size.minDimension / 2),
                    style = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx())),
                    ),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        CeroIcon(icon = R.drawable.ic_plus, size = 18.dp)
    }
}

private const val CREATE_GROUP_INTRO_MILLIS = 900L

@Preview(showBackground = true, backgroundColor = 0xFF1A1B1A, widthDp = 390, heightDp = 844)
@Composable
private fun CreateGroupDarkPreview() {
    CeroTheme(darkTheme = true) { CreateGroupContent(state = SampleCreateGroupUiState) }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun CreateGroupLightPreview() {
    CeroTheme(darkTheme = false) { CreateGroupContent(state = SampleCreateGroupUiState) }
}
