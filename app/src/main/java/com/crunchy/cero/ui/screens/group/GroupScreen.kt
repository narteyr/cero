package com.crunchy.cero.ui.screens.group

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.crunchy.cero.R
import com.crunchy.cero.ui.components.CategoryTile
import com.crunchy.cero.ui.components.Avatar
import com.crunchy.cero.ui.components.CeroIcon
import com.crunchy.cero.ui.components.CeroTab
import com.crunchy.cero.ui.components.CeroTabBar
import com.crunchy.cero.ui.components.CircleIconButton
import com.crunchy.cero.ui.components.ListRow
import com.crunchy.cero.ui.components.PrimaryButton
import com.crunchy.cero.ui.components.SectionHeader
import com.crunchy.cero.ui.components.TitleSubtitle
import com.crunchy.cero.ui.components.formatCents
import com.crunchy.cero.ui.theme.CeroTheme
import com.crunchy.cero.ui.theme.Sizes
import com.crunchy.cero.ui.theme.Spacing
import kotlin.math.abs

@Composable
fun GroupScreen(
    groupId: String,
    modifier: Modifier = Modifier,
    openExpenseId: String? = null,
    viewModel: GroupScreenViewModel = hiltViewModel<GroupScreenViewModel, GroupScreenViewModel.Factory>(
        creationCallback = { factory -> factory.create(groupId) },
    ),
    onBack: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onSettle: (GroupSettlement) -> Unit = {},
    onAddCost: () -> Unit = {},
    onEditExpense: (String) -> Unit = {},
    onScanReceipt: () -> Unit = {},
    onHome: () -> Unit = {},
    onFriends: () -> Unit = {},
    onActivity: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var openedExpense by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(openExpenseId, state.expenses) {
        if (openedExpense || openExpenseId == null) return@LaunchedEffect
        val expense = state.expenses.firstOrNull { it.id == openExpenseId } ?: return@LaunchedEffect
        openedExpense = true
        viewModel.openExpense(expense)
    }
    GroupContent(
        state = state,
        modifier = modifier,
        onBack = onBack,
        onOpenSettings = onOpenSettings,
        onSettle = { settlement ->
            when {
                settlement.to.isYou -> viewModel.requestMarkPaid(settlement)
                settlement.from.isYou -> onSettle(settlement)
            }
        },
        onOpenExpense = viewModel::openExpense,
        onOpenPayment = viewModel::requestDeletePayment,
        onAddCost = onAddCost,
        onScanReceipt = onScanReceipt,
        onRemindEveryone = viewModel::remindEveryone,
        onHome = onHome,
        onFriends = onFriends,
        onActivity = onActivity,
        onUndo = viewModel::undo,
        onUndoTimeout = viewModel::dismissUndo,
    )
    when (val prompt = state.prompt) {
        null -> Unit
        is GroupPrompt.ExpenseDetail -> ExpenseDetailSheet(
            expense = prompt.expense,
            currency = state.currency,
            onEdit = {
                viewModel.dismissPrompt()
                onEditExpense(prompt.expense.id)
            },
            onDelete = { viewModel.requestDelete(prompt.expense) },
            onDismiss = viewModel::dismissPrompt,
        )
        else -> GroupPromptDialog(prompt = prompt, currency = state.currency, onConfirm = viewModel::confirmPrompt, onDismiss = viewModel::dismissPrompt)
    }
}

@Composable
fun GroupContent(
    state: GroupUiState,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onSettle: (GroupSettlement) -> Unit = {},
    onOpenExpense: (GroupExpense) -> Unit = {},
    onAddCost: () -> Unit = {},
    onScanReceipt: () -> Unit = {},
    onRemindEveryone: () -> Unit = {},
    onOpenPayment: (GroupPayment) -> Unit = {},
    onUndo: () -> Unit = {},
    onUndoTimeout: () -> Unit = {},
    onHome: () -> Unit = {},
    onFriends: () -> Unit = {},
    onActivity: () -> Unit = {},
) {
    val colors = CeroTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screenMargin)
                .padding(top = Spacing.lg),
        ) {
            GroupHeader(
                name = state.name,
                memberCount = state.members.size,
                onBack = onBack,
                onScanReceipt = onScanReceipt,
            )
            GroupDial(
                state = state,
                modifier = Modifier
                    .padding(top = 14.dp)
                    .align(Alignment.CenterHorizontally),
            )
            SectionHeader(
                title = stringResource(R.string.group_to_get_to_zero),
                modifier = Modifier
                    .padding(top = 14.dp)
                    .height(34.dp),
            )
            state.settlements.forEach { settlement ->
                SettlementRow(settlement = settlement, currency = state.currency, onClick = { onSettle(settlement) })
            }
            SectionHeader(
                title = stringResource(R.string.group_expenses),
                modifier = Modifier
                    .padding(top = Spacing.md)
                    .height(34.dp),
            ) {
                Text(
                    text = stringResource(R.string.group_total, formatCents(state.totalSpentCents, state.currency)),
                    style = CeroTheme.type.secondary,
                    color = colors.textSecondary,
                )
            }
            state.expenses.forEach { expense ->
                ExpenseRow(expense = expense, currency = state.currency, onClick = { onOpenExpense(expense) })
            }
            if (state.payments.isNotEmpty()) {
                SectionHeader(
                    title = stringResource(R.string.group_payments),
                    modifier = Modifier
                        .padding(top = Spacing.md)
                        .height(34.dp),
                )
                state.payments.forEach { payment ->
                    PaymentRow(payment = payment, currency = state.currency, onClick = { onOpenPayment(payment) })
                }
            }
            Spacer(Modifier.height(TabBarClearance + Spacing.xxl))
        }
        state.undo?.let { undo ->
            UndoBar(
                undo = undo,
                onUndo = onUndo,
                onTimeout = onUndoTimeout,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = TabBarClearance),
            )
        }
        CeroTabBar(
            selected = CeroTab.Home,
            onSelect = { tab ->
                when (tab) {
                    CeroTab.Home -> onHome()
                    CeroTab.Friends -> onFriends()
                    CeroTab.Activity -> onActivity()
                }
            },
            onAdd = onAddCost,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun GroupHeader(
    name: String,
    memberCount: Int,
    onBack: () -> Unit,
    onScanReceipt: () -> Unit,
) {
    val colors = CeroTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        CircleIconButton(
            icon = R.drawable.ic_back,
            contentDescription = stringResource(R.string.cd_back),
            onClick = onBack,
        )
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = name,
                style = CeroTheme.type.heading.copy(fontSize = 20.sp, lineHeight = 24.sp, letterSpacing = (-0.3).sp),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = pluralStringResource(R.plurals.group_people_count, memberCount, memberCount),
                style = CeroTheme.type.secondary.copy(fontSize = 12.sp, lineHeight = 16.sp),
                color = colors.textSecondary,
            )
        }
        CircleIconButton(
            icon = R.drawable.ic_group_scan,
            contentDescription = stringResource(R.string.group_cd_scan_receipt),
            onClick = onScanReceipt,
        )
    }
}

private data class DialSegment(val amountCents: Long, val color: Color)

@Composable
private fun GroupDial(state: GroupUiState, modifier: Modifier = Modifier) {
    val colors = CeroTheme.colors
    val memberColor = if (colors.isDark) colors.textPrimary else Color.White
    val segments = listOf(DialSegment(abs(state.netCents), colors.accent)) +
        state.settlements.mapIndexed { index, settlement ->
            DialSegment(
                amountCents = settlement.amountCents,
                color = if (index % 2 == 0) memberColor else memberColor.copy(alpha = 0.5f),
            )
        }
    val label = stringResource(if (state.netCents >= 0) R.string.you_are_owed else R.string.you_owe)
    val amount = formatCents(abs(state.netCents), state.currency)
    val description = stringResource(R.string.group_cd_dial, label, amount)
    Box(
        modifier = modifier
            .size(190.dp)
            .clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val unit = size.minDimension / 190f
            drawGroupTicks(colors.dialTick, colors.textMuted, unit)
            if (colors.dialBand.alpha > 0f) {
                drawCircle(colors.dialBand, radius = 72f * unit, style = Stroke(18f * unit))
            }
            drawGroupSegments(segments, unit)
        }
        Column(
            modifier = Modifier.width(116.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = label.uppercase(),
                style = CeroTheme.type.caption.copy(fontSize = 10.sp, lineHeight = 12.sp, letterSpacing = 1.4.sp),
                color = colors.textSecondary,
            )
            Text(
                text = amount,
                style = CeroTheme.type.dialAmount.copy(fontSize = 32.sp, lineHeight = 32.sp),
                color = colors.textPrimary,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Center,
                autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = 32.sp),
            )
        }
    }
}

private fun DrawScope.drawGroupTicks(minor: Color, major: Color, unit: Float) {
    val radius = 89f * unit
    for (i in 0 until 90) {
        val angle = i * 4f
        rotate(angle) {
            val half = 2f * unit
            drawLine(
                color = minor,
                start = Offset(center.x, center.y - radius - half),
                end = Offset(center.x, center.y - radius + half),
                strokeWidth = 1f * unit,
            )
        }
    }
    for (i in 0 until 12) {
        rotate(i * 30f) {
            val half = 3.5f * unit
            drawLine(
                color = major,
                start = Offset(center.x, center.y - radius - half),
                end = Offset(center.x, center.y - radius + half),
                strokeWidth = 1.1f * unit,
            )
        }
    }
}

private fun DrawScope.drawGroupSegments(segments: List<DialSegment>, unit: Float) {
    val visible = segments.filter { it.amountCents > 0 }
    val total = visible.sumOf { it.amountCents }.toFloat()
    if (total <= 0f) return
    val gap = 4.32f
    val available = 360f - gap * visible.size
    val radius = 72f * unit
    val topLeft = Offset(center.x - radius, center.y - radius)
    val arcSize = Size(radius * 2, radius * 2)
    var start = -90f + gap / 2f
    visible.forEach { segment ->
        val sweep = segment.amountCents / total * available
        drawArc(
            color = segment.color,
            startAngle = start,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(10f * unit),
        )
        start += sweep + gap
    }
}

@Composable
private fun SettlementRow(settlement: GroupSettlement, currency: String, onClick: () -> Unit) {
    val colors = CeroTheme.colors
    val text = when {
        settlement.to.isYou -> stringResource(R.string.group_owes_you, settlement.from.name)
        settlement.from.isYou -> stringResource(R.string.group_you_owe_member, settlement.to.name)
        else -> stringResource(R.string.group_member_owes_member, settlement.from.name, settlement.to.name)
    }
    ListRow(
        onClick = onClick,
        leading = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Avatar(animal = settlement.from.avatar, size = Sizes.avatarList)
                CeroIcon(icon = R.drawable.ic_group_arrow_right, size = 18.dp, tint = colors.textMuted)
                Avatar(animal = settlement.to.avatar, size = Sizes.avatarList)
            }
        },
        trailing = {
            Text(
                text = formatCents(settlement.amountCents, currency),
                style = CeroTheme.type.rowAmount,
                color = if (settlement.to.isYou) colors.accentText else colors.textPrimary,
            )
        },
    ) {
        Text(
            text = text,
            style = CeroTheme.type.bodySmall,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ExpenseRow(expense: GroupExpense, currency: String, onClick: () -> Unit) {
    val colors = CeroTheme.colors
    val subtitle = if (expense.paidBy.isYou) {
        stringResource(R.string.group_expense_you_paid, expense.splitCount)
    } else {
        stringResource(R.string.group_expense_member_paid, expense.paidBy.name, expense.splitCount)
    }
    val share = when {
        expense.yourShareCents > 0 -> stringResource(R.string.group_you_lent, formatCents(expense.yourShareCents, currency))
        expense.yourShareCents < 0 -> stringResource(R.string.group_you_owe_amount, formatCents(-expense.yourShareCents, currency))
        else -> stringResource(R.string.group_not_involved)
    }
    ListRow(
        height = 68.dp,
        onClick = onClick,
        leading = { CategoryTile(category = expense.category) },
        trailing = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = formatCents(expense.totalCents, currency),
                    style = CeroTheme.type.rowAmount.copy(fontSize = 17.sp, lineHeight = 22.sp),
                    color = colors.textPrimary,
                )
                Text(
                    text = share,
                    style = CeroTheme.type.secondary.copy(fontSize = 12.sp, lineHeight = 16.sp),
                    color = colors.textSecondary,
                )
            }
        },
    ) {
        TitleSubtitle(title = expense.title, subtitle = subtitle)
    }
}

private val TabBarClearance = 90.dp

@Preview(showBackground = true, backgroundColor = 0xFF1A1B1A, widthDp = 390, heightDp = 844)
@Composable
private fun GroupDarkPreview() {
    CeroTheme(darkTheme = true) { GroupContent(state = SampleGroupUiState) }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun GroupLightPreview() {
    CeroTheme(darkTheme = false) { GroupContent(state = SampleGroupUiState) }
}

@Composable
private fun PaymentRow(payment: GroupPayment, currency: String, onClick: () -> Unit) {
    val colors = CeroTheme.colors
    ListRow(
        height = 56.dp,
        onClick = onClick,
        leading = {
            Avatar(animal = payment.from.avatar, size = Sizes.avatarList)
        },
        trailing = {
            Text(
                text = formatCents(payment.amountCents, currency),
                style = CeroTheme.type.body,
                color = if (payment.to.isYou) colors.accentText else colors.textPrimary,
            )
        },
    ) {
        Text(text = paymentLabel(payment), style = CeroTheme.type.body, color = colors.textPrimary)
    }
}
