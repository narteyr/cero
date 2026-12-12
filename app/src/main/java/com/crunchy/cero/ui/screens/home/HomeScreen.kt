package com.crunchy.cero.ui.screens.home

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.graphics.Brush
import com.crunchy.cero.ui.components.skeleton
import com.crunchy.cero.ui.components.CeroHaptic
import com.crunchy.cero.ui.components.withHaptic
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.crunchy.cero.ui.components.SpinningCeroMark
import com.crunchy.cero.ui.components.ceroMarkColors
import com.crunchy.cero.ui.components.drawCeroMark
import com.crunchy.cero.ui.components.rememberHaptic
import com.crunchy.cero.ui.components.riseIn
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.crunchy.cero.R
import com.crunchy.cero.ui.components.Avatar
import com.crunchy.cero.ui.components.BringFriendsIllustration
import com.crunchy.cero.ui.components.SpotCard
import com.crunchy.cero.ui.components.SearchLauncher
import com.crunchy.cero.ui.components.FIND_FRIENDS_SEARCH_KEY
import com.crunchy.cero.ui.components.CaptionText
import com.crunchy.cero.ui.components.CeroIcon
import com.crunchy.cero.ui.components.CeroTab
import com.crunchy.cero.ui.components.CeroTabBar
import com.crunchy.cero.ui.components.CircleIconButton
import com.crunchy.cero.ui.components.ListRow
import com.crunchy.cero.ui.components.OfflineStatusPill
import com.crunchy.cero.ui.components.PrimaryButton
import com.crunchy.cero.ui.components.SectionHeader
import com.crunchy.cero.ui.components.TitleSubtitle
import com.crunchy.cero.ui.components.currencySymbol
import com.crunchy.cero.ui.components.formatCents
import com.crunchy.cero.ui.components.memberSummary
import com.crunchy.cero.ui.theme.BricolageGrotesque
import com.crunchy.cero.ui.theme.CeroTheme
import com.crunchy.cero.ui.theme.Palette
import com.crunchy.cero.ui.theme.Sizes
import com.crunchy.cero.ui.theme.Spacing
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    viewModel: HomeScreenViewModel = hiltViewModel(),
    onAddCost: () -> Unit = {},
    onAddFriend: () -> Unit = {},
    onActivity: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onNewGroup: () -> Unit = {},
    onOpenBalance: (OpenBalance) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeContent(
        state = state,
        modifier = modifier,
        onAddCost = onAddCost,
        onAddFriend = onAddFriend,
        onActivity = onActivity,
        onOpenSettings = onOpenSettings,
        onNewGroup = onNewGroup,
        onOpenBalance = onOpenBalance,
        onRefresh = viewModel::refresh,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeContent(
    state: HomeUiState,
    modifier: Modifier = Modifier,
    onRefresh: () -> Unit = {},
    onAddCost: () -> Unit = {},
    onAddFriend: () -> Unit = {},
    onActivity: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onNewGroup: () -> Unit = {},
    onOpenBalance: (OpenBalance) -> Unit = {},
) {
    val colors = CeroTheme.colors
    var introPlayed by rememberSaveable { mutableStateOf(false) }
    var listShown by remember { mutableStateOf(false) }
    var pressedBalanceId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(state.balances.isNotEmpty()) {
        if (state.balances.isNotEmpty()) {
            delay(INTRO_MILLIS)
            listShown = true
            introPlayed = true
        }
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding(),
    ) {
        val refreshState = rememberPullToRefreshState()
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = onRefresh,
            state = refreshState,
            modifier = Modifier.fillMaxSize(),
            indicator = {
                CeroRefreshIndicator(
                    state = refreshState,
                    isRefreshing = state.isRefreshing,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Spacing.screenMargin)
                    .padding(top = Spacing.lg),
            ) {
                HomeHeader(state = state, onAddFriend = onAddFriend, onOpenSettings = onOpenSettings)
                state.syncErrorRes?.let { error ->
                    Text(
                        text = stringResource(error),
                        style = CeroTheme.type.secondary,
                        color = colors.errorText,
                        modifier = Modifier.padding(top = Spacing.sm),
                    )
                }
                BalanceDial(
                    balances = state.balances,
                    netCents = state.netCents,
                    currency = state.homeCurrency,
                    isConverted = state.isConverted,
                    hasMissingRates = state.hasMissingRates,
                    animateIntro = !introPlayed,
                    highlightedId = pressedBalanceId,
                    loading = !state.isLoaded,
                    modifier = Modifier
                        .padding(top = 14.dp)
                        .align(Alignment.CenterHorizontally),
                )
                SectionHeader(
                    title = stringResource(R.string.open_balances),
                    modifier = Modifier
                        .padding(top = Spacing.lg)
                        .height(44.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .height(44.dp)
                            .clickable(onClick = withHaptic(CeroHaptic.Tap, onNewGroup)),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.new_group),
                            style = CeroTheme.type.bodySmall.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                            color = colors.textPrimary,
                        )
                        CeroIcon(icon = R.drawable.ic_arrow_up_right, size = 16.dp)
                    }
                }
                AnimatedVisibility(visible = !state.isLoaded, exit = fadeOut(tween(200))) {
                    Column {
                        listOf(1f, 0.8f, 0.92f).forEach { BalanceRowSkeleton(widthFraction = it) }
                    }
                }
                if (state.isLoaded && state.balances.isEmpty() && !state.isRefreshing) {
                    SpotCard(
                        title = stringResource(R.string.home_empty_title),
                        body = stringResource(R.string.home_empty_body),
                        modifier = Modifier.padding(top = Spacing.sm),
                        illustration = { BringFriendsIllustration() },
                        footer = {
                            PrimaryButton(
                                text = stringResource(R.string.home_empty_cta),
                                onClick = onAddFriend,
                                leadingIcon = R.drawable.ic_add_friend,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        },
                    )
                }
                state.balances.forEachIndexed { index, balance ->
                    key(balance.id) {
                        val animateIn = remember { !introPlayed || listShown }
                        BalanceRow(
                            balance = balance,
                            dotColor = segmentColor(balance, index, state.balances),
                            onClick = { onOpenBalance(balance) },
                            onPressChange = { pressed ->
                                pressedBalanceId = if (pressed) balance.id else pressedBalanceId.takeIf { it != balance.id }
                            },
                            modifier = Modifier.riseIn(
                                delayMillis = if (listShown) 0L else ROWS_DELAY_MILLIS + index * ROW_STAGGER_MILLIS,
                                enabled = animateIn,
                            ),
                        )
                    }
                }
                Spacer(Modifier.height(TabBarClearance + 56.dp))
            }
            FloatingOfflinePill(
                visible = state.isOffline,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = TabBarClearance + Spacing.md),
            )
        }
        CeroTabBar(
            selected = CeroTab.Home,
            onSelect = { tab ->
                when (tab) {
                    CeroTab.Friends -> onAddFriend()
                    CeroTab.Activity -> onActivity()
                    CeroTab.Home -> Unit
                }
            },
            onAdd = onAddCost,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun FloatingOfflinePill(visible: Boolean, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it },
        exit = fadeOut() + slideOutVertically { it },
        modifier = modifier,
    ) {
        OfflineStatusPill(
            Modifier.shadow(
                elevation = 10.dp,
                shape = CircleShape,
                ambientColor = Color.Black,
                spotColor = Color.Black,
            ),
        )
    }
}

@Composable
private fun HomeHeader(state: HomeUiState, onAddFriend: () -> Unit, onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SearchLauncher(
            placeholder = stringResource(R.string.home_find_friends),
            onClick = onAddFriend,
            modifier = Modifier.weight(1f),
            height = Sizes.avatarHeader,
            sharedKey = FIND_FRIENDS_SEARCH_KEY,
        )
        val settingsLabel = stringResource(R.string.cd_open_settings)
        Avatar(
            animal = state.avatar,
            size = Sizes.avatarHeader,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClickLabel = settingsLabel, onClick = withHaptic(CeroHaptic.Tap, onOpenSettings))
                .semantics { contentDescription = settingsLabel },
        )
    }
}

@Composable
fun CeroLogo(modifier: Modifier = Modifier) {
    val accent = CeroTheme.colors.accent
    val second = CeroTheme.colors.textPrimary
    Canvas(modifier) {
        val stroke = size.minDimension * 0.16f
        val radius = size.minDimension * 0.30f
        val topLeft = Offset(center.x - radius, center.y - radius)
        val arcSize = Size(radius * 2, radius * 2)
        drawArc(accent, startAngle = 50f, sweepAngle = 259.7f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
        drawArc(second, startAngle = -34.7f, sweepAngle = 69.7f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
    }
}

private val SegmentPalette = listOf(
    Palette.Lilac,
    Palette.Pink,
    Palette.Butter,
    Palette.Mint,
    Palette.Sky,
    Palette.Apricot,
)

@Composable
private fun segmentColor(balance: OpenBalance, index: Int, all: List<OpenBalance>): Color {
    if (balance.direction == BalanceDirection.Settled) return CeroTheme.colors.border
    val openIndex = all.take(index).count { it.direction != BalanceDirection.Settled }
    return SegmentPalette[openIndex % SegmentPalette.size]
}

private data class DialSegment(val startAngle: Float, val sweep: Float) {
    val mid: Float get() = startAngle + sweep / 2f
}

private fun dialSegments(balances: List<OpenBalance>): List<DialSegment>? {
    val total = balances.sumOf { it.homeCents ?: 0L }.toFloat()
    if (total <= 0f) return null
    val available = 360f - SEGMENT_GAP * balances.size
    var start = -90f + SEGMENT_GAP / 2f
    return balances.map { balance ->
        val sweep = (balance.homeCents ?: 0L) / total * available
        DialSegment(start, sweep).also { start += sweep + SEGMENT_GAP }
    }
}

private data class LiveSegment(
    val balance: OpenBalance,
    val geometry: DialSegment,
    val color: Color,
    val emphasis: Float,
    val badgeScale: Float,
)

@Composable
private fun animatedSegment(target: DialSegment, growIn: Boolean): DialSegment {
    val start = remember { Animatable(target.startAngle) }
    val sweep = remember { Animatable(if (growIn) 0f else target.sweep) }
    LaunchedEffect(target) {
        launch { start.animateTo(target.startAngle, SegmentMorph) }
        launch { sweep.animateTo(target.sweep, SegmentMorph) }
    }
    return DialSegment(start.value, sweep.value)
}

@Composable
private fun BalanceDial(
    balances: List<OpenBalance>,
    netCents: Long,
    currency: String,
    isConverted: Boolean,
    hasMissingRates: Boolean,
    animateIntro: Boolean,
    highlightedId: String?,
    loading: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = CeroTheme.colors
    val segments = dialSegments(balances)
    val hasBand = colors.dialBand.alpha > 0f
    val ringBackground = if (hasBand) colors.dialBand else colors.background

    val reveal = remember { Animatable(if (animateIntro) 0f else 1f) }
    LaunchedEffect(segments != null) {
        if (segments != null && reveal.value < 1f) {
            reveal.animateTo(1f, tween(REVEAL_MILLIS, easing = FastOutSlowInEasing))
        }
    }
    val revealEnd = -90f + 360f * reveal.value
    val loadingSpin = rememberInfiniteTransition(label = "dialLoading").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart),
        label = "dialLoadingSpin",
    )
    val loadingAlpha by animateFloatAsState(if (loading) 1f else 0f, tween(300), label = "dialLoadingAlpha")
    val loadingGlow = if (colors.isDark) colors.border else colors.textMuted
    val dialLive = reveal.value >= 1f

    val live = if (segments == null) {
        emptyList()
    } else {
        balances.mapIndexed { index, balance ->
            key(balance.id) {
                val geometry = animatedSegment(segments[index], growIn = dialLive)
                val color by animateColorAsState(segmentColor(balance, index, balances), tween(300), label = "segmentColor")
                val emphasis by animateFloatAsState(
                    targetValue = when (highlightedId) {
                        null -> 0f
                        balance.id -> 1f
                        else -> -1f
                    },
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                    label = "segmentEmphasis",
                )
                val showBadge = balance.direction != BalanceDirection.Settled &&
                    geometry.sweep >= MIN_BADGE_SWEEP &&
                    revealEnd >= geometry.mid
                val badgeScale by animateFloatAsState(
                    targetValue = if (showBadge) 1f else 0f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                    label = "badgeScale",
                )
                LiveSegment(balance, geometry, color, emphasis, badgeScale)
            }
        }
    }

    Box(modifier = modifier.size(DIAL_SIZE.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val unit = size.minDimension / DIAL_SIZE
            drawTicks(colors.dialTick, colors.textMuted, unit)
            if (hasBand) {
                drawCircle(colors.dialBand, radius = SEGMENT_RADIUS * unit, style = Stroke(20f * unit))
            }
            if (loadingAlpha > 0f) {
                drawLoadingArc(loadingGlow, loadingSpin.value, loadingAlpha, hasBand, colors.surface, unit)
            }
            drawSegments(live, revealEnd, ringBackground, colors.background, unit)
        }
        live.forEach { segment ->
            if (segment.badgeScale > 0.01f) {
                val angle = Math.toRadians(segment.geometry.mid.toDouble())
                SegmentBadge(
                    balance = segment.balance,
                    color = segment.color,
                    borderColor = ringBackground,
                    modifier = Modifier
                        .offset(
                            x = (SEGMENT_RADIUS * cos(angle)).toFloat().dp,
                            y = (SEGMENT_RADIUS * sin(angle)).toFloat().dp,
                        )
                        .graphicsLayer {
                            val scale = segment.badgeScale * (1f + 0.12f * segment.emphasis.coerceAtLeast(0f))
                            scaleX = scale
                            scaleY = scale
                            alpha = segment.badgeScale.coerceIn(0f, 1f) * (1f + 0.35f * segment.emphasis.coerceAtMost(0f))
                        },
                )
            }
        }
        Crossfade(targetState = loading, animationSpec = tween(260), label = "dialCenter") { isLoading ->
            if (isLoading) {
                DialCenterSkeleton()
            } else {
                DialCenter(
                    balances = balances,
                    netCents = netCents,
                    currency = currency,
                    isConverted = isConverted,
                    hasMissingRates = hasMissingRates,
                    animateIntro = animateIntro,
                )
            }
        }
    }
}

@Composable
private fun DialCenter(
    balances: List<OpenBalance>,
    netCents: Long,
    currency: String,
    isConverted: Boolean,
    hasMissingRates: Boolean,
    animateIntro: Boolean,
) {
    val colors = CeroTheme.colors
    val openCount = balances.count { it.direction != BalanceDirection.Settled }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(
            text = stringResource(
                when {
                    netCents > 0 -> R.string.you_are_owed
                    netCents < 0 -> R.string.you_owe
                    else -> R.string.all_settled
                }
            ).uppercase(),
            style = CeroTheme.type.caption.copy(fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 1.6.sp),
            color = colors.textSecondary,
        )
        DisplayAmount(cents = rememberCountingCents(abs(netCents), animateIntro), currency = currency)
        val subtitle = when {
            hasMissingRates -> stringResource(R.string.home_missing_rates)
            openCount > 0 && isConverted ->
                pluralStringResource(R.plurals.home_across_balances, openCount, openCount) + " · " +
                    stringResource(R.string.home_converted_to, currency)
            openCount > 0 -> pluralStringResource(R.plurals.home_across_balances, openCount, openCount)
            else -> null
        }
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = CeroTheme.type.secondary.copy(fontSize = 12.sp, lineHeight = 14.5.sp),
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
private fun DialCenterSkeleton() {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(width = 84.dp, height = 10.dp).skeleton(CircleShape))
        Box(Modifier.size(width = 150.dp, height = 44.dp).skeleton(RoundedCornerShape(12.dp)))
        Box(Modifier.size(width = 104.dp, height = 10.dp).skeleton(CircleShape))
    }
}

@Composable
private fun BalanceRowSkeleton(widthFraction: Float) {
    val colors = CeroTheme.colors
    Column(Modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = Sizes.hairline, color = colors.hairline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp - Sizes.hairline),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(Modifier.size(12.dp).skeleton(CircleShape))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Box(Modifier.fillMaxWidth(0.42f * widthFraction).height(12.dp).skeleton(CircleShape))
                Box(Modifier.fillMaxWidth(0.68f * widthFraction).height(10.dp).skeleton(CircleShape))
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Box(Modifier.size(width = 72.dp, height = 14.dp).skeleton(CircleShape))
                Box(Modifier.size(width = 44.dp, height = 10.dp).skeleton(CircleShape))
            }
        }
    }
}

@Composable
private fun rememberCountingCents(target: Long, animateIntro: Boolean): Long {
    var from by remember { mutableLongStateOf(if (animateIntro) 0L else target) }
    var to by remember { mutableLongStateOf(if (animateIntro) 0L else target) }
    val progress = remember { Animatable(1f) }
    LaunchedEffect(target) {
        if (target == to && progress.value >= 1f) return@LaunchedEffect
        from = from + ((to - from) * progress.value.toDouble()).toLong()
        to = target
        progress.snapTo(0f)
        progress.animateTo(1f, tween(COUNT_MILLIS, easing = LinearOutSlowInEasing))
    }
    val p = progress.value
    return if (p >= 1f) to else from + ((to - from) * p.toDouble()).toLong()
}

private fun DrawScope.drawTicks(minor: Color, major: Color, unit: Float) {
    val radius = 151f * unit
    for (i in 0 until 120) {
        val isMajor = i % 10 == 0
        rotate(i * 3f) {
            val half = (if (isMajor) 5f else 2.8f) * unit
            drawLine(
                color = if (isMajor) major else minor,
                start = Offset(center.x, center.y - radius - half),
                end = Offset(center.x, center.y - radius + half),
                strokeWidth = (if (isMajor) 2.4f else 1.3f) * unit,
            )
        }
    }
}

@Composable
private fun SegmentBadge(balance: OpenBalance, color: Color, borderColor: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(color)
            .border(3.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        val avatar = balance.avatar
        if (!balance.isGroup && avatar?.photo != null) {
            Avatar(animal = avatar, size = 28.dp)
        } else if (!balance.isGroup && avatar != null) {
            Image(
                painter = painterResource(avatar.animal.face),
                contentDescription = null,
                modifier = Modifier.size(28.dp).clip(CircleShape),
            )
        } else {
            CeroIcon(icon = R.drawable.ic_friends, size = 18.dp, tint = Palette.Ink)
        }
    }
}

private fun DrawScope.drawLoadingArc(
    glow: Color,
    rotation: Float,
    alpha: Float,
    hasBand: Boolean,
    track: Color,
    unit: Float,
) {
    val radius = SEGMENT_RADIUS * unit
    val topLeft = Offset(center.x - radius, center.y - radius)
    val arcSize = Size(radius * 2, radius * 2)
    if (!hasBand) {
        drawCircle(track.copy(alpha = track.alpha * alpha), radius = radius, style = Stroke(12f * unit))
    }
    rotate(rotation) {
        drawArc(
            brush = Brush.sweepGradient(
                0f to Color.Transparent,
                0.22f to glow.copy(alpha = 0.55f * alpha),
                0.3f to Color.Transparent,
                center = center,
            ),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(12f * unit),
        )
    }
}

private fun DrawScope.drawSegments(
    segments: List<LiveSegment>,
    revealEnd: Float,
    ringBackground: Color,
    fadeTo: Color,
    unit: Float,
) {
    val radius = SEGMENT_RADIUS * unit
    val topLeft = Offset(center.x - radius, center.y - radius)
    val arcSize = Size(radius * 2, radius * 2)
    segments.forEach { segment ->
        val start = segment.geometry.startAngle
        val sweep = (minOf(start + segment.geometry.sweep, revealEnd) - start).coerceAtLeast(0f)
        if (sweep <= 0f) return@forEach
        val lift = segment.emphasis.coerceAtLeast(0f)
        val dim = -segment.emphasis.coerceAtMost(0f)
        val color = lerp(segment.color, fadeTo, 0.62f * dim)
        drawArc(
            color = color,
            startAngle = start,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke((12f + 5f * lift) * unit),
        )
        if (segment.balance.direction == BalanceDirection.YouOwe) {
            drawArc(
                color = ringBackground,
                startAngle = start + 1f,
                sweepAngle = (sweep - 2f).coerceAtLeast(0f),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke((6f + 3f * lift) * unit),
            )
        }
    }
}

private const val DIAL_SIZE = 320f
private const val SEGMENT_RADIUS = 126f
private const val SEGMENT_GAP = 4.32f
private const val MIN_BADGE_SWEEP = 14f

@Composable
private fun DisplayAmount(cents: Long, currency: String) {
    val type = CeroTheme.type
    val colors = CeroTheme.colors
    val affix = SpanStyle(
        fontSize = 20.sp,
        color = colors.textSecondary,
        letterSpacing = 0.sp,
    )
    Text(
        text = buildAnnotatedString {
            withStyle(affix) { append(currencySymbol(currency)) }
            withStyle(SpanStyle(fontSize = 50.sp, color = colors.textPrimary, letterSpacing = (-1.5).sp)) {
                append("%,d".format(cents / 100))
            }
            withStyle(affix) { append(".%02d".format(cents % 100)) }
        },
        style = type.displayAmount.copy(lineHeight = 50.sp),
    )
}

@Composable
private fun BalanceRow(
    balance: OpenBalance,
    dotColor: Color,
    onClick: () -> Unit,
    onPressChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CeroTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val latestOnPressChange by rememberUpdatedState(onPressChange)
    LaunchedEffect(pressed) { latestOnPressChange(pressed) }
    ListRow(
        height = 62.dp,
        onClick = onClick,
        interactionSource = interaction,
        modifier = modifier,
        leading = {
            Box(
                Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
        },
        trailing = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (balance.direction != BalanceDirection.Settled) {
                    Text(
                        text = formatCents(balance.amountCents, balance.currency),
                        style = CeroTheme.type.rowAmount.copy(fontSize = 19.sp),
                        color = colors.textPrimary,
                    )
                }
                Text(
                    text = stringResource(
                        when (balance.direction) {
                            BalanceDirection.OwesYou -> R.string.balance_owes_you
                            BalanceDirection.YouOwe -> R.string.balance_you_owe
                            BalanceDirection.Settled -> R.string.balance_settled
                        }
                    ),
                    style = CeroTheme.type.caption.copy(letterSpacing = 0.sp),
                    color = colors.textSecondary,
                )
            }
        },
    ) {
        TitleSubtitle(
            title = balance.title,
            subtitle = if (balance.isGroup) memberSummary(balance.memberNames) else balance.subtitle,
        )
    }
}

private val TabBarClearance = 90.dp
private const val REVEAL_MILLIS = 950
private const val COUNT_MILLIS = 1100
private const val ROWS_DELAY_MILLIS = 380L
private const val ROW_STAGGER_MILLIS = 55L
private const val INTRO_MILLIS = 1400L
private val SegmentMorph = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CeroRefreshIndicator(
    state: PullToRefreshState,
    isRefreshing: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = CeroTheme.colors
    val markColors = ceroMarkColors()
    val haptic = rememberHaptic()
    val armed by remember(state) { derivedStateOf { state.distanceFraction >= 1f } }
    LaunchedEffect(armed) {
        if (armed && !isRefreshing) haptic(HapticFeedbackType.GestureThresholdActivate)
    }
    val piece by animateFloatAsState(
        targetValue = if (armed || isRefreshing) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "refreshPiece",
    )
    PullToRefreshDefaults.IndicatorBox(
        state = state,
        isRefreshing = isRefreshing,
        modifier = modifier,
        containerColor = colors.surface,
    ) {
        if (isRefreshing) {
            SpinningCeroMark(modifier = Modifier.size(22.dp))
        } else {
            Canvas(
                Modifier
                    .size(22.dp)
                    .graphicsLayer { rotationZ = -120f * (1f - state.distanceFraction.coerceIn(0f, 1f)) },
            ) {
                drawCeroMark(
                    colors = markColors,
                    ringProgress = state.distanceFraction,
                    pieceProgress = piece,
                    strokeRatio = 0.18f,
                    radiusRatio = 0.32f,
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF1A1B1A, widthDp = 390, heightDp = 844)
@Composable
private fun HomeDarkPreview() {
    CeroTheme(darkTheme = true) { HomeContent(state = SampleHomeUiState) }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun HomeLightPreview() {
    CeroTheme(darkTheme = false) { HomeContent(state = SampleHomeUiState) }
}

@Preview(showBackground = true, backgroundColor = 0xFF1A1B1A, widthDp = 390, heightDp = 844)
@Composable
private fun HomeOfflinePreview() {
    CeroTheme(darkTheme = true) { HomeContent(state = SampleHomeUiState.copy(isOffline = true)) }
}
