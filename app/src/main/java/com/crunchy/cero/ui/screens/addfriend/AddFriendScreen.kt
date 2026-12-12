package com.crunchy.cero.ui.screens.addfriend

import com.crunchy.cero.ui.components.CeroHaptic
import com.crunchy.cero.ui.components.withHaptic
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import com.crunchy.cero.ui.components.BringFriendsIllustration
import com.crunchy.cero.ui.components.rememberHaptic
import com.crunchy.cero.ui.components.riseIn
import kotlinx.coroutines.delay
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import com.crunchy.cero.ui.components.FIND_FRIENDS_SEARCH_KEY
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

@OptIn(ExperimentalLayoutApi::class)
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
            placeholder = stringResource(R.string.add_friend_search_hint),
            isSearching = state.isSearching,
            autoFocus = true,
            sharedKey = FIND_FRIENDS_SEARCH_KEY,
            modifier = Modifier.padding(top = 22.dp),
        )
        state.errorRes?.let { error ->
            Text(
                text = stringResource(error),
                style = CeroTheme.type.secondary,
                color = colors.errorText,
                modifier = Modifier.padding(top = 10.dp, start = 4.dp, end = 4.dp),
            )
        }
        FriendResults(
            state = state,
            onAdd = onAdd,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        )
        AnimatedVisibility(
            visible = !WindowInsets.isImeVisible,
            enter = expandVertically(tween(260, easing = FastOutSlowInEasing), expandFrom = Alignment.Top) + fadeIn(tween(220, delayMillis = 60)),
            exit = shrinkVertically(tween(200, easing = FastOutSlowInEasing), shrinkTowards = Alignment.Top) + fadeOut(tween(120)),
        ) {
            MyUsernameCard(
                username = state.myUsername,
                avatar = state.myAvatar,
                onShare = onShare,
                modifier = Modifier.padding(top = Spacing.sm, bottom = Spacing.lg),
            )
        }
    }
}

private enum class ResultsPhase { Idle, NoMatch, Results }

@Composable
private fun FriendResults(
    state: AddFriendUiState,
    onAdd: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val phase = when {
        state.matches.isNotEmpty() -> ResultsPhase.Results
        state.noMatchFor != null -> ResultsPhase.NoMatch
        else -> ResultsPhase.Idle
    }
    AnimatedContent(
        targetState = phase,
        modifier = modifier,
        transitionSpec = {
            (fadeIn(tween(260, delayMillis = 60)) + slideInVertically(tween(320, easing = FastOutSlowInEasing)) { it / 14 })
                .togetherWith(fadeOut(tween(140)))
                .using(SizeTransform(clip = false))
        },
        contentAlignment = Alignment.TopCenter,
        label = "friendResults",
    ) { shown ->
        when (shown) {
            ResultsPhase.Results -> MatchList(matches = state.matches, onAdd = onAdd)
            ResultsPhase.NoMatch -> NoMatchState(term = state.noMatchFor.orEmpty())
            ResultsPhase.Idle -> IdleState()
        }
    }
}

@Composable
private fun MatchList(matches: List<UserMatch>, onAdd: (String) -> Unit) {
    val colors = CeroTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        SectionHeader(title = stringResource(R.string.matches), modifier = Modifier.padding(top = 22.dp)) {
            Text(
                text = stringResource(R.string.found_count, matches.size),
                style = CeroTheme.type.secondary,
                color = colors.textSecondary,
            )
        }
        matches.forEachIndexed { index, match ->
            key(match.id) {
                ListRow(
                    height = 64.dp,
                    modifier = Modifier.riseIn(delayMillis = index * 50L),
                    leading = { Avatar(animal = match.avatar, size = Sizes.avatarPicker) },
                    trailing = { AddOrFriends(match = match, onAdd = { onAdd(match.id) }) },
                ) {
                    TitleSubtitle(title = match.name, subtitle = stringResource(R.string.username_handle, match.username))
                }
            }
        }
    }
}

@Composable
private fun AddOrFriends(match: UserMatch, onAdd: () -> Unit) {
    val haptic = rememberHaptic()
    var wasFriend by remember(match.id) { mutableStateOf(match.isFriend) }
    LaunchedEffect(match.isFriend) {
        if (match.isFriend && !wasFriend) haptic(CeroHaptic.Confirm)
        wasFriend = match.isFriend
    }
    AnimatedContent(
        targetState = match.isFriend,
        transitionSpec = {
            (fadeIn(tween(180, delayMillis = 80)) + scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium), initialScale = 0.6f))
                .togetherWith(fadeOut(tween(120)) + scaleOut(tween(140), targetScale = 0.85f))
                .using(SizeTransform(clip = false))
        },
        contentAlignment = Alignment.CenterEnd,
        label = "addOrFriends",
    ) { isFriend ->
        if (isFriend) FriendsBadge() else OutlinePillButton(text = stringResource(R.string.add), onClick = onAdd)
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
private fun IdleState() {
    EmptyMessage(
        title = stringResource(R.string.add_friend_idle_title),
        body = stringResource(R.string.add_friend_idle_body),
    ) {
        BringFriendsIllustration(ring = CeroTheme.colors.background)
    }
}

@Composable
private fun NoMatchState(term: String) {
    EmptyMessage(
        title = stringResource(R.string.add_friend_no_match_title, term),
        body = stringResource(R.string.add_friend_no_match_body),
    )
}

@Composable
private fun EmptyMessage(
    title: String,
    body: String,
    illustration: (@Composable () -> Unit)? = null,
) {
    val colors = CeroTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = Spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        illustration?.invoke()
        Text(
            text = title,
            fontFamily = BricolageGrotesque,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
            letterSpacing = (-0.3).sp,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = if (illustration != null) Spacing.lg else 0.dp),
        )
        Text(
            text = body,
            style = CeroTheme.type.secondary,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun MyUsernameCard(
    username: String,
    avatar: com.crunchy.cero.ui.components.UserAvatar,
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
