package com.crunchy.cero.ui.screens.group

import com.crunchy.cero.ui.components.CeroHaptic
import com.crunchy.cero.ui.components.withHaptic
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.crunchy.cero.R
import com.crunchy.cero.ui.components.Avatar
import com.crunchy.cero.ui.components.ListRow
import com.crunchy.cero.ui.components.PrimaryButton
import com.crunchy.cero.ui.components.formatCents
import com.crunchy.cero.ui.components.formatRate
import com.crunchy.cero.ui.theme.CeroTheme
import com.crunchy.cero.ui.theme.Sizes
import com.crunchy.cero.ui.theme.Spacing
import kotlinx.coroutines.delay

@Composable
fun GroupPromptDialog(prompt: GroupPrompt, currency: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val colors = CeroTheme.colors
    val title: String
    val body: String
    val confirm: String
    when (prompt) {
        is GroupPrompt.MarkPaid -> {
            val amount = formatCents(prompt.settlement.amountCents, currency)
            val name = prompt.settlement.from.name
            title = stringResource(R.string.group_mark_paid_title, name, amount)
            body = stringResource(R.string.group_mark_paid_body, amount, name)
            confirm = stringResource(R.string.group_mark_paid_confirm)
        }
        is GroupPrompt.DeleteExpense -> {
            title = stringResource(R.string.group_delete_title, prompt.expense.title)
            body = stringResource(R.string.group_delete_body)
            confirm = stringResource(R.string.group_delete_confirm)
        }
        is GroupPrompt.DeletePayment -> {
            title = stringResource(R.string.group_delete_payment_title)
            body = paymentLabel(prompt.payment) + " · " + formatCents(prompt.payment.amountCents, currency)
            confirm = stringResource(R.string.group_delete_confirm)
        }
        is GroupPrompt.ExpenseDetail -> return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.background,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        title = { Text(text = title, style = CeroTheme.type.body) },
        text = { Text(text = body, style = CeroTheme.type.secondary) },
        confirmButton = {
            TextButton(onClick = withHaptic(CeroHaptic.Confirm, onConfirm)) {
                Text(text = confirm, color = colors.accentText)
            }
        },
        dismissButton = {
            TextButton(onClick = withHaptic(CeroHaptic.Tap, onDismiss)) {
                Text(text = stringResource(R.string.group_cancel), color = colors.textPrimary)
            }
        },
    )
}

@Composable
fun UndoBar(undo: GroupUndo, onUndo: () -> Unit, onTimeout: () -> Unit, modifier: Modifier = Modifier) {
    val colors = CeroTheme.colors
    LaunchedEffect(undo) {
        delay(UNDO_VISIBLE_MS)
        onTimeout()
    }
    val message = when (undo) {
        is GroupUndo.PaymentRecorded -> stringResource(R.string.group_payment_recorded)
        is GroupUndo.ExpenseDeleted -> stringResource(R.string.group_expense_deleted)
        is GroupUndo.PaymentDeleted -> stringResource(R.string.group_payment_deleted)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.screenMargin)
            .padding(top = Spacing.sm)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surface)
            .padding(horizontal = Spacing.md, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = message, style = CeroTheme.type.secondary, color = colors.textPrimary)
        Text(
            text = stringResource(R.string.group_undo),
            style = CeroTheme.type.secondary,
            color = colors.accentText,
            modifier = Modifier.clickable(onClick = withHaptic(CeroHaptic.Tap, onUndo)),
        )
    }
}

@Composable
fun paymentLabel(payment: GroupPayment): String = when {
    payment.to.isYou -> stringResource(R.string.group_payment_paid_you, payment.from.name)
    payment.from.isYou -> stringResource(R.string.group_payment_you_paid, payment.to.name)
    else -> stringResource(R.string.group_payment_member_paid, payment.from.name, payment.to.name)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseDetailSheet(
    expense: GroupExpense,
    currency: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = CeroTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.background,
        contentColor = colors.textPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = Spacing.screenMargin)
                .padding(bottom = Spacing.lg),
        ) {
            Text(text = expense.title, style = CeroTheme.type.heading, color = colors.textPrimary)
            Text(
                text = stringResource(
                    R.string.group_detail_paid_by,
                    formatCents(expense.totalCents, currency),
                    if (expense.paidBy.isYou) stringResource(R.string.addcost_you) else expense.paidBy.name,
                ),
                style = CeroTheme.type.secondary,
                color = colors.textSecondary,
                modifier = Modifier.padding(top = Spacing.xs, bottom = if (expense.original == null) Spacing.md else 0.dp),
            )
            expense.original?.let { original ->
                Text(
                    text = stringResource(
                        R.string.group_detail_converted,
                        formatCents(original.cents, original.currency),
                        original.currency,
                        formatRate(original.rate),
                        currency,
                    ),
                    style = CeroTheme.type.secondary,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(bottom = Spacing.md),
                )
            }
            expense.shares.forEach { share ->
                ListRow(
                    height = 52.dp,
                    leading = { Avatar(animal = share.member.avatar, size = Sizes.avatarList) },
                    trailing = {
                        Text(text = formatCents(share.amountCents, currency), style = CeroTheme.type.body, color = colors.textPrimary)
                    },
                ) {
                    Text(
                        text = if (share.member.isYou) stringResource(R.string.addcost_you) else share.member.name,
                        style = CeroTheme.type.body,
                        color = colors.textPrimary,
                    )
                }
            }
            PrimaryButton(
                text = stringResource(R.string.group_detail_edit),
                onClick = onEdit,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.lg),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.sm)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = withHaptic(CeroHaptic.Tap, onDelete))
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.group_delete_confirm),
                    style = CeroTheme.type.body,
                    color = colors.textSecondary,
                )
            }
        }
    }
}

private const val UNDO_VISIBLE_MS = 5_000L
