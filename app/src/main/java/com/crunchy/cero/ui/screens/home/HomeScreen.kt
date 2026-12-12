package com.crunchy.cero.ui.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
import com.crunchy.cero.ui.theme.Sizes
import com.crunchy.cero.ui.theme.Spacing
import kotlin.math.abs

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    viewModel: HomeScreenViewModel = hiltViewModel(),
    onAddCost: () -> Unit = {},
    onAddFriend: () -> Unit = {},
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
    onOpenSettings: () -> Unit = {},
    onNewGroup: () -> Unit = {},
    onOpenBalance: (OpenBalance) -> Unit = {},
) {
    val colors = CeroTheme.colors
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
                PullToRefreshDefaults.Indicator(
                    state = refreshState,
                    isRefreshing = state.isRefreshing,
                    containerColor = colors.surface,
                    color = colors.accent,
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
                            .clickable(onClick = onNewGroup),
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
                if (state.balances.isEmpty() && !state.isRefreshing) {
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
                    BalanceRow(
                        balance = balance,
                        dotColor = segmentColor(balance, index, state.balances, rowDot = true),
                        onClick = { onOpenBalance(balance) },
                    )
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
            onSelect = { tab -> if (tab == CeroTab.Friends) onAddFriend() },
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
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CeroLogo(Modifier.size(26.dp))
            Text(
                text = stringResource(R.string.logo_wordmark),
                fontFamily = BricolageGrotesque,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                letterSpacing = (-0.5).sp,
                color = CeroTheme.colors.textPrimary,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CircleIconButton(
                icon = R.drawable.ic_add_friend,
                contentDescription = stringResource(R.string.cd_add_friend_by_username),
                onClick = onAddFriend,
                bordered = false,
                iconSize = 22.dp,
            )
            val settingsLabel = stringResource(R.string.cd_open_settings)
            Avatar(
                animal = state.avatar,
                size = Sizes.avatarHeader,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClickLabel = settingsLabel, onClick = onOpenSettings)
                    .semantics { contentDescription = settingsLabel },
            )
        }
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

@Composable
private fun segmentColor(
    balance: OpenBalance,
    index: Int,
    all: List<OpenBalance>,
    rowDot: Boolean,
): Color {
    val colors = CeroTheme.colors
    if (balance.direction == BalanceDirection.Settled) return colors.border
    if (balance.direction == BalanceDirection.YouOwe) {
        return if (rowDot) colors.textPrimary else if (colors.isDark) colors.textPrimary else Color.White
    }
    val owedIndex = all.take(index).count { it.direction == BalanceDirection.OwesYou }
    return if (owedIndex % 2 == 0) colors.accent else colors.accent.copy(alpha = 0.55f)
}

@Composable
private fun BalanceDial(
    balances: List<OpenBalance>,
    netCents: Long,
    currency: String,
    isConverted: Boolean,
    hasMissingRates: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = CeroTheme.colors
    val segmentColors = balances.mapIndexed { index, balance -> segmentColor(balance, index, balances, rowDot = false) }
    Box(modifier = modifier.size(320.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val unit = size.minDimension / 320f
            drawTicks(colors.dialTick, colors.textMuted, unit)
            drawPointer(colors.textPrimary, unit)
            val hasBand = colors.dialBand.alpha > 0f
            if (hasBand) {
                drawCircle(colors.dialBand, radius = 126f * unit, style = Stroke(20f * unit))
            }
            drawSegments(balances, segmentColors, unit, strokeWidth = (if (hasBand) 10f else 12f) * unit)
            drawCircle(colors.hairline, radius = 104f * unit, style = Stroke(1f * unit))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CaptionText(
                stringResource(
                    when {
                        netCents > 0 -> R.string.you_are_owed
                        netCents < 0 -> R.string.you_owe
                        else -> R.string.all_settled
                    }
                )
            )
            DisplayAmount(cents = abs(netCents), currency = currency)
            when {
                hasMissingRates -> CaptionText(stringResource(R.string.home_missing_rates))
                isConverted -> CaptionText(stringResource(R.string.home_converted_to, currency))
            }
        }
    }
}

private fun DrawScope.drawTicks(minor: Color, major: Color, unit: Float) {
    val radius = 150f * unit
    for (i in 0 until 120) {
        val angle = i * 3f
        val isMajor = i % 10 == 0
        rotate(angle) {
            val half = (if (isMajor) 5f else 3f) * unit
            drawLine(
                color = if (isMajor) major else minor,
                start = Offset(center.x, center.y - radius - half),
                end = Offset(center.x, center.y - radius + half),
                strokeWidth = 1.6f * unit,
            )
        }
    }
}

private fun DrawScope.drawPointer(color: Color, unit: Float) {
    val path = Path().apply {
        moveTo(center.x, 26f * unit)
        lineTo(center.x + 5f * unit, 18f * unit)
        lineTo(center.x - 5f * unit, 18f * unit)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawSegments(
    balances: List<OpenBalance>,
    segmentColors: List<Color>,
    unit: Float,
    strokeWidth: Float,
) {
    val total = balances.sumOf { it.homeCents ?: 0L }.toFloat()
    if (total <= 0f) return
    val gap = 4.32f
    val available = 360f - gap * balances.size
    val radius = 126f * unit
    val topLeft = Offset(center.x - radius, center.y - radius)
    val arcSize = Size(radius * 2, radius * 2)
    var start = -90f + gap / 2f
    balances.forEachIndexed { index, balance ->
        val sweep = (balance.homeCents ?: 0L) / total * available
        drawArc(
            color = segmentColors[index],
            startAngle = start,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(strokeWidth),
        )
        start += sweep + gap
    }
}

@Composable
private fun DisplayAmount(cents: Long, currency: String) {
    val type = CeroTheme.type
    val colors = CeroTheme.colors
    val affix = SpanStyle(
        fontSize = 24.sp,
        color = colors.textSecondary,
        letterSpacing = 0.sp,
    )
    Text(
        text = buildAnnotatedString {
            withStyle(affix) { append(currencySymbol(currency)) }
            withStyle(SpanStyle(fontSize = 60.sp, color = colors.textPrimary)) { append((cents / 100).toString()) }
            withStyle(affix) { append(".%02d".format(cents % 100)) }
        },
        style = type.displayAmount.copy(lineHeight = 60.sp),
    )
}

@Composable
private fun BalanceRow(balance: OpenBalance, dotColor: Color, onClick: () -> Unit) {
    val colors = CeroTheme.colors
    ListRow(
        height = 62.dp,
        onClick = onClick,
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
