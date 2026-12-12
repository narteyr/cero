package com.crunchy.cero.ui.screens.payconfirm

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.crunchy.cero.ui.screens.receipt.ReceiptEditSheet
import com.crunchy.cero.ui.components.CeroHaptic
import com.crunchy.cero.ui.components.withHaptic
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.crunchy.cero.R
import com.crunchy.cero.navigation.PayConfirmScreenRoute
import com.crunchy.cero.ui.components.CaptionText
import com.crunchy.cero.ui.components.CircleIconButton
import com.crunchy.cero.ui.components.PrimaryButton
import com.crunchy.cero.ui.components.formatCents
import com.crunchy.cero.ui.theme.CeroTheme
import com.crunchy.cero.ui.theme.Sizes
import com.crunchy.cero.ui.theme.Spacing

@Composable
fun PayConfirmScreen(
    route: PayConfirmScreenRoute,
    modifier: Modifier = Modifier,
    viewModel: PayConfirmScreenViewModel = hiltViewModel<PayConfirmScreenViewModel, PayConfirmScreenViewModel.Factory>(
        creationCallback = { factory -> factory.create(route) },
    ),
    onClose: () -> Unit = {},
    onDone: () -> Unit = {},
    onTryAnotherWay: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    PayConfirmContent(
        state = state,
        modifier = modifier,
        onClose = onClose,
        onYes = { viewModel.answerYes() },
        onPaidAmount = viewModel::answerYes,
        onNotYet = viewModel::answerNotYet,
        onReset = viewModel::reset,
        onDone = onDone,
        onTryAnotherWay = onTryAnotherWay,
    )
}

@Composable
fun PayConfirmContent(
    state: PayConfirmUiState,
    modifier: Modifier = Modifier,
    onClose: () -> Unit = {},
    onYes: () -> Unit = {},
    onNotYet: () -> Unit = {},
    onReset: () -> Unit = {},
    onDone: () -> Unit = {},
    onTryAnotherWay: () -> Unit = {},
    onPaidAmount: (Long) -> Unit = {},
) {
    val colors = CeroTheme.colors
    var editingAmount by rememberSaveable { mutableStateOf(false) }
    val settledFully = state.remainingCents == 0L
    val amount = formatCents(state.amountCents, state.currency)
    val ringLabel = when (state.step) {
        PayConfirmStep.Yes -> if (settledFully) stringResource(R.string.payconfirm_ring_you_and, state.payeeName)
            else stringResource(R.string.payconfirm_ring_you_owe, state.payeeName)
        else -> stringResource(R.string.payconfirm_ring_you_owe, state.payeeName)
    }
    val ringAmount = if (state.step == PayConfirmStep.Yes) formatCents(state.remainingCents, state.currency) else amount
    val heading = when (state.step) {
        PayConfirmStep.Asking -> stringResource(R.string.payconfirm_asking_heading, state.payeeName)
        PayConfirmStep.Yes -> stringResource(if (settledFully) R.string.payconfirm_yes_heading else R.string.payconfirm_partial_heading)
        PayConfirmStep.NotYet -> stringResource(R.string.payconfirm_not_yet_heading)
    }
    val body = when (state.step) {
        PayConfirmStep.Asking -> null
        PayConfirmStep.Yes -> stringResource(R.string.payconfirm_yes_body, amount, state.payeeName, groupLabel(state))
        PayConfirmStep.NotYet -> stringResource(R.string.payconfirm_not_yet_body, state.payeeName, amount, groupLabel(state))
    }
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
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Spacer(Modifier.size(Sizes.iconButton))
                CaptionText(
                    if (state.recordedNow) stringResource(R.string.pay_title)
                    else stringResource(R.string.payconfirm_back_from, state.methodName),
                )
                CircleIconButton(
                    icon = R.drawable.ic_close,
                    contentDescription = stringResource(R.string.cd_close),
                    onClick = onClose,
                )
            }
            ConfirmRing(
                step = state.step,
                label = ringLabel,
                amount = ringAmount,
                modifier = Modifier.padding(top = 22.dp),
            )
            Column(
                modifier = Modifier.padding(top = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                Text(
                    text = heading,
                    style = CeroTheme.type.title.copy(lineHeight = 32.sp),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 300.dp),
                )
                if (body != null) {
                    Text(
                        text = body,
                        style = CeroTheme.type.bodySmall.copy(fontSize = 14.sp, lineHeight = 21.sp),
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 290.dp),
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.screenMargin)
                .padding(top = Spacing.sm, bottom = Spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (state.step) {
                PayConfirmStep.Asking -> {
                    PrimaryButton(
                        text = stringResource(R.string.payconfirm_yes_went_through),
                        onClick = onYes,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlineButton(text = stringResource(R.string.payconfirm_not_yet), onClick = onNotYet)
                    TextLinkButton(text = stringResource(R.string.payconfirm_different_amount), onClick = { editingAmount = true })
                }
                PayConfirmStep.Yes -> {
                    InvertedButton(text = stringResource(R.string.payconfirm_done), onClick = onDone)
                    TextLinkButton(text = stringResource(R.string.payconfirm_undo), onClick = onReset)
                }
                PayConfirmStep.NotYet -> {
                    PrimaryButton(
                        text = stringResource(R.string.payconfirm_try_another_way),
                        onClick = onTryAnotherWay,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TextLinkButton(text = stringResource(R.string.payconfirm_actually_went_through), onClick = onReset)
                }
            }
        }
    }
    if (editingAmount) {
        ReceiptEditSheet(
            title = stringResource(R.string.payconfirm_how_much_title, state.payeeName),
            initialName = null,
            initialCents = state.owedCents,
            currency = state.currency,
            amountLabel = stringResource(R.string.payconfirm_amount_paid),
            saveLabel = stringResource(R.string.payconfirm_record_payment),
            onSave = { _, cents ->
                editingAmount = false
                onPaidAmount(cents)
            },
            onDismiss = { editingAmount = false },
        )
    }
}

@Composable
private fun ConfirmRing(
    step: PayConfirmStep,
    label: String,
    amount: String,
    modifier: Modifier = Modifier,
) {
    val colors = CeroTheme.colors
    val owedAlpha by animateFloatAsState(if (step == PayConfirmStep.Yes) 0f else 1f, label = "owed")
    val pendingAlpha by animateFloatAsState(if (step == PayConfirmStep.Asking) 0.45f else 0f, label = "pending")
    val settledAlpha by animateFloatAsState(if (step == PayConfirmStep.Yes) 1f else 0f, label = "settled")
    val owedColor = if (colors.isDark) colors.textPrimary else colors.background
    Box(modifier = modifier.size(240.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val unit = size.minDimension / 240f
            drawRingTicks(colors.dialTick, colors.textMuted, unit)
            val hasBand = colors.dialBand.alpha > 0f
            drawCircle(
                color = if (hasBand) colors.dialBand else colors.surface,
                radius = 92f * unit,
                style = Stroke((if (hasBand) 20f else 12f) * unit),
            )
            val stroke = Stroke(12f * unit)
            val radius = 92f * unit
            val topLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(radius * 2, radius * 2)
            drawArc(
                color = owedColor.copy(alpha = owedAlpha),
                startAngle = -40f,
                sweepAngle = 302.4f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = stroke,
            )
            drawArc(
                color = colors.accent.copy(alpha = pendingAlpha),
                startAngle = -40f + 306.72f,
                sweepAngle = 48.96f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = stroke,
            )
            drawCircle(color = colors.accent.copy(alpha = settledAlpha), radius = radius, style = stroke)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = label.uppercase(),
                style = CeroTheme.type.caption.copy(fontSize = 11.sp),
                color = colors.textSecondary,
            )
            Text(
                text = amount,
                style = CeroTheme.type.dialAmount.copy(fontSize = 40.sp, lineHeight = 40.sp),
                color = colors.textPrimary,
            )
        }
    }
}

private fun DrawScope.drawRingTicks(minor: Color, major: Color, unit: Float) {
    val radius = 113f * unit
    for (i in 0 until 120) {
        val isMajor = i % 10 == 0
        rotate(i * 3f) {
            val half = (if (isMajor) 4f else 2.5f) * unit
            drawLine(
                color = if (isMajor) major else minor,
                start = Offset(center.x, center.y - radius - half),
                end = Offset(center.x, center.y - radius + half),
                strokeWidth = (if (isMajor) 1.2f else 1f) * unit,
            )
        }
    }
}

@Composable
private fun OutlineButton(text: String, onClick: () -> Unit) {
    val colors = CeroTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(CircleShape)
            .border(1.dp, colors.borderStrong, CircleShape)
            .clickable(onClick = withHaptic(CeroHaptic.Tap, onClick)),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, style = CeroTheme.type.body, color = colors.textPrimary)
    }
}

@Composable
private fun InvertedButton(text: String, onClick: () -> Unit) {
    val colors = CeroTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(Sizes.mainButtonHeight)
            .clip(CircleShape)
            .background(colors.textPrimary)
            .clickable(onClick = withHaptic(CeroHaptic.Tap, onClick)),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, style = CeroTheme.type.button, color = colors.background)
    }
}

@Composable
private fun TextLinkButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(Sizes.iconButton)
            .clip(CircleShape)
            .clickable(onClick = withHaptic(CeroHaptic.Tap, onClick))
            .padding(horizontal = Spacing.md),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = CeroTheme.type.bodySmall.copy(fontSize = 14.sp),
            color = CeroTheme.colors.textSecondary,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF1A1B1A, widthDp = 390, heightDp = 844)
@Composable
private fun PayConfirmAskingDarkPreview() {
    CeroTheme(darkTheme = true) { PayConfirmContent(state = SamplePayConfirmUiState) }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun PayConfirmAskingLightPreview() {
    CeroTheme(darkTheme = false) { PayConfirmContent(state = SamplePayConfirmUiState) }
}

@Preview(showBackground = true, backgroundColor = 0xFF1A1B1A, widthDp = 390, heightDp = 844)
@Composable
private fun PayConfirmYesDarkPreview() {
    CeroTheme(darkTheme = true) { PayConfirmContent(state = SamplePayConfirmUiState.copy(step = PayConfirmStep.Yes)) }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun PayConfirmYesLightPreview() {
    CeroTheme(darkTheme = false) { PayConfirmContent(state = SamplePayConfirmUiState.copy(step = PayConfirmStep.Yes)) }
}

@Preview(showBackground = true, backgroundColor = 0xFF1A1B1A, widthDp = 390, heightDp = 844)
@Composable
private fun PayConfirmNotYetDarkPreview() {
    CeroTheme(darkTheme = true) { PayConfirmContent(state = SamplePayConfirmUiState.copy(step = PayConfirmStep.NotYet)) }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun PayConfirmNotYetLightPreview() {
    CeroTheme(darkTheme = false) { PayConfirmContent(state = SamplePayConfirmUiState.copy(step = PayConfirmStep.NotYet)) }
}

@Composable
private fun groupLabel(state: PayConfirmUiState): String =
    if (state.isDirectGroup) stringResource(R.string.direct_balance_name) else state.groupName
