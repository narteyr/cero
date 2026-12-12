package com.crunchy.cero.ui.screens.addfriend

import com.crunchy.cero.ui.components.CeroHaptic
import com.crunchy.cero.ui.components.withHaptic
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.crunchy.cero.R
import com.crunchy.cero.ui.components.Avatar
import com.crunchy.cero.ui.components.CeroIcon
import com.crunchy.cero.ui.components.ListRow
import com.crunchy.cero.ui.components.OutlinePillButton
import com.crunchy.cero.ui.components.ScreenTopBar
import com.crunchy.cero.ui.components.SearchField
import com.crunchy.cero.ui.components.SectionHeader
import com.crunchy.cero.ui.components.TitleSubtitle
import com.crunchy.cero.ui.theme.BricolageGrotesque
import com.crunchy.cero.ui.theme.CeroTheme
import com.crunchy.cero.ui.theme.Sizes
import com.crunchy.cero.ui.theme.Spacing

@Composable
fun AddFriendScreen(
    modifier: Modifier = Modifier,
    viewModel: AddFriendScreenViewModel = hiltViewModel(),
    onBack: () -> Unit = {},
    onShare: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AddFriendContent(
        state = state,
        modifier = modifier,
        onBack = onBack,
        onQueryChange = viewModel::onQueryChange,
        onAdd = viewModel::addFriend,
        onShare = onShare,
    )
}

@Composable
fun AddFriendContent(
    state: AddFriendUiState,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onQueryChange: (String) -> Unit = {},
    onAdd: (String) -> Unit = {},
    onShare: () -> Unit = {},
) {
    val colors = CeroTheme.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .padding(horizontal = Spacing.screenMargin)
            .padding(top = Spacing.lg),
    ) {
        ScreenTopBar(
            title = stringResource(R.string.add_a_friend),
            icon = R.drawable.ic_back,
            iconDescription = stringResource(R.string.cd_back),
            onIconClick = onBack,
        )
        SearchField(
            value = state.query,
            onValueChange = onQueryChange,
            modifier = Modifier.padding(top = 22.dp),
        )
        Text(
            text = stringResource(R.string.usernames_are_exact),
            style = CeroTheme.type.secondary,
            color = colors.textSecondary,
            modifier = Modifier.padding(top = 10.dp, start = 4.dp, end = 4.dp),
        )
        state.errorRes?.let { error ->
            Text(
                text = stringResource(error),
                style = CeroTheme.type.secondary,
                color = colors.errorText,
                modifier = Modifier.padding(top = 10.dp, start = 4.dp, end = 4.dp),
            )
        }
        SectionHeader(title = stringResource(R.string.matches), modifier = Modifier.padding(top = 22.dp)) {
            Text(
                text = stringResource(R.string.found_count, state.matches.size),
                style = CeroTheme.type.secondary,
                color = colors.textSecondary,
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            state.matches.forEach { match ->
                ListRow(
                    height = 64.dp,
                    leading = { Avatar(animal = match.avatar, size = Sizes.avatarPicker) },
                    trailing = {
                        if (match.isFriend) FriendsBadge() else OutlinePillButton(text = stringResource(R.string.add), onClick = { onAdd(match.id) })
                    },
                ) {
                    TitleSubtitle(title = match.name, subtitle = stringResource(R.string.username_handle, match.username))
                }
            }
            Spacer(Modifier.weight(1f))
        }
        MyUsernameCard(
            username = state.myUsername,
            avatar = state.myAvatar,
            onShare = onShare,
            modifier = Modifier.padding(top = Spacing.sm, bottom = Spacing.lg),
        )
    }
}

@Composable
private fun FriendsBadge() {
    val colors = CeroTheme.colors
    Row(
        modifier = Modifier
            .height(36.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        CeroIcon(icon = R.drawable.ic_check, size = 14.dp, tint = colors.accentText)
        Text(text = stringResource(R.string.friends), style = CeroTheme.type.secondary, color = colors.textSecondary)
    }
}

@Composable
private fun MyUsernameCard(
    username: String,
    avatar: com.crunchy.cero.ui.components.AvatarAnimal,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CeroTheme.colors
    val shape = RoundedCornerShape(26.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.hairline, shape)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Avatar(animal = avatar, size = 48.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(text = stringResource(R.string.your_username), style = CeroTheme.type.secondary, color = colors.textSecondary)
            Text(
                text = stringResource(R.string.username_handle, username),
                fontFamily = BricolageGrotesque,
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp,
                letterSpacing = (-0.3).sp,
                color = colors.textPrimary,
            )
        }
        Box(
            modifier = Modifier
                .height(44.dp)
                .clip(CircleShape)
                .background(colors.textPrimary)
                .clickable(onClick = withHaptic(CeroHaptic.Tap, onShare))
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.share),
                style = CeroTheme.type.button.copy(fontSize = 14.sp),
                color = colors.background,
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF1A1B1A, widthDp = 390, heightDp = 844)
@Composable
private fun AddFriendDarkPreview() {
    CeroTheme(darkTheme = true) { AddFriendContent(state = SampleAddFriendUiState) }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun AddFriendLightPreview() {
    CeroTheme(darkTheme = false) { AddFriendContent(state = SampleAddFriendUiState) }
}
